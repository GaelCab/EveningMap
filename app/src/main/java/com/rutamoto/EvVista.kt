package com.rutamoto

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.*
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

private const val APARICION_MS = 2200L

private fun animacion(a: AnimoEv) = when (a) {
    AnimoEv.FELIZ -> R.raw.ev_feliz
    AnimoEv.SORPRENDIDO -> R.raw.ev_sorprendido
    AnimoEv.TRISTE -> R.raw.ev_triste
    AnimoEv.SI -> R.raw.ev_si
    AnimoEv.NO -> R.raw.ev_no
    AnimoEv.APROBADO -> R.raw.ev_si_palomita
    AnimoEv.RECHAZADO -> R.raw.ev_no_tache
    AnimoEv.CELEBRA -> R.raw.ev_celebrando
    AnimoEv.RISA -> R.raw.ev_risa
    AnimoEv.ENAMORADO -> R.raw.ev_enamorado
    AnimoEv.GUINO -> R.raw.ev_guino
    AnimoEv.SALUDO -> R.raw.ev_saludo
    AnimoEv.CONFUNDIDO -> R.raw.ev_confundido
    AnimoEv.ENOJADO -> R.raw.ev_enojado
}

/** El gatito de Ev: WebP animado transparente según estado, gesto, música e inactividad. */
@Composable
fun Gatito(estado: EstadoEv, animo: AnimoEv?, abierto: Boolean, tam: Dp, modifier: Modifier = Modifier) {
    val musica by MediaBridge.estado.collectAsState()
    // La aparición solo se ve al abrirlo (en API 26-27 no hay animación y quedaría el primer cuadro, vacío).
    var intro by remember(abierto) { mutableStateOf(abierto && Build.VERSION.SDK_INT >= 28) }
    LaunchedEffect(abierto) { if (intro) { delay(APARICION_MS); intro = false } }
    var dormido by remember { mutableStateOf(false) }
    LaunchedEffect(estado, animo, abierto, musica.sonando) {
        dormido = false
        if (estado == EstadoEv.REPOSO && animo == null && !musica.sonando) { delay(60_000); dormido = true }
    }
    // Mientras contesta se ve hablando; la cara de gusto sale al terminar.
    val gesto = animo?.takeUnless { it == AnimoEv.FELIZ && estado == EstadoEv.RESPONDE }
    val recurso = when {
        // Si ya lo están atendiendo, se salta la aparición.
        intro && estado == EstadoEv.REPOSO && gesto == null -> R.raw.ev_aparicion
        gesto != null -> animacion(gesto)
        estado == EstadoEv.PIENSA -> R.raw.ev_pensando
        estado == EstadoEv.RESPONDE -> R.raw.ev_hablando
        estado == EstadoEv.ESCUCHA -> R.raw.ev_escuchando
        musica.sonando -> R.raw.ev_musica
        dormido -> R.raw.ev_dormido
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
                        (d as? AnimatedImageDrawable)?.apply {
                            // La aparición se queda en su último cuadro; las demás se repiten.
                            repeatCount = if (recurso == R.raw.ev_aparicion) 0 else AnimatedImageDrawable.REPEAT_INFINITE
                            start()
                        }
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
    var mx by remember { mutableFloatStateOf(0f) }
    var my by remember { mutableFloatStateOf(0f) }
    var historial by remember { mutableStateOf(false) }
    var teclado by remember { mutableStateOf(false) }
    var texto by remember { mutableStateOf("") }
    // Al hablarle (también con "Oye Ev") crece solo; sobre un panel abierto no estorba.
    val chateando = abierto || porConfirmar != null || (estado != EstadoEv.REPOSO && ui.panel == Panel.Ninguno)

    if (!chateando) {
        if (ui.panel == Panel.Ninguno) EvOrbe(estado, animo, tema, nivel, 96.dp, Modifier
            .align(Alignment.CenterStart)
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); x += d.x; y += d.y } }
            .clickable(interactionSource = null, indication = null, onClickLabel = "Abrir Ev") { ev.abierto.value = true }, chico = true)
        return
    }
    fun cerrar() {
        ev.callar()
        if (ev.microfono.value) ev.alternarMicrofono()
        ev.cancelarConfirmacion()
        ev.abierto.value = false
    }
    BackHandler { cerrar() }
    fun enviar() { if (texto.isNotBlank()) conClave { ev.escribir(texto.trim()); texto = "" } }

    // Ev grande flotando sobre el mapa con su globo; se arrastra desde el gato.
    CompositionLocalProvider(LocalDensity provides chica) {
        Column(
            Modifier.align(Alignment.BottomCenter)
                .offset { IntOffset(mx.roundToInt(), my.roundToInt()) }
                .windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)
                .widthIn(max = 520.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val bajo = LocalConfiguration.current.screenHeightDp < 500
            EvOrbe(estado, animo, tema, nivel, if (bajo) 110.dp else 190.dp, Modifier
                .pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); mx += d.x; my += d.y } }, tocable = true)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xF2171226))
                    .border(1.dp, Color(0x559D71E8), RoundedCornerShape(30.dp))
                    .clickable(interactionSource = null, indication = null) {}
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val tuyo = chat.lastOrNull { it.first }?.second
                val suyo = chat.lastOrNull()?.takeIf { !it.first }?.second
                if (historial && chat.isNotEmpty()) {
                    val lista = rememberLazyListState()
                    LaunchedEffect(chat) { lista.scrollToItem(chat.lastIndex, 10000) }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = if (bajo) 90.dp else 240.dp), lista, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(chat) { (tu, t) -> T((if (tu) "Tú: " else "Ev: ") + t, 16, false, if (tu) EvLila else EvBlanco) }
                    }
                } else {
                    T(tuyo ?: estado.texto, 14, false, EvLila, maxLines = 2)
                    val rodar = rememberScrollState()
                    LaunchedEffect(suyo) { delay(50); rodar.animateScrollTo(rodar.maxValue) }
                    Box(Modifier.fillMaxWidth().heightIn(max = if (bajo) 60.dp else 110.dp).verticalScroll(rodar)) {
                        T(suyo ?: if (chat.isEmpty()) "¿Qué hacemos?" else estado.texto, 19, false, EvBlanco)
                    }
                }
                porConfirmar?.let { Confirmacion(ev, it) }
                if (teclado) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(texto, { texto = it }, Modifier.weight(1f), singleLine = true,
                        textStyle = TextStyle(color = EvBlanco), shape = CircleShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { enviar() }),
                        placeholder = { T("Escríbele a Ev…", 15, false, Color(0xFFB3A6D1)) })
                    Redondel(Icons.Outlined.Send, "Enviar", true) { enviar() }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Redondel(Icons.Outlined.Keyboard, "Teclado", teclado) { teclado = !teclado; ev.abierto.value = true }
                    Redondel(Icons.Outlined.History, "Conversación", historial) { historial = !historial; ev.abierto.value = true }
                    Redondel(if (micro) Icons.Outlined.Stop else Icons.Outlined.Mic, if (micro) "Detener voz" else "Hablar", true, 68.dp) {
                        ev.abierto.value = true
                        hablar()
                    }
                    Redondel(Icons.Outlined.VolumeOff, "Callar a Ev") { ev.callar() }
                    Redondel(Icons.Outlined.Close, "Cerrar") { cerrar() }
                }
            }
        }
    }
}

private val EvVioleta = Color(0xFF9D71E8)
private val EvLila = Color(0xFFD1B8FF)
private val EvBlanco = Color(0xFFF4EEFF)

/** Botón redondo de vidrio. */
@Composable
private fun Redondel(icono: ImageVector, nombre: String, activo: Boolean = false, tam: Dp = 52.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(tam).clip(CircleShape)
            .background(if (activo) EvVioleta else Color(0x1FFFFFFF))
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable(onClickLabel = nombre, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icono, contentDescription = nombre, tint = EvBlanco, modifier = Modifier.size(tam * 0.46f)) }
}

/** Lo delicado (borrar, compartir, quitar protecciones) se confirma a voz o con estos botones. */
@Composable
private fun Confirmacion(ev: EvCliente, que: String) {
    T("¿Confirmas: $que?", 17, true, EvBlanco)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("Sí, hazlo", true) { ev.confirmar() }
        Chip("No", false) { ev.rechazar() }
    }
}
