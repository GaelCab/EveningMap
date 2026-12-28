package com.rutamoto

import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.LocalGasStation
import android.content.res.Configuration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.key
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// ---------- Piezas básicas (todas pensadas para usarse con guantes) ----------

@Composable
fun T(
    texto: String,
    tam: Int = 16,
    bold: Boolean = false,
    color: Color = LocalPal.current.texto,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = texto,
        modifier = modifier,
        color = color,
        // Poppins es más ancha que la letra del sistema: se achica un poco.
        fontSize = (tam * 0.92f).sp,
        fontFamily = Poppins,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        // Los títulos grandes van un poco más juntos; las etiquetas chicas, más abiertas.
        letterSpacing = if (tam >= 24) (-0.5).sp else if (tam <= 13) 0.3.sp else 0.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun Boton(
    icono: ImageVector,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activo: Boolean = false,
    tam: Dp = 64.dp,
    fondo: Color? = null,
    tinta: Color? = null,
    borde: Color? = null
) {
    val pal = LocalPal.current
    val bg = fondo ?: if (activo) pal.primario else pal.vidrio
    val fg = tinta ?: if (activo) pal.sobre else pal.texto
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.86f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "boton")
    val bgAnim by animateColorAsState(bg, tween(250), label = "fondo")
    Box(
        modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .size(tam)
            .sombraViva(if (activo) 16.dp else 10.dp, CircleShape, if (activo) pal.primario else Color.Black)
            .clip(CircleShape)
            .background(if (activo && fondo == null) pal.degradado() else Brush.verticalGradient(listOf(bgAnim, bgAnim.copy(alpha = 0.80f))))
            .border(2.dp, if (borde != null) Brush.linearGradient(listOf(borde, borde.copy(alpha = 0.4f))) else if (activo) Brush.linearGradient(listOf(Color.White.copy(alpha = 0.8f), Color.Black)) else pal.brillo(), CircleShape)
            .clickable(interactionSource = toque, indication = LocalIndication.current, onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = desc, tint = fg, modifier = Modifier.size(tam * 0.46f))
    }
}

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    borde: Color? = null,
    fondo: Color? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(26.dp)
    Column(
        modifier
            .entrada()
            .fillMaxWidth()
            .sombraViva(20.dp, forma, if (pal.oscuro) pal.acento else Color.Black)
            .clip(forma)
            .background(if (fondo != null) Brush.verticalGradient(listOf(fondo, fondo.copy(alpha = 0.85f))) else pal.fondoPanel())
            .border(2.dp, if (borde != null) Brush.linearGradient(listOf(borde, borde.copy(alpha = 0.35f))) else pal.brillo(), forma)
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 350f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = contenido
    )
}

/** Letra de cartel: mayúsculas, pesada e inclinada, para lo que se lee de un vistazo. */
@Composable
fun D(texto: String, tam: Int, color: Color = LocalPal.current.texto, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(
        text = texto.uppercase(),
        modifier = modifier,
        color = color,
        fontSize = tam.sp,
        lineHeight = (tam * 1.1f).sp,
        fontFamily = Display,
        fontWeight = FontWeight.Bold,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/** Las tarjetas y paneles aparecen deslizándose. */
@Composable
fun Modifier.entrada(desde: Float = 40f): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 300f)) }
    return this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        translationY = (1f - a.value) * desde * density
    }
}

/** Entrada escalonada desde la izquierda. */
@Composable
fun Modifier.aparecer(retraso: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(retraso.toLong())
        a.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 300f))
    }
    return this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        translationX = (1f - a.value) * -60f * density
    }
}

/** Pantalla de bienvenida. */
@Composable
fun Bienvenida() {
    val pal = LocalPal.current
    var visible by remember { mutableStateOf(true) }
    val alfa = remember { Animatable(1f) }
    val zoom = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        zoom.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 200f))
        delay(500)
        alfa.animateTo(0f, tween(450))
        visible = false
    }
    if (!visible) return
    val ondas = rememberInfiniteTransition(label = "ondas")
    val onda by ondas.animateFloat(0f, 1f, infiniteRepeatable(tween(1100)), label = "onda")
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = alfa.value }.background(pal.bg), contentAlignment = Alignment.Center) {
        // Resplandor difuso detrás del logo (blur real en Android 12+).
        Box(Modifier.size(280.dp).haloDifuso(40.dp).background(Brush.radialGradient(listOf(pal.secundario.copy(alpha = 0.55f), Color.Transparent)), CircleShape))
        listOf(0f, 0.33f, 0.66f).forEach { desfase ->
            val v = (onda + desfase) % 1f
            Box(
                Modifier
                    .size(180.dp)
                    .graphicsLayer { scaleX = 0.6f + v * 1.6f; scaleY = 0.6f + v * 1.6f; alpha = 1f - v }
                    .border(3.dp, pal.brillo(), CircleShape)
            )
        }
        Column(
            Modifier.graphicsLayer { scaleX = zoom.value; scaleY = zoom.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(painterResource(R.drawable.ic_gato), null, Modifier.size(180.dp).sombraViva(30.dp, CircleShape, pal.secundario).clip(CircleShape).background(Brush.radialGradient(listOf(pal.secundario, Color(0xFF4A0E8F)))))
            D("Evening Map", 40, pal.acento)
        }
    }
}

