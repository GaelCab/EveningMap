package com.rutamoto

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/*
 * Liquid Glass: material translúcido con reflejo, tinte y canto luminoso.
 * No desenfoca el mapa en vivo bajo cada tarjeta: costaría demasiada batería.
 */

/** Superficie de cristal. [opacidad] controla cuánto se ve lo de atrás. */
@Composable
fun Modifier.cristal(
    forma: Shape = RoundedCornerShape(26.dp),
    elevacion: Dp = 14.dp,
    opacidad: Float = 0.84f,
    tinte: Color? = null
): Modifier {
    val pal = LocalPal.current
    val color = tinte ?: pal.primario
    return this
        .shadow(elevacion, forma, clip = false, ambientColor = Color.Black, spotColor = color)
        .clip(forma)
        .drawWithCache {
            val base = Brush.verticalGradient(
                listOf(pal.panel.copy(alpha = opacidad), pal.vidrio.copy(alpha = (opacidad + 0.06f).coerceAtMost(1f)))
            )
            // Luz que entra por arriba a la izquierda y sale teñida por abajo a la derecha.
            val luz = Brush.radialGradient(
                listOf(pal.luz.copy(alpha = if (pal.oscuro) 0.22f else 0.16f), Color.Transparent),
                center = Offset(size.width * 0.12f, 0f), radius = size.maxDimension * 0.75f
            )
            val reflejo = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (pal.oscuro) 0.11f else 0.55f),
                0.45f to Color.Transparent
            )
            val tintado = Brush.linearGradient(
                0.55f to Color.Transparent, 1f to color.copy(alpha = 0.20f)
            )
            val canto = Brush.linearGradient(
                0f to Color.White.copy(alpha = if (pal.oscuro) 0.45f else 0.95f),
                0.35f to Color.White.copy(alpha = 0.06f),
                0.7f to pal.luz.copy(alpha = 0.12f),
                1f to pal.acento.copy(alpha = 0.55f)
            )
            val contorno = forma.createOutline(size, layoutDirection, this)
            val grosor = Stroke(1.4.dp.toPx())
            onDrawWithContent {
                drawRect(base)
                drawRect(luz)
                drawRect(reflejo)
                drawRect(tintado)
                drawContent()
                drawOutline(contorno, canto, style = grosor)
            }
        }
}

/** Aparece y desaparece con resorte, recordando el último contenido mientras sale. */
@Composable
fun <V : Any> Emergente(valor: V?, modifier: Modifier = Modifier, contenido: @Composable (V) -> Unit) {
    val ultimo = remember { mutableStateOf(valor) }
    if (valor != null) ultimo.value = valor
    AnimatedVisibility(
        visible = valor != null,
        modifier = modifier,
        enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 380f), initialScale = 0.88f) +
            slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { -it / 4 },
        exit = fadeOut(tween(160)) + scaleOut(tween(180), targetScale = 0.94f) + slideOutVertically(tween(180)) { -it / 6 }
    ) {
        ultimo.value?.let { contenido(it) }
    }
}

/** Velocímetro de tablero: arco que sigue la velocidad, con marcas y cifra al centro. */
@Composable
fun Tablero(velKmh: Float, limite: Int, tam: Dp, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val vel by animateFloatAsState(velKmh, tween(600), label = "tablero")
    val pasado = limite > 0 && vel > limite
    val tope = 160f
    val color = if (pasado) Color(0xFFFF4D5E) else pal.acento
    Box(modifier.size(tam), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(tam)) {
            val g = size.width * 0.085f
            val m = g / 2 + 2.dp.toPx()
            val area = Size(size.width - 2 * m, size.height - 2 * m)
            val esquina = Offset(m, m)
            drawArc(pal.texto.copy(alpha = 0.10f), 135f, 270f, false, esquina, area, style = Stroke(g, cap = StrokeCap.Round))
            val barrido = 270f * (vel / tope).coerceIn(0f, 1f)
            if (barrido > 0.5f) {
                // Halo ancho y tenue debajo del arco.
                drawArc(color.copy(alpha = 0.25f), 135f, barrido, false, esquina, area, style = Stroke(g * 2f, cap = StrokeCap.Round))
                drawArc(color, 135f, barrido, false, esquina, area, style = Stroke(g, cap = StrokeCap.Round))
            }
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.width / 2 - g - 8.dp.toPx()
            for (i in 0..8) {
                val a = Math.toRadians(135.0 + i * 270.0 / 8)
                val u = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(pal.tenue.copy(alpha = 0.6f), c + u * r, c + u * (r - 4.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            T(vel.toInt().toString(), (tam.value * 0.30f).toInt(), true, if (pasado) color else pal.texto)
            T("km/h", (tam.value * 0.11f).toInt(), true, pal.tenue)
        }
    }
}
