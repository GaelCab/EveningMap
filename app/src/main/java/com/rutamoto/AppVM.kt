package com.rutamoto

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

enum class Panel { Ninguno, Musica, Favoritos, Ajustes, Apps, Detalles, Icono, Grupo, Peligros, Seguridad }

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
    val bloqueos: List<LatLon> = emptyList(),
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
    val dbUrl: String = "",
    val miembros: List<Miembro> = emptyList(),
    val peligros: List<Peligro> = emptyList(),
    val paradas: List<Lugar> = emptyList(),
    val rodadaOn: Boolean = false,
    val rutaComp: RutaComp? = null,
    val contactos: List<Contacto> = emptyList(),
    val choqueOn: Boolean = false,
    val cuentaChoque: Int = -1,
    val simulacro: Boolean = false
)

class AppVM(private val app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    private val habla = Speaker(app)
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
            icono = prefs.icono,
            colorIcono = prefs.colorIcono,
            nombre = prefs.nombre,
            grupo = prefs.grupo,
            dbUrl = prefs.dbUrl,
            contactos = prefs.contactos,
            choqueOn = prefs.choqueOn,
            accesoAvisos = MediaBridge.tieneAcceso(app)
        )
    )
    val ui: StateFlow<Ui> = _ui

    private var ubicacionActiva = false
    private var trabajoRuta: Job? = null
    private var trabajoAviso: Job? = null
    private var trabajoSeguir: Job? = null
    private var hablado = -1
    private var fuera = 0
    private var avisoId = 0L
    private var trabajoGrupo: Job? = null
    private var trabajoPeligros: Job? = null
    private var trabajoChoque: Job? = null
    private var ultVelAlta = 0L
    private var rutaVista = -1L
    private val peligrosAvisados = HashSet<String>()
    private val detector = DetectorChoque(app) { alChoque() }

    init {
        habla.activo = prefs.voz
        viewModelScope.launch { Avisos.flujo.collect { onAvisoApp(it) } }
        detector.encender(prefs.choqueOn)
        arrancarGrupo()
        arrancarPeligros()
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
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { alUbicacion(it) }
            } else {
                aviso("Activa la ubicación (GPS) del teléfono.", 6000)
            }
        } catch (e: SecurityException) {
            aviso("Falta el permiso de ubicación.", 6000)
        }
    }

    private fun alUbicacion(l: Location) {
        val p = LatLon(l.latitude, l.longitude)
        val vel = if (l.hasSpeed()) l.speed * 3.6f else _ui.value.velKmh
        val rum = if (l.hasBearing() && l.speed > 1.5f) l.bearing else _ui.value.rumbo
        val primera = _ui.value.yo == null
        _ui.update { it.copy(yo = p, velKmh = vel, rumbo = rum, centrarN = if (primera) it.centrarN + 1 else it.centrarN) }
        if (vel > 20f) ultVelAlta = System.currentTimeMillis()
        revisarPeligros(p)
        if (_ui.value.navegando) avanzar()
    }

    fun refrescarAcceso() {
        _ui.update { it.copy(accesoAvisos = MediaBridge.tieneAcceso(app)) }
    }

    // ---------- Mensajes ----------
    fun aviso(texto: String, ms: Long = 4000) {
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
    fun buscar(q: String, elegirPrimero: Boolean = false) {
        val t = q.trim()
        if (t.isEmpty()) return
        viewModelScope.launch {
            _ui.update { it.copy(buscando = true) }
            try {
                val l = Net.buscar(t, _ui.value.yo)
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
        _ui.update {
            val ps = if (it.rodadaOn) it.paradas + l else emptyList()
            it.copy(destino = l, paradas = ps, sugerencias = emptyList(), panel = Panel.Ninguno, soloMapa = false)
        }
        calcular()
    }

    private fun opciones() = OpcionesRuta(_ui.value.sinAutopistas, _ui.value.sinPeajes, _ui.value.sinTierra)

    fun calcular() {
        val s = _ui.value
        val d = s.destino ?: return
        val o = s.yo
        if (o == null) {
            aviso("Todavía no tengo tu ubicación.")
            return
        }
        trabajoRuta?.cancel()
        trabajoRuta = viewModelScope.launch {
            _ui.update { it.copy(calculando = true) }
            try {
                val vias = s.paradas.dropLast(1).map { LatLon(it.lat, it.lon) }
                val r = Net.rutas(o, LatLon(d.lat, d.lon), s.bloqueos, opciones(), vias)
                hablado = -1
                fuera = 0
                _ui.update { it.copy(rutas = r.rutas, actual = 0, sig = 1, calculando = false, ajusteN = it.ajusteN + 1) }
                if (r.nota != null) aviso(r.nota, 6000)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(calculando = false) }
                aviso(if (s.bloqueos.isNotEmpty()) "No hay ruta evitando esos puntos. Quita alguno." else "No pude calcular la ruta. Intenta de nuevo.")
            }
        }
    }

    fun elegirRuta(i: Int) {
        hablado = -1
        _ui.update { it.copy(actual = i, sig = 1) }
    }

    fun limpiar() {
        detener()
        trabajoRuta?.cancel()
        _ui.update {
            it.copy(destino = null, paradas = emptyList(), rutas = emptyList(), actual = 0, sugerencias = emptyList(), calculando = false, panel = Panel.Ninguno)
        }
        centrar()
    }

    fun toggleFavorito() {
        val d = _ui.value.destino ?: return
        val actuales = _ui.value.favoritos
        val ya = actuales.any { Math.abs(it.lat - d.lat) < 1e-5 && Math.abs(it.lon - d.lon) < 1e-5 }
        val nuevos = if (ya) actuales.filter { !(Math.abs(it.lat - d.lat) < 1e-5 && Math.abs(it.lon - d.lon) < 1e-5) }
        else actuales + Favorito(d.nombre, d.lat, d.lon)
        prefs.favoritos = nuevos
        _ui.update { it.copy(favoritos = nuevos) }
        aviso(if (ya) "Quitado de favoritos." else "Guardado en favoritos.", 2000)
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
        _ui.update { it.copy(navegando = true, sig = 1, siguiendo = true, panel = Panel.Ninguno, centrarN = it.centrarN + 1) }
        r.maniobras.firstOrNull()?.let { habla.decir(it.instruccion) }
        avanzar()
    }

    fun detener() {
        habla.callar()
        _ui.update { it.copy(navegando = false) }
    }

    private fun puntoDe(r: Ruta, m: Maniobra): LatLon = r.pts[m.inicio.coerceIn(0, r.pts.size - 1)]

    private fun avanzar() {
        val s = _ui.value
        val r = s.rutas.getOrNull(s.actual) ?: return
        val y = s.yo ?: return
        val m = r.maniobras
        if (m.isEmpty() || r.pts.isEmpty()) return
        if (dist(y, r.pts.last()) < 30) {
            habla.decir("Has llegado a tu destino.")
            aviso("Llegaste a tu destino.")
            detener()
            return
        }
        var sig = s.sig.coerceIn(0, m.size - 1)
        while (sig < m.size - 1 && dist(y, puntoDe(r, m[sig])) < 35) sig++
        val d = dist(y, puntoDe(r, m[sig]))
        val umbral = max(150.0, min(600.0, s.velKmh / 3.6 * 12))
        if (d < umbral && hablado != sig) {
            hablado = sig
            habla.decir("En ${fmtD(d)}, ${m[sig].verbal}")
        }
        var km = d / 1000
        var seg = 0.0
        for (i in sig until m.size) {
            km += m[i].km
            seg += m[i].seg
        }
        if (sig > 0 && m[sig - 1].km > 0) {
            seg += m[sig - 1].seg * min(1.0, (d / 1000) / m[sig - 1].km)
        }
        _ui.update { it.copy(sig = sig, distSig = d, restKm = km, restSeg = seg) }
        if (distRuta(y, r.pts) > 80) {
            fuera++
            if (fuera >= 3 && !s.calculando) {
                fuera = 0
                habla.decir("Recalculando ruta.")
                aviso("Recalculando ruta…")
                calcular()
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
        if (s.evitando) {
            bloquear(p)
            return
        }
        if (s.navegando) return
        _ui.update { it.copy(sugerencias = listOf(Lugar("Punto en el mapa", p.lat, p.lon, "Tocaste el mapa"))) }
    }

    fun toqueLinea(i: Int, p: LatLon) {
        if (_ui.value.evitando) bloquear(p) else elegirRuta(i)
    }

    fun toggleEvitar() {
        val v = !_ui.value.evitando
        _ui.update { it.copy(evitando = v) }
        aviso(if (v) "Toca una calle del mapa para evitarla. Toca un punto rojo para quitarlo." else "Modo evitar apagado.", if (v) 6000 else 2500)
    }

    private fun bloquear(p: LatLon) {
        _ui.update { it.copy(bloqueos = it.bloqueos + p) }
        if (_ui.value.destino != null) calcular()
    }

    fun quitarBloqueo(i: Int) {
        _ui.update { s -> s.copy(bloqueos = s.bloqueos.filterIndexed { idx, _ -> idx != i }) }
        if (_ui.value.destino != null) calcular()
    }

    fun quitarBloqueos() {
        _ui.update { it.copy(bloqueos = emptyList()) }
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

    fun setVoz(v: Boolean) {
        prefs.voz = v
        habla.activo = v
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

    fun probarAviso() {
        onAvisoApp(Aviso("Aviso de prueba", "Así se ven los avisos", "Llegarán solo de las apps que elijas."))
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
        if (s.grupo.isBlank() || s.dbUrl.isBlank()) { aviso("Primero entra a un grupo."); return }
        viewModelScope.launch {
            try {
                Nube.compartirRuta(s.dbUrl, s.grupo, s.nombre.ifBlank { "Alguien" }, lista)
                aviso("Ruta enviada al grupo.")
            } catch (e: Exception) {
                aviso("No pude enviar la ruta. Revisa internet y el servidor.")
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
    fun guardarGrupo(nombre: String, grupo: String, db: String) {
        val n = nombre.trim()
        val g = grupo.trim()
        val d = db.trim().trimEnd('/')
        if (n.isBlank() || g.isBlank() || !d.startsWith("https://")) {
            aviso("Escribe tu nombre, el código del grupo y la dirección del servidor (https://…).", 6000)
            return
        }
        val anterior = _ui.value
        if (anterior.grupo.isNotBlank() && (anterior.grupo != g || anterior.nombre != n)) {
            viewModelScope.launch { Nube.salir(anterior.dbUrl, anterior.grupo, anterior.nombre) }
        }
        prefs.nombre = n; prefs.grupo = g; prefs.dbUrl = d
        _ui.update { it.copy(nombre = n, grupo = g, dbUrl = d) }
        rutaVista = -1L
        arrancarGrupo()
        arrancarPeligros()
        aviso("Entraste al grupo $g.")
    }

    fun salirGrupo() {
        val s = _ui.value
        trabajoGrupo?.cancel()
        if (s.grupo.isNotBlank()) viewModelScope.launch { Nube.salir(s.dbUrl, s.grupo, s.nombre) }
        prefs.grupo = ""
        _ui.update { it.copy(grupo = "", miembros = emptyList(), rutaComp = null) }
        aviso("Saliste del grupo.")
    }

    private fun arrancarGrupo() {
        trabajoGrupo?.cancel()
        val s0 = _ui.value
        if (s0.grupo.isBlank() || s0.dbUrl.isBlank() || s0.nombre.isBlank()) return
        trabajoGrupo = viewModelScope.launch {
            while (true) {
                val s = _ui.value
                try {
                    s.yo?.let { Nube.publicarPos(s.dbUrl, s.grupo, Miembro(s.nombre, it.lat, it.lon, s.velKmh.toDouble(), 0)) }
                    val (ms, maxT, ruta) = Nube.leerGrupo(s.dbUrl, s.grupo)
                    val mios = Nube.clave(s.nombre)
                    val vivos = ms.filter { Nube.clave(it.nombre) != mios && maxT - it.t < 120_000 }
                    _ui.update { it.copy(miembros = vivos) }
                    if (ruta != null) {
                        if (rutaVista == -1L) rutaVista = ruta.t
                        else if (ruta.t > rutaVista) {
                            rutaVista = ruta.t
                            if (Nube.clave(ruta.de) != mios) {
                                _ui.update { it.copy(rutaComp = ruta) }
                                habla.decir("${ruta.de} compartió una ruta", interrumpir = false, forzar = true)
                            }
                        }
                    } else if (rutaVista == -1L) rutaVista = 0L
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                }
                delay(5000)
            }
        }
    }

    // ---------- Peligros ----------
    fun reportarPeligro(tipo: String) {
        val s = _ui.value
        val y = s.yo
        if (y == null) { aviso("Todavía no tengo tu ubicación."); return }
        if (s.dbUrl.isBlank()) { aviso("Primero escribe la dirección del servidor en Grupo.", 6000); return }
        val local = Peligro("local" + System.currentTimeMillis(), tipo, y.lat, y.lon, System.currentTimeMillis())
        peligrosAvisados.add(local.id)
        _ui.update { it.copy(peligros = it.peligros + local, panel = Panel.Ninguno) }
        viewModelScope.launch {
            try {
                Nube.reportar(s.dbUrl, tipo, y.lat, y.lon)
                aviso("Reporte enviado: $tipo.")
            } catch (e: Exception) {
                aviso("No se pudo enviar el reporte. Revisa internet.")
            }
        }
    }

    private fun arrancarPeligros() {
        trabajoPeligros?.cancel()
        if (_ui.value.dbUrl.isBlank()) return
        trabajoPeligros = viewModelScope.launch {
            while (true) {
                val db = _ui.value.dbUrl
                if (db.isBlank()) break
                try {
                    val lista = Nube.leerPeligros(db)
                    _ui.update { it.copy(peligros = lista) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                }
                delay(60_000)
            }
        }
    }

    private fun revisarPeligros(p: LatLon) {
        val s = _ui.value
        for (pe in s.peligros) {
            if (pe.id in peligrosAvisados) continue
            if (dist(p, LatLon(pe.lat, pe.lon)) < 300) {
                peligrosAvisados.add(pe.id)
                aviso("Peligro adelante: ${pe.tipo}", 6000)
                habla.decir("Precaución. ${pe.tipo} adelante.", interrumpir = false, forzar = true)
                break
            }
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
        val texto = "ALERTA RutaMoto: $quien tuvo un posible choque. Ubicacion: $enlace. Intenta llamarle."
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
        try {
            lm.removeUpdates(oyente)
        } catch (e: Exception) {
        }
        detector.encender(false)
        habla.cerrar()
        super.onCleared()
    }
}
