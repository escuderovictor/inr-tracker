package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.material3.ScaffoldDefaults
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.escuderovictor.inrtracker.ui.Ui.heroSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.escuderovictor.inrtracker.data.FoodEntry
import io.github.escuderovictor.inrtracker.food.Food
import io.github.escuderovictor.inrtracker.food.FoodParser
import io.github.escuderovictor.inrtracker.food.ParsedFood
import io.github.escuderovictor.inrtracker.food.FoodTable
import io.github.escuderovictor.inrtracker.food.Factor
import io.github.escuderovictor.inrtracker.food.Influence
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(20.dp)
private val InputShape = RoundedCornerShape(14.dp)
private val esLocale = Locale("es", "ES")
private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", esLocale)
private val DAY_LETTERS = listOf("L", "M", "X", "J", "V", "S", "D")

private fun fmtGrams(g: Double): String =
    if (g >= 1000) String.format(esLocale, "%.1f kg", g / 1000) else String.format(esLocale, "%.0f g", g)

/** Unidades de bebida estándar: "3 UBE", "1,5 UBE". */
private fun fmtUbe(v: Double): String {
    val r = Math.round(v * 10) / 10.0  // evita "5,0" por errores mínimos de redondeo
    return if (r == Math.floor(r)) "${r.toInt()} UBE" else String.format(esLocale, "%.1f UBE", r)
}

private fun LocalDate.startMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun Influence.title() = label.replaceFirstChar { it.uppercase() }

/** Alimento de la tabla que corresponde a una entrada del diario. */
private fun FoodEntry.food(): Food? = FoodTable.byName(foodName)

/** Influencia orientativa de una entrada del diario (si el alimento ya no está en la tabla, por su vitamina K). */
private fun FoodEntry.influence(): Influence =
    food()?.influenceFor(grams) ?: Influence.fromVitK(if (grams > 0) vitaminK / grams * 100 else 0.0)

private fun FoodEntry.ube(): Double = food()?.ubeIn(grams) ?: 0.0

/** Cantidad y motivo, p. ej. "150 g · vitamina K", "3 UBE · alcohol", "180 g". */
private fun describe(food: Food?, grams: Double, quantityLabel: String? = null): String {
    val amount = when {
        food?.factor == Factor.ALCOHOL -> fmtUbe(food.ubeIn(grams))
        quantityLabel != null -> "$quantityLabel · ${fmtGrams(grams)}"
        else -> fmtGrams(grams)
    }
    return if (food != null && food.relevant) "$amount · ${food.factor.label}" else amount
}

/** Resumen de un día: la mayor influencia (el alcohol suma entre bebidas) y cuántos alimentos de cada nivel. */
private class DaySummary(val influence: Influence?, val counts: Map<Influence, Int>, val ube: Double)

private fun summarize(entries: List<FoodEntry>): DaySummary {
    if (entries.isEmpty()) return DaySummary(null, emptyMap(), 0.0)
    val ube = entries.sumOf { it.ube() }
    val influence = maxOf(
        entries.maxOf { it.influence() },
        if (ube >= Influence.ALCOHOL_HIGH_UBE - 1e-9) Influence.HIGH else Influence.LOW
    )
    return DaySummary(influence, entries.groupingBy { it.influence() }.eachCount(), ube)
}

/** Punto de color del nivel de influencia (el texto del nivel va siempre al lado). */
@Composable
private fun LevelDot(level: Influence, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 10.dp) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(InfluenceColors.of(level))
    )
}

private fun dayLabel(d: LocalDate, today: LocalDate): String = when (d) {
    today -> "Hoy"
    today.minusDays(1) -> "Ayer"
    else -> d.format(dayHeaderFmt).replaceFirstChar { it.uppercase() }
}

/** El nivel dicho en lenguaje llano, sin tecnicismos. */
private fun Influence.plain(): String = when (this) {
    Influence.HIGH -> "puede influir mucho"
    Influence.MEDIUM -> "puede influir algo"
    Influence.LOW -> "influye poco"
}

/** «espinacas», «espinacas y acelgas», «espinacas, acelgas y brócoli». */
private fun joinNames(names: List<String>): String {
    val n = names.map { it.replaceFirstChar { c -> c.lowercase() } }
    return if (n.size <= 1) n.joinToString() else n.dropLast(1).joinToString(", ") + " y " + n.last()
}

