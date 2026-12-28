package com.rutamoto

import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.rounded.Info
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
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
        // Píldora compacta para dejar ver el mapa.
        Row(
            Modifier.clip(CircleShape).background(pal.panel).border(1.5.dp, pal.acento, CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = pal.acento, modifier = Modifier.size(20.dp))
            T(texto, 14, true, maxLines = 2)
        }
    }
    ui.versionNueva?.let { url ->
        Tarjeta(borde = pal.secundario) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.ic_gato), null, Modifier.size(52.dp).clip(CircleShape).background(pal.secundario))
                T("Hay una versión nueva de Evening Map", 16, true, modifier = Modifier.weight(1f), maxLines = 2)
            }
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
            T(texto, 17, true, maxLines = 3)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ver gasolineras", true) { vm.cerrarGasolina(); vm.buscarCercanos("amenity:fuel", "Gasolinera") }
                Chip("Entendido", false) { vm.cerrarGasolina() }
            }
        }
    }
    ui.resumen?.let { r ->
        // Tarjeta de rodada completada: bloque lima, lista para captura.
        val negro = Color.Black
        Tarjeta(borde = negro, fondo = pal.primario) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                D("Rodada completa", 24, negro, Modifier.weight(1f), maxLines = 2)
                Image(painterResource(R.drawable.ic_gato), null, Modifier.size(64.dp).clip(CircleShape).background(pal.secundario))
            }
            D(fmtKm(r.km), 44, negro)
            T(fmtMin(r.segTotal.toDouble()) + " en total", 18, true, negro)
            T("Media ${r.velMedia.toInt()} km/h · Máxima ${r.velMax.toInt()} km/h", 15, false, negro)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (android.os.Build.VERSION.SDK_INT >= 29) Chip("Guardar GPX", true, morado = true) {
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

/** Botón ancho con ícono y nombre, fácil de tocar con guantes. */
@Composable
fun Grande(texto: String, icono: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(20.dp)
    Row(
        modifier.height(68.dp).shadow(12.dp, forma, spotColor = pal.secundario).clip(forma).background(pal.panel).luces(true).border(2.dp, pal.linea, forma).pulsable(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = pal.acento)
        T("  $texto", 18, true, maxLines = 1)
    }
}
