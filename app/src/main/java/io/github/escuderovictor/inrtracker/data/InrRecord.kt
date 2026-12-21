package io.github.escuderovictor.inrtracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Unidad de dosis por defecto. */
const val DEFAULT_DOSE_UNIT = "mg"

@Entity(tableName = "inr_records")
data class InrRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateTime: Long,      // epoch millis (inicio del día local)
    val value: Double,       // ej. 2.6
    val notes: String? = null,
    val dose: Double? = null, // dosis opcional, ej. 5.0
    @ColumnInfo(defaultValue = DEFAULT_DOSE_UNIT)
    val doseUnit: String = DEFAULT_DOSE_UNIT // unidad editable, por defecto "mg"
)
