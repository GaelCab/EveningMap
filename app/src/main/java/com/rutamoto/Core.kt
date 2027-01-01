package com.rutamoto

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val lat: Double, val lon: Double)

data class Lugar(val nombre: String, val lat: Double, val lon: Double, val detalle: String = "", val tipo: String = "")

data class Favorito(val nombre: String, val lat: Double, val lon: Double, val tipo: String = "")

data class RutaGuardada(val nombre: String, val paradas: List<Favorito>)

data class Maniobra(
    val instruccion: String,
    val verbal: String,
    val tipo: Int,
    val km: Double,
    val seg: Double,
    val inicio: Int
)

data class Ruta(
    val pts: List<LatLon>,
    val km: Double,
    val seg: Double,
    val maniobras: List<Maniobra>
)

data class Aviso(val app: String, val titulo: String, val texto: String)

/** Distancia en metros entre dos puntos. */
fun dist(a: LatLon, b: LatLon): Double {
    val r = Math.PI / 180
    val dLat = (b.lat - a.lat) * r
    val dLon = (b.lon - a.lon) * r
    val x = sin(dLat / 2).pow(2) + cos(a.lat * r) * cos(b.lat * r) * sin(dLon / 2).pow(2)
    return 2 * 6371000.0 * asin(sqrt(x))
}

/** Distancia en metros de un punto a la línea de la ruta. */
fun distRuta(y: LatLon, pts: List<LatLon>): Double {
    if (pts.size < 2) return Double.MAX_VALUE
    val k = cos(y.lat * Math.PI / 180)
    val r = 111320.0
    var mejor = Double.MAX_VALUE
    for (i in 1 until pts.size) {
        val ax = (pts[i - 1].lon - y.lon) * k * r
        val ay = (pts[i - 1].lat - y.lat) * r
        val bx = (pts[i].lon - y.lon) * k * r
        val by = (pts[i].lat - y.lat) * r
        val dx = bx - ax
        val dy = by - ay
        val l = dx * dx + dy * dy
        val t = if (l > 0) max(0.0, min(1.0, -(ax * dx + ay * dy) / l)) else 0.0
        val d = Math.hypot(ax + t * dx, ay + t * dy)
        if (d < mejor) mejor = d
    }
    return mejor
}

/** Posición sobre la ruta: a cuántos metros está de la línea y cuántos metros lleva recorridos. */
data class Proyeccion(val fuera: Double, val seg: Int, val recorrido: Double)

fun acumulados(pts: List<LatLon>): DoubleArray {
    val a = DoubleArray(pts.size)
    for (i in 1 until pts.size) a[i] = a[i - 1] + dist(pts[i - 1], pts[i])
    return a
}

/**
 * Proyecta el punto sobre la línea. Primero busca cerca del último segmento conocido
 * (así una ruta que regresa por la misma calle no salta al final) y, si ahí no está, en toda la ruta.
 */
fun proyectarEnRuta(y: LatLon, pts: List<LatLon>, acum: DoubleArray, desde: Int = 0): Proyeccion {
    val k = cos(y.lat * Math.PI / 180)
    val r = 111320.0
    fun buscar(ini: Int, finMetros: Double): Proyeccion {
        var mejor = Proyeccion(Double.MAX_VALUE, 0, 0.0)
        var i = ini
        while (i < pts.size - 1 && acum[i] <= finMetros) {
            val ax = (pts[i].lon - y.lon) * k * r
            val ay = (pts[i].lat - y.lat) * r
            val dx = (pts[i + 1].lon - y.lon) * k * r - ax
            val dy = (pts[i + 1].lat - y.lat) * r - ay
            val l = dx * dx + dy * dy
            val t = if (l > 0) max(0.0, min(1.0, -(ax * dx + ay * dy) / l)) else 0.0
            val d = Math.hypot(ax + t * dx, ay + t * dy)
            if (d < mejor.fuera) mejor = Proyeccion(d, i, acum[i] + t * (acum[i + 1] - acum[i]))
            i++
        }
        return mejor
    }
    if (pts.size < 2) return Proyeccion(Double.MAX_VALUE, 0, 0.0)
    val base = desde.coerceIn(0, pts.size - 2)
    val cerca = buscar(max(0, base - 3), acum[base] + 2000)
    return if (cerca.fuera <= 120) cerca else buscar(0, Double.MAX_VALUE)
}

