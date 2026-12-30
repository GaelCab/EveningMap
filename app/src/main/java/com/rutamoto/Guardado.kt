package com.rutamoto

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class RutaActiva(val destino: Lugar, val paradas: List<Lugar>, val ruta: Ruta)

/** La última ruta calculada queda en el teléfono para poder seguirla sin internet. */
object Guardado {
    private fun archivo(ctx: Context) = File(ctx.filesDir, "ruta_activa.json")

    private fun lugar(l: Lugar) = JSONObject().put("n", l.nombre).put("lat", l.lat).put("lon", l.lon).put("t", l.tipo)
    private fun lugar(o: JSONObject) = Lugar(o.getString("n"), o.getDouble("lat"), o.getDouble("lon"), tipo = o.optString("t"))

    fun guardar(ctx: Context, a: RutaActiva) {
        try {
            val pts = JSONArray()
            a.ruta.pts.forEach { pts.put(it.lat); pts.put(it.lon) }
            val man = JSONArray()
            a.ruta.maniobras.forEach {
                man.put(JSONArray().put(it.instruccion).put(it.verbal).put(it.tipo).put(it.km).put(it.seg).put(it.inicio))
            }
            val paradas = JSONArray()
            a.paradas.forEach { paradas.put(lugar(it)) }
            val o = JSONObject().put("d", lugar(a.destino)).put("p", paradas).put("pts", pts).put("m", man)
                .put("km", a.ruta.km).put("seg", a.ruta.seg)
            archivo(ctx).writeText(o.toString())
        } catch (e: Exception) {
        }
    }

    fun leer(ctx: Context): RutaActiva? = try {
        val f = archivo(ctx)
        // Una ruta de hace más de un día ya no se recupera.
        if (!f.exists() || System.currentTimeMillis() - f.lastModified() > 24 * 3600_000L) null
        else {
            val o = JSONObject(f.readText())
            val p = o.getJSONArray("pts")
            val pts = (0 until p.length() / 2).map { LatLon(p.getDouble(it * 2), p.getDouble(it * 2 + 1)) }
            val m = o.getJSONArray("m")
            val man = (0 until m.length()).map {
                val x = m.getJSONArray(it)
                Maniobra(x.getString(0), x.getString(1), x.getInt(2), x.getDouble(3), x.getDouble(4), x.getInt(5))
            }
            val ps = o.getJSONArray("p")
            RutaActiva(
                lugar(o.getJSONObject("d")),
                (0 until ps.length()).map { lugar(ps.getJSONObject(it)) },
                Ruta(pts, o.getDouble("km"), o.getDouble("seg"), man)
            )
        }
    } catch (e: Exception) {
        null
    }

    fun borrar(ctx: Context) {
        archivo(ctx).delete()
    }
}
