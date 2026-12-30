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
    Box(
        modifier
            .entrada()
            .fillMaxWidth()
            .sombra(28.dp, fuerza = pal.fuerzaSombra)
            .funda(pal, 24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pal.fondoTarjeta())
            .border(1.dp, pal.canto(), RoundedCornerShape(24.dp))
    ) {
        FondoPortada(m.portada, Modifier.matchParentSize())
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PortadaAnimada(m.portada, 54.dp)
                DatosCancion(vm, ui, onAcceso, m, Modifier.weight(1f))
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
}

/** En horizontal: cápsula baja, acoplada al borde de abajo para no tapar la ruta. */
@Composable
fun CapsulaMusica(vm: AppVM, ui: Ui, onAcceso: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val m by MediaBridge.estado.collectAsState()
    Box(
        modifier
            .entrada()
            .sombra(34.dp, fuerza = pal.fuerzaSombra)
            .funda(pal, 30.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(pal.fondoTarjeta())
            .border(1.dp, pal.canto(), RoundedCornerShape(30.dp))
    ) {
        FondoPortada(m.portada, Modifier.matchParentSize())
        Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PortadaAnimada(m.portada, 46.dp)
                DatosCancion(vm, ui, onAcceso, m, Modifier.weight(1f))
                Redondo(Icons.Outlined.SkipPrevious, "Anterior", 42.dp, false) { MediaBridge.anterior() }
                Redondo(if (m.sonando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Reproducir o pausar", 50.dp, true) { MediaBridge.playPausa() }
                Redondo(Icons.Outlined.SkipNext, "Siguiente", 42.dp, false) { MediaBridge.siguiente() }
                Redondo(Icons.Outlined.KeyboardArrowDown, "Minimizar música", 40.dp, false) { vm.setMusicaChica(true) }
                Redondo(Icons.Outlined.Close, "Cerrar música", 40.dp, false) { vm.setMiniMusica(false) }
            }
            Box(Modifier.padding(horizontal = 14.dp)) { BarraCancion(m) }
        }
    }
}

/** Título y artista; al tocarlos se abre el reproductor o se pide el permiso. */
@Composable
private fun DatosCancion(vm: AppVM, ui: Ui, onAcceso: () -> Unit, m: Musica, modifier: Modifier) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val app = if (ui.musicaApp.isNotBlank()) remember(ui.musicaApp) { nombreApp(ctx, ui.musicaApp) } else "Tu música"
    Column(modifier.clickable { if (m.acceso) vm.panel(Panel.Musica) else onAcceso() }) {
        T(if (m.titulo.isNotBlank()) m.titulo else app, 16, true, maxLines = 1)
        T(if (!m.acceso) "Activar portada" else if (m.hay) m.artista else "Sin reproducir", 13, false, pal.tenue, maxLines = 1)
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
            .then(
                if (principal) Modifier
                    .sombra(tam / 2, difusa = 12.dp, baja = 4.dp, fuerza = pal.fuerzaSombra * 0.7f)
                    .relieve(pal.primario, CircleShape, true, luz = 0.25f, bisel = 0.7f)
                else Modifier.vidrio(pal, CircleShape)
            )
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
        Box(Modifier.size(tam).clip(RoundedCornerShape(16.dp)).background(pal.chip), contentAlignment = Alignment.Center) {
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
    Box(Modifier.fillMaxWidth().clip(CircleShape).background(pal.bg)) {
    FondoPortada(m.portada, Modifier.matchParentSize())
    Row(
        Modifier.fillMaxWidth().padding(4.dp),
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
}
