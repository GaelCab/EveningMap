package com.rutamoto

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min

enum class Panel { Ninguno, Musica, Favoritos, Ajustes, Apps, Detalles, Icono, Grupo, Peligros, Seguridad, AppsMusica, Moto, Parada, Historial, Ev }

data class AvisoApp(val id: Long, val app: String, val titulo: String, val texto: String)

data class Ui(
    val yo: LatLon? = null,
    val rumbo: Float = 0f,
    val velKmh: Float = 0f,
    val destino: Lugar? = null,
    val sugerencias: List<Lugar> = emptyList(),
    val buscando: Boolean = false,
    val calculando: Boolean = false,
    val rutas: List<Ruta> = emptyList(),
    val actual: Int = 0,
    val navegando: Boolean = false,
    val sig: Int = 1,
    val distSig: Double = 0.0,
    val restKm: Double = 0.0,
    val restSeg: Double = 0.0,
    val recientes: List<Favorito> = emptyList(),
    val limiteVel: Int = 0,
    val bloqueos: List<LatLon> = emptyList(),
    val cercanos: List<Lugar> = emptyList(),
    val elegido: Int = -1,
    val cercanosN: Int = 0,
    val verCategorias: Boolean = false,
    val alerta: Peligro? = null,
    val alertaDist: Int = 0,
    val musicaApp: String = "",
    val evActivo: Boolean = true,
    val evVoz: Boolean = false,
    val vozFemenina: Boolean = false,
    val miniMusica: Boolean = true,
    /** El reproductor está minimizado: solo queda el botón de la nota. */
    val musicaChica: Boolean = false,
    val tramos: List<List<LatLon>> = emptyList(),
    val tramoModo: Boolean = false,
    val tramoA: LatLon? = null,
    val evitando: Boolean = false,
    val siguiendo: Boolean = true,
    val soloMapa: Boolean = false,
    val panel: Panel = Panel.Ninguno,
    val aviso: String? = null,
    val avisos: List<AvisoApp> = emptyList(),
    val centrarN: Int = 0,
    val ajusteN: Int = 0,
    val tema: String = "auto",
    val voz: Boolean = true,
    val rumboArriba: Boolean = true,
    val sinAutopistas: Boolean = false,
    val sinPeajes: Boolean = false,
    val sinTierra: Boolean = true,
    val avisosOn: Boolean = false,
    val avisosVoz: Boolean = false,
    val apps: Set<String> = emptySet(),
    val accesoAvisos: Boolean = false,
    val favoritos: List<Favorito> = emptyList(),
    val mapaTipo: String = "relieve",
    val icono: String = "flecha",
    val colorIcono: Int = 0,
    val nombre: String = "",
    val grupo: String = "",
    val grupoConectado: Boolean = false,
    val codigoInvitado: String = "",
    val rutasGuardadas: List<RutaGuardada> = emptyList(),
    val miembros: List<Miembro> = emptyList(),
    val peligros: List<Peligro> = emptyList(),
    val paradas: List<Lugar> = emptyList(),
    val rodadaOn: Boolean = false,
    val rutaComp: RutaComp? = null,
    val contactos: List<Contacto> = emptyList(),
    val choqueOn: Boolean = false,
    val cuentaChoque: Int = -1,
    val simulacro: Boolean = false,
    val guantes: Boolean = false,
    val brilloNoche: Boolean = true,
    val rendimiento: Float = 0f,
    val tanque: Float = 12f,
    val kmCarga: Float = 0f,
    val rendimientoMedido: Float = 0f,
    val pruebaLitros: Float = 0f,
    val pruebaKm: Float = 0f,
    /** Lo que falta por recorrer de [restoDe], para no dibujar lo ya andado. */
    val resto: List<LatLon> = emptyList(),
    val restoDe: Ruta? = null,
    /** Kilómetros totales y hora de salida del viaje, para la barra de avance. */
    val kmViaje: Double = 0.0,
    val salida: Long = 0L,
    val viajeA: Lugar? = null,
    val distParada: Double = 0.0,
    val litros: Float = 12f,
    val gasolinaCorta: String? = null,
    val resumen: Recorrido? = null,
    val recorridos: List<Recorrido> = emptyList(),
    /** Recorrido que se está viendo en el historial (su hora de inicio); 0 es la lista. */
    val recorridoAbierto: Long = 0L,
    /** Grabación pedida a mano. */
    val grabando: Boolean = false,
    /** Hay un recorrido sin cerrar. */
    val enCurso: Boolean = false,
    val versionNueva: String? = null,
    val errorRuta: String? = null
)

