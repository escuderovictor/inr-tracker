package io.github.escuderovictor.inrtracker.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class NextControlTextTest {
    private val now = LocalDateTime.of(2026, 12, 9, 8, 0)

    @Test
    fun today() {
        val t = nextControlText(LocalDateTime.of(2026, 12, 9, 10, 30), now)
        assertEquals("Hoy tienes tu próximo control a las 10:30", t.title)
        assertTrue(t.isToday)
    }

    @Test
    fun tomorrow() {
        assertEquals("Mañana a las 09:05", nextControlText(LocalDateTime.of(2026, 12, 10, 9, 5), now).title)
    }

    @Test
    fun laterThisMonth() {
        val t = nextControlText(LocalDateTime.of(2026, 12, 15, 11, 0), now)
        assertEquals("Martes 15 de diciembre · 11:00", t.title)
        assertEquals("Dentro de 6 días", t.subtitle)
    }

    @Test
    fun pastAndEmpty() {
        assertTrue(nextControlText(LocalDateTime.of(2026, 12, 1, 9, 0), now).title.startsWith("Tu control era el"))
        assertEquals("Sin próximo control", nextControlText(null, now).title)
    }
}
