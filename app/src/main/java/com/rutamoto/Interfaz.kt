package com.rutamoto

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.LocalGasStation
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Timeline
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
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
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
        fontSize = tam.sp,
        fontFamily = Letra,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        // Los títulos grandes van un poco más juntos; las etiquetas chicas, más abiertas.
        letterSpacing = if (tam >= 24) (-0.6).sp else if (tam <= 13) 0.1.sp else (-0.1).sp,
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
    borde: Color? = null,
    forma: Shape = CircleShape
) {
    val pal = LocalPal.current
    // Encendido va en sólido; lo demás es vidrio.
    val fg = tinta ?: if (activo) pal.sobreSolido else pal.acento
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.92f else 1f, spring(Spring.DampingRatioNoBouncy), label = "boton")
    val lleno by animateFloatAsState(if (activo) 1f else 0f, tween(220), label = "lleno")
    Box(
        modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .size(tam)
            .then(
                if (fondo != null) Modifier.sombra(tam / 2, difusa = 16.dp, baja = 6.dp, fuerza = pal.fuerzaSombra).relieve(fondo, forma, pal.oscuro)
                else Modifier.neon(pal, activo, tam / 2).vidrio(pal, forma).background(pal.solidoBrocha(), forma, alpha = lleno)
            )
            .then(if (borde != null) Modifier.border(1.5.dp, borde, forma) else Modifier)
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
    val forma = RoundedCornerShape(24.dp)
    Column(
        modifier
            .entrada()
            .fillMaxWidth()
            .sombra(28.dp, fuerza = pal.fuerzaSombra)
            .funda(pal, 24.dp)
            .clip(forma)
            .background(if (fondo != null) SolidColor(fondo) else pal.fondoTarjeta())
            .border(1.dp, if (borde != null) SolidColor(borde) else pal.canto(), forma)
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 350f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
        lineHeight = (tam * 1.2f).sp,
        fontFamily = Display,
        letterSpacing = (-0.5).sp,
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
        compositingStrategy = CompositingStrategy.ModulateAlpha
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
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = a.value.coerceIn(0f, 1f)
        translationX = (1f - a.value) * -60f * density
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
    val pal = if (noche) base.copy(tenue = Color(0xFFAAB7CA)) else base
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
            ui.panel == Panel.Historial && ui.recorridoAbierto != 0L -> vm.verRecorrido(0L)
            ui.panel != Panel.Ninguno -> vm.panel(Panel.Ninguno)
            ui.soloMapa -> vm.soloMapa(false)
            ui.sugerencias.isNotEmpty() -> vm.sugerir("")
            ui.navegando -> vm.aviso("Para terminar la ruta toca el botón rojo.")
            else -> vm.limpiar()
        }
    }

    RutaTheme(pal) {
        Box(Modifier.fillMaxSize().background(pal.bg)) {
            // No aplicar blur al AndroidView de MapLibre: en algunos dispositivos
            // produce una superficie negra circular al abrir el teclado.
            val tapado = ui.panel != Panel.Ninguno || ui.rutaComp != null || ui.resumen != null || ui.cuentaChoque >= 0 ||
                (!ui.navegando && ui.sugerencias.isNotEmpty())
            MapaView(holder, ui, pal, Modifier.fillMaxSize())
            if (tapado) {
                Box(Modifier.fillMaxSize().background(pal.bg.copy(alpha = 0.10f)))
            }
            // Toda la interfaz va reducida (el mapa no); el modo guantes la agranda un poco.
            val densidad = LocalDensity.current
            val chica = Density(densidad.density * (if (ui.guantes) 0.9f else 0.76f), minOf(densidad.fontScale, 1f))
            CompositionLocalProvider(LocalDensity provides chica) {
                Interfaz(vm, ui, holder, onVoz, onAcceso)
            }
            AvisosFlotantes(vm, ui, Modifier.align(Alignment.Center))
            EvFlotante(vm, ui)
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
            // Respeta el teclado en pantalla y evita que el contenido quede debajo de él.
            .imePadding()
            // Arriba se deja un poco más para no pegarse a la barra de estado.
            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        var menu by remember { mutableStateOf(false) }
        // Con el teclado abierto en la búsqueda solo se dibuja el buscador: lo de abajo
        // quedaba aplastado y sin espacio.
        val escribiendo = !horizontal && !ui.navegando && ui.panel == Panel.Ninguno &&
            WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val inicio = ui.destino == null && ui.rutas.isEmpty() && ui.cercanos.isEmpty() && !ui.navegando
        // Con un panel de ruta abajo, la música va dentro de él como tira.
        val conHoja = ui.cercanos.isNotEmpty() || (!ui.soloMapa && (ui.navegando || ui.rutas.isNotEmpty()))
        val verMusica = ui.miniMusica && !ui.musicaChica && !conHoja && ui.sugerencias.isEmpty()
        // Antes de salir manda "IR"; ahí "Seguir" va discreto para no competir.
        val seguirPrincipal = ui.navegando || ui.soloMapa || ui.cercanos.isNotEmpty() || ui.rutas.isEmpty()
        Mensajes(vm, ui)
        if (ui.panel != Panel.Ninguno) {
            // Navegando no hay secciones: solo el panel. Fuera de eso, va con el riel.
            if (ui.navegando) PanelActivo(vm, ui, onAcceso, Modifier.weight(1f))
            else MarcoMenu(vm, ui, onAcceso, Modifier.weight(1f))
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
                    Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        Riel {
                            if (ui.miniMusica && ui.musicaChica) Boton(Icons.Outlined.MusicNote, "Mostrar música", { vm.mostrarMusica() }, tam = 58.dp)
                            Boton(Icons.Outlined.Visibility, "Mostrar controles", { vm.soloMapa(false) }, tam = 58.dp)
                        }
                    }
                } else {
                    Controles(vm, ui, holder, horizontal && !ui.navegando && (menu || !inicio))
                }
            }
            if (horizontal) {
                // En horizontal todo va en una columna a la izquierda, que se puede deslizar.
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val columna = Modifier.width(380.dp).fillMaxHeight()
                    Column(
                        if (ui.navegando) columna else columna.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        arriba()
                        if (ui.navegando) Spacer(Modifier.weight(1f))
                        abajo()
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        if (maxWidth >= 620.dp) Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (verMusica) CapsulaMusica(vm, ui, onAcceso, Modifier.widthIn(max = 470.dp).weight(1f, fill = false))
                            BotonSeguir(vm, ui, Modifier, seguirPrincipal)
                        } else Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (verMusica) CapsulaMusica(vm, ui, onAcceso, Modifier.widthIn(max = 470.dp))
                            BotonSeguir(vm, ui, Modifier, seguirPrincipal)
                        }
                    }
                    if (!ui.navegando && ui.velKmh > 5f) Velocimetro(ui)
                    botones()
                }
            } else {
                arriba()
                if (!escribiendo) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    if (!ui.navegando && ui.velKmh > 5f) Velocimetro(ui)
                    Spacer(Modifier.weight(1f))
                    botones()
                }
                if (conHoja) BotonSeguir(vm, ui, Modifier.align(Alignment.CenterHorizontally), seguirPrincipal)
                abajo()
                if (!conHoja) {
                    if (verMusica) TarjetaMusica(vm, ui, onAcceso)
                    BotonSeguir(vm, ui, Modifier.align(Alignment.CenterHorizontally), seguirPrincipal)
                }
                }
            }
        }
        if (!ui.soloMapa && !ui.navegando && !escribiendo) {
            if (ui.panel == Panel.Ninguno && inicio && ui.sugerencias.isEmpty()) BarraInicio(vm, ui, menu) { menu = !menu }
            // La barra sube y baja en vez de aparecer de golpe.
            AnimatedVisibility(
                visible = !horizontal && (menu || !inicio) && ui.panel == Panel.Ninguno,
                enter = slideInVertically(tween(220)) { it } + expandVertically() + fadeIn(),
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
                    T(n.app.uppercase(), 13, true, pal.tenue)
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
            T(saludo + (if (ui.nombre.isNotBlank()) ", " + ui.nombre else "") + " · ¿A dónde rodamos?", 14, false, pal.tenue, maxLines = 1)
        }
        var enfocado by remember { mutableStateOf(false) }
        if (!corta || ui.rodadaOn) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier
                    .weight(1f)
                    .height(60.dp)
                    .vidrio(pal, RoundedCornerShape(30.dp))
                    .border(1.5.dp, if (enfocado) pal.secundario else Color.Transparent, RoundedCornerShape(30.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = if (enfocado) pal.secundario else pal.tenue)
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
                    textStyle = TextStyle(fontFamily = Letra, color = pal.texto, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(pal.secundario),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.buscar(texto) }),
                    modifier = Modifier.weight(1f).onFocusChanged {
                        enfocado = it.isFocused
                        if (it.isFocused && texto.isEmpty()) vm.mostrarRecientes()
                    },
                    decorationBox = { campo ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (texto.isEmpty()) T("Buscar destino…", 19, false, pal.tenue)
                            campo()
                        }
                    }
                )
            }
            if (texto.isNotEmpty()) {
                Boton(Icons.Outlined.Close, "Borrar texto", { texto = ""; vm.sugerir("") }, tam = 52.dp)
            }
            Boton(Icons.Outlined.Mic, "Buscar por voz", onVoz, tam = 60.dp)
        }
        if (ui.rodadaOn) T("Rodada: ${ui.paradas.size} parada(s). Busca otro lugar para añadir.", 14, false, pal.tenue)
        if (!corta && ui.sugerencias.isEmpty()) Categorias(vm, ui)
        if (ui.buscando || ui.calculando) {
            T(if (ui.buscando) "Buscando…" else "Calculando rutas…", 15, true, pal.tenue)
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = pal.secundario, trackColor = pal.chip)
        }
        if (ui.sugerencias.isNotEmpty()) {
            Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                if (ui.sugerencias.size > 1) Chip("Ver en el mapa", true) { vm.verEnMapa() }
                ui.sugerencias.forEachIndexed { i, l ->
                    key(l.nombre, l.lat, l.lon) {
                        val lejos = ui.yo?.let { fmtD(dist(it, LatLon(l.lat, l.lon))) + " · " } ?: ""
                        Box(Modifier.aparecer(i * 55)) { FilaLugar(l.nombre, lejos + l.detalle, l.categoria) { vm.elegirDestino(l) } }
                    }
                }
            }
        }
        val d = ui.destino
        if (d != null) {
            val esFav = ui.favoritos.any { Math.abs(it.lat - d.lat) < 1e-5 && Math.abs(it.lon - d.lon) < 1e-5 }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelloCategoria(d.categoria, 38.dp)
                T(d.nombre, 20, true, modifier = Modifier.weight(1f), maxLines = 1)
                Boton(if (esFav) Icons.Outlined.Star else Icons.Outlined.StarBorder, "Favorito", { vm.toggleFavorito() }, tam = 52.dp, activo = esFav)
                Boton(Icons.Outlined.Close, "Quitar destino", { vm.limpiar() }, tam = 52.dp)
            }
            ui.errorRuta?.let {
                T(it, 15, true, pal.alerta, maxLines = 3)
                if (!ui.calculando) Chip("Reintentar", true) { vm.calcular() }
            }
        }
    }
}

