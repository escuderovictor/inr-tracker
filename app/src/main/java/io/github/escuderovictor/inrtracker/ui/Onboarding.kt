package io.github.escuderovictor.inrtracker.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.escuderovictor.inrtracker.R
import io.github.escuderovictor.inrtracker.food.Influence
import kotlinx.coroutines.launch

/** Si la guía de bienvenida ya se ha visto (se guarda en el móvil). */
object Tutorial {
    private const val KEY = "tutorial_seen"
    private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun seen(context: Context) = prefs(context).getBoolean(KEY, false)
    fun markSeen(context: Context) = prefs(context).edit().putBoolean(KEY, true).apply()
}

/** Una página de la guía: dibujo arriba, título y explicación corta. */
private class TutorialPage(
    val title: String,
    val text: String,
    val icon: ImageVector? = null,
    val tint: Color = Color.Unspecified,
    val extra: (@Composable () -> Unit)? = null
)

/** Leyenda de colores de influencia, con palabras (no solo color). */
@Composable
private fun InfluenceLegend() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            Influence.LOW to "Verde: influye poco",
            Influence.MEDIUM to "Amarillo: puede influir algo",
            Influence.HIGH to "Rojo: puede influir mucho"
        ).forEach { (lvl, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(InfluenceColors.of(lvl)))
                Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/**
 * Guía de bienvenida a pantalla completa. Sale sola la primera vez que se abre la app y se puede
 * volver a ver con el botón de ayuda (?) de la pestaña INR. Se pasa de página deslizando o con
 * el botón grande de abajo; «Saltar» o «Atrás» del móvil la cierran.
 */
@Composable
fun TutorialDialog(showWelcome: Boolean = true, onFinish: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val allPages = remember {
        listOf(
            TutorialPage(
                "Bienvenido a INR Tracker",
                "Apunta tus controles de INR y lo que comes, de forma sencilla. Te enseñamos lo básico en unos pocos pasos."
            ),
            TutorialPage(
                "Añade tu INR",
                "Después de cada control, pulsa «Añadir INR» y escribe el valor y tu dosis semanal. " +
                    "Verás si está en rango y cómo evoluciona en la gráfica.",
                Icons.Default.Add, LogoRed
            ),
            TutorialPage(
                "No olvides tu próximo control",
                "Arriba del todo apunta la fecha de tu próximo control y pulsa «Avísame»: el móvil te lo recordará.",
                Icons.Default.NotificationsActive, InfluenceColors.Medium
            ),
            TutorialPage(
                "Anota lo que comes",
                "En la pestaña «Comidas» pulsa «Dictar comida» y di lo que has comido, por ejemplo: " +
                    "«un plato de lentejas y una ensalada». La app reconoce los alimentos y la cantidad.",
                Icons.Default.Mic, InfluenceColors.Low
            ),
            TutorialPage(
                "Qué significan los colores",
                "Cada alimento lleva un color según cuánto puede influir en tu INR. Tócalo para ver por qué. " +
                    "Lo importante es comer de forma regular, sin cambios bruscos.",
                extra = { InfluenceLegend() }
            ),
            TutorialPage(
                "Tus datos son tuyos",
                "Todo se guarda solo en este móvil, sin internet. En «Datos» puedes hacer una copia para no perderla. " +
                    "Para volver a ver esta guía, pulsa el botón ? arriba a la derecha.",
                Icons.Default.Lock, colors.onSurface
            )
        )
    }
    // Desde el botón de ayuda no hace falta la bienvenida: se empieza directamente en «Añade tu INR»
    val pages = remember(showWelcome) { if (showWelcome) allPages else allPages.drop(1) }
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex

    BackHandler { onFinish() }

    // Pantalla completa por encima de la app (no es un diálogo: así respeta las barras del sistema)
    run {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                // Arriba: volver atrás (desde la 2.ª página) y «Saltar»
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (pager.currentPage > 0) {
                        IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Página anterior", tint = colors.onSurface)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!last) TextButton(onClick = onFinish) {
                        Text("Saltar", style = type.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                    }
                }

                HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { i ->
                    val page = pages[i]
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Dibujo: el logo en la bienvenida, un icono grande en las demás
                        Box(
                            Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .background(
                                    if (page.icon == null) colors.surfaceContainer
                                    else page.tint.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                page.icon != null -> Icon(page.icon, contentDescription = null, tint = page.tint, modifier = Modifier.size(64.dp))
                                page.extra == null -> Icon(
                                    painterResource(R.drawable.ic_logo), contentDescription = null,
                                    tint = Color.Unspecified, modifier = Modifier.size(72.dp)
                                )
                                else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(Influence.LOW, Influence.MEDIUM, Influence.HIGH).forEach {
                                        Box(Modifier.size(24.dp).clip(CircleShape).background(InfluenceColors.of(it)))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(32.dp))
                        Text(
                            page.title,
                            style = type.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            page.text,
                            style = type.bodyLarge,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        page.extra?.let {
                            Spacer(Modifier.height(24.dp))
                            it()
                        }
                    }
                }

                // Puntos de progreso
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                        .semantics { contentDescription = "Paso ${pager.currentPage + 1} de ${pages.size}" },
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(pages.size) { i ->
                        val active = i == pager.currentPage
                        val width by animateDpAsState(if (active) 24.dp else 8.dp, label = "dot")
                        val color by animateColorAsState(if (active) colors.primary else colors.outlineVariant, label = "dotColor")
                        Box(
                            Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                // Botón grande: siguiente / empezar
                Button(
                    onClick = {
                        if (last) onFinish()
                        else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text(if (last) "Empezar" else "Siguiente", style = type.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Botón de ayuda (?) para la barra superior: vuelve a abrir la guía. */
@Composable
fun HelpButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = "Ayuda: ver la guía de la app",
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}
