package io.github.escuderovictor.inrtracker

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import io.github.escuderovictor.inrtracker.ui.LocalSelectionBarHost
import io.github.escuderovictor.inrtracker.ui.LocalBackdrop
import io.github.escuderovictor.inrtracker.ui.Tutorial
import io.github.escuderovictor.inrtracker.ui.TutorialDialog
import androidx.compose.runtime.mutableStateOf
import io.github.escuderovictor.inrtracker.ui.BottomBarState
import io.github.escuderovictor.inrtracker.ui.LocalBottomBarState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import io.github.escuderovictor.inrtracker.ui.LocalBottomBarSpace
import io.github.escuderovictor.inrtracker.ui.glassSurface
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import io.github.escuderovictor.inrtracker.ui.SelectionBarHost
import io.github.escuderovictor.inrtracker.ui.SelectionDeletePill
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.escuderovictor.inrtracker.ui.DataScreen
import io.github.escuderovictor.inrtracker.ui.FoodScreen
import io.github.escuderovictor.inrtracker.ui.InrScreen
import io.github.escuderovictor.inrtracker.ui.InrTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla completa: la app se dibuja bajo las barras del sistema, con iconos oscuros sobre fondo claro
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent { InrTheme { AppRoot() } }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    INR("INR", Icons.Default.MonitorHeart),
    FOOD("Comidas", Icons.Default.Restaurant),
    DATA("Datos", Icons.Default.FolderOpen)
}

/** Espacio que ocupa la barra flotante (alto + márgenes), que las pantallas dejan libre abajo. */
private val TabBarHeight = 64.dp
private val TabBarSpace = TabBarHeight + 20.dp

/** Raíz de la app: la pestaña activa y, flotando encima, la barra de pestañas en cápsula. */
@Composable
private fun AppRoot() {
    var tab by rememberSaveable { mutableIntStateOf(Tab.INR.ordinal) }
    val selectionHost = remember { SelectionBarHost() }
    // Lo que hay detrás de la barra flotante, para verlo desenfocado a través del cristal
    val backdrop = rememberGraphicsLayer()
    val barState = remember { BottomBarState() }
    // Guía de bienvenida: sola la primera vez; luego con el botón de ayuda (?) de la pestaña INR
    val context = androidx.compose.ui.platform.LocalContext.current
    var showTutorial by rememberSaveable { mutableStateOf(!Tutorial.seen(context)) }
    // La pantalla de bienvenida solo la primera vez; desde «?» se salta
    var tutorialFromHelp by rememberSaveable { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalBottomBarState provides barState,
        LocalSelectionBarHost provides selectionHost,
        LocalBackdrop provides backdrop,
        LocalBottomBarSpace provides TabBarSpace
    ) {
    Box(Modifier.fillMaxSize()) {
        // Las pantallas ocupan todo el alto: sus listas pasan por debajo de la barra translúcida
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    backdrop.record { this@drawWithContent.drawContent() }
                    drawLayer(backdrop)
                }
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Cambio de pestaña con un fundido corto (rápido, para que no se note espera)
            Crossfade(targetState = Tab.entries[tab], animationSpec = tween(180), label = "tab") { t ->
                when (t) {
                    Tab.INR -> InrScreen(onHelp = { tutorialFromHelp = true; showTutorial = true })
                    Tab.FOOD -> FoodScreen()
                    Tab.DATA -> DataScreen()
                }
            }
        }
        val haptics = LocalHapticFeedback.current
        // Con algo seleccionado, «✕ · Borrar N» ocupa el sitio de las pestañas (no tapa la lista)
        val selection = selectionHost.current
        AnimatedContent(
            targetState = selection != null,
            transitionSpec = {
                (fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.92f))
                    .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.92f))
            },
            contentAlignment = Alignment.Center,
            label = "bottomBar",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) { selecting ->
            val bar = selectionHost.current
            if (selecting && bar != null) {
                SelectionDeletePill(count = bar.count, onCancel = bar.onCancel, onDelete = bar.onDelete, height = TabBarHeight)
            } else if (!selecting) {
                // Al bajar por la lista la barra se hace un poco más pequeña; arriba del todo vuelve a su tamaño
                val barScale by animateFloatAsState(
                    targetValue = if (barState.compact) 0.86f else 1f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                    label = "barScale"
                )
                FloatingTabBar(
                    modifier = Modifier.graphicsLayer {
                        scaleX = barScale
                        scaleY = barScale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
                    selected = tab,
                    onSelect = {
                        if (it != tab) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) // vibración muy ligera
                        tab = it
                    }
                )
            }
        }

        // Guía de bienvenida por encima de todo (la primera vez, o desde el botón de ayuda)
        if (showTutorial) {
            TutorialDialog(showWelcome = !tutorialFromHelp, onFinish = {
                Tutorial.markSeen(context)
                showTutorial = false
            })
        }
    }
    }
}

/**
 * Barra de pestañas flotante en forma de cápsula, inspirada en el estilo "Liquid Glass" pero opaca:
 * sombra suave, degradado sutil, un brillo en el borde superior y un indicador que se desliza
 * con un pequeño rebote entre pestañas.
 */
@Composable
private fun FloatingTabBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(percent = 50)
    BoxWithConstraints(
        modifier
            .width(300.dp)
            .height(TabBarHeight)
            // Cristal esmerilado: se ve la lista desenfocada por debajo
            .glassSurface(shape)
            .padding(5.dp)
    ) {
        val tabWidth = maxWidth / Tab.entries.size
        val indicatorX by animateDpAsState(
            targetValue = tabWidth * selected,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "indicator"
        )
        // Indicador de la pestaña activa
        Box(
            Modifier
                .offset(x = indicatorX)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(Color.Black.copy(alpha = 0.09f))
                .border(1.dp, Color.Black.copy(alpha = 0.06f), shape)
        )
        Row(Modifier.fillMaxSize()) {
            Tab.entries.forEach { t ->
                TabItem(
                    tab = t,
                    selected = selected == t.ordinal,
                    onClick = { onSelect(t.ordinal) },
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, label = "press")
    val tint by animateColorAsState(
        if (selected) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.65f),
        label = "tint"
    )
    Column(
        modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .scale(scale),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint
        )
    }
}
