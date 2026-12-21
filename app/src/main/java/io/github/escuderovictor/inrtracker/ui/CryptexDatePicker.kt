package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs

private val MONTH_NAMES = listOf(
    "Ene", "Feb", "Mar", "Abr", "May", "Jun",
    "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
)

/**
 * Selector de fecha tipo "cryptex": tres ruedas (día, mes, año).
 * Es un componente sin estado propio: muestra [selectedDate] y avisa de los cambios con [onDateChanged].
 * Los años van de [minYear] al año actual.
 */
@Composable
fun CryptexDatePicker(
    selectedDate: LocalDate,
    onDateChanged: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    minYear: Int = 2000,
    maxYear: Int = LocalDate.now().year,
    /** Fecha máxima seleccionable (p. ej. hoy, para no permitir fechas futuras). Null = sin límite. */
    maxDate: LocalDate? = null
) {
    val year = selectedDate.year
    val month = selectedDate.monthValue // 1-12
    val day = selectedDate.dayOfMonth

    // Límite efectivo: si la fecha ya guardada fuera posterior (dato antiguo), se respeta para poder mostrarla
    val limit = maxDate?.let { if (selectedDate.isAfter(it)) selectedDate else it }

    // Incluye siempre el año seleccionado aunque quede fuera del rango (p. ej. al editar un registro antiguo)
    val firstYear = minOf(minYear, year)
    val lastYear = limit?.year ?: maxOf(maxYear, year)
    val years = remember(firstYear, lastYear) { (firstYear..lastYear).toList() }
    val yearLabels = remember(years) { years.map { it.toString() } }

    // Construye una fecha válida ajustando el día al último del mes (p. ej. 31 → 28 feb)
    // y sin pasar del límite (p. ej. hoy)
    fun dateOf(y: Int, m: Int, d: Int): LocalDate {
        val maxDays = YearMonth.of(y, m).lengthOfMonth()
        val date = LocalDate.of(y, m, d.coerceIn(1, maxDays))
        return if (limit != null && date.isAfter(limit)) limit else date
    }

    // En el año/mes del límite solo se ofrecen los meses/días que no lo superan
    val monthLabels = if (limit != null && year == limit.year) MONTH_NAMES.take(limit.monthValue) else MONTH_NAMES
    val maxDays = if (limit != null && year == limit.year && month == limit.monthValue) limit.dayOfMonth
    else YearMonth.of(year, month).lengthOfMonth()
    val dayLabels = remember(maxDays) { (1..maxDays).map { String.format(Locale.ROOT, "%02d", it) } }

    // Mismo lenguaje visual que los campos del formulario: fondo, borde fino neutro y esquinas de 14 dp
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val separatorColor = colors.onSurfaceVariant.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Banda de selección central, discreta
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primary.copy(alpha = 0.12f))
        )
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Day Wheel
            CryptexWheel(
                items = dayLabels,
                selectedIndex = day - 1,
                onItemSelected = { onDateChanged(dateOf(year, month, it + 1)) },
                modifier = Modifier.weight(1f)
            )

            Text("•", color = separatorColor, fontSize = 16.sp)

            // Month Wheel
            CryptexWheel(
                items = monthLabels,
                selectedIndex = month - 1,
                onItemSelected = { onDateChanged(dateOf(year, it + 1, day)) },
                modifier = Modifier.weight(1.2f)
            )

            Text("•", color = separatorColor, fontSize = 16.sp)

            // Year Wheel
            CryptexWheel(
                items = yearLabels,
                selectedIndex = years.indexOf(year),
                onItemSelected = { onDateChanged(dateOf(years[it], month, day)) },
                modifier = Modifier.weight(1.2f)
            )
        }

        // Difuminado superior e inferior por encima de las ruedas para dar profundidad (no captura toques)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.surfaceContainerLow,
                        0.3f to Color.Transparent,
                        0.7f to Color.Transparent,
                        1f to colors.surfaceContainerLow
                    )
                )
        )
    }
}

/** Índice del elemento cuyo centro está más cerca del centro de la rueda. */
private fun LazyListState.centeredIndex(): Int? {
    val info = layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs((it.offset + it.size / 2) - center) }?.index
}

@Composable
private fun CryptexWheel(
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeight = 40.dp
    val visibleItems = 3
    // El padding vertical de un elemento ya deja el elemento [selectedIndex] en el centro
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnItemSelected by rememberUpdatedState(onItemSelected)
    val itemCount by rememberUpdatedState(items.size)

    // Si la selección cambia desde fuera (p. ej. el día se ajusta al cambiar de mes), recoloca la rueda.
    // También se revisa al terminar un giro, por si la fecha se ajustó mientras giraba (31 → 30).
    val scrolling = listState.isScrollInProgress
    LaunchedEffect(selectedIndex, items.size, scrolling) {
        if (scrolling) return@LaunchedEffect
        delay(60) // deja llegar el último valor notificado antes de comparar
        if (!listState.isScrollInProgress && listState.centeredIndex() != currentSelected) {
            listState.scrollToItem(currentSelected)
        }
    }

    // ¿Ha girado el usuario la rueda con el dedo? Los desplazamientos que no vienen de un gesto
    // (recolocaciones, cambios de tamaño al abrir el teclado…) nunca deben cambiar la fecha.
    var touchedByUser by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect {
            when (it) {
                is DragInteraction.Start -> { touchedByUser = true; dragging = true }
                is DragInteraction.Stop, is DragInteraction.Cancel -> dragging = false
            }
        }
    }

    // Elemento centrado en este momento: el resaltado lo sigue en vivo mientras gira la rueda
    val liveIndex by remember { derivedStateOf { listState.centeredIndex() ?: currentSelected } }

    // Notifica la selección EN VIVO: en cuanto un elemento nuevo queda bajo la banda central mientras
    // el usuario gira la rueda (arrastre o inercia), sin esperar a que se detenga. Así la fecha está
    // siempre al día aunque se pulse "Guardar" con la rueda aún girando.
    LaunchedEffect(listState) {
        snapshotFlow { listState.centeredIndex() to listState.isScrollInProgress }
            .collect { (idx, scrollingNow) ->
                if (!touchedByUser || idx == null) return@collect
                if (idx in 0 until itemCount && idx != currentSelected) currentOnItemSelected(idx)
                // Gesto terminado (dedo levantado y rueda parada): los desplazamientos siguientes que
                // no vengan de un gesto (recolocaciones, teclado…) ya no cambian la fecha
                if (!scrollingNow && !dragging) touchedByUser = false
            }
    }

    Box(
        modifier = modifier
            .height(itemHeight * visibleItems)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = itemHeight)
        ) {
            items(items.size) { index ->
                val isSelected = index == liveIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = items[index],
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = if (isSelected) 18.sp else 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
