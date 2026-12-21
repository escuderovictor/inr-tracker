package io.github.escuderovictor.inrtracker.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/** Cuánto se aleja un valor de INR del rango objetivo. */
enum class Severity {
    /** Dentro del rango. */
    IN_RANGE,
    /** Fuera del rango hasta [TargetRange.MILD_LIMIT] (p. ej. 3,6–4,5 con objetivo 2,5–3,5). */
    MILD,
    /** Fuera del rango más de [TargetRange.MILD_LIMIT]. */
    SEVERE
}

/** Rango terapéutico objetivo. Editable por el usuario (manteniendo pulsado «Objetivo»). */
data class TargetRange(val min: Double = DEFAULT_MIN, val max: Double = DEFAULT_MAX) {

    operator fun contains(v: Double) = v in min..max

    fun isHigh(v: Double) = v > max
    fun isLow(v: Double) = v < min

    /** Distancia fuera del rango (0 si está dentro), redondeada a décimas para evitar errores de coma flotante. */
    fun deviation(v: Double): Double {
        val d = when {
            v > max -> v - max
            v < min -> min - v
            else -> 0.0
        }
        return (d * 10).roundToInt() / 10.0
    }

    fun severity(v: Double): Severity = when (val d = deviation(v)) {
        0.0 -> if (v in this) Severity.IN_RANGE else Severity.MILD
        else -> if (d <= MILD_LIMIT) Severity.MILD else Severity.SEVERE
    }

    /** Color de estado del valor: verde, rojizo pastel o rojo intenso. */
    fun color(v: Double): Color = InrColors.forSeverity(severity(v))

    /** Etiqueta corta del estado. */
    fun label(v: Double) = when {
        isHigh(v) -> "Alto"
        isLow(v) -> "Bajo"
        else -> "En rango"
    }

    companion object {
        const val DEFAULT_MIN = 2.5
        const val DEFAULT_MAX = 3.5
        /** Hasta esta desviación fuera del rango se considera "leve" (rojizo pastel). */
        const val MILD_LIMIT = 1.0
    }
}

/** Rango objetivo actual, disponible en toda la interfaz. */
val LocalTarget = compositionLocalOf { TargetRange() }