fun fmtD(m: Double): String =
    if (m < 1000) "${max(10, (m / 10).roundToInt() * 10)} m"
    else String.format(Locale.getDefault(), "%.1f km", m / 1000)

fun fmtKm(km: Double): String = String.format(Locale.getDefault(), "%.1f km", km)

fun fmtMin(seg: Double): String = "${max(1, (seg / 60).roundToInt())} min"

fun hora(ms: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

/** Ajustes guardados en el teléfono. */
class Prefs(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("rutamoto", Context.MODE_PRIVATE)

    var tema: String
        get() = p.getString("tema", "auto") ?: "auto"
        set(v) { p.edit().putString("tema", v).apply() }

    var voz: Boolean
        get() = p.getBoolean("voz", true)
        set(v) { p.edit().putBoolean("voz", v).apply() }

    var rumboArriba: Boolean
        get() = p.getBoolean("rumboArriba", true)
        set(v) { p.edit().putBoolean("rumboArriba", v).apply() }

    var sinAutopistas: Boolean
        get() = p.getBoolean("sinAutopistas", false)
        set(v) { p.edit().putBoolean("sinAutopistas", v).apply() }

    var sinPeajes: Boolean
        get() = p.getBoolean("sinPeajes", false)
        set(v) { p.edit().putBoolean("sinPeajes", v).apply() }

    var sinTierra: Boolean
        get() = p.getBoolean("sinTierra", true)
        set(v) { p.edit().putBoolean("sinTierra", v).apply() }

    var avisosOn: Boolean
        get() = p.getBoolean("avisosOn", false)
        set(v) { p.edit().putBoolean("avisosOn", v).apply() }

    var avisosVoz: Boolean
        get() = p.getBoolean("avisosVoz", false)
        set(v) { p.edit().putBoolean("avisosVoz", v).apply() }

    var apps: Set<String>
        get() = p.getStringSet("apps", emptySet())?.toSet() ?: emptySet()
        set(v) { p.edit().putStringSet("apps", v).apply() }

    var favoritos: List<Favorito>
        get() = try {
            val a = JSONArray(p.getString("favs", "[]"))
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Favorito(o.getString("n"), o.getDouble("lat"), o.getDouble("lon"), o.optString("t"))
            }
        } catch (e: Exception) {
            emptyList()
        }
        set(v) {
            val a = JSONArray()
            v.forEach { a.put(JSONObject().put("n", it.nombre).put("lat", it.lat).put("lon", it.lon).put("t", it.tipo)) }
            p.edit().putString("favs", a.toString()).apply()
        }

    var limiteVel: Int
        get() = p.getInt("limiteVel", 0)
        set(v) { p.edit().putInt("limiteVel", v).apply() }

    var recientes: List<Favorito>
        get() = try {
            val a = JSONArray(p.getString("recientes", "[]"))
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Favorito(o.getString("n"), o.getDouble("lat"), o.getDouble("lon"), o.optString("t"))
            }
        } catch (e: Exception) {
            emptyList()
        }
        set(v) {
            val a = JSONArray()
            v.forEach { a.put(JSONObject().put("n", it.nombre).put("lat", it.lat).put("lon", it.lon).put("t", it.tipo)) }
            p.edit().putString("recientes", a.toString()).apply()
        }

    var rutasGuardadas: List<RutaGuardada>
        get() = try {
            val a = JSONArray(p.getString("rutas", "[]"))
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                val ps = o.getJSONArray("p")
                RutaGuardada(o.getString("n"), (0 until ps.length()).map { k ->
                    val q = ps.getJSONObject(k)
                    Favorito(q.getString("n"), q.getDouble("lat"), q.getDouble("lon"), q.optString("t"))
                })
            }
        } catch (e: Exception) {
            emptyList()
        }
        set(v) {
            val a = JSONArray()
            v.forEach { r ->
                val ps = JSONArray()
                r.paradas.forEach { ps.put(JSONObject().put("n", it.nombre).put("lat", it.lat).put("lon", it.lon).put("t", it.tipo)) }
                a.put(JSONObject().put("n", r.nombre).put("p", ps))
            }
            p.edit().putString("rutas", a.toString()).apply()
        }

    /** Identificador al azar de este teléfono, para que dos personas con el mismo nombre no se pisen. */
    val idEquipo: String
        get() = p.getString("idEquipo", null)
            ?: java.util.UUID.randomUUID().toString().take(6).also { p.edit().putString("idEquipo", it).apply() }

    var musicaApp: String
        get() = p.getString("musicaApp", "") ?: ""
        set(v) { p.edit().putString("musicaApp", v).apply() }

    var evActivo: Boolean
        get() = p.getBoolean("evActivo", true)
        set(v) { p.edit().putBoolean("evActivo", v).apply() }
    var evVoz: Boolean
        get() = p.getBoolean("evVoz", false)
        set(v) { p.edit().putBoolean("evVoz", v).apply() }
    var vozFemenina: Boolean
        get() = p.getBoolean("vozFemenina", false)
        set(v) { p.edit().putBoolean("vozFemenina", v).apply() }
    var miniMusica: Boolean
        get() = p.getBoolean("miniMusica", true)
        set(v) { p.edit().putBoolean("miniMusica", v).apply() }

    var guantes: Boolean
        get() = p.getBoolean("guantes", false)
        set(v) { p.edit().putBoolean("guantes", v).apply() }

    var brilloNoche: Boolean
        get() = p.getBoolean("brilloNoche", true)
        set(v) { p.edit().putBoolean("brilloNoche", v).apply() }

    private fun real(clave: String, antes: String, porDefecto: Float): Float =
        if (p.contains(clave)) p.getFloat(clave, porDefecto)
        else p.getInt(antes, porDefecto.toInt()).toFloat()

    var rendimiento: Float
        get() = real("rend2", "rendimiento", 0f)
        set(v) { p.edit().putFloat("rend2", v).apply() }

    var tanque: Float
        get() = real("tanque2", "tanque", 12f)
        set(v) { p.edit().putFloat("tanque2", v).apply() }

    var litros: Float
        get() = p.getFloat("litros", 12f)
        set(v) { p.edit().putFloat("litros", v).apply() }

    var kmCarga: Float
        get() = p.getFloat("kmCarga", 0f)
        set(v) { p.edit().putFloat("kmCarga", v).apply() }

    var kmDesdeLleno: Float
        get() = p.getFloat("kmLleno", 0f)
        set(v) { p.edit().putFloat("kmLleno", v).apply() }

    var litrosDesdeLleno: Float
        get() = p.getFloat("litrosLleno", 0f)
        set(v) { p.edit().putFloat("litrosLleno", v).apply() }

    var hayLleno: Boolean
        get() = p.getBoolean("hayLleno", false)
        set(v) { p.edit().putBoolean("hayLleno", v).apply() }

    var pruebaLitros: Float
        get() = p.getFloat("pruebaLitros", 0f)
        set(v) { p.edit().putFloat("pruebaLitros", v).apply() }

    var pruebaKm: Float
        get() = p.getFloat("pruebaKm", 0f)
        set(v) { p.edit().putFloat("pruebaKm", v).apply() }

    var medido: Float
        get() = p.getFloat("medido", 0f)
        set(v) { p.edit().putFloat("medido", v).apply() }

    var mapaTipo: String
        get() = p.getString("mapaTipo", "relieve") ?: "relieve"
        set(v) { p.edit().putString("mapaTipo", v).apply() }

    var icono: String
        get() = p.getString("icono", "flecha") ?: "flecha"
        set(v) { p.edit().putString("icono", v).apply() }

    var colorIcono: Int
        get() = p.getInt("colorIcono", 0)
        set(v) { p.edit().putInt("colorIcono", v).apply() }

    var nombre: String
        get() = p.getString("nombre", "") ?: ""
        set(v) { p.edit().putString("nombre", v).apply() }

    var grupo: String
        get() = p.getString("grupo", "") ?: ""
        set(v) { p.edit().putString("grupo", v).apply() }

    var choqueOn: Boolean
        get() = p.getBoolean("choqueOn", false)
        set(v) { p.edit().putBoolean("choqueOn", v).apply() }

    var contactos: List<Contacto>
        get() = try {
            val a = JSONArray(p.getString("contactos", "[]"))
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Contacto(o.getString("n"), o.getString("t"))
            }
        } catch (e: Exception) {
            emptyList()
        }
        set(v) {
            val a = JSONArray()
            v.forEach { a.put(JSONObject().put("n", it.nombre).put("t", it.tel)) }
            p.edit().putString("contactos", a.toString()).apply()
        }
}
