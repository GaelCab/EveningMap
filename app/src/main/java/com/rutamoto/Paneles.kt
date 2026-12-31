package com.rutamoto

import androidx.compose.material.icons.outlined.Edit
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.LocalPolice
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.CarCrash
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp

@Composable
fun PanelContenedor(titulo: String, vm: AppVM, atras: Panel = Panel.Ninguno, contenido: @Composable () -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(26.dp)
    // Dentro del menú, el marco ya pone el fondo.
    val enMarco = LocalEnMarco.current
    Column(
        Modifier
            .entrada(70f)
            .fillMaxSize()
            .then(if (enMarco) Modifier else Modifier.funda(pal, 26.dp).clip(forma).background(pal.panel).border(1.dp, pal.canto(), forma))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (atras != Panel.Ninguno) Boton(Icons.Outlined.ArrowBack, "Atrás", { vm.panel(atras) }, tam = 56.dp)
            Box(Modifier.weight(1f)) { T(titulo, 28, true) }
            Boton(Icons.Outlined.Close, "Cerrar", { vm.panel(Panel.Ninguno) }, tam = 56.dp)
        }
        contenido()
    }
}

@Composable
fun PanelActivo(vm: AppVM, ui: Ui, onAcceso: () -> Unit, modifier: Modifier) {
    Box(modifier) {
        AnimatedContent(
            targetState = ui.panel,
            transitionSpec = {
                val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it * dir / 10 } +
                    fadeIn(tween(300, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) +
                    scaleIn(tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.985f)) togetherWith
                    (slideOutHorizontally(tween(260, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { -it * dir / 14 } +
                    fadeOut(tween(190)) +
                    scaleOut(tween(260, easing = androidx.compose.animation.core.FastOutLinearInEasing), targetScale = 0.99f))
            },
            label = "paneles"
        ) { actual ->
        when (actual) {
            Panel.Musica -> PanelMusica(vm, ui, onAcceso)
            Panel.Moto -> PanelMoto(vm, ui)
            Panel.Parada -> PanelParada(vm, ui)
            Panel.AppsMusica -> PanelAppsMusica(vm, ui)
            Panel.Favoritos -> PanelFavoritos(vm, ui)
            Panel.Ajustes -> PanelAjustes(vm, ui, onAcceso)
            Panel.Apps -> PanelApps(vm, ui)
            Panel.Detalles -> PanelDetalles(vm, ui)
            Panel.Icono -> PanelIcono(vm, ui)
            Panel.Grupo -> PanelGrupo(vm, ui)
            Panel.Peligros -> PanelPeligros(vm, ui)
            Panel.Historial -> PanelHistorial(vm, ui)
            Panel.Seguridad -> PanelSeguridad(vm, ui)
            Panel.Ninguno -> {}
        }
        }
    }
}

@Composable
fun PanelMusica(vm: AppVM, ui: Ui, onAcceso: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val m by MediaBridge.estado.collectAsState()
    PanelContenedor("Música", vm) {
        LaunchedEffect(Unit) { MediaBridge.iniciar(ctx) }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val forma = RoundedCornerShape(26.dp)
            Box(Modifier.fillMaxWidth().bloque(pal, 26.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PortadaAnimada(m.portada, 170.dp)
                    T(if (m.hay) m.titulo else "Nada sonando", 20, true, maxLines = 2)
                    T(if (m.hay) m.artista else "Dale reproducir en tu app de música", 14, false, pal.texto.copy(alpha = 0.75f), maxLines = 1)
                    BarraCancion(m)
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Redondo(Icons.Outlined.SkipPrevious, "Anterior", 58.dp, false) { MediaBridge.anterior() }
                        Redondo(if (m.sonando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Reproducir o pausar", 76.dp, true) { MediaBridge.playPausa() }
                        Redondo(Icons.Outlined.SkipNext, "Siguiente", 58.dp, false) { MediaBridge.siguiente() }
                    }
                    if (m.hay) T(m.app, 12, true, pal.acento)
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("Abrir Spotify", false) { abrirApp(ctx, "com.spotify.music") }
                Chip("Abrir YouTube Music", false) { abrirApp(ctx, "com.google.android.apps.youtube.music") }
                if (ui.musicaApp.isNotBlank() && ui.musicaApp != "com.spotify.music" && ui.musicaApp != "com.google.android.apps.youtube.music") {
                    val nombre = remember(ui.musicaApp) { nombreApp(ctx, ui.musicaApp) }
                    Chip("Abrir $nombre", true) { abrirApp(ctx, ui.musicaApp) }
                }
                Chip("Otra app…", false) { vm.panel(Panel.AppsMusica) }
            }
            FilaSwitch("Tarjeta de música", "Portada y controles abajo del mapa", ui.miniMusica) { vm.setMiniMusica(it) }
            if (!m.acceso) {
                T("Para ver la canción y la portada, activa el acceso a notificaciones. Si Android lo muestra bloqueado: abre Info de la app, toca los tres puntos y elige Permitir configuración restringida.", 15, false, pal.texto.copy(alpha = 0.8f))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip("1. Info de la app", false) {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                    }
                    Chip("2. Dar acceso", true, onClick = onAcceso)
                }
            }
        }
    }
}

@Composable
fun Ecualizador(sonando: Boolean) {
    val pal = LocalPal.current
    val t = rememberInfiniteTransition(label = "eq")
    Row(Modifier.height(28.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(420, 300, 520, 360, 460).forEach { ms ->
            val h by t.animateFloat(6f, 28f, infiniteRepeatable(tween(ms), RepeatMode.Reverse), label = "barra")
            Box(Modifier.width(6.dp).height(if (sonando) h.dp else 6.dp).background(pal.acento, RoundedCornerShape(3.dp)))
        }
    }
}

fun nombreApp(ctx: android.content.Context, pkg: String): String = try {
    val pm = ctx.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
} catch (e: Exception) {
    "app de música"
}

fun appsInstaladas(ctx: android.content.Context): List<Pair<String, String>> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .filter { it.first != ctx.packageName }
        .distinctBy { it.first }
        .sortedBy { it.second.lowercase() }
}

@Composable
fun PanelAppsMusica(vm: AppVM, ui: Ui) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val apps = remember { appsInstaladas(ctx) }
    PanelContenedor("Elige tu app de música", vm, Panel.Musica) {
        LazyColumn {
            items(apps) { (pkg, nombre) ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.elegirAppMusica(pkg) }.padding(vertical = 14.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) { T(nombre, 19, true) }
                    if (pkg == ui.musicaApp) T("✓", 22, true, pal.acento)
                }
            }
        }
    }
}