@Composable
fun FilaLugar(titulo: String, detalle: String, categoria: Categoria = Categoria.OTRO, onClick: () -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.aparecer(40).fillMaxWidth().pulsable(onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SelloCategoria(categoria, 44.dp)
        Column(Modifier.weight(1f)) {
            T(titulo, 18, true, maxLines = 1)
            if (detalle.isNotEmpty()) T(detalle, 14, false, pal.tenue, maxLines = 1)
        }
    }
}

@Composable
fun Categorias(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val desliz = rememberScrollState()
    Row(Modifier.fillMaxWidth().desvanecer(desliz).horizontalScroll(desliz), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!ui.navegando && ui.destino == null) {
            ui.favoritos.filter { it.nombre == "Casa" || it.nombre == "Trabajo" }.forEach { f ->
                Chip(f.nombre, true) { vm.elegirDestino(Lugar(f.nombre, f.lat, f.lon, tipo = f.tipo)) }
            }
        }
        Chip("Gasolina", false, Icons.Outlined.LocalGasStation) { vm.buscarCercanos("amenity:fuel", "Gasolinera") }
        Chip("Comida", false, Icons.Outlined.Restaurant) { vm.buscarCercanos("amenity:restaurant", "Restaurante") }
        Chip("Taller moto", false, Icons.Outlined.Build) { vm.buscarCercanos("shop:motorcycle", "Taller de motos") }
        Chip("Café", false, Icons.Outlined.LocalCafe) { vm.buscarCercanos("amenity:cafe", "Café") }
        Chip("Tienda", false, Icons.Outlined.Storefront) { vm.buscarCercanos("shop:convenience", "Tienda") }
        Chip("Hospital", false, Icons.Outlined.LocalHospital) { vm.buscarCercanos("amenity:hospital", "Hospital") }
        // Aire al final para que el último chip no quede bajo el desvanecido.
        Spacer(Modifier.width(32.dp))
    }
}

