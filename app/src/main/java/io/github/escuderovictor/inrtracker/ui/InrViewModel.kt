package io.github.escuderovictor.inrtracker.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.escuderovictor.inrtracker.data.AppDatabase
import io.github.escuderovictor.inrtracker.data.DEFAULT_DOSE_UNIT
import io.github.escuderovictor.inrtracker.data.InrRecord
import io.github.escuderovictor.inrtracker.reminder.ControlReminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch


/** Orden cronológico; si dos mediciones son del mismo día, manda el orden en que se añadieron. */
val RecordChronology: Comparator<InrRecord> = compareBy<InrRecord>({ it.dateTime }, { it.id })

class InrViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).inrDao()

    val records: StateFlow<List<InrRecord>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Rango objetivo, guardado en las preferencias del móvil
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _target = MutableStateFlow(
        TargetRange(
            min = prefs.getString(KEY_MIN, null)?.toDoubleOrNull() ?: TargetRange.DEFAULT_MIN,
            max = prefs.getString(KEY_MAX, null)?.toDoubleOrNull() ?: TargetRange.DEFAULT_MAX
        )
    )
    val target: StateFlow<TargetRange> = _target.asStateFlow()

    fun setTarget(range: TargetRange) {
        prefs.edit().putString(KEY_MIN, range.min.toString()).putString(KEY_MAX, range.max.toString()).apply()
        _target.value = range
    }

    // Próximo control (fecha y hora en milisegundos), guardado en el móvil
    private val _nextControl = MutableStateFlow(prefs.getLong(KEY_NEXT, -1L).takeIf { it > 0 })
    val nextControl: StateFlow<Long?> = _nextControl.asStateFlow()

    fun setNextControl(millis: Long?) {
        prefs.edit().apply { if (millis == null) remove(KEY_NEXT) else putLong(KEY_NEXT, millis) }.apply()
        _nextControl.value = millis
        ControlReminder.sync(getApplication())   // el aviso se mueve con la cita (o se cancela)
    }

    // Aviso antes del próximo control, en minutos (null = sin aviso)
    private val _reminderMinutes = MutableStateFlow(prefs.getInt(ControlReminder.KEY_REMINDER, 0).takeIf { it > 0 })
    val reminderMinutes: StateFlow<Int?> = _reminderMinutes.asStateFlow()

    fun setReminder(minutes: Int?) {
        prefs.edit().apply {
            if (minutes == null) remove(ControlReminder.KEY_REMINDER) else putInt(ControlReminder.KEY_REMINDER, minutes)
        }.apply()
        _reminderMinutes.value = minutes
        ControlReminder.sync(getApplication())
    }

    private companion object {
        const val KEY_MIN = "target_min"
        const val KEY_MAX = "target_max"
        const val KEY_NEXT = ControlReminder.KEY_NEXT
    }

    fun add(value: Double, dateMillis: Long, dose: Double?, doseUnit: String, notes: String?) = viewModelScope.launch {
        dao.insert(
            InrRecord(
                dateTime = dateMillis,
                value = value,
                notes = notes?.ifBlank { null },
                dose = dose,
                doseUnit = doseUnit.cleanUnit()
            )
        )
    }

    fun update(record: InrRecord, value: Double, dateMillis: Long, dose: Double?, doseUnit: String, notes: String?) =
        viewModelScope.launch {
            dao.update(
                record.copy(
                    dateTime = dateMillis,
                    value = value,
                    notes = notes?.ifBlank { null },
                    dose = dose,
                    doseUnit = doseUnit.cleanUnit()
                )
            )
        }

    private fun String.cleanUnit() = trim().ifBlank { DEFAULT_DOSE_UNIT }

    fun delete(record: InrRecord) = viewModelScope.launch { dao.delete(record) }

    fun deleteMany(records: List<InrRecord>) = viewModelScope.launch { dao.deleteMany(records) }
}