fun anguloGiro(tipo: Int): Float = when (tipo) {
    15 -> -90f
    14 -> -135f
    16 -> -45f
    13 -> -180f
    3 -> -90f
    19, 21 -> -45f
    24 -> -30f
    10 -> 90f
    11 -> 135f
    9 -> 45f
    12 -> 180f
    2 -> 90f
    18, 20 -> 45f
    23 -> 30f
    else -> 0f
}

// ---------- Pantalla principal ----------

@Composable
fun RutaMotoApp(vm: AppVM, onVoz: () -> Unit, onAcceso: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    var hora by remember { mutableIntStateOf(java.time.LocalTime.now().hour) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            hora = java.time.LocalTime.now().hour
        }
    }
    val base = paleta(ui.tema, hora)
    // De noche: fondos casi sólidos y texto blanco.
    val noche = ui.brilloNoche && base.oscuro
    val pal = if (noche) base.copy(vidrio = base.vidrio.copy(alpha = 0.98f), texto = Color.White) else base
    val actividad = ctx as? android.app.Activity
    LaunchedEffect(noche) {
        actividad?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = if (noche) 0.4f else -1f } }
    }
    val holder = remember { MapaHolder(ctx, vm) }

    // El botón "Atrás" cierra lo que esté abierto en vez de salir de la app.
    BackHandler(ui.panel != Panel.Ninguno || ui.soloMapa || ui.sugerencias.isNotEmpty() || ui.navegando || ui.destino != null || ui.cercanos.isNotEmpty()) {
        when {
            ui.cercanos.isNotEmpty() -> vm.cerrarCercanos()
            ui.panel == Panel.Apps -> vm.panel(Panel.Ajustes)
            ui.panel == Panel.AppsMusica -> vm.panel(Panel.Musica)
            ui.panel != Panel.Ninguno -> vm.panel(Panel.Ninguno)
            ui.soloMapa -> vm.soloMapa(false)
            ui.sugerencias.isNotEmpty() -> vm.sugerir("")
            ui.navegando -> vm.aviso("Para terminar la ruta toca el botón rojo.")
            else -> vm.limpiar()
        }
    }

    RutaTheme(pal) {
        Box(Modifier.fillMaxSize().background(pal.bg)) {
            MapaView(holder, ui, pal, Modifier.fillMaxSize())
            // Toda la interfaz va reducida (el mapa no); el modo guantes la agranda un poco.
            val densidad = LocalDensity.current
            val chica = Density(densidad.density * (if (ui.guantes) 0.9f else 0.76f), minOf(densidad.fontScale, 1f))
            CompositionLocalProvider(LocalDensity provides chica) {
                Interfaz(vm, ui, holder, onVoz, onAcceso)
                // La música sigue a la vista aunque escondas lo demás.
                // Con un panel abajo, la música va dentro de él como tira y no encima de los números.
                val conHoja = ui.cercanos.isNotEmpty() || (!ui.soloMapa && (ui.navegando || ui.rutas.isNotEmpty()))
                VentanaMusica(vm, ui, ui.miniMusica && !conHoja && ui.panel == Panel.Ninguno && ui.sugerencias.isEmpty(), onAcceso)
            }
            AvisosFlotantes(vm, ui, Modifier.align(Alignment.Center))
            ui.rutaComp?.let { r ->
                Box(Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)) {
                    Tarjeta {
                        T(r.de + " compartió una ruta", 20, true)
                        T(r.paradas.size.toString() + " parada(s): " + r.paradas.joinToString(" → ") { it.nombre }, 16, false, maxLines = 3)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("Aceptar", true) { vm.aceptarRuta() }
                            Chip("Ignorar", false) { vm.ignorarRuta() }
                        }
                    }
                }
            }
            if (ui.cuentaChoque >= 0) {
                Box(
                    Modifier.fillMaxSize().background(Color(0xD9B71C1C)).clickable { vm.cancelarChoque() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        T(if (ui.simulacro) "SIMULACRO" else "POSIBLE CHOQUE", 30, true, Color.White)
                        T(ui.cuentaChoque.toString(), 120, true, Color.White)
                        T("Avisaré a tus contactos al llegar a 0", 18, false, Color.White)
                        Box(
                            Modifier.clip(RoundedCornerShape(28.dp)).background(Color.White).padding(horizontal = 40.dp, vertical = 24.dp)
                        ) { T("ESTOY BIEN · CANCELAR", 24, true, Color(0xFFB71C1C)) }
                    }
                }
            }
            Bienvenida()
        }
    }
}

