package io.github.escuderovictor.inrtracker.ui

import android.content.Context
import io.github.escuderovictor.inrtracker.food.FoodParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Registro, solo en el móvil, de las palabras dictadas o escritas que la app no ha entendido,
 * con cuántas veces han aparecido. Sirve para saber qué alimentos faltan (o qué entiende mal
 * el dictado) y enseñárselos. Nunca sale del teléfono.
 */
object UnknownWords {
    private const val PREFS = "food_unknown_words"
    private const val MAX_WORDS = 200

    private val _words = MutableStateFlow<Map<String, Int>>(emptyMap())
    /** Palabra no reconocida → veces que ha aparecido. */
    val words: StateFlow<Map<String, Int>> = _words.asStateFlow()
    private var loaded = false

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        _words.value = prefs(context).all.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap()
    }

    /** Suma una aparición de cada trozo no entendido de una frase. */
    fun record(context: Context, unknown: List<String>) {
        load(context)
        val clean = unknown.map { FoodParser.normalize(it).trim() }.filter { it.length >= 2 }.distinct()
        if (clean.isEmpty()) return
        val current = _words.value.toMutableMap()
        clean.forEach { current[it] = (current[it] ?: 0) + 1 }
        // Si crece demasiado, se quedan las más repetidas
        val kept = if (current.size <= MAX_WORDS) current
        else current.entries.sortedByDescending { it.value }.take(MAX_WORDS).associate { it.key to it.value }
        prefs(context).edit().clear().apply {
            kept.forEach { (k, v) -> putInt(k, v) }
        }.apply()
        _words.value = kept
    }

    /** Quita una palabra (p. ej. cuando el usuario ya le ha enseñado a la app qué significa). */
    fun forget(context: Context, word: String) {
        load(context)
        val w = FoodParser.normalize(word).trim()
        if (w !in _words.value) return
        prefs(context).edit().remove(w).apply()
        _words.value = _words.value - w
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
        _words.value = emptyMap()
        loaded = true
    }
}
