package com.rutamoto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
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
import kotlin.math.roundToInt

/** El GIF original de Ev, sin filtros ni recoloreo, dentro de su esfera luminosa. */
@Composable
private fun Esfera(estado: EstadoEv, tam: Dp, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ev")
    val ritmo = when (estado) { EstadoEv.REPOSO -> 2400; EstadoEv.ESCUCHA -> 900; EstadoEv.PIENSA -> 500; EstadoEv.RESPONDE -> 650 }
    val pulso by key(ritmo) { t.animateFloat(0f, 1f, infiniteRepeatable(tween(ritmo), RepeatMode.Reverse), label = "pulso") }
    val luz = when (estado) { EstadoEv.ESCUCHA -> Color(0xFFD1B8FF); EstadoEv.PIENSA -> Color(0xFF6A2FC8); else -> Color(0xFF9D71E8) }
    Box(modifier.size(tam).graphicsLayer { translationY = (pulso - 0.5f) * 6.dp.toPx() }, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(luz.copy(alpha = 0.5f + 0.5f * pulso), Color.Transparent)), CircleShape))
        // Fondo del mismo azul noche del GIF, para que no se note el cuadro.
        Box(Modifier.size(tam * 0.84f).clip(CircleShape).background(Color(0xFF0B0B26)).border(1.5.dp, luz, CircleShape), contentAlignment = Alignment.Center) {
            AndroidView(factory = { ctx ->
                ImageView(ctx).apply {
                    if (Build.VERSION.SDK_INT >= 28) {
                        val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ctx.resources, R.raw.ev))
                        setImageDrawable(d)
                        (d as? AnimatedImageDrawable)?.apply { repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; start() }
                    } else setImageResource(R.raw.ev)
                }
            }, modifier = Modifier.size(tam * 0.76f))
        }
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
    val estado by ev.estado.collectAsState()
    val chat by ev.chat.collectAsState()
    val micro by ev.microfono.collectAsState()
    var abierto by remember { mutableStateOf(false) }
    var ajustes by remember { mutableStateOf(ev.claveGemini.isBlank()) }
    var x by remember { mutableFloatStateOf(0f) }
    var y by remember { mutableFloatStateOf(0f) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) ev.alternarMicrofono() }

    if (!abierto) {
        if (ui.panel == Panel.Ninguno) Esfera(estado, 82.dp, Modifier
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
            Esfera(estado, 76.dp)
            Column(Modifier.weight(1f)) {
                T("Ev", 22, true, blanco)
                T(estado.texto, 14, false, Color(0xFFD1B8FF))
            }
            Chip("Claves", ajustes) { ajustes = !ajustes }
            Chip("Cerrar", false) { abierto = false }
        }
        if (ajustes) {
            var g by remember { mutableStateOf(ev.claveGemini) }
            var tt by remember { mutableStateOf(ev.claveTomTom) }
            listOf(Triple("Clave de Gemini", g) { s: String -> g = s }, Triple("Clave de TomTom (tráfico, opcional)", tt) { s: String -> tt = s }).forEach { (nombre, valor, poner) ->
                T(nombre, 13, false, blanco)
                OutlinedTextField(valor, poner, Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
            Chip("Guardar", true) {
                ev.cerrar()
                ev.claveGemini = g.trim()
                ev.claveTomTom = tt.trim()
                prefs.edit().putString("gemini", g.trim()).putString("tomtom", tt.trim()).apply()
                ajustes = g.isBlank()
            }
        } else {
            val lista = rememberLazyListState()
            LaunchedEffect(chat) { if (chat.isNotEmpty()) lista.scrollToItem(chat.lastIndex, 10000) }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 220.dp), lista) {
                items(chat) { (tu, t) -> T((if (tu) "Tú: " else "Ev: ") + t, 16, false, if (tu) Color(0xFFD1B8FF) else blanco) }
            }
            var texto by remember { mutableStateOf("") }
            OutlinedTextField(texto, { texto = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { T("Escríbele a Ev…", 15, false, Color(0xFFB3A6D1)) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(if (micro) "Detener voz" else "Hablar", micro) {
                    if (micro || ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) ev.alternarMicrofono()
                    else permiso.launch(Manifest.permission.RECORD_AUDIO)
                }
                Chip("Enviar", false) {
                    if (texto.isNotBlank() && ev.claveGemini.isNotBlank()) { ev.escribir(texto.trim()); texto = "" }
                }
            }
        }
    }
}
