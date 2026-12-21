package com.rutamoto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Miembro(val nombre: String, val lat: Double, val lon: Double, val vel: Double, val t: Long)
data class Peligro(val id: String, val tipo: String, val lat: Double, val lon: Double, val t: Long)
data class Contacto(val nombre: String, val tel: String)
data class RutaComp(val de: String, val paradas: List<Lugar>, val t: Long)

val TIPOS_PELIGRO = listOf(
    "Bache", "Accidente", "Gravilla o aceite", "Obra", "Animal en el camino",
    "Zona insegura", "Inundación", "Vehículo detenido"
)

val FORMAS = listOf("flecha", "moto", "punto", "cohete", "rombo", "estrella")

val COLORES = listOf(
    0xFF1D97F1.toInt(), 0xFFFF5A36.toInt(), 0xFF2ECC71.toInt(),
    0xFFFFC107.toInt(), 0xFFE040FB.toInt(), 0xFFFFFFFF.toInt()
)

// ---------- Íconos dibujados en código ----------

private fun lienzo(tam: Int): Pair<Bitmap, Canvas> {
    val b = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888)
    return b to Canvas(b)
}

private fun relleno(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; style = Paint.Style.FILL }
private fun borde(c: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = c; style = Paint.Style.STROKE; strokeWidth = w
    strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
}

private fun poligono(vararg p: Float): Path {
    val path = Path()
    path.moveTo(p[0], p[1])
    var i = 2
    while (i < p.size) { path.lineTo(p[i], p[i + 1]); i += 2 }
    path.close()
    return path
}

/** Dibuja el marcador de tu posición. Todas las formas apuntan hacia arriba. */
fun bitmapIcono(forma: String, color: Int, tam: Int = 120): Bitmap {
    val (b, c) = lienzo(tam)
    val k = tam / 120f
    c.scale(k, k)
    val rel = relleno(color)
    val bor = borde(0xFFFFFFFF.toInt(), 6f)
    val sombra = borde(0x66000000, 12f)
    fun dibujar(p: Path) {
        c.drawPath(p, sombra); c.drawPath(p, rel); c.drawPath(p, bor)
    }
    when (forma) {
        "moto" -> {
            val rueda1 = RectF(51f, 6f, 69f, 38f)
            val rueda2 = RectF(49f, 82f, 71f, 114f)
            val cuerpo = RectF(44f, 30f, 76f, 92f)
            c.drawRoundRect(rueda1, 8f, 8f, relleno(0xFF222222.toInt()))
            c.drawRoundRect(rueda2, 9f, 9f, relleno(0xFF222222.toInt()))
            c.drawLine(24f, 42f, 96f, 42f, borde(0xFF222222.toInt(), 10f))
            c.drawOval(cuerpo, relleno(0xFF000000.toInt()).apply { alpha = 90 })
            c.drawOval(cuerpo, rel)
            c.drawOval(cuerpo, bor)
            c.drawCircle(60f, 58f, 9f, relleno(0xFFFFFFFF.toInt()))
        }
        "punto" -> {
            c.drawCircle(60f, 64f, 36f, sombra)
            c.drawCircle(60f, 64f, 36f, rel)
            c.drawCircle(60f, 64f, 36f, bor)
            dibujar(poligono(60f, 4f, 76f, 30f, 44f, 30f))
        }
        "cohete" -> dibujar(poligono(60f, 4f, 80f, 48f, 80f, 82f, 100f, 108f, 76f, 100f, 60f, 114f, 44f, 100f, 20f, 108f, 40f, 82f, 40f, 48f))
        "rombo" -> dibujar(poligono(60f, 4f, 102f, 62f, 60f, 116f, 18f, 62f))
        "estrella" -> {
            val pts = FloatArray(20)
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) 54f else 24f
                val a = -PI / 2 + i * PI / 5
                pts[i * 2] = (60 + r * cos(a)).toFloat()
                pts[i * 2 + 1] = (62 + r * sin(a)).toFloat()
            }
            dibujar(poligono(*pts))
        }
        else -> dibujar(poligono(60f, 6f, 104f, 108f, 60f, 86f, 16f, 108f))
    }
    return b
}

fun iconoYo(ctx: Context, forma: String, indiceColor: Int): Drawable =
    BitmapDrawable(ctx.resources, bitmapIcono(forma, COLORES[indiceColor.coerceIn(0, COLORES.size - 1)]))

fun iconoMiembro(ctx: Context, nombre: String): Drawable {
    val ancho = 150
    val b = Bitmap.createBitmap(ancho, 120, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    val tonos = intArrayOf(0xFFFF5A36.toInt(), 0xFF2ECC71.toInt(), 0xFFE040FB.toInt(), 0xFFFFC107.toInt(), 0xFF00BCD4.toInt(), 0xFF8E94D6.toInt())
    val col = tonos[(nombre.hashCode() and 0x7fffffff) % tonos.size]
    c.drawCircle(75f, 40f, 34f, relleno(col))
    c.drawCircle(75f, 40f, 34f, borde(0xFFFFFFFF.toInt(), 5f))
    val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt(); textSize = 40f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    c.drawText(nombre.take(1).uppercase(), 75f, 54f, t)
    val et = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt(); textSize = 26f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        setShadowLayer(6f, 0f, 0f, 0xFF000000.toInt())
    }
    c.drawText(nombre.take(10), 75f, 106f, et)
    return BitmapDrawable(ctx.resources, b)
}

