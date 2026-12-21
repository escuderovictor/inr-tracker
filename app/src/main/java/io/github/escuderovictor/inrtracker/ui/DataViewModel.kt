package io.github.escuderovictor.inrtracker.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.escuderovictor.inrtracker.data.AppDatabase
import io.github.escuderovictor.inrtracker.data.FoodEntry
import io.github.escuderovictor.inrtracker.data.InrCsv
import io.github.escuderovictor.inrtracker.data.InrRecord
import io.github.escuderovictor.inrtracker.food.Factor
import io.github.escuderovictor.inrtracker.food.FoodTable
import io.github.escuderovictor.inrtracker.food.Influence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Pestaña "Datos": exportar e importar CSV. Todo se queda en el móvil salvo el archivo que el usuario elige. */
class DataViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val inrDao = db.inrDao()
    private val foodDao = db.foodDao()

    val inrCount: StateFlow<Int> = inrDao.observeAll().map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val foodCount: StateFlow<Int> = foodDao.observeAll().map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    // Opción "añadir alimentos de influencia alta", recordada entre usos
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _includeHighFoods = MutableStateFlow(prefs.getBoolean(KEY_HIGH_FOODS, true))
    val includeHighFoods: StateFlow<Boolean> = _includeHighFoods.asStateFlow()

    fun setIncludeHighFoods(value: Boolean) {
        prefs.edit().putBoolean(KEY_HIGH_FOODS, value).apply()
        _includeHighFoods.value = value
    }

    /** Escribe las mediciones (y, si se pide, los alimentos de influencia alta) en el archivo elegido. */
    fun exportCsv(uri: Uri, onResult: (String) -> Unit) = viewModelScope.launch {
        val message = try {
            val records = inrDao.getAll()
            val foods = if (_includeHighFoods.value) highInfluenceFoods(foodDao.getAll()) else emptyList()
            val csv = InrCsv.export(records, foods)
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("No se pudo abrir el archivo")
            }
            buildString {
                append("Exportadas ${records.size} ${if (records.size == 1) "medición" else "mediciones"}")
                if (_includeHighFoods.value) append(" y ${foods.size} ${if (foods.size == 1) "alimento" else "alimentos"} de influencia alta")
            }
        } catch (e: Exception) {
            "Error al exportar: ${e.message ?: "desconocido"}"
        }
        onResult(message)
    }

    /**
     * Lee un CSV y añade sus mediciones y, si el archivo trae la tabla de alimentos, también esos
     * alimentos al diario. Lo que ya existe no se duplica, así que importar dos veces el mismo
     * archivo no cambia nada.
     */
    fun importCsv(uri: Uri, onResult: (String) -> Unit) = viewModelScope.launch {
        val message = try {
            val text = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                } ?: error("No se pudo abrir el archivo")
            }
            val parsed = InrCsv.parse(text)

            // Mediciones de INR
            fun InrRecord.key() = listOf(dateTime, value, dose, doseUnit, notes)
            val existing = inrDao.getAll().map { it.key() }.toMutableSet()
            val toInsert = parsed.records.filter { existing.add(it.key()) }
            inrDao.insertAll(toInsert)
            val duplicates = parsed.records.size - toInsert.size

            // Alimentos (tabla opcional)
            val converted = foodEntriesFromCsv(parsed.foods)
            fun FoodEntry.key() = listOf(dateTime, foodName, Math.round(grams))
            val existingFoods = foodDao.getAll().map { it.key() }.toMutableSet()
            val foodsToInsert = converted.entries.filter { existingFoods.add(it.key()) }
            foodDao.insertAll(foodsToInsert)
            val foodDuplicates = converted.entries.size - foodsToInsert.size

            buildString {
                append("Importadas ${toInsert.size} ${if (toInsert.size == 1) "medición" else "mediciones"}")
                if (parsed.foods.isNotEmpty()) {
                    append(" y ${foodsToInsert.size} ${if (foodsToInsert.size == 1) "alimento" else "alimentos"}")
                }
                if (duplicates + foodDuplicates > 0) append(" · ${duplicates + foodDuplicates} ya existían")
                val bad = parsed.invalidRows + converted.unknown
                if (bad > 0) append(" · $bad filas no válidas")
            }
        } catch (e: Exception) {
            "Error al importar: ${e.message ?: "desconocido"}"
        }
        onResult(message)
    }

    private companion object {
        const val KEY_HIGH_FOODS = "export_high_foods"
    }
}

