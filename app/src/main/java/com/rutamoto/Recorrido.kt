package com.rutamoto

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Resumen(val km: Double, val segTotal: Long, val segMov: Long, val velMax: Float, val pts: List<LatLon>) {
    val velMedia get() = if (segMov > 0) km / (segMov / 3600.0) else 0.0
}

/** Graba el recorrido mientras navegas o vas en rodada. */
class Grabadora {
    private val pts = ArrayList<LatLon>()
    private var metros = 0.0
    private var inicio = 0L
    private var movidoMs = 0L
    private var ultimoT = 0L
    private var velMax = 0f

    fun agregar(p: LatLon, velKmh: Float) {
        val t = System.currentTimeMillis()
        if (inicio == 0L) inicio = t
        val antes = pts.lastOrNull()
        if (antes == null) pts.add(p)
        // Parado, el GPS "baila": solo se cuenta en movimiento.
        else if (velKmh >= 3f) {
            val d = dist(antes, p)
            if (d >= 8) {
                if (d < 500) {
                    metros += d
                    movidoMs += (t - ultimoT).coerceIn(0, 10_000)
                }
                pts.add(p)
                ultimoT = t
            }
        }
        if (antes == null || velKmh < 3f) ultimoT = t
        if (velKmh > velMax && velKmh < 300) velMax = velKmh
    }

    /** Cierra la grabación; devuelve null si casi no hubo recorrido. */
    fun terminar(): Resumen? {
        val r = if (metros >= 300) Resumen(metros / 1000, (System.currentTimeMillis() - inicio) / 1000, movidoMs / 1000, velMax, pts.toList()) else null
        pts.clear()
        metros = 0.0
        inicio = 0L
        movidoMs = 0L
        velMax = 0f
        return r
    }
}

/** Guarda el recorrido como archivo GPX en Descargas (Android 10 o más nuevo). */
fun guardarGpx(ctx: Context, r: Resumen): Boolean {
    if (Build.VERSION.SDK_INT < 29) return false
    return try {
        val nombre = "EveningMap " + SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.US).format(Date()) + ".gpx"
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
