package com.rutamoto

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Ventana flotante de música: se arrastra, se hace burbuja o se oculta. */
@Composable
fun VentanaMusica(vm: AppVM, ui: Ui, visible: Boolean, onAcceso: () -> Unit) {
    val horizontal = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // En horizontal o con una ruta en pantalla empieza como burbuja para no tapar.
    var elegida by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val chica = elegida ?: (horizontal || ui.destino != null)
    var x by rememberSaveable { mutableFloatStateOf(0f) }
    var y by rememberSaveable { mutableFloatStateOf(0f) }
    var medida by remember { mutableStateOf(IntSize.Zero) }
    val abajo = if (horizontal) 96.dp else 200.dp

    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp)) {
        val d = LocalDensity.current
        val libre = (constraints.maxWidth - medida.width).coerceAtLeast(0).toFloat()
        // En horizontal nace a la derecha, junto a los botones.
        val minX = if (horizontal) -libre else 0f
        val maxX = if (horizontal) 0f else libre
        val base = with(d) { abajo.toPx() }
        val arriba = -(constraints.maxHeight - medida.height - base).coerceAtLeast(0f)
        Box(
            Modifier
                .align(if (horizontal) Alignment.BottomEnd else Alignment.BottomStart)
                .padding(bottom = abajo, end = if (horizontal) 84.dp else 0.dp)
                .offset { IntOffset(x.coerceIn(minX, maxX).roundToInt(), y.coerceIn(arriba, base).roundToInt()) }
                .onSizeChanged { medida = it }
                .pointerInput(minX, maxX, arriba, base) {
                    detectDragGestures { cambio, paso ->
                        cambio.consume()
                        x = (x + paso.x).coerceIn(minX, maxX)
                        y = (y + paso.y).coerceIn(arriba, base)
                    }
                }
        ) {
            AnimatedVisibility(
                visible,
                enter = scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), initialScale = 0.5f) + fadeIn(),
                exit = scaleOut(tween(200), targetScale = 0.5f) + fadeOut(tween(200))
            ) {
                AnimatedContent(
                    chica,
                    transitionSpec = { (scaleIn(initialScale = 0.7f) + fadeIn(tween(250))) togetherWith (scaleOut(targetScale = 0.7f) + fadeOut(tween(150))) },
                    label = "tamanoVentana"
                ) { burbuja ->
                    if (burbuja) Burbuja { elegida = false }
                    else Ventana(vm, ui, onAcceso) { elegida = true }
                }
            }
        }
    }
}

@Composable
private fun Burbuja(onAbrir: () -> Unit) {
    val pal = LocalPal.current
    val m by MediaBridge.estado.collectAsState()
    val giro = rememberInfiniteTransition(label = "disco")
    val angulo by giro.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "angulo")
    Box(
        Modifier
            .size(60.dp)
            .sombraViva(16.dp, CircleShape, pal.secundario)
            .clip(CircleShape)
            .background(pal.fondoCristal())
            .border(3.dp, pal.brillo(), CircleShape)
            .clickable(onClickLabel = "Abrir música", onClick = onAbrir),
        contentAlignment = Alignment.Center
    ) {
        val p = m.portada
        if (p != null) Image(p.asImageBitmap(), "Portada", Modifier.size(54.dp).rotate(if (m.sonando) angulo else 0f).clip(CircleShape), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.MusicNote, "Música", tint = pal.acento, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun Ventana(vm: AppVM, ui: Ui, onAcceso: () -> Unit, onReducir: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val m by MediaBridge.estado.collectAsState()
    val forma = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .width(236.dp)
            .sombraViva(22.dp, forma, if (pal.oscuro) pal.acento else Color.Black)
            .clip(forma)
            .background(pal.fondoCristal())
            .border(2.dp, pal.brillo(), forma)
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PortadaAnimada(m.portada, 44.dp)
                Column(Modifier.weight(1f).clickable { if (m.acceso) vm.panel(Panel.Musica) else onAcceso() }) {
                    val app = if (ui.musicaApp.isNotBlank()) remember(ui.musicaApp) { nombreApp(ctx, ui.musicaApp) } else "Tu música"
                    T(if (m.titulo.isNotBlank()) m.titulo else app, 13, true, maxLines = 1)
                    T(
                        if (!m.acceso) "Activar portada" else if (m.hay) m.artista else "Sin reproducir",
                        11, false, pal.texto.copy(alpha = 0.7f), maxLines = 1
                    )
                }
                Redondo(Icons.Rounded.KeyboardArrowDown, "Hacer burbuja", 30.dp, false, onReducir)
                Redondo(Icons.Rounded.Close, "Desactivar ventana", 30.dp, false) { vm.setMiniMusica(false) }
            }
            BarraCancion(m)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Redondo(Icons.Rounded.SkipPrevious, "Anterior", 44.dp, false) { MediaBridge.anterior() }
                Redondo(if (m.sonando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", 54.dp, true) { MediaBridge.playPausa() }
                Redondo(Icons.Rounded.SkipNext, "Siguiente", 44.dp, false) { MediaBridge.siguiente() }
                if (ui.musicaApp.isNotBlank()) Redondo(Icons.Rounded.OpenInNew, "Abrir app de música", 32.dp, false) { abrirApp(ctx, ui.musicaApp) }
            }
        }
    }
}

