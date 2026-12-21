package io.github.escuderovictor.inrtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Un alimento del diario de comidas.
 * La vitamina K se guarda ya calculada, para que el historial no cambie si se ajusta la tabla.
 */
@Entity(tableName = "food_entries")
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateTime: Long,          // epoch millis (inicio del día local)
    val foodName: String,        // p. ej. "Espinacas"
    val grams: Double,
    val vitaminK: Double,        // µg
    val sourceText: String       // frase dictada de la que sale
)

@Dao
interface FoodDao {
    // Días más recientes primero y, dentro de cada día, lo último que se añadió arriba
    @Query("SELECT * FROM food_entries ORDER BY dateTime DESC, id DESC")
    fun observeAll(): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entries ORDER BY dateTime ASC, id ASC")
    suspend fun getAll(): List<FoodEntry>

    @Insert
    suspend fun insertAll(entries: List<FoodEntry>)

    @Delete
    suspend fun delete(entry: FoodEntry)

    @Delete
    suspend fun deleteMany(entries: List<FoodEntry>)
}
