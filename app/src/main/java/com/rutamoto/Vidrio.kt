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

// Acabado de vidrio: degradados morados, canto con brillo y lo elegido en sólido.

private val NEGRO_NOCHE = Color(0xFF0B0F17)

/** Verdadero cuando el panel va dentro del marco del menú, que ya le pone fondo y borde. */
val LocalEnMarco = staticCompositionLocalOf { false }

/** Lo elegido va en sólido: blanco de noche y morado de día. */
val Pal.solido: Color get() = if (oscuro) Color(0xFFF8FAFC) else secundario
val Pal.sobreSolido: Color get() = if (oscuro) NEGRO_NOCHE else Color.White

/** Fondo de las tarjetas: morado arriba que se apaga hacia abajo. */
fun Pal.fondoTarjeta(): Brush = Brush.verticalGradient(
    0f to lerp(panel, secundario, if (oscuro) 0.28f else 0.12f),
    0.6f to panel,
    1f to if (oscuro) lerp(panel, bg, 0.65f) else panel
)

/** El morado fuerte de la paleta (el del modo claro). */
private val MORADO_FUERTE = Color(0xFF6D43C0)

/** Fondo del menú: morado intenso que cae a casi negro. */
fun Pal.fondoMorado(): Brush = Brush.verticalGradient(
    0f to MORADO_FUERTE,
    0.55f to lerp(MORADO_FUERTE, NEGRO_NOCHE, if (oscuro) 0.55f else 0.35f),
    1f to if (oscuro) NEGRO_NOCHE else lerp(MORADO_FUERTE, NEGRO_NOCHE, 0.75f)
)

/** Colores para lo que va encima del morado: letra blanca y vidrio claro, de día y de noche. */
fun Pal.enMorado(): Pal = copy(
    oscuro = true,
    texto = Color.White,
    acento = Color.White,
    tenue = Color.White.copy(alpha = 0.75f),
    chip = Color.White.copy(alpha = 0.14f),
    secundario = Color(0xFFA78BFA),
    alerta = Color(0xFFFFB020)
)

/** Canto de vidrio: brilla arriba, casi se pierde en medio y vuelve un poco abajo. */
fun Pal.canto(): Brush = if (oscuro) Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.30f),
    0.4f to Color.White.copy(alpha = 0.07f),
    1f to Color.White.copy(alpha = 0.13f)
) else Brush.verticalGradient(
    0f to Color.White,
    0.4f to secundario.copy(alpha = 0.14f),
    1f to secundario.copy(alpha = 0.22f)
)

/** Cara translúcida para botones, chips y campos. */
fun Modifier.vidrio(pal: Pal, forma: Shape): Modifier {
    val cara = if (pal.oscuro) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.07f)))
    else Brush.verticalGradient(listOf(Color.White, lerp(Color.White, pal.secundario, 0.10f)))
    return clip(forma).background(cara).border(1.dp, pal.canto(), forma)
}

/** Marco exterior translúcido: la pieza queda como dentro de una funda de vidrio. */
fun Modifier.funda(pal: Pal, radio: Dp, grosor: Dp = 4.dp): Modifier {
    val forma = RoundedCornerShape(radio + grosor)
    val velo = Color.White.copy(alpha = if (pal.oscuro) 0.08f else 0.60f)
    return background(velo, forma).border(1.dp, pal.canto(), forma).padding(grosor)
}

/** Bloque dentro de un panel: un velo morado arriba y canto de vidrio. */
fun Modifier.bloque(pal: Pal, radio: Dp): Modifier {
    val forma = RoundedCornerShape(radio)
    return clip(forma)
        .background(Brush.verticalGradient(listOf(lerp(pal.bg, pal.secundario, if (pal.oscuro) 0.17f else 0.07f), pal.bg)))
        .border(1.dp, pal.canto(), forma)
}

// Cada punto: posición a lo ancho (de 0 a 1), altura en dp, radio en dp y opacidad.
private val DESTELLOS = listOf(
    floatArrayOf(0.12f, 70f, 0.9f, 0.45f),
    floatArrayOf(0.30f, 14f, 1.3f, 0.70f),
    floatArrayOf(0.47f, 46f, 0.8f, 0.35f),
    floatArrayOf(0.66f, 9f, 0.9f, 0.55f),
    floatArrayOf(0.84f, 92f, 1.1f, 0.30f),
    floatArrayOf(0.92f, 30f, 0.8f, 0.50f)
)

/** Puntitos de luz en la parte de arriba, muy discretos. */
fun Modifier.destellos(): Modifier = drawBehind {
    DESTELLOS.forEach { d ->
        drawCircle(Color.White.copy(alpha = d[3]), d[2].dp.toPx(), Offset(size.width * d[0], d[1].dp.toPx()))
    }
}

/**
 * La marca de la sección elegida: redonda a la izquierda y abierta hacia la derecha, con
 * curvas hacia adentro para que se funda con el panel de al lado.
 */
fun Modifier.unido(color: Color, curva: Dp = 14.dp): Modifier = drawBehind {
    val c = curva.toPx()
    val w = size.width
    val h = size.height
    val orilla = w + 1.dp.toPx()
    val camino = Path().apply {
        moveTo(orilla, -c)
        lineTo(w, -c)
        arcTo(Rect(w - 2 * c, -2 * c, w, 0f), 0f, 90f, false)
        lineTo(h / 2, 0f)
        arcTo(Rect(0f, 0f, h, h), 270f, -180f, false)
        lineTo(w - c, h)
        arcTo(Rect(w - 2 * c, h, w, h + 2 * c), 270f, 90f, false)
        lineTo(orilla, h + c)
        close()
    }
    drawPath(camino, color)
}