/**
 * Lo que se ha tomado un día, en una frase sencilla. Solo describe lo anotado: no predice el INR.
 * Ej.: «Has tomado 2 alimentos que pueden influir mucho en tu INR: espinacas y acelgas.»
 */
private fun daySentence(list: List<FoodEntry>?, isToday: Boolean): String {
    if (list.isNullOrEmpty()) return if (isToday) "Aún no has anotado nada hoy." else "No anotaste nada este día."
    val start = if (isToday) "Hoy has tomado" else "Tomaste"
    fun phrase(level: Influence, how: String): String? {
        val names = list.filter { it.influence() == level }.map { it.foodName }.distinct()
        if (names.isEmpty()) return null
        val what = if (names.size == 1) "1 alimento que puede" else "${names.size} alimentos que pueden"
        // Hoy los alimentos ya se ven en la lista de debajo: solo se dice cuántos
        return if (isToday) "$start $what influir $how en tu INR."
        else "$start $what influir $how en tu INR: ${joinNames(names)}."
    }
    val ube = list.sumOf { it.ube() }
    val alcohol = if (ube > 0) " Alcohol: ${fmtUbe(ube)}." else ""
    val main = phrase(Influence.HIGH, "mucho") ?: phrase(Influence.MEDIUM, "algo")
        ?: if (ube >= Influence.ALCOHOL_HIGH_UBE - 1e-9) "$start bastante alcohol, que puede influir mucho en tu INR."
        else "Lo que ${if (isToday) "has anotado hoy" else "anotaste"} influye poco en el INR."
    return main + alcohol
}

/** Por qué un alimento puede influir en el INR, explicado con sencillez. */
private fun whyText(entry: FoodEntry): String {
    val food = entry.food()
    val vitK = Math.round(entry.vitaminK)
    return when {
        food == null ->
            "Se valora por su vitamina K (unos $vitK µg en esta cantidad). La vitamina K puede bajar el INR."
        food.factor == Factor.ALCOHOL ->
            "Es una bebida con alcohol (${fmtUbe(entry.ube())}). El alcohol puede alterar el INR, sobre todo " +
                "si se toma en cantidad o de forma irregular."
        food.factor == Factor.INTERACTION ->
            "Tiene una interacción descrita con los anticoagulantes: puede alterar el INR. " +
                "Consulta a tu médico antes de tomarlo o dejarlo."
        entry.influence() == Influence.LOW ->
            "Tiene poca vitamina K (unos $vitK µg en esta cantidad), así que influye poco en el INR."
        else ->
            "Contiene vitamina K (unos $vitK µg en esta cantidad). La vitamina K puede bajar el INR; " +
                "lo importante es tomarla de forma regular, sin cambios bruscos."
    }
}

