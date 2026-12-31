package com.rutamoto

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** De qué está hablando Ev, para que saque el accesorio que toca. */
enum class TemaEv { NINGUNO, GASOLINA, COMIDA, RUTA, BLOQUEO, MUSICA, PELIGRO, AJUSTES, RODADA }

private enum class Gesto { NADA, SALTO, GIRO, MENEO, APLASTE, ASOMO }

private val VIOLETA = Color(0xFF9D71E8)
private val LILA = Color(0xFFD1B8FF)
private val AZUL = Color(0xFF6C8CFF)

/**
 * El gatito dentro de una esfera de plasma: llamas, chispas, ondas de voz, accesorios y gestos.
 * [chico] quita lo que no se alcanza a ver en la burbuja del mapa.
 */
@Composable
fun EvOrbe(
    estado: EstadoEv, animo: AnimoEv?, tema: TemaEv, nivel: Float, tam: Dp,
    modifier: Modifier = Modifier, chico: Boolean = false, tocable: Boolean = false
) {
    val t = rememberInfiniteTransition(label = "orbe")
    val fase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "fase")
    val voz by animateFloatAsState(if (estado == EstadoEv.ESCUCHA) nivel else 0f, tween(120), label = "voz")

    var gesto by remember { mutableStateOf(Gesto.NADA) }
    var cariño by remember { mutableStateOf(false) }
    val avance = remember { Animatable(0f) }
    val ambito = rememberCoroutineScope()
    suspend fun hacer(g: Gesto) {
        gesto = g
        avance.snapTo(0f)
        avance.animateTo(1f, tween(if (g == Gesto.GIRO) 900 else 700, easing = FastOutSlowInEasing))
        gesto = Gesto.NADA
    }
    // En reposo, de vez en cuando se mueve por su cuenta.
    LaunchedEffect(estado) {
        while (estado == EstadoEv.REPOSO) {
            delay(Random.nextLong(7000, 14000))
            hacer(Gesto.values().drop(1).random())
        }
    }
    LaunchedEffect(animo) {
        when (animo) {
            AnimoEv.FELIZ -> hacer(Gesto.SALTO)
            AnimoEv.SORPRENDIDO -> hacer(Gesto.APLASTE)
            AnimoEv.TRISTE -> hacer(Gesto.MENEO)
            null -> {}
        }
    }

    Box(
        modifier.size(tam).then(if (tocable) Modifier.clickable(interactionSource = null, indication = null) {
            ambito.launch { cariño = true; hacer(listOf(Gesto.SALTO, Gesto.GIRO, Gesto.MENEO).random()); delay(600); cariño = false }
        } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val r = size.minDimension * 0.34f
            val dos = (2 * PI).toFloat()
            val brillo = when (estado) { EstadoEv.ESCUCHA -> 0.55f + voz * 0.4f; EstadoEv.RESPONDE -> 0.5f + 0.2f * sin(fase * dos * 6); else -> 0.38f + 0.08f * sin(fase * dos) }
            drawCircle(Brush.radialGradient(listOf(VIOLETA.copy(alpha = brillo), Color.Transparent), c, r * 1.5f), r * 1.5f, c)

            // Llamas de plasma que suben y se mecen.
            for (i in -1..1) {
                val meneo = sin(fase * dos * (if (i == 0) 2 else 3) + i * 2f)
                val x = c.x + i * r * 0.48f
                val alto = r * (if (i == 0) 0.62f else 0.38f) * (1f + 0.14f * meneo + voz * 0.4f)
                val base = c.y - r * (if (i == 0) 0.82f else 0.68f)
                val llama = Path().apply {
                    moveTo(x - r * 0.3f, base)
                    cubicTo(x - r * 0.36f, base - alto * 0.55f, x + meneo * r * 0.25f, base - alto * 0.5f, x + meneo * r * 0.2f, base - alto)
                    cubicTo(x + r * 0.08f, base - alto * 0.55f, x + r * 0.38f, base - alto * 0.4f, x + r * 0.3f, base)
                    close()
                }
                drawPath(llama, Brush.verticalGradient(listOf(Color.Transparent, LILA.copy(alpha = 0.55f), AZUL.copy(alpha = 0.25f)), base - alto, base))
            }

            // La esfera de vidrio.
            drawCircle(Brush.radialGradient(listOf(Color.Transparent, VIOLETA.copy(alpha = 0.10f), AZUL.copy(alpha = 0.34f)), c, r), r, c)
            drawCircle(Brush.sweepGradient(listOf(LILA, AZUL.copy(alpha = 0.15f), VIOLETA, Color.White.copy(alpha = 0.8f), LILA), c), r, c, style = Stroke(r * 0.028f))
            drawArc(Color.White.copy(alpha = 0.55f), 200f, 55f, false, Offset(c.x - r * 0.82f, c.y - r * 0.82f), Size(r * 1.64f, r * 1.64f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))

            // Ondas al escuchar, crecen con tu voz.
            if (estado == EstadoEv.ESCUCHA) for (k in 0..2) {
                val p = (fase * 3 + k / 3f) % 1f
                drawCircle(LILA.copy(alpha = (1f - p) * (0.25f + voz * 0.6f)), r * (1.02f + p * (0.25f + voz * 0.25f)), c, style = Stroke(r * 0.03f))
            }
            // Barras alrededor cuando contesta.
            if (estado == EstadoEv.RESPONDE && !chico) for (k in 0 until 40) {
                val a = k / 40f * dos
                val largo = r * (0.05f + 0.16f * (0.5f + 0.5f * sin(fase * dos * 8 + k * 1.7f)) * (0.6f + 0.4f * sin(fase * dos * 3 + k * 0.6f)))
                val d = Offset(cos(a), sin(a))
                drawLine(LILA.copy(alpha = 0.75f), c + d * (r * 1.1f), c + d * (r * 1.1f + largo), r * 0.035f, StrokeCap.Round)
            }
            // Chispas en órbita; al pensar se aceleran.
            val n = if (chico) 4 else 11
            val giro = if (estado == EstadoEv.PIENSA) 5 else 1
            for (k in 0 until n) {
                val a = (fase * giro + k / n.toFloat()) * dos
                val rr = r * (1.14f + 0.16f * sin(k * 2.3f + fase * dos * 2))
                drawCircle(if (k % 3 == 0) AZUL else LILA, r * (0.018f + 0.016f * (k % 3)), c + Offset(cos(a) * rr, sin(a) * rr * (if (estado == EstadoEv.PIENSA) 0.42f else 0.86f)))
            }
            if (animo == AnimoEv.TRISTE) for (k in 0..5) {
                val p = (fase * 4 + k * 0.37f) % 1f
                val x = c.x + (k - 2.5f) * r * 0.34f
                drawLine(AZUL.copy(alpha = 1f - p), Offset(x, c.y + r * (0.2f + p)), Offset(x, c.y + r * (0.34f + p)), r * 0.04f, StrokeCap.Round)
            }
            if (tema == TemaEv.RUTA && !chico) for (k in 0..6) {
                val p = (fase * 3 + k / 7f) % 1f
                drawRoundRect(Color(0xFFB6FF2E).copy(alpha = sin(p * PI).toFloat()), Offset(c.x - r * 1.2f + p * r * 2.4f, c.y + r * 1.2f), Size(r * 0.16f, r * 0.05f), CornerRadius(r * 0.03f))
            }
        }

        val p = avance.value
        val onda = sin(p * PI).toFloat()
        Gatito(estado, animo, !chico, tam * 0.6f, Modifier.graphicsLayer {
            when (gesto) {
                Gesto.SALTO -> { translationY = -onda * size.height * 0.22f; scaleX = 1f - onda * 0.08f; scaleY = 1f + onda * 0.1f }
                Gesto.GIRO -> rotationY = p * 360f
                Gesto.MENEO -> rotationZ = sin(p * PI * 4).toFloat() * 14f * (1f - p)
                Gesto.APLASTE -> { scaleX = 1f + onda * 0.22f; scaleY = 1f - onda * 0.2f }
                Gesto.ASOMO -> { translationX = sin(p * PI * 2).toFloat() * size.width * 0.14f; rotationZ = sin(p * PI * 2).toFloat() * 8f }
                Gesto.NADA -> {}
            }
        })

        // Lo que flota a su alrededor según el momento.
        val adorno = when {
            cariño -> Icons.Outlined.Favorite
            tema == TemaEv.MUSICA -> Icons.Outlined.MusicNote
            animo == AnimoEv.FELIZ -> Icons.Outlined.AutoAwesome
            animo == AnimoEv.SORPRENDIDO -> Icons.Outlined.PriorityHigh
            else -> null
        }
        if (adorno != null) for (k in 0..2) {
            val q = (fase * 3 + k / 3f) % 1f
            Icon(adorno, null, tint = (if (cariño) Color(0xFFFF8AD0) else LILA).copy(alpha = 1f - q),
                modifier = Modifier.size(tam * 0.12f).offset(x = tam * ((k - 1) * 0.3f), y = tam * (0.05f - q * 0.42f)))
        }
        val accesorio = when (tema) {
            TemaEv.GASOLINA -> Icons.Outlined.LocalGasStation
            TemaEv.COMIDA -> Icons.Outlined.Restaurant
            TemaEv.RUTA -> Icons.Outlined.Route
            TemaEv.BLOQUEO -> Icons.Outlined.Block
            TemaEv.MUSICA -> Icons.Outlined.Headphones
            TemaEv.PELIGRO -> Icons.Outlined.Warning
            TemaEv.AJUSTES -> Icons.Outlined.Tune
            TemaEv.RODADA -> Icons.Outlined.Groups
            TemaEv.NINGUNO -> null
        }
        if (accesorio != null) Box(
            Modifier.offset(x = tam * 0.26f, y = tam * 0.22f + (sin(fase * 2 * PI * 3) * 4).toFloat().dp)
                .size(tam * 0.26f).background(Color(0xE63A2374), CircleShape).border(1.dp, LILA, CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(accesorio, null, tint = Color.White, modifier = Modifier.size(tam * 0.15f)) }
    }
}
