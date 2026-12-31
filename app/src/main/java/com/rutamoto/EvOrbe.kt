package com.rutamoto

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** De qué está hablando Ev, para que saque el accesorio que toca. */
enum class TemaEv { NINGUNO, GASOLINA, COMIDA, RUTA, BLOQUEO, MUSICA, PELIGRO, AJUSTES, RODADA }

private enum class Gesto { NADA, SALTO, GIRO, MENEO, APLASTE, ASOMO }

/**
 * El gatito suelto sobre el mapa. Todo el movimiento es del propio gato: respira, salta, gira,
 * ladea la cabeza y crece con tu voz; debajo lleva su sombra para que se note que flota.
 */
@Composable
fun EvOrbe(
    estado: EstadoEv, animo: AnimoEv?, tema: TemaEv, nivel: Float, tam: Dp,
    modifier: Modifier = Modifier, chico: Boolean = false, tocable: Boolean = false
) {
    val t = rememberInfiniteTransition(label = "ev")
    val fase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "fase")
    val voz by animateFloatAsState(if (estado == EstadoEv.ESCUCHA) nivel else 0f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "voz")
    var gesto by remember { mutableStateOf(Gesto.NADA) }
    val avance = remember { Animatable(0f) }
    val ambito = rememberCoroutineScope()
    suspend fun hacer(g: Gesto) {
        gesto = g
        avance.snapTo(0f)
        avance.animateTo(1f, tween(if (g == Gesto.GIRO) 900 else 700, easing = FastOutSlowInEasing))
        gesto = Gesto.NADA
    }
    LaunchedEffect(estado) {
        while (estado == EstadoEv.REPOSO) {
            delay(Random.nextLong(6000, 12000))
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
            ambito.launch { hacer(listOf(Gesto.SALTO, Gesto.GIRO, Gesto.MENEO).random()) }
        } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val p = avance.value
        val onda = sin(p * PI).toFloat()
        val respira = sin(fase * 2 * PI).toFloat()
        // Sombra en el suelo: se encoge cuando Ev sube.
        Canvas(Modifier.fillMaxSize()) {
            val alto = if (gesto == Gesto.SALTO) onda else 0f
            val ancho = size.width * (0.44f - 0.05f * respira - 0.16f * alto)
            drawOval(
                Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.40f - 0.2f * alto), Color.Transparent), Offset(center.x, size.height * 0.9f), ancho / 2),
                Offset(center.x - ancho / 2, size.height * 0.86f), Size(ancho, size.height * 0.08f)
            )
        }
        Gatito(estado, animo, !chico, tam * 0.84f, Modifier.graphicsLayer {
            var sx = 1f + voz * 0.12f
            var sy = 1f + voz * 0.12f
            var giro = 0f
            var dx = 0f
            var dy = -respira * size.height * 0.025f
            // Pensando ladea la cabeza; contestando, cabecea al hablar.
            if (estado == EstadoEv.PIENSA) giro = sin(fase * 4 * PI).toFloat() * 9f
            if (estado == EstadoEv.RESPONDE) {
                val habla = sin(fase * 22 * PI).toFloat() * (0.6f + 0.4f * sin(fase * 6 * PI).toFloat())
                sx -= habla * 0.025f
                sy += habla * 0.05f
            }
            when (gesto) {
                Gesto.SALTO -> { dy -= onda * size.height * 0.2f; sx -= onda * 0.08f; sy += onda * 0.1f }
                Gesto.GIRO -> rotationY = p * 360f
                Gesto.MENEO -> giro += sin(p * PI * 4).toFloat() * 14f * (1f - p)
                Gesto.APLASTE -> { sx += onda * 0.2f; sy -= onda * 0.18f }
                Gesto.ASOMO -> { dx = sin(p * PI * 2).toFloat() * size.width * 0.12f; giro += sin(p * PI * 2).toFloat() * 8f }
                Gesto.NADA -> {}
            }
            scaleX = sx
            scaleY = sy
            rotationZ = giro
            translationX = dx
            translationY = dy
        })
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
            Modifier.offset(x = tam * 0.3f, y = tam * 0.18f - (respira * 4).dp).size(tam * 0.24f).background(Color(0xFF5B35A8), CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(accesorio, null, tint = Color.White, modifier = Modifier.size(tam * 0.15f)) }
    }
}
