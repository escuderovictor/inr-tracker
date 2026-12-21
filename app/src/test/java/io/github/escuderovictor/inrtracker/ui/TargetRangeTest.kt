package io.github.escuderovictor.inrtracker.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetRangeTest {
    private val t = TargetRange(2.5, 3.5)

    @Test
    fun inRange_includesLimits() {
        listOf(2.5, 3.0, 3.5).forEach { assertEquals("valor $it", Severity.IN_RANGE, t.severity(it)) }
    }

    @Test
    fun upToOneOutside_isMild() {
        // Por encima: 3,6 … 4,5 ; por debajo: 2,4 … 1,5
        listOf(3.6, 4.0, 4.5, 2.4, 2.0, 1.5).forEach { assertEquals("valor $it", Severity.MILD, t.severity(it)) }
    }

    @Test
    fun moreThanOneOutside_isSevere() {
        listOf(4.6, 6.0, 10.0, 1.4, 1.0, 0.5).forEach { assertEquals("valor $it", Severity.SEVERE, t.severity(it)) }
    }

    @Test
    fun customRange_movesThresholds() {
        val c = TargetRange(2.0, 3.0)
        assertEquals(Severity.IN_RANGE, c.severity(2.0))
        assertEquals(Severity.MILD, c.severity(4.0))
        assertEquals(Severity.SEVERE, c.severity(4.1))
        assertEquals(Severity.MILD, c.severity(1.0))
        assertEquals(Severity.SEVERE, c.severity(0.9))
    }
}
