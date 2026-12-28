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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.os.Build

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
    /** Contorno sólido tipo calcomanía. */
    val linea: Color = Color(0xFF2E2E36),
    /** Morado eléctrico para estados y destacados. */
    val secundario: Color = Color(0xFF8A1FFF),
    /** Azul luminoso de los reflejos (lo usa Cristal.kt, que sigue en el repo). */
    val luz: Color = Color(0xFF60A5FA),
    /** Gris azulado para texto secundario (lo usa Cristal.kt). */
    val tenue: Color = Color(0xFF9AA8BE)
)

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_medium, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

val Display = FontFamily(Font(R.font.poppins_bold, FontWeight.Bold, FontStyle.Italic))

/** Modo oscuro (el principal): negro puro, carbón y lima ácida. */
val PalOscura = Pal(
    bg = Color(0xFF000000),
    vidrio = Color(0xFF111114),
    panel = Color(0xFF111114),
    chip = Color(0xFF16161B),
    primario = Color(0xFFB5FF00),
    acento = Color(0xFFB5FF00),
    sobre = Color(0xFF000000),
    texto = Color(0xFFFFFFFF),
    ruta = Color(0xFFB5FF00),
    ruta2 = Color(0xFF6A6A75),
    oscuro = true
)

/** Modo claro: blanco, contornos negros, lima en botones y morado en letras. */
val PalClara = Pal(
    bg = Color(0xFFFFFFFF),
    vidrio = Color(0xFFFFFFFF),
    panel = Color(0xFFFFFFFF),
    chip = Color(0xFFF0F0F4),
    primario = Color(0xFFB5FF00),
    acento = Color(0xFF7313DB),
    sobre = Color(0xFF000000),
    texto = Color(0xFF000000),
    ruta = Color(0xFFB5FF00),
    ruta2 = Color(0xFF8E8E98),
    oscuro = false,
    linea = Color(0xFF111114)
)

/** Relleno vivo de los botones principales: lima con luz arriba y sombra abajo. */
fun Pal.degradado(): Brush = Brush.linearGradient(
    listOf(Color(0xFFDCFF66), primario, Color(0xFF86D900))
)

/** Contorno con brillo: la línea base se enciende con el acento en diagonal. */
fun Pal.brillo(): Brush = Brush.linearGradient(
    listOf(linea, acento.copy(alpha = 0.65f), secundario.copy(alpha = 0.45f), linea)
)

/** Fondo de panel con profundidad: más claro arriba, se hunde hacia abajo. */
fun Pal.fondoPanel(): Brush = Brush.verticalGradient(
    if (oscuro) listOf(Color(0xFF1B1B21), panel, Color(0xFF0A0A0D))
    else listOf(Color(0xFFFFFFFF), panel, Color(0xFFEDEDF2))
)

/** Fondo de cristal para piezas flotantes sobre el mapa. */
fun Pal.fondoCristal(): Brush = Brush.verticalGradient(
    if (oscuro) listOf(Color(0xF222222A), Color(0xE6111114))
    else listOf(Color(0xF8FFFFFF), Color(0xEDECECF1))
)

/** Sombra suave con color: la pieza flota y tiñe lo que tiene detrás. */
fun Modifier.sombraViva(elevacion: Dp, forma: Shape, color: Color): Modifier =
    this.shadow(elevacion, forma, clip = false, ambientColor = color.copy(alpha = 0.45f), spotColor = color.copy(alpha = 0.70f))

/** Halo difuso (blur real en Android 12+; en versiones viejas queda el degradado suave). */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.haloDifuso(radio: Dp = 18.dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) this.blur(radio) else this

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

// Interfaz viva v2
