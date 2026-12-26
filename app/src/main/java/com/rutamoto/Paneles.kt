package com.rutamoto

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
    val forma = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .entrada(70f)
            .fillMaxSize()
            .clip(forma)
            .background(pal.panel.copy(alpha = 0.86f))
            .background(Brush.linearGradient(listOf(pal.primario.copy(alpha = 0.35f), Color.Transparent, pal.acento.copy(alpha = 0.14f))))
            .border(1.dp, pal.brillo(), forma)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (atras != Panel.Ninguno) Boton(Icons.Rounded.ArrowBack, "Atrás", { vm.panel(atras) }, tam = 56.dp)
            Box(Modifier.weight(1f)) { T(titulo, 26, true) }
            Boton(Icons.Rounded.Close, "Cerrar", { vm.panel(Panel.Ninguno) }, tam = 56.dp)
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
                (slideInHorizontally(tween(320)) { it * dir } + fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.9f)) togetherWith
                    (slideOutHorizontally(tween(260)) { -it * dir / 3 } + fadeOut(tween(180)) + scaleOut(tween(260), targetScale = 0.9f))
            },
            label = "paneles"
        ) { actual ->
        when (actual) {
            Panel.Musica -> PanelMusica(vm, ui, onAcceso)
            Panel.AppsMusica -> PanelAppsMusica(vm, ui)
            Panel.Favoritos -> PanelFavoritos(vm, ui)
            Panel.Ajustes -> PanelAjustes(vm, ui, onAcceso)
            Panel.Apps -> PanelApps(vm, ui)
            Panel.Detalles -> PanelDetalles(vm, ui)
            Panel.Icono -> PanelIcono(vm, ui)
            Panel.Grupo -> PanelGrupo(vm, ui)
            Panel.Peligros -> PanelPeligros(vm, ui)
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
            if (m.hay) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    val p = m.portada
                    if (p != null) {
                        Image(
                            p.asImageBitmap(), null,
                            Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        T(m.titulo, 24, true, maxLines = 2)
                        T(m.artista, 18, false, pal.texto.copy(alpha = 0.8f), maxLines = 1)
                        T(m.app, 14, true, pal.acento)
                        Ecualizador(m.sonando)
                    }
                }
            } else {
                T("Abre tu app de música, dale reproducir una vez y regresa aquí.", 18)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Boton(Icons.Rounded.SkipPrevious, "Anterior", { MediaBridge.anterior() }, tam = 80.dp)
                Boton(if (m.sonando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", { MediaBridge.playPausa() }, tam = 96.dp, activo = true)
                Boton(Icons.Rounded.SkipNext, "Siguiente", { MediaBridge.siguiente() }, tam = 80.dp)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("Abrir Spotify", false) { abrirApp(ctx, "com.spotify.music") }
                Chip("Abrir YouTube Music", false) { abrirApp(ctx, "com.google.android.apps.youtube.music") }
                if (ui.musicaApp.isNotBlank() && ui.musicaApp != "com.spotify.music" && ui.musicaApp != "com.google.android.apps.youtube.music") {
                    val nombre = remember(ui.musicaApp) { nombreApp(ctx, ui.musicaApp) }
                    Chip("Abrir $nombre", true) { abrirApp(ctx, ui.musicaApp) }
                }
                Chip("Otra app…", false) { vm.panel(Panel.AppsMusica) }
            }
            FilaSwitch("Ventana flotante", "Muestra lo que escuchas encima del mapa", ui.miniMusica) { vm.setMiniMusica(it) }
            if (!m.acceso) {
                T("Para ver la canción y la portada, activa el acceso a notificaciones. Si Android lo muestra bloqueado: abre Info de la app, toca los tres puntos y elige Permitir configuración restringida.", 15, false, pal.texto.copy(alpha = 0.8f))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip("1. Info de la app", false) {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                    }
                    Chip("2. Dar acceso", true, onAcceso)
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
                    Modifier.fillMaxWidth().clickable { vm.elegirAppMusica(pkg); abrirApp(ctx, pkg) }.padding(vertical = 14.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) { T(nombre, 19, true) }
                    if (pkg == ui.musicaApp) T("✓", 22, true, pal.acento)
                }
            }
        }
    }
}

