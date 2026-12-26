package com.rutamoto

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

/** Cara de vidrio con brillo arriba; encendida usa el degradado de la paleta y proyecta luz. */
@Composable
private fun Modifier.cristal(activo: Boolean, radio: Int, toque: MutableInteractionSource): Modifier {
    val pal = LocalPal.current
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.93f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "pulsado")
    val elevacion by animateDpAsState(if (presionado) 1.dp else if (activo) 14.dp else 5.dp, tween(150), label = "sombra")
    val forma = RoundedCornerShape(radio.dp)
    val cara = if (activo) pal.degradado() else Brush.verticalGradient(listOf(pal.panel.copy(alpha = 0.95f), pal.vidrio))
    val brillo = Brush.verticalGradient(0f to Color.White.copy(alpha = if (activo) 0.28f else 0.10f), 0.5f to Color.Transparent)
    val borde = if (activo) pal.brillo() else Brush.verticalGradient(listOf(pal.texto.copy(alpha = 0.22f), pal.texto.copy(alpha = 0.04f)))
    return this
        .graphicsLayer { scaleX = escala; scaleY = escala }
        .shadow(elevacion, forma, ambientColor = pal.primario, spotColor = if (activo) pal.acento else Color.Black)
        .clip(forma)
        .background(cara)
        .background(brillo)
        .border(1.dp, borde, forma)
}

@Composable
fun Chip(texto: String, activo: Boolean, icono: ImageVector? = null, onClick: () -> Unit) {
    val pal = LocalPal.current
    val toque = remember { MutableInteractionSource() }
    val vibra = LocalHapticFeedback.current
    Box(
        Modifier
            .padding(vertical = 3.dp)
            .height(46.dp)
            .cristal(activo, 23, toque)
            .clickable(interactionSource = toque, indication = null) {
                vibra.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icono != null) Icon(icono, contentDescription = null, tint = if (activo) pal.sobre else pal.acento, modifier = Modifier.size(20.dp))
            T(texto, 15, true, if (activo) pal.sobre else pal.texto)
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
            .cristal(activo, 22, toque)
            .clickable(interactionSource = toque, indication = null) {
                vibra.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, contentDescription = null, tint = if (activo) pal.sobre else pal.acento, modifier = Modifier.size(34.dp))
        T(texto, 13, true, if (activo) pal.sobre else pal.texto, maxLines = 1)
    }
}

/** Selector de una sola opción, con la marca que se desliza. */
@Composable
fun <V> Selector(opciones: List<Pair<String, V>>, elegido: V, onElegir: (V) -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(18.dp)
    val indice = opciones.indexOfFirst { it.second == elegido }
    BoxWithConstraints(Modifier.fillMaxWidth().clip(forma).background(pal.bg.copy(alpha = 0.65f)).padding(4.dp)) {
        val ancho = maxWidth / opciones.size
        val x by animateDpAsState(ancho * indice.coerceAtLeast(0), spring(dampingRatio = 0.75f, stiffness = 350f), label = "marca")
        if (indice >= 0) Box(Modifier.offset(x = x).width(ancho).height(46.dp).clip(RoundedCornerShape(14.dp)).background(pal.degradado()))
        Row(Modifier.fillMaxWidth()) {
            opciones.forEachIndexed { i, (nombre, valor) ->
                val color by animateColorAsState(if (i == indice) pal.sobre else pal.texto.copy(alpha = 0.7f), label = "color")
                Box(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).clickable { onElegir(valor) },
                    contentAlignment = Alignment.Center
                ) { T(nombre, 15, true, color, maxLines = 1) }
            }
        }
    }
}
