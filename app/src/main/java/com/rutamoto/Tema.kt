package com.rutamoto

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

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_medium, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

/** Modo oscuro: casi negro, grises y lima. */
val PalOscura = Pal(
    bg = Color(0xFF0D0D0D),
    vidrio = Color(0xF0141414),
    panel = Color(0xFF1A1A19),
    chip = Color(0xFF2A2A28),
    primario = Color(0xFFD5FF40),
    acento = Color(0xFFD5FF40),
    sobre = Color(0xFF10120A),
    texto = Color(0xFFFFFFFF),
    ruta = Color(0xFFD5FF40),
    ruta2 = Color(0xFF8A8C84),
    oscuro = true
)

/** Modo claro: blanco y gris piedra, con lima en los botones. */
val PalClara = Pal(
    bg = Color(0xFFF4F5F0),
    vidrio = Color(0xF5FFFFFF),
    panel = Color(0xFFFFFFFF),
    chip = Color(0xFFE4E5DF),
    primario = Color(0xFFD5FF40),
    // La lima no se lee como texto sobre blanco: en claro el acento es oliva.
    acento = Color(0xFF566B00),
    sobre = Color(0xFF10120A),
    texto = Color(0xFF151514),
    ruta = Color(0xFFD5FF40),
    ruta2 = Color(0xFF9A9C94),
    oscuro = false
)

/** Relleno de los botones principales: lima casi plana. */
fun Pal.degradado(): Brush = Brush.verticalGradient(listOf(Color(0xFFDFFF66), Color(0xFFCBF52E)))

/** Canto fino lima, como en las tarjetas de la referencia. */
fun Pal.brillo(): Brush = Brush.verticalGradient(listOf(acento.copy(alpha = 0.42f), acento.copy(alpha = 0.10f)))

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
