package com.rutamoto

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class Pal(
    val bg: Color,
    val vidrio: Color,
    val panel: Color,
    val chip: Color,
    val acento: Color,
    val sobre: Color,
    val texto: Color,
    val ruta: Color,
    val ruta2: Color,
    val oscuro: Boolean
)

/** Modo oscuro: Catalina Blue, Absolute Zero, Button Blue, Cetacean Blue y Vodka. */
val PalOscura = Pal(
    bg = Color(0xFF020D2F),
    vidrio = Color(0xEB020D2F),
    panel = Color(0xFF02194D),
    chip = Color(0xFF032C7D),
    acento = Color(0xFF1D97F1),
    sobre = Color(0xFF020D2F),
    texto = Color(0xFFC4C7F2),
    ruta = Color(0xFF1D97F1),
    ruta2 = Color(0xFF8E94D6),
    oscuro = true
)

/** Modo claro: Midnight Indigo y Vanilla. */
val PalClara = Pal(
    bg = Color(0xFFEEEBDA),
    vidrio = Color(0xF2F8F6EA),
    panel = Color(0xFFF8F6EA),
    chip = Color(0xFFE2DEC8),
    acento = Color(0xFF282B4A),
    sobre = Color(0xFFEEEBDA),
    texto = Color(0xFF282B4A),
    ruta = Color(0xFF282B4A),
    ruta2 = Color(0xFF9A9784),
    oscuro = false
)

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
            primary = pal.acento,
            onPrimary = pal.sobre,
            secondary = pal.acento,
            onSecondary = pal.sobre,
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
            primary = pal.acento,
            onPrimary = pal.sobre,
            secondary = pal.acento,
            onSecondary = pal.sobre,
            background = pal.bg,
            onBackground = pal.texto,
            surface = pal.panel,
            onSurface = pal.texto,
            surfaceVariant = pal.chip,
            onSurfaceVariant = pal.texto,
            outline = pal.ruta2
        )
    }
    CompositionLocalProvider(LocalPal provides pal) {
        MaterialTheme(colorScheme = esquema, content = contenido)
    }
}