/** Ventanita sobre el mapa: portada, canción y controles. */
@Composable
fun MiniReproductor(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val m by MediaBridge.estado.collectAsState()
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val p = m.portada
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(pal.chip).clickable { vm.panel(Panel.Musica) },
                contentAlignment = Alignment.Center
            ) {
                if (p != null) Image(p.asImageBitmap(), "Portada", Modifier.size(56.dp), contentScale = ContentScale.Crop)
                else Icon(Icons.Rounded.MusicNote, "Música", tint = pal.acento, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f).clickable { vm.panel(Panel.Musica) }) {
                val titulo = if (m.hay && m.titulo.isNotBlank()) m.titulo
                    else if (ui.musicaApp.isNotBlank()) remember(ui.musicaApp) { nombreApp(ctx, ui.musicaApp) }
                    else "Tu música"
                T(titulo, 17, true, maxLines = 1)
                T(
                    if (!m.acceso) "Toca para activar el título" else if (m.hay) m.artista else "Dale reproducir en tu app",
                    13, false, pal.texto.copy(alpha = 0.75f), maxLines = 1
                )
                Ecualizador(m.sonando)
            }
            Boton(Icons.Rounded.Close, "Ocultar ventana", { vm.setMiniMusica(false) }, tam = 40.dp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Boton(Icons.Rounded.SkipPrevious, "Anterior", { MediaBridge.anterior() }, tam = 60.dp)
            Boton(if (m.sonando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", { MediaBridge.playPausa() }, tam = 60.dp, activo = true)
            Boton(Icons.Rounded.SkipNext, "Siguiente", { MediaBridge.siguiente() }, tam = 60.dp)
        }
    }
}

