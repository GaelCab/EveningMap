package com.rutamoto

import android.content.res.Configuration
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium,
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
    tinta: Color? = null
) {
    val pal = LocalPal.current
    val bg = fondo ?: if (activo) pal.acento else pal.vidrio
    val fg = tinta ?: if (activo) pal.sobre else pal.texto
    Box(
        modifier
            .size(tam)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, pal.acento.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .clickable(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = desc, tint = fg, modifier = Modifier.size(tam * 0.5f))
    }
}

@Composable
fun Chip(texto: String, activo: Boolean, onClick: () -> Unit) {
    val pal = LocalPal.current
    Box(
        Modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (activo) pal.acento else pal.chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        T(texto, 17, true, if (activo) pal.sobre else pal.texto)
    }
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(forma)
            .background(pal.vidrio)
            .border(1.dp, pal.acento.copy(alpha = 0.35f), forma)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = contenido
    )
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
    val pal = paleta(ui.tema, hora)
    val holder = remember { MapaHolder(ctx, vm) }

    RutaTheme(pal) {
        Box(Modifier.fillMaxSize().background(pal.bg)) {
            MapaView(holder, ui, pal, Modifier.fillMaxSize())
            Interfaz(vm, ui, holder, onVoz, onAcceso)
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
                    Modifier.fillMaxSize().background(Color(0xF2B71C1C)).clickable { vm.cancelarChoque() },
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
            ui.aviso?.let { texto ->
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(bottom = 210.dp, start = 16.dp, end = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pal.vidrio)
                        .border(1.dp, pal.acento.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    T(texto, 17, true)
                }
            }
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
        if (ui.panel != Panel.Ninguno) {
            PanelActivo(vm, ui, onAcceso, Modifier.weight(1f))
        } else {
            if (ui.navegando) TarjetaGiro(ui)
            else if (!ui.soloMapa) TarjetaBusqueda(vm, ui, onVoz)

            Row(Modifier.weight(1f).fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                if (ui.soloMapa) {
                    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                        Boton(Icons.Rounded.Visibility, "Mostrar controles", { vm.soloMapa(false) }, activo = true)
                    }
                } else {
                    Controles(vm, ui, holder, horizontal && !ui.navegando)
                }
            }

            if (ui.navegando) BarraNav(vm, ui)
            else if (!ui.soloMapa && ui.rutas.isNotEmpty()) HojaRuta(vm, ui)
        }
        if (!horizontal && !ui.soloMapa && !ui.navegando) Tabs(vm, ui)
    }
}

@Composable
fun AvisosFlotantes(vm: AppVM, ui: Ui, modifier: Modifier) {
    val pal = LocalPal.current
    Column(modifier.fillMaxWidth(0.92f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ui.avisos.forEach { n ->
            Tarjeta(Modifier.clickable { vm.cerrarAviso(n.id) }) {
                T(n.app.uppercase(), 13, true, pal.acento)
                if (n.titulo.isNotEmpty()) T(n.titulo, 20, true, maxLines = 2)
                if (n.texto.isNotEmpty()) T(n.texto, 18, false, maxLines = 3)
            }
        }
    }
}

// ---------- Búsqueda ----------

@Composable
fun TarjetaBusqueda(vm: AppVM, ui: Ui, onVoz: () -> Unit) {
    val pal = LocalPal.current
    var texto by remember { mutableStateOf("") }
    LaunchedEffect(ui.destino) { texto = "" }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    onValueChange = { texto = it },
                    singleLine = true,
                    textStyle = TextStyle(color = pal.texto, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(pal.acento),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.buscar(texto) }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { campo ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (texto.isEmpty()) T("Buscar destino…", 20, false, pal.texto.copy(alpha = 0.55f))
                            campo()
                        }
                    }
                )
            }
            Boton(Icons.Rounded.Mic, "Buscar por voz", onVoz, activo = true)
        }
        if (ui.rodadaOn) T("Rodada: ${ui.paradas.size} parada(s). Busca otro lugar para añadir.", 15, true, pal.acento)
        if (ui.buscando || ui.calculando) T(if (ui.buscando) "Buscando…" else "Calculando rutas…", 16, true, pal.acento)
        if (ui.sugerencias.isNotEmpty()) {
            Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                ui.sugerencias.forEach { l -> FilaLugar(l.nombre, l.detalle) { vm.elegirDestino(l) } }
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
        }
    }
}

@Composable
fun FilaLugar(titulo: String, detalle: String, onClick: () -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.Place, contentDescription = null, tint = pal.acento)
        Column(Modifier.weight(1f)) {
            T(titulo, 19, true, maxLines = 1)
            if (detalle.isNotEmpty()) T(detalle, 14, false, pal.texto.copy(alpha = 0.7f), maxLines = 1)
        }
    }
}

// ---------- Ruta antes de salir ----------

