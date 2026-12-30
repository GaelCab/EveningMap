package com.rutamoto

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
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

/** Desvanece el borde derecho de una fila que se desliza, para que nada se vea cortado de golpe. */
fun Modifier.desvanecer(estado: ScrollState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    if (estado.value < estado.maxValue) {
        val ancho = 44.dp.toPx()
        drawRect(
            Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - ancho, endX = size.width),
            topLeft = Offset(size.width - ancho, 0f),
            size = Size(ancho, size.height),
            blendMode = BlendMode.DstIn
        )
    }
}
