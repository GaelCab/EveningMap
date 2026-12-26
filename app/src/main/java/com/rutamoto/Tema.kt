package com.rutamoto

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
    /** Azul luminoso de los reflejos. */
    val luz: Color = Color(0xFF60A5FA),
    /** Gris azulado para texto secundario. */
    val tenue: Color = Color(0xFF9AA8BE)
)

/** Modo oscuro: negro azulado, azul eléctrico y verde lima. */
val PalOscura = Pal(
    bg = Color(0xFF080B14),
    vidrio = Color(0xFF0B101D),
    panel = Color(0xFF152139),
    chip = Color(0xFF1C2B4A),
    primario = Color(0xFF377DFF),
    acento = Color(0xFFB6FF2E),
    sobre = Color(0xFFFFFFFF),
    texto = Color(0xFFF5F7FF),
    ruta = Color(0xFFB6FF2E),
    ruta2 = Color(0xFF9AA8BE),
    oscuro = true
)

/** Modo claro: los mismos azules sobre blanco; el lima se oscurece para poder leerse. */
val PalClara = Pal(
    bg = Color(0xFFF5F7FF),
    vidrio = Color(0xFFEEF3FF),
    panel = Color(0xFFFFFFFF),
    chip = Color(0xFFDDE7FB),
    primario = Color(0xFF377DFF),
    acento = Color(0xFF3F7A00),
    sobre = Color(0xFFFFFFFF),
    texto = Color(0xFF080B14),
    ruta = Color(0xFF377DFF),
    ruta2 = Color(0xFF9AA8BE),
    oscuro = false,
    luz = Color(0xFF60A5FA),
    tenue = Color(0xFF55627A)
)

/** Azul luminoso a azul eléctrico y profundo, para lo que está activo. */
fun Pal.degradado(): Brush = Brush.linearGradient(listOf(luz, primario, Color(0xFF1D4FC4)))

/** Canto de luz para bordes destacados. */
fun Pal.brillo(): Brush = Brush.linearGradient(listOf(luz.copy(alpha = 0.8f), texto.copy(alpha = 0.10f), acento.copy(alpha = 0.55f)))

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
    CompositionLocalProvider(LocalPal provides pal) {
        MaterialTheme(colorScheme = esquema, content = contenido)
    }
}
