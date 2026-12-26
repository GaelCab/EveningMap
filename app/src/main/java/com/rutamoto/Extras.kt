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
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Miembro(val nombre: String, val lat: Double, val lon: Double, val vel: Double, val t: Long, val id: String = "")
data class Peligro(
    val id: String, val tipo: String, val lat: Double, val lon: Double, val t: Long,
    val si: Int = 0, val no: Int = 0
)

/** Cuánto dura un reporte según lo que es (horas). Confirmarlo reinicia la cuenta. */
fun horasVigencia(tipo: String): Int = when (tipo) {
    "Accidente", "Vehículo detenido", "Animal en el camino" -> 3
    "Gravilla o aceite", "Inundación" -> 12
    "Obra", "Zona insegura" -> 72
    else -> 48
}

/** Visible si no ha caducado y no lo han descartado dos personas. */
fun Peligro.vigente(): Boolean = no < 2 && t > System.currentTimeMillis() - horasVigencia(tipo) * 3600_000L

fun simboloPeligro(tipo: String): String = when (tipo) {
    "Bache" -> "🕳"
    "Accidente" -> "💥"
    "Gravilla o aceite" -> "🛢"
    "Obra" -> "🚧"
    "Animal en el camino" -> "🐄"
    "Zona insegura" -> "👁"
    "Inundación" -> "🌊"
    else -> "🚗"
}
data class Contacto(val nombre: String, val tel: String)
data class RutaComp(val de: String, val paradas: List<Lugar>, val t: Long)

val TIPOS_PELIGRO = listOf(
    "Bache", "Accidente", "Gravilla o aceite", "Obra", "Animal en el camino",
    "Zona insegura", "Inundación", "Vehículo detenido"
)

val FORMAS = listOf("flecha", "moto", "punto", "cohete", "rombo", "estrella")

val COLORES = listOf(
    0xFF0057D9.toInt(), 0xFFFF7A00.toInt(), 0xFFB6FF2E.toInt(),
    0xFF00BCD4.toInt(), 0xFFE040FB.toInt(), 0xFFFFFFFF.toInt()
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

/** Marcador numerado para los lugares cercanos; el elegido se ve más grande. */
fun bitmapNumero(n: Int, color: Int, elegido: Boolean): Bitmap {
    val tam = if (elegido) 128 else 92
    val (b, c) = lienzo(tam)
    val m = tam / 2f
    c.drawCircle(m, m, m - 7f, relleno(color))
    c.drawCircle(m, m, m - 7f, borde(0xFFFFFFFF.toInt(), if (elegido) 11f else 7f))
    val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = 0xFFFFFFFF.toInt(); textSize = tam * 0.4f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 0f, 0f, 0xFF000000.toInt())
    }
    c.drawText(n.toString(), m, m + tam * 0.14f, t)
    return b
}

/** Cada tipo de peligro tiene su color, en el mapa y en las alertas. */
fun colorPeligro(tipo: String): Int = when (tipo) {
    "Accidente" -> 0xFFFF4D5E.toInt()
    "Obra" -> 0xFFFFB020.toInt()
    "Gravilla o aceite" -> 0xFFB57BFF.toInt()
    "Inundación" -> 0xFF2FB8FF.toInt()
    "Zona insegura" -> 0xFFFF4FA3.toInt()
    "Animal en el camino" -> 0xFF35C98A.toInt()
    else -> 0xFFFF7A00.toInt()
}

/** Círculo con halo del color del peligro y su símbolo. */
fun bitmapPeligro(tipo: String): Bitmap {
    val (b, c) = lienzo(104)
    val color = colorPeligro(tipo)
    c.drawCircle(52f, 52f, 51f, relleno((color and 0x00FFFFFF) or 0x55000000))
    c.drawCircle(52f, 52f, 42f, relleno(0xFF080B14.toInt()))
    c.drawCircle(52f, 52f, 42f, borde(color, 8f))
    val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 50f; textAlign = Paint.Align.CENTER }
    c.drawText(simboloPeligro(tipo), 52f, 70f, t)
    return b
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

// ---------- Grupo, rutas compartidas y peligros por un servidor público (sin cuentas) ----------

object Nube {
    private const val RAIZ = "eveningmap/v1"
    private var mqtt: Mqtt? = null
    private var cifrado: Cifrado? = null
    private var codigoActual = ""
    private val miembros = ConcurrentHashMap<String, Miembro>()
    private val peligros = ConcurrentHashMap<String, Peligro>()

    @Volatile
    private var ruta: RutaComp? = null

    private val mensajes = java.util.concurrent.ConcurrentLinkedQueue<Pair<String, String>>()

    suspend fun enviarMensaje(codigo: String, de: String, texto: String) = withContext(Dispatchers.IO) {
        val c = grupo(codigo)
        val o = JSONObject().put("de", de).put("x", texto).put("t", System.currentTimeMillis())
        cliente().publicar("$RAIZ/g/${c.canal}/msg", c.cerrar(o.toString()), false)
    }

    /** Siguiente mensaje recibido (quién, texto), o null si no hay. */
    fun siguienteMensaje(): Pair<String, String>? = mensajes.poll()

    /** Id de este teléfono; lo pone la app al arrancar. */
    @Volatile
    var equipo = ""

    fun miClave(nombre: String) = clave(nombre) + "-" + equipo

    val conectado get() = mqtt?.conectado == true