fun abrirApp(ctx: android.content.Context, pkg: String) {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
    if (i != null) ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
fun PanelFavoritos(vm: AppVM, ui: Ui) {
    var editando by remember { mutableStateOf(-1) }
    PanelContenedor("Favoritos", vm) {
        if (ui.favoritos.isEmpty()) {
            T("Aún no tienes favoritos. Elige un destino y toca la estrella.", 18)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(ui.favoritos.size) { i ->
                    val f = ui.favoritos[i]
                    if (editando == i) {
                        Renombrar(f.nombre, { vm.renombrarFavorito(i, it); editando = -1 }) { editando = -1 }
                    } else {
                        Row(Modifier.aparecer(i * 60), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.weight(1f)) {
                                FilaLugar(f.nombre, "", categoriaDe(f.nombre, f.tipo)) {
                                    vm.elegirDestino(Lugar(f.nombre, f.lat, f.lon, tipo = f.tipo))
                                    vm.panel(Panel.Ninguno)
                                }
                            }
                            Boton(Icons.Outlined.Edit, "Cambiar nombre", { editando = i }, tam = 52.dp)
                            Boton(Icons.Outlined.Close, "Quitar", { editando = -1; vm.quitarFavorito(i) }, tam = 52.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Campo para cambiar el nombre de algo guardado. */
@Composable
fun Renombrar(actual: String, onGuardar: (String) -> Unit, onCancelar: () -> Unit) {
    var texto by remember(actual) { mutableStateOf(actual) }
    Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Campo(texto, "Nombre", { texto = it.take(40) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Guardar", true) { onGuardar(texto) }
            Chip("Cancelar", false) { onCancelar() }
        }
    }
}

@Composable
fun FilaSwitch(titulo: String, detalle: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.aparecer(90).fillMaxWidth().bloque(pal, 24.dp)
            .pulsable { onCambio(!valor) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            T(titulo, 18, true)
            if (detalle.isNotEmpty()) T(detalle, 14, false, pal.texto.copy(alpha = 0.7f))
        }
        Switch(
            checked = valor,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(checkedTrackColor = pal.secundario, checkedThumbColor = Color.White)
        )
    }
}

@Composable
fun PanelAjustes(vm: AppVM, ui: Ui, onAcceso: () -> Unit) {
    PanelContenedor("Ajustes", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SeccionCuenta(vm)
            Seccion("Asistente")
            FilaSwitch("Ev", "Muestra el gatito asistente sobre el mapa", ui.evActivo) { vm.setEvActivo(it) }
            if (ui.evActivo) FilaSwitch("Escuchar \"Oye Ev\"", "Le hablas sin tocar nada, con la app en pantalla", ui.evVoz) { vm.setEvVoz(it) }
            Seccion("Tema")
            Selector(listOf("Auto" to "auto", "Oscuro" to "oscuro", "Claro" to "claro"), ui.tema) { vm.setTema(it) }
            FilaSwitch("Guía por voz", "Para el casco o el altavoz Bluetooth", ui.voz) { vm.setVoz(it) }
            FilaSwitch("Mapa gira contigo", "Tu dirección siempre hacia arriba", ui.rumboArriba) { vm.setRumboArriba(it) }
            if (ui.bloqueos.isNotEmpty() || ui.tramos.isNotEmpty()) {
                Chip("Quitar ${ui.bloqueos.size + ui.tramos.size} bloqueos", false) { vm.quitarBloqueos() }
            }
            Seccion("Alerta de velocidad")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 60, 80, 100, 120).forEach { v ->
                    Chip(if (v == 0) "No" else "$v km/h", ui.limiteVel == v) { vm.setLimiteVel(v) }
                }
            }
            Seccion("Tipo de mapa")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("3D", ui.mapaTipo != "satelite" && ui.mapaTipo != "estandar") { vm.setMapaTipo("relieve") }
                Chip("Satélite", ui.mapaTipo == "satelite") { vm.setMapaTipo("satelite") }
                Chip("Claro", ui.mapaTipo == "estandar") { vm.setMapaTipo("estandar") }
            }
            Seccion("Más funciones")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ícono del marcador", false) { vm.panel(Panel.Icono) }
                Chip("Rodada", false) { vm.panel(Panel.Grupo) }
                Chip("Seguridad", false) { vm.panel(Panel.Seguridad) }
                Chip("Recorridos", false) { vm.verRecorrido(0L) }
            }
            Seccion("Avisos de otras apps")
            if (!ui.accesoAvisos) {
                T("Necesita acceso a notificaciones de Android.", 16)
                Chip("Dar acceso", true, onClick = onAcceso)
            } else {
                FilaSwitch("Mostrar avisos", "Solo de las apps que elijas", ui.avisosOn) { vm.setAvisosOn(it) }
                FilaSwitch("Leerlos en voz alta", "", ui.avisosVoz) { vm.setAvisosVoz(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Elegir apps (${ui.apps.size})", false) { vm.panel(Panel.Apps) }
                    Chip("Probar", false) { vm.probarAviso() }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun PanelApps(vm: AppVM, ui: Ui) {
    val ctx = LocalContext.current
    val apps = remember {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(i, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != ctx.packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }
    PanelContenedor("¿De qué apps?", vm, Panel.Ajustes) {
        LazyColumn {
            items(apps) { (pkg, nombre) ->
                FilaSwitch(nombre, "", pkg in ui.apps) { vm.setApp(pkg, it) }
            }
        }
    }
}

@Composable
fun PanelDetalles(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val r = ui.rutas.getOrNull(ui.actual)
    PanelContenedor("Detalles de la ruta", vm) {
        if (r == null) {
            T("Sin ruta.", 18)
        } else {
            T(fmtMin(r.seg) + " · " + fmtKm(r.km), 22, true, pal.acento)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(r.maniobras) { m ->
                    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.width(80.dp)) { T(fmtKm(m.km), 15, true, pal.acento) }
                        Box(Modifier.weight(1f)) { T(m.instruccion, 18) }
                    }
                }
            }
        }
    }
}

@Composable
fun Campo(valor: String, etiqueta: String, onCambio: (String) -> Unit, modifier: Modifier = Modifier, teclado: KeyboardType = KeyboardType.Text) {
    val pal = LocalPal.current
    Box(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .vidrio(pal, RoundedCornerShape(30.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = valor,
            onValueChange = onCambio,
            singleLine = true,
            textStyle = TextStyle(fontFamily = Letra, color = pal.texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(pal.secundario),
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { campo ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (valor.isEmpty()) T(etiqueta, 18, false, pal.texto.copy(alpha = 0.55f))
                    campo()
                }
            }
        )
    }
}

@Composable
fun PanelIcono(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val color = COLORES[ui.colorIcono.coerceIn(0, COLORES.size - 1)]
    PanelContenedor("Ícono del marcador", vm, Panel.Ajustes) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Seccion("Forma")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FORMAS.forEach { f ->
                    val sel = f == ui.icono
                    val img = remember(f, color) { bitmapIcono(f, color, 120).asImageBitmap() }
                    Box(
                        Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(pal.chip)
                            .border(if (sel) 2.dp else 1.dp, if (sel) pal.secundario else pal.linea, RoundedCornerShape(18.dp))
                            .clickable { vm.setIcono(f) },
                        contentAlignment = Alignment.Center
                    ) { Image(img, f, Modifier.size(64.dp)) }
                }
            }
            Seccion("Color")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                COLORES.forEachIndexed { i, c ->
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (i == ui.colorIcono) 5.dp else 1.dp, if (i == ui.colorIcono) pal.texto else pal.linea, CircleShape)
                            .clickable { vm.setColorIcono(i) }
                    )
                }
            }
            T("Así se verá en el mapa. Apunta hacia donde avanzas.", 15, false, pal.texto.copy(alpha = 0.75f))
        }
    }
}