class AppVM(private val app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    val habla = Speaker(app)
    private val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _ui = MutableStateFlow(
        Ui(
            tema = prefs.tema,
            voz = prefs.voz,
            rumboArriba = prefs.rumboArriba,
            sinAutopistas = prefs.sinAutopistas,
            sinPeajes = prefs.sinPeajes,
            sinTierra = prefs.sinTierra,
            avisosOn = prefs.avisosOn,
            avisosVoz = prefs.avisosVoz,
            apps = prefs.apps,
            favoritos = prefs.favoritos,
            mapaTipo = prefs.mapaTipo,
            musicaApp = prefs.musicaApp,
            evActivo = prefs.evActivo,
            evVoz = prefs.evVoz,
            vozFemenina = prefs.vozFemenina,
            miniMusica = prefs.miniMusica,
            rutasGuardadas = prefs.rutasGuardadas,
            recientes = prefs.recientes,
            limiteVel = prefs.limiteVel,
            icono = prefs.icono,
            colorIcono = prefs.colorIcono,
            nombre = prefs.nombre,
            grupo = prefs.grupo,
            contactos = prefs.contactos,
            choqueOn = prefs.choqueOn,
            guantes = prefs.guantes,
            brilloNoche = prefs.brilloNoche,
            rendimiento = prefs.rendimiento,
            tanque = prefs.tanque,
            kmCarga = prefs.kmCarga,
            rendimientoMedido = prefs.medido,
            pruebaLitros = prefs.pruebaLitros,
            pruebaKm = prefs.pruebaKm,
            litros = prefs.litros,
            accesoAvisos = MediaBridge.tieneAcceso(app)
        )
    )
    val ui: StateFlow<Ui> = _ui

    private var ubicacionActiva = false
    private var trabajoRuta: Job? = null
    private var trabajoSugerir: Job? = null
    private var ultAlertaVel = 0L
    private val votados = HashSet<String>()
    private var trabajoAviso: Job? = null
    private var trabajoSeguir: Job? = null
    private var hablado = -1
    /** Indicaciones ya redactadas: maniobra -> (metros a los que se dice, frase). */
    private val planes = HashMap<Int, Pair<Int, String>>()
    private var fuera = 0
    private var segActual = 0
    private var rutaMedida: Ruta? = null
    private var metros = DoubleArray(0)
    private var proximoRecalculo = 0L
    private var esperaFallo = 30_000L
    private var ultimoAviso = ""
    private var ultimoAvisoT = 0L
    private var avisoId = 0L
    private var indiceA = -1
    private var tramoNuevo = false
    private var trabajoGrupo: Job? = null
    private var trabajoPeligros: Job? = null
    private var trabajoChoque: Job? = null
    private var ultVelAlta = 0L
    private var rutaVista = -1L
    private val peligrosAvisados = HashSet<String>()
    private val detector = DetectorChoque(app) { alChoque() }
    private val grabadora = Grabadora()
    private var grababa = false
    private var borradorT = 0L
    private var destinoGrabado = ""
    private var rutaPendiente = false
    private var puntoGas: LatLon? = null
    private var gasAvisada = false
    private var reservaAvisada = false
    private val vistos = HashMap<String, Visto>()

    private class Visto(var nombre: String, var t: Long, var cuando: Long, var perdido: Boolean = false, var avisoLejos: Long = 0)

    init {
        habla.activo = prefs.voz
        habla.voz = if (prefs.vozFemenina) VOZ_EV_FEMENINA else VOZ_EV
        habla.clave = { ev.claveGemini.ifBlank { Cuenta.claveEv(app)?.also { ev.claveGemini = it }.orEmpty() } }
        viewModelScope.launch { Avisos.flujo.collect { onAvisoApp(it) } }
        detector.encender(prefs.choqueOn)
        Nube.equipo = prefs.idEquipo
        arrancarGrupo()
        arrancarPeligros()
        recuperarRuta()
        cargarHistorial()
        buscarVersion()
        viewModelScope.launch {
            // La prueba de rendimiento también sigue contando con la pantalla apagada.
            _ui.map { it.navegando to (it.grupo.isNotBlank() || it.pruebaLitros > 0f || it.grabando) }.distinctUntilChanged().collect { (nav, otro) ->
                ServicioGuia.poner(app, nav || otro)
            }
        }
    }

    /** Se llama al volver a la app, por si Android no dejó iniciar el servicio antes. */
    fun revisarServicio() {
        if (_ui.value.navegando || _ui.value.grupo.isNotBlank() || _ui.value.pruebaLitros > 0f || _ui.value.grabando) ServicioGuia.poner(app, true)
    }

    // ---------- Ruta guardada ----------
    private fun recuperarRuta() {
        val a = Guardado.leer(app) ?: return
        _ui.update {
            it.copy(destino = a.destino, paradas = a.paradas, rodadaOn = a.paradas.isNotEmpty(), rutas = listOf(a.ruta), actual = 0, ajusteN = it.ajusteN + 1)
        }
        aviso("Recuperé tu última ruta.")
    }

    private fun guardarRutaActiva() {
        val s = _ui.value
        val d = s.destino ?: return
        val r = s.rutas.getOrNull(s.actual) ?: return
        viewModelScope.launch(Dispatchers.IO) { Guardado.guardar(app, RutaActiva(d, s.paradas, r)) }
    }

    // ---------- Versión nueva ----------
    private fun buscarVersion() {
        if (BuildConfig.REPO.isBlank()) return
        viewModelScope.launch {
            val url = Net.versionNueva(BuildConfig.REPO, BuildConfig.VERSION_CODE) ?: return@launch
            _ui.update { it.copy(versionNueva = url) }
        }
    }

    fun cerrarVersion() = _ui.update { it.copy(versionNueva = null) }

    // ---------- Moto ----------
    fun setGuantes(v: Boolean) {
        prefs.guantes = v
        _ui.update { it.copy(guantes = v) }
    }

    fun setBrilloNoche(v: Boolean) {
        prefs.brilloNoche = v
        _ui.update { it.copy(brilloNoche = v) }
    }

    fun setRendimiento(v: Float) {
        val r = if (v <= 0f) 0f else v.coerceIn(5f, 150f)
        prefs.rendimiento = r
        gasAvisada = false
        reservaAvisada = false
        _ui.update { it.copy(rendimiento = r, gasolinaCorta = null) }
        revisarReserva()
    }

    fun setTanque(v: Float) {
        if (v < 1f) return
        val t = v.coerceAtMost(60f)
        prefs.tanque = t
        ponerLitros(min(_ui.value.litros, t))
        _ui.update { it.copy(tanque = t) }
    }

    private fun ponerLitros(l: Float) {
        prefs.litros = l
        _ui.update { it.copy(litros = l) }
    }

    private fun recargado() {
        gasAvisada = false
        reservaAvisada = false
        _ui.update { it.copy(gasolinaCorta = null) }
    }

    /** Corrige a ojo lo que trae el tanque; ya no sirve para medir el rendimiento. */
    fun setNivel(f: Float) {
        prefs.hayLleno = false
        recargado()
        ponerLitros(_ui.value.tanque * f)
        revisarReserva()
    }

    /** Suma los litros cargados, o llena el tanque y mide el rendimiento entre dos llenados. */
    fun cargarGasolina(litros: Float, lleno: Boolean) {
        val s = _ui.value
        if (!lleno && litros <= 0f) return
        if (!lleno) {
            prefs.litrosDesdeLleno += litros
            ponerLitros((s.litros + litros).coerceAtMost(s.tanque))
            aviso("Sumé $litros L.", 2500)
        } else {
            // Para llenarlo entró lo que faltaba; si no sabes cuánto fue, se usa la estimación.
            val cargados = prefs.litrosDesdeLleno + (s.tanque - s.litros)
            val km = prefs.kmDesdeLleno
            if (prefs.hayLleno && km > 40f && cargados > 1f) {
                val medido = km / cargados
                if (medido in 8f..120f) {
                    prefs.medido = medido
                    _ui.update { it.copy(rendimientoMedido = medido) }
                }
            }
            prefs.hayLleno = true
            prefs.kmDesdeLleno = 0f
            prefs.litrosDesdeLleno = 0f
            ponerLitros(s.tanque)
            aviso("Tanque lleno.", 2500)
        }
        prefs.kmCarga = 0f
        _ui.update { it.copy(kmCarga = 0f) }
        recargado()
        revisarReserva()
    }

    // ---------- Calcular rendimiento ----------
    /** Empieza a contar kilómetros con la gasolina que acabas de echar. */
    fun iniciarPrueba(litros: Float) {
        if (litros <= 0f || litros > 60f) return
        cargarGasolina(litros, false)
        prefs.pruebaLitros = litros
        prefs.pruebaKm = 0f
        puntoGas = _ui.value.yo
        _ui.update { it.copy(pruebaLitros = litros, pruebaKm = 0f) }
    }

    /** Se llama cuando ya gastaste esos litros: km/L = kilómetros entre litros. */
    fun terminarPrueba(litros: Float) {
        val km = _ui.value.pruebaKm
        if (litros <= 0f) return
        if (km < 5f) {
            aviso("Recorre al menos 5 km para calcular.", 3500)
            return
        }
        val medido = km / litros
        if (medido !in 5f..150f) {
            aviso("Sale un dato raro. Revisa los litros o rueda más.", 4000)
            return
        }
        prefs.medido = medido
        _ui.update { it.copy(rendimientoMedido = medido) }
        cancelarPrueba()
    }

    fun cancelarPrueba() {
        prefs.pruebaLitros = 0f
        prefs.pruebaKm = 0f
        _ui.update { it.copy(pruebaLitros = 0f, pruebaKm = 0f) }
    }

    fun usarMedido() {
        val m = _ui.value.rendimientoMedido
        if (m > 0f) setRendimiento(m)
    }

    /** Descuenta kilómetros andados (medidos por GPS o escritos a mano). */
    fun sumarKm(km: Float) {
        val s = _ui.value
        if (km <= 0f) return
        if (s.pruebaLitros > 0f) {
            prefs.pruebaKm += km
            _ui.update { it.copy(pruebaKm = prefs.pruebaKm) }
        }
        if (s.rendimiento <= 0f) return
        prefs.kmCarga += km
        prefs.kmDesdeLleno += km
        _ui.update { it.copy(kmCarga = prefs.kmCarga) }
        ponerLitros((s.litros - km / s.rendimiento).coerceAtLeast(0f))
        revisarReserva()
    }

    private fun revisarReserva() {
        val s = _ui.value
        if (s.rendimiento <= 0f || reservaAvisada || !esPoca(s.litros, s.tanque, s.rendimiento)) return
        reservaAvisada = true
        val km = (s.litros * s.rendimiento).toInt()
        _ui.update { it.copy(gasolinaCorta = "Te queda poca gasolina: unos $km km.") }
        habla.decir("Te queda poca gasolina, para unos $km kilómetros.", interrumpir = false)
    }

    fun cerrarGasolina() = _ui.update { it.copy(gasolinaCorta = null) }

    private fun gastarGasolina(p: LatLon, vel: Float) {
        val s = _ui.value
        if (s.rendimiento <= 0f && s.pruebaLitros <= 0f) return
        val antes = puntoGas
        if (antes == null) { puntoGas = p; return }
        val d = dist(antes, p)
        if (vel < 3f || d < 20) return
        puntoGas = p
        if (d > 1000) return
        sumarKm((d / 1000).toFloat())
    }

    private fun revisarGasolina(km: Double) {
        val s = _ui.value
        if (s.rendimiento <= 0f || gasAvisada) return
        val alcance = s.litros.toDouble() * s.rendimiento
        // Se deja un margen del 10 %.
        if (km <= alcance * 0.9) return
        gasAvisada = true
        val texto = "Quizá no alcanza: faltan ${fmtKm(km)} y tienes gasolina para unos ${alcance.toInt()} km."
        _ui.update { it.copy(gasolinaCorta = texto) }
        habla.decir("Puede que no te alcance la gasolina.", interrumpir = false)
    }

    // ---------- Recorrido ----------
    private fun grabar(p: LatLon, vel: Float) {
        val ahora = System.currentTimeMillis()
        // Tras 45 minutos quieto, lo que sigue ya es otro recorrido.
        if (grababa && grabadora.quietoMs(ahora) > 45 * 60_000) terminarRecorrido(mostrar = false)
        val s = _ui.value
        if (!s.navegando && s.grupo.isBlank() && !s.grabando) return
        grababa = true
        if (s.navegando) destinoGrabado = s.destino?.nombre ?: destinoGrabado
        grabadora.agregar(p, vel, ahora)
        if (s.enCurso != grabadora.activa) _ui.update { it.copy(enCurso = grabadora.activa) }
        if (ahora - borradorT > 30_000) {
            borradorT = ahora
            grabadora.instantanea(destinoGrabado)?.let { r ->
                viewModelScope.launch(Dispatchers.IO) { Historial.guardarBorrador(app, r) }
            }
        }
    }

    /** Cierra el recorrido, lo guarda en el historial y devuelve si dio para guardarlo. */
    private fun terminarRecorrido(mostrar: Boolean = true): Boolean {
        grababa = false
        val r = grabadora.terminar(destinoGrabado)
        destinoGrabado = ""
        _ui.update { it.copy(grabando = false, enCurso = false) }
        if (r == null) {
            viewModelScope.launch(Dispatchers.IO) { Historial.borrarBorrador(app) }
            return false
        }
        _ui.update {
            it.copy(resumen = if (mostrar) r else it.resumen, recorridos = listOf(r) + it.recorridos.filter { x -> x.inicio != r.inicio })
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                Historial.guardar(app, r)
                Historial.borrarBorrador(app)
            }
            nombrarLugares(r.inicio)
        }
        return true
    }

    private fun cargarHistorial() {
        viewModelScope.launch {
            val l = withContext(Dispatchers.IO) {
                Historial.recuperar(app)
                Historial.leer(app)
            }
            _ui.update { it.copy(recorridos = (it.recorridos + l).distinctBy { r -> r.inicio }.sortedByDescending { r -> r.inicio }) }
        }
    }

    /** Pone nombre de calle a las paradas y tramos; si no hay internet se intenta al abrirlo. */
    private suspend fun nombrarLugares(inicio: Long) {
        val r = _ui.value.recorridos.firstOrNull { it.inicio == inicio } ?: return
        if (r.altos.none { it.nombre.isBlank() } && r.lentos.none { it.nombre.isBlank() }) return
        val altos = r.altos.map { if (it.nombre.isNotBlank()) it else it.copy(nombre = Net.nombreDe(LatLon(it.lat, it.lon))) }
        val lentos = r.lentos.map { if (it.nombre.isNotBlank()) it else it.copy(nombre = Net.nombreDe(it.pts[it.pts.size / 2])) }
        val n = r.copy(altos = altos, lentos = lentos)
        // Si lo borraste mientras tanto, no revive.
        if (_ui.value.recorridos.none { it.inicio == inicio }) return
        _ui.update {
            it.copy(
                recorridos = it.recorridos.map { x -> if (x.inicio == inicio) n else x },
                resumen = if (it.resumen?.inicio == inicio) n else it.resumen
            )
        }
        withContext(Dispatchers.IO) { Historial.guardar(app, n) }
    }

    fun grabarLibre() {
        if (_ui.value.yo == null) {
            aviso("Todavía no tengo tu ubicación.")
            return
        }
        _ui.update { it.copy(grabando = true) }
        aviso("Grabando tu recorrido.", 2500)
    }

    fun terminarGrabacion() {
        if (!terminarRecorrido()) aviso("Muy corto para guardarlo (menos de 300 m).")
    }

    fun verRecorrido(inicio: Long) {
        _ui.update { it.copy(panel = Panel.Historial, recorridoAbierto = inicio, resumen = null, sugerencias = emptyList()) }
        if (inicio != 0L) viewModelScope.launch { nombrarLugares(inicio) }
    }

    fun borrarRecorrido(inicio: Long) {
        _ui.update { it.copy(recorridos = it.recorridos.filter { r -> r.inicio != inicio }, recorridoAbierto = 0L) }
        viewModelScope.launch(Dispatchers.IO) { Historial.borrar(app, inicio) }
    }

    fun cerrarResumen() = _ui.update { it.copy(resumen = null) }

    /** Avisa quién se quedó atrás, quién perdió la conexión y quién volvió. */
    private fun revisarRodada(todos: List<Miembro>, y: LatLon?) {
        val ahora = android.os.SystemClock.elapsedRealtime()
        fun decir(texto: String, voz: String) {
            aviso(texto, 6000)
            habla.decir(voz, interrumpir = false)
        }
        for (m in todos) {
            val v = vistos[m.id]
            if (v == null) {
                vistos[m.id] = Visto(m.nombre, m.t, ahora)
            } else if (v.t != m.t) {
                v.t = m.t
                v.cuando = ahora
                if (v.perdido) {
                    v.perdido = false
                    decir("${m.nombre} volvió a conectarse", "${m.nombre} volvió")
                }
            }
        }
        // Si el que no tiene señal eres tú, no se culpa a los demás.
        if (!Nube.conectado) {
            vistos.values.forEach { it.cuando = ahora }
            return
        }
        val presentes = todos.map { it.id }.toSet()
        val it = vistos.entries.iterator()
        while (it.hasNext()) {
            val (id, v) = it.next()
            if (id !in presentes) {
                decir("${v.nombre} salió de la rodada", "${v.nombre} salió de la rodada")
                it.remove()
            } else if (!v.perdido && ahora - v.cuando > 45_000) {
                v.perdido = true
                decir("${v.nombre} perdió la conexión", "${v.nombre} perdió la conexión")
            }
        }
        if (y == null) return
        for (m in todos) {
            val v = vistos[m.id] ?: continue
            if (v.perdido) continue
            val d = dist(y, LatLon(m.lat, m.lon))
            if (d > 1000 && (v.avisoLejos == 0L || ahora - v.avisoLejos > 180_000)) {
                v.avisoLejos = ahora
                decir("${m.nombre} está a ${fmtD(d)} de ti", "${m.nombre} se está quedando lejos, a ${fmtD(d)}")
            } else if (d < 700) v.avisoLejos = 0L
        }
    }

    // ---------- Ubicación ----------
    private val oyente = object : LocationListener {
        override fun onLocationChanged(l: Location) {
            alUbicacion(l)
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    @SuppressLint("MissingPermission")
    fun iniciarUbicacion() {
        if (ubicacionActiva) return
        try {
            var alguno = false
            for (prov in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
                if (lm.isProviderEnabled(prov)) {
                    lm.requestLocationUpdates(prov, 1000L, 0f, oyente)
                    alguno = true
                }
            }
            if (alguno) {
                ubicacionActiva = true
                (lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER))
                    ?.let { alUbicacion(it) }
            } else {
                aviso("Activa la ubicación (GPS) del teléfono.", 6000)
            }
        } catch (e: SecurityException) {
            aviso("Falta el permiso de ubicación.", 6000)
        }
    }

    private val filtro = FiltroGps()

    private fun alUbicacion(l: Location) {
        val limpia = filtro.filtrar(
            FiltroGps.Lectura(
                LatLon(l.latitude, l.longitude),
                if (l.hasAccuracy()) l.accuracy else 30f,
                if (l.hasSpeed()) l.speed * 3.6f else null,
                l.elapsedRealtimeNanos / 1_000_000,
                l.provider == LocationManager.GPS_PROVIDER
            )
        ) ?: return
        val p = limpia.p
        val vel = limpia.velKmh ?: _ui.value.velKmh
        // Despacio el rumbo del GPS no es confiable y haría girar el mapa.
        val rum = if (l.hasBearing() && vel > 8f) l.bearing else _ui.value.rumbo
        val primera = _ui.value.yo == null
        _ui.update { it.copy(yo = p, velKmh = vel, rumbo = rum, centrarN = if (primera) it.centrarN + 1 else it.centrarN) }
        if (rutaPendiente && _ui.value.destino != null) calcular()
        if (vel > 20f) ultVelAlta = System.currentTimeMillis()
        if (!l.hasAccuracy() || l.accuracy < 35f) {
            gastarGasolina(p, vel)
            grabar(p, vel)
        }
        revisarPeligros(p)
        val limite = _ui.value.limiteVel
        if (limite > 0 && vel > limite && System.currentTimeMillis() - ultAlertaVel > 20_000) {
            ultAlertaVel = System.currentTimeMillis()
            habla.decir("Baja la velocidad.", interrumpir = false)
            ev.gesticular(AnimoEv.ENOJADO)
            aviso("Vas a más de $limite km/h", 3000)
        }
        if (_ui.value.navegando) avanzar()
    }

    fun refrescarAcceso() {
        _ui.update { it.copy(accesoAvisos = MediaBridge.tieneAcceso(app)) }
    }

    // ---------- Mensajes ----------
    fun aviso(texto: String, ms: Long = 4000) {
        // El mismo mensaje no se repite antes de 20 segundos.
        val t = android.os.SystemClock.elapsedRealtime()
        if (texto == ultimoAviso && t - ultimoAvisoT < 20_000) return
        ultimoAviso = texto
        ultimoAvisoT = t
        trabajoAviso?.cancel()
        _ui.update { it.copy(aviso = texto) }
        trabajoAviso = viewModelScope.launch {
            delay(ms)
            _ui.update { it.copy(aviso = null) }
        }
    }

    private fun onAvisoApp(a: Aviso) {
        val id = ++avisoId
        val n = AvisoApp(id, a.app, a.titulo, a.texto)
        _ui.update { it.copy(avisos = (listOf(n) + it.avisos).take(3)) }
        if (prefs.avisosVoz) {
            habla.decir("${a.app}. ${a.titulo}. ${a.texto}", interrumpir = false, forzar = true)
        }
        viewModelScope.launch {
            delay(10000)
            cerrarAviso(id)
        }
    }

    fun cerrarAviso(id: Long) {
        _ui.update { s -> s.copy(avisos = s.avisos.filter { it.id != id }) }
    }

    // ---------- Búsqueda y destino ----------
    /** Se llama con cada letra; espera una pausa corta antes de consultar. */
    fun sugerir(q: String) {
        trabajoSugerir?.cancel()
        val t = q.trim()
        if (t.length < 2) {
            _ui.update { it.copy(sugerencias = emptyList(), buscando = false) }
            return
        }
        // Primero tus favoritos y recientes que coincidan, al instante.
        _ui.update { it.copy(sugerencias = ordenar(t, emptyList(), emptyList())) }
        trabajoSugerir = viewModelScope.launch {
            delay(300)
            _ui.update { it.copy(buscando = true) }
            try {
                coroutineScope {
                    val posicion = _ui.value.yo
                    val tipo = async { delTipo(t) }
                    // El geocodificador del teléfono se consulta en paralelo: si Photon
                    // no responde, no hay que empezar a buscar una segunda vez.
                    val telefono = async { Net.delTelefono(app, t, posicion) }
                    val online = Net.sugerir(t, posicion)
                    // Se juntan las dos fuentes: el teléfono suele hallar lo cercano
                    // aunque Photon solo conteste con lugares de lejos.
                    val delEquipo = withTimeoutOrNull(if (online.isEmpty()) 6000L else 1500L) { telefono.await() }
                    if (delEquipo == null) telefono.cancel()
                    val red = online + delEquipo.orEmpty()
                    // Mostrar primero las coincidencias de texto; la categoría cercana
                    // puede terminar después y completar la lista.
                    _ui.update { it.copy(sugerencias = ordenar(t, red, emptyList())) }
                    val cerca = tipo.await()
                    _ui.update { it.copy(sugerencias = ordenar(t, red, cerca), buscando = false) }
                    if (_ui.value.sugerencias.isEmpty()) aviso("No encontré coincidencias. Prueba con el nombre o la dirección.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(buscando = false) }
                aviso("No pude traer sugerencias.")
            }
        }
    }

    /** Si escribiste "gasolinera", "farmacia"…, los de ese tipo que tienes cerca. */
    private suspend fun delTipo(t: String): List<Lugar> {
        val tipo = Busqueda.tipoBuscado(t) ?: return emptyList()
        val y = _ui.value.yo ?: return emptyList()
        return try {
            Net.cercanos(tipo.first, y).take(12).map { if (it.nombre == "Lugar") it.copy(nombre = tipo.second) else it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Junta tus lugares con los de internet: lo que coincide y está más cerca va primero. */
    private fun ordenar(t: String, red: List<Lugar>, delTipo: List<Lugar>): List<Lugar> {
        val s = _ui.value
        val favs = s.favoritos.map { Lugar(it.nombre, it.lat, it.lon, "Favorito", it.tipo) }
        val buscado = Busqueda.limpio(t)
        val recientes = s.recientes.filter { Busqueda.limpio(it.nombre).contains(buscado) }
            .map { Lugar(it.nombre, it.lat, it.lon, "Reciente", it.tipo) }
        return sinRepetidos(Busqueda.ordenar(t, favs, recientes + red, delTipo, s.yo)).take(12)
    }

    private fun sinAcentos(t: String) = Busqueda.limpio(t)

    /** Quita el mismo lugar devuelto dos veces (mismo nombre a menos de 150 m). */
    private fun sinRepetidos(l: List<Lugar>): List<Lugar> {
        val out = ArrayList<Lugar>()
        for (x in l) {
            val repetido = out.any {
                sinAcentos(it.nombre) == sinAcentos(x.nombre) && dist(LatLon(it.lat, it.lon), LatLon(x.lat, x.lon)) < 150
            }
            if (!repetido) out.add(x)
        }
        return out
    }

    /** Pone los resultados de la búsqueda como números en el mapa. */
    fun verEnMapa() {
        val l = _ui.value.sugerencias
        if (l.isEmpty()) return
        trabajoSeguir?.cancel()
        _ui.update { it.copy(cercanos = l, sugerencias = emptyList(), elegido = -1, siguiendo = false, cercanosN = it.cercanosN + 1) }
    }

    fun mostrarRecientes() {
        val l = _ui.value.recientes.map { Lugar(it.nombre, it.lat, it.lon, "Reciente", it.tipo) }
        _ui.update { it.copy(sugerencias = l) }
    }

    /** Lo que falta de la ruta elegida; vacío si no hay ruta. */
    fun rutaPorDelante(): List<LatLon> {
        val s = _ui.value
        val r = s.rutas.getOrNull(s.actual) ?: return emptyList()
        val y = s.yo
        if (!s.navegando || y == null) return r.pts
        val p = proyectarEnRuta(y, r.pts, acumulados(r.pts), segActual)
        return r.pts.drop(p.seg)
    }

    /** Pone [l] como números en el mapa. */
    fun mostrarLugares(l: List<Lugar>) {
        trabajoSugerir?.cancel()
        trabajoSeguir?.cancel()
        _ui.update {
            it.copy(cercanos = l, sugerencias = emptyList(), elegido = -1, siguiendo = false, soloMapa = false, buscando = false, panel = Panel.Ninguno, cercanosN = it.cercanosN + 1)
        }
    }

    /** Bloquea la calle o zona que se llame [nombre] y recalcula. Devuelve qué pasó. */
    suspend fun bloquearCalle(nombre: String): String {
        val y = _ui.value.yo ?: return "Todavía no hay ubicación GPS."
        val ruta = rutaPorDelante()
        var tramos = Net.calles(nombre, ruta, y)
        // No es una calle: puede ser una colonia o un sitio por el que pasa la ruta.
        if (tramos.isEmpty() && ruta.size > 1) {
            val zona = Net.buscar(nombre, y).filter { Busqueda.grupo(nombre, it.nombre, "") <= 1 }
                .map { LatLon(it.lat, it.lon) }.firstOrNull { distRuta(it, ruta) < 800 }
            if (zona != null) {
                val dentro = ruta.filter { dist(zona, it) < 500 && dist(y, it) > 60 }
                if (dentro.size > 1) tramos = listOf(dentro)
            }
        }
        if (tramos.isEmpty()) return "No encontré \"$nombre\" cerca de tu ruta. No se bloqueó nada."
        tramoNuevo = false
        _ui.update { it.copy(tramos = it.tramos + tramos.take(8), tramoModo = false, tramoA = null) }
        aviso("Bloqueado: $nombre")
        if (_ui.value.destino != null) calcular()
        return "Bloqueado: $nombre."
    }

    fun buscarCercanos(etiqueta: String, nombre: String) {
        val y = _ui.value.yo
        if (y == null) {
            aviso("Todavía no tengo tu ubicación.")
            return
        }
        trabajoSugerir?.cancel()
        trabajoSugerir = viewModelScope.launch {
            _ui.update { it.copy(buscando = true, sugerencias = emptyList(), verCategorias = false) }
            val ruta = rutaPorDelante()
            aviso(if (ruta.size > 1) "Buscando $nombre en tu trayecto…" else "Buscando: $nombre…", 2500)
            try {
                if (ruta.size > 1) {
                    val l = Net.enRuta(etiqueta, ruta).map { if (it.nombre == "Lugar") it.copy(nombre = nombre) else it }
                    if (l.isEmpty()) aviso("No encontré $nombre en tu trayecto.")
                    else mostrarLugares(l)
                    return@launch
                }
                var primera = true
                fun mostrar(nuevos: List<Lugar>) {
                    val l = nuevos.map { it.copy(nombre = if (it.nombre == "Lugar") nombre else it.nombre) }
                    if (primera) {
                        primera = false
                        trabajoSeguir?.cancel()
                        _ui.update {
                            it.copy(cercanos = l, elegido = -1, siguiendo = false, soloMapa = false, panel = Panel.Ninguno, cercanosN = it.cercanosN + 1)
                        }
                    } else {
                        // Si ya cerraste la lista no vuelve a salir; lo elegido se conserva.
                        _ui.update {
                            if (it.cercanos.isEmpty()) it
                            else it.copy(cercanos = l, elegido = l.indexOf(it.cercanos.getOrNull(it.elegido)))
                        }
                    }
                }
                val todos = Net.cercanos(etiqueta, y, ::mostrar)
                if (todos.isEmpty()) aviso("No encontré $nombre a 15 km.")
                else if (!Denue.activo) aviso("Falta el token del DENUE: solo salen los de OpenStreetMap.", 5000)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aviso("No pude buscar. Revisa tu internet.")
            } finally {
                _ui.update { it.copy(buscando = false) }
            }
        }
    }

    // ---------- Música ----------
    fun elegirAppMusica(pkg: String) {
        prefs.musicaApp = pkg
        prefs.miniMusica = true
        MediaBridge.preferida = pkg
        MediaBridge.iniciar(app)
        _ui.update { it.copy(musicaApp = pkg, miniMusica = true, musicaChica = false, panel = Panel.Ninguno) }
    }

    /** Una sola sesión de Ev para la sección, la conversación y "Oye Ev". */
    val ev: EvCliente by lazy {
        val guardado = app.getSharedPreferences("ev", android.content.Context.MODE_PRIVATE)
        EvCliente(this).apply {
            claveGemini = guardado.getString("gemini", "") ?: ""
            claveTomTom = guardado.getString("tomtom", "") ?: ""
        }
    }

    fun abrirMusica(cual: String): String {
        val pkg = if (cual.contains("you", true)) "com.google.android.apps.youtube.music" else "com.spotify.music"
        if (app.packageManager.getLaunchIntentForPackage(pkg) == null) return "Esa app no está instalada."
        elegirAppMusica(pkg)
        abrirApp(app, pkg)
        return "Abierta."
    }

    fun setEvActivo(v: Boolean) {
        prefs.evActivo = v
        _ui.update { it.copy(evActivo = v) }
    }

    fun setEvVoz(v: Boolean) {
        prefs.evVoz = v
        _ui.update { it.copy(evVoz = v) }
    }

    fun setVozFemenina(v: Boolean) {
        prefs.vozFemenina = v
        habla.callar()
        habla.voz = if (v) VOZ_EV_FEMENINA else VOZ_EV
        // La conversación abierta conserva la voz con la que empezó: se reconecta al volver a hablarle.
        ev.cerrar()
        planes.clear()
        _ui.update { it.copy(vozFemenina = v) }
    }

    fun probarVoz() = habla.probar { aviso(it, 7000) }

    fun setMiniMusica(v: Boolean) {
        prefs.miniMusica = v
        _ui.update { it.copy(miniMusica = v, musicaChica = false) }
    }

    fun setMusicaChica(v: Boolean) {
        _ui.update { it.copy(musicaChica = v) }
    }

    fun mostrarMusica() = setMiniMusica(true)

    fun toggleCategorias() {
        _ui.update { it.copy(verCategorias = !it.verCategorias) }
    }

    fun elegirCercano(i: Int) {
        _ui.update { it.copy(elegido = i) }
    }

    fun cerrarCercanos() {
        trabajoSugerir?.cancel()
        _ui.update { it.copy(cercanos = emptyList(), elegido = -1) }
        centrar()
    }

    /** Parada nueva a mitad del camino: es la siguiente y después sigues a tu destino. */
    fun agregarParada(l: Lugar) {
        val s = _ui.value
        val d = s.destino
        if (d == null) { elegirDestino(l); return }
        trabajoSugerir?.cancel()
        val resto = s.paradas.ifEmpty { listOf(d) }
        _ui.update { it.copy(paradas = listOf(l) + resto, rodadaOn = true, sugerencias = emptyList(), panel = Panel.Ninguno) }
        aviso("Parada añadida: ${l.nombre}", 3000)
        calcular()
    }

    fun saltarParada() {
        val s = _ui.value
        if (s.paradas.size <= 1) return
        val quitada = s.paradas.first()
        _ui.update { it.copy(paradas = it.paradas.drop(1), panel = Panel.Ninguno) }
        aviso("Saltaste: ${quitada.nombre}", 3000)
        calcular()
    }

    /** Mete el lugar elegido a la ruta, en el orden que menos desvía. Sin ruta, va directo a él. */
    fun agregarCercano() {
        val s = _ui.value
        val l = s.cercanos.getOrNull(s.elegido) ?: return
        _ui.update { it.copy(cercanos = emptyList(), elegido = -1) }
        val d = s.destino
        if (d == null) {
            elegirDestino(l)
            return
        }
        val actuales = s.paradas.ifEmpty { listOf(d) }
        val p = LatLon(l.lat, l.lon)
        var mejor = 0
        var costo = Double.MAX_VALUE
        var antes = s.yo ?: p
        // Solo antes del destino final: probar cada hueco.
        actuales.forEachIndexed { i, sig ->
            val b = LatLon(sig.lat, sig.lon)
            val extra = dist(antes, p) + dist(p, b) - dist(antes, b)
            if (extra < costo) {
                costo = extra
                mejor = i
            }
            antes = b
        }
        val nuevas = actuales.toMutableList().also { it.add(mejor, l) }
        _ui.update { it.copy(rodadaOn = true, paradas = nuevas) }
        aviso("Parada añadida: ${l.nombre}")
        centrar()
        calcular()
    }

    fun buscar(q: String, elegirPrimero: Boolean = false) {
        trabajoSugerir?.cancel()
        val t = q.trim()
        if (t.isEmpty()) return
        val coords = Regex("""^\s*(-?\d{1,2}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)\s*$""").find(t)
        if (coords != null) {
            val (la, lo) = coords.destructured
            elegirDestino(Lugar("Coordenadas", la.toDouble(), lo.toDouble()))
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(buscando = true) }
            try {
                var red = try {
                    Net.buscar(t, _ui.value.yo)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptyList()
                }
                val cerca = delTipo(t)
                try {
                    red = red + Net.sugerir(t, _ui.value.yo)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (red.isEmpty() && cerca.isEmpty()) throw e
                }
                val l = ordenar(t, red, cerca)
                if (l.isEmpty()) aviso("No encontré ese lugar. Agrega colonia o ciudad.")
                if (elegirPrimero && l.isNotEmpty()) elegirDestino(l.first())
                else _ui.update { it.copy(sugerencias = l) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aviso("No pude buscar. Revisa tu internet.")
            } finally {
                _ui.update { it.copy(buscando = false) }
            }
        }
    }

    fun elegirDestino(l: Lugar) {
        trabajoSugerir?.cancel()
        val recientes = (listOf(Favorito(l.nombre, l.lat, l.lon, l.tipo)) + _ui.value.recientes)
            .distinctBy { it.nombre + "%.4f,%.4f".format(it.lat, it.lon) }
            .take(6)
        prefs.recientes = recientes
        _ui.update { it.copy(recientes = recientes) }
        _ui.update {
            val ps = if (it.rodadaOn) it.paradas + l else emptyList()
            it.copy(buscando = false, destino = l, paradas = ps, rutas = emptyList(), actual = 0, sugerencias = emptyList(), panel = Panel.Ninguno, soloMapa = false)
        }
        calcular()
    }

    private fun opciones() = OpcionesRuta(_ui.value.sinAutopistas, _ui.value.sinPeajes, _ui.value.sinTierra)

    fun calcular(automatico: Boolean = false) {
        val s = _ui.value
        val d = s.destino ?: return
        val o = s.yo
        if (o == null) {
            // Se calcula sola en cuanto llegue la primera señal de GPS.
            rutaPendiente = true
            _ui.update { it.copy(errorRuta = "Esperando tu ubicación. Activa el GPS; la ruta sale sola.") }
            iniciarUbicacion()
            return
        }
        rutaPendiente = false
        _ui.update { it.copy(errorRuta = null) }
        trabajoRuta?.cancel()
        trabajoRuta = viewModelScope.launch {
            _ui.update { it.copy(calculando = true) }
            try {
                val vias = s.paradas.dropLast(1).map { LatLon(it.lat, it.lon) }
                val r = Net.rutas(o, LatLon(d.lat, d.lon), excluidos(s), opciones(), vias)
                // El servidor no pudo evitar los puntos: se quita el tramo recién bloqueado.
                if (r.sinExclusiones && tramoNuevo) _ui.update { it.copy(tramos = it.tramos.dropLast(1)) }
                tramoNuevo = false
                hablado = -1
                fuera = 0
                segActual = 0
                esperaFallo = 30_000L
                proximoRecalculo = android.os.SystemClock.elapsedRealtime() + 20_000
                trabajoAviso?.cancel()
                _ui.update { it.copy(aviso = null) }
                _ui.update { it.copy(rutas = r.rutas, actual = 0, sig = 1, calculando = false, ajusteN = it.ajusteN + 1) }
                if (r.nota != null) aviso(r.nota, 6000)
                guardarRutaActiva()
                gasAvisada = false
                r.rutas.firstOrNull()?.let { revisarGasolina(it.km) }
                if (_ui.value.navegando) r.rutas.firstOrNull()?.let { SinRed.descargar(app, it) { m -> aviso(m) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(calculando = false) }
                if (_ui.value.rutas.isEmpty()) {
                    val causa = when (e) {
                        is java.net.UnknownHostException -> "sin internet"
                        is java.net.SocketTimeoutException -> "el servidor tardó demasiado"
                        else -> e.message ?: e.javaClass.simpleName
                    }
                    _ui.update { it.copy(errorRuta = "No pude calcular la ruta: $causa.") }
                }
                if (automatico) {
                    proximoRecalculo = android.os.SystemClock.elapsedRealtime() + esperaFallo
                    esperaFallo = min(esperaFallo * 2, 180_000L)
                    aviso("No pude recalcular. Sigo intentando.", 3000)
                } else if (tramoNuevo) {
                    tramoNuevo = false
                    _ui.update { it.copy(tramos = it.tramos.dropLast(1)) }
                    aviso("No hay otra ruta sin ese tramo. Lo quité.", 6000)
                } else aviso(if (s.bloqueos.isNotEmpty() || s.tramos.isNotEmpty()) "No hay ruta evitando esos puntos. Quita alguno." else "No pude calcular la ruta. Intenta de nuevo.")
            }
        }
    }

    fun elegirRuta(i: Int) {
        indiceA = -1
        _ui.update { it.copy(tramoA = null) }
        hablado = -1
        segActual = 0
        _ui.update { it.copy(actual = i, sig = 1) }
        guardarRutaActiva()
    }

    fun limpiar() {
        detener()
        trabajoRuta?.cancel()
        rutaPendiente = false
        _ui.update { it.copy(errorRuta = null) }
        Guardado.borrar(app)
        _ui.update { it.copy(gasolinaCorta = null) }
        _ui.update {
            it.copy(destino = null, cercanos = emptyList(), elegido = -1, tramoModo = false, tramoA = null, paradas = emptyList(), rutas = emptyList(), actual = 0, sugerencias = emptyList(), calculando = false, panel = Panel.Ninguno)
        }
        centrar()
    }

    fun toggleFavorito() {
        val d = _ui.value.destino ?: return
        val actuales = _ui.value.favoritos
        val ya = actuales.any { Math.abs(it.lat - d.lat) < 1e-5 && Math.abs(it.lon - d.lon) < 1e-5 }
        val nuevos = if (ya) actuales.filter { !(Math.abs(it.lat - d.lat) < 1e-5 && Math.abs(it.lon - d.lon) < 1e-5) }
        else actuales + Favorito(d.nombre, d.lat, d.lon, d.tipo)
        prefs.favoritos = nuevos
        _ui.update { it.copy(favoritos = nuevos) }
        aviso(if (ya) "Quitado de favoritos." else "Guardado en favoritos.", 2000)
    }

    fun renombrarFavorito(i: Int, nuevo: String) {
        val n = nuevo.trim()
        val f = _ui.value.favoritos.getOrNull(i) ?: return
        if (n.isEmpty() || n == f.nombre) return
        // El ícono se conserva aunque el nombre nuevo ya no diga qué es.
        val cat = categoriaDe(f.nombre, f.tipo)
        val fijo = cat != Categoria.OTRO && cat != Categoria.CASA && cat != Categoria.TRABAJO
        val tipo = if (f.tipo.isBlank() && fijo) cat.id else f.tipo
        fun mismo(x: Favorito) = Math.abs(x.lat - f.lat) < 1e-5 && Math.abs(x.lon - f.lon) < 1e-5
        val favs = _ui.value.favoritos.mapIndexed { k, x -> if (k == i) x.copy(nombre = n, tipo = tipo) else x }
        val recientes = _ui.value.recientes.map { if (mismo(it)) it.copy(nombre = n, tipo = tipo) else it }
        prefs.favoritos = favs
        prefs.recientes = recientes
        _ui.update { it.copy(favoritos = favs, recientes = recientes) }
    }

    fun renombrarRuta(i: Int, nuevo: String) {
        val n = nuevo.trim()
        if (n.isEmpty()) return
        val lista = _ui.value.rutasGuardadas.mapIndexed { k, r -> if (k == i) r.copy(nombre = n) else r }
        prefs.rutasGuardadas = lista
        _ui.update { it.copy(rutasGuardadas = lista) }
    }

    fun quitarFavorito(i: Int) {
        val nuevos = _ui.value.favoritos.filterIndexed { idx, _ -> idx != i }
        prefs.favoritos = nuevos
        _ui.update { it.copy(favoritos = nuevos) }
    }

    // ---------- Navegación guiada ----------
    fun empezar() {
        val r = _ui.value.rutas.getOrNull(_ui.value.actual) ?: return
        hablado = -1
        fuera = 0
        segActual = 0
        planes.clear()
        _ui.update { it.copy(navegando = true, sig = 1, siguiendo = true, panel = Panel.Ninguno, centrarN = it.centrarN + 1) }
        r.maniobras.firstOrNull()?.let { habla.decir(it.instruccion) }
        habla.preparar("Has llegado a tu destino.")
        guardarRutaActiva()
        SinRed.descargar(app, r) { aviso(it) }
        revisarGasolina(r.km)
        avanzar()
    }

    fun detener() {
        habla.callar()
        _ui.update { it.copy(navegando = false, kmViaje = 0.0, salida = 0L, viajeA = null) }
        if (grababa) terminarRecorrido()
    }

    private fun puntoDe(r: Ruta, m: Maniobra): LatLon = r.pts[m.inicio.coerceIn(0, r.pts.size - 1)]

    /** Redacta la indicación de la maniobra [i] para decirla a [metrosAviso] y pide su audio desde ahora. */
    private fun planear(i: Int, metrosAviso: Double, verbal: String) {
        // En giros seguidos se redondea fino, para no perder metros de aviso.
        val paso = if (metrosAviso < 150) 10 else 50
        val meta = (metrosAviso / paso).toInt() * paso
        if (meta < 30 || planes[i]?.first == meta) return
        val frase = "En ${fmtD(meta.toDouble())}, $verbal"
        planes[i] = meta to frase
        habla.preparar(frase)
    }

    private fun avanzar() {
        val s = _ui.value
        val r = s.rutas.getOrNull(s.actual) ?: return
        val y = s.yo ?: return
        val m = r.maniobras
        if (m.isEmpty() || r.pts.isEmpty()) return
        if (s.paradas.size <= 1 && dist(y, r.pts.last()) < 30) {
            aviso("Llegaste a tu destino.")
            detener()
            // Después de detener: detener() calla la voz y cortaba este aviso antes de que sonara.
            habla.decir("Has llegado a tu destino.")
            ev.gesticular(AnimoEv.CELEBRA)
            Guardado.borrar(app)
            return
        }
        // Al pasar por una parada se quita, para que un recálculo no te regrese a ella.
        if (s.paradas.size > 1) {
            val pa = s.paradas.first()
            if (dist(y, LatLon(pa.lat, pa.lon)) < 60) {
                _ui.update { it.copy(paradas = it.paradas.drop(1)) }
                habla.decir("Llegaste a la parada ${pa.nombre}", interrumpir = false)
                aviso("Parada alcanzada: ${pa.nombre}")
            }
        }
        if (rutaMedida !== r) {
            rutaMedida = r
            metros = acumulados(r.pts)
            segActual = 0
            planes.clear()
        }
        val p = proyectarEnRuta(y, r.pts, metros, segActual)
        if (p.fuera <= 120) {
            segActual = p.seg
            val i = p.seg.coerceIn(0, r.pts.size - 1)
            val j = (i + 1).coerceAtMost(r.pts.size - 1)
            val tramo = metros[j] - metros[i]
            val k = if (tramo > 0) ((p.recorrido - metros[i]) / tramo).coerceIn(0.0, 1.0) else 0.0
            val a = r.pts[i]
            val b = r.pts[j]
            // La línea empieza justo a tu altura, no en el último vértice.
            val aqui = LatLon(a.lat + (b.lat - a.lat) * k, a.lon + (b.lon - a.lon) * k)
            _ui.update { it.copy(resto = listOf(aqui) + r.pts.subList(j, r.pts.size), restoDe = r) }
        }
        fun marca(i: Int) = metros[m[i].inicio.coerceIn(0, r.pts.size - 1)]
        // La siguiente maniobra es la primera que todavía está adelante sobre la línea.
        var sig = 1.coerceAtMost(m.size - 1)
        while (sig < m.size - 1 && marca(sig) <= p.recorrido + 15) sig++
        val d = max(0.0, marca(sig) - p.recorrido)
        val umbral = max(150.0, min(600.0, s.velKmh / 3.6 * 12))
        // Unos 25 segundos antes se redacta la frase. Se rehace si ahora vas bastante más rápido.
        if (hablado != sig && p.fuera <= 120 && d >= umbral && d < umbral + max(300.0, s.velKmh / 3.6 * 25)) {
            val antes = planes[sig]
            if (antes == null || umbral - antes.first >= 100) planear(sig, umbral, m[sig].verbal)
        }
        val plan = planes[sig]
        if (hablado != sig && p.fuera <= 120 && d < (plan?.first?.toDouble() ?: umbral)) {
            hablado = sig
            // Si ya estás mucho más cerca de lo previsto, se dice la distancia real.
            val sirve = plan != null && plan.first - d < max(60.0, plan.first * 0.25)
            habla.decir(if (sirve) plan!!.second else "En ${fmtD(d)}, ${m[sig].verbal}")
            // Si la que sigue viene pegada, se pide ya.
            if (sig + 1 < m.size) {
                val hueco = marca(sig + 1) - marca(sig)
                if (hueco < umbral + 50) planear(sig + 1, min(umbral, hueco - 30), m[sig + 1].verbal)
            }
        }
        // Lo que falta sale de la línea misma, y nunca supera el total de la ruta.
        val largo = metros.last()
        val fraccion = if (largo > 0) ((largo - p.recorrido) / largo).coerceIn(0.0, 1.0) else 0.0
        val km = r.km * fraccion
        var seg = 0.0
        for (i in sig until m.size) seg += m[i].seg
        val previo = marca(sig) - marca((sig - 1).coerceAtLeast(0))
        if (sig > 0 && previo > 0) seg += m[sig - 1].seg * (d / previo).coerceIn(0.0, 1.0)
        seg = min(seg, r.seg)
        val distParada = s.paradas.takeIf { it.size > 1 }?.first()?.let {
            max(0.0, proyectarEnRuta(LatLon(it.lat, it.lon), r.pts, metros, segActual).recorrido - p.recorrido)
        } ?: 0.0
        _ui.update {
            // Si cambias de destino empieza un viaje nuevo; añadir paradas solo alarga el mismo.
            val nuevo = it.viajeA != it.destino || it.salida == 0L
            it.copy(
                sig = sig, distSig = d, restKm = km, restSeg = seg, distParada = distParada,
                kmViaje = if (nuevo) km else max(it.kmViaje, km),
                salida = if (nuevo) System.currentTimeMillis() else it.salida,
                viajeA = it.destino
            )
        }
        revisarGasolina(km)
        if (p.fuera > 120) {
            // Parado o casi parado, el GPS se mueve solo: no cuenta.
            if (s.velKmh >= 5) fuera++
            if (fuera >= 5 && !s.calculando && android.os.SystemClock.elapsedRealtime() >= proximoRecalculo) {
                fuera = 0
                proximoRecalculo = android.os.SystemClock.elapsedRealtime() + 20_000
                aviso("Recalculando ruta…", 2000)
                calcular(automatico = true)
            }
        } else {
            fuera = 0
        }
    }

    // ---------- Mapa ----------
    fun centrar() {
        trabajoSeguir?.cancel()
        _ui.update { it.copy(siguiendo = true, centrarN = it.centrarN + 1) }
    }

    fun dejarDeSeguir() {
        if (!_ui.value.siguiendo) return
        _ui.update { it.copy(siguiendo = false) }
        if (_ui.value.navegando) {
            trabajoSeguir?.cancel()
            trabajoSeguir = viewModelScope.launch {
                delay(8000)
                if (_ui.value.navegando) centrar()
            }
        }
    }

    fun toqueMapa(p: LatLon) {
        val s = _ui.value
        if (s.panel != Panel.Ninguno) {
            _ui.update { it.copy(panel = Panel.Ninguno) }
            return
        }
        if (s.cercanos.isNotEmpty()) {
            _ui.update { it.copy(elegido = -1) }
            return
        }
        if (s.tramoModo) {
            marcarTramo(p)
            return
        }
        if (s.evitando) {
            bloquear(p)
            return
        }
        if (s.navegando) return
        _ui.update { it.copy(sugerencias = listOf(Lugar("Punto en el mapa", p.lat, p.lon, "Tocaste el mapa"))) }
    }

    /** Tocaste un comercio del mapa: se ofrece como destino. */
    fun toqueLugar(l: Lugar, p: LatLon) {
        val s = _ui.value
        if (s.panel != Panel.Ninguno || s.cercanos.isNotEmpty() || s.tramoModo || s.evitando) toqueMapa(p)
        else if (s.navegando) aviso(l.nombre)
        else _ui.update { it.copy(sugerencias = listOf(l)) }
    }

    fun toqueLinea(i: Int, p: LatLon) {
        if (_ui.value.tramoModo) {
            if (i == _ui.value.actual) marcarTramo(p) else elegirRuta(i)
        } else if (_ui.value.evitando) bloquear(p) else elegirRuta(i)
    }

    fun toggleEvitar() {
        val v = !_ui.value.evitando
        indiceA = -1
        _ui.update { it.copy(evitando = v, tramoModo = false, tramoA = null) }
        aviso(if (v) "Toca una calle del mapa para evitarla. Toca un punto rojo para quitarlo." else "Modo evitar apagado.", if (v) 6000 else 2500)
    }

    private fun bloquear(p: LatLon) {
        _ui.update { it.copy(bloqueos = it.bloqueos + p) }
        if (_ui.value.destino != null) calcular()
    }

    // ---------- Tramos bloqueados ----------
    fun toggleTramo() {
        val v = !_ui.value.tramoModo
        if (v && _ui.value.rutas.isEmpty()) {
            aviso("Primero elige un destino para tener una ruta.")
            return
        }
        indiceA = -1
        _ui.update { it.copy(tramoModo = v, tramoA = null, evitando = false) }
        aviso(if (v) "Toca sobre la ruta donde EMPIEZA el tramo bloqueado." else "Selección de tramo cancelada.", if (v) 6000 else 2500)
    }

    private fun marcarTramo(p: LatLon) {
        val r = _ui.value.rutas.getOrNull(_ui.value.actual) ?: return
        val i = r.pts.indices.minByOrNull { dist(p, r.pts[it]) } ?: return
        if (distRuta(p, r.pts) > 200) {
            aviso("Toca más cerca de la línea de la ruta.")
            return
        }
        if (indiceA < 0 || indiceA >= r.pts.size) {
            indiceA = i
            _ui.update { it.copy(tramoA = r.pts[i]) }
            aviso("Ahora toca donde TERMINA el tramo.", 6000)
            return
        }
        val desde = min(indiceA, i)
        val hasta = max(indiceA, i)
        indiceA = -1
        _ui.update { it.copy(tramoA = null) }
        if (desde == hasta) {
            aviso("El tramo es muy corto. Marca dos puntos más separados.")
            return
        }
        agregarTramo(r.pts.subList(desde, hasta + 1).toList())
    }

    /** Mientras navegas: bloquea de 60 a 460 m adelante y busca otro camino. */
    fun bloquearAdelante() {
        val s = _ui.value
        val r = s.rutas.getOrNull(s.actual) ?: return
        val y = s.yo ?: return
        var i = r.pts.indices.minByOrNull { dist(y, r.pts[it]) } ?: return
        val tramo = ArrayList<LatLon>()
        var recorrido = 0.0
        while (i < r.pts.size - 1 && recorrido < 460) {
            val a = r.pts[i]
            val b = r.pts[i + 1]
            val largo = dist(a, b)
            val pasos = max(1, (largo / 20).toInt())
            for (k in 1..pasos) {
                val f = k.toDouble() / pasos
                val d = recorrido + largo * f
                if (d in 60.0..460.0) tramo.add(LatLon(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f))
            }
            recorrido += largo
            i++
        }
        if (tramo.size < 2) {
            aviso("Ya no queda tramo por delante para bloquear.")
            return
        }
        habla.decir("Tramo bloqueado. Buscando otro camino.")
        agregarTramo(tramo)
    }

    private fun agregarTramo(t: List<LatLon>) {
        tramoNuevo = true
        _ui.update { it.copy(tramos = it.tramos + listOf(t), tramoModo = false, tramoA = null) }
        aviso("Recalculando sin ese tramo…")
        calcular()
    }

    /** Puntos repartidos a lo largo de cada tramo para que el servidor lo omita (máximo 48). */
    private fun excluidos(s: Ui): List<LatLon> {
        val out = ArrayList<LatLon>(s.bloqueos)
        for (t in s.tramos.asReversed()) {
            var total = 0.0
            for (i in 1 until t.size) total += dist(t[i - 1], t[i])
            val cada = max(60.0, total / 12)
            var meta = min(cada / 2, total / 2)
            var acum = 0.0
            for (i in 1 until t.size) {
                val largo = dist(t[i - 1], t[i])
                while (largo > 0 && meta <= acum + largo && meta < total) {
                    val f = (meta - acum) / largo
                    out.add(LatLon(t[i - 1].lat + (t[i].lat - t[i - 1].lat) * f, t[i - 1].lon + (t[i].lon - t[i - 1].lon) * f))
                    meta += cada
                }
                acum += largo
            }
        }
        return out.take(48)
    }

    fun quitarBloqueo(i: Int) {
        _ui.update { s -> s.copy(bloqueos = s.bloqueos.filterIndexed { idx, _ -> idx != i }) }
        if (_ui.value.destino != null) calcular()
    }

    fun quitarBloqueos() {
        _ui.update { it.copy(bloqueos = emptyList(), tramos = emptyList()) }
        if (_ui.value.destino != null) calcular()
    }

    fun soloMapa(v: Boolean) {
        _ui.update { it.copy(soloMapa = v, panel = Panel.Ninguno, sugerencias = emptyList()) }
    }

    fun panel(p: Panel) {
        _ui.update { it.copy(panel = p, sugerencias = emptyList()) }
    }

    // ---------- Ajustes ----------
    fun setTema(t: String) {
        prefs.tema = t
        _ui.update { it.copy(tema = t) }
    }

    /** Vuelve a leer lo guardado, después de restaurar desde la cuenta. */
    /** Nombre con el que te saludan la app y Ev. */
    fun setNombre(nombre: String) {
        val n = nombre.trim().take(30)
        if (n.isBlank()) return
        // En una rodada hay que volver a anunciarse con el nombre nuevo.
        if (_ui.value.grupo.isNotBlank()) guardarGrupo(n, _ui.value.grupo)
        else {
            prefs.nombre = n
            _ui.update { it.copy(nombre = n) }
        }
    }

    fun recargar() {
        _ui.update { it.copy(nombre = prefs.nombre, favoritos = prefs.favoritos, rutasGuardadas = prefs.rutasGuardadas, rendimiento = prefs.rendimiento, tanque = prefs.tanque) }
        viewModelScope.launch {
            val l = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Historial.leer(app) }
            _ui.update { it.copy(recorridos = l) }
        }
    }

    fun setVoz(v: Boolean) {
        prefs.voz = v
        habla.activo = v
        if (!v) habla.callar()
        _ui.update { it.copy(voz = v) }
    }

    fun setRumboArriba(v: Boolean) {
        prefs.rumboArriba = v
        _ui.update { it.copy(rumboArriba = v) }
    }

    fun setSinAutopistas(v: Boolean) {
        prefs.sinAutopistas = v
        _ui.update { it.copy(sinAutopistas = v) }
        if (_ui.value.destino != null) calcular()
    }

    fun setSinPeajes(v: Boolean) {
        prefs.sinPeajes = v
        _ui.update { it.copy(sinPeajes = v) }
        if (_ui.value.destino != null) calcular()
    }

    fun setSinTierra(v: Boolean) {
        prefs.sinTierra = v
        _ui.update { it.copy(sinTierra = v) }
        if (_ui.value.destino != null) calcular()
    }

    fun setAvisosOn(v: Boolean) {
        prefs.avisosOn = v
        _ui.update { it.copy(avisosOn = v) }
    }

    fun setAvisosVoz(v: Boolean) {
        prefs.avisosVoz = v
        _ui.update { it.copy(avisosVoz = v) }
    }

    fun setApp(pkg: String, permitida: Boolean) {
        val nuevas = if (permitida) _ui.value.apps + pkg else _ui.value.apps - pkg
        prefs.apps = nuevas
        _ui.update { it.copy(apps = nuevas) }
    }

    /** Busca una app instalada por su nombre y permite o quita sus avisos. */
    fun permitirAvisos(nombre: String, permitida: Boolean): String {
        val pm = app.packageManager
        val inicio = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val hallada = pm.queryIntentActivities(inicio, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .firstOrNull { nombre.isNotBlank() && Busqueda.grupo(nombre, it.second, "") <= 1 }
            ?: return "No encontré la app $nombre."
        setApp(hallada.first, permitida)
        return "Avisos de ${hallada.second}: ${if (permitida) "permitidos" else "quitados"}."
    }

    fun probarAviso() {
        onAvisoApp(Aviso("Aviso de prueba", "Así se ven los avisos", "Llegarán solo de las apps que elijas."))
    }

    fun setLimiteVel(v: Int) {
        prefs.limiteVel = v
        _ui.update { it.copy(limiteVel = v) }
    }

    fun setMapaTipo(t: String) {
        prefs.mapaTipo = t
        _ui.update { it.copy(mapaTipo = t) }
    }

    // ---------- Ícono del marcador ----------
    fun setIcono(f: String) {
        prefs.icono = f
        _ui.update { it.copy(icono = f) }
    }

    fun setColorIcono(i: Int) {
        prefs.colorIcono = i
        _ui.update { it.copy(colorIcono = i) }
    }

    // ---------- Rodada ----------
    fun setRodada(v: Boolean) {
        _ui.update { it.copy(rodadaOn = v, paradas = if (v) it.paradas else emptyList()) }
        if (v && _ui.value.paradas.isEmpty()) {
            _ui.value.destino?.let { d -> _ui.update { it.copy(paradas = listOf(d)) } }
        }
    }

    fun enviarMensaje(texto: String) {
        val s = _ui.value
        if (s.grupo.isBlank()) return
        viewModelScope.launch {
            try {
                Nube.enviarMensaje(s.grupo, s.nombre, texto)
                aviso("Enviado: $texto", 2500)
            } catch (e: Exception) {
                aviso("No se envió. Revisa internet.")
            }
        }
    }

    fun mantenerMapa(p: LatLon) {
        val s = _ui.value
        if (s.navegando || s.panel != Panel.Ninguno || s.tramoModo || s.evitando) return
        elegirDestino(Lugar("Punto en el mapa", p.lat, p.lon))
    }

    fun guardarComo(etiqueta: String) {
        val d = _ui.value.destino ?: return
        val nuevos = _ui.value.favoritos.filter { it.nombre != etiqueta } + Favorito(etiqueta, d.lat, d.lon, d.tipo)
        prefs.favoritos = nuevos
        _ui.update { it.copy(favoritos = nuevos) }
        aviso("Guardado como $etiqueta.", 2500)
    }

    fun guardarRuta() {
        val ps = _ui.value.paradas.ifEmpty { listOfNotNull(_ui.value.destino) }
        if (ps.isEmpty()) return
        val nombre = if (ps.size == 1) ps.last().nombre else "${ps.first().nombre} → ${ps.last().nombre}"
        val nueva = RutaGuardada(nombre, ps.map { Favorito(it.nombre, it.lat, it.lon, it.tipo) })
        val lista = (listOf(nueva) + _ui.value.rutasGuardadas.filter { it.nombre != nombre }).take(15)
        prefs.rutasGuardadas = lista
        _ui.update { it.copy(rutasGuardadas = lista) }
        aviso("Ruta guardada.", 2500)
    }

    fun cargarRuta(i: Int) {
        val r = _ui.value.rutasGuardadas.getOrNull(i) ?: return
        val ps = r.paradas.map { Lugar(it.nombre, it.lat, it.lon, tipo = it.tipo) }
        if (ps.isEmpty()) return
        detener()
        _ui.update { it.copy(rodadaOn = true, paradas = ps, destino = ps.last(), panel = Panel.Ninguno, soloMapa = false) }
        calcular()
    }

    fun borrarRuta(i: Int) {
        val lista = _ui.value.rutasGuardadas.filterIndexed { k, _ -> k != i }
        prefs.rutasGuardadas = lista
        _ui.update { it.copy(rutasGuardadas = lista) }
    }

    fun subirParada(i: Int) {
        if (i <= 0 || i >= _ui.value.paradas.size) return
        val l = _ui.value.paradas.toMutableList()
        l[i] = l[i - 1].also { l[i - 1] = l[i] }
        _ui.update { it.copy(paradas = l, destino = l.last()) }
        calcular()
    }

    fun quitarParada(i: Int) {
        val nuevas = _ui.value.paradas.filterIndexed { idx, _ -> idx != i }
        if (nuevas.isEmpty()) {
            limpiar()
            return
        }
        _ui.update { it.copy(paradas = nuevas, destino = nuevas.last()) }
        calcular()
    }

    fun compartirRuta() {
        val s = _ui.value
        val lista = if (s.paradas.isNotEmpty()) s.paradas else listOfNotNull(s.destino)
        if (lista.isEmpty()) { aviso("Primero elige un destino."); return }
        if (s.grupo.isBlank()) { aviso("Primero crea o entra a una rodada."); return }
        viewModelScope.launch {
            try {
                Nube.compartirRuta(s.grupo, s.nombre.ifBlank { "Alguien" }, lista)
                aviso("Ruta enviada al grupo.")
            } catch (e: Exception) {
                aviso("No pude enviar la ruta. Revisa internet.")
            }
        }
    }

    fun aceptarRuta() {
        val r = _ui.value.rutaComp ?: return
        _ui.update {
            it.copy(rutaComp = null, rodadaOn = true, paradas = r.paradas, destino = r.paradas.last(), panel = Panel.Ninguno, soloMapa = false)
        }
        calcular()
    }

    fun ignorarRuta() {
        _ui.update { it.copy(rutaComp = null) }
    }

    // ---------- Grupo ----------
    fun guardarGrupo(nombre: String, grupo: String) {
        // Sin nombre también se puede entrar: se pone uno automático.
        val n = nombre.trim().ifBlank { "Moto " + prefs.idEquipo.take(3).uppercase() }
        val g = grupo.uppercase().filter { it.isLetterOrDigit() }
        if (g.length < 6) {
            aviso("El código debe tener al menos 6 letras o números.")
            return
        }
        val anterior = _ui.value
        if (anterior.grupo.isNotBlank() && (anterior.grupo != g || anterior.nombre != n)) {
            viewModelScope.launch { Nube.salir(anterior.grupo, anterior.nombre) }
        }
        prefs.nombre = n
        prefs.grupo = g
        _ui.update { it.copy(nombre = n, grupo = g, miembros = emptyList(), codigoInvitado = "") }
        vistos.clear()
        arrancarGrupo()
        aviso("Entraste a la rodada $g.")
    }

    private fun codigoEn(texto: String): String? {
        val t = texto.uppercase()
        Regex("""C[ÓO]DIGO:?\s*([A-Z0-9]{6,12})""").find(t)?.let { return it.groupValues[1] }
        val solo = t.trim()
        return if (Regex("[A-Z0-9]{6,12}").matches(solo)) solo else null
    }

    /** Une con lo que haya copiado: el mensaje completo de invitación o solo el código. */
    fun unirConTexto(nombre: String, texto: String) {
        val c = codigoEn(texto)
        if (c == null) aviso("No encontré un código. Copia el mensaje de invitación y vuelve a tocar.", 6000)
        else guardarGrupo(nombre, c)
    }

    /** Alguien compartió la invitación hacia la app: se muestra lista para unirse con un toque. */
    fun recibirInvitacion(texto: String) {
        val c = codigoEn(texto) ?: return
        _ui.update { it.copy(codigoInvitado = c, panel = Panel.Grupo, soloMapa = false) }
    }

    fun crearGrupo(nombre: String) = guardarGrupo(nombre, Cifrado.nuevoCodigo())

    fun salirGrupo() {
        val s = _ui.value
        trabajoGrupo?.cancel()
        if (s.grupo.isNotBlank()) viewModelScope.launch { Nube.salir(s.grupo, s.nombre) }
        prefs.grupo = ""
        _ui.update { it.copy(grupo = "", miembros = emptyList(), rutaComp = null, grupoConectado = false) }
        vistos.clear()
        if (grababa && !s.navegando) terminarRecorrido()
        aviso("Saliste de la rodada.")
    }

    private fun arrancarGrupo() {
        trabajoGrupo?.cancel()
        val s0 = _ui.value
        if (s0.grupo.isBlank() || s0.nombre.isBlank()) return
        // Solo se ofrecen rutas compartidas desde los últimos 10 minutos.
        rutaVista = System.currentTimeMillis() - 600_000
        trabajoGrupo = viewModelScope.launch {
            var vuelta = 0
            while (true) {
                val s = _ui.value
                try {
                    val y = s.yo
                    if (y != null && vuelta % 3 == 0) {
                        Nube.publicarPos(s.grupo, Miembro(s.nombre, y.lat, y.lon, s.velKmh.toDouble(), 0))
                    }
                    val (ms, ruta) = Nube.leerGrupo(s.grupo)
                    val mios = Nube.clave(s.nombre)
                    val ahora = System.currentTimeMillis()
                    val vivos = ms.filter { it.id != Nube.miClave(s.nombre) && ahora - it.t < 180_000 }.sortedBy { it.nombre }
                    _ui.update { it.copy(miembros = vivos, grupoConectado = Nube.conectado) }
                    var msg = Nube.siguienteMensaje()
                    while (msg != null) {
                        val (de, texto) = msg
                        if (Nube.clave(de) != mios) {
                            aviso("$de: $texto", 8000)
                            habla.decir("$de dice: $texto", interrumpir = false, forzar = true)
                        }
                        msg = Nube.siguienteMensaje()
                    }
                    revisarRodada(ms.filter { it.id != Nube.miClave(s.nombre) && ahora - it.t < 600_000 }, y)
                    // Para el historial: quién de la rodada está detenido por donde pasas.
                    if (y != null && grababa) vivos.forEach { m ->
                        val donde = LatLon(m.lat, m.lon)
                        if (m.vel < 4 && dist(y, donde) < 300) grabadora.detenido(m.id.ifBlank { m.nombre }, donde)
                    }
                    if (ruta != null && ruta.t > rutaVista) {
                        rutaVista = ruta.t
                        if (Nube.clave(ruta.de) != mios) {
                            _ui.update { it.copy(rutaComp = ruta) }
                            habla.decir("${ruta.de} compartió una ruta", interrumpir = false, forzar = true)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _ui.update { it.copy(grupoConectado = false) }
                }
                vuelta++
                delay(2000)
            }
        }
    }

    // ---------- Peligros ----------
    fun reportarPeligro(tipo: String) {
        val s = _ui.value
        val y = s.yo
        if (y == null) { aviso("Todavía no tengo tu ubicación."); return }
        // Si ya hay uno igual muy cerca, se confirma en vez de duplicarlo.
        val igual = s.peligros.firstOrNull { it.tipo == tipo && dist(y, LatLon(it.lat, it.lon)) < 80 }
        _ui.update { it.copy(panel = Panel.Ninguno) }
        if (igual != null) {
            votar(igual, true)
            return
        }
        val nuevo = Peligro(java.util.UUID.randomUUID().toString().take(12), tipo, y.lat, y.lon, System.currentTimeMillis())
        votados.add(nuevo.id)
        peligrosAvisados.add(nuevo.id)
        _ui.update { it.copy(peligros = it.peligros + nuevo) }
        publicarPeligro(nuevo, "Reporte enviado: $tipo. ¡Gracias!")
    }

    private fun publicarPeligro(p: Peligro, listo: String) {
        viewModelScope.launch {
            try {
                Nube.reportar(p)
                aviso(listo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aviso("No se pudo enviar. Revisa internet.")
            }
        }
    }

    /** "Sigue ahí" alarga el reporte; dos "Ya no está" lo quitan. */
    fun votar(p: Peligro, sigue: Boolean) {
        _ui.update { it.copy(alerta = null) }
        if (!votados.add(p.id)) {
            aviso("Ya opinaste sobre este reporte.", 2500)
            return
        }
        val nuevo = if (sigue) p.copy(si = p.si + 1, no = 0, t = System.currentTimeMillis()) else p.copy(no = p.no + 1)
        _ui.update { s ->
            val resto = s.peligros.filter { it.id != p.id }
            s.copy(peligros = if (nuevo.vigente()) resto + nuevo else resto)
        }
        publicarPeligro(nuevo, if (sigue) "Confirmado, gracias." else "Anotado, gracias.")
    }

    fun verPeligro(id: String) {
        val s = _ui.value
        val p = s.peligros.firstOrNull { it.id == id } ?: return
        val d = s.yo?.let { dist(it, LatLon(p.lat, p.lon)).toInt() } ?: 0
        _ui.update { it.copy(alerta = p, alertaDist = d) }
    }

    fun cerrarAlerta() {
        _ui.update { it.copy(alerta = null) }
    }

    private fun arrancarPeligros() {
        trabajoPeligros?.cancel()
        trabajoPeligros = viewModelScope.launch {
            while (true) {
                val y = _ui.value.yo
                if (y != null) try {
                    val lista = Nube.leerPeligros(y.lat, y.lon)
                    // Conserva tus reportes locales hasta que lleguen los del servidor.
                    _ui.update { s ->
                        // Conserva los tuyos que aún no regresan del servidor.
                        val propios = s.peligros.filter { p -> p.id in votados && p.vigente() && lista.none { it.id == p.id } }
                        val nueva = lista + propios
                        if (nueva.toSet() == s.peligros.toSet()) s else s.copy(peligros = nueva)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                }
                delay(8000)
            }
        }
    }

    private fun revisarPeligros(p: LatLon) {
        val s = _ui.value
        // La tarjeta abierta va contando la distancia y se cierra al alejarte.
        s.alerta?.let { a ->
            val d = dist(p, LatLon(a.lat, a.lon)).toInt()
            _ui.update { it.copy(alertaDist = d, alerta = if (d > 450 && s.velKmh > 10) null else it.alerta) }
        }
        for (pe in s.peligros) {
            if (pe.id in peligrosAvisados) continue
            val d = dist(p, LatLon(pe.lat, pe.lon))
            // Con velocidad se avisa antes, y solo de lo que está hacia adelante.
            val alcance = max(300.0, s.velKmh / 3.6 * 20)
            if (d > alcance) continue
            if (s.velKmh > 10) {
                val rumboA = Math.toDegrees(
                    kotlin.math.atan2((pe.lon - p.lon) * kotlin.math.cos(Math.toRadians(p.lat)), pe.lat - p.lat)
                )
                val diferencia = kotlin.math.abs(((rumboA - s.rumbo + 540) % 360) - 180)
                if (diferencia > 70 && d > 60) continue
            }
            peligrosAvisados.add(pe.id)
            _ui.update { it.copy(alerta = pe, alertaDist = d.toInt()) }
            val dicho = if (pe.tipo == "Policía") "Policía reportada" else "Precaución. ${pe.tipo}"
            ev.gesticular(AnimoEv.SORPRENDIDO)
            habla.decir("$dicho a ${fmtD(d)}.", interrumpir = false, forzar = true)
            break
        }
    }

    // ---------- Seguridad: detector de choque ----------
    fun setChoque(v: Boolean) {
        prefs.choqueOn = v
        detector.encender(v)
        _ui.update { it.copy(choqueOn = v) }
        if (v && !detector.hayAcelerometro) aviso("Este teléfono no tiene acelerómetro.")
    }

    fun agregarContacto(nombre: String, tel: String) {
        val t = tel.filter { it.isDigit() || it == '+' }
        if (nombre.isBlank() || t.length < 8) { aviso("Escribe nombre y un teléfono válido."); return }
        val nuevos = _ui.value.contactos + Contacto(nombre.trim(), t)
        prefs.contactos = nuevos
        _ui.update { it.copy(contactos = nuevos) }
    }

    fun quitarContacto(i: Int) {
        val nuevos = _ui.value.contactos.filterIndexed { idx, _ -> idx != i }
        prefs.contactos = nuevos
        _ui.update { it.copy(contactos = nuevos) }
    }

    private fun alChoque() {
        // Solo cuenta si venías en movimiento: evita falsas alarmas por golpes al teléfono parado.
        if (System.currentTimeMillis() - ultVelAlta > 10_000) return
        iniciarCuenta(false)
    }

    fun simulacro() = iniciarCuenta(true)

    private fun iniciarCuenta(sim: Boolean) {
        if (_ui.value.cuentaChoque >= 0) return
        trabajoChoque?.cancel()
        _ui.update { it.copy(cuentaChoque = 30, simulacro = sim) }
        trabajoChoque = viewModelScope.launch {
            var n = 30
            while (n > 0) {
                if (n == 30 || n % 10 == 0 || n <= 5) {
                    habla.decir(if (n == 30) "Posible choque detectado. Avisaré a tus contactos en $n segundos. Toca para cancelar." else "$n", interrumpir = true, forzar = true)
                }
                delay(1000)
                n--
                _ui.update { it.copy(cuentaChoque = n) }
            }
            if (sim) {
                aviso("Simulacro terminado. No se envió nada.", 5000)
            } else {
                enviarSms()
            }
            _ui.update { it.copy(cuentaChoque = -1, simulacro = false) }
        }
    }

    fun cancelarChoque() {
        trabajoChoque?.cancel()
        habla.callar()
        _ui.update { it.copy(cuentaChoque = -1, simulacro = false) }
        aviso("Alerta cancelada.", 3000)
    }

    @Suppress("DEPRECATION")
    private fun enviarSms() {
        val s = _ui.value
        if (s.contactos.isEmpty()) { aviso("No hay contactos de emergencia guardados.", 6000); return }
        val loc = s.yo
        val enlace = if (loc != null) "https://maps.google.com/?q=${loc.lat},${loc.lon}" else "ubicacion no disponible"
        val quien = s.nombre.ifBlank { "Un motociclista" }
        val texto = "ALERTA Evening Map: $quien tuvo un posible choque. Ubicacion: $enlace. Intenta llamarle."
        var enviados = 0
        try {
            val sms = android.telephony.SmsManager.getDefault()
            s.contactos.forEach {
                sms.sendMultipartTextMessage(it.tel, null, sms.divideMessage(texto), null, null)
                enviados++
            }
        } catch (e: Exception) {
        }
        aviso(if (enviados > 0) "Aviso enviado a $enviados contacto(s)." else "No pude enviar SMS. Revisa el permiso.", 8000)
    }

    override fun onCleared() {
        ServicioGuia.poner(app, false)
        try {
            lm.removeUpdates(oyente)
        } catch (e: Exception) {
        }
        detector.encender(false)
        habla.cerrar()
        super.onCleared()
    }
}

/** Poca: queda 20 % del tanque o menos, o alcanza para menos de 40 km. */
fun esPoca(litros: Float, tanque: Float, rendimiento: Float) =
    litros <= tanque * 0.2f || litros * rendimiento < 40f
