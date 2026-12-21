package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.material3.ScaffoldDefaults
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.escuderovictor.inrtracker.ui.Ui.heroSurface
import androidx.compose.ui.res.painterResource
import io.github.escuderovictor.inrtracker.R
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.escuderovictor.inrtracker.data.DEFAULT_DOSE_UNIT
import io.github.escuderovictor.inrtracker.data.InrRecord
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.launch

internal val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)


internal fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

private fun LocalDate.toMillis(): Long =
    atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

internal fun fmt(v: Double) = String.format(Locale.getDefault(), "%.1f", v)

/** Dosis sin ceros sobrantes: 5 → "5", 2.5 → "2,5", 1.25 → "1,25". */
internal fun fmtDose(v: Double): String =
    DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.getDefault())).format(v)

/** Dosis semanal en formato secundario (icono + "15 mg/sem"). No muestra nada si el registro no tiene dosis. */
@Composable
private fun DoseLabel(
    record: InrRecord,
    color: Color,
    modifier: Modifier = Modifier,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodySmall,
    iconSize: androidx.compose.ui.unit.Dp = 14.dp
) {
    val dose = record.dose ?: return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            Icons.Default.Medication,
            contentDescription = "Dosis semanal",
            tint = color,
            modifier = Modifier.size(iconSize)
        )
        Text(
            "${fmtDose(dose)} ${record.doseUnit}/sem",
            style = textStyle,
            color = color
        )
    }
}

