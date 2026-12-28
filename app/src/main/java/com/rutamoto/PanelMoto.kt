package com.rutamoto

import androidx.compose.animation.core.spring
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun n1(v: Float) = String.format(java.util.Locale.US, "%.1f", v)

/** Todo lo de la moto en un solo lugar. */
@Composable
fun PanelMoto(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    PanelContenedor("Mi moto", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Medidor(ui)

            if (ui.rendimiento > 0f) {
                Bloque("Cargar gasolina", Icons.Rounded.LocalGasStation) {
                    Campo("Litros que cargaste", "") { vm.cargarGasolina(it, false) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Mosaico("Lleno", Icons.Rounded.LocalGasStation, true, Modifier.weight(1f)) { vm.cargarGasolina(0f, true) }
                        Mosaico("Medio", Icons.Rounded.Speed, false, Modifier.weight(1f)) { vm.setNivel(0.5f) }
                        Mosaico("Reserva", Icons.Rounded.Warning, false, Modifier.weight(1f)) { vm.setNivel(0.15f) }
                    }
                    Campo("Km que anduviste sin la app", "") { vm.sumarKm(it) }
                }
            }

            Bloque("Calcular rendimiento", Icons.Rounded.Speed) {
                if (ui.pruebaLitros <= 0f) {
                    T("Echa gasolina, escribe cuántos litros fueron y rueda. No los anotes también en \"Cargar gasolina\".", 14, false, pal.texto.copy(alpha = 0.75f), maxLines = 4)
                    Campo("Litros que acabas de echar", "") { vm.iniciarPrueba(it) }
                } else {
                    val kmAnimado by animateFloatAsState(ui.pruebaKm, tween(900), label = "prueba")
                    T("Contando: ${n1(kmAnimado)} km con ${n1(ui.pruebaLitros)} L", 22, true)
                    T("Cuando la aguja regrese a donde estaba antes de cargar, confirma los litros para calcular.", 14, false, pal.texto.copy(alpha = 0.75f), maxLines = 4)
                    Campo("Litros gastados (toca la palomita)", n1(ui.pruebaLitros), true) { vm.terminarPrueba(it) }
                    Chip("Cancelar prueba", false) { vm.cancelarPrueba() }
                }
                if (ui.rendimientoMedido > 0f) {
                    T("Último resultado: ${n1(ui.rendimientoMedido)} km/L", 20, true, pal.acento)
                    Chip("Usar este dato", true) { vm.usarMedido() }
                }
            }

            Bloque("Datos de tu moto", Icons.Rounded.TwoWheeler) {
                Campo("Rendimiento (km por litro)", if (ui.rendimiento > 0f) n1(ui.rendimiento) else "") { vm.setRendimiento(it) }
                Campo("Capacidad del tanque (litros)", n1(ui.tanque)) { vm.setTanque(it) }
                T("Si no sabes el rendimiento, pon uno aproximado. Con dos llenados completos la app lo mide.", 13, false, pal.texto.copy(alpha = 0.7f))
            }

            Bloque("Rodada", Icons.Rounded.Groups) {
                T(if (ui.grupo.isBlank()) "No estás en una rodada." else "Grupo ${ui.grupo}: ${ui.miembros.size + 1} en línea.", 17, true)
                Chip(if (ui.grupo.isBlank()) "Crear o unirme" else "Abrir mi rodada", true) { vm.panel(Panel.Grupo) }
            }

            Bloque("Seguridad", Icons.Rounded.Shield) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mosaico("Choque", Icons.Rounded.Shield, ui.choqueOn, Modifier.weight(1f)) { vm.panel(Panel.Seguridad) }
                    Mosaico("Peligro", Icons.Rounded.Warning, false, Modifier.weight(1f)) { vm.panel(Panel.Peligros) }
                    Mosaico("Marcador", Icons.Rounded.TwoWheeler, false, Modifier.weight(1f)) { vm.panel(Panel.Icono) }
                }
                T("Aviso de velocidad (km/h)", 15, true, pal.acento)
                Selector(listOf("No" to 0, "60" to 60, "80" to 80, "100" to 100, "120" to 120), ui.limiteVel) { vm.setLimiteVel(it) }
            }

            Bloque("Manejo", Icons.Rounded.Warning) {
                FilaSwitch("Modo guantes", "Botones y letras más grandes", ui.guantes) { vm.setGuantes(it) }
                FilaSwitch("Noche automática", "Baja el brillo y sube el contraste", ui.brilloNoche) { vm.setBrilloNoche(it) }
                FilaSwitch("Evitar autopistas", "", ui.sinAutopistas) { vm.setSinAutopistas(it) }
                FilaSwitch("Evitar peajes", "", ui.sinPeajes) { vm.setSinPeajes(it) }
                FilaSwitch("Evitar caminos de tierra", "", ui.sinTierra) { vm.setSinTierra(it) }
            }
        }
    }
}