fun iconoPeligro(ctx: Context): Drawable {
    val (b, c) = lienzo(96)
    val tri = poligono(48f, 6f, 90f, 84f, 6f, 84f)
    c.drawPath(tri, relleno(0xFFFF9800.toInt()))
    c.drawPath(tri, borde(0xFFFFFFFF.toInt(), 6f))
    val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt(); textSize = 54f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    c.drawText("!", 48f, 72f, t)
    return BitmapDrawable(ctx.resources, b)
}

// ---------- Nube: grupo, rutas compartidas y peligros (Firebase Realtime Database por REST) ----------

object Nube {
    private fun pedir(metodo: String, url: String, cuerpo: String? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = metodo
        c.connectTimeout = 10000
        c.readTimeout = 15000
        try {
            if (cuerpo != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(cuerpo.toByteArray()) }
            }
            val code = c.responseCode
            val flujo = if (code in 200..299) c.inputStream else c.errorStream
            val txt = flujo?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code")
            return txt
        } finally {
            c.disconnect()
        }
    }

    private fun base(db: String) = db.trim().trimEnd('/')
    fun clave(s: String) = s.lowercase().filter { it.isLetterOrDigit() }.take(30).ifEmpty { "x" }
    private val ahora get() = JSONObject().put(".sv", "timestamp")

    suspend fun publicarPos(db: String, grupo: String, m: Miembro) = withContext(Dispatchers.IO) {
        val o = JSONObject().put("n", m.nombre).put("lat", m.lat).put("lon", m.lon).put("v", m.vel).put("t", ahora)
        pedir("PUT", "${base(db)}/grupos/${clave(grupo)}/miembros/${clave(m.nombre)}.json", o.toString())
        Unit
    }

    suspend fun salir(db: String, grupo: String, nombre: String) = withContext(Dispatchers.IO) {
        try { pedir("DELETE", "${base(db)}/grupos/${clave(grupo)}/miembros/${clave(nombre)}.json") } catch (e: Exception) {}
        Unit
    }

    suspend fun compartirRuta(db: String, grupo: String, de: String, paradas: List<Lugar>) = withContext(Dispatchers.IO) {
        val a = JSONArray()
        paradas.forEach { a.put(JSONObject().put("n", it.nombre).put("lat", it.lat).put("lon", it.lon)) }
        val o = JSONObject().put("de", de).put("p", a).put("t", ahora)
        pedir("PUT", "${base(db)}/grupos/${clave(grupo)}/ruta.json", o.toString())
        Unit
    }

    /** Devuelve los miembros, la última hora del servidor vista y la ruta compartida (si hay). */
    suspend fun leerGrupo(db: String, grupo: String): Triple<List<Miembro>, Long, RutaComp?> = withContext(Dispatchers.IO) {
        val txt = pedir("GET", "${base(db)}/grupos/${clave(grupo)}.json")
        if (txt.trim() == "null") return@withContext Triple(emptyList(), 0L, null)
        val raiz = JSONObject(txt)
        val ms = ArrayList<Miembro>()
        raiz.optJSONObject("miembros")?.let { mo ->
            for (k in mo.keys()) {
                val o = mo.optJSONObject(k) ?: continue
                ms.add(Miembro(o.optString("n", k), o.optDouble("lat"), o.optDouble("lon"), o.optDouble("v"), o.optLong("t")))
            }
        }
        val maxT = ms.maxOfOrNull { it.t } ?: 0L
        val r = raiz.optJSONObject("ruta")?.let { ro ->
            val pa = ro.optJSONArray("p") ?: JSONArray()
            val ps = (0 until pa.length()).map {
                val p = pa.getJSONObject(it)
                Lugar(p.optString("n"), p.getDouble("lat"), p.getDouble("lon"))
            }
            if (ps.isEmpty()) null else RutaComp(ro.optString("de"), ps, ro.optLong("t"))
        }
        Triple(ms, maxT, r)
    }

    suspend fun reportar(db: String, tipo: String, lat: Double, lon: Double) = withContext(Dispatchers.IO) {
        val o = JSONObject().put("tipo", tipo).put("lat", lat).put("lon", lon).put("t", ahora)
        pedir("POST", "${base(db)}/peligros.json", o.toString())
        Unit
    }

    suspend fun leerPeligros(db: String): List<Peligro> = withContext(Dispatchers.IO) {
        val txt = pedir("GET", "${base(db)}/peligros.json")
        if (txt.trim() == "null") return@withContext emptyList()
        val raiz = JSONObject(txt)
        val lim = System.currentTimeMillis() - 24L * 3600_000
        raiz.keys().asSequence().mapNotNull { k ->
            val o = raiz.optJSONObject(k) ?: return@mapNotNull null
            Peligro(k, o.optString("tipo"), o.optDouble("lat"), o.optDouble("lon"), o.optLong("t"))
        }.filter { it.t > lim }.toList()
    }
}

// ---------- Detector de choque (acelerómetro) ----------

class DetectorChoque(ctx: Context, private val alDetectar: () -> Unit) : SensorEventListener {
    private val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val acc: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var activo = false
    private var ultimo = 0L

    fun encender(v: Boolean) {
        if (v && !activo && acc != null) {
            sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME)
            activo = true
        } else if (!v && activo) {
            sm.unregisterListener(this)
            activo = false
        }
    }

    val hayAcelerometro get() = acc != null

    override fun onSensorChanged(e: SensorEvent) {
        val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        // Más de unas 4.5 g de golpe seco.
        if (g > 44f) {
            val ya = System.currentTimeMillis()
            if (ya - ultimo > 60_000) {
                ultimo = ya
                alDetectar()
            }
        }
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
