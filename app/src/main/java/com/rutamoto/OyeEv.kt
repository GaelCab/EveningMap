package com.rutamoto

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner

// El reconocedor escribe "Ev" de varias formas.
private val LLAMADO = Regex("\\b(oye|hey|ey|oie)[ ,]+(ev|eve|eb|ef|f|evi|eeb)\\b", RegexOption.IGNORE_CASE)

// El reconocedor de Android le quita el audio a lo que esté sonando: por eso solo se abre en silencio.
private const val SILENCIO_PREVIO = 5000L
/** Última vez que se oyó música u otro audio. Queda fuera de la clase para sobrevivir cuando se vuelve a crear la escucha. */
private var ultimoSonido = -SILENCIO_PREVIO

/** Espera "Oye Ev" mientras la app está al frente y no suena nada. [onLlamado] avisa que ya escucha; [onOrden] entrega lo que se le pidió. */
@Composable
fun OyeEv(activa: Boolean, onLlamado: () -> Unit, onOrden: (String) -> Unit, onFalla: (String) -> Unit) {
    val ctx = LocalContext.current
    val dueno = LocalLifecycleOwner.current
    var alFrente by remember { mutableStateOf(dueno.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(dueno) {
        val o = LifecycleEventObserver { _, _ -> alFrente = dueno.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        dueno.lifecycle.addObserver(o)
        onDispose { dueno.lifecycle.removeObserver(o) }
    }
    val llamado by rememberUpdatedState(onLlamado)
    val orden by rememberUpdatedState(onOrden)
    val falla by rememberUpdatedState(onFalla)
    DisposableEffect(activa && alFrente) {
        val escucha = if (activa && alFrente) Escucha(ctx, { llamado() }, { orden(it) }, { falla(it) }).also { it.empezar() } else null
        onDispose { escucha?.cerrar() }
    }
}

private class Escucha(
    private val ctx: Context,
    private val llamado: () -> Unit,
    private val orden: (String) -> Unit,
    private val falla: (String) -> Unit
) : RecognitionListener {
    private val reloj = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var cerrada = false
    private var esperaHasta = 0L // tras un "Oye Ev" solo, la siguiente frase es la orden
    private var vecesSonando = 0
    private val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val otraVez = Runnable { oir() }

    fun empezar() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { falla("Este teléfono no tiene reconocimiento de voz."); return }
        rec = SpeechRecognizer.createSpeechRecognizer(ctx).also { it.setRecognitionListener(this) }
        oir()
    }

    private fun oir() {
        if (cerrada) return
        val ahora = SystemClock.elapsedRealtime()
        if (MediaBridge.estado.value.sonando || audio.isMusicActive) {
            // Un pitido corto no cuenta: es música (o una indicación) si sigue sonando en la siguiente revisión.
            if (++vecesSonando >= 2) ultimoSonido = ahora
            repetir(700)
            return
        }
        vecesSonando = 0
        // Entre canciones hay huecos: se espera un rato de silencio antes de volver a abrir el micrófono.
        if (ahora - ultimoSonido < SILENCIO_PREVIO) { repetir(1000); return }
        rec?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX"))
    }

    private fun repetir(ms: Long) {
        reloj.removeCallbacks(otraVez)
        if (!cerrada) reloj.postDelayed(otraVez, ms)
    }

    fun cerrar() {
        cerrada = true
        reloj.removeCallbacks(otraVez)
        rec?.destroy()
        rec = null
    }

    override fun onResults(results: Bundle?) {
        if (cerrada) return
        val frase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
        val hallado = LLAMADO.find(frase)
        val resto = hallado?.let { frase.substring(it.range.last + 1).trim(' ', ',', '.') }
        when {
            resto != null && resto.isNotEmpty() -> { esperaHasta = 0; orden(resto) }
            resto != null -> { esperaHasta = SystemClock.elapsedRealtime() + 9000; llamado() }
            frase.isNotEmpty() && SystemClock.elapsedRealtime() < esperaHasta -> { esperaHasta = 0; orden(frase) }
        }
        repetir(300)
    }

    override fun onError(error: Int) {
        if (cerrada) return
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) falla("Falta el permiso del micrófono para \"Oye Ev\".")
        // Silencio o no entendió: vuelve pronto. Red u ocupado: espera más para no gastar batería.
        else repetir(if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) 400 else 3000)
    }

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}
}
