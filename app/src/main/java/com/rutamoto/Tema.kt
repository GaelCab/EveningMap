package com.rutamoto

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

data class Pal(
    val bg: Color,
    val vidrio: Color,
    val panel: Color,
    val chip: Color,
    /** Color de los botones principales. */
    val primario: Color,
    /** Color de los toques: íconos, títulos y barras. */
    val acento: Color,
    /** Texto e íconos encima del color principal. */
    val sobre: Color,
    val texto: Color,
    val ruta: Color,
    val ruta2: Color,
    val oscuro: Boolean,
    val luz: Color = Color(0xFF60A5FA),
    val tenue: Color = Color(0xFF9AA8BE)
)

/** Modo oscuro: negro y azul cobalto con toques verde lima. */
val PalOscura = Pal(
    bg = Color(0xFF000000),
    vidrio = Color(0xEE050507),
    panel = Color(0xFF0A0F1F),
    chip = Color(0xFF10214D),
    primario = Color(0xFF0047AB),
    acento = Color(0xFFB6FF2E),
    sobre = Color(0xFFFFFFFF),
    texto = Color(0xFFF2F5FF),
    ruta = Color(0xFF1F62E0),
    ruta2 = Color(0xFF5A6480),
    oscuro = true
)

/** Modo claro: blanco y cian con toques naranja. */
val PalClara = Pal(
    bg = Color(0xFFFFFFFF),
    vidrio = Color(0xF5FFFFFF),
    panel = Color(0xFFFFFFFF),
    chip = Color(0xFFE0F7FA),
    primario = Color(0xFF00BCD4),
    acento = Color(0xFFF26A00),
    sobre = Color(0xFF00252B),
    texto = Color(0xFF102027),
    ruta = Color(0xFF00ACC1),
    ruta2 = Color(0xFF90A4AE),
    oscuro = false
)

/** Desvanecido del color principal, para botones y detalles. */
fun Pal.degradado(): Brush = Brush.linearGradient(
    if (oscuro) listOf(Color(0xFF1F6BFF), primario, Color(0xFF00246B))
    else listOf(Color(0xFF6FF3FF), primario, Color(0xFF0097B2))
)

/** Canto fino de cristal: luz arriba y un toque de color abajo. */
fun Pal.brillo(): Brush = Brush.linearGradient(listOf(texto.copy(alpha = 0.28f), texto.copy(alpha = 0.06f), acento.copy(alpha = 0.35f)))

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
            primary = pal.primario,
            onPrimary = pal.sobre,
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
            primary = pal.primario,
            onPrimary = pal.sobre,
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
