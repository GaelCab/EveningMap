package com.rutamoto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Estética: vidrio ahumado neutro, luz neón morado y negro puro.
private val NEGRO = Color(0xFF000000)
private val NEON = Color(0xFF8B5CF6)

/** Verdadero cuando el panel va dentro del marco del menú, que ya le pone fondo y borde. */
val LocalEnMarco = staticCompositionLocalOf { false }

/** Lo elegido va en sólido: blanco de noche y morado de día. */
val Pal.solido: Color get() = if (oscuro) Color(0xFFD1B8FF) else secundario
val Pal.sobreSolido: Color get() = if (oscuro) Color.White else Color.White

/** Fondo de tarjetas: grafito con un velo violeta. */
fun Pal.fondoTarjeta(): Brush = if (oscuro) Brush.linearGradient(
    0f to Color(0xF5231F30), 0.45f to Color(0xF5191622), 1f to Color(0xF5131119)
) else Brush.verticalGradient(listOf(Color.White, Color(0xFFF1EDFC)))

/** Riel del menú y barra: violeta encendido arriba que se hunde en el negro. */
fun Pal.fondoMorado(): Brush = Brush.linearGradient(
    colors = if (oscuro) listOf(Color(0xFF221E2E), Color(0xFF1A1724), Color(0xFF14121B), Color(0xFF100E16))
    else listOf(Color(0xFFF4F0FF), Color(0xFFE9E2FD), Color(0xFFDDD3FA), Color(0xFFD3C7F6)),
    start = Offset.Zero,
    end = Offset(900f, 1500f)
)

/** Relleno de lo elegido: morado vivo con volumen. */
fun Pal.solidoBrocha(): Brush = if (oscuro) Brush.linearGradient(listOf(Color(0xFFA477FF), Color(0xFF6D3CE0)))
else Brush.verticalGradient(listOf(solido, solido))

/** Halo violeta muy suave en una esquina de los fondos grandes. */
fun Modifier.ambiente(pal: Pal): Modifier = drawBehind {
    if (!pal.oscuro) return@drawBehind
    val c = Offset(size.width, 0f)
    drawCircle(Brush.radialGradient(listOf(Color(0x338B5CF6), Color.Transparent), c, size.width), size.width, c)
}

/** Colores para lo que va encima del riel eléctrico. */
/** De día el riel es claro como las tarjetas, así que conserva sus colores. */
fun Pal.enMorado(): Pal = if (!oscuro) this else copy(
    oscuro = true,
    bg = Color(0xFF121016),
    panel = Color(0xFF1A1724),
    texto = Color.White,
    acento = Color.White,
    tenue = Color.White.copy(alpha = 0.72f),
    chip = Color.White.copy(alpha = 0.13f),
    secundario = Color(0xFFD1B8FF),
    alerta = Color(0xFFFFB020)
)

/** Borde de un pelo, apenas más claro arriba. */
fun Pal.canto(): Brush = if (oscuro) Brush.verticalGradient(
    0f to Color(0x40E4D9FF), 0.5f to Color(0x17FFFFFF), 1f to Color(0x2E9B6BFF)
) else Brush.verticalGradient(listOf(Color.White, secundario.copy(alpha = 0.28f)))

// Las sombras son cortas a propósito: las filas deslizables recortan las grandes y se ven rectángulos.

/** Cristal grafito translúcido. */
fun Modifier.vidrio(pal: Pal, forma: Shape): Modifier {
    val cara = if (pal.oscuro) Brush.linearGradient(listOf(Color(0xF22A2638), Color(0xF21B1825)))
    else Brush.linearGradient(listOf(Color(0xFAFFFFFF), Color(0xF0EFEAFC)))
    return this
        .sombra(26.dp, difusa = 8.dp, baja = 3.dp, fuerza = if (pal.oscuro) 0.5f else 0.14f)
        .clip(forma)
        .background(cara)
        .border(1.dp, pal.canto(), forma)
}

/** Marco exterior: borde de vidrio grueso. */
fun Modifier.funda(pal: Pal, radio: Dp, grosor: Dp = 4.dp): Modifier {
    val forma = RoundedCornerShape(radio + grosor)
    val velo = if (pal.oscuro) Color(0x14FFFFFF) else Color.White.copy(alpha = 0.78f)
    return this
        .sombra(radio + grosor, difusa = 24.dp, baja = 9.dp, fuerza = if (pal.oscuro) 0.6f else 0.18f)
        .background(velo, forma)
        .ambiente(pal)
        .border(1.dp, pal.canto(), forma)
        .padding(grosor)
}

/** Bloque interior: placa de vidrio con un resplandor morado a la derecha. */
fun Modifier.bloque(pal: Pal, radio: Dp): Modifier {
    val forma = RoundedCornerShape(radio)
    val fondo = if (pal.oscuro) Brush.verticalGradient(listOf(Color(0xFF221E2E), Color(0xFF17141F)))
    else Brush.verticalGradient(listOf(Color.White, Color(0xFFEFEAFC)))
    return this
        .sombra(radio, difusa = 10.dp, baja = 4.dp, fuerza = if (pal.oscuro) 0.4f else 0.12f)
        .clip(forma)
        .background(fondo)
        .drawBehind {
            if (pal.oscuro) drawRect(Brush.horizontalGradient(0f to NEON.copy(alpha = 0.10f), 0.45f to Color.Transparent))
        }
        .border(1.dp, pal.canto(), forma)
}

/** Resplandor neón para lo encendido. */
fun Modifier.neon(pal: Pal, activo: Boolean, radio: Dp): Modifier =
    if (activo && pal.oscuro) sombra(radio, difusa = 14.dp, baja = 0.dp, fuerza = 0.95f, tinte = NEON) else this

// Cada punto: posición a lo ancho (de 0 a 1), altura en dp, radio en dp y opacidad.
private val DESTELLOS = listOf(
    floatArrayOf(0.12f, 70f, 0.9f, 0.45f), floatArrayOf(0.30f, 14f, 1.3f, 0.70f),
    floatArrayOf(0.47f, 46f, 0.8f, 0.35f), floatArrayOf(0.66f, 9f, 0.9f, 0.55f),
    floatArrayOf(0.84f, 92f, 1.1f, 0.30f), floatArrayOf(0.92f, 30f, 0.8f, 0.50f)
)

/** Puntitos de luz en la parte superior, muy discretos. */
fun Modifier.destellos(): Modifier = drawBehind {
    DESTELLOS.forEach { d -> drawCircle(Color.White.copy(alpha = d[3]), d[2].dp.toPx(), Offset(size.width * d[0], d[1].dp.toPx())) }
}

/** Forma de unión del riel con el panel. */
fun Modifier.unido(color: Color, curva: Dp = 14.dp): Modifier = drawBehind {
    val c = curva.toPx(); val w = size.width; val h = size.height; val orilla = w + 1.dp.toPx()
    val camino = Path().apply {
        moveTo(orilla, -c); lineTo(w, -c)
        arcTo(Rect(w - 2 * c, -2 * c, w, 0f), 0f, 90f, false)
        lineTo(h / 2, 0f); arcTo(Rect(0f, 0f, h, h), 270f, -180f, false)
        lineTo(w - c, h); arcTo(Rect(w - 2 * c, h, w, h + 2 * c), 270f, 90f, false)
        lineTo(orilla, h + c); close()
    }
    drawPath(camino, color)
}