@Composable
fun PanelGrupo(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var nombre by remember(ui.nombre) { mutableStateOf(ui.nombre) }
    var codigo by remember { mutableStateOf("") }
    val portapapeles = LocalClipboardManager.current
    var rutaEditando by remember { mutableStateOf(-1) }
    PanelContenedor("Rodada", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (ui.grupo.isBlank()) {
                Campo(nombre, "Tu nombre (opcional)", { nombre = it })
                if (ui.codigoInvitado.isNotBlank()) {
                    Chip("Unirme a la rodada " + ui.codigoInvitado, true) { vm.guardarGrupo(nombre, ui.codigoInvitado) }
                }
                Chip("Crear rodada nueva", ui.codigoInvitado.isBlank()) { vm.crearGrupo(nombre) }
                Seccion("Unirme a un amigo")
                T("Copia el mensaje que te mandó y toca el botón.", 15, false, pal.texto.copy(alpha = 0.75f))
                Chip("Pegar invitación y unirme", true) {
                    vm.unirConTexto(nombre, portapapeles.getText()?.text ?: "")
                }
                Campo(codigo, "O escribe el código", { codigo = it.uppercase() })
                Chip("Unirme con código", false) { vm.guardarGrupo(nombre, codigo) }
            } else {
                Column(
                    Modifier.aparecer(60).fillMaxWidth().bloque(pal, 24.dp).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    T("Código de la rodada", 14, true, pal.acento)
                    T(ui.grupo, 34, true)
                    T(if (ui.grupoConectado) "● Conectado" else "○ Conectando…", 14, true, if (ui.grupoConectado) Color(0xFF2ECC71) else Color(0xFFFFC107))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("Invitar", true) { invitar(ctx, ui.grupo) }
                        Chip("Salir", false) { vm.salirGrupo() }
                    }
                }
                Seccion("Compañeros en línea (${ui.miembros.size})")
                if (ui.miembros.isEmpty()) T("Comparte el código para que se unan.", 16, false, pal.texto.copy(alpha = 0.75f))
                ui.miembros.forEach { m ->
                    val d = ui.yo?.let { dist(it, LatLon(m.lat, m.lon)) }
                    Row(Modifier.aparecer(80).fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { T(m.nombre, 19, true, maxLines = 1) }
                        T((if (d != null) fmtD(d) + " · " else "") + m.vel.toInt() + " km/h", 16, false, pal.texto.copy(alpha = 0.8f))
                        Spacer(Modifier.width(8.dp))
                        Chip("Ir", false) { vm.elegirDestino(Lugar(m.nombre, m.lat, m.lon)) }
                    }
                }
            }
            if (ui.grupo.isNotBlank()) {
                Seccion("Avisar a la rodada")
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Necesito ayuda", "Parada de gasolina", "Espérenme", "Todo bien").forEach { x ->
                        Chip(x, x == "Necesito ayuda") { vm.enviarMensaje(x) }
                    }
                }
            }
            Seccion("Paradas")
            FilaSwitch("Modo rodada", "Cada lugar que busques se añade como parada", ui.rodadaOn) { vm.setRodada(it) }
            ui.paradas.forEachIndexed { i, l ->
                Row(Modifier.aparecer(i * 60).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    T((i + 1).toString(), 20, true, pal.acento)
                    SelloCategoria(l.categoria, 36.dp)
                    Box(Modifier.weight(1f)) { T(l.nombre, 18, true, maxLines = 1) }
                    if (i > 0) Boton(Icons.Outlined.KeyboardArrowUp, "Subir parada", { vm.subirParada(i) }, tam = 52.dp)
                    Boton(Icons.Outlined.Delete, "Quitar parada", { vm.quitarParada(i) }, tam = 52.dp)
                }
            }
            if (ui.paradas.isNotEmpty() || ui.destino != null) Chip("Guardar esta ruta", false) { vm.guardarRuta() }
            if (ui.rutasGuardadas.isNotEmpty()) Seccion("Rutas guardadas")
            ui.rutasGuardadas.forEachIndexed { i, r ->
                if (rutaEditando == i) {
                    Renombrar(r.nombre, { vm.renombrarRuta(i, it); rutaEditando = -1 }) { rutaEditando = -1 }
                } else {
                    Row(Modifier.aparecer(i * 50).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f).clickable { vm.cargarRuta(i) }.padding(vertical = 8.dp)) {
                            T(r.nombre, 18, true, maxLines = 1)
                            T("${r.paradas.size} parada(s) · toca para cargar", 14, false, pal.texto.copy(alpha = 0.7f))
                        }
                        Boton(Icons.Outlined.Edit, "Cambiar nombre", { rutaEditando = i }, tam = 52.dp)
                        Boton(Icons.Outlined.Delete, "Borrar ruta", { rutaEditando = -1; vm.borrarRuta(i) }, tam = 52.dp)
                    }
                }
            }
            if (ui.rodadaOn && ui.paradas.isEmpty()) T("Cierra este panel y busca el primer lugar.", 16, false, pal.texto.copy(alpha = 0.75f))
            if (ui.grupo.isNotBlank() && (ui.paradas.isNotEmpty() || ui.destino != null)) {
                Chip("Compartir ruta con la rodada", true) { vm.compartirRuta() }
            }
            T("Tu ubicación viaja cifrada por un servidor público gratuito y la ven quienes tengan el código. Sal de la rodada para dejar de compartirla.", 13, false, pal.texto.copy(alpha = 0.65f))
        }
    }
}

