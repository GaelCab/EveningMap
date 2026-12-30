package com.rutamoto

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Warning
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
            Modifier.sombra(30.dp, difusa = 16.dp, baja = 6.dp, fuerza = pal.fuerzaSombra).relieve(pal.panel, CircleShape, pal.oscuro).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = pal.acento, modifier = Modifier.size(20.dp))
            T(texto, 14, true, maxLines = 2)
        }
    }
    ui.versionNueva?.let { url ->
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(52.dp))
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
        // Tarjeta de rodada completada, lista para captura. El recorrido ya quedó guardado.
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically) {
                D("Rodada completa", 24, pal.texto, Modifier.weight(1f), maxLines = 2)
                Image(painterResource(R.drawable.logo), null, Modifier.size(64.dp))
            }
            D(fmtKm(r.km), 44)
            T(hora(r.inicio) + " a " + hora(r.fin) + " · " + fmtMin(r.segTotal.toDouble()), 18, true)
            T("Media ${r.velMedia.toInt()} km/h · Máxima ${r.velMax.toInt()} km/h", 15, false, pal.tenue)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ver detalle", true) { vm.verRecorrido(r.inicio) }
                Chip("Cerrar", false) { vm.cerrarResumen() }
            }
        }
    }
}

/** Barra de inicio: rodada, peligro y el resto del menú, en una sola fila pareja. */
@Composable
fun BarraInicio(vm: AppVM, ui: Ui, menu: Boolean, onMenu: () -> Unit) {
    val base = LocalPal.current
    val pal = base.enMorado()
    val forma = RoundedCornerShape(32.dp)
    CompositionLocalProvider(LocalPal provides pal) {
        Row(
            Modifier
                .fillMaxWidth()
                .sombra(35.dp, fuerza = base.fuerzaSombra)
                .funda(base, 32.dp, 3.dp)
                .clip(forma)
                .background(base.fondoMorado())
                .border(1.dp, pal.canto(), forma)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Grande(if (ui.grupo.isBlank()) "Rodada" else "Rodada (${ui.miembros.size + 1})", Icons.Outlined.Groups, Modifier.weight(1f)) { vm.panel(Panel.Grupo) }
            Grande("Peligro", Icons.Outlined.Warning, Modifier.weight(1f), tinte = pal.alerta) { vm.panel(Panel.Peligros) }
            Boton(if (menu) Icons.Outlined.Close else Icons.Outlined.Menu, "Menú", onMenu, tam = 56.dp, activo = menu)
        }
    }
}

/** Botón ancho con ícono y nombre, fácil de tocar con guantes. */
@Composable
fun Grande(texto: String, icono: ImageVector, modifier: Modifier, tinte: Color? = null, onClick: () -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(28.dp)
    Row(
        modifier.height(56.dp).vidrio(pal, forma).pulsable(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = tinte ?: pal.acento)
        T("  $texto", 17, true, maxLines = 1)
    }
}