@Composable
fun Interfaz(vm: AppVM, ui: Ui, holder: MapaHolder, onVoz: () -> Unit, onAcceso: () -> Unit) {
    val horizontal = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        var menu by remember { mutableStateOf(false) }
        val inicio = ui.destino == null && ui.rutas.isEmpty() && ui.cercanos.isEmpty() && !ui.navegando
        Mensajes(vm, ui)
        if (ui.panel != Panel.Ninguno) {
            PanelActivo(vm, ui, onAcceso, Modifier.weight(1f))
        } else {
            // Las tres piezas: arriba (búsqueda o giro), botones del mapa y abajo (ruta).
            val arriba: @Composable () -> Unit = {
                if (ui.navegando) TarjetaGiro(ui)
                else if (!ui.soloMapa && ui.cercanos.isEmpty()) TarjetaBusqueda(vm, ui, onVoz)
                if (ui.verCategorias && ui.navegando) Tarjeta { Categorias(vm, ui) }
                ui.alerta?.let { AlertaPeligro(vm, ui, it) }
            }
            val abajo: @Composable () -> Unit = {
                if (ui.cercanos.isNotEmpty()) TarjetaCercanos(vm, ui)
                else if (ui.navegando) { if (!ui.soloMapa) BarraNav(vm, ui) }
                else if (!ui.soloMapa && ui.rutas.isNotEmpty()) HojaRuta(vm, ui)
            }
            val botones: @Composable () -> Unit = {
                if (ui.soloMapa) {
                    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                        Boton(Icons.Rounded.Visibility, "Mostrar controles", { vm.soloMapa(false) }, activo = true)
                    }
                } else {
                    Controles(vm, ui, holder, horizontal && !ui.navegando && (menu || !inicio))
                }
            }
            if (horizontal) {
                // En horizontal todo va en una columna a la izquierda, que se puede deslizar.
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    val columna = Modifier.width(380.dp).fillMaxHeight()
                    Column(
                        if (ui.navegando) columna else columna.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        arriba()
                        if (ui.navegando) Spacer(Modifier.weight(1f))
                        abajo()
                    }
                    BotonSeguir(vm, ui, Modifier.weight(1f).fillMaxHeight())
                    if (!ui.navegando && ui.velKmh > 5f) Velocimetro(ui)
                    botones()
                }
            } else {
                arriba()
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    if (!ui.navegando && ui.velKmh > 5f) Velocimetro(ui)
                    BotonSeguir(vm, ui, Modifier.weight(1f).fillMaxHeight())
                    botones()
                }
                abajo()
            }
        }
        if (!ui.soloMapa && !ui.navegando) {
            if (ui.panel == Panel.Ninguno && inicio && ui.sugerencias.isEmpty()) BarraInicio(vm, ui, menu) { menu = !menu }
            // La barra sube y baja en vez de aparecer de golpe.
            AnimatedVisibility(
                visible = !horizontal && (menu || !inicio || ui.panel != Panel.Ninguno),
                enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = 350f)) { it } + expandVertically() + fadeIn(),
                exit = slideOutVertically(tween(200)) { it } + shrinkVertically(tween(220)) + fadeOut(tween(160))
            ) { Tabs(vm, ui) }
        }
    }
}

