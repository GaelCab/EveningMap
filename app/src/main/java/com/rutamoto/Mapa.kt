package com.rutamoto

import android.content.Context
import android.graphics.Paint
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.overlay.TilesOverlay
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

val OSCURO = XYTileSource(
    "CartoDark", 0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/dark_all/",
        "https://b.basemaps.cartocdn.com/dark_all/",
        "https://c.basemaps.cartocdn.com/dark_all/"
    )
)

val CLARO = XYTileSource(
    "CartoVoyager", 0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://c.basemaps.cartocdn.com/rastertiles/voyager/"
    )
)

/** Mosaicos de Esri (orden z/y/x). */
class EsriSource(nombre: String, private val ruta: String, maxZ: Int, ext: String) :
    OnlineTileSourceBase(nombre, 0, maxZ, 256, ext, arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/")) {
    override fun getTileURLString(i: Long): String =
        baseUrl + ruta + "/MapServer/tile/" + MapTileIndex.getZoom(i) + "/" + MapTileIndex.getY(i) + "/" + MapTileIndex.getX(i)
}

val SATELITE = EsriSource("EsriSatelite", "World_Imagery", 19, ".jpg")
val RELIEVE = EsriSource("EsriRelieve", "World_Topo_Map", 19, ".jpg")
val ETIQUETAS = EsriSource("EsriEtiquetas", "Reference/World_Boundaries_and_Places", 19, ".png")

/** Envuelve el mapa de OpenStreetMap y dibuja encima la ruta, tu posición y los puntos. */
class MapaHolder(private val ctx: Context, private val vm: AppVM) {
    val mapa = MapView(ctx)

