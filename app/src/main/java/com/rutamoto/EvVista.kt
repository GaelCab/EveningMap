package com.rutamoto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** El gatito de Ev: WebP animado transparente según estado, gesto, música e inactividad. */
@Composable
private fun Gatito(estado: EstadoEv, animo: AnimoEv?, abierto: Boolean, tam: Dp, modifier: Modifier = Modifier) {
    val musica by MediaBridge.estado.collectAsState()
    var intro by remember { mutableStateOf(0) } // 0 aparición, 1 saludo, 2 normal
    LaunchedEffect(abierto) {
        if (abierto) { intro = 0; delay(1100); intro = 1; delay(1600); intro = 2 }
    }
    var dormido by remember { mutableStateOf(false) }
    LaunchedEffect(estado, animo, abierto) {
        dormido = false
        if (estado == EstadoEv.REPOSO && animo == null) { delay(60_000); dormido = true }
    }
    val recurso = when {
        abierto && intro == 0 -> R.raw.ev_aparicion
        abierto && intro == 1 -> R.raw.ev_saludo
        animo == AnimoEv.TRISTE -> R.raw.ev_triste
        animo == AnimoEv.SORPRENDIDO && estado == EstadoEv.PIENSA -> R.raw.ev_sorprendido
        estado == EstadoEv.PIENSA -> R.raw.ev_pensando
        estado == EstadoEv.RESPONDE || animo == AnimoEv.FELIZ -> R.raw.ev_feliz
        estado == EstadoEv.ESCUCHA -> R.raw.ev_saludo
        dormido -> R.raw.ev_dormido
        musica.sonando -> R.raw.ev_musica
        else -> R.raw.ev_reposo
    }
    val t = rememberInfiniteTransition(label = "ev")
    val ritmo = when (estado) { EstadoEv.REPOSO -> 2400; EstadoEv.ESCUCHA -> 900; EstadoEv.PIENSA -> 500; EstadoEv.RESPONDE -> 650 }
    val pulso by key(ritmo) { t.animateFloat(0f, 1f, infiniteRepeatable(tween(ritmo), RepeatMode.Reverse), label = "pulso") }
    val luz = when (estado) { EstadoEv.ESCUCHA -> Color(0xFFD1B8FF); EstadoEv.PIENSA -> Color(0xFF6A2FC8); else -> Color(0xFF9D71E8) }
    Box(modifier.size(tam).graphicsLayer { translationY = (pulso - 0.5f) * 6.dp.toPx() }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(luz.copy(alpha = 0.35f + 0.35f * pulso), Color.Transparent)), CircleShape))
        AndroidView(factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
            update = { vista ->
                if (vista.tag != recurso) {
                    vista.tag = recurso
                    if (Build.VERSION.SDK_INT >= 28) {
                        val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(vista.context.resources, recurso))
                        vista.setImageDrawable(d)
                        (d as? AnimatedImageDrawable)?.apply { repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; start() }
                    } else vista.setImageResource(recurso) // API 26-27: primer cuadro
                }
            }, modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun BoxScope.EvFlotante(vm: AppVM, ui: Ui) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val prefs = remember { ctx.getSharedPreferences("ev", Context.MODE_PRIVATE) }
    val ev = remember {
        EvCliente(vm).apply {
            claveGemini = prefs.getString("gemini", "") ?: ""
            claveTomTom = prefs.getString("tomtom", "") ?: ""
        }
    }
    DisposableEffect(ev) {
        val ciclo = (ctx as? ComponentActivity)?.lifecycle
        // Al salir de la app se cierra el micrófono.
        val observador = object : DefaultLifecycleObserver { override fun onStop(owner: LifecycleOwner) { ev.cerrar() } }
        ciclo?.addObserver(observador)
        onDispose { ciclo?.removeObserver(observador); ev.cerrar() }
    }
    // Apagado: se corta la sesión y el micrófono, y no se dibuja nada.
    if (!ui.evActivo) {
        SideEffect { ev.cerrar() }
        return
    }
    val estado by ev.estado.collectAsState()
    val animo by ev.animo.collectAsState()
    val ambito = rememberCoroutineScope()
    var sesion by remember { mutableStateOf(Cuenta.haySesion(ctx)) }
    // La clave llega de Firestore config/ev si hay sesión; la manual queda de respaldo.
    LaunchedEffect(Unit) {
        sesion = Cuenta.haySesion(ctx)
        if (ev.claveGemini.isBlank()) Cuenta.claveEv(ctx)?.let { ev.claveGemini = it }
    }
    fun conClave(accion: () -> Unit) {
        ambito.launch {
            if (ev.claveGemini.isBlank()) Cuenta.claveEv(ctx)?.let { ev.claveGemini = it }
            sesion = Cuenta.haySesion(ctx)
            if (ev.claveGemini.isNotBlank()) accion()
            else ev.avisar(if (sesion) "Ev todavía no está activado en el servidor." else "Inicia sesión en Ajustes > Cuenta para hablar con Ev.")
        }
    }
    val chat by ev.chat.collectAsState()
    val micro by ev.microfono.collectAsState()
    var abierto by remember { mutableStateOf(false) }
    var ajustes by remember { mutableStateOf(false) }
    var x by remember { mutableFloatStateOf(0f) }
    var y by remember { mutableFloatStateOf(0f) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) ev.alternarMicrofono() }

    var conMicro by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val pedirMicro = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { conMicro = it; if (!it) vm.setEvVoz(false) }
    LaunchedEffect(ui.evVoz) {
        conMicro = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ui.evVoz && !conMicro) pedirMicro.launch(Manifest.permission.RECORD_AUDIO)
    }
    // Se pausa mientras Ev piensa o habla, y cuando el micrófono ya es de "Hablar".
    OyeEv(
        activa = ui.evVoz && conMicro && !micro && estado != EstadoEv.PIENSA && estado != EstadoEv.RESPONDE,
        onLlamado = {
            Toast.makeText(ctx, "Ev te escucha…", Toast.LENGTH_SHORT).show()
            ev.estado.value = EstadoEv.ESCUCHA
            ambito.launch { delay(9000); if (ev.estado.value == EstadoEv.ESCUCHA && !ev.microfono.value) ev.estado.value = EstadoEv.REPOSO }
        },
        onOrden = { dicho ->
            conClave { ev.escribir(dicho) }
            // Sin clave no puede contestar: se abre para que se lea el porqué.
            if (ev.claveGemini.isBlank() && !sesion) abierto = true
        },
        onFalla = { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.setEvVoz(false) }
    )

    if (!abierto) {
        if (ui.panel == Panel.Ninguno) Gatito(estado, animo, false, 82.dp, Modifier
            .align(Alignment.CenterStart).padding(start = 6.dp)
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); x += d.x; y += d.y } }
            .clickable(onClickLabel = "Abrir Ev") { abierto = true })
        return
    }
    BackHandler { abierto = false }
    Column(
        Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(10.dp)
            .fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(Color(0xE60B0720)).border(1.dp, Color(0x669D71E8), RoundedCornerShape(30.dp))
            .clickable(interactionSource = null, indication = null) {}
            .verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val blanco = Color(0xFFF2E9FF)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Gatito(estado, animo, true, 76.dp)
            Column(Modifier.weight(1f)) {
                T("Ev", 22, true, blanco)
                T(estado.texto, 14, false, Color(0xFFD1B8FF))
            }
            Chip("Cerrar", false) { abierto = false }
        }
        // En su propia fila: junto al nombre lo aplastaban y el estado salía letra por letra.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Avanzado", ajustes) { ajustes = !ajustes }
            Chip("Apagar Ev", false) {
                abierto = false
                vm.setEvActivo(false)
            }
        }
        if (ajustes) {
            var g by remember { mutableStateOf(ev.claveGemini) }
            var tt by remember { mutableStateOf(ev.claveTomTom) }
            T("Con tu sesión iniciada Ev se activa solo. Esto es solo un respaldo manual.", 13, false, blanco)
            listOf(Triple("Clave de Gemini (respaldo)", g) { s: String -> g = s }, Triple("Clave de TomTom (tráfico, opcional)", tt) { s: String -> tt = s }).forEach { (nombre, valor, poner) ->
                T(nombre, 13, false, blanco)
                OutlinedTextField(valor, poner, Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
            Chip("Guardar", true) {
                ev.cerrar()
                ev.claveGemini = g.trim()
                ev.claveTomTom = tt.trim()
                prefs.edit().putString("gemini", g.trim()).putString("tomtom", tt.trim()).apply()
                ajustes = false
            }
        } else {
            val lista = rememberLazyListState()
            LaunchedEffect(chat) { if (chat.isNotEmpty()) lista.scrollToItem(chat.lastIndex, 10000) }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 220.dp), lista) {
                items(chat) { (tu, t) -> T((if (tu) "Tú: " else "Ev: ") + t, 16, false, if (tu) Color(0xFFD1B8FF) else blanco) }
            }
            if (!sesion && ev.claveGemini.isBlank()) T("Inicia sesión en Ajustes > Cuenta para hablar con Ev.", 14, false, blanco)
            var texto by remember { mutableStateOf("") }
            OutlinedTextField(texto, { texto = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { T("Escríbele a Ev…", 15, false, Color(0xFFB3A6D1)) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(if (micro) "Detener voz" else "Hablar", micro) {
                    if (micro) ev.alternarMicrofono()
                    else conClave {
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) ev.alternarMicrofono()
                        else permiso.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                Chip("Enviar", false) {
                    if (texto.isNotBlank()) conClave { ev.escribir(texto.trim()); texto = "" }
                }
            }
        }
    }
}
