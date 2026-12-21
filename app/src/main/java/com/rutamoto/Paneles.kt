package com.rutamoto

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp

@Composable
fun PanelContenedor(titulo: String, vm: AppVM, atras: Panel = Panel.Ninguno, contenido: @Composable () -> Unit) {
    val pal = LocalPal.current
    val forma = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxSize()
            .clip(forma)
            .background(pal.panel)
            .border(1.dp, pal.acento.copy(alpha = 0.35f), forma)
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
        when (ui.panel) {
            Panel.Musica -> PanelMusica(vm, onAcceso)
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

@Composable
fun PanelMusica(vm: AppVM, onAcceso: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val m by MediaBridge.estado.collectAsState()
    PanelContenedor("Música", vm) {
        if (!m.acceso) {
            T("Para controlar Spotify o YouTube Music desde aquí, da acceso a notificaciones a RutaMoto.", 18)
            Boton(Icons.Rounded.MusicNote, "Dar acceso", onAcceso, tam = 72.dp, activo = true)
        } else if (!m.hay) {
            T("No hay música sonando. Abre Spotify o YouTube Music y dale reproducir.", 18)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("Spotify", false) { abrirApp(ctx, "com.spotify.music") }
                Chip("YouTube Music", false) { abrirApp(ctx, "com.google.android.apps.youtube.music") }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                val b = m.portada
                if (b != null) {
                    Image(
                        b.asImageBitmap(), null,
                        Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(Modifier.weight(1f)) {
                    T(m.titulo, 24, true, maxLines = 2)
                    T(m.artista, 18, false, pal.texto.copy(alpha = 0.8f), maxLines = 1)
                    T(m.app, 14, true, pal.acento)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Boton(Icons.Rounded.SkipPrevious, "Anterior", { MediaBridge.anterior() }, tam = 80.dp)
                Boton(if (m.sonando) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", { MediaBridge.playPausa() }, tam = 96.dp, activo = true)
                Boton(Icons.Rounded.SkipNext, "Siguiente", { MediaBridge.siguiente() }, tam = 80.dp)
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
    PanelContenedor("Favoritos", vm) {
        if (ui.favoritos.isEmpty()) {
            T("Aún no tienes favoritos. Elige un destino y toca la estrella.", 18)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(ui.favoritos.size) { i ->
                    val f = ui.favoritos[i]
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
        Modifier.fillMaxWidth().clickable { onCambio(!valor) }.padding(vertical = 10.dp),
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
            colors = SwitchDefaults.colors(checkedTrackColor = pal.acento, checkedThumbColor = pal.sobre)
        )
    }
}

@Composable
fun PanelAjustes(vm: AppVM, ui: Ui, onAcceso: () -> Unit) {
    PanelContenedor("Ajustes", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            T("Tema", 15, true, LocalPal.current.acento)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Auto", ui.tema == "auto") { vm.setTema("auto") }
                Chip("Oscuro", ui.tema == "oscuro") { vm.setTema("oscuro") }
                Chip("Claro", ui.tema == "claro") { vm.setTema("claro") }
            }
            FilaSwitch("Guía por voz", "Para el casco o el altavoz Bluetooth", ui.voz) { vm.setVoz(it) }
            FilaSwitch("Mapa gira contigo", "Tu dirección siempre hacia arriba", ui.rumboArriba) { vm.setRumboArriba(it) }
            T("Rutas para moto", 15, true, LocalPal.current.acento)
            FilaSwitch("Evitar autopistas", "", ui.sinAutopistas) { vm.setSinAutopistas(it) }
            FilaSwitch("Evitar peajes", "", ui.sinPeajes) { vm.setSinPeajes(it) }
            FilaSwitch("Evitar caminos de tierra", "", ui.sinTierra) { vm.setSinTierra(it) }
            if (ui.bloqueos.isNotEmpty()) {
                Chip("Quitar ${ui.bloqueos.size} calles evitadas", false) { vm.quitarBloqueos() }
            }
            T("Tipo de mapa", 15, true, LocalPal.current.acento)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Relieve", ui.mapaTipo == "relieve") { vm.setMapaTipo("relieve") }
                Chip("Satélite", ui.mapaTipo == "satelite") { vm.setMapaTipo("satelite") }
                Chip("Estándar", ui.mapaTipo == "estandar") { vm.setMapaTipo("estandar") }
            }
            T("Más funciones", 15, true, LocalPal.current.acento)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Ícono del marcador", false) { vm.panel(Panel.Icono) }
                Chip("Grupo y rodada", false) { vm.panel(Panel.Grupo) }
                Chip("Seguridad", false) { vm.panel(Panel.Seguridad) }
            }
            T("Avisos de otras apps", 15, true, LocalPal.current.acento)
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
            T("Forma", 15, true, pal.acento)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FORMAS.forEach { f ->
                    val sel = f == ui.icono
                    val img = remember(f, color) { bitmapIcono(f, color, 120).asImageBitmap() }
                    Box(
                        Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (sel) pal.acento.copy(alpha = 0.35f) else pal.chip)
                            .border(if (sel) 3.dp else 1.dp, if (sel) pal.acento else pal.acento.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                            .clickable { vm.setIcono(f) },
                        contentAlignment = Alignment.Center
                    ) { Image(img, f, Modifier.size(64.dp)) }
                }
            }
            T("Color", 15, true, pal.acento)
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
    var nombre by remember(ui.nombre) { mutableStateOf(ui.nombre) }
    var codigo by remember(ui.grupo) { mutableStateOf(ui.grupo) }
    var db by remember(ui.dbUrl) { mutableStateOf(ui.dbUrl) }
    PanelContenedor("Grupo y rodada", vm, Panel.Ajustes) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("Grupo", 15, true, pal.acento)
            Campo(nombre, "Tu nombre", { nombre = it })
            Campo(codigo, "Código del grupo (el mismo para todos)", { codigo = it })
            Campo(db, "Dirección del servidor (https://…firebaseio.com)", { db = it }, teclado = KeyboardType.Uri)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(if (ui.grupo.isBlank()) "Entrar al grupo" else "Guardar", true) { vm.guardarGrupo(nombre, codigo, db) }
                if (ui.grupo.isNotBlank()) Chip("Salir", false) { vm.salirGrupo() }
            }
            if (ui.grupo.isNotBlank()) {
                T("Compañeros en línea (${ui.miembros.size})", 15, true, pal.acento)
                if (ui.miembros.isEmpty()) T("Nadie más conectado todavía.", 16, false, pal.texto.copy(alpha = 0.75f))
                ui.miembros.forEach { m ->
                    val d = ui.yo?.let { dist(it, LatLon(m.lat, m.lon)) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { T(m.nombre, 19, true, maxLines = 1) }
                        T((if (d != null) fmtD(d) + " · " else "") + m.vel.toInt() + " km/h", 16, false, pal.texto.copy(alpha = 0.8f))
                    }
                }
            }
            T("Rodada", 15, true, pal.acento)
            FilaSwitch("Modo rodada", "Cada lugar que busques se añade como parada", ui.rodadaOn) { vm.setRodada(it) }
            if (ui.paradas.isNotEmpty()) {
                ui.paradas.forEachIndexed { i, l ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        T((i + 1).toString(), 20, true, pal.acento)
                        Box(Modifier.weight(1f)) { T(l.nombre, 18, true, maxLines = 1) }
                        Boton(Icons.Rounded.Delete, "Quitar parada", { vm.quitarParada(i) }, tam = 52.dp)
                    }
                }
            } else if (ui.rodadaOn) {
                T("Cierra este panel y busca el primer lugar.", 16, false, pal.texto.copy(alpha = 0.75f))
            }
            if (ui.grupo.isNotBlank() && (ui.paradas.isNotEmpty() || ui.destino != null)) {
                Chip("Compartir ruta con el grupo", true) { vm.compartirRuta() }
            }
            T("Los compañeros ven tu ubicación mientras estés en el grupo. Sal del grupo para dejar de compartirla.", 13, false, pal.texto.copy(alpha = 0.65f))
        }
    }
}

@Composable
fun PanelPeligros(vm: AppVM, ui: Ui) {
    val pal = LocalPal.current
    PanelContenedor("Reportar peligro aquí", vm) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ui.dbUrl.isBlank()) {
                T("Para compartir reportes con otros motociclistas, escribe primero la dirección del servidor en Ajustes > Grupo y rodada.", 16, false, pal.texto.copy(alpha = 0.8f))
            }
            TIPOS_PELIGRO.forEach { t ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(pal.chip)
                        .clickable { vm.reportarPeligro(t) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Warning, null, tint = Color(0xFFFF9800), modifier = Modifier.size(30.dp))
                    T(t, 20, true)
                }
            }
            T("El reporte queda en tu ubicación actual y avisa a quien pase cerca durante 24 horas.", 13, false, pal.texto.copy(alpha = 0.65f))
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
            T("Contactos de emergencia", 15, true, pal.acento)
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
