package com.rutamoto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Text
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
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
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
fun Gatito(estado: EstadoEv, animo: AnimoEv?, abierto: Boolean, tam: Dp, modifier: Modifier = Modifier) {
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
    val ev = vm.ev
    DisposableEffect(ev) {
        val ciclo = (ctx as? ComponentActivity)?.lifecycle
        // Al salir de la app se cierra el micrófono.
        val observador = object : DefaultLifecycleObserver { override fun onStop(owner: LifecycleOwner) { ev.cerrar() } }
        ciclo?.addObserver(observador)
        onDispose { ciclo?.removeObserver(observador); ev.cerrar() }
    }
    // Apagado: se corta la sesión y el micrófono, y no se dibuja nada.
    if (!ui.evActivo) {
        SideEffect { ev.cerrar(); ev.abierto.value = false }
        return
    }
    val estado by ev.estado.collectAsState()
    val animo by ev.animo.collectAsState()
    val ambito = rememberCoroutineScope()
    val conClave = rememberConClave(ev)
    val hablar = rememberHablar(ev)
    // La clave llega de Firestore config/ev si hay sesión; la manual queda de respaldo.
    LaunchedEffect(Unit) {
        if (ev.claveGemini.isBlank()) Cuenta.claveEv(ctx)?.let { ev.claveGemini = it }
    }
    val chat by ev.chat.collectAsState()
    val micro by ev.microfono.collectAsState()
    val porConfirmar by ev.porConfirmar.collectAsState()
    val abierto by ev.abierto.collectAsState()
    var x by remember { mutableFloatStateOf(0f) }
    var y by remember { mutableFloatStateOf(0f) }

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
            if (ev.claveGemini.isBlank() && !Cuenta.haySesion(ctx)) ev.abierto.value = true
        },
        onFalla = { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.setEvVoz(false) }
    )

    val tema by ev.tema.collectAsState()
    val nivel by ev.nivel.collectAsState()
    // La misma escala reducida que el resto de la interfaz.
    val densidad = LocalDensity.current
    val chica = Density(densidad.density * (if (ui.guantes) 0.9f else 0.76f), minOf(densidad.fontScale, 1f))

    if (!abierto) {
        if (ui.panel == Panel.Ninguno) EvOrbe(estado, animo, tema, nivel, 104.dp, Modifier
            .align(Alignment.CenterStart)
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); x += d.x; y += d.y } }
            .clickable(interactionSource = null, indication = null, onClickLabel = "Abrir Ev") { ev.abierto.value = true }, chico = true)
        // Hablando sin abrir la conversación: una tarjeta chica dice qué está pasando.
        if (estado != EstadoEv.REPOSO || porConfirmar != null) CompositionLocalProvider(LocalDensity provides chica) {
            Row(
                Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)
                    .fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(Color(0xF5120B24))
                    .border(1.dp, Brush.horizontalGradient(listOf(EvLila, EvVioleta.copy(alpha = 0.2f))), RoundedCornerShape(36.dp))
                    .clickable { ev.abierto.value = true }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EvOrbe(estado, animo, tema, nivel, 72.dp, chico = true)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    T(estado.texto, 13, true, EvLila)
                    chat.lastOrNull()?.let { T(it.second.takeLast(120), 17, false, EvBlanco, maxLines = 3) }
                    porConfirmar?.let { Confirmacion(ev, it) }
                }
            }
        }
        return
    }
    BackHandler { ev.abierto.value = false }
    CompositionLocalProvider(LocalDensity provides chica) {
        EvPantalla(vm, ev, estado, animo, tema, nivel, chat, micro, porConfirmar, conClave, hablar)
    }
}

private val EvVioleta = Color(0xFF9D71E8)
private val EvLila = Color(0xFFD1B8FF)
private val EvBlanco = Color(0xFFF4EEFF)

