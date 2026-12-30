package com.rutamoto

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos

private val TRAFICO = Color(0xFFFF5A5A)

private fun fecha(ms: Long, patron: String): String = SimpleDateFormat(patron, Locale("es", "MX")).format(Date(ms))

private fun duracion(seg: Long): String =
    if (seg < 3600) "${maxOf(1L, seg / 60)} min" else "${seg / 3600} h ${seg % 3600 / 60} min"

private fun sitio(nombre: String, p: LatLon): String =
    nombre.ifBlank { String.format(Locale.US, "%.4f, %.4f", p.lat, p.lon) }

/** Tus recorridos guardados y el detalle de cada uno. */
@Composable
fun PanelHistorial(vm: AppVM, ui: Ui) {
    val abierto = ui.recorridos.firstOrNull { it.inicio == ui.recorridoAbierto }
    PanelContenedor(if (abierto == null) "Recorridos" else "Recorrido", vm) {
        if (abierto == null) Lista(vm, ui) else Detalle(vm, abierto)
    }
}

@Composable
private fun Lista(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    ui.navegando -> T("Este viaje se guarda al terminar la ruta.", 15, false, pal.tenue)
                    ui.grabando || ui.enCurso -> Chip("Terminar y guardar", true) { vm.terminarGrabacion() }
                    else -> Chip("Grabar recorrido", true) { vm.grabarLibre() }
                }
                if (ui.recorridos.isEmpty()) {
                    T("Aquí quedan tus rutas y rodadas de más de 300 m. Se guardan solas al terminar.", 16, false, pal.tenue)
                }
            }
        }
        items(ui.recorridos, key = { it.inicio }) { r ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(pal.bg)
                    .pulsable { vm.verRecorrido(r.inicio) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                T(fecha(r.inicio, "EEE d MMM") + " · " + hora(r.inicio) + " a " + hora(r.fin), 18, true, maxLines = 1)
                if (r.destino.isNotBlank()) T("Hacia ${r.destino}", 14, false, pal.tenue, maxLines = 1)
                T("${fmtKm(r.km)} · media ${r.velMedia.toInt()} · máx ${r.velMax.toInt()} km/h", 15, false, pal.tenue, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Detalle(vm: AppVM, r: Recorrido) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var confirmar by remember(r.inicio) { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip("Ver todos", false) { vm.verRecorrido(0L) }
        T(fecha(r.inicio, "EEEE d 'de' MMMM yyyy"), 18, true)
        if (r.destino.isNotBlank()) T("Hacia ${r.destino}", 15, false, pal.tenue, maxLines = 2)
        Trazo(r)
        Par("Salida", hora(r.inicio), "Llegada", hora(r.fin))
        Par("Velocidad media", "${r.velMedia.toInt()} km/h", "Velocidad máxima", "${r.velMax.toInt()} km/h")
        Par("Distancia", fmtKm(r.km), "Duración", duracion(r.segTotal))

        Seccion("Dónde paraste")
        if (r.altos.isEmpty()) T("Sin paradas de 2 minutos o más.", 15, false, pal.tenue)
        r.altos.forEachIndexed { i, a ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(pal.alerta), contentAlignment = Alignment.Center) {
                    T((i + 1).toString(), 16, true, Color.Black)
                }
                Column(Modifier.weight(1f)) {
                    T(sitio(a.nombre, LatLon(a.lat, a.lon)), 17, true, maxLines = 2)
                    T(hora(a.desde) + " · " + duracion(a.seg), 14, false, pal.tenue)
                }
            }
        }

        Seccion("Donde hubo más tráfico")
        if (r.lentos.isEmpty()) T("No hubo tramos lentos.", 15, false, pal.tenue)
        r.lentos.forEach { z ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(TRAFICO))
                Column(Modifier.weight(1f)) {
                    T(sitio(z.nombre, z.pts[z.pts.size / 2]), 17, true, maxLines = 2)
                    val partes = listOfNotNull(
                        if (z.velKmh >= 0f) "ibas a ${z.velKmh.toInt()} km/h" else null,
                        if (z.seg > 0) duracion(z.seg) else null,
                        if (z.detenidos > 0) "${z.detenidos} de tu rodada detenidos" else null
                    )
                    T(partes.joinToString(" · "), 14, false, pal.tenue, maxLines = 2)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (android.os.Build.VERSION.SDK_INT >= 29) Chip("Guardar GPX", false) {
                vm.aviso(if (guardarGpx(ctx, r)) "Guardado en Descargas." else "No pude guardar el archivo.")
            }
            Chip(if (confirmar) "Toca otra vez para borrar" else "Borrar", confirmar) {
                if (confirmar) vm.borrarRecorrido(r.inicio) else confirmar = true
            }
        }
    }
}

@Composable
private fun Par(a: String, va: String, b: String, vb: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Dato(a, va, Modifier.weight(1f))
        Dato(b, vb, Modifier.weight(1f))
    }
}

@Composable
private fun Dato(nombre: String, valor: String, modifier: Modifier) {
    val pal = LocalPal.current
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(pal.bg).padding(horizontal = 14.dp, vertical = 10.dp)) {
        T(nombre, 13, false, pal.tenue, maxLines = 1)
        Num(valor, 24, FontWeight.Bold, pal.texto)
    }
}

/** El dibujo del recorrido: línea, tramos lentos en rojo y paradas numeradas. */
@Composable
private fun Trazo(r: Recorrido) {
    val pal = LocalPal.current
    Canvas(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)).background(pal.bg)) {
        if (r.pts.size < 2) return@Canvas
        val k = cos(r.pts.first().lat * Math.PI / 180)
        val xs = r.pts.map { it.lon * k }
        val minX = xs.min()
        val maxX = xs.max()
        val minY = r.pts.minOf { it.lat }
        val maxY = r.pts.maxOf { it.lat }
        val margen = 22.dp.toPx()
        val escala = minOf(
            (size.width - 2 * margen) / (maxX - minX).coerceAtLeast(1e-6),
            (size.height - 2 * margen) / (maxY - minY).coerceAtLeast(1e-6)
        )
        val dx = (size.width - (maxX - minX) * escala) / 2
        val dy = (size.height - (maxY - minY) * escala) / 2
        fun en(p: LatLon) = Offset((dx + (p.lon * k - minX) * escala).toFloat(), (dy + (maxY - p.lat) * escala).toFloat())
        fun camino(pts: List<LatLon>) = Path().apply {
            pts.forEachIndexed { i, p -> en(p).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        }
        fun pincel(ancho: Float) = Stroke(ancho, cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawPath(camino(r.pts), pal.primario, style = pincel(4.dp.toPx()))
        r.lentos.forEach { z ->
            if (z.pts.size > 1) drawPath(camino(z.pts), TRAFICO, style = pincel(7.dp.toPx()))
            else drawCircle(TRAFICO, 8.dp.toPx(), en(z.pts.first()), style = pincel(3.dp.toPx()))
        }
        drawCircle(pal.texto, 7.dp.toPx(), en(r.pts.first()))
        drawCircle(pal.primario, 9.dp.toPx(), en(r.pts.last()))
        drawCircle(pal.texto, 9.dp.toPx(), en(r.pts.last()), style = pincel(3.dp.toPx()))
        val numero = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 12.dp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
        r.altos.forEachIndexed { i, a ->
            val c = en(LatLon(a.lat, a.lon))
            drawCircle(pal.alerta, 10.dp.toPx(), c)
            drawContext.canvas.nativeCanvas.drawText((i + 1).toString(), c.x, c.y + 4.dp.toPx(), numero)
        }
    }
}
