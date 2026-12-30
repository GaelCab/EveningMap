package com.rutamoto

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Los recorridos se guardan en el teléfono, uno por archivo. */
object Historial {
    private fun carpeta(ctx: Context) = File(ctx.filesDir, "recorridos").apply { mkdirs() }
    private fun borrador(ctx: Context) = File(ctx.filesDir, "recorrido_en_curso.json")

    @Synchronized
    fun leer(ctx: Context): List<Recorrido> =
        carpeta(ctx).listFiles { f -> f.name.endsWith(".json") }.orEmpty()
            .mapNotNull { leerArchivo(it) }
            .sortedByDescending { it.inicio }

    @Synchronized
    fun guardar(ctx: Context, r: Recorrido) {
        escribir(File(carpeta(ctx), "${r.inicio}.json"), r)
        // Con los últimos 100 sobra.
        carpeta(ctx).listFiles()?.sortedByDescending { it.name }?.drop(100)?.forEach { it.delete() }
    }

    @Synchronized
    fun borrar(ctx: Context, inicio: Long) {
        File(carpeta(ctx), "$inicio.json").delete()
    }

    /** Copia del recorrido en curso, por si Android cierra la app a medio camino. */
    @Synchronized
    fun guardarBorrador(ctx: Context, r: Recorrido) = escribir(borrador(ctx), r)

    @Synchronized
    fun borrarBorrador(ctx: Context) {
        borrador(ctx).delete()
    }

    @Synchronized
    fun recuperar(ctx: Context) {
        val r = leerArchivo(borrador(ctx))
        if (r != null && !File(carpeta(ctx), "${r.inicio}.json").exists()) guardar(ctx, r)
        borrador(ctx).delete()
    }

    private fun leerArchivo(f: File): Recorrido? = try {
        if (f.exists()) deJson(JSONObject(f.readText())) else null
    } catch (e: Exception) {
        null
    }

    private fun escribir(f: File, r: Recorrido) {
        try {
            val temporal = File(f.path + ".tmp")
            temporal.writeText(aJson(r).toString())
            temporal.renameTo(f)
        } catch (e: Exception) {
        }
    }

    private fun linea(pts: List<LatLon>): JSONArray {
        val a = JSONArray()
        pts.forEach { a.put(it.lat); a.put(it.lon) }
        return a
    }

    private fun linea(a: JSONArray) = (0 until a.length() / 2).map { LatLon(a.getDouble(it * 2), a.getDouble(it * 2 + 1)) }

    private fun aJson(r: Recorrido): JSONObject {
        val altos = JSONArray()
        r.altos.forEach {
            altos.put(JSONObject().put("lat", it.lat).put("lon", it.lon).put("desde", it.desde).put("seg", it.seg).put("n", it.nombre))
        }
        val lentos = JSONArray()
        r.lentos.forEach {
            lentos.put(JSONObject().put("pts", linea(it.pts)).put("vel", it.velKmh.toDouble()).put("seg", it.seg).put("det", it.detenidos).put("n", it.nombre))
        }
        return JSONObject().put("inicio", r.inicio).put("fin", r.fin).put("km", r.km).put("mov", r.segMov)
            .put("max", r.velMax.toDouble()).put("pts", linea(r.pts)).put("altos", altos).put("lentos", lentos).put("destino", r.destino)
    }

    private fun deJson(o: JSONObject): Recorrido {
        val a = o.getJSONArray("altos")
        val l = o.getJSONArray("lentos")
        return Recorrido(
            o.getLong("inicio"), o.getLong("fin"), o.getDouble("km"), o.getLong("mov"), o.getDouble("max").toFloat(),
            linea(o.getJSONArray("pts")),
            (0 until a.length()).map {
                val x = a.getJSONObject(it)
                Alto(x.getDouble("lat"), x.getDouble("lon"), x.getLong("desde"), x.getLong("seg"), x.optString("n"))
            },
            (0 until l.length()).map {
                val x = l.getJSONObject(it)
                Lento(linea(x.getJSONArray("pts")), x.getDouble("vel").toFloat(), x.getLong("seg"), x.optInt("det"), x.optString("n"))
            },
            o.optString("destino")
        )
    }
}

/** Guarda el recorrido como archivo GPX en Descargas (Android 10 o más nuevo). */
fun guardarGpx(ctx: Context, r: Recorrido): Boolean {
    if (Build.VERSION.SDK_INT < 29) return false
    return try {
        val nombre = "EveningMap " + SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.US).format(Date(r.inicio)) + ".gpx"
        val datos = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, nombre)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/gpx+xml")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, datos) ?: return false
        ctx.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { w ->
            w.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<gpx version=\"1.1\" creator=\"Evening Map\" xmlns=\"http://www.topografix.com/GPX/1/1\"><trk><trkseg>\n")
            r.pts.forEach { w.write("<trkpt lat=\"${it.lat}\" lon=\"${it.lon}\"/>\n") }
            w.write("</trkseg></trk></gpx>\n")
        }
        true
    } catch (e: Exception) {
        false
    }
}
