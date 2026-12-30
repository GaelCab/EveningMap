package com.rutamoto

import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

/** Cara de vidrio; encendida pasa a sólido. */
@Composable
private fun Modifier.cristal(activo: Boolean, radio: Int, toque: MutableInteractionSource): Modifier {
    val pal = LocalPal.current
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.95f else 1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f), label = "pulsado")
    val lleno by animateFloatAsState(if (activo) 1f else 0f, tween(220), label = "lleno")
    val forma = RoundedCornerShape(radio.dp)
    return this
        .graphicsLayer { scaleX = escala; scaleY = escala }
        .neon(pal, activo, radio.dp)
        .vidrio(pal, forma)
        .background(pal.solidoBrocha(), forma, alpha = lleno)
}

@Composable
fun Chip(texto: String, activo: Boolean, icono: ImageVector? = null, onClick: () -> Unit) {
    val pal = LocalPal.current
    val toque = remember { MutableInteractionSource() }
    val vibra = LocalHapticFeedback.current
    Box(
        Modifier
            .padding(vertical = 2.dp)
            .height(46.dp)
            .cristal(activo, 23, toque)
            .clickable(interactionSource = toque, indication = null) {
                vibra.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icono != null) Icon(icono, contentDescription = null, tint = if (activo) pal.sobreSolido else pal.secundario, modifier = Modifier.size(20.dp))
            T(texto, 15, true, if (activo) pal.sobreSolido else pal.texto)
        }
    }
}

/** Botón cuadrado con ícono grande y nombre. */
@Composable
fun Mosaico(texto: String, icono: ImageVector, activo: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val toque = remember { MutableInteractionSource() }
    val vibra = LocalHapticFeedback.current
    Column(
        modifier
            .height(92.dp)
            .cristal(activo, 26, toque)
            .clickable(interactionSource = toque, indication = null) {
                vibra.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.neon(pal, true, 22.dp).size(44.dp).background(pal.solidoBrocha(), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
            Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        T(texto, 13, true, if (activo) pal.sobreSolido else pal.texto, maxLines = 1)
    }
}

/** Selector de una sola opción, con la marca que se desliza. */
@Composable
fun <V> Selector(opciones: List<Pair<String, V>>, elegido: V, onElegir: (V) -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(28.dp)
    val indice = opciones.indexOfFirst { it.second == elegido }
    BoxWithConstraints(Modifier.fillMaxWidth().vidrio(pal, forma).padding(4.dp)) {
        val ancho = maxWidth / opciones.size
        val x by animateDpAsState(ancho * indice.coerceAtLeast(0), spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 280f), label = "marca")
        if (indice >= 0) Box(Modifier.offset(x = x).width(ancho).height(46.dp).neon(pal, true, 23.dp).clip(RoundedCornerShape(24.dp)).background(pal.solidoBrocha()))
        Row(Modifier.fillMaxWidth()) {
            opciones.forEachIndexed { i, (nombre, valor) ->
                val color by animateColorAsState(if (i == indice) pal.sobreSolido else pal.tenue, label = "color")
                Box(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(24.dp)).clickable { onElegir(valor) },
                    contentAlignment = Alignment.Center
                ) { T(nombre, 15, true, color, maxLines = 1) }
            }
        }
    }
}
