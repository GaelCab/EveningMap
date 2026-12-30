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

// Sistema de superficies: cristal ahumado, bisel doble y luz ambiental azul/violeta.
private val NEGRO_AZUL = Color(0xFF050916)
private val AZUL_ELECTRICO = Color(0xFF176BFF)
private val VIOLETA_LUZ = Color(0xFF9B68FF)

/** Verdadero cuando el panel va dentro del marco del menú, que ya le pone fondo y borde. */
val LocalEnMarco = staticCompositionLocalOf { false }

/** Lo elegido va en sólido: blanco de noche y morado de día. */
val Pal.solido: Color get() = if (oscuro) Color(0xFFF8FAFF) else secundario
val Pal.sobreSolido: Color get() = if (oscuro) NEGRO_AZUL else Color.White

/** Fondo de tarjetas: cristal negro con un reflejo frío en el borde superior. */
fun Pal.fondoTarjeta(): Brush = if (oscuro) Brush.verticalGradient(
    0f to Color(0xFF142B58),
    0.12f to Color(0xFF10234A),
    0.58f to Color(0xFF091832),
    1f to Color(0xFF060D20)
) else Brush.verticalGradient(
    0f to Color(0xFFFFFFFF),
    0.48f to Color(0xFFF8F7FF),
    1f to Color(0xFFEDEBFA)
)

/** Riel del menú: azul eléctrico saturado con caída a índigo profundo. */
fun Pal.fondoMorado(): Brush = Brush.linearGradient(
    colors = if (oscuro) listOf(Color(0xFF286BFF), Color(0xFF1745C8), Color(0xFF101A52), Color(0xFF090F25))
    else listOf(Color(0xFF6D5BEA), Color(0xFF4E56C9), Color(0xFF293D91), Color(0xFF17234F)),
    start = Offset.Zero,
    end = Offset(900f, 1500f)
)

/** Colores para lo que va encima del riel eléctrico. */
fun Pal.enMorado(): Pal = copy(
    oscuro = true,
    bg = Color(0xFF09132D),
    panel = Color(0xFF101A37),
    texto = Color.White,
    acento = Color.White,
    tenue = Color.White.copy(alpha = 0.72f),
    chip = Color.White.copy(alpha = 0.13f),
    secundario = Color(0xFFB8A4FF),
    alerta = Color(0xFFFFB020)
)

/** Canto de cristal: línea superior blanca y reflejo inferior azul/violeta. */
fun Pal.canto(): Brush = if (oscuro) Brush.verticalGradient(
    0f to Color(0xFFEAF2FF).copy(alpha = 0.66f),
    0.10f to AZUL_ELECTRICO.copy(alpha = 0.46f),
    0.48f to Color.White.copy(alpha = 0.10f),
    0.88f to VIOLETA_LUZ.copy(alpha = 0.22f),
    1f to Color(0xFF8CB4FF).copy(alpha = 0.50f)
) else Brush.verticalGradient(
    0f to Color.White,
    0.42f to secundario.copy(alpha = 0.16f),
    1f to Color(0xFF9B8ACB).copy(alpha = 0.40f)
)

/** Cara de vidrio con volumen, sombra ambiental y un reflejo diagonal. */
fun Modifier.vidrio(pal: Pal, forma: Shape): Modifier {
    val cara = if (pal.oscuro) Brush.linearGradient(
        0f to Color(0xFF263B67).copy(alpha = 0.72f),
        0.18f to Color(0xFF172B50).copy(alpha = 0.94f),
        0.62f to Color(0xFF0B1832).copy(alpha = 0.97f),
        1f to Color(0xFF101D3B).copy(alpha = 0.96f),
        start = Offset.Zero,
        end = Offset(900f, 1100f)
    ) else Brush.linearGradient(
        0f to Color.White.copy(alpha = 0.98f),
        0.52f to Color(0xFFF5F3FF).copy(alpha = 0.94f),
        1f to Color(0xFFE4E1F4).copy(alpha = 0.96f)
    )
    return this
        .sombra(26.dp, difusa = 30.dp, baja = 9.dp, fuerza = if (pal.oscuro) 0.62f else 0.18f, tinte = if (pal.oscuro) AZUL_ELECTRICO else Color(0xFF5B4B9B))
        .clip(forma)
        .background(cara)
        .drawBehind {
            if (pal.oscuro) {
                // Reflejos laterales como una pieza de vidrio grueso.
                drawCircle(Brush.radialGradient(listOf(AZUL_ELECTRICO.copy(alpha = 0.22f), Color.Transparent), Offset(0f, size.height * 0.22f), size.maxDimension * 0.78f), radius = size.maxDimension * 0.78f, center = Offset(0f, size.height * 0.22f))
                drawCircle(Brush.radialGradient(listOf(VIOLETA_LUZ.copy(alpha = 0.17f), Color.Transparent), Offset(size.width, size.height), size.maxDimension * 0.62f), radius = size.maxDimension * 0.62f, center = Offset(size.width, size.height))
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.075f), Color.Transparent, Color.Transparent)), size = size.copy(height = size.height * 0.20f))
            } else {
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.72f), Color.Transparent)), size = size.copy(height = size.height * 0.26f))
            }
        }
        .border(1.15.dp, pal.canto(), forma)
}

/** Marco exterior: grosor visible, doble canto y luz que se filtra por las esquinas. */
fun Modifier.funda(pal: Pal, radio: Dp, grosor: Dp = 4.dp): Modifier {
    val forma = RoundedCornerShape(radio + grosor)
    val velo = if (pal.oscuro) Color(0xFF8AA8F8).copy(alpha = 0.13f) else Color.White.copy(alpha = 0.78f)
    return this
        .sombra(radio + grosor, difusa = 34.dp, baja = 12.dp, fuerza = if (pal.oscuro) 0.66f else 0.18f, tinte = if (pal.oscuro) AZUL_ELECTRICO else Color(0xFF6656A4))
        .background(velo, forma)
        .drawBehind {
            if (pal.oscuro) {
                drawRoundRect(Brush.linearGradient(listOf(AZUL_ELECTRICO.copy(alpha = 0.28f), Color.Transparent, VIOLETA_LUZ.copy(alpha = 0.22f))), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius((radio + grosor).toPx()))
            }
        }
        .border(1.2.dp, pal.canto(), forma)
        .padding(grosor)
}

/** Bloque interior: superficie elevada y brillo superior, sin perder contraste. */
fun Modifier.bloque(pal: Pal, radio: Dp): Modifier {
    val forma = RoundedCornerShape(radio)
    val fondo = if (pal.oscuro) Brush.verticalGradient(
        0f to Color(0xFF263B68),
        0.16f to Color(0xFF192D55),
        0.65f to Color(0xFF0D1B36),
        1f to Color(0xFF091329)
    ) else Brush.verticalGradient(
        0f to Color.White,
        0.55f to Color(0xFFF6F4FF),
        1f to Color(0xFFEAE7F7)
    )
    return this
        .sombra(radio, difusa = 20.dp, baja = 7.dp, fuerza = if (pal.oscuro) 0.38f else 0.12f, tinte = if (pal.oscuro) AZUL_ELECTRICO else Color(0xFF7767B4))
        .clip(forma)
        .background(fondo)
        .drawBehind {
            if (pal.oscuro) {
                drawRect(Brush.horizontalGradient(listOf(AZUL_ELECTRICO.copy(alpha = 0.16f), Color.Transparent, VIOLETA_LUZ.copy(alpha = 0.14f))))
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Transparent)), size = size.copy(height = size.height * 0.22f))
            }
        }
        .border(1.dp, pal.canto(), forma)
}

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
