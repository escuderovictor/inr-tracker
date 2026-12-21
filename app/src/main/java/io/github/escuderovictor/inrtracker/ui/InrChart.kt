package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import io.github.escuderovictor.inrtracker.data.InrRecord
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/** Año desde el que se muestra el historial por defecto: siempre el actual (aunque aún no tenga mediciones). */
@Suppress("UNUSED_PARAMETER")
internal fun defaultHistoryYear(dates: List<LocalDate>, today: LocalDate = LocalDate.now()): Int = today.year

/**
 * Año que carga "Ver más": el inmediatamente anterior, tenga o no mediciones (así se pueden ver
 * los años vacíos), mientras quede alguna medición más antigua; si no queda ninguna, null.
 */
internal fun previousYearWithData(dates: List<LocalDate>, fromYear: Int): Int? =
    if (dates.any { it.year < fromYear }) fromYear - 1 else null

/** Periodo del historial: del 1 de enero de [fromYear] hasta hoy (o la última medición, si fuera posterior). */
internal fun historyWindow(dates: List<LocalDate>, fromYear: Int, today: LocalDate = LocalDate.now()): ClosedRange<LocalDate> =
    LocalDate.of(fromYear, 1, 1)..maxOf(today, dates.maxOrNull() ?: today)

private val MONTHS_ES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")


/** Un punto de la gráfica ya colocado en píxeles. */
private class ChartPoint(val record: InrRecord, val offset: Offset)

/** Todo lo que hace falta para dibujar: área del gráfico, puntos y marcas de los ejes. */
private class ChartGeometry(
    val plot: Rect,
    val points: List<ChartPoint>,
    val yTicks: List<Pair<Float, String>>,   // posición y, etiqueta
    val xTicks: List<Pair<Float, String>>,   // posición x, etiqueta
    val bandTop: Float,
    val bandBottom: Float
)

/**
 * Calcula la geometría con el eje X proporcional al tiempo real (días), de modo que
 * la separación entre puntos refleja el tiempo transcurrido entre mediciones.
 */
private fun buildGeometry(
    data: List<Pair<InrRecord, LocalDate>>,
    start: LocalDate,
    end: LocalDate,
    target: TargetRange,
    size: IntSize,
    density: Density
): ChartGeometry = with(density) {
    val plot = Rect(
        left = 30.dp.toPx(),
        top = 14.dp.toPx(),
        right = size.width - 8.dp.toPx(),
        bottom = size.height - 24.dp.toPx()
    )
    val inner = 10.dp.toPx() // margen para que los puntos de los extremos no queden cortados

    // Eje Y: siempre incluye el rango objetivo, en números enteros
    val values = data.map { it.first.value }
    val lo = max(0.0, floor((values.minOrNull() ?: target.min).coerceAtMost(target.min) - 0.3))
    val hi = ceil((values.maxOrNull() ?: target.max).coerceAtLeast(target.max) + 0.3)
    val step = if (hi - lo > 6) 2 else 1
    fun y(v: Double) = plot.bottom - ((v - lo) / (hi - lo)).toFloat() * plot.height
    val yTicks = generateSequence(lo) { it + step }.takeWhile { it <= hi + 1e-9 }
        .map { y(it) to it.toInt().toString() }.toList()

    // Eje X: días reales
    val startDay = start.toEpochDay()
    val endDay = end.toEpochDay()
    val spanDays = (endDay - startDay).coerceAtLeast(1)
    fun x(d: LocalDate): Float =
        if (endDay == startDay) plot.center.x
        else plot.left + inner + ((d.toEpochDay() - startDay).toFloat() / spanDays) * (plot.width - 2 * inner)

    // Marcas del eje X según la duración: semanas, meses o años (como mucho ~6 etiquetas)
    val candidates: List<Pair<LocalDate, String>> = when {
        spanDays <= 45 -> generateSequence(start.with(DayOfWeek.MONDAY).let { if (it < start) it.plusWeeks(1) else it }) { it.plusWeeks(1) }
            .takeWhile { it <= end }.map { it to "${it.dayOfMonth} ${MONTHS_ES[it.monthValue - 1]}" }.toList()
        spanDays <= 550 -> generateSequence(start.withDayOfMonth(1).plusMonths(1)) { it.plusMonths(1) }
            .takeWhile { it <= end }
            .map { it to if (it.monthValue == 1) it.year.toString() else MONTHS_ES[it.monthValue - 1] }.toList()
        // Varios años: cada año se rotula en el centro de su tramo visible (así sale también el primero)
        else -> (start.year..end.year).map { y ->
            val from = maxOf(start, LocalDate.of(y, 1, 1))
            val to = minOf(end, LocalDate.of(y, 12, 31))
            LocalDate.ofEpochDay((from.toEpochDay() + to.toEpochDay()) / 2) to y.toString()
        }
    }
    val every = max(1, ceil(candidates.size / 6.0).toInt())
    val xTicks = candidates.filterIndexed { i, _ -> i % every == 0 }.map { (d, label) -> x(d) to label }

    ChartGeometry(
        plot = plot,
        points = data.map { (r, d) -> ChartPoint(r, Offset(x(d), y(r.value))) },
        yTicks = yTicks,
        xTicks = xTicks,
        bandTop = y(target.max),
        bandBottom = y(target.min)
    )
}