@Composable
fun HojaRuta(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val r = ui.rutas.getOrNull(ui.actual) ?: return
    Tarjeta {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ui.rutas.forEachIndexed { i, ru ->
                Chip((if (i == 0) "Rápida " else "Alterna ") + fmtMin(ru.seg), i == ui.actual) { vm.elegirRuta(i) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(fmtMin(r.seg) + " · " + fmtKm(r.km), 30, true)
                T("Llegas a las " + hora(System.currentTimeMillis() + (r.seg * 1000).toLong()), 17, false, pal.texto.copy(alpha = 0.8f))
            }
            Box(
                Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(pal.acento)
                    .clickable(onClickLabel = "Iniciar ruta") { vm.empezar() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, tint = pal.sobre, modifier = Modifier.size(38.dp))
                    T("IR", 22, true, pal.sobre)
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Sin autopistas", ui.sinAutopistas) { vm.setSinAutopistas(!ui.sinAutopistas) }
            Chip("Sin peajes", ui.sinPeajes) { vm.setSinPeajes(!ui.sinPeajes) }
            Chip("Sin tierra", ui.sinTierra) { vm.setSinTierra(!ui.sinTierra) }
            Chip(if (ui.rodadaOn) "Rodada: ${ui.paradas.size}" else "Rodada", ui.rodadaOn) { vm.panel(Panel.Grupo) }
            Chip("Detalles", false) { vm.panel(Panel.Detalles) }
        }
    }
}

// ---------- Navegando ----------

@Composable
fun TarjetaGiro(ui: Ui) {
    val pal = LocalPal.current
    val r = ui.rutas.getOrNull(ui.actual)
    val m = r?.maniobras?.getOrNull(ui.sig)
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (m != null && m.tipo in 4..6) {
                Icon(Icons.Rounded.Place, contentDescription = null, tint = pal.acento, modifier = Modifier.size(72.dp))
            } else {
                Icon(
                    Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = pal.acento,
                    modifier = Modifier.size(72.dp).rotate(if (m != null) anguloGiro(m.tipo) else 0f)
                )
            }
            Column(Modifier.weight(1f)) {
                T("En " + fmtD(ui.distSig), 36, true)
                T(m?.instruccion ?: "Sigue la ruta", 21, true, pal.texto.copy(alpha = 0.9f), maxLines = 2)
            }
        }
    }
}

@Composable
fun BarraNav(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val m by MediaBridge.estado.collectAsState()
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T(ui.velKmh.roundToInt().toString(), 52, true)
                T("km/h", 15, true, pal.acento)
            }
            Column(Modifier.weight(1f)) {
                T(fmtMin(ui.restSeg), 28, true)
                T(fmtKm(ui.restKm) + " · " + hora(System.currentTimeMillis() + (ui.restSeg * 1000).toLong()), 16, false, pal.texto.copy(alpha = 0.85f), maxLines = 1)
            }
            if (m.hay) {
                Boton(if (m.sonando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Pausar o reproducir", { MediaBridge.playPausa() }, tam = 72.dp)
            }
            Boton(Icons.Rounded.Stop, "Terminar ruta", { vm.detener() }, tam = 72.dp, fondo = Color(0xFFD93025), tinta = Color.White)
        }
    }
}

// ---------- Controles del mapa y pestañas ----------

@Composable
fun Controles(vm: AppVM, ui: Ui, holder: MapaHolder, conPestanas: Boolean) {
    Column(
        Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Boton(Icons.Rounded.MyLocation, "Mi ubicación", { vm.centrar() }, activo = ui.siguiendo)
        if (!ui.navegando) Boton(Icons.Rounded.Block, "Evitar calles", { vm.toggleEvitar() }, activo = ui.evitando)
        Boton(Icons.Rounded.Warning, "Reportar peligro", { vm.panel(Panel.Peligros) })
        Boton(Icons.Rounded.Groups, "Grupo y rodada", { vm.panel(Panel.Grupo) }, activo = ui.miembros.isNotEmpty() || ui.rodadaOn)
        Boton(Icons.Rounded.Add, "Acercar", { holder.zoom(1) })
        Boton(Icons.Rounded.Remove, "Alejar", { holder.zoom(-1) })
        Boton(Icons.Rounded.VisibilityOff, "Mapa completo", { vm.soloMapa(true) })
        if (conPestanas) {
            Boton(Icons.Rounded.MusicNote, "Música", { vm.panel(Panel.Musica) })
            Boton(Icons.Rounded.Star, "Favoritos", { vm.panel(Panel.Favoritos) })
            Boton(Icons.Rounded.Settings, "Ajustes", { vm.panel(Panel.Ajustes) })
        }
    }
}

@Composable
fun Tabs(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(pal.vidrio)
            .border(1.dp, pal.acento.copy(alpha = 0.35f), forma)
            .padding(4.dp)
    ) {
        Pestana(Icons.Rounded.Map, "Mapa", ui.panel == Panel.Ninguno, Modifier.weight(1f)) { vm.panel(Panel.Ninguno) }
        Pestana(Icons.Rounded.MusicNote, "Música", ui.panel == Panel.Musica, Modifier.weight(1f)) { vm.panel(Panel.Musica) }
        Pestana(Icons.Rounded.Star, "Favoritos", ui.panel == Panel.Favoritos, Modifier.weight(1f)) { vm.panel(Panel.Favoritos) }
        Pestana(Icons.Rounded.Settings, "Ajustes", ui.panel == Panel.Ajustes || ui.panel == Panel.Apps, Modifier.weight(1f)) { vm.panel(Panel.Ajustes) }
    }
}

@Composable
fun Pestana(icono: ImageVector, nombre: String, activa: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val color = if (activa) pal.acento else pal.texto.copy(alpha = 0.75f)
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = nombre, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, contentDescription = nombre, tint = color, modifier = Modifier.size(32.dp))
        T(nombre, 14, true, color)
    }
}