fun abrirApp(ctx: android.content.Context, pkg: String) {
    val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
    if (i != null) ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
fun PanelFavoritos(vm: AppVM, ui: Ui) {
    PanelContenedor("Favoritos", vm) {
        if (ui.favoritos.isEmpty()) {
            T("Aún no tienes favoritos. Elige un destino y toca la estrella.", 18)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(ui.favoritos.size) { i ->
                    val f = ui.favoritos[i]
                    Row(Modifier.aparecer(i * 60), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            FilaLugar(f.nombre, "") {
                                vm.elegirDestino(Lugar(f.nombre, f.lat, f.lon))
                                vm.panel(Panel.Ninguno)
                            }
                        }
                        Boton(Icons.Rounded.Close, "Quitar", { vm.quitarFavorito(i) }, tam = 52.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun FilaSwitch(titulo: String, detalle: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier.aparecer(90).fillMaxWidth().clickable { onCambio(!valor) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            T(titulo, 19, true)
            if (detalle.isNotEmpty()) T(detalle, 14, false, pal.texto.copy(alpha = 0.7f))
        }
        Switch(
            checked = valor,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(checkedTrackColor = pal.primario, checkedThumbColor = pal.sobre)
        )
    }
}

@Composable
fun PanelAjustes(vm: AppVM, ui: Ui, onAcceso: () -> Unit) {
    PanelContenedor("Ajustes", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Seccion("Tema")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Auto", ui.tema == "auto") { vm.setTema("auto") }
                Chip("Oscuro", ui.tema == "oscuro") { vm.setTema("oscuro") }
                Chip("Claro", ui.tema == "claro") { vm.setTema("claro") }
            }
            FilaSwitch("Guía por voz", "Para el casco o el altavoz Bluetooth", ui.voz) { vm.setVoz(it) }
            FilaSwitch("Mapa gira contigo", "Tu dirección siempre hacia arriba", ui.rumboArriba) { vm.setRumboArriba(it) }
            Seccion("Rutas para moto")
            FilaSwitch("Evitar autopistas", "", ui.sinAutopistas) { vm.setSinAutopistas(it) }
            FilaSwitch("Evitar peajes", "", ui.sinPeajes) { vm.setSinPeajes(it) }
            FilaSwitch("Evitar caminos de tierra", "", ui.sinTierra) { vm.setSinTierra(it) }
            if (ui.bloqueos.isNotEmpty() || ui.tramos.isNotEmpty()) {
                Chip("Quitar ${ui.bloqueos.size + ui.tramos.size} bloqueos", false) { vm.quitarBloqueos() }
            }
            Seccion("Alerta de velocidad")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 60, 80, 100, 120).forEach { v ->
                    Chip(if (v == 0) "No" else "$v km/h", ui.limiteVel == v) { vm.setLimiteVel(v) }
                }
            }
            Seccion("Tipo de mapa")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("3D", ui.mapaTipo != "satelite" && ui.mapaTipo != "estandar") { vm.setMapaTipo("relieve") }
                Chip("Satélite", ui.mapaTipo == "satelite") { vm.setMapaTipo("satelite") }
                Chip("Claro", ui.mapaTipo == "estandar") { vm.setMapaTipo("estandar") }
            }
            Seccion("Más funciones")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ícono del marcador", false) { vm.panel(Panel.Icono) }
                Chip("Rodada", false) { vm.panel(Panel.Grupo) }
                Chip("Seguridad", false) { vm.panel(Panel.Seguridad) }
            }
            Seccion("Avisos de otras apps")
            if (!ui.accesoAvisos) {
                T("Necesita acceso a notificaciones de Android.", 16)
                Chip("Dar acceso", true, onAcceso)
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
            .clip(RoundedCornerShape(16.dp))
            .background(pal.chip.copy(alpha = if (pal.oscuro) 0.6f else 1f))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = valor,
            onValueChange = onCambio,
            singleLine = true,
            textStyle = TextStyle(color = pal.texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(pal.acento),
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
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FORMAS.forEach { f ->
                    val sel = f == ui.icono
                    val img = remember(f, color) { bitmapIcono(f, color, 120).asImageBitmap() }
                    Box(
                        Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) pal.primario.copy(alpha = 0.55f) else pal.chip)
                            .border(if (sel) 3.dp else 1.dp, if (sel) pal.acento else pal.acento.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                            .clickable { vm.setIcono(f) },
                        contentAlignment = Alignment.Center
                    ) { Image(img, f, Modifier.size(64.dp)) }
                }
            }
            Seccion("Color")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                COLORES.forEachIndexed { i, c ->
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (i == ui.colorIcono) 5.dp else 1.dp, if (i == ui.colorIcono) pal.texto else pal.acento.copy(alpha = 0.4f), CircleShape)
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
                    Modifier.aparecer(60).fillMaxWidth().background(pal.chip, RoundedCornerShape(20.dp)).padding(16.dp),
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
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Box(Modifier.weight(1f)) { T(l.nombre, 18, true, maxLines = 1) }
                    if (i > 0) Boton(Icons.Rounded.KeyboardArrowUp, "Subir parada", { vm.subirParada(i) }, tam = 52.dp)
                    Boton(Icons.Rounded.Delete, "Quitar parada", { vm.quitarParada(i) }, tam = 52.dp)
                }
            }
            if (ui.paradas.isNotEmpty() || ui.destino != null) Chip("Guardar esta ruta", false) { vm.guardarRuta() }
            if (ui.rutasGuardadas.isNotEmpty()) Seccion("Rutas guardadas")
            ui.rutasGuardadas.forEachIndexed { i, r ->
                Row(Modifier.aparecer(i * 50).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).clickable { vm.cargarRuta(i) }.padding(vertical = 8.dp)) {
                        T(r.nombre, 18, true, maxLines = 1)
                        T("${r.paradas.size} parada(s) · toca para cargar", 14, false, pal.texto.copy(alpha = 0.7f))
                    }
                    Boton(Icons.Rounded.Delete, "Borrar ruta", { vm.borrarRuta(i) }, tam = 52.dp)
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
    Row(Modifier.padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(5.dp).height(18.dp).background(pal.acento, RoundedCornerShape(3.dp)))
        T(titulo, 16, true, pal.acento)
    }
}

@Composable
fun PanelPeligros(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    PanelContenedor("Reportar peligro aquí", vm) {
        // fillMaxSize acota el alto para que el scroll funcione y se alcancen
        // todas las opciones (Inundación, Vehículo detenido…) sin que queden tapadas.
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TIPOS_PELIGRO.forEach { t ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .aparecer(TIPOS_PELIGRO.indexOf(t) * 45)
                        .height(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(pal.chip)
                        .clickable { vm.reportarPeligro(t) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    T(simboloPeligro(t), 28)
                    T(t, 20, true)
                }
            }
            T("El reporte queda donde estás y avisa a quien se acerque. Dura de 3 horas a 3 días según el tipo.", 13, false, pal.texto.copy(alpha = 0.65f))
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
                    Boton(Icons.Rounded.Delete, "Quitar contacto", { vm.quitarContacto(i) }, tam = 52.dp)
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
