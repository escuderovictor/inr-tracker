package io.github.escuderovictor.inrtracker.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.escuderovictor.inrtracker.data.AppDatabase
import io.github.escuderovictor.inrtracker.data.FoodEntry
import io.github.escuderovictor.inrtracker.food.Food
import io.github.escuderovictor.inrtracker.food.FoodParser
import io.github.escuderovictor.inrtracker.food.FoodTable
import io.github.escuderovictor.inrtracker.food.Influence
import kotlinx.coroutines.flow.map
import io.github.escuderovictor.inrtracker.food.ParsedFood
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FoodViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).foodDao()

    val entries: StateFlow<List<FoodEntry>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Fecha (inicio del día) de la última medición de INR, o null si no hay ninguna. */
    val lastInrDate: StateFlow<Long?> = AppDatabase.get(app).inrDao().observeAll()
        .map { list -> list.maxOfOrNull { it.dateTime } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // --- Filtros del diario, guardados en el móvil para que sigan igual al volver a abrir la app ---
    private val settings = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _levelFilter = MutableStateFlow(
        settings.getString(KEY_LEVEL, null)?.let { runCatching { Influence.valueOf(it) }.getOrNull() }
    )
    /** Nivel de influencia a mostrar (null = todos). */
    val levelFilter: StateFlow<Influence?> = _levelFilter.asStateFlow()

    fun setLevelFilter(level: Influence?) {
        settings.edit().putString(KEY_LEVEL, level?.name).apply()
        _levelFilter.value = level
    }

    private val _sinceLastInr = MutableStateFlow(settings.getBoolean(KEY_SINCE, false))
    /** Mostrar solo las comidas desde la última medición de INR. */
    val sinceLastInr: StateFlow<Boolean> = _sinceLastInr.asStateFlow()

    fun setSinceLastInr(value: Boolean) {
        settings.edit().putBoolean(KEY_SINCE, value).apply()
        _sinceLastInr.value = value
    }

    // --- Palabras aprendidas: lo que el dictado oye → alimento (guardado en el móvil) ---
    private val prefs = app.getSharedPreferences("food_aliases", Context.MODE_PRIVATE)
    private val _aliases = MutableStateFlow(loadAliases())
    val aliases: StateFlow<Map<String, Food>> = _aliases.asStateFlow()

    private fun loadAliases(): Map<String, Food> =
        prefs.all.mapNotNull { (phrase, name) -> (name as? String)?.let(FoodTable::byName)?.let { phrase to it } }.toMap()

    /** Enseña a la app que [heard] (p. ej. "asegas") significa [food]. */
    fun learn(heard: String, food: Food) {
        val phrase = FoodParser.normalize(heard).trim()
        if (phrase.isEmpty()) return
        prefs.edit().putString(phrase, food.name).apply()
        _aliases.value = _aliases.value + (phrase to food)
        // Ya está enseñada: deja de contar como no reconocida
        UnknownWords.forget(getApplication(), phrase)
    }

    /** Apunta en el registro local lo que no se ha entendido de una frase. */
    fun recordUnknown(unknown: List<String>) = UnknownWords.record(getApplication(), unknown)

    /** Guarda los alimentos reconocidos en una frase dictada. */
    fun add(items: List<ParsedFood>, dateMillis: Long, sourceText: String) = viewModelScope.launch {
        // El diario muestra lo último añadido arriba; se guardan al revés para que, dentro de la
        // comida recién añadida, los alimentos sigan en el orden en que se dijeron.
        dao.insertAll(items.reversed().map {
            FoodEntry(
                dateTime = dateMillis,
                foodName = it.food.name,
                grams = it.grams,
                vitaminK = it.vitaminK,
                sourceText = sourceText.trim()
            )
        })
    }

    fun delete(entry: FoodEntry) = viewModelScope.launch { dao.delete(entry) }

    fun deleteMany(entries: List<FoodEntry>) = viewModelScope.launch { dao.deleteMany(entries) }

    companion object {
        private const val KEY_LEVEL = "food_filter_level"
        private const val KEY_SINCE = "food_filter_since_last_inr"

        /** Vocabulario para orientar el reconocimiento de voz: nombres de alimentos y sinónimos. */
        val vocabulary: List<String> by lazy {
            FoodTable.foods.flatMap { f -> listOf(f.name.substringBefore(" /").substringBefore(" (")) + f.synonyms }
                .map { it.lowercase() }.distinct()
        }
    }
}
