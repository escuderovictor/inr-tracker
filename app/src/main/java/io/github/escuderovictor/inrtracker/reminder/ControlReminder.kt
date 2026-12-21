package io.github.escuderovictor.inrtracker.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import io.github.escuderovictor.inrtracker.MainActivity
import io.github.escuderovictor.inrtracker.R
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Aviso del próximo control: una notificación local X minutos antes de la cita.
 * Todo se programa en el propio móvil (AlarmManager); no hay internet ni cuentas.
 * La cita y la antelación se guardan en las preferencias "settings".
 */
object ControlReminder {
    const val PREFS = "settings"
    const val KEY_NEXT = "next_control_millis"
    const val KEY_REMINDER = "next_control_reminder_min"
    private const val CHANNEL_ID = "next_control"
    private const val NOTIFICATION_ID = 1001
    private const val REQUEST_CODE = 42

    /** Antelaciones que se ofrecen, en minutos. */
    val OPTIONS = listOf(15, 30, 60, 120, 24 * 60)

    fun label(minutes: Int): String = when {
        minutes < 60 -> "$minutes min antes"
        minutes == 24 * 60 -> "1 día antes"
        minutes % 60 == 0 -> "${minutes / 60} ${if (minutes == 60) "hora" else "horas"} antes"
        else -> "$minutes min antes"
    }

    /** Momento del aviso, o null si no hay cita o aviso configurado. */
    fun triggerAt(nextMillis: Long?, minutes: Int?): Long? =
        if (nextMillis == null || minutes == null || minutes <= 0) null else nextMillis - minutes * 60_000L

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Programa (o cancela) la alarma según lo guardado. Se llama al cambiar la cita, el aviso o al reiniciar. */
    fun sync(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = prefs.getLong(KEY_NEXT, -1L).takeIf { it > 0 }
        val minutes = prefs.getInt(KEY_REMINDER, 0).takeIf { it > 0 }
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context)
        alarm.cancel(pi)
        val at = triggerAt(next, minutes) ?: return
        if (at <= System.currentTimeMillis()) return   // ese aviso ya habría pasado
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        if (exact) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    /** Texto de la notificación según cuándo sea la cita. */
    internal fun message(next: LocalDateTime, now: LocalDateTime = LocalDateTime.now()): String {
        val time = next.format(DateTimeFormatter.ofPattern("HH:mm", Locale("es", "ES")))
        val day = next.toLocalDate()
        return when (day) {
            now.toLocalDate() -> "Hoy tienes tu control de INR a las $time"
            now.toLocalDate().plusDays(1) -> "Mañana tienes tu control de INR a las $time"
            else -> "Tu control de INR es el ${day.format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale("es", "ES")))} a las $time"
        }
    }

    fun notify(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = prefs.getLong(KEY_NEXT, -1L).takeIf { it > 0 } ?: return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Próximo control", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Aviso antes de tu próximo control de INR"
            }
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = message(LocalDateTime.ofInstant(Instant.ofEpochMilli(next), ZoneId.systemDefault()))
        val notification = android.app.Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Próximo control de INR")
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(android.app.Notification.CATEGORY_REMINDER)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}

/** Recibe la alarma y muestra el aviso. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ControlReminder.notify(context)
}

/** Las alarmas se borran al reiniciar el móvil o al actualizar la app: se vuelven a programar. */
class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ControlReminder.sync(context)
}
