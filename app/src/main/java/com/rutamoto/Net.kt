package com.rutamoto

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OpcionesRuta(val sinAutopistas: Boolean, val sinPeajes: Boolean, val sinTierra: Boolean)

data class ResultadoRutas(val rutas: List<Ruta>, val nota: String?, val sinExclusiones: Boolean = false)

object Net {
    private const val UA = "EveningMap/1.0 (app personal de navegacion)"

    private fun get(url: String, espera: Int = 30000): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.connectTimeout = minOf(15000, espera)
        c.readTimeout = espera
        try {
            val code = c.responseCode
            val flujo = if (code in 200..299) c.inputStream else c.errorStream
            val cuerpo = flujo?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code")
            return cuerpo
        } finally {
            c.disconnect()
        }
    }

    suspend fun buscar(q: String, cerca: LatLon?): List<Lugar> = withContext(Dispatchers.IO) {
        val osm = try { nominatim(q, cerca, 5) } catch (e: Exception) { emptyList() }
        // Negocios del DENUE (INEGI) cerca de ti, junto a los de OpenStreetMap.
        if (cerca == null) osm else Denue.unir(osm, Denue.buscar(q, cerca))
    }

    /** Sugerencias mientras escribes (Photon, sobre datos de OpenStreetMap). */
    suspend fun sugerir(q: String, cerca: LatLon?): List<Lugar> = withContext(Dispatchers.IO) {
        val base = "https://photon.komoot.io/api/?q=" + URLEncoder.encode(q, "UTF-8")
        fun probar(url: String) = try { lugares(get(url)) } catch (e: Exception) { emptyList() }
        val todos = if (cerca == null) probar("$base&limit=10") else coroutineScope {
            val aqui = "&lat=${cerca.lat}&lon=${cerca.lon}"
            // Lo de tu zona (unos 60 km) se pide aparte para que no lo tape un lugar famoso de lejos.
            val zona = async {
                probar("$base&limit=15$aqui&bbox=${cerca.lon - 0.6},${cerca.lat - 0.55},${cerca.lon + 0.6},${cerca.lat + 0.55}")
            }
            val lejos = async { probar("$base&limit=8$aqui&location_bias_scale=0.1") }
            val denue = async { Denue.buscar(q, cerca) }
            Denue.unir(zona.await() + lejos.await(), denue.await())
        }
        // Photon a veces responde vacío; entonces se pregunta a Nominatim.
        if (todos.isNotEmpty()) todos else nominatim(q, cerca, 8)
    }

    /** Calle o sitio que hay en un punto, para nombrar las paradas del historial. */
    suspend fun nombreDe(p: LatLon): String = withContext(Dispatchers.IO) {
        try {
            val a = JSONObject(get("https://photon.komoot.io/reverse?lat=${p.lat}&lon=${p.lon}", 8000)).getJSONArray("features")
            val x = a.getJSONObject(0).getJSONObject("properties")
            listOf(x.optString("name").ifBlank { x.optString("street") }, x.optString("district").ifBlank { x.optString("city") })
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
        } catch (e: Exception) {
            ""
        }
    }

    private fun nominatim(q: String, cerca: LatLon?, limite: Int): List<Lugar> {
        var url = "https://nominatim.openstreetmap.org/search?format=json&limit=$limite&accept-language=es&q=" +
            URLEncoder.encode(q, "UTF-8")
        if (cerca != null) {
            url += "&viewbox=${cerca.lon - 0.5},${cerca.lat + 0.5},${cerca.lon + 0.5},${cerca.lat - 0.5}"
        }
        val a = JSONArray(get(url))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            val nombre = o.optString("display_name")
            Lugar(
                nombre.substringBefore(","), o.getString("lat").toDouble(), o.getString("lon").toDouble(),
                nombre.substringAfter(",", "").trim(), tipoOsm(o.optString("class"), o.optString("type"))
            )
        }
    }

    /** Dirección de la versión publicada si es más nueva que la instalada. */
    suspend fun versionNueva(repo: String, instalada: Int): String? = withContext(Dispatchers.IO) {
        try {
            val o = JSONObject(get("https://api.github.com/repos/$repo/releases/latest"))
            val n = o.optString("tag_name").removePrefix("apk-").toIntOrNull() ?: 0
            if (n > instalada) o.optString("html_url").takeIf { it.startsWith("https://github.com/") } else null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Lugares de una categoría (gasolineras, talleres…) a 15 km, del más
     * cercano al más lejano. Fuentes: Overpass (OpenStreetMap, radio real),
     * Photon y DENUE (cuadrícula). Antes solo Photon reverse + DENUE 5 km
     * y salían unos 6; Photon reverse además devuelve vacío en zonas rurales.
     */
    suspend fun cercanos(etiqueta: String, cerca: LatLon): List<Lugar> = withContext(Dispatchers.IO) {
        coroutineScope {
            val overpass = async { try { overpass(etiqueta, cerca) } catch (e: Exception) { emptyList() } }
            val osm = async {
                try {
                    val url = "https://photon.komoot.io/reverse?lat=${cerca.lat}&lon=${cerca.lon}&radius=15&limit=30&osm_tag=" +
                        URLEncoder.encode(etiqueta, "UTF-8")
                    lugares(get(url))
                } catch (e: Exception) {
                    emptyList()
                }
            }
            val denue = async { Denue.cercanos(etiqueta, cerca) }
            // DENUE primero: trae nombre comercial y dirección en México;
            // Overpass/Photon rellenan lo que falte sin duplicar sucursales.
            Denue.unir(Denue.unir(denue.await(), overpass.await()), osm.await())
                .filter { dist(cerca, LatLon(it.lat, it.lon)) <= 15000 }
                .sortedBy { dist(cerca, LatLon(it.lat, it.lon)) }
                .take(30)
        }
    }

    /** OpenStreetMap vía Overpass: todos los de la categoría en 15 km, con nombre. */
    private fun overpass(etiqueta: String, cerca: LatLon): List<Lugar> {
        val clave = etiqueta.substringBefore(":")
        val valor = etiqueta.substringAfter(":", "")
        if (valor.isBlank()) return emptyList()
        val q = "[out:json][timeout:20];" +
            "(node[\"$clave\"=\"$valor\"](around:15000,${cerca.lat},${cerca.lon});" +
            "way[\"$clave\"=\"$valor\"](around:15000,${cerca.lat},${cerca.lon}););" +
            "out center 80;"
        val url = "https://overpass-api.de/api/interpreter?data=" + URLEncoder.encode(q, "UTF-8")
        val elementos = JSONObject(get(url, 25000)).optJSONArray("elements") ?: return emptyList()
        val out = ArrayList<Lugar>()
        for (i in 0 until elementos.length()) {
            val e = elementos.optJSONObject(i) ?: continue
            val centro = e.optJSONObject("center")
            val lat = if (centro != null) centro.optDouble("lat") else e.optDouble("lat")
            val lon = if (centro != null) centro.optDouble("lon") else e.optDouble("lon")
            if (lat == 0.0 && lon == 0.0) continue
            val t = e.optJSONObject("tags") ?: JSONObject()
            val nombre = t.optString("name").ifBlank { t.optString("brand") }
                .ifBlank { t.optString("operator") }.ifBlank { "Lugar" }
            val detalle = listOf(
                listOf(t.optString("addr:street"), t.optString("addr:housenumber"))
                    .filter { it.isNotBlank() }.joinToString(" "),
                t.optString("addr:suburb"), t.optString("addr:city")
            ).filter { it.isNotBlank() }.distinct().joinToString(", ")
            out.add(Lugar(nombre, lat, lon, detalle, tipoOsm(clave, valor)))
        }
        return out
    }

    private fun lugares(json: String): List<Lugar> {
        val a = JSONObject(json).getJSONArray("features")
        return (0 until a.length()).map {
            val f = a.getJSONObject(it)
            val p = f.getJSONObject("properties")
            val c = f.getJSONObject("geometry").getJSONArray("coordinates")
            val calle = listOf(p.optString("street"), p.optString("housenumber")).filter { s -> s.isNotBlank() }.joinToString(" ")
            val nombre = p.optString("name").ifBlank { calle }.ifBlank { p.optString("city") }
            val detalle = listOf(calle, p.optString("district"), p.optString("city"), p.optString("state"), p.optString("country"))
                .filter { s -> s.isNotBlank() && s != nombre }
                .distinct()
                .joinToString(", ")
            Lugar(nombre.ifBlank { "Lugar" }, c.getDouble(1), c.getDouble(0), detalle, tipoOsm(p.optString("osm_key"), p.optString("osm_value")))
        }
    }

    suspend fun rutas(
        o: LatLon,
        d: LatLon,
        bloqueos: List<LatLon>,
        op: OpcionesRuta,
        vias: List<LatLon> = emptyList()
    ): ResultadoRutas = withContext(Dispatchers.IO) {
        fun intentar(excluir: List<LatLon>): ResultadoRutas = try {
            ResultadoRutas(pedir("motorcycle", o, d, excluir, op, vias), null)
        } catch (e: IOException) {
            // Si el servidor no acepta el perfil de moto, se usa el de auto.
            ResultadoRutas(pedir("auto", o, d, excluir, op, vias), "Ruta calculada como auto (el servidor no ofreció perfil de moto).")
        }
        fun principal(): ResultadoRutas = try {
            intentar(bloqueos)
        } catch (e: IOException) {
            // Solo si el servidor rechazó la petición (no por falta de internet) se intenta sin bloqueos.
            if (bloqueos.isEmpty() || e.message != "HTTP 400") throw e
            intentar(emptyList()).copy(nota = "No hay otro camino: esta ruta pasa por lo que bloqueaste.", sinExclusiones = true)
        }
        try {
            principal()
        } catch (e: Exception) {
            // Segundo servidor de rutas, por si el primero está caído o saturado.
            try {
                val nota = if (bloqueos.isEmpty()) "Ruta del servidor de respaldo (calculada como auto)."
                else "Ruta del servidor de respaldo: no puede evitar lo que bloqueaste."
                ResultadoRutas(Respaldo.parse(get(Respaldo.url(listOf(o) + vias + d), 12000)), nota, sinExclusiones = bloqueos.isNotEmpty())
            } catch (otro: Exception) {
                throw e
            }
        }
    }

    private fun pedir(costing: String, o: LatLon, d: LatLon, bloqueos: List<LatLon>, op: OpcionesRuta, vias: List<LatLon>): List<Ruta> {
        val loc = JSONArray()
            .put(JSONObject().put("lat", o.lat).put("lon", o.lon))
        vias.forEach { loc.put(JSONObject().put("lat", it.lat).put("lon", it.lon)) }
        loc.put(JSONObject().put("lat", d.lat).put("lon", d.lon))
        val req = JSONObject()
            .put("locations", loc)
            .put("costing", costing)
            .put("alternates", if (vias.isEmpty()) 2 else 0)
            .put("language", "es-ES")
            .put("units", "kilometers")
        if (bloqueos.isNotEmpty()) {
            val ex = JSONArray()
            bloqueos.forEach { ex.put(JSONObject().put("lat", it.lat).put("lon", it.lon)) }
            req.put("exclude_locations", ex)
        }
        val co = JSONObject()
            .put("use_highways", if (op.sinAutopistas) 0.0 else 1.0)
            .put("use_tolls", if (op.sinPeajes) 0.0 else 0.5)
        if (costing == "motorcycle") co.put("use_trails", if (op.sinTierra) 0.0 else 0.5)
        req.put("costing_options", JSONObject().put(costing, co))

        val url = "https://valhalla1.openstreetmap.de/route?json=" + URLEncoder.encode(req.toString(), "UTF-8")
        val resp = JSONObject(get(url, 12000))
        val rutas = ArrayList<Ruta>()
        rutas.add(parse(resp.getJSONObject("trip")))
        val alt = resp.optJSONArray("alternates")
        if (alt != null) {
            for (i in 0 until alt.length()) rutas.add(parse(alt.getJSONObject(i).getJSONObject("trip")))
        }
        return rutas
    }

    private fun parse(trip: JSONObject): Ruta {
        val legs = trip.getJSONArray("legs")
        val pts = ArrayList<LatLon>()
        val man = ArrayList<Maniobra>()
        for (k in 0 until legs.length()) {
            val leg = legs.getJSONObject(k)
            val base = if (pts.isEmpty()) 0 else pts.size - 1
            val tramo = decodificar(leg.getString("shape"))
            if (pts.isEmpty()) pts.addAll(tramo) else pts.addAll(tramo.drop(1))
            val ms = leg.getJSONArray("maneuvers")
            for (i in 0 until ms.length()) {
                val m = ms.getJSONObject(i)
                val texto = m.optString("instruction")
                man.add(
                    Maniobra(
                        texto,
                        m.optString("verbal_pre_transition_instruction", texto),
                        m.optInt("type"),
                        m.optDouble("length"),
                        m.optDouble("time"),
                        base + m.optInt("begin_shape_index")
                    )
                )
            }
        }
        val s = trip.getJSONObject("summary")
        return Ruta(pts, s.getDouble("length"), s.getDouble("time"), man)
    }

    /** Decodifica la línea codificada de Valhalla (6 decimales). */
    fun decodificar(t: String): List<LatLon> {
        var i = 0
        var lat = 0
        var lon = 0
        val out = ArrayList<LatLon>()
        fun leer(): Int {
            var b: Int
            var s = 0
            var r = 0
            do {
                b = t[i++].code - 63
                r = r or ((b and 31) shl s)
                s += 5
            } while (b >= 32)
            return if ((r and 1) != 0) (r shr 1).inv() else (r shr 1)
        }
        while (i < t.length) {
            lat += leer()
            lon += leer()
            out.add(LatLon(lat / 1e6, lon / 1e6))
        }
        return out
    }
}