@Composable
fun AvisosFlotantes(vm: AppVM, ui: Ui, modifier: Modifier) {
    val pal = LocalPal.current
    Column(modifier.fillMaxWidth(0.92f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ui.avisos.forEach { n ->
            key(n.id) {
                Tarjeta(Modifier.clickable { vm.cerrarAviso(n.id) }) {
                    T(n.app.uppercase(), 13, true, pal.acento)
                    if (n.titulo.isNotEmpty()) T(n.titulo, 20, true, maxLines = 2)
                    if (n.texto.isNotEmpty()) T(n.texto, 18, false, maxLines = 3)
                }
            }
        }
    }
}

// ---------- Búsqueda ----------

@Composable
fun TarjetaBusqueda(vm: AppVM, ui: Ui, onVoz: () -> Unit) {
    val pal = LocalPal.current
    var texto by remember { mutableStateOf("") }
    val foco = LocalFocusManager.current
    LaunchedEffect(ui.destino) {
        texto = ""
        foco.clearFocus()
    }
    // Con destino elegido la tarjeta se encoge para dejar ver la ruta.
    val corta = ui.destino != null && ui.sugerencias.isEmpty()
    Tarjeta {
        if (ui.destino == null && ui.sugerencias.isEmpty()) {
            val h = java.time.LocalTime.now().hour
            val saludo = if (h < 6 || h >= 19) "Buenas noches" else if (h < 12) "Buenos días" else "Buenas tardes"
            T(saludo + (if (ui.nombre.isNotBlank()) ", " + ui.nombre else "") + " · ¿A dónde rodamos?", 16, true, pal.acento, Modifier.aparecer(150), maxLines = 1)
        }
        if (!corta || ui.rodadaOn) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier
                    .weight(1f)
                    .height(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(pal.chip.copy(alpha = if (pal.oscuro) 0.55f else 1f))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = pal.acento)
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = texto,
                    onValueChange = {
                        if (it != texto) {
                            texto = it
                            vm.sugerir(it)
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Poppins, color = pal.texto, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(pal.acento),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.buscar(texto) }),
                    modifier = Modifier.weight(1f).onFocusChanged {
                        if (it.isFocused && texto.isEmpty()) vm.mostrarRecientes()
                    },
                    decorationBox = { campo ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (texto.isEmpty()) T("Buscar destino…", 20, false, pal.texto.copy(alpha = 0.55f))
                            campo()
                        }
                    }
                )
            }
            if (texto.isNotEmpty()) {
                Boton(Icons.Rounded.Close, "Borrar texto", { texto = ""; vm.sugerir("") }, tam = 52.dp)
            }
            Boton(Icons.Rounded.Mic, "Buscar por voz", onVoz, activo = true)
        }
        if (ui.rodadaOn) T("Rodada: ${ui.paradas.size} parada(s). Busca otro lugar para añadir.", 15, true, pal.acento)
        if (!corta) Categorias(vm, ui)
        if (ui.buscando || ui.calculando) {
            T(if (ui.buscando) "Buscando…" else "Calculando rutas…", 16, true, pal.acento)
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = pal.acento, trackColor = pal.chip)
        }
        if (ui.sugerencias.isNotEmpty()) {
            Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                if (ui.sugerencias.size > 1) Chip("Ver en el mapa", true) { vm.verEnMapa() }
                ui.sugerencias.forEachIndexed { i, l ->
                    key(l.nombre, l.lat, l.lon) {
                        val lejos = ui.yo?.let { fmtD(dist(it, LatLon(l.lat, l.lon))) + " · " } ?: ""
                        Box(Modifier.aparecer(i * 55)) { FilaLugar(l.nombre, lejos + l.detalle) { vm.elegirDestino(l) } }
                    }
                }
            }
        }
        val d = ui.destino
        if (d != null) {
            val esFav = ui.favoritos.any { Math.abs(it.lat - d.lat) < 1e-5 && Math.abs(it.lon - d.lon) < 1e-5 }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Place, contentDescription = null, tint = pal.acento)
                T(d.nombre, 20, true, modifier = Modifier.weight(1f), maxLines = 1)
                Boton(if (esFav) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorito", { vm.toggleFavorito() }, tam = 52.dp, activo = esFav)
                Boton(Icons.Rounded.Close, "Quitar destino", { vm.limpiar() }, tam = 52.dp)
            }
            ui.errorRuta?.let {
                T(it, 15, true, pal.acento, maxLines = 3)
                if (!ui.calculando) Chip("Reintentar", true) { vm.calcular() }
            }
        }
    }
}

@Composable
fun FilaLugar(titulo: String, detalle: String, onClick: () -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.aparecer(40).fillMaxWidth().pulsable(onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(pal.acento.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Place, contentDescription = null, tint = pal.acento)
        }
        Column(Modifier.weight(1f)) {
            T(titulo, 18, true, maxLines = 1)
            if (detalle.isNotEmpty()) T(detalle, 14, false, pal.texto.copy(alpha = 0.7f), maxLines = 1)
        }
    }
}