/** Ficha de un alimento del diario: qué es, cuánto, por qué puede influir y un botón claro para borrarlo. */
@Composable
private fun FoodDetailDialog(entry: FoodEntry, today: LocalDate, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val level = entry.influence()
    val day = java.time.Instant.ofEpochMilli(entry.dateTime).atZone(ZoneId.systemDefault()).toLocalDate()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.foodName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "${dayLabel(day, today)} · ${describe(entry.food(), entry.grams)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                // Nivel en color y en palabras
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(InfluenceColors.of(level).copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LevelDot(level, size = 16.dp)
                    Text(
                        "Influencia ${level.label}: ${level.plain()} en el INR",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                }
                Text(whyText(entry), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                if (entry.sourceText.isNotBlank()) {
                    Text("Anotado como: «${entry.sourceText}»", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(14.dp), modifier = Modifier.heightIn(min = 52.dp)) {
                Text("Cerrar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                modifier = Modifier.heightIn(min = 52.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Borrar", fontWeight = FontWeight.SemiBold)
            }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp)
    )
}

/** Pantalla del diario de comidas y la vitamina K diaria. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodScreen(modifier: Modifier = Modifier, vm: FoodViewModel = viewModel()) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    var showDictation by remember { mutableStateOf(false) }

    // Lista y botón flotante: el botón se encoge a solo icono en cuanto se baja por la lista
    val listState = rememberLazyListState()
    // Fuera de lo alto de la lista, la barra de pestañas se encoge un poco
    ReportScrolledAway(listState.canScrollBackward)
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    // Comidas agrupadas por día (más reciente primero) y totales de vitamina K
    val byDay = remember(entries) {
        entries.groupBy { it.dateTime.toLocalDate() }.toSortedMap(compareByDescending { it })
    }
    val summaries = remember(byDay) { byDay.mapValues { (_, list) -> summarize(list) } }

    // Filtros (guardados en el móvil): nivel de influencia (null = todos) y "desde el último INR".
    // Se filtra por el nivel que muestra cada alimento.
    val filter by vm.levelFilter.collectAsStateWithLifecycle()
    val sinceLastInr by vm.sinceLastInr.collectAsStateWithLifecycle()
    val lastInrDate by vm.lastInrDate.collectAsStateWithLifecycle()
    val shownByDay = remember(byDay, filter, sinceLastInr, lastInrDate) {
        val from = if (sinceLastInr) lastInrDate?.toLocalDate() else null
        byDay
            .filterKeys { day -> from == null || !day.isBefore(from) }
            .mapValues { (_, list) -> if (filter == null) list else list.filter { it.influence() == filter } }
            .filterValues { it.isNotEmpty() }
    }
    val shownEntries = remember(shownByDay) { shownByDay.values.flatten() }

    // Modo selección: se activa manteniendo pulsado un alimento (igual que en la pestaña INR)
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val selectionMode = selectedIds.isNotEmpty()
    var confirmDeleteAll by remember { mutableStateOf(false) }
    // Ficha del alimento tocado y, si se pide desde ella, el alimento a borrar (con confirmación)
    var detail by remember { mutableStateOf<FoodEntry?>(null) }
    var deleteOne by remember { mutableStateOf<FoodEntry?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Si un alimento desaparece, sale también de la selección
    LaunchedEffect(entries) {
        val existing = entries.map { it.id }.toSet()
        if (!existing.containsAll(selectedIds)) selectedIds = selectedIds intersect existing
    }
    // "Atrás" sale del modo selección en lugar de cerrar la app
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    fun toggle(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun deleteSelected() {
        val toDelete = entries.filter { it.id in selectedIds }
        vm.deleteMany(toDelete)
        selectedIds = emptySet()
        scope.launch {
            snackbarHostState.showSnackbar("Borrados ${toDelete.size} ${if (toDelete.size == 1) "alimento" else "alimentos"}")
        }
    }

    // «✕ · Borrar N» en el sitio de la barra de pestañas mientras hay algo seleccionado.
    // Borrar todo pide confirmación; una selección parcial se borra directamente
    PublishSelectionBar(
        active = selectionMode,
        count = selectedIds.size,
        onCancel = { selectedIds = emptySet() },
        onDelete = { confirmDeleteAll = true }   // todo borrado pide confirmación antes
    )

    Scaffold(
        modifier = modifier,
        // La lista pasa por debajo de la barra translúcida; el botón de dictar queda por encima
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.add(WindowInsets(bottom = LocalBottomBarSpace.current)),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = LogoRed, modifier = Modifier.size(22.dp))
                        Text("Comidas", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    // Barra plana: mismo color que el fondo
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            // En modo selección no hay botón flotante: «✕ · Borrar» sustituye a la barra de pestañas
            // Se queda solo en icono mientras se baja por la lista, para no tapar contenido
            if (!selectionMode) ExtendedFloatingActionButton(
                onClick = { showDictation = true },
                expanded = fabExpanded,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Default.Mic, contentDescription = "Dictar comida") },
                text = { Text("Dictar comida", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                shape = RoundedCornerShape(18.dp)
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = padding.calculateBottomPadding() + 96.dp)
        ) {
            item(key = "summary") { InfluenceSummary(summaries, byDay, today) }

            if (byDay.isEmpty()) {
                item(key = "empty") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Mic, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text("Sin comidas registradas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Pulsa «Dictar comida» y di lo que has comido, por ejemplo: «un plato de lentejas y una ensalada».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Filtro por influencia: Baja · Media · Alta
                item(key = "filters") {
                    FoodFilters(
                        selected = filter,
                        onSelect = { lvl -> vm.setLevelFilter(if (filter == lvl) null else lvl) },
                        sinceLastInr = sinceLastInr,
                        lastInrDate = lastInrDate?.toLocalDate(),
                        onToggleSince = { vm.setSinceLastInr(!sinceLastInr) }
                    )
                }
                if (shownByDay.isEmpty()) {
                    item(key = "no-matches") {
                        val what = buildString {
                            append("No hay alimentos")
                            filter?.let { append(" de influencia ${it.label}") }
                            if (sinceLastInr && lastInrDate != null) append(" desde el último control")
                        }
                        Text(
                            "$what. Toca el filtro activo para quitarlo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 24.dp)
                        )
                    }
                }
                val firstDay = shownByDay.keys.firstOrNull()
                shownByDay.forEach { (day, list) ->
                    item(key = "day-$day") {
                        val shownIds = shownEntries.map { it.id }.toSet()
                        DaySection(
                            modifier = Modifier.animateItem(),
                            title = dayLabel(day, today),
                            summary = summaries[day] ?: summarize(list),
                            entries = list,
                            selectionMode = selectionMode,
                            selectedIds = selectedIds,
                            onToggle = ::toggle,
                            onOpen = { detail = it },
                            // En el primer día, al seleccionar, "2 de 5 seleccionados" y el círculo de
                            // seleccionar todo ocupan el sitio de la influencia (altura fija: no se mueve nada)
                            isFirst = day == firstDay,
                            selectionCounter = "${selectedIds.count { it in shownIds }} de ${shownIds.size} seleccionados",
                            allSelected = selectedIds.containsAll(shownIds),
                            onToggleAll = { selectedIds = if (selectedIds.containsAll(shownIds)) emptySet() else shownIds }
                        )
                    }
                }
            }
        }
    }

    // Confirmación de cualquier borrado: un alimento, varios o todos
    if (confirmDeleteAll && selectedIds.isNotEmpty()) {
        val toDelete = entries.filter { it.id in selectedIds }
        val n = toDelete.size
        val one = toDelete.singleOrNull()
        val all = n == entries.size && n > 1
        ConfirmDeleteDialog(
            title = when {
                all -> "¿Borrar todas las comidas?"
                one != null -> "¿Borrar este alimento?"
                else -> "¿Borrar $n alimentos?"
            },
            message = when {
                one != null -> "Se borrará «${one.foodName}» del diario y no se podrá deshacer."
                all -> "Se borrarán los $n alimentos del diario y no se podrá deshacer."
                else -> "Se borrarán los $n alimentos seleccionados y no se podrá deshacer."
            },
            confirmLabel = if (all) "Borrar todo" else "Borrar",
            onConfirm = { confirmDeleteAll = false; deleteSelected() },
            onDismiss = { confirmDeleteAll = false }
        )
    }

    detail?.let { e ->
        FoodDetailDialog(
            entry = e,
            today = today,
            onDelete = { detail = null; deleteOne = e },
            onDismiss = { detail = null }
        )
    }
    deleteOne?.let { e ->
        ConfirmDeleteDialog(
            title = "¿Borrar este alimento?",
            message = "Se borrará «${e.foodName}» del diario y no se podrá deshacer.",
            confirmLabel = "Borrar",
            onConfirm = {
                deleteOne = null
                vm.deleteMany(listOf(e))
                scope.launch { snackbarHostState.showSnackbar("Borrado «${e.foodName}»") }
            },
            onDismiss = { deleteOne = null }
        )
    }

    if (showDictation) {
        val aliases by vm.aliases.collectAsStateWithLifecycle()
        DictationDialog(
            aliases = aliases,
            onLearn = vm::learn,
            onUnknown = { vm.recordUnknown(it) },
            onDismiss = { showDictation = false },
            onSave = { items, date, text ->
                vm.add(items, date.startMillis(), text)
                showDictation = false
            }
        )
    }
}

private val dateChipFmt = DateTimeFormatter.ofPattern("d MMM", esLocale)

/**
 * Filtros del diario:
 *  - tres botones redondos con el punto de color de cada influencia (un toque filtra, otro lo quita);
 *  - "Desde el último INR": solo las comidas desde la fecha de la última medición (combinable).
 */
@Composable
private fun FoodFilters(
    selected: Influence?,
    onSelect: (Influence) -> Unit,
    sinceLastInr: Boolean,
    lastInrDate: LocalDate?,
    onToggleSince: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pill = RoundedCornerShape(percent = 50)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(Influence.LOW, Influence.MEDIUM, Influence.HIGH).forEach { lvl ->
            val isSel = selected == lvl
            Box(
                Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    // Mismo estilo de "activo" que el filtro de último control: relleno oscuro
                    .background(if (isSel) colors.primary else colors.surface)
                    .border(1.dp, if (isSel) colors.primary else colors.outlineVariant, CircleShape)
                    .semantics { contentDescription = "Influencia ${lvl.label}" + if (isSel) ", activo" else "" }
                    .clickable { onSelect(lvl) },
                contentAlignment = Alignment.Center
            ) {
                LevelDot(lvl, size = 16.dp)
            }
        }

        // Desde el último INR (desactivado si aún no hay mediciones)
        val enabled = lastInrDate != null
        val active = sinceLastInr && enabled
        Row(
            Modifier
                .weight(1f)
                .height(50.dp)
                .clip(pill)
                .background(if (active) colors.primary else colors.surface)
                .border(1.dp, if (active) colors.primary else colors.outlineVariant, pill)
                .clickable(enabled = enabled, onClick = onToggleSince)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tint = when {
                active -> colors.onPrimary
                enabled -> colors.onSurface
                else -> colors.onSurfaceVariant.copy(alpha = 0.5f)
            }
            Icon(Icons.Default.History, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (lastInrDate != null) "Último control · ${lastInrDate.format(dateChipFmt)}" else "Sin controles aún",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

/**
 * Tarjeta resumen, con la misma estructura y letra que la del último INR:
 *  - hoy, en una frase sencilla (qué se ha tomado que puede influir en el INR);
 *  - los últimos 7 días: al tocar un día se lee qué se tomó;
 *  - «Saber más»: qué significa cada nivel y un consejo general de regularidad.
 */
@Composable
private fun InfluenceSummary(days: Map<LocalDate, DaySummary>, byDay: Map<LocalDate, List<FoodEntry>>, today: LocalDate) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val todaySummary = days[today]
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    var pickedDay by remember { mutableStateOf(today) }
    var showInfo by remember { mutableStateOf(false) }

    Card(
        Modifier
            .fillMaxWidth()
            .heroSurface(),
        shape = Ui.CardShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Hoy: nivel y una frase que lo explica
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Hoy", style = type.labelMedium, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                val level = todaySummary?.influence
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (level != null) LevelDot(level, size = 14.dp)
                    Text(
                        if (level == null) "Sin anotaciones" else "Influencia ${level.label}",
                        style = type.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
                Text(
                    if (level == null) "Aún no has anotado nada hoy. Pulsa «Dictar comida» y di lo que has comido."
                    else daySentence(byDay[today], isToday = true),
                    style = type.bodyMedium,
                    color = colors.onSurface
                )
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))

            // Últimos 7 días: al tocar uno se explica debajo qué se tomó
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Últimos 7 días", style = type.labelMedium, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    week.forEach { d ->
                        val lvl = days[d]?.influence
                        val picked = d == pickedDay
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) colors.onSurface.copy(alpha = 0.07f) else Color.Transparent)
                                .clickable { pickedDay = d }
                                .semantics {
                                    contentDescription = dayLabel(d, today) + ": " +
                                        (lvl?.let { "influencia ${it.label}" } ?: "sin anotaciones")
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(lvl?.let { InfluenceColors.of(it) } ?: colors.onSurfaceVariant.copy(alpha = 0.15f))
                                    .then(if (picked) Modifier.border(2.dp, colors.onSurface, CircleShape) else Modifier)
                            )
                            Text(
                                DAY_LETTERS[d.dayOfWeek.value - 1],
                                style = type.labelLarge,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                color = colors.onSurface
                            )
                            Text("${d.dayOfMonth}", style = type.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                Text(
                    if (pickedDay != today)
                        dayLabel(pickedDay, today) + ": " +
                            daySentence(byDay[pickedDay], isToday = false).replaceFirstChar { it.lowercase() }
                    else "Toca un día para ver qué tomaste.",
                    style = type.bodySmall,
                    color = if (pickedDay != today) colors.onSurface else colors.onSurfaceVariant
                )
            }

            // Saber más: niveles, consejo de regularidad y aviso (orientativo)
            Row(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(colors.surfaceContainer)
                    .clickable(onClickLabel = "Saber más sobre la vitamina K") { showInfo = true }
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = InfluenceColors.Medium, modifier = Modifier.size(18.dp))
                Text("Saber más sobre la vitamina K", style = type.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            }
        }
    }

    if (showInfo) VitaminKInfoDialog(onDismiss = { showInfo = false })
}