/** Lista de los lugares que se ven en el mapa, para elegir cuál meter a la ruta. */
@Composable
fun TarjetaCercanos(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val lejos = { l: Lugar -> ui.yo?.let { fmtD(dist(it, LatLon(l.lat, l.lon))) } ?: "" }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val denueN = ui.cercanos.count { it.detalle.contains("DENUE") }
            T("${ui.cercanos.size} lugares · DENUE: $denueN · toca uno", 18, true, modifier = Modifier.weight(1f))
            Boton(Icons.Outlined.Close, "Cerrar lugares", { vm.cerrarCercanos() }, tam = 52.dp)
        }
        LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(ui.cercanos) { i, l ->
                val corto = if (l.nombre.length > 24) l.nombre.take(23).trimEnd() + "…" else l.nombre
                Chip("${i + 1}. $corto · ${lejos(l)}", i == ui.elegido) { vm.elegirCercano(i) }
            }
        }
        ui.cercanos.getOrNull(ui.elegido)?.let { l ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SelloCategoria(l.categoria, 38.dp)
                T(l.nombre, 24, true, modifier = Modifier.weight(1f), maxLines = 2)
            }
            T(lejos(l) + " · " + l.detalle, 15, false, pal.texto.copy(alpha = 0.75f), maxLines = 2)
            Chip(if (ui.destino == null) "Ir aquí" else "Añadir como parada", true) { vm.agregarCercano() }
        }
    }
}

