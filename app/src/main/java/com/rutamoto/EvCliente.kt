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
        // Cada parámetro es nombre to tipo; todos son obligatorios.
        fun funcion(nombre: String, desc: String, vararg params: Pair<String, String>) =
            JSONObject().put("name", nombre).put("description", desc).apply {
                if (params.isNotEmpty()) put("parameters", JSONObject().put("type", "OBJECT")
                    .put("properties", JSONObject().also { o -> params.forEach { o.put(it.first, JSONObject().put("type", it.second)) } })
                    .put("required", JSONArray(params.map { it.first })))
            }
        val numero = "numero" to "INTEGER"
        val funciones = JSONArray()
            .put(funcion("buscar_lugares", "Busca gasolineras, comida, talleres, direcciones u otros lugares y los pone en el mapa. Con ruta activa, las categorías se buscan a lo largo de todo el trayecto. Devuelve una lista numerada.", "consulta" to "STRING"))
            .put(funcion("trazar_ruta", "Calcula la ruta al lugar con ese número de la última búsqueda (cambia el destino).", numero))
            .put(funcion("agregar_parada", "Agrega como parada el lugar con ese número de la última búsqueda, sin cambiar el destino.", numero))
            .put(funcion("saltar_parada", "Quita la siguiente parada."))
            .put(funcion("iniciar_navegacion", "Empieza la guía de la ruta ya calculada. Solo si el usuario lo pide."))
            .put(funcion("terminar_navegacion", "Detiene la guía. Solo si el usuario lo pide."))
            .put(funcion("borrar_ruta_actual", "Quita el destino y la ruta. Solo si el usuario lo pide."))
            .put(funcion("bloquear_calle", "Evita una calle, avenida o zona por su nombre y recalcula.", "nombre" to "STRING"))
            .put(funcion("bloquear_adelante", "Evita el tramo que sigue (unos 400 m) y busca otro camino."))
            .put(funcion("quitar_bloqueos", "Quita todas las calles y tramos bloqueados."))
            .put(funcion("reportar_peligro", "Publica un reporte para la comunidad donde está el usuario. Solo si lo pide. tipo debe ser uno de: ${TIPOS_PELIGRO.joinToString(", ")}.", "tipo" to "STRING"))
            .put(funcion("musica", "Controla la música. accion: reproducir, pausar, siguiente o anterior.", "accion" to "STRING"))
            .put(funcion("ajustar", "Prende o apaga una opción. opcion: voz, sin_autopistas, sin_peajes, sin_tierra, modo_guantes, noche_automatica, rumbo_arriba, tarjeta_musica, solo_mapa.", "opcion" to "STRING", "activado" to "BOOLEAN"))
            .put(funcion("cambiar_tema", "tema: auto, oscuro o claro.", "tema" to "STRING"))
            .put(funcion("abrir_pantalla", "Abre una pantalla. pantalla: ajustes, favoritos, musica, historial, moto, peligros, grupo o seguridad.", "pantalla" to "STRING"))
            .put(funcion("guardar", "Guarda en favoritos el destino actual (que: favorito) o la ruta actual (que: ruta).", "que" to "STRING"))
            .put(funcion("ir_a_favorito", "Traza la ruta a un favorito guardado.", "nombre" to "STRING"))
            .put(funcion("centrar_mapa", "Centra el mapa en el usuario."))
            .put(funcion("info_viaje", "Destino, distancia y tiempo restantes y velocidad actual."))
            .put(funcion("trafico_y_accidentes", "Incidentes de tráfico y reportes de peligro a menos de 15 km."))
        val instrucciones = "Eres Ev, asistente de un motociclista dentro de Evening Map. Habla en español de México, natural y muy breve. " +
            "Usa las herramientas para cualquier dato de lugares, rutas o tráfico; nunca los inventes. Si una falla o falta, dilo. " +
            "Cuando te pidan hacer algo en la app, hazlo con la herramienta que corresponda y confirma en una frase." +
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
        val s = vm.ui.value
        fun elegido() = lugares.getOrNull(a.getInt("numero") - 1)
        return when (nombre) {
            "buscar_lugares" -> {
                val yo = s.yo ?: return "Todavía no hay ubicación GPS."
                val q = a.getString("consulta")
                val tipo = Busqueda.tipoBuscado(q)
                val ruta = vm.rutaPorDelante()
                val enRuta = tipo != null && ruta.size > 1
                lugares = when {
                    enRuta -> Net.enRuta(tipo!!.first, ruta)
                    tipo != null -> Net.cercanos(tipo.first, yo).take(8)
                    else -> Net.buscar(q, yo).sortedBy { dist(yo, LatLon(it.lat, it.lon)) }.take(8)
                }.map { if (it.nombre == "Lugar" && tipo != null) it.copy(nombre = tipo.second) else it }
                if (lugares.isEmpty()) return if (enRuta) "No hay ninguno en el trayecto." else "Sin resultados."
                vm.mostrarLugares(lugares)
                (if (enRuta) "A lo largo del trayecto (di solo dos o tres):\n" else "") +
                    lugares.mapIndexed { i, l -> "${i + 1}. ${l.nombre}, en línea recta ${fmtD(dist(yo, LatLon(l.lat, l.lon)))}, ${l.detalle}" }.joinToString("\n")
            }
            "trazar_ruta" -> {
                val l = elegido() ?: return "Primero busca el lugar."
                vm.cerrarCercanos()
                vm.elegirDestino(l)
                "Ruta a ${l.nombre}. " + resumenRuta()
            }
            "agregar_parada" -> {
                val l = elegido() ?: return "Primero busca el lugar."
                vm.mostrarLugares(lugares)
                vm.elegirCercano(lugares.indexOf(l))
                vm.agregarCercano()
                "Parada agregada: ${l.nombre}. " + resumenRuta()
            }
            "saltar_parada" -> if (s.paradas.size <= 1) "No hay paradas que saltar." else { vm.saltarParada(); "Parada quitada." }
            "iniciar_navegacion" -> if (s.rutas.isEmpty()) "No hay ruta calculada." else { vm.empezar(); "Navegación iniciada." }
            "terminar_navegacion" -> { vm.detener(); "Navegación terminada." }
            "borrar_ruta_actual" -> { vm.limpiar(); "Ruta quitada." }
            "bloquear_calle" -> vm.bloquearCalle(a.getString("nombre")).let { if (it.startsWith("Bloqueado") && s.destino != null) it + " " + resumenRuta() else it }
            "bloquear_adelante" -> if (s.rutas.isEmpty()) "No hay ruta activa." else { vm.bloquearAdelante(); resumenRuta() }
            "quitar_bloqueos" -> { vm.quitarBloqueos(); "Bloqueos quitados." }
            "reportar_peligro" -> {
                val tipo = TIPOS_PELIGRO.firstOrNull { Busqueda.limpio(it) == Busqueda.limpio(a.getString("tipo")) }
                    ?: return "Tipo no válido. Opciones: ${TIPOS_PELIGRO.joinToString(", ")}."
                if (s.yo == null) return "Todavía no hay ubicación GPS."
                vm.reportarPeligro(tipo)
                "Reporte de $tipo en proceso de envío."
            }
            "musica" -> {
                val sonando = MediaBridge.estado.value.sonando
                when (a.getString("accion")) {
                    "reproducir" -> if (!sonando) MediaBridge.playPausa()
                    "pausar" -> if (sonando) MediaBridge.playPausa()
                    "siguiente" -> MediaBridge.siguiente()
                    "anterior" -> MediaBridge.anterior()
                    else -> return "Acción desconocida."
                }
                "Listo."
            }
            "ajustar" -> {
                val v = a.getBoolean("activado")
                when (a.getString("opcion")) {
                    "voz" -> vm.setVoz(v)
                    "sin_autopistas" -> vm.setSinAutopistas(v)
                    "sin_peajes" -> vm.setSinPeajes(v)
                    "sin_tierra" -> vm.setSinTierra(v)
                    "modo_guantes" -> vm.setGuantes(v)
                    "noche_automatica" -> vm.setBrilloNoche(v)
                    "rumbo_arriba" -> vm.setRumboArriba(v)
                    "tarjeta_musica" -> vm.setMiniMusica(v)
                    "solo_mapa" -> vm.soloMapa(v)
                    else -> return "Opción desconocida."
                }
                "Listo."
            }
            "cambiar_tema" -> a.getString("tema").let { if (it in listOf("auto", "oscuro", "claro")) { vm.setTema(it); "Listo." } else "Tema desconocido." }
            "abrir_pantalla" -> {
                val p = when (a.getString("pantalla")) {
                    "ajustes" -> Panel.Ajustes
                    "favoritos" -> Panel.Favoritos
                    "musica" -> Panel.Musica
                    "historial" -> Panel.Historial
                    "moto" -> Panel.Moto
                    "peligros" -> Panel.Peligros
                    "grupo" -> Panel.Grupo
                    "seguridad" -> Panel.Seguridad
                    else -> return "No conozco esa pantalla."
                }
                vm.panel(p)
                "Abierta."
            }
            "guardar" -> {
                val d = s.destino ?: return "No hay destino ni ruta que guardar."
                if (a.getString("que") == "ruta") vm.guardarRuta()
                // toggleFavorito también quita: solo se llama si todavía no estaba.
                else if (s.favoritos.none { dist(LatLon(it.lat, it.lon), LatLon(d.lat, d.lon)) < 2 }) vm.toggleFavorito()
                "Guardado."
            }
            "ir_a_favorito" -> {
                val f = s.favoritos.firstOrNull { Busqueda.grupo(a.getString("nombre"), it.nombre, "") <= 1 }
                    ?: return "No encontré ese favorito. Guardados: ${s.favoritos.joinToString(", ") { it.nombre }.ifEmpty { "ninguno" }}."
                vm.elegirDestino(Lugar(f.nombre, f.lat, f.lon, "Favorito", f.tipo))
                "Ruta a ${f.nombre}. " + resumenRuta()
            }
            "centrar_mapa" -> { vm.centrar(); "Listo." }
            "info_viaje" -> {
                val d = s.destino ?: return "No hay destino. Velocidad: ${s.velKmh.toInt()} km/h."
                val falta = if (s.navegando) "Faltan ${fmtKm(s.restKm)}, ${fmtMin(s.restSeg)}." else resumenRuta()
                "Destino: ${d.nombre}. $falta Velocidad: ${s.velKmh.toInt()} km/h."
            }
            "trafico_y_accidentes" -> {
                val yo = s.yo ?: return "Todavía no hay ubicación GPS."
                val reportes = s.peligros.filter { dist(yo, LatLon(it.lat, it.lon)) <= 15000 }
                    .joinToString("; ") { "${it.tipo} a ${fmtD(dist(yo, LatLon(it.lat, it.lon)))}" }
                "Reportes de la comunidad: ${reportes.ifEmpty { "ninguno" }}. Tráfico TomTom: ${trafico(yo)}"
            }
            else -> "Función desconocida."
        }
    }

    /** Espera a que termine el cálculo y resume la ruta elegida. */
    private suspend fun resumenRuta(): String {
        delay(300)
        withTimeoutOrNull(20000) { while (vm.ui.value.calculando) delay(200) }
        val u = vm.ui.value
        val r = u.rutas.getOrNull(u.actual) ?: return "No se pudo calcular la ruta."
        return "${fmtKm(r.km)}, ${fmtMin(r.seg)}, sin tráfico en vivo." + (u.aviso?.let { " Aviso: $it" } ?: "")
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
