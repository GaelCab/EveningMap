package com.rutamoto

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Como clickable, pero la pieza se hunde un poco al tocarla y regresa con rebote. */
@Composable
fun Modifier.pulsable(onClick: () -> Unit): Modifier {
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(
        if (presionado) 0.96f else 1f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "hundir"
    )
    return this
        .graphicsLayer { scaleX = escala; scaleY = escala }
        .clickable(interactionSource = toque, indication = LocalIndication.current, onClick = onClick)
}

/** Manchas de luz difusa, morada y lima, que dan vida a las superficies oscuras. */
@Composable
fun Modifier.luces(activas: Boolean): Modifier {
    val pal = LocalPal.current
    if (!activas) return this
    val fuerza = if (pal.oscuro) 1f else 0.45f
    return this.drawBehind {
        val radio = size.maxDimension * 0.6f
        listOf(
            pal.secundario.copy(alpha = 0.34f * fuerza) to Offset(size.width * 0.95f, 0f),
            pal.primario.copy(alpha = 0.14f * fuerza) to Offset(0f, size.height)
        ).forEach { (color, centro) ->
            drawRect(Brush.radialGradient(listOf(color, Color.Transparent), center = centro, radius = radio))
        }
        // Un filo de luz arriba, como reflejo.
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.07f * fuerza), 0.25f to Color.Transparent))
    }
}
