package com.rutamoto

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Base64
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/** Las voces de Ev. La elegida suena igual en la conversación y en las indicaciones del mapa. */
const val VOZ_EV = "Puck"
const val VOZ_EV_FEMENINA = "Kore"
private const val FRASE_PRUEBA = "En 200 metros, gira a la derecha."
private const val MODELO_VOZ = "gemini-3.8-flash-tts"

/**
 * Indicaciones y avisos con la voz de Ev (sale por el audio del casco si está conectado).
 * Cada frase se guarda para no volver a pedirla, y las de la guía se piden por adelantado con [preparar].
 * Sin internet, sin clave o si tarda, habla la voz del teléfono.
 */
class Speaker(ctx: Context) {
    private var listo = false
    var activo = true
    var voz = VOZ_EV
    /** De dónde sacar la clave de Gemini. */
    var clave: (suspend () -> String?)? = null
    private lateinit var tts: TextToSpeech
    private val carpeta = File(ctx.applicationContext.cacheDir, "voz_ev").apply { mkdirs() }
    private val descargas = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var cola = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ultima: Job? = null
    private var reproductor: MediaPlayer? = null
    @Volatile private var pausaHasta = 0L
    /** Aparte de [cola]: callar no debe cancelar lo que se está preparando. */
    private val previas = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val enCurso = ConcurrentHashMap<String, Deferred<File?>>()
    /** Por qué sonó la voz del teléfono la última vez. */
    @Volatile private var motivo = ""

    private val atributos = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    init {
        tts = TextToSpeech(ctx.applicationContext) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                tts.setAudioAttributes(atributos)
                tts.language = Locale("es", "MX")
                listo = true
            }
        }
    }

    /** Hay algo sonando o por sonar. */
    fun ocupada() = ultima?.isActive == true

    fun decir(texto: String, interrumpir: Boolean = true, forzar: Boolean = false) {
        if (!(activo || forzar)) return
        if (interrumpir) callar()
        val anterior = ultima
        ultima = cola.launch {
            anterior?.join()
            // Las cuentas regresivas no pueden esperar a la red.
            val audio = if (texto.length < 4) null else pedir(texto)
            if (audio == null || !sonar(audio)) conTelefono(texto)
        }
    }

    /** Pide el audio de una frase antes de necesitarla. */
    fun preparar(texto: String) {
        if (activo && texto.length >= 4) previas.launch { descargar(texto) }
    }

    /** Dice una frase de muestra y, si tuvo que usar la voz del teléfono, avisa por qué. */
    fun probar(avisar: (String) -> Unit) {
        callar()
        pausaHasta = 0
        ultima = cola.launch {
            val audio = pedir(FRASE_PRUEBA, 15_000)
            if (audio == null || !sonar(audio)) {
                avisar("Sonó la voz del teléfono: $motivo.")
                conTelefono(FRASE_PRUEBA)
            }
        }
    }

    /** La descarga de una frase: la guardada, la que ya va en camino o una nueva. */
    private suspend fun descargar(texto: String): Deferred<File?>? {
        val limpio = texto.replace(Regex("(\\d) ?km\\b"), "$1 kilómetros").replace(Regex("(\\d) ?m\\b"), "$1 metros")
        val elegida = voz
        val nombre = MessageDigest.getInstance("SHA-1").digest("$elegida|$limpio".toByteArray()).joinToString("") { "%02x".format(it) }
        val archivo = File(carpeta, "$nombre.wav")
        if (archivo.exists()) return CompletableDeferred<File?>(archivo)
        enCurso[nombre]?.let { return it }
        if (System.currentTimeMillis() < pausaHasta) return null
        val llave = clave?.invoke()?.takeIf { it.isNotBlank() }
        if (llave == null) { motivo = "falta la clave de Gemini (inicia sesión)"; return null }
        // Mientras llegaba la clave, otra llamada pudo empezar la misma descarga.
        enCurso[nombre]?.let { return it }
        val nueva = descargas.async { bajar(limpio, elegida, llave, archivo) }
        enCurso[nombre] = nueva
        nueva.invokeOnCompletion { enCurso.remove(nombre, nueva) }
        return nueva
    }

    private suspend fun pedir(texto: String, espera: Long = 4000): File? {
        val descarga = descargar(texto) ?: return null
        // Si tarda, la descarga sigue y queda lista para la próxima vez.
        val audio = withTimeoutOrNull(espera) { descarga.await() }
        if (audio == null && !descarga.isCompleted) motivo = "Gemini tardó demasiado"
        return audio
    }

    private fun bajar(texto: String, elegida: String, llave: String, destino: File): File? = try {
        val cuerpo = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", texto)))))
            .put("generationConfig", JSONObject()
                .put("responseModalities", JSONArray().put("AUDIO"))
                .put("speechConfig", JSONObject().put("voiceConfig", JSONObject().put("voice", elegida))))
        val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODELO_VOZ:generateContent").openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.doOutput = true
            c.connectTimeout = 5000
            c.readTimeout = 12000
            c.setRequestProperty("x-goog-api-key", llave)
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(cuerpo.toString().toByteArray()) }
            val codigo = c.responseCode
            if (codigo !in 200..299) {
                // Sin cuota por minuto o falla del servidor: pronto se reintenta. Sin acceso: no insistir.
                val pasajero = codigo == 429 || codigo >= 500
                pausaHasta = System.currentTimeMillis() + if (pasajero) 60_000L else 10 * 60_000L
                motivo = if (codigo == 429) "se acabó por ahora la cuota de voz de Gemini" else "Gemini respondió con el error $codigo"
                null
            } else {
                val json = c.inputStream.bufferedReader().use { it.readText() }
                val datos = JSONObject(json).getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                    .getJSONArray("parts").getJSONObject(0).getJSONObject("inlineData").getString("data")
                val temporal = File(destino.path + ".tmp")
                temporal.writeBytes(Base64.decode(datos, Base64.DEFAULT))
                if (temporal.renameTo(destino)) destino else null
            }
        } finally {
            c.disconnect()
        }
    } catch (e: Exception) {
        motivo = "no hubo conexión con Gemini"
        null
    }

    private suspend fun sonar(audio: File): Boolean {
        val p = MediaPlayer()
        reproductor = p
        return try {
            p.setAudioAttributes(atributos)
            p.setDataSource(audio.path)
            p.prepare()
            suspendCancellableCoroutine { sigue ->
                p.setOnCompletionListener { if (sigue.isActive) sigue.resume(true) }
                p.setOnErrorListener { _, _, _ -> if (sigue.isActive) sigue.resume(false); true }
                p.start()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            audio.delete()
            motivo = "no se pudo reproducir el audio"
            false
        } finally {
            p.release()
            if (reproductor === p) reproductor = null
        }
    }

    private suspend fun conTelefono(texto: String) {
        if (!listo) return
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "rutamoto")
        delay(400)
        while (tts.isSpeaking) delay(150)
    }

    fun callar() {
        cola.cancel()
        cola = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        ultima = null
        if (listo) tts.stop()
    }

    fun cerrar() {
        callar()
        previas.cancel()
        descargas.cancel()
        tts.shutdown()
    }
}