    @Synchronized
    private fun cliente(): Mqtt =
        mqtt ?: Mqtt("broker.emqx.io", 8883, true) { t, d -> recibir(t, d) }.also { mqtt = it }

    @Synchronized
    private fun grupo(codigo: String): Cifrado {
        val c = cifrado
        if (c != null && codigo == codigoActual) return c
        if (c != null) cliente().olvidar("$RAIZ/g/")
        miembros.clear()
        mensajes.clear()
        ruta = null
        val n = Cifrado(codigo)
        cifrado = n
        codigoActual = codigo
        cliente().suscribir("$RAIZ/g/${n.canal}/#")
        return n
    }

    fun clave(s: String) = s.lowercase().filter { it.isLetterOrDigit() }.take(30).ifEmpty { "x" }

    private fun recibir(tema: String, datos: ByteArray) {
        try {
            val p = tema.split("/")
            if (p.size < 4) return
            if (p[2] == "p" && p.size == 6) {
                val id = p[5]
                if (datos.isEmpty()) return
                val o = JSONObject(String(datos))
                val tipo = o.optString("tipo")
                val t = o.optLong("t")
                val ya = System.currentTimeMillis()
                // Solo tipos conocidos y de las últimas 24 horas: el canal es público.
                if (tipo in TIPOS_PELIGRO && t < ya + 600_000 && peligros.size < 500) {
                    peligros[id] = Peligro(id, tipo, o.getDouble("lat"), o.getDouble("lon"), t, o.optInt("si"), o.optInt("no"))
                }
                return
            }
            val c = cifrado ?: return
            if (p[2] != "g" || p[3] != c.canal || p.size < 5) return
            if (p[4] == "m" && p.size == 6) {
                if (datos.isEmpty()) {
                    miembros.remove(p[5])
                    return
                }
                val o = JSONObject(c.abrir(datos) ?: return)
                miembros[p[5]] = Miembro(o.getString("n"), o.getDouble("lat"), o.getDouble("lon"), o.optDouble("v"), o.getLong("t"), p[5])
            } else if (p[4] == "msg") {
                val o = JSONObject(c.abrir(datos) ?: return)
                if (mensajes.size < 20) mensajes.add(o.getString("de") to o.getString("x").take(120))
            } else if (p[4] == "ruta") {
                val o = JSONObject(c.abrir(datos) ?: return)
                val a = o.getJSONArray("p")
                val ps = (0 until a.length()).map {
                    val q = a.getJSONObject(it)
                    Lugar(q.optString("n"), q.getDouble("lat"), q.getDouble("lon"))
                }
                if (ps.isNotEmpty()) ruta = RutaComp(o.optString("de"), ps, o.getLong("t"))
            }
        } catch (e: Exception) {
        }
    }

    suspend fun publicarPos(codigo: String, m: Miembro) = withContext(Dispatchers.IO) {
        val c = grupo(codigo)
        val o = JSONObject().put("n", m.nombre).put("lat", m.lat).put("lon", m.lon).put("v", m.vel).put("t", System.currentTimeMillis())
        cliente().publicar("$RAIZ/g/${c.canal}/m/${miClave(m.nombre)}", c.cerrar(o.toString()), true)
    }

    suspend fun salir(codigo: String, nombre: String) = withContext(Dispatchers.IO) {
        try {
            val c = grupo(codigo)
            // Un mensaje retenido vacío borra tu última ubicación del servidor.
            cliente().publicar("$RAIZ/g/${c.canal}/m/${miClave(nombre)}", ByteArray(0), true)
        } catch (e: Exception) {
        }
        Unit
    }

    suspend fun compartirRuta(codigo: String, de: String, paradas: List<Lugar>) = withContext(Dispatchers.IO) {
        val c = grupo(codigo)
        val a = JSONArray()
        paradas.forEach { a.put(JSONObject().put("n", it.nombre).put("lat", it.lat).put("lon", it.lon)) }
        val o = JSONObject().put("de", de).put("p", a).put("t", System.currentTimeMillis())
        cliente().publicar("$RAIZ/g/${c.canal}/ruta", c.cerrar(o.toString()), true)
    }

    /** Miembros y ruta recibidos hasta ahora. */
    suspend fun leerGrupo(codigo: String): Pair<List<Miembro>, RutaComp?> = withContext(Dispatchers.IO) {
        grupo(codigo)
        miembros.values.toList() to ruta
    }

    private fun celda(v: Double) = floor(v * 2).toInt()

    /** Publica un reporte nuevo o actualizado (mismo id). */
    suspend fun reportar(p: Peligro) = withContext(Dispatchers.IO) {
        peligros[p.id] = p
        val o = JSONObject().put("tipo", p.tipo).put("lat", p.lat).put("lon", p.lon).put("t", p.t).put("si", p.si).put("no", p.no)
        cliente().publicar("$RAIZ/p/${celda(p.lat)}/${celda(p.lon)}/${p.id}", o.toString().toByteArray(), true)
    }

    /** Escucha las zonas cercanas (unos 80 km a la redonda) y devuelve lo recibido. */
    suspend fun leerPeligros(lat: Double, lon: Double): List<Peligro> = withContext(Dispatchers.IO) {
        for (a in -1..1) for (b in -1..1) {
            cliente().suscribir("$RAIZ/p/${celda(lat) + a}/${celda(lon) + b}/+")
        }
        peligros.values.filter { it.vigente() }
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