/** Aviso grande de peligro, con botones para confirmar o descartar usando guantes. */
@Composable
fun AlertaPeligro(vm: AppVM, ui: Ui, p: Peligro) {
    val pal = LocalPal.current
    val minutos = ((System.currentTimeMillis() - p.t) / 60000).coerceAtLeast(0)
    val hace = if (minutos < 60) "hace $minutos min" else "hace ${minutos / 60} h"
    Tarjeta(borde = colorDeTipo(p.tipo)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(iconoDeTipo(p.tipo), contentDescription = null, tint = colorDeTipo(p.tipo), modifier = Modifier.size(44.dp))
            Column(Modifier.weight(1f)) {
                T(p.tipo, 22, true, maxLines = 1)
                T(
                    "A " + fmtD(ui.alertaDist.toDouble()) + " · " + hace + (if (p.si > 0) " · ${p.si} lo confirman" else ""),
                    15, false, pal.texto.copy(alpha = 0.8f), maxLines = 2
                )
            }
            Boton(Icons.Outlined.Close, "Cerrar aviso", { vm.cerrarAlerta() }, tam = 48.dp)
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
    val alternas = rememberScrollState()
    val filtros = rememberScrollState()
    Tarjeta {
        if (ui.miniMusica && !ui.musicaChica) TiraMusica(vm)
        Row(Modifier.fillMaxWidth().desvanecer(alternas).horizontalScroll(alternas), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ui.rutas.forEachIndexed { i, ru ->
                Chip((if (i == 0) "Rápida " else "Alterna ") + fmtMin(ru.seg), i == ui.actual) { vm.elegirRuta(i) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val segundos by animateFloatAsState(r.seg.toFloat(), tween(600), label = "seg")
                val kilometros by animateFloatAsState(r.km.toFloat(), tween(600), label = "km")
                Num(fmtMin(segundos.toDouble()), 40)
                Num(fmtKm(kilometros.toDouble()), 22, FontWeight.SemiBold, pal.texto.copy(alpha = 0.9f))
                T("Llegas a las " + hora(System.currentTimeMillis() + (r.seg * 1000).toLong()), 17, false, pal.texto.copy(alpha = 0.8f))
            }
            Box(
                Modifier
                    .size(112.dp)
                    .sombra(56.dp, difusa = 20.dp, baja = 6.dp, fuerza = 0.28f, tinte = pal.primario)
                    .funda(pal, 52.dp)
                    .relieve(pal.primario, CircleShape, true, luz = 0.25f, bisel = 0.7f)
                    .clickable(onClickLabel = "Iniciar ruta") { vm.empezar() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Navigation, contentDescription = null, tint = pal.sobre, modifier = Modifier.size(38.dp))
                    D("IR", 28, pal.sobre)
                }
            }
        }
        Row(Modifier.fillMaxWidth().desvanecer(filtros).horizontalScroll(filtros), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Box(
                Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)).background(pal.solido),
                contentAlignment = Alignment.Center
            ) {
                if (m != null && m.tipo in 4..6) {
                    Icon(Icons.Outlined.Place, contentDescription = null, tint = pal.sobreSolido, modifier = Modifier.size(56.dp))
                } else {
                    Icon(
                        Icons.Outlined.ArrowUpward,
                        contentDescription = null,
                        tint = pal.sobreSolido,
                        modifier = Modifier.size(58.dp).rotate(giro)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Num("EN " + fmtD(metros.toDouble()).uppercase(), 36, modifier = Modifier.weight(1f, fill = false))
                    m?.let { codigoVia(it.instruccion) }?.let { InsigniaVia(it) }
                }
                T(m?.instruccion ?: "Sigue la ruta", 19, true, pal.texto.copy(alpha = 0.92f), maxLines = 2)
                r?.maniobras?.getOrNull(ui.sig + 1)?.let { luego ->
                    T("Luego: " + luego.instruccion, 14, false, pal.tenue, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun BarraNav(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    // En horizontal la columna es angosta: botones un poco menores y datos en dos líneas.
    val angosta = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lado = if (angosta) 58.dp else 66.dp
    Tarjeta {
        if (ui.miniMusica && !ui.musicaChica) TiraMusica(vm)
        BarraViaje(ui)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // El velocímetro es el ancla: lo más grande y pesado de la tarjeta.
            Column(Modifier.widthIn(min = 76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val vel by animateIntAsState(ui.velKmh.roundToInt(), tween(600), label = "vel")
                Num(vel.toString(), 58, color = if (ui.limiteVel > 0 && vel > ui.limiteVel) Color(0xFFFF5252) else pal.texto)
                T("km/h", 13, false, pal.tenue)
            }
            Box(Modifier.width(1.dp).height(56.dp).background(pal.linea))
            Column(Modifier.weight(1f)) {
                Num(fmtMin(ui.restSeg), 24, FontWeight.SemiBold)
                val llegada = hora(System.currentTimeMillis() + (ui.restSeg * 1000).toLong())
                val suave = pal.texto.copy(alpha = 0.78f)
                if (angosta) {
                    Num(fmtKm(ui.restKm), 15, FontWeight.Medium, suave)
                    Num(llegada, 15, FontWeight.Medium, suave)
                } else Num(fmtKm(ui.restKm) + " · " + llegada, 17, FontWeight.Medium, suave)
            }
            Boton(Icons.Outlined.AddLocationAlt, "Cambiar ruta o añadir parada", { vm.panel(Panel.Parada) }, tam = lado)
            BotonDetener(lado) { vm.detener() }
        }
    }
}

@Composable
fun Velocimetro(ui: Ui) {
    val pal = LocalPal.current
    val vel by animateIntAsState(ui.velKmh.roundToInt(), tween(600), label = "velFlotante")
    val pasado = ui.limiteVel > 0 && vel > ui.limiteVel
    val borde by animateColorAsState(if (pasado) Color(0xFFFF5252) else pal.linea, tween(300), label = "velBorde")
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
        Column(
            Modifier.entrada().size(98.dp)
                .sombra(49.dp, fuerza = pal.fuerzaSombra)
                .relieve(pal.panel, CircleShape, pal.oscuro)
                .border(4.dp, borde, CircleShape),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Num(vel.toString(), 40)
            T("km/h", 12, false, pal.tenue)
        }
    }
}

// ---------- Controles del mapa y pestañas ----------

@Composable
fun Controles(vm: AppVM, ui: Ui, holder: MapaHolder, conPestanas: Boolean) {
    // Solo lo importante a la vista; lo demás sale con el botón "Más".
    var mas by remember { mutableStateOf(false) }
    val m by MediaBridge.estado.collectAsState()
    // La nota solo aparece si el reproductor no está a la vista (minimizado, cerrado o sin lugar).
    val enCercanos = ui.cercanos.isNotEmpty()
    val conRuta = !enCercanos && (ui.navegando || ui.rutas.isNotEmpty())
    val musicaALaVista = ui.miniMusica && !ui.musicaChica && !enCercanos && (!conRuta || m.hay)
    Riel {
        val pal = LocalPal.current
        val t = 58.dp
        Boton(Icons.Outlined.MyLocation, "Mi ubicación", { vm.centrar() }, activo = ui.siguiendo, tam = t, modifier = Modifier.aparecer(0))
        Boton(
            if (ui.voz) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
            if (ui.voz) "Silenciar indicaciones" else "Activar indicaciones por voz",
            {
                vm.setVoz(!ui.voz)
                vm.aviso(if (ui.voz) "Indicaciones silenciadas" else "Indicaciones activadas")
            },
            tam = t, modifier = Modifier.aparecer(10), tinta = if (ui.voz) null else pal.alerta
        )
        // Separa el centrado GPS y la voz del resto.
        Box(Modifier.padding(vertical = 1.dp).width(28.dp).height(3.dp).clip(CircleShape).background(pal.tenue.copy(alpha = 0.45f)))
        Boton(Icons.Outlined.VisibilityOff, "Esconder interfaz", { vm.soloMapa(true) }, tam = t, modifier = Modifier.aparecer(20))
        if (!musicaALaVista) Box(Modifier.aparecer(30), contentAlignment = Alignment.Center) {
            Boton(Icons.Outlined.MusicNote, "Mostrar música", {
                if (enCercanos || (conRuta && !m.hay)) vm.panel(Panel.Musica) else vm.mostrarMusica()
            }, tam = t)
            m.portada?.let { Image(it.asImageBitmap(), null, Modifier.size(44.dp).clip(CircleShape), contentScale = ContentScale.Crop) }
        }
        // Grupo de alertas y restricciones.
        if (ui.navegando || ui.destino != null) Spacer(Modifier.height(4.dp))
        if (ui.navegando || ui.destino != null) Boton(Icons.Outlined.Warning, "Reportar peligro", { vm.panel(Panel.Peligros) }, tam = t, modifier = Modifier.aparecer(60), tinta = pal.alerta)
        if (ui.navegando) Boton(Icons.Outlined.Block, "Tramo cerrado adelante", { vm.bloquearAdelante() }, tam = t, modifier = Modifier.aparecer(120))
        Boton(if (mas) Icons.Outlined.Close else Icons.Outlined.MoreVert, "Más opciones", { mas = !mas }, activo = mas, tam = t, modifier = Modifier.aparecer(180))
        if (mas) {
            if (!ui.navegando) Boton(Icons.Outlined.Block, "Evitar calles", { vm.toggleEvitar() }, activo = ui.evitando, tam = t, modifier = Modifier.aparecer(0))
            if (ui.rutas.isNotEmpty()) Boton(Icons.Outlined.Timeline, "Seleccionar tramo bloqueado", { vm.toggleTramo() }, activo = ui.tramoModo, tam = t, modifier = Modifier.aparecer(40))
            Boton(Icons.Outlined.Groups, "Grupo y rodada", { vm.panel(Panel.Grupo) }, activo = ui.miembros.isNotEmpty() || ui.rodadaOn, tam = t, modifier = Modifier.aparecer(80))
            Boton(Icons.Outlined.Add, "Acercar", { holder.zoom(1) }, tam = t, modifier = Modifier.aparecer(120))
            Boton(Icons.Outlined.Remove, "Alejar", { holder.zoom(-1) }, tam = t, modifier = Modifier.aparecer(160))
        }
        if (conPestanas) {
            Boton(Icons.Outlined.TwoWheeler, "Mi moto", { vm.panel(Panel.Moto) }, activo = ui.grupo.isNotBlank(), tam = t, modifier = Modifier.aparecer(220))
            Boton(Icons.Outlined.LibraryMusic, "Música", { vm.panel(Panel.Musica) }, tam = t, modifier = Modifier.aparecer(240))
            Boton(Icons.Outlined.Star, "Favoritos", { vm.panel(Panel.Favoritos) }, tam = t, modifier = Modifier.aparecer(300))
            Boton(Icons.Outlined.Settings, "Ajustes", { vm.panel(Panel.Ajustes) }, tam = t, modifier = Modifier.aparecer(360))
        }
    }
}

/** Cápsula morada que agrupa los botones que flotan sobre el mapa. */
@Composable
fun Riel(contenido: @Composable ColumnScope.() -> Unit) {
    val base = LocalPal.current
    val forma = RoundedCornerShape(36.dp)
    CompositionLocalProvider(LocalPal provides base.enMorado()) {
        Column(
            Modifier
                .sombra(39.dp, fuerza = base.fuerzaSombra)
                .funda(base, 36.dp, 3.dp)
                .clip(forma)
                .background(base.fondoMorado())
                .destellos()
                .border(1.dp, base.canto(), forma)
                .verticalScroll(rememberScrollState())
                .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 350f))
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = contenido
        )
    }
}

@Composable
fun Tabs(vm: AppVM, ui: Ui) {
    val base = LocalPal.current
    val morado = base.enMorado()
    val forma = RoundedCornerShape(32.dp)
    val activa = seccionDe(ui.panel)
    CompositionLocalProvider(LocalPal provides morado) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .sombra(35.dp, fuerza = base.fuerzaSombra)
                .funda(base, 32.dp, 3.dp)
                .clip(forma)
                .background(base.fondoMorado())
                .border(1.dp, morado.canto(), forma)
                .padding(5.dp)
        ) {
            val ancho = maxWidth / 6
            val x by animateDpAsState(ancho * activa, spring(dampingRatio = 0.7f, stiffness = 320f), label = "indicador")
            Box(Modifier.offset(x = x).width(ancho).height(64.dp).clip(RoundedCornerShape(28.dp)).background(morado.solidoBrocha()))
            Row(Modifier.fillMaxWidth()) {
                Pestana(Icons.Outlined.Map, "Mapa", activa == 0, Modifier.weight(1f)) { vm.panel(Panel.Ninguno) }
                Pestana(Icons.Outlined.MusicNote, "Música", activa == 1, Modifier.weight(1f)) { vm.panel(Panel.Musica) }
                Pestana(Icons.Outlined.TwoWheeler, "Moto", activa == 2, Modifier.weight(1f)) { vm.panel(Panel.Moto) }
                Pestana(Icons.Outlined.Star, "Favoritos", activa == 3, Modifier.weight(1f)) { vm.panel(Panel.Favoritos) }
                Pestana(Icons.Outlined.Pets, "Ev", activa == 4, Modifier.weight(1f)) { vm.panel(Panel.Ev) }
                Pestana(Icons.Outlined.Settings, "Ajustes", activa == 5, Modifier.weight(1f)) { vm.panel(Panel.Ajustes) }
            }
        }
    }
}

@Composable
fun Pestana(icono: ImageVector, nombre: String, activa: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val color by animateColorAsState(if (activa) pal.sobreSolido else pal.tenue, tween(300), label = "pestana")
    val tam by animateFloatAsState(if (activa) 1.05f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "pestanaTam")
    Column(
        modifier
            .height(64.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClickLabel = nombre, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, contentDescription = nombre, tint = color, modifier = Modifier.size(27.dp).graphicsLayer { scaleX = tam; scaleY = tam })
        T(nombre, 12, true, color, maxLines = 1)
    }
}

/** Botón grande para que el mapa vuelva contigo, justo encima de la barra de abajo. */
@Composable
fun BotonSeguir(vm: AppVM, ui: Ui, modifier: Modifier, principal: Boolean = true) {
    val pal = LocalPal.current
    // También sale con ruta o lugares en pantalla, porque ahí el mapa puede estar encuadrando otra zona.
    androidx.compose.animation.AnimatedVisibility(
        visible = ui.yo != null && (!ui.siguiendo || ui.navegando || ui.rutas.isNotEmpty() || ui.cercanos.isNotEmpty()),
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f)
    ) {
        val tinta = if (principal) pal.sobre else pal.texto
        Row(
            Modifier
                .height(72.dp)
                .then(if (principal) Modifier.sombra(32.dp, difusa = 22.dp, baja = 6.dp, fuerza = 0.28f, tinte = pal.primario) else Modifier)
                .sombra(36.dp, difusa = 18.dp, baja = 8.dp, fuerza = pal.fuerzaSombra * 0.8f)
                .funda(pal, 32.dp)
                .relieve(
                    if (principal) pal.primario else pal.panel, CircleShape, pal.oscuro || principal,
                    luz = if (principal) 0.25f else 0.055f, bisel = if (principal) 0.7f else 0.13f
                )
                .pulsable { vm.centrar() }
                .padding(horizontal = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.Navigation, contentDescription = null, tint = if (principal) pal.sobre else pal.secundario, modifier = Modifier.size(28.dp))
            T("Seguir", 19, true, tinta, maxLines = 1)
        }
    }
}

