package com.rutamoto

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