/** Explicación sencilla de los niveles y consejo general de regularidad. Sin predicciones ni dosis. */
@Composable
private fun VitaminKInfoDialog(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lightbulb, contentDescription = null, tint = InfluenceColors.Medium) },
        title = { Text("Vitamina K y dieta", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Con la vitamina K lo importante es la regularidad: intenta comer de forma parecida cada semana " +
                        "y evita cambios bruscos. Coméntale a tu médico cualquier cambio de dieta.",
                    style = type.bodyMedium,
                    color = colors.onSurface
                )
                // Qué significa cada color
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Influence.HIGH, Influence.MEDIUM, Influence.LOW).forEach { lvl ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LevelDot(lvl, size = 12.dp)
                            Text(
                                "${lvl.title()}: ${lvl.plain()} en el INR",
                                style = type.bodyMedium,
                                color = colors.onSurface
                            )
                        }
                    }
                }
                Text(
                    "La influencia se calcula por la vitamina K, el alcohol y las interacciones conocidas de cada alimento. " +
                        "Es información orientativa: no predice tu INR ni sustituye a tu médico.",
                    style = type.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) { Text("Entendido", fontWeight = FontWeight.SemiBold) }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp)
    )
}
/**
 * Un día del diario: cabecera con el total y la lista de alimentos.
 * Mantener pulsado un alimento activa la selección; en modo selección, tocar marca o desmarca.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DaySection(
    modifier: Modifier = Modifier,
    title: String,
    summary: DaySummary,
    entries: List<FoodEntry>,
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
    onOpen: (FoodEntry) -> Unit = {},
    isFirst: Boolean = false,
    selectionCounter: String = "",
    allSelected: Boolean = false,
    onToggleAll: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (isFirst) 4.dp else 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                // El primer día reserva el alto del círculo de seleccionar todo
                .then(if (isFirst) Modifier.height(48.dp) else Modifier)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
            if (isFirst && selectionMode) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(selectionCounter, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(end = 4.dp))
                // Alineado con los círculos de los alimentos
                SelectAllCircle(allSelected = allSelected, onToggle = onToggleAll, modifier = Modifier.offset(x = 1.dp))
            } else summary.influence?.let { lvl ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LevelDot(lvl, size = 12.dp)
                    Text("Influencia ${lvl.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                }
            }
        }
        Card(
            Modifier
                .fillMaxWidth()
                .animateContentSize(),   // crece o encoge con suavidad al añadir o borrar alimentos
            shape = Ui.ItemShape,
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = Ui.border()
        ) {
            entries.forEachIndexed { i, e ->
                val selected = e.id in selectedIds
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) colors.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .combinedClickable(
                            // Un toque abre la ficha del alimento (por qué influye y botón de borrar)
                            onClickLabel = if (selectionMode) "Marcar" else "Ver detalles",
                            onClick = { if (selectionMode) onToggle(e.id) else onOpen(e) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggle(e.id)
                            }
                        )
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val level = e.influence()
                    LevelDot(level, Modifier.padding(end = 12.dp), size = 12.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(e.foodName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                        Text(describe(e.food(), e.grams), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Text(level.title(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface)
                    // Indica que se puede tocar para ver más
                    if (!selectionMode) Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(22.dp)
                    )
                    // En modo selección, una casilla a la derecha
                    if (selectionMode) {
                        Icon(
                            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (selected) "Seleccionado" else "No seleccionado",
                            tint = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(22.dp)
                        )
                    }
                }
                if (i < entries.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

/**
 * Diálogo de dictado: escucha, muestra el texto (editable por si el dictado se equivoca),
 * otras transcripciones posibles y el desglose de alimentos con su vitamina K antes de guardar.
 * Tocar un alimento permite ajustar la cantidad; tocar una palabra no reconocida permite
 * enseñarle a la app qué alimento es (lo recuerda para siempre).
 */
