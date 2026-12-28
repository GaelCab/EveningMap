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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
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

/** "Tu música" en tarjeta compacta y a todo lo ancho, sobre el botón Seguir. */
@Composable
fun TarjetaMusica(vm: AppVM, ui: Ui, onAcceso: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val m by MediaBridge.estado.collectAsState()
    Tarjeta(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PortadaAnimada(m.portada, 52.dp)
            Column(Modifier.weight(1f).clickable { if (m.acceso) vm.panel(Panel.Musica) else onAcceso() }) {
                val app = if (ui.musicaApp.isNotBlank()) remember(ui.musicaApp) { nombreApp(ctx, ui.musicaApp) } else "Tu música"
                T(if (m.titulo.isNotBlank()) m.titulo else app, 16, true, maxLines = 1)
                T(if (!m.acceso) "Activar portada" else if (m.hay) m.artista else "Sin reproducir", 13, false, pal.tenue, maxLines = 1)
            }
            Redondo(Icons.Outlined.SkipPrevious, "Anterior", 48.dp, false) { MediaBridge.anterior() }
            Redondo(if (m.sonando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Reproducir o pausar", 56.dp, true) { MediaBridge.playPausa() }
            Redondo(Icons.Outlined.SkipNext, "Siguiente", 48.dp, false) { MediaBridge.siguiente() }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { BarraCancion(m) }
            if (ui.musicaApp.isNotBlank()) Redondo(Icons.Outlined.OpenInNew, "Abrir app de música", 44.dp, false) { abrirApp(ctx, ui.musicaApp) }
            Redondo(Icons.Outlined.KeyboardArrowDown, "Minimizar música", 44.dp, false) { vm.setMusicaChica(true) }
            Redondo(Icons.Outlined.Close, "Cerrar música", 44.dp, false) { vm.setMiniMusica(false) }
        }
    }
}

/** Botón redondo de reproductor; solo el principal va en lima. */
@Composable
fun Redondo(icono: ImageVector, desc: String, tam: Dp, principal: Boolean, onClick: () -> Unit) {
    val pal = LocalPal.current
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.9f else 1f, spring(Spring.DampingRatioNoBouncy), label = "redondo")
    Box(
        Modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .size(tam)
            .shadow(if (principal) 16.dp else 8.dp, CircleShape, ambientColor = (if (principal) pal.primario else androidx.compose.ui.graphics.Color.Black).copy(alpha = 0.5f), spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f))
            .clip(CircleShape)
            .background(if (principal) pal.degradado() else Brush.verticalGradient(listOf(pal.chip, pal.panel)))
            .border(if (principal) 2.dp else 1.dp, if (principal) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.4f) else pal.linea, CircleShape)
            .clickable(interactionSource = toque, indication = null, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(icono, label = "icono") { Icon(it, contentDescription = desc, tint = if (principal) pal.sobre else pal.acento, modifier = Modifier.size(tam * 0.55f)) }
    }
}

/** La portada se desvanece hacia la siguiente al cambiar de canción. */
@Composable
fun PortadaAnimada(portada: Bitmap?, tam: Dp) {
    val pal = LocalPal.current
    Crossfade(portada, animationSpec = tween(500), label = "portada") { p ->
        Box(Modifier.size(tam).shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = pal.morado.copy(alpha = 0.35f), spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f)).clip(RoundedCornerShape(16.dp)).background(pal.chip).border(1.dp, pal.brillo(), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            if (p != null) Image(p.asImageBitmap(), "Portada", Modifier.size(tam), contentScale = ContentScale.Crop)
            else Icon(Icons.Outlined.MusicNote, "Sin portada", tint = pal.tenue, modifier = Modifier.size(tam / 2))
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
        Box(Modifier.fillMaxWidth(avance).height(5.dp).background(pal.secundario))
    }
}

/** Música en una sola fila, para ir dentro del panel de ruta sin tapar los números. */
@Composable
fun TiraMusica(vm: AppVM) {
    val pal = LocalPal.current
    val m by MediaBridge.estado.collectAsState()
    if (!m.hay) return
    Row(
        Modifier.fillMaxWidth().shadow(8.dp, CircleShape, ambientColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f), spotColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)).clip(CircleShape).background(Brush.verticalGradient(listOf(pal.chip, pal.bg))).border(1.dp, pal.brillo(), CircleShape).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PortadaAnimada(m.portada, 40.dp)
        T(m.titulo, 14, true, modifier = Modifier.weight(1f), maxLines = 1)
        Redondo(if (m.sonando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Reproducir o pausar", 44.dp, false) { MediaBridge.playPausa() }
        Redondo(Icons.Outlined.SkipNext, "Siguiente", 44.dp, false) { MediaBridge.siguiente() }
        Redondo(Icons.Outlined.KeyboardArrowDown, "Minimizar música", 44.dp, false) { vm.setMusicaChica(true) }
    }
}

/** Música en cápsula compacta para horizontal: portada difuminada de fondo, sin tapar la ruta. */
@Composable
fun CapsulaMusica(vm: AppVM, ui: Ui, onAcceso: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val m by MediaBridge.estado.collectAsState()
    val forma = RoundedCornerShape(32.dp)
    Box(modifier.fillMaxWidth().superficie(pal, forma, elevacion = 12.dp)) {
        if (m.portada != null) {
            Image(m.portada!!.asImageBitmap(), null, Modifier.matchParentSize().blur(28.dp), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(pal.panel.copy(alpha = 0.82f)))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PortadaAnimada(m.portada, 48.dp)
            Column(Modifier.weight(1f).clickable { if (m.acceso) vm.panel(Panel.Musica) else onAcceso() }) {
                T(if (m.titulo.isNotBlank()) m.titulo else "Tu música", 15, true, maxLines = 1)
                T(if (m.hay) m.artista else "Sin reproducir", 12, false, pal.tenue, maxLines = 1)
            }
            Redondo(Icons.Outlined.SkipPrevious, "Anterior", 44.dp, false) { MediaBridge.anterior() }
            Redondo(if (m.sonando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Reproducir o pausar", 52.dp, true) { MediaBridge.playPausa() }
            Redondo(Icons.Outlined.SkipNext, "Siguiente", 44.dp, false) { MediaBridge.siguiente() }
            Redondo(Icons.Outlined.KeyboardArrowDown, "Minimizar música", 40.dp, false) { vm.setMusicaChica(true) }
        }
    }
}