private val ATAJOS = listOf(
    Triple("Gasolina en mi camino", Icons.Outlined.LocalGasStation, "Gasolineras en mi camino"),
    Triple("¿Cuánto falta?", Icons.Outlined.Route, "¿Cuánto me falta?"),
    Triple("Modo claro", Icons.Outlined.LightMode, "Pon el modo claro"),
    Triple("Bloquear adelante", Icons.Outlined.Block, "Bloquea adelante"),
    Triple("Siguiente canción", Icons.Outlined.MusicNote, "Pon la siguiente canción")
)

/** Botón redondo de vidrio. */
@Composable
private fun Redondel(icono: ImageVector, nombre: String, activo: Boolean = false, tam: Dp = 56.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(tam).clip(CircleShape)
            .background(if (activo) EvVioleta else Color(0x1FFFFFFF))
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable(onClickLabel = nombre, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icono, contentDescription = nombre, tint = EvBlanco, modifier = Modifier.size(tam * 0.46f)) }
}

/** La conversación a pantalla completa: Ev al centro, lo que dice en grande y el micrófono abajo. */
@Composable
private fun BoxScope.EvPantalla(
    vm: AppVM, ev: EvCliente, estado: EstadoEv, animo: AnimoEv?, tema: TemaEv, nivel: Float,
    chat: List<Pair<Boolean, String>>, micro: Boolean, porConfirmar: String?,
    conClave: (() -> Unit) -> Unit, hablar: () -> Unit
) {
    var historial by remember { mutableStateOf(false) }
    var teclado by remember { mutableStateOf(false) }
    var texto by remember { mutableStateOf("") }
    val deriva by rememberInfiniteTransition(label = "fondo").animateFloat(0f, 1f, infiniteRepeatable(tween(9000), RepeatMode.Reverse), label = "deriva")
    fun enviar() { if (texto.isNotBlank()) conClave { ev.escribir(texto.trim()); texto = "" } }

    BoxWithConstraints(
        Modifier.matchParentSize().background(Color(0xFF0A0714))
            .drawBehind {
                val a = Offset(size.width * (0.1f + 0.3f * deriva), size.height * 0.18f)
                val b = Offset(size.width * (0.95f - 0.3f * deriva), size.height * 0.78f)
                drawCircle(Brush.radialGradient(listOf(Color(0x665B2FB8), Color.Transparent), a, size.width * 0.9f), size.width * 0.9f, a)
                drawCircle(Brush.radialGradient(listOf(Color(0x44304CC4), Color.Transparent), b, size.width * 0.8f), size.width * 0.8f, b)
            }
            .clickable(interactionSource = null, indication = null) {}
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(18.dp)
    ) {
        val bajo = maxHeight < 560.dp
        val orbe = if (historial || teclado) 130.dp else if (bajo) 150.dp else 270.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Redondel(Icons.Outlined.KeyboardArrowDown, "Cerrar") { ev.abierto.value = false }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Row(
                        Modifier.clip(CircleShape).background(Color(0x1FFFFFFF)).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.size(9.dp).background(if (estado == EstadoEv.REPOSO) EvVioleta else Color(0xFFB6FF2E), CircleShape))
                        T("Ev · " + estado.texto, 15, true, EvBlanco, maxLines = 1)
                    }
                }
                Redondel(Icons.Outlined.History, "Conversación", historial) { historial = !historial }
                Redondel(Icons.Outlined.Tune, "Opciones de Ev") { ev.abierto.value = false; vm.panel(Panel.Ev) }
            }

            if (!bajo || (!historial && !teclado)) EvOrbe(estado, animo, tema, nivel, orbe, tocable = true)

            if (historial) {
                val lista = rememberLazyListState()
                LaunchedEffect(chat) { if (chat.isNotEmpty()) lista.scrollToItem(chat.lastIndex, 10000) }
                LazyColumn(Modifier.fillMaxWidth().weight(1f), lista, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(chat) { (tu, t) ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = if (tu) Alignment.CenterEnd else Alignment.CenterStart) {
                            T(t, 17, false, EvBlanco, Modifier.fillMaxWidth(0.85f).clip(RoundedCornerShape(22.dp))
                                .background(if (tu) Color(0x885B35A8) else Color(0x1FFFFFFF))
                                .padding(horizontal = 16.dp, vertical = 12.dp))
                        }
                    }
                }
            } else {
                // Subtítulos: lo último que dijiste en chico y la respuesta en grande.
                val rodar = rememberScrollState()
                LaunchedEffect(chat) { delay(50); rodar.animateScrollTo(rodar.maxValue) }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rodar), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val tuyo = chat.lastOrNull { it.first }?.second
                    val suyo = chat.lastOrNull()?.takeIf { !it.first }?.second
                    if (chat.isEmpty()) {
                        Text("¿A dónde rodamos?", color = EvBlanco, fontSize = 30.sp, fontFamily = Letra, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Text("Toca el micrófono o pídeme lo que sea de la app", color = EvLila, fontSize = 16.sp, fontFamily = Letra, textAlign = TextAlign.Center)
                    } else {
                        tuyo?.let { Text("“$it”", color = EvLila, fontSize = 16.sp, fontFamily = Letra, textAlign = TextAlign.Center) }
                        suyo?.let { Text(it, color = EvBlanco, fontSize = if (it.length > 140) 20.sp else 26.sp, lineHeight = if (it.length > 140) 27.sp else 33.sp, fontFamily = Letra, textAlign = TextAlign.Center) }
                    }
                }
            }

            porConfirmar?.let { Confirmacion(ev, it) }

            if (!bajo && !historial && !teclado) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ATAJOS.forEach { (nombre, icono, frase) ->
                    Column(
                        Modifier.width(128.dp).height(96.dp).clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(Color(0x33D1B8FF), Color(0x0FFFFFFF))))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
                            .clickable(onClickLabel = nombre) { conClave { ev.escribir(frase) } }.padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(icono, null, tint = EvLila, modifier = Modifier.size(28.dp))
                        T(nombre, 14, true, EvBlanco, maxLines = 2)
                    }
                }
            }

            if (teclado) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(texto, { texto = it }, Modifier.weight(1f), singleLine = true,
                    textStyle = TextStyle(color = EvBlanco), shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { enviar() }),
                    placeholder = { T("Escríbele a Ev…", 15, false, Color(0xFFB3A6D1)) })
                Redondel(Icons.Outlined.Send, "Enviar", true) { enviar() }
            }

            Row(
                Modifier.clip(CircleShape).background(Color(0x14FFFFFF)).border(1.dp, Color(0x22FFFFFF), CircleShape).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                Redondel(Icons.Outlined.Keyboard, "Teclado", teclado) { teclado = !teclado }
                val crece by animateFloatAsState(if (micro) 1f + nivel * 0.18f else 1f, tween(120), label = "micro")
                Box(
                    Modifier.size(88.dp).graphicsLayer { scaleX = crece; scaleY = crece }.clip(CircleShape)
                        .background(Brush.linearGradient(if (micro) listOf(Color(0xFFFF6B8B), Color(0xFFB83280)) else listOf(Color(0xFFB794FF), Color(0xFF5B35D8))))
                        .clickable(onClickLabel = if (micro) "Detener voz" else "Hablar") { hablar() },
                    contentAlignment = Alignment.Center
                ) { Icon(if (micro) Icons.Outlined.Stop else Icons.Outlined.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp)) }
                Redondel(Icons.Outlined.VolumeOff, "Callar a Ev") { ev.callar() }
            }
        }
    }
}

/** Lo delicado (borrar, compartir, quitar protecciones) se confirma a voz o con estos botones. */
@Composable
private fun Confirmacion(ev: EvCliente, que: String) {
    T("¿Confirmas: $que?", 17, true, EvBlanco)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("Sí, hazlo", true) { ev.confirmar() }
        Chip("No", false) { ev.cancelarConfirmacion() }
    }
}
