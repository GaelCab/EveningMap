package com.rutamoto

import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.BackgroundLayer
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.view.animation.LinearInterpolator
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

private const val DIA = "https://tiles.openfreemap.org/styles/liberty"
private const val NOCHE = "https://tiles.openfreemap.org/styles/dark"
private const val SIMPLE = "https://tiles.openfreemap.org/styles/bright"
private const val SATELITE = """{"version":8,"sources":{"s":{"type":"raster","tileSize":256,"maxzoom":19,
"attribution":"Esri","tiles":["https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"]},
"n":{"type":"raster","tileSize":256,"maxzoom":19,"tiles":["https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}"]}},
"layers":[{"id":"s","type":"raster","source":"s"},{"id":"n","type":"raster","source":"n"}]}"""

/** Qué lugares del mapa se muestran: categoría, campo del mosaico y sus valores. Los últimos tienen prioridad. */
private val POIS = listOf(
    Triple(Categoria.ESCUELA, "class", listOf("school", "college")),
    Triple(Categoria.PARQUE, "class", listOf("park")),
    Triple(Categoria.ESTACIONAMIENTO, "class", listOf("parking")),
    Triple(Categoria.BANCO, "subclass", listOf("bank", "atm")),
    Triple(Categoria.HOTEL, "class", listOf("lodging")),
    Triple(Categoria.BAR, "class", listOf("bar", "beer")),
    Triple(Categoria.TIENDA, "subclass", listOf("convenience", "supermarket", "bakery", "greengrocer", "mall")),
    Triple(Categoria.FARMACIA, "subclass", listOf("pharmacy", "chemist")),
    Triple(Categoria.CAFE, "class", listOf("cafe", "ice_cream")),
    Triple(Categoria.COMIDA, "class", listOf("restaurant", "fast_food")),
    Triple(Categoria.TALLER, "subclass", listOf("car_repair", "motorcycle", "motorcycle_repair", "tyres", "car_parts")),
    Triple(Categoria.HOSPITAL, "subclass", listOf("hospital", "clinic")),
    Triple(Categoria.GASOLINA, "class", listOf("fuel"))
)

/** Mapa vectorial (MapLibre) con edificios en 3D, vista inclinada al navegar y capas propias. */
class MapaHolder(private val ctx: Context, private val vm: AppVM) {
    val mapa: MapView

    private var map: MapLibreMap? = null
    private var estilo: Style? = null
    private var estiloPedido = ""
    private var ultimoUi: Ui? = null
    private var ultimoPal: Pal? = null

    private var rutasPintadas: List<Ruta>? = null
    private var uiPintar: Ui? = null
    private var actualPintado = -1
    private var restoPintado: List<LatLon>? = null
    private var animRuta: ValueAnimator? = null
    private var animPos: ValueAnimator? = null
    private var animPulso: ValueAnimator? = null
    private var posicion: LatLng? = null
    private var objetivo: LatLng? = null
    private var rumbo = 0f
    private var ultimoCentrar = -1
    private var ultimoAjuste = 0
    private var ultimoCercanos = 0
    private var navegaba = false

