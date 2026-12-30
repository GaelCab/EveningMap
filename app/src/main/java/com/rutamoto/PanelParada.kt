package com.rutamoto

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cambios a mitad del camino, sin terminar la navegación. */
@Composable
fun PanelParada(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    var texto by remember { mutableStateOf("") }
    PanelContenedor("Cambiar ruta", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val fila = Modifier.fillMaxWidth()
            Row(fila, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mosaico("Gasolina", Icons.Outlined.LocalGasStation, true, Modifier.weight(1f)) { vm.panel(Panel.Ninguno); vm.buscarCercanos("amenity:fuel", "Gasolinera") }
                Mosaico("Comida", Icons.Outlined.Restaurant, false, Modifier.weight(1f)) { vm.panel(Panel.Ninguno); vm.buscarCercanos("amenity:restaurant", "Restaurante") }
            }
            Row(fila, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mosaico("Taller", Icons.Outlined.Build, false, Modifier.weight(1f)) { vm.panel(Panel.Ninguno); vm.buscarCercanos("shop:motorcycle", "Taller de motos") }
                Mosaico("Café", Icons.Outlined.LocalCafe, false, Modifier.weight(1f)) { vm.panel(Panel.Ninguno); vm.buscarCercanos("amenity:cafe", "Café") }
            }
            Row(fila, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mosaico("Otro camino", Icons.Outlined.AltRoute, false, Modifier.weight(1f)) { vm.panel(Panel.Ninguno); vm.bloquearAdelante() }
                if (ui.paradas.size > 1) Mosaico("Saltar parada", Icons.Outlined.SkipNext, false, Modifier.weight(1f)) { vm.saltarParada() }
                else Mosaico("Evitar tramo", Icons.Outlined.Block, ui.tramoModo, Modifier.weight(1f)) { vm.panel(Panel.Ninguno); vm.toggleTramo() }
            }
            T("Añadir parada", 16, true, pal.acento)
            BasicTextField(
                value = texto,
                onValueChange = { if (it != texto) { texto = it; vm.sugerir(it) } },
                singleLine = true,
                textStyle = TextStyle(fontFamily = Letra, color = pal.texto, fontSize = 20.sp),
                cursorBrush = SolidColor(pal.secundario),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.sugerir(texto) }),
                decorationBox = { campo ->
                    Box(
                        fila.height(56.dp).clip(RoundedCornerShape(16.dp)).background(pal.bg.copy(alpha = 0.65f)).padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (texto.isEmpty()) T("Dirección o lugar…", 18, false, pal.texto.copy(alpha = 0.5f))
                        campo()
                    }
                }
            )
            ui.sugerencias.forEach { l ->
                val lejos = ui.yo?.let { fmtD(dist(it, LatLon(l.lat, l.lon))) + " · " } ?: ""
                FilaLugar(l.nombre, lejos + l.detalle, l.categoria) { vm.agregarParada(l) }
            }
        }
    }
}
