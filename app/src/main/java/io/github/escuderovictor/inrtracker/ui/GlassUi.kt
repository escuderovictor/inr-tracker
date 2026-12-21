package io.github.escuderovictor.inrtracker.ui

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Capa con lo que se dibuja detrás de la barra flotante (las pantallas). La raíz de la app la
 * graba en cada fotograma y las superficies de cristal la vuelven a pintar desenfocada.
 */
val LocalBackdrop = staticCompositionLocalOf<GraphicsLayer?> { null }

/** Hueco que las pantallas dejan al final de sus listas para que la barra flotante no tape nada. */
val LocalBottomBarSpace = staticCompositionLocalOf { 0.dp }

/** El desenfoque de fondo solo existe desde Android 12; antes se usa un blanco casi opaco. */
private val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Superficie de "cristal esmerilado": el contenido de detrás se ve desenfocado a través de un
 * velo blanco translúcido, con un brillo fino en el borde y una sombra suave.
 */
fun Modifier.glassSurface(shape: Shape, blur: Dp = 22.dp): Modifier = composed {
    val backdrop = LocalBackdrop.current
    val glass = blurSupported && backdrop != null
    var origin by remember { mutableStateOf(Offset.Zero) }
    // Escala real en pantalla (la barra se encoge al bajar), para desenfocar justo lo que tiene debajo
    var scale by remember { mutableStateOf(Offset(1f, 1f)) }
    this
        // Sombra marcada para que el dock "flote" claramente sobre la lista
        .shadow(elevation = 20.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.32f), spotColor = Color.Black.copy(alpha = 0.40f))
        .onGloballyPositioned {
            origin = it.positionInRoot()
            val w = it.size.width.toFloat()
            val h = it.size.height.toFloat()
            if (w > 0f && h > 0f) {
                val far = it.localToRoot(Offset(w, h))
                scale = Offset((far.x - origin.x) / w, (far.y - origin.y) / h)
            }
        }
        .clip(shape)
        .drawWithCache {
            val layer = if (glass) obtainGraphicsLayer() else null
            val radius = blur.toPx()
            val veil = Brush.verticalGradient(
                // Velo bastante opaco: con temas del sistema tipo "cristal" (p. ej. HyperOS) la barra
                // debe seguir leyéndose bien sobre cualquier fondo; el desenfoque solo se intuye
                if (glass) listOf(Color(0xF0FFFFFF), Color(0xE8F1EFE9))
                else listOf(Color.White.copy(alpha = 0.96f), Color(0xF2F4F2EC))
            )
            onDrawBehind {
                if (layer != null && backdrop != null) {
                    // Copia desenfocada del trozo de pantalla que queda justo debajo
                    layer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                    layer.record {
                        withTransform({
                            scale(1f / scale.x, 1f / scale.y, pivot = Offset.Zero)
                            translate(-origin.x, -origin.y)
                        }) { drawLayer(backdrop) }
                    }
                    drawLayer(layer)
                }
                drawRect(veil)
            }
        }
        // Contorno gris bien visible para que se distinga también sobre fondos y tarjetas blancas
        .border(
            width = 1.5.dp,
            brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.28f))),
            shape = shape
        )
}

/** Si la pantalla activa no está arriba del todo: la barra de pestañas se encoge un poco. */
class BottomBarState {
    var compact by mutableStateOf(false)
}

val LocalBottomBarState = staticCompositionLocalOf { BottomBarState() }

/** Cada pantalla avisa de si se ha bajado por su contenido (o si está arriba del todo). */
@Composable
fun ReportScrolledAway(scrolled: Boolean) {
    val state = LocalBottomBarState.current
    LaunchedEffect(scrolled) { state.compact = scrolled }
}