/** Medidor de arco con los litros y los kilómetros que alcanzan. */
@Composable
private fun Medidor(ui: Ui) {
    val pal = LocalPal.current
    val listo = ui.rendimiento > 0f
    val nivel = if (listo && ui.tanque > 0f) (ui.litros / ui.tanque).coerceIn(0f, 1f) else 0f
    val animado by animateFloatAsState(nivel, tween(900), label = "nivel")
    val poca = listo && esPoca(ui.litros, ui.tanque, ui.rendimiento)
    val color = if (poca) Color(0xFFFF5252) else pal.acento
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(220.dp)) {
                val grosor = 18.dp.toPx()
                val tam = Size(size.width - grosor, size.height - grosor)
                val esquina = Offset(grosor / 2, grosor / 2)
                drawArc(pal.chip, 135f, 270f, false, esquina, tam, style = Stroke(grosor, cap = StrokeCap.Round))
                if (animado > 0f) drawArc(color, 135f, 270f * animado, false, esquina, tam, style = Stroke(grosor, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.LocalGasStation, contentDescription = null, tint = color)
                val alcance by animateFloatAsState(if (listo) ui.litros * ui.rendimiento else 0f, tween(900), label = "alcance")
                T(if (listo) "${alcance.toInt()} km" else "—", 40, true)
                T(if (listo) "${n1(ui.litros)} de ${n1(ui.tanque)} L" else "Falta el rendimiento", 15, false, pal.texto.copy(alpha = 0.75f))
            }
        }
        if (poca) T("Poca gasolina: busca dónde cargar", 18, true, color)
        if (listo) T("${n1(ui.kmCarga)} km desde la última carga", 14, false, pal.texto.copy(alpha = 0.7f))
        else T("Escribe abajo cuántos km te da un litro para activar el cálculo.", 14, false, pal.texto.copy(alpha = 0.75f), maxLines = 3)
    }
}

@Composable
private fun Bloque(titulo: String, icono: ImageVector, contenido: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(20.dp)
    Column(
        Modifier.entrada(50f).fillMaxWidth().animateContentSize(spring(dampingRatio = 0.8f, stiffness = 350f)).clip(forma).background(pal.chip.copy(alpha = 0.45f)).border(1.dp, pal.acento.copy(alpha = 0.25f), forma).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = pal.acento)
            T("  $titulo", 19, true)
        }
        contenido()
    }
}

/** Campo numérico con su botón de guardar. */
@Composable
private fun Campo(etiqueta: String, inicial: String, siempre: Boolean = false, onGuardar: (Float) -> Unit) {
    val pal = LocalPal.current
    var texto by remember(inicial) { mutableStateOf(inicial) }
    val valor = texto.replace(',', '.').toFloatOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        T(etiqueta, 15, true, pal.texto.copy(alpha = 0.8f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicTextField(
                value = texto,
                onValueChange = { texto = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = Poppins, color = pal.texto, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(pal.acento),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                decorationBox = { campo ->
                    Box(
                        Modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).background(pal.bg.copy(alpha = 0.6f)).padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (texto.isEmpty()) T("0", 22, false, pal.texto.copy(alpha = 0.35f))
                        campo()
                    }
                }
            )
            Boton(Icons.Rounded.Check, "Guardar", {
                if (valor != null && valor >= 0f) {
                    onGuardar(valor)
                    if (inicial.isEmpty()) texto = ""
                }
            }, tam = 52.dp, activo = valor != null && (siempre || texto != inicial))
        }
    }
}
