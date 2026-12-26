package com.rutamoto

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Mensajes, avisos y resúmenes: van en la columna, así no se enciman con el mapa ni los paneles. */
@Composable
fun Mensajes(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    ui.aviso?.let { texto ->
        Tarjeta { T(texto, 16, true, maxLines = 2) }
    }
    ui.versionNueva?.let { url ->
        Tarjeta {
            T("Hay una versión nueva de Evening Map", 18, true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Descargar", true) {
                    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: Exception) {}
                    vm.cerrarVersion()
                }
                Chip("Después", false) { vm.cerrarVersion() }
            }
        }
    }
    ui.gasolinaCorta?.let { texto ->
        Tarjeta {
            T("⛽ $texto", 17, true, maxLines = 3)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ver gasolineras", true) { vm.cerrarGasolina(); vm.buscarCercanos("amenity:fuel", "Gasolinera") }
                Chip("Entendido", false) { vm.cerrarGasolina() }
            }
        }
    }
    ui.resumen?.let { r ->
        Tarjeta {
            T("Resumen del recorrido", 20, true, pal.acento)
            T(fmtKm(r.km) + " · " + fmtMin(r.segTotal.toDouble()) + " en total", 22, true)
            T("Media ${r.velMedia.toInt()} km/h · Máxima ${r.velMax.toInt()} km/h", 16, false)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (android.os.Build.VERSION.SDK_INT >= 29) Chip("Guardar GPX", true) {
                    vm.aviso(if (guardarGpx(ctx, r)) "Guardado en Descargas." else "No pude guardar el archivo.")
                    vm.cerrarResumen()
                }
                Chip("Cerrar", false) { vm.cerrarResumen() }
            }
        }
    }
}

/** Barra de inicio: rodada, peligro y el resto del menú. */
@Composable
fun BarraInicio(vm: AppVM, ui: Ui, menu: Boolean, onMenu: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Grande(if (ui.grupo.isBlank()) "Rodada" else "Rodada (${ui.miembros.size + 1})", Icons.Rounded.Groups, Modifier.weight(1f)) { vm.panel(Panel.Grupo) }
        Grande("Peligro", Icons.Rounded.Warning, Modifier.weight(1f)) { vm.panel(Panel.Peligros) }
        Boton(if (menu) Icons.Rounded.Close else Icons.Rounded.Menu, "Menú", onMenu, tam = 68.dp, activo = menu)
    }
}

/** Sección de ajustes para moto: guantes, brillo y gasolina. */
@Composable
fun AjustesMoto(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Seccion("En la moto")
        FilaSwitch("Modo guantes", "Botones y letras más grandes", ui.guantes) { vm.setGuantes(it) }
        FilaSwitch("Noche automática", "De noche baja el brillo y sube el contraste", ui.brilloNoche) { vm.setBrilloNoche(it) }
        Seccion("Gasolina: rendimiento de tu moto")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 20, 25, 30, 35, 40, 45, 50, 60).forEach { v ->
                Chip(if (v == 0) "No calcular" else "$v km/L", ui.rendimiento == v) { vm.setRendimiento(v) }
            }
        }
        if (ui.rendimiento > 0) {
            Seccion("Capacidad del tanque")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 8, 10, 12, 15, 18, 21).forEach { v -> Chip("$v L", ui.tanque == v) { vm.setTanque(v) } }
            }
            Seccion("¿Cuánto trae ahora?")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Reserva" to 0.12f, "¼" to 0.25f, "½" to 0.5f, "¾" to 0.75f, "Lleno" to 1f).forEach { (n, f) ->
                    Chip(n, false) { vm.setNivel(f) }
                }
            }
            T("Aprox. ${String.format("%.1f", ui.litros)} L, alcanzan ${(ui.litros * ui.rendimiento).toInt()} km. Es una estimación: solo descuenta lo recorrido con la app activa.", 14, false, pal.texto.copy(alpha = 0.75f))
        }
    }
}

/** Botón ancho con ícono y nombre, fácil de tocar con guantes. */
@Composable
fun Grande(texto: String, icono: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(20.dp)
    Row(
        modifier.height(68.dp).clip(forma).background(pal.vidrio).border(1.dp, pal.brillo(), forma).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = pal.acento)
        T("  $texto", 18, true, maxLines = 1)
    }
}