private val esLocale = Locale("es", "ES")

/**
 * Alimentos marcados con influencia alta, igual que en la pestaña Comidas: los de influencia alta por sí
 * mismos y las bebidas alcohólicas de los días en que el alcohol suma 3 UBE o más.
 */
internal fun highInfluenceFoods(entries: List<FoodEntry>, zone: ZoneId = ZoneId.systemDefault()): List<InrCsv.FoodRow> {
    fun day(e: FoodEntry) = Instant.ofEpochMilli(e.dateTime).atZone(zone).toLocalDate()
    val ubeByDay = entries.groupBy(::day).mapValues { (_, list) ->
        list.sumOf { FoodTable.byName(it.foodName)?.ubeIn(it.grams) ?: 0.0 }
    }
    return entries.mapNotNull { e ->
        val food = FoodTable.byName(e.foodName)
        val influence = food?.influenceFor(e.grams)
            ?: Influence.fromVitK(if (e.grams > 0) e.vitaminK / e.grams * 100 else 0.0)
        val alcoholHighDay = food?.factor == Factor.ALCOHOL &&
            (ubeByDay[day(e)] ?: 0.0) >= Influence.ALCOHOL_HIGH_UBE - 1e-9
        if (influence != Influence.HIGH && !alcoholHighDay) return@mapNotNull null

        val amount = if (food?.factor == Factor.ALCOHOL) {
            val ube = Math.round(food.ubeIn(e.grams) * 10) / 10.0
            if (ube == Math.floor(ube)) "${ube.toInt()} UBE" else String.format(esLocale, "%.1f UBE", ube)
        } else String.format(esLocale, "%.0f g", e.grams)
        InrCsv.FoodRow(
            dateTime = e.dateTime,
            food = e.foodName,
            amount = amount,
            influence = Influence.HIGH.label,
            reason = food?.factor?.label ?: Factor.VITAMIN_K.label
        )
    }
}

/** Alimentos leídos de la tabla del CSV, ya listos para el diario, y cuántas filas no se reconocieron. */
internal class ImportedFoods(val entries: List<FoodEntry>, val unknown: Int)

/**
 * Convierte la tabla de alimentos del CSV en entradas del diario: busca cada alimento por su nombre
 * y recupera los gramos a partir de la cantidad ("150 g", o "3 UBE" en bebidas alcohólicas).
 */
internal fun foodEntriesFromCsv(rows: List<InrCsv.FoodRow>): ImportedFoods {
    val number = Regex("""(\d+(?:[.,]\d+)?)""")
    var unknown = 0
    val entries = rows.mapNotNull { row ->
        val food = FoodTable.byName(row.food)
        if (food == null) { unknown++; return@mapNotNull null }
        val amount = number.find(row.amount)?.value?.replace(',', '.')?.toDoubleOrNull()
        val grams = when {
            amount == null -> food.unit ?: food.portion
            row.amount.contains("UBE", ignoreCase = true) ->
                if (food.factor == Factor.ALCOHOL && food.ube > 0 && food.unit != null) amount / food.ube * food.unit
                else food.unit ?: food.portion
            row.amount.contains("kg", ignoreCase = true) -> amount * 1000
            else -> amount
        }
        FoodEntry(
            dateTime = row.dateTime,
            foodName = food.name,
            grams = grams,
            vitaminK = grams * food.vitK / 100.0,
            sourceText = "Importado de CSV"
        )
    }
    return ImportedFoods(entries, unknown)
}