@Composable
fun Categorias(vm: AppVM, ui: Ui) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!ui.navegando && ui.destino == null) {
            ui.favoritos.filter { it.nombre == "Casa" || it.nombre == "Trabajo" }.forEach { f ->
                Chip(f.nombre, true) { vm.elegirDestino(Lugar(f.nombre, f.lat, f.lon)) }
            }
        }
        Chip("Gasolina", false, Icons.Rounded.LocalGasStation) { vm.buscarCercanos("amenity:fuel", "Gasolinera") }
        Chip("Comida", false, Icons.Rounded.Restaurant) { vm.buscarCercanos("amenity:restaurant", "Restaurante") }
        Chip("Taller moto", false, Icons.Rounded.Build) { vm.buscarCercanos("shop:motorcycle", "Taller de motos") }
        Chip("Café", false, Icons.Rounded.LocalCafe) { vm.buscarCercanos("amenity:cafe", "Café") }
        Chip("Tienda", false, Icons.Rounded.Storefront) { vm.buscarCercanos("shop:convenience", "Tienda") }
        Chip("Hospital", false, Icons.Rounded.LocalHospital) { vm.buscarCercanos("amenity:hospital", "Hospital") }
    }
}

/** Lista de los lugares que se ven en el mapa, para elegir cuál meter a la ruta. */
@Composable
fun TarjetaCercanos(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val lejos = { l: Lugar -> ui.yo?.let { fmtD(dist(it, LatLon(l.lat, l.lon))) } ?: "" }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("${ui.cercanos.size} lugares · toca un número", 18, true, modifier = Modifier.weight(1f))
            Boton(Icons.Rounded.Close, "Cerrar lugares", { vm.cerrarCercanos() }, tam = 52.dp)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ui.cercanos.forEachIndexed { i, l ->
                Chip("${i + 1} · ${lejos(l)}", i == ui.elegido) { vm.elegirCercano(i) }
            }
        }
        ui.cercanos.getOrNull(ui.elegido)?.let { l ->
            T(l.nombre, 24, true, maxLines = 2)
            T(lejos(l) + " · " + l.detalle, 15, false, pal.texto.copy(alpha = 0.75f), maxLines = 2)
            Chip(if (ui.destino == null) "Ir aquí" else "Añadir como parada", true) { vm.agregarCercano() }
        }
    }
}

/** Aviso grande de peligro, con botones para confirmar o descartar usando guantes. */
@Composable
fun AlertaPeligro(vm: AppVM, ui: Ui, p: Peligro) {
    val pal = LocalPal.current
    val latido = rememberInfiniteTransition(label = "alerta")
    val brillo by latido.animateFloat(0.5f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "brillo")
    val minutos = ((System.currentTimeMillis() - p.t) / 60000).coerceAtLeast(0)
    val hace = if (minutos < 60) "hace $minutos min" else "hace ${minutos / 60} h"
    Tarjeta(Modifier.border(3.dp, Color(0xFFFF7A00).copy(alpha = brillo), RoundedCornerShape(24.dp))) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            T(simboloPeligro(p.tipo), 40)
            Column(Modifier.weight(1f)) {
                T(p.tipo, 22, true, maxLines = 1)
                T(
                    "A " + fmtD(ui.alertaDist.toDouble()) + " · " + hace + (if (p.si > 0) " · ${p.si} lo confirman" else ""),
                    15, false, pal.texto.copy(alpha = 0.8f), maxLines = 2
                )
            }
            Boton(Icons.Rounded.Close, "Cerrar aviso", { vm.cerrarAlerta() }, tam = 48.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("Sigue ahí", true) { vm.votar(p, true) }
            Chip("Ya no está", false) { vm.votar(p, false) }
        }
    }
}

// ---------- Ruta antes de salir ----------

