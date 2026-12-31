package com.rutamoto

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

/** Voz del teléfono para indicaciones y avisos (sale por el audio del casco si está conectado). */
class Speaker(ctx: Context) {
    private var listo = false
    var activo = true
    private lateinit var tts: TextToSpeech
    private val guardado = ctx.applicationContext.getSharedPreferences("voz", Context.MODE_PRIVATE)
    private var serie = 0

    /** Hay algo sonando: una indicación o Ev. */
    fun ocupada() = listo && tts.isSpeaking

    /** Voces en español instaladas que funcionan sin internet, primero las de México. */
    fun voces(): List<Voice> = if (!listo) emptyList() else try {
        tts.voices.orEmpty()
            .filter { it.locale.language == "es" && !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features }
            .sortedWith(compareBy<Voice> { if (it.locale.country == "MX") 0 else if (it.locale.country == "US") 1 else 2 }.thenBy { it.name })
    } catch (e: Exception) {
        emptyList()
    }

    fun vozElegida(): String = guardado.getString("nombre", "") ?: ""

    /** La misma voz para las indicaciones y para Ev. */
    fun elegirVoz(v: Voice) {
        tts.voice = v
        guardado.edit().putString("nombre", v.name).apply()
    }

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
                voces().firstOrNull { it.name == vozElegida() }?.let { tts.voice = it }
            }
        }
    }

    fun decir(texto: String, interrumpir: Boolean = true, forzar: Boolean = false) {
        if (!(activo || forzar) || !listo) return
        val modo = if (interrumpir) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts.speak(texto, modo, null, "rutamoto${serie++}")
    }

    fun callar() {
        tts.stop()
    }

    fun cerrar() {
        tts.shutdown()
    }
}