    private var estiloPintado: String? = null
    private var etiquetas: TilesOverlay? = null
    private val eventos = MapEventsOverlay(object : MapEventsReceiver {
        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
            vm.toqueMapa(LatLon(p.latitude, p.longitude))
            return true
        }

        override fun longPressHelper(p: GeoPoint): Boolean = false
    })
    private var marcaYo: Marker? = null
    private var marcaDest: Marker? = null
    private var lineas: List<Polyline> = emptyList()
    private var marcasBloqueo: List<Marker> = emptyList()
    private var rutasPintadas: List<Ruta>? = null
    private var actualPintado = -1
    private var tonoPintado: Boolean? = null
    private var bloqueosPintados: List<LatLon>? = null
    private var destinoPintado: Lugar? = null
    private var ultimoCentrar = -1
    private var ultimoAjuste = 0
    private var iconoPintado = ""
    private var marcasMiembros: List<Marker> = emptyList()
    private var miembrosPintados: List<Miembro>? = null
    private var marcasPeligro: List<Marker> = emptyList()
    private var peligrosPintados: List<Peligro>? = null
    private var marcasParadas: List<Marker> = emptyList()
    private var paradasPintadas: List<Lugar>? = null
    private val dibujoPeligro by lazy { iconoPeligro(ctx) }

    init {
        Configuration.getInstance().apply {
            userAgentValue = ctx.packageName
            osmdroidBasePath = File(ctx.cacheDir, "osmdroid")
            osmdroidTileCache = File(ctx.cacheDir, "osmdroid/tiles")
        }
        mapa.setMultiTouchControls(true)
        mapa.zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        mapa.isTilesScaledToDpi = true
        mapa.minZoomLevel = 3.0
        mapa.maxZoomLevel = 19.0
        mapa.controller.setZoom(15.0)
        mapa.controller.setCenter(GeoPoint(19.43, -99.13))
        mapa.overlays.add(eventos)
        mapa.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_MOVE) vm.dejarDeSeguir()
            false
        }
    }

    fun zoom(delta: Int) {
        mapa.controller.setZoom(mapa.zoomLevelDouble + delta)
    }

    private fun crearMarca(icono: Int, ax: Float, ay: Float): Marker {
        val m = Marker(mapa)
        m.icon = ContextCompat.getDrawable(ctx, icono)
        m.setAnchor(ax, ay)
        m.setInfoWindow(null)
        return m
    }

    fun render(ui: Ui, pal: Pal) {
        val m = mapa

        val estilo = if (ui.mapaTipo == "estandar") (if (pal.oscuro) "oscuro" else "claro") else ui.mapaTipo
        if (estilo != estiloPintado) {
            estiloPintado = estilo
            m.setTileSource(
                when (estilo) {
                    "satelite" -> SATELITE
                    "relieve" -> RELIEVE
                    "oscuro" -> OSCURO
                    else -> CLARO
                }
            )
            etiquetas?.let { m.overlays.remove(it) }
            etiquetas = null
            if (estilo == "satelite") {
                val prov = MapTileProviderBasic(ctx)
                prov.tileSource = ETIQUETAS
                val ov = TilesOverlay(prov, ctx)
                ov.loadingBackgroundColor = android.graphics.Color.TRANSPARENT
                ov.loadingLineColor = android.graphics.Color.TRANSPARENT
                m.overlays.add(0, ov)
                etiquetas = ov
            }
        }

        // Rutas
        if (ui.rutas !== rutasPintadas || ui.actual != actualPintado || tonoPintado != pal.oscuro) {
            lineas.forEach { m.overlays.remove(it) }
            val nuevas = ui.rutas.mapIndexed { i, r ->
                val sel = i == ui.actual
                Polyline().apply {
                    setPoints(r.pts.map { GeoPoint(it.lat, it.lon) })
                    outlinePaint.color = (if (sel) pal.ruta else pal.ruta2).toArgb()
                    outlinePaint.strokeWidth = if (sel) 24f else 15f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    setOnClickListener { _, _, p ->
                        vm.toqueLinea(i, LatLon(p.latitude, p.longitude))
                        true
                    }
                }
            }
            // Primero la elegida, luego las alternas, para que la elegida quede arriba.
            val tope = m.overlays.indexOf(eventos) + 1
            nuevas.getOrNull(ui.actual)?.let { m.overlays.add(tope, it) }
            nuevas.forEachIndexed { i, l -> if (i != ui.actual) m.overlays.add(tope, l) }
            lineas = nuevas
            rutasPintadas = ui.rutas
            actualPintado = ui.actual
            tonoPintado = pal.oscuro
        }

        // Destino
        if (ui.destino !== destinoPintado) {
            destinoPintado = ui.destino
            marcaDest?.let { m.overlays.remove(it) }
            marcaDest = null
            ui.destino?.let { d ->
                val mk = crearMarca(R.drawable.ic_pin, Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                mk.position = GeoPoint(d.lat, d.lon)
                m.overlays.add(mk)
                marcaDest = mk
            }
        }

        // Calles evitadas
        if (ui.bloqueos !== bloqueosPintados) {
            bloqueosPintados = ui.bloqueos
            marcasBloqueo.forEach { m.overlays.remove(it) }
            marcasBloqueo = ui.bloqueos.mapIndexed { i, b ->
                val mk = crearMarca(R.drawable.ic_bloqueo, Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                mk.position = GeoPoint(b.lat, b.lon)
                mk.setOnMarkerClickListener { _, _ ->
                    vm.quitarBloqueo(i)
                    true
                }
                m.overlays.add(mk)
                mk
            }
        }

        // Paradas de la rodada (todas menos la última, que es el destino)
        if (ui.paradas !== paradasPintadas) {
            paradasPintadas = ui.paradas
            marcasParadas.forEach { m.overlays.remove(it) }
            marcasParadas = ui.paradas.dropLast(1).map { l ->
                val mk = crearMarca(R.drawable.ic_pin, Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                mk.position = GeoPoint(l.lat, l.lon)
                mk.setOnMarkerClickListener { _, _ -> vm.aviso("Parada: " + l.nombre); true }
                m.overlays.add(mk)
                mk
            }
        }

        // Zonas peligrosas reportadas
        if (ui.peligros !== peligrosPintados) {
            peligrosPintados = ui.peligros
            marcasPeligro.forEach { m.overlays.remove(it) }
            marcasPeligro = ui.peligros.map { p ->
                val mk = Marker(m)
                mk.icon = dibujoPeligro
                mk.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                mk.setInfoWindow(null)
                mk.position = GeoPoint(p.lat, p.lon)
                mk.setOnMarkerClickListener { _, _ -> vm.aviso("Peligro: " + p.tipo, 4000); true }
                m.overlays.add(mk)
                mk
            }
        }

        // Compañeros del grupo
        if (ui.miembros !== miembrosPintados) {
            miembrosPintados = ui.miembros
            marcasMiembros.forEach { m.overlays.remove(it) }
            marcasMiembros = ui.miembros.map { p ->
                val mk = Marker(m)
                mk.icon = iconoMiembro(ctx, p.nombre)
                mk.setAnchor(Marker.ANCHOR_CENTER, 0.33f)
                mk.setInfoWindow(null)
                mk.position = GeoPoint(p.lat, p.lon)
                mk.setOnMarkerClickListener { _, _ -> vm.aviso(p.nombre + " · " + p.vel.toInt() + " km/h", 4000); true }
                m.overlays.add(mk)
                mk
            }
        }

        // Tu posición
        val y = ui.yo
        if (y != null) {
            val g = GeoPoint(y.lat, y.lon)
            var mk = marcaYo
            if (mk == null) {
                mk = Marker(m)
                mk.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                mk.setInfoWindow(null)
                marcaYo = mk
            }
            val clave = ui.icono + ui.colorIcono
            if (clave != iconoPintado) {
                iconoPintado = clave
                mk.icon = iconoYo(ctx, ui.icono, ui.colorIcono)
            }
            m.overlays.remove(mk)
            m.overlays.add(mk)
            mk.position = g
            val rumboArriba = ui.navegando && ui.rumboArriba && ui.siguiendo
            mk.rotation = if (rumboArriba) 0f else -ui.rumbo
            m.mapOrientation = if (rumboArriba) -ui.rumbo else 0f
            if (ui.centrarN != ultimoCentrar) {
                ultimoCentrar = ui.centrarN
                m.controller.setZoom(if (ui.navegando) 17.5 else 16.0)
                m.controller.setCenter(g)
            } else if (ui.siguiendo) {
                m.controller.animateTo(g)
            }
        }

        // Encuadrar la ruta recién calculada
        if (ui.ajusteN != ultimoAjuste) {
            ultimoAjuste = ui.ajusteN
            val r = ui.rutas.getOrNull(ui.actual)
            if (r != null && r.pts.size > 1 && !ui.navegando) {
                m.mapOrientation = 0f
                val caja = BoundingBox.fromGeoPoints(r.pts.map { GeoPoint(it.lat, it.lon) })
                m.post { m.zoomToBoundingBox(caja, true, 160) }
            }
        }

        m.invalidate()
    }
}

@Composable
fun MapaView(holder: MapaHolder, ui: Ui, pal: Pal, modifier: Modifier) {
    DisposableEffect(Unit) {
        onDispose { holder.mapa.onDetach() }
    }
    AndroidView(
        factory = { holder.mapa },
        modifier = modifier,
        update = { holder.render(ui, pal) }
    )
}
