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
private val NEON = Color(0xFF9D71E8)

/** Verdadero cuando el panel va dentro del marco del menú, que ya le pone fondo y borde. */
val LocalEnMarco = staticCompositionLocalOf { false }

/** Lo elegido va en sólido: blanco de noche y morado de día. */
val Pal.solido: Color get() = if (oscuro) Color(0xFFD1B8FF) else secundario
val Pal.sobreSolido: Color get() = if (oscuro) Color(0xFF0B0720) else Color.White

/** Fondo de tarjetas: violeta profundo que cae a casi negro. */
fun Pal.fondoTarjeta(): Brush = if (oscuro) Brush.linearGradient(
    0f to Color(0xFF3B1F7A), 0.35f to Color(0xFF1D0F42), 0.75f to Color(0xFF0B0720), 1f to Color(0xFF231055)
) else Brush.verticalGradient(listOf(Color.White, Color(0xFFF0F2EA)))

/** Riel del menú y barra: violeta encendido arriba que se hunde en el negro. */
fun Pal.fondoMorado(): Brush = Brush.linearGradient(
    colors = if (oscuro) listOf(Color(0xFF9D71E8), Color(0xFF6A2FC8), Color(0xFF25134D), Color(0xFF0B0720))
    else listOf(Color(0xFF5C7F12), Color(0xFF3D570C), Color(0xFF233306), Color(0xFF141D05)),
    start = Offset.Zero,
    end = Offset(900f, 1500f)
)

/** Relleno de lo elegido: perla lila con volumen, no un color liso. */
fun Pal.solidoBrocha(): Brush = if (oscuro) Brush.verticalGradient(
    0f to Color(0xFFF2E9FF), 0.5f to Color(0xFFD1B8FF), 1f to Color(0xFF9D71E8)
) else Brush.verticalGradient(listOf(solido, solido))

/** Luz ambiental para fondos grandes: dos focos violetas en las orillas derechas. */
fun Modifier.ambiente(pal: Pal): Modifier = drawBehind {
    if (!pal.oscuro) return@drawBehind
    fun foco(c: Offset, r: Float, color: Color) = drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), c, r), r, c)
    foco(Offset(size.width, size.height * 0.08f), size.width * 0.95f, Color(0x806A2FC8))
    foco(Offset(size.width * 0.85f, size.height), size.width * 0.85f, Color(0x669D71E8))
}

/** Colores para lo que va encima del riel eléctrico. */
fun Pal.enMorado(): Pal = copy(
    oscuro = true,
    bg = Color(0xFF0B0720),
    panel = Color(0xFF140B2E),
    texto = Color.White,
    acento = Color.White,
    tenue = Color.White.copy(alpha = 0.72f),
    chip = Color.White.copy(alpha = 0.13f),
    secundario = Color(0xFFD1B8FF),
    alerta = Color(0xFFFFB020)
)

/** Canto de cristal: brillo lila arriba y reflejo violeta abajo. */
fun Pal.canto(): Brush = if (oscuro) Brush.verticalGradient(
    0f to Color(0xFFF2E9FF).copy(alpha = 0.85f),
    0.16f to Color(0xFF9D71E8).copy(alpha = 0.45f),
    0.55f to Color(0xFF6A2FC8).copy(alpha = 0.18f),
    1f to Color(0xFFD1B8FF).copy(alpha = 0.70f)
) else Brush.verticalGradient(listOf(Color.White, secundario.copy(alpha = 0.28f)))

// Las sombras son cortas a propósito: las filas deslizables recortan las grandes y se ven rectángulos.

/** Domo de vidrio: luz que sube desde abajo y un reflejo curvo arriba. */
fun Modifier.vidrio(pal: Pal, forma: Shape): Modifier {
    val cara = if (pal.oscuro) Brush.verticalGradient(
        0f to Color(0xFF3E2683), 0.55f to Color(0xFF1B0E3D), 1f to Color(0xFF2B1466)
    ) else Brush.linearGradient(listOf(Color(0xFAFFFFFF), Color(0xF0EEF1E6)))
    return this
        .sombra(26.dp, difusa = 8.dp, baja = 3.dp, fuerza = if (pal.oscuro) 0.5f else 0.14f, tinte = if (pal.oscuro) Color(0xFF6A2FC8) else Color.Black)
        .clip(forma)
        .background(cara)
        .drawBehind {
            if (pal.oscuro) {
                val c = Offset(size.width * 0.5f, size.height * 1.15f)
                val r = size.maxDimension * 0.62f
                drawCircle(Brush.radialGradient(listOf(Color(0xCC9D71E8), Color.Transparent), c, r), r, c)
                drawOval(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), endY = size.height * 0.5f),
                    topLeft = Offset(size.width * 0.08f, size.height * 0.04f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 0.42f)
                )
            }
        }
        .border(1.2.dp, pal.canto(), forma)
}

/** Marco exterior: borde de vidrio grueso. */
fun Modifier.funda(pal: Pal, radio: Dp, grosor: Dp = 4.dp): Modifier {
    val forma = RoundedCornerShape(radio + grosor)
    val velo = if (pal.oscuro) Color(0x339D71E8) else Color.White.copy(alpha = 0.78f)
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
    val fondo = if (pal.oscuro) Brush.verticalGradient(listOf(Color(0xFF2E1864), Color(0xFF12092C)))
    else Brush.verticalGradient(listOf(Color.White, Color(0xFFEDF0E4)))
    return this
        .sombra(radio, difusa = 10.dp, baja = 4.dp, fuerza = if (pal.oscuro) 0.4f else 0.12f)
        .clip(forma)
        .background(fondo)
        .drawBehind {
            if (pal.oscuro) drawRect(Brush.horizontalGradient(0f to NEON.copy(alpha = 0.16f), 0.45f to Color.Transparent, 1f to NEON.copy(alpha = 0.42f)))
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
