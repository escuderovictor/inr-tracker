package io.github.escuderovictor.inrtracker.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class ControlReminderTest {
    private val now = LocalDateTime.of(2026, 12, 11, 8, 0)

    @Test
    fun labels() {
        assertEquals("15 min antes", ControlReminder.label(15))
        assertEquals("1 hora antes", ControlReminder.label(60))
        assertEquals("2 horas antes", ControlReminder.label(120))
        assertEquals("1 día antes", ControlReminder.label(24 * 60))
    }

    @Test
    fun triggerTime() {
        assertEquals(1_000_000L - 30 * 60_000L, ControlReminder.triggerAt(1_000_000L, 30))
        assertNull(ControlReminder.triggerAt(null, 30))
        assertNull(ControlReminder.triggerAt(1_000_000L, null))
    }

    @Test
    fun messages() {
        assertEquals("Hoy tienes tu control de INR a las 10:30", ControlReminder.message(LocalDateTime.of(2026, 12, 11, 10, 30), now))
        assertEquals("Mañana tienes tu control de INR a las 09:00", ControlReminder.message(LocalDateTime.of(2026, 12, 12, 9, 0), now))
        assertEquals("Tu control de INR es el 20 de diciembre a las 11:15", ControlReminder.message(LocalDateTime.of(2026, 12, 20, 11, 15), now))
    }
}
