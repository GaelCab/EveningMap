package com.rutamoto

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OpcionesRuta(val sinAutopistas: Boolean, val sinPeajes: Boolean, val sinTierra: Boolean)

data class ResultadoRutas(val rutas: List<Ruta>, val nota: String?)

object Net {
    private const val UA = "EveningMap/1.0 (app personal de navegacion)"

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.connectTimeout = 15000
        c.readTimeout = 30000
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
        nominatim(q, cerca, 5)
    }

    /** Búsqueda en Nominatim (OpenStreetMap), sesgada a tu zona si hay ubicación. */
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
                nombre.substringBefore(","),
                o.getString("lat").toDouble(),
                o.getString("lon").toDouble(),
                nombre.substringAfter(",", "").trim()
            )
        }
    }

    /**
     * Sugerencias mientras escribes. Primero Photon; si responde vacío o
     * falla (pasa seguido: 200 con cuerpo vacío), cae a Nominatim para que
     * el autocompletado no se quede en blanco. Si ninguno da resultados,
     * devuelve lista vacía sin error.
     */
    suspend fun sugerir(q: String, cerca: LatLon?): List<Lugar> = withContext(Dispatchers.IO) {
        val dePhoton = try {
            var url = "https://photon.komoot.io/api/?limit=6&q=" + URLEncoder.encode(q, "UTF-8")
            if (cerca != null) url += "&lat=${cerca.lat}&lon=${cerca.lon}"
            lugares(get(url))
        } catch (e: Exception) {
            emptyList()
        }
        if (dePhoton.isNotEmpty()) dePhoton
        else try {
            nominatim(q, cerca, 6)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Lugares de una categoría (gasolineras, talleres…) alrededor de ti, del más cercano al más lejano. */
    suspend fun cercanos(etiqueta: String, cerca: LatLon): List<Lugar> = withContext(Dispatchers.IO) {
        val url = "https://photon.komoot.io/reverse?lat=${cerca.lat}&lon=${cerca.lon}&radius=15&limit=30&osm_tag=" +
            URLEncoder.encode(etiqueta, "UTF-8")
        lugares(get(url)).sortedBy { dist(cerca, LatLon(it.lat, it.lon)) }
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
            Lugar(nombre.ifBlank { "Lugar" }, c.getDouble(1), c.getDouble(0), detalle)
        }
    }

    suspend fun rutas(
        o: LatLon,
        d: LatLon,
        bloqueos: List<LatLon>,
        op: OpcionesRuta,
        vias: List<LatLon> = emptyList()
    ): ResultadoRutas = withContext(Dispatchers.IO) {
        // Devuelve la ruta y si tuvo que caer al perfil de auto.
        fun intentar(bloq: List<LatLon>): Pair<List<Ruta>, Boolean> = try {
            pedir("motorcycle", o, d, bloq, op, vias) to false
        } catch (e: IOException) {
            // Si el servidor no acepta el perfil de moto, se usa el de auto.
            pedir("auto", o, d, bloq, op, vias) to true
        }
        try {
            val (r, comoAuto) = intentar(bloqueos)
            ResultadoRutas(r, if (comoAuto) "Ruta calculada como auto (el servidor no ofreció perfil de moto)." else null)
        } catch (e: IOException) {
            // Con bloqueos/tramos el servidor a veces no encuentra ruta: en vez
            // de fallar (y repetir el error en bucle), se reintenta sin bloqueos
            // para que siempre haya una ruta válida, avisando con una nota.
            if (bloqueos.isEmpty()) throw e
            val (r, _) = intentar(emptyList())
            ResultadoRutas(r, "No pude evitar esos puntos; te dejo la ruta normal. Quita algún bloqueo para intentarlo.")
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
        val resp = JSONObject(get(url))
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
