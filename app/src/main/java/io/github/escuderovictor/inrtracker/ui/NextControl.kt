package io.github.escuderovictor.inrtracker.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import io.github.escuderovictor.inrtracker.reminder.ControlReminder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val esLocale = Locale("es", "ES")
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", esLocale)
private val longDateFmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", esLocale)
private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM", esLocale)

/** Textos de la tarjeta según lo cerca que esté la cita. */
internal data class NextControlText(val title: String, val subtitle: String?, val isToday: Boolean)

internal fun nextControlText(next: LocalDateTime?, now: LocalDateTime = LocalDateTime.now()): NextControlText {
    if (next == null) return NextControlText("Sin próximo control", "Toca el calendario para programarlo", false)
    val today = now.toLocalDate()
    val day = next.toLocalDate()
    val time = next.format(timeFmt)
    return when {
        day.isBefore(today) ->
            NextControlText("Tu control era el ${day.format(shortDateFmt)}", "Toca el calendario para programar el siguiente", false)
        day == today -> NextControlText("Hoy tienes tu próximo control a las $time", null, true)
        day == today.plusDays(1) -> NextControlText("Mañana a las $time", null, false)
        else -> {
            val days = ChronoUnit.DAYS.between(today, day)
            NextControlText(
                "${day.format(longDateFmt).replaceFirstChar { it.uppercase() }} · $time",
                if (days < 14) "Dentro de $days días" else "Dentro de ${days / 7} semanas",
                false
            )
        }
    }
}

/**
 * Tarjeta "Próximo control": muestra la cita, permite programarla con un calendario y un reloj,
 * quitarla, y configurar un aviso (notificación local) antes de la cita.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextControlCard(
    nextMillis: Long?,
    onSchedule: (Long?) -> Unit,
    onMessage: (String) -> Unit,
    reminderMinutes: Int?,
    onSetReminder: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val next = nextMillis?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), zone) }
    val text = nextControlText(next)
    val upcoming = nextMillis != null && nextMillis > System.currentTimeMillis()

    var pickDate by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showReminder by remember { mutableStateOf(false) }

    // Permiso de notificaciones (Android 13+): se pide al elegir un aviso; lo concede el usuario
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) onMessage("Sin permiso de notificaciones no podrás recibir el aviso")
    }
    fun chooseReminder(minutes: Int?) {
        onSetReminder(minutes)
        if (minutes != null && Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(Ui.CardShape)
            .clickable { pickDate = true },
        shape = Ui.CardShape,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = if (text.isToday) androidx.compose.foundation.BorderStroke(1.5.dp, LogoRed) else Ui.border()
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Icono de calendario en un círculo con tinte rojo
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(LogoRed.copy(alpha = if (text.isToday) 0.18f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = LogoRed, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Próximo control", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    Text(
                        text.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (text.isToday) LogoRed else colors.onSurface
                    )
                    text.subtitle?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { pickDate = true }) {
                    Icon(Icons.Default.EditCalendar, contentDescription = "Programar próximo control", tint = colors.onSurfaceVariant)
                }
            }

            // "Avísame": notificación X tiempo antes de la cita (solo si hay una cita por venir)
            if (upcoming && nextMillis != null) {
                val at = ControlReminder.triggerAt(nextMillis, reminderMinutes)
                val late = at != null && at <= System.currentTimeMillis()
                OutlinedButton(
                    onClick = { showReminder = true },
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .height(38.dp)
                ) {
                    Icon(
                        if (reminderMinutes != null) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (reminderMinutes == null) "Avísame"
                        else "Aviso ${ControlReminder.label(reminderMinutes)}",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (late) Text(
                    "Ese aviso ya habría pasado: elige uno más cercano a la cita",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }

    // Elegir con cuánta antelación avisar
    if (showReminder) {
        var choice by remember { mutableStateOf(reminderMinutes) }
        AlertDialog(
            onDismissRequest = { showReminder = false },
            icon = { Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = LogoRed) },
            title = { Text("Avísame") },
            text = {
                Column {
                    Text(
                        "Recibirás una notificación antes de tu próximo control.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    (listOf<Int?>(null) + ControlReminder.OPTIONS).forEach { opt ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { choice = opt }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(selected = choice == opt, onClick = { choice = opt })
                            Text(
                                if (opt == null) "No avisar" else ControlReminder.label(opt).replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { chooseReminder(choice); showReminder = false }, shape = RoundedCornerShape(14.dp)) {
                    Text("Guardar", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { showReminder = false }) { Text("Cancelar", color = colors.onSurface) } },
            containerColor = colors.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp)
        )
    }

    // Paso 1: día (calendario mensual; solo hoy o días futuros)
    if (pickDate) {
        val todayUtc = remember { LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = (next?.toLocalDate() ?: LocalDate.now()).let {
                maxOf(it.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), todayUtc)
            },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayUtc
                override fun isSelectableYear(year: Int) = year >= LocalDate.now().year
            }
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let {
                            pickedDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        pickDate = false
                    },
                    enabled = dateState.selectedDateMillis != null
                ) { Text("Siguiente", color = colors.onSurface, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                Row {
                    if (nextMillis != null) {
                        TextButton(onClick = { onSchedule(null); pickDate = false }) {
                            Text("Quitar cita", color = colors.error)
                        }
                    }
                    TextButton(onClick = { pickDate = false }) { Text("Cancelar", color = colors.onSurface) }
                }
            },
            colors = DatePickerDefaults.colors(containerColor = colors.surfaceContainerHigh)
        ) {
            DatePicker(
                state = dateState,
                title = {
                    Text(
                        "Fecha del próximo control",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                showModeToggle = false,
                colors = DatePickerDefaults.colors(containerColor = colors.surfaceContainerHigh)
            )
        }
    }

    // Paso 2: hora
    pickedDate?.let { day ->
        val initial = next?.toLocalTime() ?: LocalTime.of(9, 0)
        val timeState = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickedDate = null },
            title = { Text("Hora del control") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        day.format(longDateFmt).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val millis = day.atTime(timeState.hour, timeState.minute).atZone(zone).toInstant().toEpochMilli()
                        onSchedule(millis)
                        pickedDate = null
                    },
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Guardar", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { pickedDate = null }) { Text("Cancelar", color = colors.onSurface) } },
            containerColor = colors.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp)
        )
    }
}