@Composable
fun HojaRuta(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val r = ui.rutas.getOrNull(ui.actual) ?: return
    Tarjeta(borde = pal.acento, fondo = if (pal.oscuro) Color(0xFF0A0A0D) else null) {
        if (ui.miniMusica) TiraMusica()
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ui.rutas.forEachIndexed { i, ru ->
                Chip((if (i == 0) "Rápida " else "Alterna ") + fmtMin(ru.seg), i == ui.actual, morado = true) { vm.elegirRuta(i) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val segundos by animateFloatAsState(r.seg.toFloat(), tween(600), label = "seg")
                val kilometros by animateFloatAsState(r.km.toFloat(), tween(600), label = "km")
                D(fmtMin(segundos.toDouble()), 38, pal.acento)
                D(fmtKm(kilometros.toDouble()), 22)
                T("Llegas a las " + hora(System.currentTimeMillis() + (r.seg * 1000).toLong()), 17, false, pal.texto.copy(alpha = 0.8f))
            }
            val latido = rememberInfiniteTransition(label = "ir")
            val pulso by latido.animateFloat(1f, 1.08f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "pulso")
            Box(
                Modifier
                    .graphicsLayer { scaleX = pulso; scaleY = pulso }
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(pal.degradado())
                    .border(3.dp, Color.Black, CircleShape)
                    .clickable(onClickLabel = "Iniciar ruta") { vm.empezar() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, tint = pal.sobre, modifier = Modifier.size(38.dp))
                    D("IR", 28, pal.sobre)
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Sin autopistas", ui.sinAutopistas) { vm.setSinAutopistas(!ui.sinAutopistas) }
            Chip("Sin peajes", ui.sinPeajes) { vm.setSinPeajes(!ui.sinPeajes) }
            Chip("Sin tierra", ui.sinTierra) { vm.setSinTierra(!ui.sinTierra) }
            Chip(if (ui.rodadaOn) "Rodada: ${ui.paradas.size}" else "Rodada", ui.rodadaOn) { vm.panel(Panel.Grupo) }
            Chip("Bloquear tramo", ui.tramoModo) { vm.toggleTramo() }
            if (ui.tramos.isNotEmpty() || ui.bloqueos.isNotEmpty()) Chip("Quitar bloqueos", false) { vm.quitarBloqueos() }
            Chip("Detalles", false) { vm.panel(Panel.Detalles) }
            Chip("= Casa", false) { vm.guardarComo("Casa") }
            Chip("= Trabajo", false) { vm.guardarComo("Trabajo") }
        }
    }
}

// ---------- Navegando ----------

@Composable
fun TarjetaGiro(ui: Ui) {
    val pal = LocalPal.current
    val r = ui.rutas.getOrNull(ui.actual)
    val m = r?.maniobras?.getOrNull(ui.sig)
    // Al pasar de maniobra, la tarjeta da un pequeño salto para llamar la atención.
    val salto = remember { Animatable(1f) }
    LaunchedEffect(ui.sig) {
        salto.snapTo(0.9f)
        salto.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 300f))
    }
    Tarjeta(Modifier.graphicsLayer { scaleX = salto.value; scaleY = salto.value }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val giro by animateFloatAsState(if (m != null) anguloGiro(m.tipo) else 0f, spring(dampingRatio = 0.5f, stiffness = 200f), label = "giro")
            val metros by animateIntAsState(ui.distSig.roundToInt(), tween(900), label = "metros")
            if (m != null && m.tipo in 4..6) {
                Icon(Icons.Rounded.Place, contentDescription = null, tint = pal.acento, modifier = Modifier.size(72.dp))
            } else {
                Icon(
                    Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = pal.acento,
                    modifier = Modifier.size(72.dp).rotate(giro)
                )
            }
            Column(Modifier.weight(1f)) {
                D("En " + fmtD(metros.toDouble()), 38, pal.acento)
                T(m?.instruccion ?: "Sigue la ruta", 21, true, pal.texto.copy(alpha = 0.9f), maxLines = 2)
                r?.maniobras?.getOrNull(ui.sig + 1)?.let { luego ->
                    T("Luego: " + luego.instruccion, 14, false, pal.texto.copy(alpha = 0.65f), maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun BarraNav(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    Tarjeta(borde = pal.acento, fondo = if (pal.oscuro) Color(0xFF0A0A0D) else null) {
        if (ui.miniMusica) TiraMusica()
        BarraViaje(ui)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val vel by animateIntAsState(ui.velKmh.roundToInt(), tween(600), label = "vel")
                T(vel.toString(), 52, true, if (ui.limiteVel > 0 && vel > ui.limiteVel) Color(0xFFFF5252) else pal.texto)
                T("km/h", 15, true, pal.acento)
            }
            Column(Modifier.weight(1f)) {
                D(fmtMin(ui.restSeg), 30)
                T(fmtKm(ui.restKm) + " · " + hora(System.currentTimeMillis() + (ui.restSeg * 1000).toLong()), 16, false, pal.texto.copy(alpha = 0.85f), maxLines = 1)
            }
            Boton(Icons.Rounded.AddLocationAlt, "Cambiar ruta o añadir parada", { vm.panel(Panel.Parada) }, tam = 72.dp, activo = true)
            Boton(Icons.Rounded.Stop, "Terminar ruta", { vm.detener() }, tam = 72.dp, fondo = Color(0xFFD93025), tinta = Color.White)
        }
    }
}

@Composable
fun Velocimetro(ui: Ui) {
    val pal = LocalPal.current
    val vel by animateIntAsState(ui.velKmh.roundToInt(), tween(600), label = "velFlotante")
    val pasado = ui.limiteVel > 0 && vel > ui.limiteVel
    val borde by animateColorAsState(if (pasado) Color(0xFFFF5252) else pal.acento, tween(300), label = "velBorde")
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
        Column(
            Modifier.entrada().size(92.dp).sombraViva(18.dp, CircleShape, borde).clip(CircleShape).background(pal.fondoCristal()).border(4.dp, Brush.linearGradient(listOf(borde, borde.copy(alpha = 0.35f))), CircleShape),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            T(vel.toString(), 32, true)
            T("km/h", 12, true, pal.acento)
        }
    }
}

// ---------- Controles del mapa y pestañas ----------

@Composable
fun Controles(vm: AppVM, ui: Ui, holder: MapaHolder, conPestanas: Boolean) {
    // Solo lo importante a la vista; lo demás sale con el botón "Más".
    var mas by remember { mutableStateOf(false) }
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 350f)),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Boton(Icons.Rounded.MyLocation, "Mi ubicación", { vm.centrar() }, activo = ui.siguiendo, modifier = Modifier.aparecer(0))
        Boton(Icons.Rounded.VisibilityOff, "Esconder interfaz", { vm.soloMapa(true) }, modifier = Modifier.aparecer(20))
        Boton(Icons.Rounded.MusicNote, if (ui.miniMusica) "Ocultar música" else "Mostrar música", { vm.setMiniMusica(!ui.miniMusica) }, activo = ui.miniMusica, modifier = Modifier.aparecer(30))
        if (ui.navegando || ui.destino != null) Boton(Icons.Rounded.Warning, "Reportar peligro", { vm.panel(Panel.Peligros) }, modifier = Modifier.aparecer(60), borde = Color(0xFFFF4FD8))
        if (ui.navegando) Boton(Icons.Rounded.Block, "Tramo cerrado adelante", { vm.bloquearAdelante() }, modifier = Modifier.aparecer(120))
        Boton(if (mas) Icons.Rounded.Close else Icons.Rounded.MoreVert, "Más opciones", { mas = !mas }, activo = mas, modifier = Modifier.aparecer(180))
        if (mas) {
            if (!ui.navegando) Boton(Icons.Rounded.Block, "Evitar calles", { vm.toggleEvitar() }, activo = ui.evitando, modifier = Modifier.aparecer(0))
            if (ui.rutas.isNotEmpty()) Boton(Icons.Rounded.Timeline, "Seleccionar tramo bloqueado", { vm.toggleTramo() }, activo = ui.tramoModo, modifier = Modifier.aparecer(40))
            Boton(Icons.Rounded.Groups, "Grupo y rodada", { vm.panel(Panel.Grupo) }, activo = ui.miembros.isNotEmpty() || ui.rodadaOn, modifier = Modifier.aparecer(80))
            Boton(Icons.Rounded.Add, "Acercar", { holder.zoom(1) }, modifier = Modifier.aparecer(120))
            Boton(Icons.Rounded.Remove, "Alejar", { holder.zoom(-1) }, modifier = Modifier.aparecer(160))
        }
        if (conPestanas) {
            Boton(Icons.Rounded.TwoWheeler, "Mi moto", { vm.panel(Panel.Moto) }, activo = ui.grupo.isNotBlank(), modifier = Modifier.aparecer(220))
            Boton(Icons.Rounded.LibraryMusic, "Música", { vm.panel(Panel.Musica) }, modifier = Modifier.aparecer(240))
            Boton(Icons.Rounded.Star, "Favoritos", { vm.panel(Panel.Favoritos) }, modifier = Modifier.aparecer(300))
            Boton(Icons.Rounded.Settings, "Ajustes", { vm.panel(Panel.Ajustes) }, modifier = Modifier.aparecer(360))
        }
    }
}