    init {
        MapLibre.getInstance(ctx.applicationContext)
        val opciones = MapLibreMapOptions.createFromAttributes(ctx).textureMode(true)
        mapa = MapView(ctx, opciones)
        mapa.onCreate(null)
        mapa.getMapAsync { m ->
            map = m
            m.uiSettings.isLogoEnabled = false
            m.uiSettings.isCompassEnabled = false
            m.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder().target(LatLng(19.43, -99.13)).zoom(14.0).build()
                )
            )
            m.addOnMapClickListener { p -> tocar(p); true }
            m.addOnMapLongClickListener { p -> vm.mantenerMapa(LatLon(p.latitude, p.longitude)); true }
            m.addOnCameraMoveStartedListener { razon ->
                if (razon == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) vm.dejarDeSeguir()
            }
            repintar()
        }
    }

    fun zoom(delta: Int) {
        map?.animateCamera(CameraUpdateFactory.zoomBy(delta.toDouble()), 350)
    }

    fun render(ui: Ui, pal: Pal) {
        ultimoUi = ui
        ultimoPal = pal
        repintar()
    }

    fun cerrar() {
        animRuta?.cancel()
        animPos?.cancel()
        animPulso?.cancel()
        estilo = null
        map = null
    }

    private fun repintar() {
        val m = map ?: return
        val ui = ultimoUi ?: return
        val pal = ultimoPal ?: return
        val pedido = when (ui.mapaTipo) {
            "satelite" -> "satelite"
            "estandar" -> SIMPLE
            else -> if (pal.oscuro) NOCHE else DIA
        }
        if (pedido != estiloPedido) {
            estiloPedido = pedido
            estilo = null
            val b = if (pedido == "satelite") Style.Builder().fromJson(SATELITE) else Style.Builder().fromUri(pedido)
            m.setStyle(b) { s ->
                if (estiloPedido == pedido) {
                    estilo = s
                    preparar(s, pal)
                    rutasPintadas = null
                    restoPintado = null
                    repintar()
                }
            }
            return
        }
        val s = estilo ?: return
        pintar(m, s, ui, pal)
    }

    private fun drawable(id: Int): Bitmap = ContextCompat.getDrawable(ctx, id)!!.toBitmap()

    /** Mapa nocturno: azul eléctrico profundo, manzanas azuladas y calles luminosas discretas. */
    private fun oscurecer(s: Style) {
        val fondo = 0xFF000000.toInt()
        val manzana = 0xFF0B0720.toInt()
        s.layers.forEach { capa ->
            val id = capa.id
            when {
                capa is BackgroundLayer -> capa.setProperties(PropertyFactory.backgroundColor(fondo))
                capa is FillLayer -> capa.setProperties(
                    PropertyFactory.fillColor(if (id.contains("water")) 0xFF150B36.toInt() else manzana)
                )
                capa is FillExtrusionLayer -> capa.setProperties(PropertyFactory.fillExtrusionColor(manzana))
                capa is LineLayer && (id.contains("road") || id.contains("highway") || id.contains("bridge") || id.contains("tunnel")) -> {
                    val grande = listOf("motorway", "trunk", "primary", "secondary", "major").any { id.contains(it) }
                    val color = if (id.contains("casing")) fondo else if (grande) 0xFF4A3882.toInt() else 0xFF25134D.toInt()
                    capa.setProperties(PropertyFactory.lineColor(color))
                }
                capa is SymbolLayer -> capa.setProperties(
                    PropertyFactory.textColor(0xFF9A8CC0.toInt()), PropertyFactory.textHaloColor(fondo)
                )
            }
        }
    }

    private fun preparar(s: Style, pal: Pal) {
        // Edificios en 3D (solo en estilos vectoriales que no los traen).
        if (s.getSource("openmaptiles") != null && s.getLayer("building-3d") == null) {
            val edificios = FillExtrusionLayer("em-3d", "openmaptiles")
            edificios.sourceLayer = "building"
            edificios.minZoom = 15f
            edificios.setProperties(
                PropertyFactory.fillExtrusionColor(if (pal.oscuro) 0xFF140B2E.toInt() else 0xFFE2E8F0.toInt()),
                PropertyFactory.fillExtrusionHeight(Expression.get("render_height")),
                PropertyFactory.fillExtrusionOpacity(0.75f)
            )
            s.addLayer(edificios)
        }
        if (pal.oscuro && s.getSource("openmaptiles") != null) oscurecer(s)
        // Terracería y caminos sin pavimentar, punteados para distinguirlos de noche.
        if (s.getSource("openmaptiles") != null && s.getLayer("em-tierra") == null) {
            val tierra = LineLayer("em-tierra", "openmaptiles")
            tierra.sourceLayer = "transportation"
            tierra.minZoom = 11f
            tierra.setFilter(
                Expression.any(
                    Expression.eq(Expression.get("class"), Expression.literal("track")),
                    Expression.eq(Expression.get("surface"), Expression.literal("unpaved"))
                )
            )
            tierra.setProperties(
                PropertyFactory.lineColor(if (pal.oscuro) 0xFF6D9BE8.toInt() else 0xFF8D7B62.toInt()),
                PropertyFactory.lineWidth(1.8f),
                PropertyFactory.lineDasharray(arrayOf(2f, 2f))
            )
            val nombres = s.layers.firstOrNull { it is SymbolLayer }?.id
            if (nombres != null) s.addLayerBelow(tierra, nombres) else s.addLayer(tierra)
        }
        ponerLugares(s, pal)
        s.addImage("bloqueo", drawable(R.drawable.ic_bloqueo))
        listOf("em-rutas", "em-tramos", "em-bloqueos", "em-paradas", "em-peligros", "em-miembros", "em-cercanos", "em-yo").forEach {
            s.addSource(GeoJsonSource(it))
        }
        val principal = Expression.eq(Expression.get("sel"), Expression.literal(1))
        val alterna = Expression.eq(Expression.get("sel"), Expression.literal(0))
        fun linea(id: String, fuente: String, color: Int, ancho: Float) = LineLayer(id, fuente).withProperties(
            PropertyFactory.lineColor(color),
            PropertyFactory.lineWidth(ancho),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
        s.addLayer(linea("em-alterna", "em-rutas", pal.ruta2.toArgb(), 6f).withFilter(alterna))
        s.addLayer(linea("em-borde", "em-rutas", if (pal.oscuro) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), 16f).withFilter(principal))
        s.addLayer(linea("em-principal", "em-rutas", pal.ruta.toArgb(), 11f).withFilter(principal))
        s.addLayer(linea("em-tramo", "em-tramos", 0xFFE53935.toInt(), 9f))
        s.addLayer(CircleLayer("em-pulso", "em-yo"))
        fun simbolos(id: String, fuente: String, imagen: Expression, ancla: String) =
            SymbolLayer(id, fuente).withProperties(
                PropertyFactory.iconImage(imagen),
                PropertyFactory.iconAnchor(ancla),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        val img = Expression.get("img")
        s.addLayer(simbolos("em-l-paradas", "em-paradas", img, Property.ICON_ANCHOR_BOTTOM))
        s.addLayer(simbolos("em-l-bloqueos", "em-bloqueos", img, Property.ICON_ANCHOR_CENTER))
        s.addLayer(simbolos("em-l-peligros", "em-peligros", img, Property.ICON_ANCHOR_CENTER))
        s.addLayer(simbolos("em-l-miembros", "em-miembros", img, Property.ICON_ANCHOR_CENTER))
        val capaCercanos = simbolos("em-l-cercanos", "em-cercanos", img, Property.ICON_ANCHOR_BOTTOM)
        capaCercanos.setProperties(
            PropertyFactory.textField(Expression.get("n")),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(11f),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
            PropertyFactory.textOffset(arrayOf(0f, 0.4f)),
            PropertyFactory.textMaxWidth(9f),
            PropertyFactory.textOptional(true),
            PropertyFactory.textAllowOverlap(false),
            PropertyFactory.textColor(if (pal.oscuro) 0xFFF1F5F9.toInt() else 0xFF1E293B.toInt()),
            PropertyFactory.textHaloColor(if (pal.oscuro) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()),
            PropertyFactory.textHaloWidth(1.6f)
        )
        s.addLayer(capaCercanos)
        val yo = simbolos("em-l-yo", "em-yo", img, Property.ICON_ANCHOR_CENTER)
        yo.setProperties(
            PropertyFactory.iconRotate(Expression.get("r")),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP)
        )
        s.addLayer(yo)
    }

    /** Comida, cafés, gasolineras y demás lugares, con ícono propio de día y de noche. */
    private fun ponerLugares(s: Style, pal: Pal) {
        if (s.getSource("openmaptiles") == null) return
        // Se ocultan los del estilo base para que no salgan dos veces.
        s.layers.forEach {
            if (it is SymbolLayer && it.sourceLayer == "poi") it.setProperties(PropertyFactory.visibility(Property.NONE))
        }
        val densidad = ctx.resources.displayMetrics.density
        POIS.forEach { (cat, campo, valores) ->
            s.addImage("poi-${cat.id}", marcadorPoi(densidad, cat))
            val capa = SymbolLayer("em-poi-${cat.id}", "openmaptiles")
            capa.sourceLayer = "poi"
            capa.minZoom = 13.5f
            capa.setFilter(
                Expression.any(*valores.map { Expression.eq(Expression.get(campo), Expression.literal(it)) }.toTypedArray())
            )
            capa.setProperties(
                PropertyFactory.iconImage("poi-${cat.id}"),
                PropertyFactory.textField(Expression.get("name")),
                PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
                PropertyFactory.textSize(11f),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textOffset(arrayOf(0f, 1.2f)),
                PropertyFactory.textMaxWidth(8f),
                // Si el nombre no cabe, se queda al menos el ícono.
                PropertyFactory.textOptional(true),
                PropertyFactory.textColor(if (pal.oscuro) 0xFFCBD5E1.toInt() else 0xFF334155.toInt()),
                PropertyFactory.textHaloColor(if (pal.oscuro) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()),
                PropertyFactory.textHaloWidth(1.4f)
            )
            s.addLayer(capa)
        }
    }

    // ---------- GeoJSON ----------
    private fun rasgo(tipo: String, coords: Any, props: JSONObject) = JSONObject()
        .put("type", "Feature")
        .put("properties", props)
        .put("geometry", JSONObject().put("type", tipo).put("coordinates", coords))

    private fun punto(lat: Double, lon: Double, props: JSONObject) = rasgo("Point", JSONArray().put(lon).put(lat), props)

    private fun lineaDe(pts: List<LatLon>, props: JSONObject): JSONObject {
        val a = JSONArray()
        pts.forEach { a.put(JSONArray().put(it.lon).put(it.lat)) }
        return rasgo("LineString", a, props)
    }

    private fun poner(s: Style, fuente: String, rasgos: List<JSONObject>) {
        val a = JSONArray()
        rasgos.forEach { a.put(it) }
        s.getSourceAs<GeoJsonSource>(fuente)?.setGeoJson(
            JSONObject().put("type", "FeatureCollection").put("features", a).toString()
        )
    }

    private fun img(nombre: String) = JSONObject().put("img", nombre)

    /** Dibuja el marcador solo la primera vez que el estilo lo necesita. */
    private fun registrar(s: Style, nombre: String, crear: () -> Bitmap): String {
        if (s.getImage(nombre) == null) s.addImage(nombre, crear())
        return nombre
    }

    private fun pintarRutas(s: Style, ui: Ui, avance: Float) {
        poner(s, "em-rutas", ui.rutas.mapIndexedNotNull { i, r ->
            val sel = i == ui.actual
            val base = if (sel && ui.navegando && ui.restoDe === r) ui.resto else r.pts
            val pts = if (sel && avance < 1f) base.take(maxOf(2, (base.size * avance).toInt())) else base
            if (pts.size < 2) null else lineaDe(pts, JSONObject().put("sel", if (sel) 1 else 0).put("i", i))
        })
    }

    private fun pintarYo(s: Style, p: LatLng) {
        poner(s, "em-yo", listOf(punto(p.latitude, p.longitude, img("yo").put("r", rumbo.toDouble()))))
    }

    private fun pintar(m: MapLibreMap, s: Style, ui: Ui, pal: Pal) {
        uiPintar = ui
        if (ui.rutas !== rutasPintadas || ui.actual != actualPintado) {
            rutasPintadas = ui.rutas
            actualPintado = ui.actual
            animRuta?.cancel()
            animRuta = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 900
                addUpdateListener { a -> estilo?.let { pintarRutas(it, uiPintar ?: ui, a.animatedValue as Float) } }
                start()
            }
        }

        // Conforme avanzas (o al terminar) se vuelve a dibujar solo lo que falta.
        val resto = if (ui.navegando) ui.resto else emptyList()
        if (resto !== restoPintado) {
            restoPintado = resto
            if (animRuta?.isRunning != true) pintarRutas(s, ui, 1f)
        }

        poner(s, "em-tramos", ui.tramos.filter { it.size > 1 }.map { lineaDe(it, JSONObject()) })

        val bloqueos = ui.bloqueos.mapIndexed { i, b -> punto(b.lat, b.lon, img("bloqueo").put("i", i)) }.toMutableList()
        ui.tramoA?.let { bloqueos.add(punto(it.lat, it.lon, img("bloqueo").put("i", -1))) }
        poner(s, "em-bloqueos", bloqueos)

        // Cada parada lleva el ícono de lo que es y su número; el destino, la bandera.
        val densidad = ctx.resources.displayMetrics.density
        val paradas = ui.paradas.dropLast(1).mapIndexed { i, p ->
            val cat = p.categoria
            val marca = registrar(s, "parada-${cat.id}-$i") { marcadorLugar(densidad, cat, numero = "${i + 1}") }
            punto(p.lat, p.lon, img(marca).put("n", "Parada ${i + 1}: " + p.nombre))
        }.toMutableList()
        ui.destino?.let {
            val cat = it.categoria
            val marca = registrar(s, "meta-${cat.id}") { marcadorLugar(densidad, cat, meta = true) }
            paradas.add(punto(it.lat, it.lon, img(marca).put("n", it.nombre)))
        }
        poner(s, "em-paradas", paradas)

        poner(s, "em-peligros", ui.peligros.map {
            val nombre = "pel-" + TIPOS_PELIGRO.indexOf(it.tipo)
            if (s.getImage(nombre) == null) s.addImage(nombre, if (it.tipo == "Policía") marcadorPeligro(densidad, iconoDeTipo(it.tipo), AZUL_POLICIA.toInt()) else marcadorPeligro(densidad, iconoDeTipo(it.tipo)))
            punto(it.lat, it.lon, img(nombre).put("id", it.id))
        })

        poner(s, "em-miembros", ui.miembros.map {
            val nombre = "m-" + it.nombre
            if (s.getImage(nombre) == null) s.addImage(nombre, iconoMiembro(ctx, it.nombre).toBitmap())
            punto(it.lat, it.lon, img(nombre).put("n", it.nombre + " · " + it.vel.toInt() + " km/h"))
        })

        poner(s, "em-cercanos", ui.cercanos.mapIndexed { i, l ->
            val sel = i == ui.elegido
            val cat = l.categoria
            val marca = registrar(s, "cerca-${cat.id}-$i-$sel") { marcadorLugar(densidad, cat, numero = "${i + 1}", elegido = sel) }
            punto(l.lat, l.lon, img(marca).put("i", i).put("n", if (i < 5 || sel) l.nombre else ""))
        })
        if (ui.cercanosN != ultimoCercanos) {
            ultimoCercanos = ui.cercanosN
            encuadrar(m, ui.cercanos.take(15).map { LatLng(it.lat, it.lon) } + listOfNotNull(ui.yo?.let { LatLng(it.lat, it.lon) }))
        }

        val y = ui.yo
        if (y != null) {
            val color = COLORES[ui.colorIcono.coerceIn(0, COLORES.size - 1)]
            s.addImage("yo", bitmapIcono(ui.icono, color))
            val rumboAntes = rumbo
            // El marcador gira por el lado corto (de 350° a 10° son 20°, no 340°).
            val giro = ((ui.rumbo - rumboAntes + 540f) % 360f) - 180f
            val meta = LatLng(y.lat, y.lon)
            val antes = posicion
            if (antes == null) {
                posicion = meta
                objetivo = meta
                rumbo = ui.rumbo
                pintarYo(s, meta)
                latir(color)
            } else if (objetivo != meta) {
                objetivo = meta
                animPos?.cancel()
                animPos = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 1100
                    interpolator = LinearInterpolator()
                    addUpdateListener { a ->
                        val f = (a.animatedValue as Float).toDouble()
                        val p = LatLng(
                            antes.latitude + (meta.latitude - antes.latitude) * f,
                            antes.longitude + (meta.longitude - antes.longitude) * f
                        )
                        posicion = p
                        rumbo = rumboAntes + giro * a.animatedFraction
                        estilo?.let { pintarYo(it, p) }
                    }
                    start()
                }
            } else {
                pintarYo(s, antes)
            }
            seguir(m, ui, meta)
        }

        // Encuadrar la ruta recién calculada
        if (ui.ajusteN != ultimoAjuste) {
            ultimoAjuste = ui.ajusteN
            val r = ui.rutas.getOrNull(ui.actual)
            if (r != null && r.pts.size > 1 && !ui.navegando) {
                val caja = LatLngBounds.Builder()
                r.pts.forEach { caja.include(LatLng(it.lat, it.lon)) }
                val margen = (60 * ctx.resources.displayMetrics.density).toInt()
                mapa.post {
                    try {
                        // En horizontal la ruta se encuadra a la derecha de las tarjetas.
                        val izq = if (mapa.width > mapa.height) (mapa.width * 0.48).toInt() else margen
                        m.animateCamera(CameraUpdateFactory.newLatLngBounds(caja.build(), izq, margen, margen, margen), 900)
                    } catch (e: Exception) {
                    }
                }
            }
        }
    }

    private var ultimaCamara = ""

    /** Aleja el mapa hasta que se vean todos los puntos, dejando libre la tarjeta de abajo. */
    private fun encuadrar(m: MapLibreMap, puntos: List<LatLng>) {
        if (puntos.size < 2) return
        val caja = LatLngBounds.Builder()
        puntos.forEach { caja.include(it) }
        val d = ctx.resources.displayMetrics.density
        mapa.post {
            try {
                @Suppress("DEPRECATION")
                m.setPadding(0, 0, 0, 0)
                m.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(caja.build(), (40 * d).toInt(), (90 * d).toInt(), (90 * d).toInt(), (300 * d).toInt()),
                    900
                )
            } catch (e: Exception) {
            }
        }
    }

    private fun seguir(m: MapLibreMap, ui: Ui, meta: LatLng) {
        val centrar = ui.centrarN != ultimoCentrar
        val cambioModo = ui.navegando != navegaba
        ultimoCentrar = ui.centrarN
        navegaba = ui.navegando
        if (!centrar && !cambioModo && !ui.siguiendo) return
        // No reiniciar la cámara si nada cambió.
        val clave = "${meta.latitude},${meta.longitude},${ui.rumbo},${ui.navegando},${ui.rumboArriba},${ui.centrarN}"
        if (clave == ultimaCamara) return
        ultimaCamara = clave
        if (!ui.navegando && !centrar && !cambioModo && ui.rutas.isNotEmpty()) return
        val b = CameraPosition.Builder().target(meta)
        if (ui.navegando) {
            b.tilt(55.0).bearing(if (ui.rumboArriba) ui.rumbo.toDouble() else 0.0)
            if (centrar || cambioModo) b.zoom(17.3)
        } else {
            if (cambioModo) b.tilt(0.0).bearing(0.0)
            if (centrar) b.zoom(16.0).tilt(45.0).bearing(0.0)
        }
        val h = mapa.height
        @Suppress("DEPRECATION")
        m.setPadding(0, if (ui.navegando) h / 3 else 0, 0, 0)
        val destino = CameraUpdateFactory.newCameraPosition(b.build())
        // Siguiéndote, la cámara va a paso constante: sin frenar y arrancar en cada lectura del GPS.
        if (ui.navegando && !centrar && !cambioModo) m.easeCamera(destino, 1100, false)
        else m.animateCamera(destino, 950)
    }

    private fun latir(color: Int) {
        animPulso?.cancel()
        animPulso = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1600
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { a ->
                val f = a.animatedValue as Float
                estilo?.getLayer("em-pulso")?.setProperties(
                    PropertyFactory.circleColor(0xFF9D71E8.toInt()),
                    PropertyFactory.circleRadius(16f + 30f * f),
                    PropertyFactory.circleOpacity(0.4f * (1f - f))
                )
            }
            start()
        }
    }

    private fun tocar(p: LatLng) {
        val m = map ?: return
        val aqui = LatLon(p.latitude, p.longitude)
        val c = m.projection.toScreenLocation(p)
        val r = 18 * ctx.resources.displayMetrics.density
        val zona = RectF(c.x - r, c.y - r, c.x + r, c.y + r)
        m.queryRenderedFeatures(zona, "em-l-cercanos").firstOrNull()?.let {
            val i = it.getNumberProperty("i")?.toInt() ?: -1
            if (i >= 0) {
                vm.elegirCercano(i)
                return
            }
        }
        m.queryRenderedFeatures(zona, "em-l-bloqueos").firstOrNull()?.let {
            val i = it.getNumberProperty("i")?.toInt() ?: -1
            if (i >= 0) {
                vm.quitarBloqueo(i)
                return
            }
        }
        m.queryRenderedFeatures(zona, "em-l-peligros").firstOrNull()?.let {
            vm.verPeligro(it.getStringProperty("id") ?: "")
            return
        }
        m.queryRenderedFeatures(zona, "em-l-miembros", "em-l-paradas").firstOrNull()?.let {
            vm.aviso(it.getStringProperty("n") ?: "")
            return
        }
        for ((cat, _, _) in POIS.asReversed()) {
            val lugar = m.queryRenderedFeatures(zona, "em-poi-${cat.id}").firstOrNull() ?: continue
            val sitio = lugar.geometry() as? org.maplibre.geojson.Point ?: continue
            val nombre = if (lugar.hasNonNullValueForProperty("name")) lugar.getStringProperty("name")
            else cat.id.replaceFirstChar { it.uppercase() }
            vm.toqueLugar(Lugar(nombre, sitio.latitude(), sitio.longitude(), "Lugar en el mapa", cat.id), aqui)
            return
        }
        val linea = m.queryRenderedFeatures(zona, "em-principal").firstOrNull()
            ?: m.queryRenderedFeatures(zona, "em-alterna").firstOrNull()
        val i = linea?.getNumberProperty("i")?.toInt()
        if (i != null) vm.toqueLinea(i, aqui) else vm.toqueMapa(aqui)
    }
}

@Composable
fun MapaView(holder: MapaHolder, ui: Ui, pal: Pal, modifier: Modifier) {
    val actividad = LocalContext.current as? ComponentActivity
    DisposableEffect(holder) {
        val v = holder.mapa
        val observador = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> v.onStart()
                Lifecycle.Event.ON_RESUME -> v.onResume()
                Lifecycle.Event.ON_PAUSE -> v.onPause()
                Lifecycle.Event.ON_STOP -> v.onStop()
                else -> {}
            }
        }
        // Al registrarse, el observador recibe los estados que la actividad ya pasó.
        actividad?.lifecycle?.addObserver(observador)
        onDispose {
            actividad?.lifecycle?.removeObserver(observador)
            holder.cerrar()
            v.onPause()
            v.onStop()
            v.onDestroy()
        }
    }
    AndroidView(
        factory = { holder.mapa },
        modifier = modifier,
        update = { holder.render(ui, pal) }
    )
}