@Composable
fun InrScreen(modifier: Modifier = Modifier, onHelp: () -> Unit = {}, vm: InrViewModel = viewModel()) {
    // El rango objetivo (editable) queda disponible para toda la pantalla
    val target by vm.target.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalTarget provides target) {
        InrScreenContent(vm, modifier, onHelp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InrScreenContent(vm: InrViewModel, modifier: Modifier, onHelp: () -> Unit) {
    // Deja de escuchar la base de datos cuando la app pasa a segundo plano
    val records by vm.records.collectAsStateWithLifecycle()
    var showTargetDialog by remember { mutableStateOf(false) }
    val nextControl by vm.nextControl.collectAsStateWithLifecycle()
    val reminderMinutes by vm.reminderMinutes.collectAsStateWithLifecycle()
    // "Historial y evolución": por defecto solo el año en curso; "Ver más" va cargando años anteriores.
    // La gráfica y la lista muestran siempre las mismas mediciones.
    val recordDates = remember(records) { records.map { it.dateTime.toLocalDate() } }
    var loadedFromYear by rememberSaveable { mutableIntStateOf(-1) }   // -1 = año por defecto
    val fromYear = if (loadedFromYear > 0) loadedFromYear else defaultHistoryYear(recordDates)
    val olderYear = remember(recordDates, fromYear) { previousYearWithData(recordDates, fromYear) }
    // Rango a medida elegido con el calendario (días epoch; -1 = sin rango a medida); manda sobre los años
    var customStartDay by rememberSaveable { mutableLongStateOf(-1L) }
    var customEndDay by rememberSaveable { mutableLongStateOf(-1L) }
    val customWindow = if (customStartDay >= 0 && customEndDay >= 0)
        LocalDate.ofEpochDay(customStartDay)..LocalDate.ofEpochDay(customEndDay) else null
    var showRangePicker by remember { mutableStateOf(false) }
    val historyWindow = customWindow ?: historyWindow(recordDates, fromYear)
    val periodLabel = customWindow?.let { w ->
        val f = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES"))
        "${w.start.format(f)} – ${w.endInclusive.format(f)}"
    } ?: run {
        val endYear = historyWindow.endInclusive.year
        if (fromYear >= endYear) "$endYear" else "$fromYear – $endYear"
    }
    val shownRecords = remember(records, recordDates, historyWindow) {
        records.filterIndexed { i, _ -> recordDates[i] in historyWindow }
    }
    // Medición resaltada en la gráfica (null = ninguna)
    var chartSelectedId by remember { mutableStateOf<Long?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<InrRecord?>(null) }

    // Lista y botón flotante: el botón se encoge a solo icono en cuanto se baja por la lista
    val listState = rememberLazyListState()
    // Fuera de lo alto de la lista, la barra de pestañas se encoge un poco
    ReportScrolledAway(listState.canScrollBackward)
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    // Avisos inferiores (p. ej. "Borrados 2 registros")
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }

    // Modo selección: se activa manteniendo pulsado un registro
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val selectionMode = selectedIds.isNotEmpty()
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var deleteFromMenu by remember { mutableStateOf(false) }

    // Si un registro desaparece (borrado, etc.), lo quitamos también de la selección
    LaunchedEffect(records) {
        val existing = records.map { it.id }.toSet()
        if (!existing.containsAll(selectedIds)) selectedIds = selectedIds intersect existing
    }
    // El botón "atrás" sale del modo selección en lugar de cerrar la app
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    fun toggle(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun deleteSelected() {
        val toDelete = records.filter { it.id in selectedIds }
        vm.deleteMany(toDelete)
        selectedIds = emptySet()
        showMessage("Borrados ${toDelete.size} ${if (toDelete.size == 1) "registro" else "registros"}")
    }

    // «✕ · Borrar N» en el sitio de la barra de pestañas mientras hay algo seleccionado.
    // Todo borrado pide confirmación antes
    PublishSelectionBar(
        active = selectionMode,
        count = selectedIds.size,
        onCancel = { selectedIds = emptySet() },
        onDelete = { confirmDeleteAll = true }
    )

    Scaffold(
        // Cualquier toque en la app quita la medición seleccionada en la gráfica. Se observa en la
        // fase inicial sin consumir el evento: si el toque es sobre otra bolita, la gráfica la
        // vuelve a seleccionar justo después, y el resto de la app funciona igual que siempre.
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                chartSelectedId = null
            }
        },
        // La lista llega hasta abajo y pasa por debajo de la barra translúcida; el botón «Añadir INR»
        // y los avisos se colocan por encima de ella
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.add(WindowInsets(bottom = LocalBottomBarSpace.current)),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Logo de la app (la gota del icono), con sus colores originales
                        Icon(
                            painter = painterResource(R.drawable.ic_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(28.dp)
                        )
                        Text("INR Tracker", fontWeight = FontWeight.Bold)
                    }
                },
                // Ayuda: vuelve a abrir la guía de bienvenida
                actions = { HelpButton(onClick = onHelp) },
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
                onClick = { showAddDialog = true },
                expanded = fabExpanded,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Añadir INR") },
                text = { Text("Añadir INR", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = padding.calculateBottomPadding() + 96.dp)
        ) {
            // 1. Próximo control: cita, calendario para programarla y botón de Google Calendar
            item(key = "next_control") {
                NextControlCard(
                    nextMillis = nextControl,
                    onSchedule = vm::setNextControl,
                    onMessage = showMessage,
                    reminderMinutes = reminderMinutes,
                    onSetReminder = vm::setReminder
                )
            }

            if (records.isNotEmpty()) {
                // 2. Último INR
                item(key = "summary") {
                    DashboardSummaryCard(records, onEditTarget = { showTargetDialog = true })
                }

                // 3. Cabecera del historial: periodo (por defecto, este año) y contador
                item(key = "history_count") {
                    val count = shownRecords.size
                    val noun = if (count == 1) "medición" else "mediciones"
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp)
                    ) {
                        // Altura fija (la del círculo de seleccionar todo): al seleccionar no se mueve la lista
                        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                            PeriodPill(
                                periodLabel = periodLabel,
                                // Rango propio o años anteriores cargados con «Ver …»: la ✕ vuelve al año actual
                                customActive = customWindow != null || loadedFromYear > 0,
                                onPickCustom = { showRangePicker = true },
                                onClearCustom = { customStartDay = -1L; customEndDay = -1L; loadedFromYear = -1 }
                            )
                            Spacer(Modifier.weight(1f))
                            // Mismo sitio y misma letra: "3 mediciones" pasa a "1 de 3 seleccionadas" al seleccionar
                            val shownIds = shownRecords.map { it.id }.toSet()
                            Text(
                                when {
                                    selectionMode -> "${selectedIds.count { it in shownIds }} de $count seleccionadas"
                                    count == 0 -> "Sin mediciones en este periodo"
                                    else -> "$count $noun"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            // Círculo para seleccionar todo, alineado con los círculos de las mediciones
                            if (selectionMode) SelectAllCircle(
                                allSelected = selectedIds.containsAll(shownIds),
                                onToggle = { selectedIds = if (selectedIds.containsAll(shownIds)) emptySet() else shownIds },
                                modifier = Modifier.offset(x = 4.dp)
                            )
                        }
                    }
                }

                // 4. Mediciones del periodo de la gráfica
                items(shownRecords, key = { it.id }, contentType = { "record" }) { r ->
                    // Entrada, salida y recolocación suaves al añadir o borrar
                    Box(Modifier.animateItem()) {
                        RecordCard(
                            r = r,
                            selectionMode = selectionMode,
                            selected = r.id in selectedIds,
                            onClick = { if (selectionMode) toggle(r.id) },
                            onLongClick = { toggle(r.id) },
                            onEdit = { editingRecord = r },
                            // Desde el menú ⋮ también se confirma: se selecciona solo esa y se pregunta
                            onDelete = { selectedIds = setOf(r.id); deleteFromMenu = true; confirmDeleteAll = true }
                        )
                    }
                }

                // 5. "Ver más": carga el año anterior con mediciones (y "Ver menos" para volver a este año)
                if (customWindow == null && (olderYear != null || loadedFromYear > 0)) {
                    item(key = "history_more") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .animateItem(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            if (olderYear != null) {
                                FilledTonalButton(
                                    onClick = { loadedFromYear = olderYear },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ver $olderYear", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (loadedFromYear > 0) {
                                TextButton(onClick = { loadedFromYear = -1 }) {
                                    Icon(Icons.Default.ExpandLess, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ver menos", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // 6. Al final, la gráfica de evolución del mismo periodo
                item(key = "chart") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        shape = Ui.CardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = Ui.border()
                    ) {
                        InrChart(
                            records = records,
                            selectedId = chartSelectedId,
                            onSelect = { chartSelectedId = it },
                            window = historyWindow,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                // Sin mediciones: tarjeta "Sin datos" y mensaje de bienvenida
                item(key = "summary") {
                    DashboardSummaryCard(records, onEditTarget = { showTargetDialog = true })
                }
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                "Sin registros aún",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Pulsa «Añadir INR» para registrar tu primera medición y llevar un control detallado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        RecordDialog(
            initialRecord = null,
            onDismiss = { showAddDialog = false },
            onSave = { v, d, dose, unit, n ->
                vm.add(v, d, dose, unit, n)
                showAddDialog = false
            }
        )
    }

    editingRecord?.let { record ->
        RecordDialog(
            initialRecord = record,
            onDismiss = { editingRecord = null },
            onSave = { v, d, dose, unit, n ->
                vm.update(record, v, d, dose, unit, n)
                editingRecord = null
            }
        )
    }

    // Calendario para elegir el rango de fechas de la gráfica y la lista
    if (showRangePicker) {
        DateRangeDialog(
            initial = historyWindow,
            onDismiss = { showRangePicker = false },
            onConfirm = { start, end ->
                customStartDay = start.toEpochDay()
                customEndDay = end.toEpochDay()
                showRangePicker = false
            }
        )
    }

    if (showTargetDialog) {
        TargetDialog(
            current = LocalTarget.current,
            onDismiss = { showTargetDialog = false },
            onSave = {
                vm.setTarget(it)
                showTargetDialog = false
                showMessage("Objetivo actualizado: ${fmt(it.min)} – ${fmt(it.max)}")
            }
        )
    }

    // Confirmación de cualquier borrado: una medición, varias o todas
    if (confirmDeleteAll && selectedIds.isNotEmpty()) {
        val toDelete = records.filter { it.id in selectedIds }
        val n = toDelete.size
        val one = toDelete.singleOrNull()
        val all = n == records.size && n > 1
        ConfirmDeleteDialog(
            title = when {
                all -> "¿Borrar todos los registros?"
                one != null -> "¿Borrar esta medición?"
                else -> "¿Borrar $n mediciones?"
            },
            message = when {
                one != null -> "Se borrará la medición del ${one.dateTime.toLocalDate().format(dateFmt)} " +
                    "(INR ${fmt(one.value)}) y no se podrá deshacer."
                all -> "Se borrarán los $n registros y no se podrá deshacer. " +
                    "Si quieres conservar una copia, usa «Exportar» antes."
                else -> "Se borrarán las $n mediciones seleccionadas y no se podrá deshacer."
            },
            confirmLabel = if (all) "Borrar todo" else "Borrar",
            onConfirm = { confirmDeleteAll = false; deleteFromMenu = false; deleteSelected() },
            // Al cancelar desde el menú ⋮ no se queda nada seleccionado
            onDismiss = {
                confirmDeleteAll = false
                if (deleteFromMenu) selectedIds = emptySet()
                deleteFromMenu = false
            }
        )
    }
}

/** Diálogo para editar los límites inferior y superior del rango objetivo. */
@Composable
private fun TargetDialog(current: TargetRange, onDismiss: () -> Unit, onSave: (TargetRange) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var minText by remember { mutableStateOf(fmt(current.min)) }
    var maxText by remember { mutableStateOf(fmt(current.max)) }
    var error by remember { mutableStateOf<String?>(null) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outlineVariant,
        cursorColor = colors.primary,
        focusedContainerColor = colors.surfaceContainerLow,
        unfocusedContainerColor = colors.surfaceContainerLow,
        errorContainerColor = colors.surfaceContainerLow
    )

    fun trySave() {
        val min = minText.replace(',', '.').toDoubleOrNull()
        val max = maxText.replace(',', '.').toDoubleOrNull()
        error = when {
            min == null || max == null -> "Introduce los dos límites"
            min < INR_MIN_VALUE || max > INR_MAX_VALUE -> "Los límites deben estar entre ${fmt(INR_MIN_VALUE)} y ${fmt(INR_MAX_VALUE)}"
            min >= max -> "El límite inferior debe ser menor que el superior"
            else -> null
        }
        if (error == null) onSave(TargetRange(min!!, max!!))
    }

    // ¿Los campos muestran algo distinto del objetivo por defecto? Entonces se ofrece restablecerlo.
    val showReset = minText != fmt(TargetRange.DEFAULT_MIN) || maxText != fmt(TargetRange.DEFAULT_MAX)

    @Composable
    fun LimitField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
        // Etiqueta centrada sobre su campo
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.7f)
            )
            OutlinedTextField(
                value = value,
                onValueChange = { if (isDecimalInput(it, maxLength = 4)) { onChange(it); error = null } },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = colors.onSurface
                ),
                singleLine = true,
                isError = error != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                colors = fieldColors,
                shape = FieldShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .imePadding()
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Cabecera sencilla: título y subtítulo
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Rango objetivo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        "Valores de INR que se consideran en rango",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                // Límites: inferior – superior
                Row(verticalAlignment = Alignment.Bottom) {
                    LimitField("Inferior", minText, { minText = it }, Modifier.weight(1f))
                    Text(
                        "–",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .padding(bottom = 14.dp)
                    )
                    LimitField("Superior", maxText, { maxText = it }, Modifier.weight(1f))
                }

                // Error (solo si lo hay) y opción de restablecer, con altura estable
                if (error != null || showReset) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        error?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (showReset) {
                            Text(
                                "Restablecer ${fmt(TargetRange.DEFAULT_MIN)} – ${fmt(TargetRange.DEFAULT_MAX)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        minText = fmt(TargetRange.DEFAULT_MIN)
                                        maxText = fmt(TargetRange.DEFAULT_MAX)
                                        error = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Acciones a ancho completo, como en el diálogo de registro
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = FieldShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("Cancelar", fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = ::trySave,
                        shape = FieldShape,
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DashboardSummaryCard(
    records: List<InrRecord>,
    onEditTarget: () -> Unit
) {
    val target = LocalTarget.current
    val haptics = LocalHapticFeedback.current
    // Solo se recalcula cuando cambia la lista de registros, no en cada recomposición
    val latest = remember(records) { records.maxWithOrNull(RecordChronology) }
    val avg = remember(records) { if (records.isNotEmpty()) records.sumOf { it.value } / records.size else 0.0 }
    val inRange = latest?.let { it.value in target } ?: true
    val isHigh = latest?.let { target.isHigh(it.value) } ?: false

    val hasData = latest != null
    val statusColor = if (latest == null) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    else target.color(latest.value)
    val statusIcon = when {
        !hasData -> Icons.Default.RemoveCircleOutline
        inRange -> Icons.Default.CheckCircle
        isHigh -> Icons.Default.ArrowUpward
        else -> Icons.Default.ArrowDownward
    }
    val statusText = when {
        inRange -> "En rango objetivo"
        isHigh -> "Alto"
        else -> "Bajo"
    }

    // Tarjeta principal: degradado sutil y brillo en el borde (mismo acabado que la barra flotante)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heroSurface(),
        shape = Ui.CardShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
      Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Último INR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                // INR y, a su lado, la dosis semanal en formato secundario
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = latest?.let { fmt(it.value) } ?: "---",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (latest?.dose != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer   // fondo suave para destacar sobre la tarjeta blanca
                        ) {
                            DoseLabel(
                                latest,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                textStyle = MaterialTheme.typography.labelLarge,
                                iconSize = 16.dp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = latest?.let { statusText } ?: "Sin datos",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mantener pulsado para editar los límites del objetivo
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,   // fondo suave para destacar sobre la tarjeta blanca
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEditTarget()
                            },
                            onLongClickLabel = "Editar objetivo"
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            "Objetivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${fmt(target.min)} – ${fmt(target.max)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (records.isNotEmpty()) {
                    Text(
                        "Promedio: ${fmt(avg)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        }
      }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordCard(
    r: InrRecord,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val target = LocalTarget.current
    val inRange = r.value in target
    val isHigh = target.isHigh(r.value)
    val badgeColor = target.color(r.value)
    val recordIcon = when {
        inRange -> Icons.Default.CheckCircle
        isHigh -> Icons.Default.ArrowUpward
        else -> Icons.Default.ArrowDownward
    }
    val recordStatusText = when {
        inRange -> "En rango"
        isHigh -> "Alto"
        else -> "Bajo"
    }
    var showMenu by remember { mutableStateOf(false) }
    val cardShape = Ui.ItemShape
    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            // Seleccionado: tinte suave sobre la superficie
            containerColor = if (selected) colors.primary.copy(alpha = 0.12f).compositeOver(colors.surface)
            else colors.surface
        ),
        // Plana con borde fino (sin sombra); al seleccionarla, el borde se resalta
        border = if (selected) BorderStroke(1.5.dp, colors.primary) else Ui.border()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = badgeColor.copy(alpha = 0.15f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = recordIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        r.dateTime.toLocalDate().format(dateFmt),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    DoseLabel(r, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                    r.notes?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        fmt(r.value),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 22.sp),
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                    Text(
                        recordStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }

                // En modo selección, el menú ⋮ se sustituye por una casilla
                // Mismo tamaño en los dos modos (40 dp) para que la tarjeta no cambie de alto
                if (selectionMode) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (selected) "Seleccionado" else "No seleccionado",
                            tint = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opciones",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppMenu(expanded = showMenu, onDismiss = { showMenu = false }) {
                        AppMenuItem("Editar", Icons.Default.Edit) { showMenu = false; onEdit() }
                        AppMenuItem("Borrar", Icons.Default.Delete, destructive = true) { showMenu = false; onDelete() }
                    }
                }
            }
        }
    }
}

/** Radio de esquinas común a todos los campos del formulario. */
internal val FieldShape = RoundedCornerShape(14.dp)

private const val INR_MIN_VALUE = 0.5
private const val INR_MAX_VALUE = 10.0
private const val DOSE_MAX_VALUE = 1000.0

/** Únicas unidades de dosis permitidas. */
private val DOSE_UNITS = listOf("mg", "g")

/** Selector de unidad de dosis: desplegable de solo lectura con mg / g (no se puede escribir). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DoseUnitDropdown(
    unit: String,
    onUnitSelected: (String) -> Unit,
    fieldColors: TextFieldColors,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = unit,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = fieldColors,
            shape = FieldShape,
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DOSE_UNITS.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option,
                            fontWeight = if (option == unit) FontWeight.Bold else FontWeight.Normal,
                            color = if (option == unit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        onUnitSelected(option)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

/** Acepta solo dígitos con, como mucho, un separador decimal (coma o punto) y una longitud máxima. */
private fun isDecimalInput(text: String, maxLength: Int): Boolean =
    text.length <= maxLength &&
        text.count { it == ',' || it == '.' } <= 1 &&
        text.all { it.isDigit() || it == ',' || it == '.' }

@Composable
private fun RecordDialog(
    initialRecord: InrRecord?,
    onDismiss: () -> Unit,
    onSave: (value: Double, dateMillis: Long, dose: Double?, doseUnit: String, notes: String?) -> Unit
) {
    val isNew = initialRecord == null
    val today = remember { LocalDate.now() }
    var valueText by remember(initialRecord) { mutableStateOf(initialRecord?.let { fmt(it.value) } ?: "") }
    var doseText by remember(initialRecord) { mutableStateOf(initialRecord?.dose?.let(::fmtDose) ?: "") }
    // Siempre mg o g; los registros nuevos (o con una unidad antigua no reconocida) empiezan en mg
    var doseUnit by remember(initialRecord) {
        mutableStateOf(initialRecord?.doseUnit?.takeIf { it in DOSE_UNITS } ?: DEFAULT_DOSE_UNIT)
    }
    var notes by remember(initialRecord) { mutableStateOf(initialRecord?.notes ?: "") }
    var date by remember(initialRecord) { mutableStateOf(initialRecord?.dateTime?.toLocalDate() ?: today) }
    var error by remember { mutableStateOf<String?>(null) }
    var doseError by remember { mutableStateOf<String?>(null) }

    val parsedValue = valueText.replace(',', '.').toDoubleOrNull()
    val colors = MaterialTheme.colorScheme
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outlineVariant,
        cursorColor = colors.primary,
        focusedContainerColor = colors.surfaceContainerLow,
        unfocusedContainerColor = colors.surfaceContainerLow,
        errorContainerColor = colors.surfaceContainerLow
    )

    fun trySave() {
        val v = parsedValue
        val doseTrimmed = doseText.trim()
        val dose = doseTrimmed.replace(',', '.').toDoubleOrNull()
        val valueOk = v != null && v >= INR_MIN_VALUE && v <= INR_MAX_VALUE
        // La dosis es opcional: vacía vale; si se escribe, debe ser un número positivo razonable
        val doseOk = doseTrimmed.isEmpty() || (dose != null && dose > 0 && dose <= DOSE_MAX_VALUE)
        // Comprobación de seguridad: nunca se guarda una medición con fecha futura
        val dateOk = !date.isAfter(LocalDate.now())
        if (!valueOk) error = "Introduce un valor entre ${fmt(INR_MIN_VALUE)} y ${fmt(INR_MAX_VALUE)}"
        else if (!dateOk) error = "La fecha no puede ser posterior a hoy"
        if (!doseOk) doseError = "Introduce una dosis mayor que 0"
        if (valueOk && doseOk && dateOk) {
            onSave(v!!, date.toMillis(), if (doseTrimmed.isEmpty()) null else dose, doseUnit, notes.trim())
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Cabecera: icono en insignia + título y subtítulo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Accent.copy(alpha = 0.15f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isNew) Icons.Default.Add else Icons.Default.Edit,
                                contentDescription = null,
                                tint = Accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (isNew) "Nuevo registro" else "Editar registro",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            "Medición de INR",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                // Valor INR: grande y centrado, con estado en vivo
                FormSection(label = "Valor INR") {
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { new ->
                            if (isDecimalInput(new, maxLength = 4)) {
                                valueText = new
                                error = null
                            }
                        },
                        placeholder = {
                            Text(
                                "2,8",
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center,
                                color = colors.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = colors.onSurface
                        ),
                        singleLine = true,
                        isError = error != null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        colors = fieldColors,
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ValueStatusLine(value = parsedValue, error = error)
                }

                // Dosis semanal: cantidad + unidad a elegir (mg o g)
                FormSection(label = "Dosis semanal") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = doseText,
                            onValueChange = { new ->
                                if (isDecimalInput(new, maxLength = 6)) {
                                    doseText = new
                                    doseError = null
                                }
                            },
                            placeholder = {
                                Text("5", color = colors.onSurfaceVariant.copy(alpha = 0.3f))
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Medication,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface),
                            singleLine = true,
                            isError = doseError != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            colors = fieldColors,
                            shape = FieldShape,
                            modifier = Modifier.weight(1f)
                        )
                        DoseUnitDropdown(
                            unit = doseUnit,
                            onUnitSelected = { doseUnit = it },
                            fieldColors = fieldColors,
                            modifier = Modifier.width(112.dp)
                        )
                    }
                    doseError?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                // Fecha, con atajo "Hoy" cuando no está seleccionada
                FormSection(
                    label = "Fecha de medición",
                    trailing = if (date != today) {
                        {
                            Text(
                                "Hoy",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { date = today }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else null
                ) {
                    // No se permiten fechas futuras: la rueda llega como mucho hasta hoy
                    CryptexDatePicker(
                        selectedDate = date,
                        onDateChanged = { date = it },
                        maxDate = today
                    )
                }

                // Notas
                FormSection(label = "Notas") {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = {
                            Text(
                                "Observaciones… (opcional)",
                                color = colors.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        },
                        minLines = 1,
                        maxLines = 3,
                        colors = fieldColors,
                        shape = FieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Acciones a ancho completo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = FieldShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = ::trySave,
                        shape = FieldShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isNew) "Guardar" else "Actualizar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Sección del formulario: etiqueta pequeña homogénea (y acción opcional a la derecha) sobre su contenido. */
@Composable
internal fun FormSection(
    label: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            trailing?.invoke()
        }
        content()
    }
}

/** Línea bajo el valor: error, estado respecto al objetivo, o el objetivo si aún no hay valor. Altura fija para que nada salte. */
@Composable
private fun ValueStatusLine(value: Double?, error: String?) {
    val target = LocalTarget.current
    val valid = value != null && value in INR_MIN_VALUE..INR_MAX_VALUE
    val (icon, text, color) = when {
        error != null -> Triple(Icons.Default.ErrorOutline, error, MaterialTheme.colorScheme.error)
        valid && target.isHigh(value!!) -> Triple(Icons.Default.ArrowUpward, "Por encima del objetivo", target.color(value))
        valid && target.isLow(value!!) -> Triple(Icons.Default.ArrowDownward, "Por debajo del objetivo", target.color(value))
        valid -> Triple(Icons.Default.CheckCircle, "En rango objetivo", InrColors.InRange)
        else -> Triple(
            Icons.Default.TrackChanges,
            "Objetivo ${fmt(target.min)} – ${fmt(target.max)}",
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = color)
    }
}
