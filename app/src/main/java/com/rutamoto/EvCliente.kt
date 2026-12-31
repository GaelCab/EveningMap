package com.rutamoto

import android.annotation.SuppressLint
import android.media.*
import android.media.audiofx.AcousticEchoCanceler
import android.util.Base64
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.*
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val MODELO = "models/gemini-4-live"

enum class EstadoEv(val texto: String) { REPOSO("En reposo"), ESCUCHA("Te escucho"), PIENSA("Pensando…"), RESPONDE("Respondiendo") }

/** Gestos breves del gatito que pisan la animación del estado un momento. */
enum class AnimoEv { FELIZ, SORPRENDIDO, TRISTE }

/** Sesión de Ev con Gemini Live: voz, texto y herramientas que usan los datos reales de la app. */
class EvCliente(private val vm: AppVM) {
    val estado = MutableStateFlow(EstadoEv.REPOSO)
    val chat = MutableStateFlow(listOf<Pair<Boolean, String>>()) // true = tú
    val microfono = MutableStateFlow(false)
    val animo = MutableStateFlow<AnimoEv?>(null)
    var claveGemini = ""
    var claveTomTom = ""

    private val http = OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).build()
    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    @Volatile private var ws: WebSocket? = null
    @Volatile private var listo = false
    @Volatile private var turnoTerminado = true
    private var pendiente: String? = null
    private var lugares = emptyList<Lugar>()
    private var ultimoTuyo: Boolean? = null
    private val cola = LinkedBlockingQueue<ByteArray>()
    private var altavoz: Thread? = null

    private fun anotar(tu: Boolean, t: String) {
        if (t.isEmpty()) return
        val l = chat.value
        chat.value = (if (ultimoTuyo == tu && l.isNotEmpty()) l.dropLast(1) + (tu to l.last().second + t) else l + (tu to t)).takeLast(40)
        ultimoTuyo = tu
    }

    private fun aviso(t: String) { ultimoTuyo = null; anotar(false, t); ultimoTuyo = null }
    fun avisar(t: String) { aviso(t); gesticular(AnimoEv.TRISTE) }
    private fun gesticular(a: AnimoEv) {
        animo.value = a
        ambito.launch { delay(3500); if (animo.value == a) animo.value = null }
    }
    private fun base() = if (microfono.value) EstadoEv.ESCUCHA else EstadoEv.REPOSO

    private fun conectar() {
        if (ws != null) return
        val pedido = Request.Builder()
            .url("wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent")
            .header("x-goog-api-key", claveGemini).build()
        ws = http.newWebSocket(pedido, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) { webSocket.send(configuracion()) }
            override fun onMessage(webSocket: WebSocket, text: String) { if (webSocket === ws) recibir(text) }
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) { if (webSocket === ws) recibir(bytes.utf8()) }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                fin(webSocket, "Sesión terminada ($code). $reason")
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                fin(webSocket, "Sin conexión con Gemini: " + (response?.let { "${it.code} ${it.message}" } ?: t.message))
            }
        })
    }

    private fun fin(s: WebSocket, motivo: String) {
        ambito.launch {
            if (s !== ws) return@launch
            cerrar()
            aviso(motivo)
            gesticular(AnimoEv.TRISTE)
        }
    }

    fun cerrar() {
        microfono.value = false
        listo = false
        pendiente = null
        ws?.close(1000, null)
        ws = null
        cola.clear()
        altavoz?.interrupt()
        altavoz = null
        estado.value = EstadoEv.REPOSO
    }

    private fun configuracion(): String {
        fun funcion(nombre: String, desc: String, param: String? = null, tipo: String = "STRING") =
            JSONObject().put("name", nombre).put("description", desc).apply {
                if (param != null) put("parameters", JSONObject().put("type", "OBJECT")
                    .put("properties", JSONObject().put(param, JSONObject().put("type", tipo)))
                    .put("required", JSONArray().put(param)))
            }
        val funciones = JSONArray()
            .put(funcion("buscar_lugares", "Busca restaurantes, gasolineras, talleres, direcciones u otros lugares cerca del usuario. Devuelve una lista numerada.", "consulta"))
            .put(funcion("trazar_ruta", "Calcula la ruta al lugar con ese número de la última búsqueda.", "numero", "INTEGER"))
            .put(funcion("iniciar_navegacion", "Empieza la guía de la ruta ya calculada. Solo si el usuario lo pide."))
            .put(funcion("terminar_navegacion", "Detiene la guía. Solo si el usuario lo pide."))
            .put(funcion("trafico_y_accidentes", "Incidentes de tráfico y reportes de peligro a menos de 15 km."))
        val instrucciones = "Eres Ev, asistente de un motociclista dentro de Evening Map. Habla en español de México, natural y muy breve. " +
            "Usa las herramientas para cualquier dato de lugares, rutas o tráfico; nunca los inventes. Si una falla o falta, dilo." +
            vm.ui.value.nombre.filter { it.isLetterOrDigit() || it == ' ' }.trim().let {
                if (it.isBlank()) "" else " El usuario se llama $it; háblale por su nombre de vez en cuando."
            }
        return JSONObject().put("setup", JSONObject()
            .put("model", MODELO)
            .put("generationConfig", JSONObject().put("responseModalities", JSONArray().put("AUDIO")))
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instrucciones))))
            .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", funciones)))
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())).toString()
    }

    private fun entrada(o: JSONObject) { ws?.send(JSONObject().put("realtimeInput", o).toString()) }

    fun escribir(t: String) {
        ultimoTuyo = null
        anotar(true, t)
        ultimoTuyo = null
        estado.value = EstadoEv.PIENSA
        if (listo) entrada(JSONObject().put("text", t)) else { pendiente = t; conectar() }
    }

    private fun recibir(texto: String) {
        try {
            val m = JSONObject(texto)
            if (m.has("setupComplete")) {
                listo = true
                pendiente?.let { entrada(JSONObject().put("text", it)) }
                pendiente = null
                return
            }
            m.optJSONObject("toolCall")?.optJSONArray("functionCalls")?.let { llamadas ->
                estado.value = EstadoEv.PIENSA
                gesticular(AnimoEv.SORPRENDIDO)
                val origen = ws
                ambito.launch {
                    val res = JSONArray()
                    for (i in 0 until llamadas.length()) {
                        val f = llamadas.getJSONObject(i)
                        val r = try { usar(f.getString("name"), f.optJSONObject("args") ?: JSONObject()) }
                        catch (e: CancellationException) { throw e }
                        catch (e: Exception) { "Error: el servicio no respondió." }
                        res.put(JSONObject().put("id", f.optString("id")).put("name", f.getString("name")).put("response", JSONObject().put("result", r)))
                    }
                    origen?.send(JSONObject().put("toolResponse", JSONObject().put("functionResponses", res)).toString())
                }
            }
            val c = m.optJSONObject("serverContent") ?: return
            if (c.optBoolean("interrupted")) cola.clear()
            c.optJSONObject("inputTranscription")?.let { anotar(true, it.optString("text")) }
            c.optJSONObject("outputTranscription")?.let { anotar(false, it.optString("text")) }
            c.optJSONObject("modelTurn")?.optJSONArray("parts")?.let { p ->
                for (i in 0 until p.length()) {
                    val datos = p.getJSONObject(i).optJSONObject("inlineData")?.optString("data") ?: continue
                    turnoTerminado = false
                    estado.value = EstadoEv.RESPONDE
                    reproducir(Base64.decode(datos, Base64.DEFAULT))
                }
            }
            if (c.optBoolean("turnComplete")) {
                turnoTerminado = true
                ultimoTuyo = null
                gesticular(AnimoEv.FELIZ)
                if (cola.isEmpty()) estado.value = base()
            }
        } catch (e: Exception) {
            aviso("Respuesta no reconocida de Gemini.")
        }
    }

    private fun reproducir(pcm: ByteArray) {
        cola.put(pcm)
        if (altavoz?.isAlive == true) return
        altavoz = thread {
            val pista = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(24000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(24000).build()
            try {
                pista.play()
                while (true) {
                    val b = cola.poll(400, TimeUnit.MILLISECONDS)
                    if (b != null) pista.write(b, 0, b.size)
                    else if (turnoTerminado && estado.value == EstadoEv.RESPONDE) estado.value = base()
                }
            } catch (e: InterruptedException) {
            } finally {
                pista.release()
            }
        }
    }

    /** Llamar solo con el permiso de micrófono ya concedido. */
    @SuppressLint("MissingPermission")
    fun alternarMicrofono() {
        if (microfono.value) {
            microfono.value = false
            entrada(JSONObject().put("audioStreamEnd", true))
            estado.value = EstadoEv.PIENSA.takeIf { !turnoTerminado } ?: EstadoEv.REPOSO
            return
        }
        conectar()
        microfono.value = true
        estado.value = EstadoEv.ESCUCHA
        thread {
            var grabadora: AudioRecord? = null
            var eco: AcousticEchoCanceler? = null
            try {
                val g = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 12800)
                grabadora = g
                if (AcousticEchoCanceler.isAvailable()) eco = AcousticEchoCanceler.create(g.audioSessionId)?.apply { enabled = true }
                g.startRecording()
                val trozo = ByteArray(3200)
                while (microfono.value) {
                    val n = g.read(trozo, 0, trozo.size)
                    if (n <= 0) break
                    if (listo) entrada(JSONObject().put("audio", JSONObject()
                        .put("data", Base64.encodeToString(trozo, 0, n, Base64.NO_WRAP)).put("mimeType", "audio/pcm;rate=16000")))
                }
            } catch (e: Exception) {
                ambito.launch { aviso("No pude usar el micrófono."); gesticular(AnimoEv.TRISTE) }
            } finally {
                microfono.value = false
                eco?.release()
                grabadora?.release()
            }
        }
    }

    private suspend fun usar(nombre: String, a: JSONObject): String {
        val yo = vm.ui.value.yo ?: return "Todavía no hay ubicación GPS."
        return when (nombre) {
            "buscar_lugares" -> {
                val q = a.getString("consulta")
                val tipo = Busqueda.tipoBuscado(q)
                lugares = (if (tipo != null) Net.cercanos(tipo.first, yo) else Net.buscar(q, yo).sortedBy { dist(yo, LatLon(it.lat, it.lon)) }).take(5)
                if (lugares.isEmpty()) "Sin resultados." else lugares.mapIndexed { i, l -> "${i + 1}. ${l.nombre}, ${fmtD(dist(yo, LatLon(l.lat, l.lon)))}, ${l.detalle}" }.joinToString("\n")
            }
            "trazar_ruta" -> {
                val l = lugares.getOrNull(a.getInt("numero") - 1) ?: return "Primero busca el lugar."
                vm.elegirDestino(l)
                delay(300)
                withTimeoutOrNull(20000) { while (vm.ui.value.calculando) delay(200) }
                val r = vm.ui.value.rutas.firstOrNull() ?: return "No se pudo calcular la ruta."
                "Ruta a ${l.nombre}: ${fmtKm(r.km)}, ${fmtMin(r.seg)}. Tiempo sin tráfico en vivo."
            }
            "iniciar_navegacion" -> if (vm.ui.value.rutas.isEmpty()) "No hay ruta calculada." else { vm.empezar(); "Navegación iniciada." }
            "terminar_navegacion" -> { vm.detener(); "Navegación terminada." }
            "trafico_y_accidentes" -> {
                val reportes = vm.ui.value.peligros.filter { dist(yo, LatLon(it.lat, it.lon)) <= 15000 }
                    .joinToString("; ") { "${it.tipo} a ${fmtD(dist(yo, LatLon(it.lat, it.lon)))}" }
                "Reportes de la comunidad: ${reportes.ifEmpty { "ninguno" }}. Tráfico TomTom: ${trafico(yo)}"
            }
            else -> "Función desconocida."
        }
    }

    private suspend fun trafico(p: LatLon): String = withContext(Dispatchers.IO) {
        if (claveTomTom.isBlank()) return@withContext "no configurado (falta la clave de TomTom)."
        try {
            val campos = "%7Bincidents%7Bproperties%7Bevents%7Bdescription%7D,from,to,delay%7D%7D%7D"
            val json = URL("https://api.tomtom.com/traffic/services/5/incidentDetails?key=$claveTomTom" +
                "&bbox=${p.lon - 0.14},${p.lat - 0.13},${p.lon + 0.14},${p.lat + 0.13}&fields=$campos&language=es-ES&timeValidityFilter=present")
                .openConnection().apply { connectTimeout = 6000; readTimeout = 8000 }.getInputStream().bufferedReader().use { it.readText() }
            val l = JSONObject(json).getJSONArray("incidents")
            (0 until minOf(l.length(), 8)).joinToString("; ") {
                val x = l.getJSONObject(it).getJSONObject("properties")
                x.getJSONArray("events").optJSONObject(0)?.optString("description") + " de " + x.optString("from") + " a " + x.optString("to") +
                    ", demora ${x.optInt("delay") / 60} min"
            }.ifEmpty { "sin incidentes reportados." }
        } catch (e: Exception) {
            "no disponible en este momento."
        }
    }
}
