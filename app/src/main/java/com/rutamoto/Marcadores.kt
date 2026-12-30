package com.rutamoto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.Dp

/** Qué es un lugar: decide el ícono y el color de su marcador. */
enum class Categoria(val id: String, val color: Color, val icono: ImageVector) {
    GASOLINA("gasolina", Color(0xFFF97316), Icons.Filled.LocalGasStation),
    COMIDA("comida", Color(0xFFEF4444), Icons.Filled.Restaurant),
    CAFE("cafe", Color(0xFFA16207), Icons.Filled.LocalCafe),
    BAR("bar", Color(0xFFDB2777), Icons.Filled.LocalBar),
    TALLER("taller", Color(0xFF64748B), Icons.Filled.Build),
    TIENDA("tienda", Color(0xFF0D9488), Icons.Filled.Storefront),
    HOSPITAL("hospital", Color(0xFFDC2626), Icons.Filled.LocalHospital),
    FARMACIA("farmacia", Color(0xFF059669), Icons.Filled.LocalPharmacy),
    HOTEL("hotel", Color(0xFF4F46E5), Icons.Filled.Hotel),
    BANCO("banco", Color(0xFF15803D), Icons.Filled.LocalAtm),
    ESTACIONAMIENTO("estacionamiento", Color(0xFF2563EB), Icons.Filled.LocalParking),
    PARQUE("parque", Color(0xFF4D7C0F), Icons.Filled.Park),
    ESCUELA("escuela", Color(0xFF0284C7), Icons.Filled.School),
    CASA("casa", Color(0xFF7C5CE0), Icons.Filled.Home),
    TRABAJO("trabajo", Color(0xFF9333EA), Icons.Filled.Work),
    OTRO("otro", Color(0xFF475569), Icons.Filled.Place)
}

// Cuando el buscador no dice qué es, se adivina por cómo empieza el nombre.
private val PISTAS = listOf(
    "gasolina" to "gasolinera|gasolinería|gasolineria|pemex|oxxo gas|g500|estación de servicio|estacion de servicio|shell|repsol",
    "cafe" to "café|cafe|cafetería|cafeteria|starbucks",
    "comida" to "restaurante|restaurant|taquería|taqueria|tacos|pizzería|pizzeria|pizza|hamburguesas|mariscos|fonda",
    "taller" to "taller|llantera|vulcanizadora|refaccionaria|motos",
    "farmacia" to "farmacia|farmacias",
    "hospital" to "hospital|clínica|clinica|imss|issste|cruz roja",
    "hotel" to "hotel|motel|hostal",
    "tienda" to "oxxo|7-eleven|tienda|abarrotes|walmart|soriana|chedraui|bodega aurrera",
    "banco" to "banco|cajero|bbva|banamex|banorte",
    "estacionamiento" to "estacionamiento",
    "parque" to "parque",
    "escuela" to "escuela|universidad|primaria|secundaria|preparatoria",
    "bar" to "bar|cantina|cervecería|cerveceria"
).map { (id, palabras) -> id to Regex("^(?:$palabras)(?![\\p{L}\\d])") }

/** Categoría según la etiqueta de OpenStreetMap; "" si no lo dice y "otro" si es calle o población. */
fun tipoOsm(clave: String, valor: String): String = when {
    clave == "highway" || clave == "place" || clave == "boundary" -> "otro"
    valor == "fuel" -> "gasolina"
    valor == "restaurant" || valor == "fast_food" || valor == "food_court" -> "comida"
    valor == "cafe" || valor == "ice_cream" || valor == "coffee" -> "cafe"
    valor == "bar" || valor == "pub" || valor == "nightclub" -> "bar"
    valor == "motorcycle" || valor == "motorcycle_repair" || valor == "car_repair" || valor == "tyres" || valor == "car_parts" -> "taller"
    valor == "pharmacy" || valor == "chemist" -> "farmacia"
    valor == "hospital" || valor == "clinic" || valor == "doctors" || clave == "healthcare" -> "hospital"
    valor == "hotel" || valor == "motel" || valor == "guest_house" || valor == "hostel" -> "hotel"
    valor == "bank" || valor == "atm" -> "banco"
    valor == "parking" || valor == "motorcycle_parking" -> "estacionamiento"
    clave == "leisure" && (valor == "park" || valor == "garden") -> "parque"
    valor == "school" || valor == "university" || valor == "college" || valor == "kindergarten" -> "escuela"
    clave == "shop" -> "tienda"
    else -> ""
}

fun categoriaDe(nombre: String, tipo: String): Categoria {
    val n = nombre.trim().lowercase()
    if (n == "casa") return Categoria.CASA
    if (n == "trabajo") return Categoria.TRABAJO
    Categoria.values().firstOrNull { it.id == tipo }?.let { return it }
    val id = PISTAS.firstOrNull { it.second.containsMatchIn(n) }?.first
    return Categoria.values().firstOrNull { it.id == id } ?: Categoria.OTRO
}

val Lugar.categoria: Categoria get() = categoriaDe(nombre, tipo)

