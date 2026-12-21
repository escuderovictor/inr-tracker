package io.github.escuderovictor.inrtracker.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Dictado por voz con el reconocimiento del propio móvil.
 *
 * Usa el reconocedor "en el dispositivo" de Android (sin conexión) cuando está disponible; si no,
 * el reconocedor del sistema pidiendo preferentemente el modo sin conexión. La app no tiene permiso
 * de internet, así que el texto dictado no sale de ella.
 */
class VoiceInput(private val context: Context) {

    /** ¿Escuchando ahora mismo? */
    var listening by mutableStateOf(false)
        private set

    /** Nivel de voz aproximado (0–1), para animar el micrófono. */
    var level by mutableStateOf(0f)
        private set

    /** Texto reconocido hasta el momento (parcial mientras se habla, final al terminar). */
    var text by mutableStateOf("")
        private set

    /** Mensaje de error para el usuario, o null. */
    var error by mutableStateOf<String?>(null)
        private set

    /** Otras transcripciones posibles de lo último dictado (ya con lo anterior delante), por si la elegida no era. */
    var alternatives by mutableStateOf<List<String>>(emptyList())
        private set

    /**
     * Elige la mejor transcripción entre las que devuelve el reconocedor (la que mejor se entiende).
     * Por defecto, la primera.
     */
    var chooser: (List<String>) -> String = { it.first() }

    /** Vocabulario que se espera oír (nombres de alimentos y unidades), para orientar al reconocedor. */
    var vocabulary: List<String> = emptyList()

    /** true si se está usando el reconocedor 100 % en el dispositivo. */
    val onDevice: Boolean =
        Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    val available: Boolean = onDevice || SpeechRecognizer.isRecognitionAvailable(context)

    private var recognizer: SpeechRecognizer? = null
    private var prefix = ""
    /** Se desactiva sola si el reconocedor del móvil no admite la orientación por vocabulario. */
    private var useBiasing = true

    private fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        // Varias transcripciones posibles: luego se queda la que mejor se entiende
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        // Android 13+: orienta el reconocimiento hacia el vocabulario de comidas
        if (Build.VERSION.SDK_INT >= 33 && useBiasing && vocabulary.isNotEmpty()) {
            putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, ArrayList(vocabulary))
        }
        // Deja hablar con pausas naturales sin cortar enseguida
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
    }

    /**
     * Empieza a escuchar. Lo dictado se añade a [existing] (así se puede dictar en varias veces).
     */
    fun start(existing: String = "") {
        if (!available) {
            error = "Este móvil no tiene reconocimiento de voz disponible. Puedes escribirlo a mano."
            return
        }
        stop()
        error = null
        alternatives = emptyList()
        prefix = existing.trim().let { if (it.isEmpty()) "" else "$it " }
        text = existing
        val r = if (onDevice) SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        else SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { level = 0f }
            override fun onPartialResults(partialResults: Bundle?) {
                best(partialResults)?.let { text = prefix + it }
            }
            override fun onResults(results: Bundle?) {
                val all = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.filter { it.isNotBlank() }?.distinct().orEmpty()
                if (all.isNotEmpty()) {
                    val chosen = runCatching { chooser(all) }.getOrDefault(all.first())
                    text = prefix + chosen
                    alternatives = all.filter { it != chosen }.take(3).map { prefix + it }
                }
                finish()
            }
            override fun onError(code: Int) {
                val recoverable = code == SpeechRecognizer.ERROR_CLIENT ||
                    code == SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT ||
                    code == SpeechRecognizer.ERROR_SERVER
                if (useBiasing && vocabulary.isNotEmpty() && recoverable && text == prefix.trim()) {
                    // Probablemente no admite el vocabulario: se reintenta sin él, sin molestar al usuario
                    useBiasing = false
                    finish()
                    start(prefix)
                    return
                }
                error = messageFor(code, r)
                finish()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        listening = true
        r.startListening(intent())
    }

    /** Deja de escuchar; lo reconocido hasta ahora se queda en [text]. */
    fun stop() {
        recognizer?.stopListening()
        recognizer?.destroy()
        recognizer = null
        listening = false
        level = 0f
    }

    fun clearError() { error = null }

    fun clearAlternatives() { alternatives = emptyList() }

    private fun finish() {
        listening = false
        level = 0f
        recognizer?.destroy()
        recognizer = null
    }

    private fun best(b: Bundle?): String? =
        b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    private fun messageFor(code: Int, r: SpeechRecognizer): String? = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            if (text.isBlank()) "No te he oído. Toca el micrófono y vuelve a intentarlo." else null
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Falta el permiso del micrófono."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
            // Pide al sistema que descargue el español para usarlo sin conexión
            if (Build.VERSION.SDK_INT >= 33) runCatching { r.triggerModelDownload(intent()) }
            "Falta el idioma español para el dictado sin conexión. Se ha pedido su descarga al sistema; inténtalo en unos minutos."
        }
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El reconocimiento de voz está ocupado. Inténtalo de nuevo."
        SpeechRecognizer.ERROR_AUDIO -> "No se pudo usar el micrófono."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
            "El dictado sin conexión no está disponible en este móvil. Puedes escribirlo a mano."
        else -> "No se pudo reconocer la voz (código $code)."
    }

    fun release() = stop()
}

@Composable
fun rememberVoiceInput(): VoiceInput {
    val context = LocalContext.current
    val voice = remember { VoiceInput(context.applicationContext) }
    DisposableEffect(voice) { onDispose { voice.release() } }
    return voice
}
