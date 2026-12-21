package io.github.escuderovictor.inrtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InrDao {
    @Query("SELECT * FROM inr_records ORDER BY dateTime DESC, id DESC")
    fun observeAll(): Flow<List<InrRecord>>

    @Query("SELECT * FROM inr_records ORDER BY dateTime DESC")
    suspend fun getAll(): List<InrRecord>

    @Insert
    suspend fun insert(record: InrRecord)

    @Insert
    suspend fun insertAll(records: List<InrRecord>)

    @Update
    suspend fun update(record: InrRecord)

    @Delete
    suspend fun delete(record: InrRecord)

    @Delete
    suspend fun deleteMany(records: List<InrRecord>)
}
