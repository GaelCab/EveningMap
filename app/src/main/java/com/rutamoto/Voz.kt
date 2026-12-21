package com.rutamoto

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Voz del teléfono para indicaciones y avisos (sale por el audio del casco si está conectado). */
class Speaker(ctx: Context) {
    private var listo = false
    var activo = true
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(ctx.applicationContext) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                tts.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                tts.language = Locale("es", "MX")
                listo = true
            }
        }
    }

    fun decir(texto: String, interrumpir: Boolean = true, forzar: Boolean = false) {
        if (!(activo || forzar) || !listo) return
        val modo = if (interrumpir) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts.speak(texto, modo, null, "rutamoto")
    }

    fun callar() {
        tts.stop()
    }

    fun cerrar() {
        tts.shutdown()
    }
}