fun invitar(ctx: android.content.Context, codigo: String) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, "Únete a mi rodada en Evening Map. Copia este mensaje, abre la pestaña Rodada y toca Pegar invitación. Código: $codigo")
    ctx.startActivity(Intent.createChooser(i, "Invitar a la rodada"))
}

@Composable
fun Seccion(titulo: String) {
    val pal = LocalPal.current
    T(titulo.uppercase(), 13, true, pal.acento, Modifier.padding(start = 6.dp, top = 14.dp, bottom = 4.dp))
}

/** La policía va en azul para no confundirla con un peligro del camino. */
const val AZUL_POLICIA = 0xFF2F8CFF

@Composable
fun colorDeTipo(tipo: String): Color = if (tipo == "Policía") Color(AZUL_POLICIA) else LocalPal.current.alerta

/** Ícono de cada tipo de peligro. */
fun iconoDeTipo(tipo: String): ImageVector = when (tipo) {
    "Policía" -> Icons.Outlined.LocalPolice
    "Accidente" -> Icons.Outlined.CarCrash
    "Obra" -> Icons.Outlined.Construction
    "Gravilla o aceite" -> Icons.Outlined.WaterDrop
    "Inundación" -> Icons.Outlined.Water
    "Zona insegura" -> Icons.Outlined.Shield
    "Animal en el camino" -> Icons.Outlined.Pets
    else -> Icons.Outlined.Warning
}

