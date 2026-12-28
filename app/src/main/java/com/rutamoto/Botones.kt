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

/** Cara plana con contorno de calcomanía; encendida va en color sólido. */
@Composable
private fun Modifier.cristal(activo: Boolean, radio: Int, toque: MutableInteractionSource, morado: Boolean = false): Modifier {
    val pal = LocalPal.current
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.93f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "pulsado")
    val cara = if (!activo) pal.chip else if (morado) pal.secundario else pal.primario
    val forma = RoundedCornerShape(radio.dp)
    val sombra = if (activo) cara else Color.Black
    return this
        .graphicsLayer { scaleX = escala; scaleY = escala }
        .sombraViva(if (activo) 14.dp else 8.dp, forma, sombra)
        .clip(forma)
        .background(if (activo && !morado) pal.degradado() else Brush.verticalGradient(listOf(cara, cara.copy(alpha = 0.82f))))
        .border(1.5.dp, if (activo) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.75f), Color.Black)) else pal.brillo(), forma)
}

@Composable
fun Chip(texto: String, activo: Boolean, icono: ImageVector? = null, morado: Boolean = false, onClick: () -> Unit) {
    val pal = LocalPal.current
    val toque = remember { MutableInteractionSource() }
    val vibra = LocalHapticFeedback.current
    Box(
        Modifier
            .padding(vertical = 3.dp)
            .height(46.dp)
            .cristal(activo, 23, toque, morado)
            .clickable(interactionSource = toque, indication = null) {
                vibra.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        val tinta = if (!activo) pal.texto else if (morado) Color.White else pal.sobre
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icono != null) Icon(icono, contentDescription = null, tint = if (activo) pal.sobre else pal.acento, modifier = Modifier.size(20.dp))
            T(texto, 15, true, tinta)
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
        if (indice >= 0) Box(Modifier.offset(x = x).width(ancho).height(46.dp).sombraViva(10.dp, RoundedCornerShape(14.dp), pal.primario).clip(RoundedCornerShape(14.dp)).background(pal.degradado()))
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