@Composable
fun Tabs(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(24.dp)
    val activa = when (ui.panel) {
        Panel.Musica, Panel.AppsMusica -> 1
        Panel.Moto, Panel.Grupo, Panel.Peligros, Panel.Seguridad -> 2
        Panel.Favoritos -> 3
        Panel.Ajustes, Panel.Apps -> 4
        else -> 0
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .sombraViva(22.dp, forma, if (pal.oscuro) pal.acento else Color.Black)
            .clip(forma)
            .background(pal.fondoCristal())
            .border(1.5.dp, pal.brillo(), forma)
            .padding(4.dp)
    ) {
        val ancho = maxWidth / 5
        val x by animateDpAsState(ancho * activa, spring(dampingRatio = 0.7f, stiffness = 320f), label = "indicador")
        Box(Modifier.offset(x = x).width(ancho).height(76.dp).sombraViva(14.dp, RoundedCornerShape(18.dp), pal.primario).clip(RoundedCornerShape(18.dp)).background(pal.degradado()))
        Row(Modifier.fillMaxWidth()) {
            Pestana(Icons.Rounded.Map, "Mapa", activa == 0, Modifier.weight(1f)) { vm.panel(Panel.Ninguno) }
            Pestana(Icons.Rounded.MusicNote, "Música", activa == 1, Modifier.weight(1f)) { vm.panel(Panel.Musica) }
            Pestana(Icons.Rounded.TwoWheeler, "Moto", activa == 2, Modifier.weight(1f)) { vm.panel(Panel.Moto) }
            Pestana(Icons.Rounded.Star, "Favoritos", activa == 3, Modifier.weight(1f)) { vm.panel(Panel.Favoritos) }
            Pestana(Icons.Rounded.Settings, "Ajustes", activa == 4, Modifier.weight(1f)) { vm.panel(Panel.Ajustes) }
        }
    }
}

