package io.github.escuderovictor.inrtracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [InrRecord::class, FoodEntry::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun inrDao(): InrDao
    abstract fun foodDao(): FoodDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** v1 → v2: añade la dosis (opcional) y su unidad, conservando los registros existentes. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inr_records ADD COLUMN dose REAL")
                db.execSQL("ALTER TABLE inr_records ADD COLUMN doseUnit TEXT NOT NULL DEFAULT '$DEFAULT_DOSE_UNIT'")
            }
        }

        /** v2 → v3: añade el diario de comidas. No toca los registros de INR. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `food_entries` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`dateTime` INTEGER NOT NULL, " +
                        "`foodName` TEXT NOT NULL, " +
                        "`grams` REAL NOT NULL, " +
                        "`vitaminK` REAL NOT NULL, " +
                        "`sourceText` TEXT NOT NULL)"
                )
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "inr.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { instance = it }
        }
    }
}
