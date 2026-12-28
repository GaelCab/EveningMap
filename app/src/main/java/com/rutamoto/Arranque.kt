package com.rutamoto

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Puntos del logo, como fracción de su lienzo, sobre los que giran o crecen las piezas.
private val CENTRO_CABEZA = TransformOrigin(0.531f, 0.532f)
private val CENTRO_OJOS = TransformOrigin(0.531f, 0.599f)
private val BASE_OREJA_DER = TransformOrigin(0.751f, 0.346f)

/**
 * Animación al abrir (unos 2 segundos; un toque la salta): entra el cuadro morado, aparece la
 * cabeza, brotan las orejas, salen los colmillos, abre los ojos, parpadea y mueve una oreja.
 */
@Composable
fun Bienvenida() {
    var visible by rememberSaveable { mutableStateOf(true) }
    if (!visible) return
    val cuadro = remember { Animatable(0f) }
    val cabeza = remember { Animatable(0f) }
    val orejas = remember { Animatable(0f) }
    val colmillos = remember { Animatable(0f) }
    val ojos = remember { Animatable(0f) }
    val gesto = remember { Animatable(0f) }
    val nombre = remember { Animatable(0f) }
    val salida = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { cuadro.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 240f)) }
        delay(170)
        launch { cabeza.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 280f)) }
        delay(180)
        launch { orejas.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 320f)) }
        delay(220)
        launch { colmillos.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 380f)) }
        launch { nombre.animateTo(1f, tween(380)) }
        delay(80)
        ojos.animateTo(1f, tween(170))
        delay(250)
        ojos.animateTo(0.08f, tween(75))
        ojos.animateTo(1f, tween(110))
        gesto.animateTo(1f, tween(90))
        launch { gesto.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 500f)) }
        delay(330)
        salida.animateTo(1f, tween(320))
        visible = false
    }
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - salida.value }
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { visible = false },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(220.dp).graphicsLayer {
                val e = 0.55f + 0.45f * cuadro.value + 0.12f * salida.value
                scaleX = e
                scaleY = e
                alpha = cuadro.value.coerceIn(0f, 1f)
            }
        ) {
            Capa(R.drawable.logo_fondo) {}
            // Las orejas y los colmillos van detrás de la cabeza para que salgan desde ella.
            Capa(R.drawable.logo_oreja_izq) { brotar(orejas.value) }
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    transformOrigin = BASE_OREJA_DER
                    rotationZ = 11f * gesto.value
                }
            ) { Capa(R.drawable.logo_oreja_der) { brotar(orejas.value) } }
            Capa(R.drawable.logo_colmillos) {
                translationY = -(1f - colmillos.value) * 22.dp.toPx()
                alpha = if (colmillos.value > 0.01f) 1f else 0f
            }
            Capa(R.drawable.logo_cabeza) {
                val v = cabeza.value
                transformOrigin = CENTRO_CABEZA
                scaleX = 0.35f + 0.65f * v
                scaleY = 0.35f + 0.65f * v
                alpha = v.coerceIn(0f, 1f)
            }
            Capa(R.drawable.logo_ojos) {
                transformOrigin = CENTRO_OJOS
                scaleY = ojos.value
                alpha = if (ojos.value > 0.01f) 1f else 0f
            }
        }
        Spacer(Modifier.height(20.dp))
        D(
            "Evening Map", 34, Color.White,
            Modifier.graphicsLayer {
                alpha = nombre.value
                translationY = (1f - nombre.value) * 18.dp.toPx()
            }
        )
    }
}

/** La oreja sale desde el centro de la cabeza, con un pequeño rebote. */
private fun GraphicsLayerScope.brotar(v: Float) {
    transformOrigin = CENTRO_CABEZA
    scaleX = 0.35f + 0.65f * v
    scaleY = 0.35f + 0.65f * v
    alpha = if (v > 0.01f) 1f else 0f
}

@Composable
private fun Capa(imagen: Int, efecto: GraphicsLayerScope.() -> Unit) {
    Image(painterResource(imagen), null, Modifier.fillMaxSize().graphicsLayer(efecto))
}