@Composable
fun Pestana(icono: ImageVector, nombre: String, activa: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val color by animateColorAsState(if (activa) pal.sobre else Color(if (pal.oscuro) 0xFF8E8E98 else 0xFF55555F), tween(300), label = "pestana")
    val tam by animateFloatAsState(if (activa) 1.1f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "pestanaTam")
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = nombre, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, contentDescription = nombre, tint = color, modifier = Modifier.size(32.dp).graphicsLayer { scaleX = tam; scaleY = tam })
        T(nombre, 12, true, color, maxLines = 1)
    }
}

/** Botón grande para que el mapa vuelva contigo, abajo al centro. */
@Composable
fun BotonSeguir(vm: AppVM, ui: Ui, modifier: Modifier) {
    val pal = LocalPal.current
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        // También sale con ruta o lugares en pantalla, porque ahí el mapa puede estar encuadrando otra zona.
        androidx.compose.animation.AnimatedVisibility(
            visible = ui.yo != null && (!ui.siguiendo || ui.navegando || ui.rutas.isNotEmpty() || ui.cercanos.isNotEmpty()),
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Row(
                Modifier
                    .height(64.dp)
                    .sombraViva(18.dp, CircleShape, pal.primario)
                    .clip(CircleShape)
                    .background(pal.degradado())
                    .border(2.dp, Color.Black, CircleShape)
                    .pulsable { vm.centrar() }
                    .padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Navigation, contentDescription = null, tint = pal.sobre, modifier = Modifier.size(28.dp))
                T("Seguir", 19, true, pal.sobre, maxLines = 1)
            }
        }
    }
}

/** Avance del viaje: siguiente parada o destino, cuánto falta y la barra de punta a punta. */
@Composable
fun BarraViaje(ui: Ui) {
    val pal = LocalPal.current
    val total = maxOf(ui.kmViaje, ui.restKm)
    val avance by animateFloatAsState(if (total > 0) (1.0 - ui.restKm / total).toFloat().coerceIn(0f, 1f) else 0f, tween(900), label = "avance")
    val hayParada = ui.paradas.size > 1
    val nombre = (if (hayParada) ui.paradas.first().nombre else ui.destino?.nombre) ?: "Destino"
    val llegada = System.currentTimeMillis() + (ui.restSeg * 1000).toLong()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            T(if (hayParada) "Siguiente parada" else "Destino", 12, false, pal.acento)
            T(nombre, 18, true, maxLines = 1)
        }
        T(fmtD(if (hayParada) ui.distParada else ui.restKm * 1000), 18, true, pal.acento, maxLines = 1)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(pal.chip))
        Box(Modifier.fillMaxWidth(avance).height(6.dp).sombraViva(8.dp, CircleShape, pal.primario).clip(CircleShape).background(pal.degradado()))
        Box(Modifier.offset(x = (maxWidth - 18.dp) * avance).size(18.dp).sombraViva(10.dp, CircleShape, pal.primario).clip(CircleShape).background(pal.degradado()).border(4.dp, pal.panel, CircleShape))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        T(if (ui.salida > 0) "Salida " + hora(ui.salida) else "Salida", 12, false, pal.texto.copy(alpha = 0.6f))
        T("${(avance * 100).roundToInt()} %", 12, true, pal.acento)
        T("Llegada " + hora(llegada), 12, false, pal.texto.copy(alpha = 0.6f))
    }
}