/** Avance del viaje: siguiente parada o destino y una barra con salida, paradas y meta. */
@Composable
fun BarraViaje(ui: Ui) {
    val pal = LocalPal.current
    val total = maxOf(ui.kmViaje, ui.restKm)
    val avance by animateFloatAsState(if (total > 0) (1.0 - ui.restKm / total).toFloat().coerceIn(0f, 1f) else 0f, tween(900), label = "avance")
    val hayParada = ui.paradas.size > 1
    val nombre = (if (hayParada) ui.paradas.first().nombre else ui.destino?.nombre) ?: "Destino"
    val llegada = System.currentTimeMillis() + (ui.restSeg * 1000).toLong()
    // Kilómetros que hay de cada parada intermedia a la meta, para ubicar su nodo.
    val ruta = ui.rutas.getOrNull(ui.actual)
    val paradas: List<Double> = remember(ruta, ui.paradas) {
        val acum: DoubleArray? = ruta?.let { acumulados(it.pts) }
        if (ruta == null || acum == null || acum.size < 2 || acum.last() <= 0) emptyList()
        else ui.paradas.dropLast(1).map { p ->
            val recorrido = proyectarEnRuta(LatLon(p.lat, p.lon), ruta.pts, acum).recorrido
            ruta.km * ((acum.last() - recorrido) / acum.last()).coerceIn(0.0, 1.0)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (if (hayParada) ui.paradas.first() else ui.destino)?.let { SelloCategoria(it.categoria, 38.dp) }
        Column(Modifier.weight(1f)) {
            T(if (hayParada) "Siguiente parada" else "Destino", 12, false, pal.tenue)
            T(nombre, 18, true, maxLines = 1)
        }
        Num(fmtD(if (hayParada) ui.distParada else ui.restKm * 1000), 20)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.CenterStart) {
        val largo = maxWidth - 18.dp
        Box(Modifier.padding(horizontal = 9.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(pal.bg))
        Box(Modifier.padding(start = 9.dp).width(largo * avance).height(6.dp).clip(CircleShape).background(pal.secundario))
        // Salida.
        Nodo(2.dp, pal.secundario, pal.secundario)
        paradas.forEach { km ->
            val pos = if (total > 0) (1.0 - km / total).toFloat().coerceIn(0f, 1f) else 0f
            Nodo(largo * pos + 2.dp, if (pos <= avance) pal.secundario else pal.panel, if (pos <= avance) pal.secundario else pal.texto)
        }
        // Meta: cuadrada para distinguirla de las paradas.
        Box(Modifier.offset(x = largo + 2.dp).size(14.dp).clip(RoundedCornerShape(4.dp)).background(pal.texto))
        // Dónde vas.
        Box(Modifier.offset(x = largo * avance).size(18.dp).clip(CircleShape).background(pal.texto).border(5.dp, pal.secundario, CircleShape))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Num(if (ui.salida > 0) "Salida " + hora(ui.salida) else "Salida", 12, FontWeight.Medium, pal.tenue)
        Num("${(avance * 100).roundToInt()} %", 12, FontWeight.SemiBold)
        Num("Llegada " + hora(llegada), 12, FontWeight.Medium, pal.tenue)
    }
}

/** Punto de la barra de viaje. */
@Composable
private fun Nodo(x: Dp, relleno: Color, aro: Color) {
    Box(Modifier.offset(x = x).size(14.dp).clip(CircleShape).background(relleno).border(3.dp, aro, CircleShape))
}
