package com.rutamoto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ejecuta la acción solo si Ev tiene clave; si no, deja el motivo en la conversación. */
@Composable
fun rememberConClave(ev: EvCliente): (() -> Unit) -> Unit {
    val ctx = LocalContext.current
    val ambito = rememberCoroutineScope()
    return { accion ->
        ambito.launch {
            if (ev.claveGemini.isBlank()) Cuenta.claveEv(ctx)?.let { ev.claveGemini = it }
            if (ev.claveGemini.isNotBlank()) accion()
            else ev.avisar(if (Cuenta.haySesion(ctx)) "Ev todavía no está activado en el servidor." else "Inicia sesión en Ajustes > Cuenta para hablar con Ev.")
        }
    }
}

/** El botón del micrófono: pide permiso si falta y prende o apaga la voz. */
@Composable
fun rememberHablar(ev: EvCliente): () -> Unit {
    val ctx = LocalContext.current
    val conClave = rememberConClave(ev)
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) ev.alternarMicrofono() }
    return {
        if (ev.microfono.value) ev.alternarMicrofono()
        else conClave {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) ev.alternarMicrofono()
            else permiso.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

private val EJEMPLOS = listOf(
    "Pon el modo claro",
    "Gasolineras en mi camino",
    "Activa el cálculo de gasolina",
    "Evita las autopistas",
    "¿Cuánto me falta?",
    "Reporta un bache"
)

/** La sección de Ev: hablarle, sus opciones y ejemplos de lo que sabe hacer. */
@Composable
fun PanelEv(vm: AppVM, ui: Ui) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val ev = vm.ev
    val estado by ev.estado.collectAsState()
    val micro by ev.microfono.collectAsState()
    val conClave = rememberConClave(ev)
    val hablar = rememberHablar(ev)
    var avanzado by remember { mutableStateOf(false) }
    val tema by ev.tema.collectAsState()
    val nivel by ev.nivel.collectAsState()
    // El motor de voz tarda un momento en estar listo.
    var voces by remember { mutableStateOf(vm.habla.voces()) }
    var elegida by remember { mutableStateOf(vm.habla.vozElegida()) }
    LaunchedEffect(Unit) { while (voces.isEmpty()) { delay(500); voces = vm.habla.voces() } }
    PanelContenedor("Ev", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ui.evActivo) {
                Column(Modifier.fillMaxWidth().bloque(pal, 26.dp).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EvOrbe(estado, null, tema, nivel, 180.dp, tocable = true)
                    T(estado.texto, 18, true, pal.acento)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(if (micro) "Detener voz" else "Hablar", true) { hablar() }
                        Chip("Conversación", false) { vm.panel(Panel.Ninguno); ev.abierto.value = true }
                    }
                }
            }
            FilaSwitch("Ev activado", "El gatito asistente sobre el mapa", ui.evActivo) { vm.setEvActivo(it) }
            if (ui.evActivo) {
                FilaSwitch("Escuchar \"Oye Ev\"", "Le hablas sin tocar nada, con la app en pantalla", ui.evVoz) { vm.setEvVoz(it) }
                Seccion("Voz de Ev y de las indicaciones")
                if (voces.isEmpty()) T("Cargando las voces del teléfono…", 14, false, pal.texto.copy(alpha = 0.7f))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    voces.forEachIndexed { i, v ->
                        Chip("Voz ${i + 1} · ${v.locale.country.ifBlank { "es" }}", v.name == elegida) {
                            vm.habla.elegirVoz(v)
                            elegida = v.name
                            vm.habla.decir("Así sonaré. En doscientos metros, gira a la derecha.", forzar = true)
                        }
                    }
                }
                Seccion("Prueba a pedirle")
                EJEMPLOS.forEach { frase ->
                    Chip(frase, false) {
                        vm.panel(Panel.Ninguno)
                        ev.abierto.value = true
                        conClave { ev.escribir(frase) }
                    }
                }
            }
            Seccion("Avanzado")
            Chip(if (avanzado) "Ocultar claves" else "Claves de respaldo", avanzado) { avanzado = !avanzado }
            if (avanzado) {
                var g by remember { mutableStateOf(ev.claveGemini) }
                var tt by remember { mutableStateOf(ev.claveTomTom) }
                T("Con tu sesión iniciada Ev se activa solo. Esto es solo un respaldo manual.", 13, false, pal.texto.copy(alpha = 0.7f))
                T("Clave de Gemini (respaldo)", 13)
                OutlinedTextField(g, { g = it }, Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
                T("Clave de TomTom (tráfico, opcional)", 13)
                OutlinedTextField(tt, { tt = it }, Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
                Chip("Guardar", true) {
                    ev.cerrar()
                    ev.claveGemini = g.trim()
                    ev.claveTomTom = tt.trim()
                    ctx.getSharedPreferences("ev", Context.MODE_PRIVATE).edit().putString("gemini", g.trim()).putString("tomtom", tt.trim()).apply()
                    avanzado = false
                }
            }
        }
    }
}