/**
 * Píldora con el periodo del historial (p. ej. "2026" o "2022 – 2026"): al tocarla se eligen
 * otras fechas; si el rango es a medida, una ✕ lo quita y vuelve al año en curso.
 */
@Composable
fun PeriodPill(
    periodLabel: String,
    customActive: Boolean,
    onPickCustom: () -> Unit,
    onClearCustom: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val typo = MaterialTheme.typography
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainerHigh)
            .clickable(onClickLabel = "Elegir fechas") { onPickCustom() }
            .padding(start = 10.dp, end = if (customActive) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Icon(Icons.Default.DateRange, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(periodLabel, style = typo.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        if (customActive) {
            Box(
                Modifier
                    .padding(start = 4.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClickLabel = "Quitar rango de fechas") { onClearCustom() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Quitar rango", tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/**
 * Gráfica de evolución del INR en una línea de tiempo:
 *  - eje X proporcional a las fechas reales, con meses/días/años según el periodo;
 *  - banda verde del rango objetivo y líneas guía en los valores enteros;
 *  - puntos verdes (en rango) o rojos (fuera), y el último valor rotulado;
 *  - tocar o deslizar muestra una guía vertical y una ficha con la medición más cercana;
 *  - selector de periodo y resumen de cuántas mediciones estaban en rango.
 */
@Composable
fun InrChart(
    records: List<InrRecord>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    /** Fechas que abarca la gráfica (las mismas que la lista del historial). */
    window: ClosedRange<LocalDate>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val typo = MaterialTheme.typography
    val density = LocalDensity.current
    val target = LocalTarget.current
    val textMeasurer = rememberTextMeasurer()

    // Mismo día: se ordenan por orden de alta (id), igual que en la tarjeta de resumen
    val dated = remember(records) { records.sortedWith(RecordChronology).map { it to it.dateTime.toLocalDate() } }
    val start = window.start
    val end = window.endInclusive
    val visible = remember(dated, start, end) { dated.filter { it.second in start..end } }

    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    val geometry = remember(visible, start, end, target, chartSize, density) {
        if (chartSize.width == 0 || visible.isEmpty()) null else buildGeometry(visible, start, end, target, chartSize, density)
    }

    // Medición seleccionada (la guarda la pantalla para poder quitarla al tocar fuera); se limpia si deja de estar visible
    LaunchedEffect(visible) { if (selectedId != null && visible.none { it.first.id == selectedId }) onSelect(null) }
    val selected = geometry?.points?.firstOrNull { it.record.id == selectedId }

    // Punto más cercano al dedo (en horizontal y vertical, para distinguir mediciones del mismo día)
    fun nearestTo(pos: Offset): ChartPoint? = geometry?.points?.minByOrNull {
        val dx = it.offset.x - pos.x
        val dy = (it.offset.y - pos.y) * 0.5f // el eje horizontal pesa más: se apunta a una fecha
        dx * dx + dy * dy
    }

    // Al tocar, solo cuenta si se acierta en una bolita (área de toque generosa de 24 dp de radio)
    val hitRadiusPx = with(density) { 24.dp.toPx() }
    fun pointAt(pos: Offset): ChartPoint? = geometry?.points
        ?.minByOrNull { (it.offset - pos).getDistance() }
        ?.takeIf { (it.offset - pos).getDistance() <= hitRadiusPx }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Cabecera: título + leyenda de la banda objetivo
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Evolución", style = typo.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier
                        .size(width = 14.dp, height = 8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(InrColors.InRange.copy(alpha = 0.35f))
                )
                // El valor del objetivo ya se ve en la tarjeta "Último INR": aquí solo la leyenda
                Text("Objetivo", style = typo.labelSmall, color = colors.onSurfaceVariant)
            }
        }

        // Gráfica
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .onSizeChanged { chartSize = it }
                .pointerInput(geometry) {
                    // Tocar una bolita la muestra; tocar cualquier otra zona de la gráfica la quita
                    detectTapGestures { pos -> onSelect(pointAt(pos)?.record?.id) }
                }
                .pointerInput(geometry) {
                    // Deslizar el dedo recorre las mediciones
                    detectHorizontalDragGestures(
                        onDragStart = { pos -> onSelect(nearestTo(pos)?.record?.id) },
                        onHorizontalDrag = { change, _ -> onSelect(nearestTo(change.position)?.record?.id) }
                    )
                }
        ) {
            if (geometry == null) {
                Text(
                    if (records.isEmpty()) "Sin mediciones" else "Sin mediciones en este periodo",
                    style = typo.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val gridColor = colors.outlineVariant.copy(alpha = 0.6f)
                val axisText = typo.labelSmall.copy(color = colors.onSurfaceVariant.copy(alpha = 0.8f))
                val lineColor = colors.onSurfaceVariant.copy(alpha = 0.7f)
                val ringColor = colors.surface
                val crossColor = colors.onSurface.copy(alpha = 0.35f)
                val selectedPoint = selected

                Spacer(
                    Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val g = geometry
                            val hair = 1.dp.toPx()
                            val gap = 6.dp.toPx()
                            val yLabels = g.yTicks.map { (y, s) -> y to textMeasurer.measure(s, axisText) }
                            val xLabels = g.xTicks.map { (x, s) -> x to textMeasurer.measure(s, axisText) }
                            val line = Path().apply {
                                g.points.forEachIndexed { i, p ->
                                    if (i == 0) moveTo(p.offset.x, p.offset.y) else lineTo(p.offset.x, p.offset.y)
                                }
                            }
                            val lineStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            val r = 4.5.dp.toPx()
                            val ring = 2.dp.toPx()

                            onDrawBehind {
                                // Banda del rango objetivo (lavado suave; la leyenda de la cabecera la explica)
                                drawRect(
                                    InrColors.InRange.copy(alpha = 0.12f),
                                    topLeft = Offset(g.plot.left, g.bandTop),
                                    size = Size(g.plot.width, g.bandBottom - g.bandTop)
                                )

                                // Líneas guía horizontales y valores del eje Y
                                yLabels.forEach { (y, t) ->
                                    drawLine(gridColor, Offset(g.plot.left, y), Offset(g.plot.right, y), hair)
                                    drawText(t, topLeft = Offset(g.plot.left - gap - t.size.width, y - t.size.height / 2f))
                                }

                                // Etiquetas del eje X (fechas)
                                xLabels.forEach { (x, t) ->
                                    val left = (x - t.size.width / 2f).coerceIn(g.plot.left - 4.dp.toPx(), size.width - t.size.width)
                                    drawText(t, topLeft = Offset(left, g.plot.bottom + gap))
                                }

                                // Guía vertical de la medición seleccionada
                                selectedPoint?.let {
                                    drawLine(crossColor, Offset(it.offset.x, g.plot.top), Offset(it.offset.x, g.plot.bottom), hair)
                                }

                                // Línea de evolución
                                if (g.points.size > 1) drawPath(line, lineColor, style = lineStroke)

                                // Puntos: anillo del color de la tarjeta + relleno de estado
                                g.points.forEach { p ->
                                    val isSel = p === selectedPoint
                                    val radius = if (isSel) r * 1.5f else r
                                    drawCircle(ringColor, radius + ring, p.offset)
                                    drawCircle(target.color(p.record.value), radius, p.offset)
                                }
                            }
                        }
                )

                // Ficha de la medición seleccionada, colocada junto al punto sin salirse
                if (selectedPoint != null) {
                    Layout(
                        content = { ChartTooltip(selectedPoint.record, target) },
                        modifier = Modifier.matchParentSize()
                    ) { measurables, constraints ->
                        val p = measurables.first().measure(Constraints())
                        val margin = 12.dp.roundToPx()
                        val pt = selectedPoint.offset
                        val x = (pt.x - p.width / 2f).roundToInt().coerceIn(0, max(0, constraints.maxWidth - p.width))
                        val above = (pt.y - p.height - margin).roundToInt()
                        val y = if (above >= 0) above
                        else (pt.y + margin).roundToInt().coerceAtMost(max(0, constraints.maxHeight - p.height))
                        layout(constraints.maxWidth, constraints.maxHeight) { p.place(x, y) }
                    }
                }
            }
        }
    }
}

/** Ficha emergente: valor destacado, estado, fecha y dosis. */
@Composable
private fun ChartTooltip(r: InrRecord, target: TargetRange) {
    val colors = MaterialTheme.colorScheme
    val typo = MaterialTheme.typography
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerHighest,
        shadowElevation = 6.dp
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(fmt(r.value), style = typo.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Box(Modifier.size(8.dp).clip(CircleShape).background(target.color(r.value)))
                Text(target.label(r.value), style = typo.labelMedium, color = colors.onSurfaceVariant)
            }
            Text(r.dateTime.toLocalDate().format(dateFmt), style = typo.bodySmall, color = colors.onSurfaceVariant)
            r.dose?.let {
                Text("${fmtDose(it)} ${r.doseUnit}/sem", style = typo.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}