/** Bolita con el ícono de la categoría, para listas y tarjetas. */
@Composable
fun SelloCategoria(cat: Categoria, tam: Dp) {
    val pal = LocalPal.current
    val otro = cat == Categoria.OTRO
    Box(
        Modifier.size(tam).clip(CircleShape).background(if (otro) pal.chip else cat.color),
        contentAlignment = Alignment.Center
    ) {
        Icon(cat.icono, contentDescription = null, tint = if (otro) pal.tenue else Color.White, modifier = Modifier.size(tam * 0.58f))
    }
}

// ---------- Marcadores del mapa ----------

private fun relleno(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; style = Paint.Style.FILL }
private fun trazo(c: Int, ancho: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; style = Paint.Style.STROKE; strokeWidth = ancho }

/** Dibuja en un mapa de bits el mismo ícono que usa la interfaz. */
private fun dibujarIcono(lienzo: Canvas, icono: ImageVector, cx: Float, cy: Float, lado: Float, color: Int) {
    val pintura = relleno(color)
    lienzo.save()
    lienzo.translate(cx - lado / 2, cy - lado / 2)
    lienzo.scale(lado / icono.viewportWidth, lado / icono.viewportHeight)
    fun recorrer(grupo: VectorGroup) {
        for (nodo in grupo) {
            if (nodo is VectorPath) {
                val camino = PathParser().addPathNodes(nodo.pathData).toPath()
                camino.fillType = nodo.pathFillType
                lienzo.drawPath(camino.asAndroidPath(), pintura)
            } else if (nodo is VectorGroup) recorrer(nodo)
        }
    }
    recorrer(icono.root)
    lienzo.restore()
}

/**
 * Marcador en forma de gota con el ícono de lo que es; la punta señala el sitio.
 * [numero] es el orden de la parada o del resultado, y [meta] pone la bandera del destino.
 */
fun marcadorLugar(
    densidad: Float,
    cat: Categoria,
    numero: String? = null,
    meta: Boolean = false,
    elegido: Boolean = false
): Bitmap {
    val d = densidad * (if (elegido) 1.25f else 1f)
    val b = Bitmap.createBitmap((52 * d).toInt(), (55 * d).toInt(), Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    val cx = 26 * d
    val cy = 23 * d
    val r = 18 * d
    val punta = 53 * d
    val angulo = Math.toDegrees(Math.acos((r / (punta - cy)).toDouble())).toFloat()
    val gota = Path().apply {
        moveTo(cx, punta)
        arcTo(RectF(cx - r, cy - r, cx + r, cy + r), 90f + angulo, 360f - 2 * angulo)
        close()
    }
    // Un destino sin categoría va en lima con bandera, para no confundirlo con una parada.
    val banderaSola = meta && cat == Categoria.OTRO
    val cara = if (banderaSola) 0xFFB4F000.toInt() else cat.color.toArgb()
    val tinta = if (banderaSola) 0xFF0B0F17.toInt() else 0xFFFFFFFF.toInt()

    if (elegido) c.drawCircle(cx, cy, r + 4 * d, relleno(0x88A78BFA.toInt()))
    c.drawPath(gota, relleno(cara).apply { setShadowLayer(3 * d, 0f, 1.5f * d, 0x99000000.toInt()) })
    c.drawPath(gota, trazo(0xFFFFFFFF.toInt(), 2 * d))
    dibujarIcono(c, if (banderaSola) Icons.Filled.Flag else cat.icono, cx, cy, 21 * d, tinta)

    if (numero != null || (meta && !banderaSola)) {
        val bx = cx + 15 * d
        val by = cy - 13 * d
        c.drawCircle(bx, by, 9.5f * d, relleno(if (numero == null) 0xFFB4F000.toInt() else 0xFF0B0F17.toInt()))
        c.drawCircle(bx, by, 9.5f * d, trazo(0xFFFFFFFF.toInt(), 1.5f * d))
        if (numero == null) dibujarIcono(c, Icons.Filled.Flag, bx, by, 12 * d, 0xFF0B0F17.toInt())
        else {
            val letra = relleno(0xFFFFFFFF.toInt()).apply {
                textSize = 12 * d
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            c.drawText(numero, bx, by + 4.3f * d, letra)
        }
    }
    return b
}

/** Lugar del mapa (comida, café...): bolita pequeña con su ícono, para no tapar las calles. */
fun marcadorPoi(densidad: Float, cat: Categoria): Bitmap {
    val lado = (26 * densidad).toInt()
    val b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    val m = lado / 2f
    c.drawCircle(m, m, m - 1.5f * densidad, relleno(cat.color.toArgb()))
    c.drawCircle(m, m, m - 1.5f * densidad, trazo(0xFFFFFFFF.toInt(), 1.5f * densidad))
    dibujarIcono(c, cat.icono, m, m, 15 * densidad, 0xFFFFFFFF.toInt())
    return b
}

/** Peligro: disco oscuro con aro ámbar y el ícono del tipo (sin emojis). */
fun marcadorPeligro(densidad: Float, icono: ImageVector, color: Int = 0xFFFFB020.toInt()): Bitmap {
    val lado = (40 * densidad).toInt()
    val b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    val m = lado / 2f
    c.drawCircle(m, m, m - 3 * densidad, relleno(0xFF131A26.toInt()))
    c.drawCircle(m, m, m - 3 * densidad, trazo(color, 3 * densidad))
    dibujarIcono(c, icono, m, m, 21 * densidad, color)
    return b
}
