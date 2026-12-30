package com.rutamoto

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Qué tan marcada va la sombra: fuerte de noche, ligera de día. */
val Pal.fuerzaSombra: Float get() = if (oscuro) 0.55f else 0.16f

/**
 * Sombra suave en dos capas (una pegada y una amplia). Android guarda el desenfoque,
 * así que casi no le cuesta a la GPU. En Android 8 se usa la sombra normal.
 */
fun Modifier.sombra(
    radio: Dp,
    difusa: Dp = 26.dp,
    baja: Dp = 10.dp,
    fuerza: Float = 0.55f,
    tinte: Color = Color.Black
): Modifier =
    if (Build.VERSION.SDK_INT < 28) shadow(8.dp, RoundedCornerShape(radio), clip = false)
    else drawWithCache {
        val r = minOf(radio.toPx(), size.minDimension / 2f)
        fun capa(borroso: Float, caida: Float, alfa: Float) =
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.TRANSPARENT
                setShadowLayer(borroso, 0f, caida, tinte.copy(alpha = alfa).toArgb())
            }
        val amplia = capa(difusa.toPx(), baja.toPx(), fuerza)
        val pegada = capa(6.dp.toPx(), 2.dp.toPx(), fuerza * 0.6f)
        onDrawBehind {
            drawIntoCanvas {
                it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, amplia)
                it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, pegada)
            }
        }
    }

/** Luz desde arriba: un brillo en la mitad de arriba y canto de vidrio alrededor. */
fun Modifier.relieve(base: Color, forma: Shape, oscuro: Boolean, luz: Float = 0.055f, bisel: Float = 0.13f): Modifier {
    val brillo = if (oscuro) luz else 0f
    val cara = Brush.verticalGradient(
        0f to lerp(base, Color.White, minOf(1f, brillo * 1.8f)),
        0.5f to lerp(base, Color.White, brillo * 0.3f),
        1f to base
    )
    val borde = if (oscuro) Brush.verticalGradient(
        0f to Color.White.copy(alpha = minOf(1f, bisel * 2.2f)),
        0.4f to Color.White.copy(alpha = 0.05f),
        1f to Color.White.copy(alpha = bisel * 0.8f)
    )
    else Brush.verticalGradient(listOf(Color.White, Color.Black.copy(alpha = 0.10f)))
    return clip(forma).background(cara).border(1.dp, borde, forma)
}

/** Números tabulares: todos los dígitos miden igual y no bailan al cambiar. */
@Composable
fun Num(
    texto: String,
    tam: Int,
    peso: FontWeight = FontWeight.Bold,
    color: Color = LocalPal.current.texto,
    modifier: Modifier = Modifier
) {
    Text(
        text = texto,
        modifier = modifier,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = Letra,
            fontWeight = peso,
            fontSize = tam.sp,
            lineHeight = (tam * 1.12f).sp,
            fontFeatureSettings = "tnum"
        )
    )
}

private val CODIGO_VIA = Regex("(?<![\\p{L}\\d])(MEX|Mex|[A-Z]{2,4})[ -]?(\\d{1,4}D?)(?![\\p{L}\\d])")

/** Código de carretera dentro de una indicación ("MEX 699", "ZAC-23"), si lo trae. */
fun codigoVia(texto: String): String? {
    val c = CODIGO_VIA.findAll(texto).firstOrNull { it.groupValues[1] != "KM" && it.groupValues[1] != "CP" } ?: return null
    return c.groupValues[1].uppercase() + " " + c.groupValues[2]
}

/** Placa compacta con el código de la carretera. */
@Composable
fun InsigniaVia(codigo: String) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .clip(forma)
            .background(pal.secundario.copy(alpha = 0.18f))
            .border(1.5.dp, pal.secundario.copy(alpha = 0.8f), forma)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) { Num(codigo, 15) }
}

/**
 * Fondo con la portada difuminada. Reducirla a 8×8 y estirarla desenfoca en cualquier
 * Android sin cargar la GPU; encima va un velo para que el texto se lea.
 */
@Composable
fun FondoPortada(portada: Bitmap?, modifier: Modifier) {
    val pal = LocalPal.current
    val chica = remember(portada) {
        portada?.let { p -> runCatching { Bitmap.createScaledBitmap(p, 8, 8, true).asImageBitmap() }.getOrNull() }
    }
    if (chica != null) {
        Image(chica, null, modifier, contentScale = ContentScale.Crop, filterQuality = FilterQuality.Low)
        Box(modifier.background(pal.panel.copy(alpha = 0.72f)))
    }
}

/** Botón rojo de terminar: aro exterior discreto y el cuadro de "stop" bien nítido. */
@Composable
fun BotonDetener(tam: Dp, onClick: () -> Unit) {
    val rojo = Color(0xFFD93025)
    Box(
        Modifier
            .size(tam + 8.dp)
            .border(1.5.dp, rojo.copy(alpha = 0.5f), CircleShape)
            .padding(4.dp)
            .sombra(tam / 2, difusa = 16.dp, baja = 5.dp, fuerza = 0.45f)
            .relieve(rojo, CircleShape, true, luz = 0.16f, bisel = 0.35f)
            .clickable(onClickLabel = "Terminar ruta", onClick = onClick)
            .semantics { contentDescription = "Terminar ruta" },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(tam * 0.32f).clip(RoundedCornerShape(5.dp)).background(Color.White))
    }
}