@Composable
fun PanelPeligros(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    PanelContenedor("Reportar aquí", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TIPOS_PELIGRO.forEach { t ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .aparecer(TIPOS_PELIGRO.indexOf(t) * 45)
                        .height(62.dp)
                        .bloque(pal, 31.dp)
                        .pulsable { vm.reportarPeligro(t) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(colorDeTipo(t).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Icon(iconoDeTipo(t), contentDescription = null, tint = colorDeTipo(t))
                    }
                    T(t, 20, true)
                }
            }
            T("El reporte queda donde estás y avisa a quien se acerque. Dura de 2 horas a 3 días según el tipo.", 13, false, pal.texto.copy(alpha = 0.65f))
        }
    }
}

@Composable
fun PanelSeguridad(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    var nombre by remember { mutableStateOf("") }
    var tel by remember { mutableStateOf("") }
    PanelContenedor("Seguridad", vm, Panel.Ajustes) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilaSwitch("Detector de choque", "Si hay un golpe fuerte yendo en movimiento, cuenta 30 segundos y manda SMS con tu ubicación", ui.choqueOn) { vm.setChoque(it) }
            Seccion("Contactos de emergencia")
            if (ui.contactos.isEmpty()) T("Aún no agregas ninguno.", 16, false, pal.texto.copy(alpha = 0.75f))
            ui.contactos.forEachIndexed { i, c ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        T(c.nombre, 19, true, maxLines = 1)
                        T(c.tel, 15, false, pal.texto.copy(alpha = 0.75f))
                    }
                    Boton(Icons.Outlined.Delete, "Quitar contacto", { vm.quitarContacto(i) }, tam = 52.dp)
                }
            }
            Campo(nombre, "Nombre", { nombre = it })
            Campo(tel, "Teléfono", { tel = it }, teclado = KeyboardType.Phone)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Agregar", true) { vm.agregarContacto(nombre, tel); nombre = ""; tel = "" }
                Chip("Probar (no envía)", false) { vm.simulacro() }
            }
            T("Funciona con la app abierta. El SMS lo manda tu teléfono con tu saldo o plan. Un golpe fuerte al teléfono en movimiento (por ejemplo, un bache muy grande) puede dar falsa alarma: por eso hay cuenta regresiva para cancelar.", 13, false, pal.texto.copy(alpha = 0.65f))
        }
    }
}
