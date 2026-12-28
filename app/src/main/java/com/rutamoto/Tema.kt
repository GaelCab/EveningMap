package com.rutamoto

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class Pal(
    val bg: Color,
    val vidrio: Color,
    val panel: Color,
    val chip: Color,
    /** Lima: solo para lo principal (Seguir, IR, Play y la ruta). */
    val primario: Color,
    /** Neutro claro para íconos y títulos. */
    val acento: Color,
    /** Texto e íconos encima del color principal. */
    val sobre: Color,
    val texto: Color,
    val ruta: Color,
    val ruta2: Color,
    val oscuro: Boolean,
    val luz: Color = Color(0xFF60A5FA),
    /** Borde sutil para separar del mapa. */
    val linea: Color,
    /** Azul eléctrico, solo en detalles: GPS activo, filtros, progreso y enfoque. */
    val secundario: Color,
    /** Texto secundario e íconos inactivos. */
    val tenue: Color,
    /** Ámbar para peligros y avisos. */
    val alerta: Color,
    /** Morado sutil para halos y detalles secundarios. */
    val morado: Color = Color(0xFF8B7CF6)
)

val Letra = FontFamily(
    Font(R.font.fira_regular, FontWeight.Normal),
    Font(R.font.fira_medium, FontWeight.Medium),
    Font(R.font.fira_semibold, FontWeight.SemiBold),
    Font(R.font.fira_bold, FontWeight.Bold)
)

/** Para números y títulos grandes: condensada y muy pesada. */
val Display = FontFamily(Font(R.font.anton, FontWeight.Normal))

/** Modo oscuro (el principal): azul noche, mate y sin degradados. */
val PalOscura = Pal(
    bg = Color(0xFF0B0F17),
    vidrio = Color(0xFF131A26),
    panel = Color(0xFF131A26),
    chip = Color(0xFF1A2333),
    primario = Color(0xFFB4F000),
    acento = Color(0xFFE2E8F0),
    sobre = Color(0xFF0B0F17),
    texto = Color(0xFFF8FAFC),
    ruta = Color(0xFFB4F000),
    ruta2 = Color(0xFF475569),
    oscuro = true,
    linea = Color(0x12FFFFFF),
    secundario = Color(0xFF00A3FF),
    tenue = Color(0xFF94A3B8),
    alerta = Color(0xFFFFB020)
)

/** Modo claro: blanco y pizarra, con la misma jerarquía. */
val PalClara = Pal(
    bg = Color(0xFFF1F5F9),
    vidrio = Color(0xFFFFFFFF),
    panel = Color(0xFFFFFFFF),
    chip = Color(0xFFE2E8F0),
    primario = Color(0xFFB4F000),
    acento = Color(0xFF1E293B),
    sobre = Color(0xFF0B0F17),
    texto = Color(0xFF0B0F17),
    ruta = Color(0xFFB4F000),
    ruta2 = Color(0xFF94A3B8),
    oscuro = false,
    linea = Color(0x1A0B0F17),
    secundario = Color(0xFF0077C2),
    tenue = Color(0xFF475569),
    alerta = Color(0xFFB86E00)
)

/** Relleno de los botones principales: luz arriba, lima pleno abajo. */
fun Pal.degradado(): Brush = Brush.verticalGradient(
    listOf(Color(0xFFD8FF6B), primario, Color(0xFF9BD400))
)

/** Bisel: luz superior de 1px que se apaga hacia abajo con un toque morado. */
fun Pal.brillo(): Brush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = if (oscuro) 0.14f else 0.65f), linea, morado.copy(alpha = 0.10f))
)

/** Superficie con volumen: sombra multicapa, degradado direccional y bisel. */
fun Modifier.superficie(pal: Pal, forma: Shape, fondo: Color? = null, borde: Color? = null, elevacion: Dp = 14.dp): Modifier =
    this
        .shadow(elevacion * 2, forma, ambientColor = Color.Black.copy(alpha = 0.55f), spotColor = Color.Black.copy(alpha = 0.55f))
        .shadow(elevacion, forma, ambientColor = pal.morado.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.45f))
        .clip(forma)
        .background(
            if (fondo != null) Brush.verticalGradient(listOf(fondo, fondo))
            else Brush.verticalGradient(listOf(pal.chip, pal.panel, pal.panel))
        )
        .border(1.dp, borde?.let { SolidColor(it) } ?: pal.brillo(), forma)

/** Sombra ambiental de color para piezas principales (Seguir, IR, Play). */
fun Modifier.halo(color: Color, forma: Shape, elevacion: Dp = 16.dp): Modifier =
    this.shadow(elevacion, forma, ambientColor = color.copy(alpha = 0.45f), spotColor = color.copy(alpha = 0.55f))

val LocalPal = staticCompositionLocalOf { PalOscura }

/** Oscuro de 7 pm a 7 am. */
fun esNoche(hora: Int): Boolean = hora >= 19 || hora < 7

fun paleta(tema: String, hora: Int): Pal = when (tema) {
    "claro" -> PalClara
    "oscuro" -> PalOscura
    else -> if (esNoche(hora)) PalOscura else PalClara
}

@Composable
fun RutaTheme(pal: Pal, contenido: @Composable () -> Unit) {
    val esquema = if (pal.oscuro) {
        darkColorScheme(
            primary = pal.secundario,
            onPrimary = Color.White,
            secondary = pal.acento,
            onSecondary = pal.bg,
            background = pal.bg,
            onBackground = pal.texto,
            surface = pal.panel,
            onSurface = pal.texto,
            surfaceVariant = pal.chip,
            onSurfaceVariant = pal.texto,
            outline = pal.ruta2
        )
    } else {
        lightColorScheme(
            primary = pal.secundario,
            onPrimary = Color.White,
            secondary = pal.acento,
            onSecondary = pal.bg,
            background = pal.bg,
            onBackground = pal.texto,
            surface = pal.panel,
            onSurface = pal.texto,
            surfaceVariant = pal.chip,
            onSurfaceVariant = pal.texto,
            outline = pal.ruta2
        )
    }
    // Al cambiar entre día y noche los colores se funden en vez de saltar.
    val suave = pal.copy(
        bg = fundido(pal.bg), vidrio = fundido(pal.vidrio), panel = fundido(pal.panel), chip = fundido(pal.chip),
        primario = fundido(pal.primario), acento = fundido(pal.acento), sobre = fundido(pal.sobre), texto = fundido(pal.texto)
    )
    CompositionLocalProvider(LocalPal provides suave) {
        MaterialTheme(colorScheme = esquema, content = contenido)
    }
}

@Composable
private fun fundido(color: Color): Color = animateColorAsState(color, tween(600), label = "tema").value
