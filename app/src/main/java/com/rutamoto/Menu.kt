package com.rutamoto

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** A qué sección del menú pertenece cada panel. */
fun seccionDe(panel: Panel): Int = when (panel) {
    Panel.Musica, Panel.AppsMusica -> 1
    Panel.Moto, Panel.Grupo, Panel.Peligros, Panel.Seguridad, Panel.Historial -> 2
    Panel.Favoritos -> 3
    Panel.Ajustes, Panel.Apps, Panel.Icono -> 4
    else -> 0
}

/** El menú abierto: riel morado a la izquierda y el panel a la derecha, unidos en la sección elegida. */
@Composable
fun MarcoMenu(vm: AppVM, ui: Ui, onAcceso: () -> Unit, modifier: Modifier) {
    val pal = LocalPal.current
    var abierto by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier
            .entrada(50f)
            .fillMaxWidth()
            .sombra(30.dp, fuerza = pal.fuerzaSombra)
            .funda(pal, 26.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(pal.fondoMorado())
            .destellos()
    ) {
        CompositionLocalProvider(LocalPal provides pal.enMorado()) {
            RielMenu(vm, ui, pal, abierto) { abierto = !abierto }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                .background(pal.panel)
        ) {
            CompositionLocalProvider(LocalEnMarco provides true) {
                PanelActivo(vm, ui, onAcceso, Modifier.fillMaxSize())
            }
        }
    }
}

/** El riel: logo arriba, botón para ver los nombres y las secciones. [base] son los colores del panel. */
@Composable
private fun RielMenu(vm: AppVM, ui: Ui, base: Pal, abierto: Boolean, onAbrir: () -> Unit) {
    val morado = LocalPal.current
    val alto = 52.dp
    val hueco = 12.dp
    val ancho by animateDpAsState(
        if (abierto) 164.dp else 76.dp,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f),
        label = "riel"
    )
    val activa = seccionDe(ui.panel)
    val secciones = listOf(
        Triple("Mapa", Icons.Outlined.Map, Panel.Ninguno),
        Triple("Música", Icons.Outlined.MusicNote, Panel.Musica),
        Triple("Moto", Icons.Outlined.TwoWheeler, Panel.Moto),
        Triple("Favoritos", Icons.Outlined.Star, Panel.Favoritos),
        Triple("Ajustes", Icons.Outlined.Settings, Panel.Ajustes)
    )
    Column(
        Modifier
            .width(ancho)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.padding(start = 11.dp).size(52.dp).vidrio(morado, CircleShape), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.logo), "Evening Map", Modifier.size(38.dp))
        }
        Box(
            Modifier
                .padding(start = 13.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = if (abierto) "Ocultar nombres" else "Ver nombres", onClick = onAbrir),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(34.dp).vidrio(morado, CircleShape), contentAlignment = Alignment.Center) {
                Icon(
                    if (abierto) Icons.Outlined.ChevronLeft else Icons.Outlined.ChevronRight,
                    contentDescription = if (abierto) "Ocultar nombres" else "Ver nombres",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box {
            val y by animateDpAsState(
                (alto + hueco) * activa,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 230f),
                label = "elegida"
            )
            Box(Modifier.offset(y = y).padding(start = 11.dp).fillMaxWidth().height(alto).unido(base.panel))
            Column(verticalArrangement = Arrangement.spacedBy(hueco)) {
                secciones.forEachIndexed { i, (nombre, icono, destino) ->
                    val elegida = i == activa
                    val letra by animateColorAsState(if (elegida) base.texto else Color.White.copy(alpha = 0.78f), tween(320), label = "letra")
                    val tinta by animateColorAsState(if (elegida) base.secundario else Color.White.copy(alpha = 0.72f), tween(320), label = "tinta")
                    val forma = RoundedCornerShape(26.dp)
                    Row(
                        Modifier
                            .padding(horizontal = 11.dp)
                            .fillMaxWidth()
                            .height(alto)
                            .then(
                                if (elegida) Modifier
                                    .vidrio(morado, forma)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF1C6CFF).copy(alpha = 0.48f),
                                                Color(0xFF5140C9).copy(alpha = 0.28f),
                                                Color(0xFF152A55).copy(alpha = 0.20f)
                                            )
                                        ), forma
                                    )
                                    .border(1.dp, Color(0xFF83B5FF).copy(alpha = 0.72f), forma)
                                else Modifier.vidrio(morado, forma)
                            )
                            .clickable(onClickLabel = nombre) { vm.panel(destino) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(alto), contentAlignment = Alignment.Center) {
                            if (elegida) {
                                Box(
                                    Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 1.dp)
                                        .width(3.dp)
                                        .height(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF8EDBFF))
                                )
                            }
                            Icon(icono, contentDescription = nombre, tint = tinta, modifier = Modifier.size(26.dp))
                        }
                        AnimatedVisibility(
                            visible = abierto,
                            enter = fadeIn(tween(220, delayMillis = 35)) + expandHorizontally(tween(260), expandFrom = Alignment.Start),
                            exit = shrinkHorizontally(tween(180), shrinkTowards = Alignment.Start) + fadeOut(tween(140))
                        ) {
                            T(nombre, 14, true, letra, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