@Composable
private fun DictationDialog(
    aliases: Map<String, Food>,
    onLearn: (heard: String, food: Food) -> Unit,
    onUnknown: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onSave: (items: List<ParsedFood>, date: LocalDate, text: String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val voice = rememberVoiceInput()
    val today = remember { LocalDate.now() }
    var text by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var pickDate by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf<Int?>(null) }
    var teachWord by remember { mutableStateOf<String?>(null) }

    // El reconocedor elige, entre sus transcripciones, la que mejor se entiende; y se le orienta al vocabulario de comidas
    val latestAliases by rememberUpdatedState(aliases)
    LaunchedEffect(voice) {
        voice.vocabulary = FoodViewModel.vocabulary
        voice.chooser = { candidates -> candidates.maxBy { FoodParser.parse(it, latestAliases).score } }
    }

    // Mientras se escucha, el texto lo va escribiendo el dictado
    LaunchedEffect(voice.text) { if (voice.listening || voice.text.isNotEmpty()) text = voice.text }

    val parsed = remember(text, aliases) { FoodParser.parse(text, aliases) }
    // Cantidades corregidas a mano (por posición); se descartan si cambia lo dictado
    val overrides = remember(parsed) { mutableStateMapOf<Int, Double>() }
    val items = parsed.items.mapIndexed { i, p ->
        overrides[i]?.let { g -> p.copy(grams = g, vitaminK = g * p.food.vitK / 100.0, quantityLabel = "ajustado") } ?: p
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voice.start(text)
    }
    fun listen() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) voice.start(text) else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    // Empieza a escuchar nada más abrir
    LaunchedEffect(Unit) { listen() }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outlineVariant,
        cursorColor = colors.primary,
        focusedContainerColor = colors.surfaceContainerLow,
        unfocusedContainerColor = colors.surfaceContainerLow
    )

    Dialog(
        onDismissRequest = { voice.stop(); onUnknown(parsed.unknown); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding()
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Dictar comida", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    Text(
                        if (voice.onDevice) "Reconocimiento de voz en el móvil, sin conexión"
                        else "Di lo que has comido y la cantidad",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                // Micrófono: late con la voz mientras escucha
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val pulse by animateFloatAsState(if (voice.listening) 1f + voice.level * 0.25f else 1f, label = "pulse")
                    Box(
                        Modifier
                            .size(76.dp)
                            .scale(pulse)
                            .clip(CircleShape)
                            .background(if (voice.listening) Accent else colors.surfaceContainerHighest)
                            .clickable { if (voice.listening) voice.stop() else listen() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (voice.listening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (voice.listening) "Dejar de escuchar" else "Dictar",
                            tint = if (voice.listening) Color(0xFF1A1915) else colors.onSurface,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        when {
                            voice.listening -> "Escuchando… habla con calma"
                            text.isBlank() -> "Toca el micrófono y di lo que has comido"
                            else -> "Toca el micrófono para añadir más"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    voice.error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error, textAlign = TextAlign.Center)
                    }
                }

                // Texto dictado (se puede corregir a mano)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; voice.clearError(); voice.clearAlternatives() },
                    placeholder = {
                        Text(
                            "Ej.: 200 gramos de espinacas, un plato de lentejas y una manzana",
                            color = colors.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    },
                    readOnly = voice.listening,
                    minLines = 2,
                    maxLines = 5,
                    colors = fieldColors,
                    shape = InputShape,
                    modifier = Modifier.fillMaxWidth()
                )

                // Otras transcripciones posibles
                if (!voice.listening && voice.alternatives.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("¿O has dicho…?", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        voice.alternatives.forEach { alt ->
                            Text(
                                alt,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceContainerHighest)
                                    .clickable { text = alt; voice.clearAlternatives() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Desglose: toca un alimento para ajustar la cantidad, o una palabra no reconocida para enseñarla
                if (items.isNotEmpty() || parsed.unknown.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items.forEachIndexed { i, p ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editIndex = i }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LevelDot(p.influence, Modifier.padding(end = 10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(p.food.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                    Text(
                                        buildString {
                                            append(describe(p.food, p.grams, if (p.quantityLabel == "ajustado") "ajustado" else p.quantityLabel))
                                            p.heard?.let { append(" · oído «$it»") }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Text(p.influence.title(), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                Icon(Icons.Default.Edit, contentDescription = "Ajustar cantidad", tint = colors.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(start = 8.dp).size(16.dp))
                            }
                        }
                        parsed.unknown.forEach { u ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { teachWord = u }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("«$u» no reconocido", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                    Text("Toca para indicar qué alimento es", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                        // Influencia del conjunto: la mayor (el alcohol suma entre bebidas)
                        val mealInfluence = if (items.isEmpty()) null else maxOf(
                            items.maxOf { it.influence },
                            if (items.sumOf { it.ube } >= Influence.ALCOHOL_HIGH_UBE - 1e-9) Influence.HIGH else Influence.LOW
                        )
                        if (mealInfluence != null) {
                            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = colors.outlineVariant)
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Influencia en el INR", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LevelDot(mealInfluence)
                                    Text(mealInfluence.title(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                                }
                            }
                        }
                    }
                }

                // Fecha (hoy por defecto; se puede cambiar)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Fecha: ${dayLabel(date, today)}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                        Text(
                            if (pickDate) "Listo" else "Cambiar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { pickDate = !pickDate }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    // Tampoco se pueden registrar comidas en días futuros
                    if (pickDate) CryptexDatePicker(selectedDate = date, onDateChanged = { date = it }, maxDate = today)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { voice.stop(); onUnknown(parsed.unknown); onDismiss() },
                        shape = InputShape,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("Cancelar", fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = { voice.stop(); onUnknown(parsed.unknown); onSave(items, date, text) },
                        enabled = items.isNotEmpty() && !voice.listening,
                        shape = InputShape,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Ajustar la cantidad de un alimento
    editIndex?.let { idx ->
        items.getOrNull(idx)?.let { p ->
            GramsDialog(
                food = p.food,
                current = p.grams,
                onDismiss = { editIndex = null },
                onSave = { g -> overrides[idx] = g; editIndex = null }
            )
        } ?: run { editIndex = null }
    }

    // Enseñar una palabra no reconocida
    teachWord?.let { word ->
        FoodPickerDialog(
            heard = word,
            onDismiss = { teachWord = null },
            onPick = { food -> onLearn(word, food); teachWord = null }
        )
    }
}

/** Ajuste manual de los gramos de un alimento, con atajos de ración y unidad. */
@Composable
private fun GramsDialog(food: Food, current: Double, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var value by remember { mutableStateOf(String.format(esLocale, "%.0f", current)) }
    val grams = value.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it <= 5000 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(food.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { v -> if (v.length <= 5 && v.all { it.isDigit() || it == ',' || it == '.' }) value = v },
                    suffix = { Text("g") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    shape = InputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickChip("1 ración (${food.portion.toInt()} g)") { value = food.portion.toInt().toString() }
                    food.unit?.let { u -> QuickChip("1 unidad (${u.toInt()} g)") { value = u.toInt().toString() } }
                }
                Text(
                    "Influencia en el INR: " + (grams?.let { food.influenceFor(it).label } ?: "—") +
                        (if (food.relevant) " (${food.factor.label})" else ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        },
        confirmButton = { Button(onClick = { grams?.let(onSave) }, enabled = grams != null, shape = InputShape) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.onSurface) } },
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

/** Selector de alimento con buscador, para enseñar a la app una palabra que no entendió. */
@Composable
private fun FoodPickerDialog(heard: String, onDismiss: () -> Unit, onPick: (Food) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf(heard) }
    // Si la búsqueda no encuentra nada (lo habitual con la palabra mal oída), se muestran todos los alimentos
    val matches = remember(query) { FoodParser.search(query) }
    val showingAll = matches.isEmpty()
    val results = if (showingAll) remember { FoodParser.search("") } else matches
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(max = 560.dp)
                .imePadding()
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("¿Qué es «$heard»?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    Text(
                        "Elige el alimento. La próxima vez que lo digas se reconocerá solo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Buscar alimento") },
                    singleLine = true,
                    shape = InputShape,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showingAll) {
                    Text(
                        "No hay coincidencias; estos son todos los alimentos:",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(results, key = { it.name }) { f ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPick(f) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LevelDot(f.influence, Modifier.padding(end = 10.dp))
                            Text(f.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                            Text(
                                f.influence.title(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancelar", color = colors.onSurface) }
            }
        }
    }
}