/** Botón redondo de reproductor; el principal lleva el degradado y luz. */
@Composable
fun Redondo(icono: ImageVector, desc: String, tam: Dp, principal: Boolean, onClick: () -> Unit) {
    val pal = LocalPal.current
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.85f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "redondo")
    Box(
        Modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .size(tam)
            .sombraViva(if (principal) 14.dp else 4.dp, CircleShape, if (principal) pal.primario else Color.Black)
            .clip(CircleShape)
            .background(if (principal) pal.degradado() else SolidColor(pal.texto.copy(alpha = 0.09f)))
            .clickable(interactionSource = toque, indication = null, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(icono, label = "icono") { Icon(it, contentDescription = desc, tint = if (principal) pal.sobre else pal.texto, modifier = Modifier.size(tam * 0.55f)) }
    }
}

/** La portada se desvanece hacia la siguiente al cambiar de canción. */
@Composable
fun PortadaAnimada(portada: Bitmap?, tam: Dp) {
    val pal = LocalPal.current
    Crossfade(portada, animationSpec = tween(500), label = "portada") { p ->
        Box(Modifier.size(tam).sombraViva(10.dp, RoundedCornerShape(16.dp), pal.secundario).clip(RoundedCornerShape(16.dp)).background(pal.chip), contentAlignment = Alignment.Center) {
            if (p != null) Image(p.asImageBitmap(), "Portada", Modifier.size(tam), contentScale = ContentScale.Crop)
            else Icon(Icons.Rounded.MusicNote, "Sin portada", tint = pal.acento, modifier = Modifier.size(tam / 2))
        }
    }
}

/** Avance de la canción, si la app de música lo informa. */
@Composable
fun BarraCancion(m: Musica) {
    if (m.duracion <= 0) return
    val pal = LocalPal.current
    var ahora by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(m.sonando, m.medidoEn) {
        do {
            ahora = SystemClock.elapsedRealtime()
            delay(1000)
        } while (m.sonando)
    }
    val extra = if (m.sonando && m.medidoEn > 0) ((ahora - m.medidoEn).coerceAtLeast(0) * m.velocidad).toLong() else 0L
    val avance = ((m.posicion + extra).toFloat() / m.duracion).coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(pal.chip)) {
        Box(Modifier.fillMaxWidth(avance).height(5.dp).background(pal.degradado()))
    }
}

/** Música en una sola fila, para ir dentro del panel de ruta sin tapar los números. */
@Composable
fun TiraMusica() {
    val pal = LocalPal.current
    val m by MediaBridge.estado.collectAsState()
    if (!m.hay) return
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(pal.chip).border(1.5.dp, pal.secundario, CircleShape).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PortadaAnimada(m.portada, 34.dp)
        T(m.titulo, 14, true, modifier = Modifier.weight(1f), maxLines = 1)
        Redondo(if (m.sonando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", 40.dp, true) { MediaBridge.playPausa() }
        Redondo(Icons.Rounded.SkipNext, "Siguiente", 40.dp, false) { MediaBridge.siguiente() }
    }
}
