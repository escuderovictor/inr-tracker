package io.github.escuderovictor.inrtracker.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Periodo del historial: este año por defecto y "Ver más" año a año, también por años vacíos. */
class ChartRangeTest {
    private val today = LocalDate.of(2026, 12, 9)
    private val dates = listOf(today, LocalDate.of(2026, 7, 1), LocalDate.of(2023, 2, 15))

    @Test
    fun defaultIsCurrentYear() {
        assertEquals(2026, defaultHistoryYear(dates, today))
        val w = historyWindow(dates, 2026, today)
        assertEquals(LocalDate.of(2026, 1, 1), w.start)
        assertEquals(today, w.endInclusive)
    }

    @Test
    fun currentYearEvenWithoutDataThisYear() {
        assertEquals(2026, defaultHistoryYear(listOf(LocalDate.of(2023, 2, 25)), today))
    }

    @Test
    fun seeMoreGoesYearByYearIncludingEmptyYears() {
        assertEquals(2025, previousYearWithData(dates, 2026))   // 2025 no tiene datos, pero se puede ver
        assertEquals(2023, previousYearWithData(dates, 2024))
        assertNull(previousYearWithData(dates, 2023))           // no hay nada más antiguo
    }
}
