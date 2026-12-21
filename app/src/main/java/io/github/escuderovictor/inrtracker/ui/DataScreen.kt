package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.material3.ScaffoldDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import io.github.escuderovictor.inrtracker.ui.Ui.heroSurface
import kotlinx.coroutines.launch

private val ButtonShape = RoundedCornerShape(14.dp)
private val exportFileDate = DateTimeFormatter.ofPattern("dd-MM-yyyy")

/** Pestaña "Datos": copia de seguridad y exportación/importación en CSV. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataScreen(modifier: Modifier = Modifier, vm: DataViewModel = viewModel()) {
    val colors = MaterialTheme.colorScheme
    val inrCount by vm.inrCount.collectAsStateWithLifecycle()
    val foodCount by vm.foodCount.collectAsStateWithLifecycle()
    val includeHighFoods by vm.includeHighFoods.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showInfo by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }

    // Selectores de archivo del sistema (no requieren permisos de almacenamiento)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { vm.exportCsv(it, showMessage) } }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { vm.importCsv(it, showMessage) } }

    val scrollState = rememberScrollState()
    // Fuera de lo alto de la pantalla, la barra de pestañas se encoge un poco
    ReportScrolledAway(scrollState.value > 0)

    Scaffold(
        modifier = modifier,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.add(WindowInsets(bottom = LocalBottomBarSpace.current)),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = LogoRed, modifier = Modifier.size(22.dp))
                        Text("Datos", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Información de la app", tint = colors.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(scrollState)
                // El final del contenido queda por encima de la barra translúcida
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = padding.calculateBottomPadding() + 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Qué hay guardado y dónde
            // Tarjeta principal: mismo acabado que la barra flotante
            Card(
                Modifier
                    .fillMaxWidth()
                    .heroSurface(),
                shape = Ui.CardShape,
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("En este móvil", style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        Stat(inrCount.toString(), if (inrCount == 1) "medición de INR" else "mediciones de INR")
                        Stat(foodCount.toString(), if (foodCount == 1) "alimento" else "alimentos")
                    }
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                        Text(
                            "Tus datos se guardan solo en el móvil: la app no tiene acceso a internet. " +
                                "Exporta una copia de vez en cuando para no perderlos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Exportar
            Section(
                icon = Icons.Default.FileUpload,
                title = "Exportar a CSV",
                description = "Crea un archivo con tus mediciones de INR (fecha, valor, dosis y notas) que puedes abrir en Excel o guardar como copia de seguridad."
            ) {
                // Opción: añadir los alimentos de influencia alta
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.setIncludeHighFoods(!includeHighFoods) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Añadir alimentos de influencia alta", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                        Text(
                            "Incluye una segunda tabla con los alimentos y bebidas marcados como influencia alta, con su fecha, cantidad y motivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeHighFoods,
                        onCheckedChange = vm::setIncludeHighFoods,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onPrimary,
                            checkedTrackColor = colors.primary,
                            uncheckedThumbColor = colors.onSurfaceVariant,
                            uncheckedTrackColor = colors.surfaceContainerHighest,
                            uncheckedBorderColor = colors.outlineVariant
                        )
                    )
                }
                Button(
                    onClick = { exportLauncher.launch("inr-tracker-${LocalDate.now().format(exportFileDate)}.csv") },
                    shape = ButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar", fontWeight = FontWeight.SemiBold)
                }
            }

            // Importar
            Section(
                icon = Icons.Default.FileDownload,
                title = "Importar desde CSV",
                description = "Añade las mediciones de INR de un archivo exportado antes y, si las trae, también las comidas de influencia alta. Lo que ya tienes no se duplica."
            ) {
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream"))
                    },
                    shape = ButtonShape,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Importar", fontWeight = FontWeight.SemiBold)
                }
            }

            // Lo que la app no ha entendido al dictar o escribir comidas
            UnknownWordsSection(showMessage)
        }
    }

    if (showInfo) AboutDialog(onDismiss = { showInfo = false }, showMessage = showMessage)
}

/** Enlace al código del proyecto. Vacío hasta que esté publicado en GitHub. */
private const val PROJECT_URL = ""
private const val AUTHOR_NAME = "Víctor Escudero Galán"
private const val AUTHOR_GITHUB = "https://github.com/escuderovictor"
private const val AUTHOR_LINKEDIN = "https://www.linkedin.com/in/v%C3%ADctor-escudero-gal%C3%A1n-a0331015b/"

/**
 * Información de la app: versión, enlace al proyecto en GitHub y autor.
 * Los enlaces se abren en el navegador del móvil (la app sigue sin acceso a internet).
 */
@Composable
private fun AboutDialog(onDismiss: () -> Unit, showMessage: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val context = androidx.compose.ui.platform.LocalContext.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    fun open(url: String) {
        runCatching { uriHandler.openUri(url) }.onFailure { showMessage("No hay ningún navegador para abrir el enlace") }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = androidx.compose.ui.res.painterResource(io.github.escuderovictor.inrtracker.R.drawable.ic_logo),
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.Unspecified,
                modifier = Modifier.size(40.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("INR Tracker", fontWeight = FontWeight.Bold)
                if (version.isNotBlank()) Text("Versión $version", style = type.bodySmall, color = colors.onSurfaceVariant)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "Registro personal del INR y de las comidas que pueden influir en él.",
                    style = type.bodyMedium,
                    color = colors.onSurface
                )

                // Proyecto
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Proyecto", style = type.labelMedium, color = colors.onSurfaceVariant)
                    if (PROJECT_URL.isNotBlank()) {
                        InfoLink(Icons.Default.Code, "Código en GitHub", "Ver el proyecto") { open(PROJECT_URL) }
                    } else {
                        InfoLink(Icons.Default.Code, "Código en GitHub", "Próximamente", enabled = false) {}
                    }
                }

                // Autor
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Autor", style = type.labelMedium, color = colors.onSurfaceVariant)
                    Text(AUTHOR_NAME, style = type.bodyLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    InfoLink(Icons.Default.Person, "LinkedIn", "Perfil profesional") { open(AUTHOR_LINKEDIN) }
                    InfoLink(Icons.Default.Code, "GitHub", "github.com/escuderovictor") { open(AUTHOR_GITHUB) }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = ButtonShape) { Text("Cerrar", fontWeight = FontWeight.SemiBold) }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp)
    )
}

/** Fila de enlace: icono, título y detalle; con una flecha de "abrir fuera" si está disponible. */
@Composable
private fun InfoLink(icon: ImageVector, title: String, detail: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainer)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val tint = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.6f)
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = tint)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (enabled) Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

/**
 * Palabras no reconocidas en las comidas, de la más repetida a la menos: ayuda a ver qué
 * alimentos faltan o qué entiende mal el dictado. Se puede copiar la lista o vaciarla.
 */
@Composable
private fun UnknownWordsSection(showMessage: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    LaunchedEffect(Unit) { UnknownWords.load(context) }
    val words by UnknownWords.words.collectAsStateWithLifecycle()
    val sorted = remember(words) { words.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }) }
    var showAll by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    Section(
        icon = Icons.AutoMirrored.Filled.HelpOutline,
        title = "Palabras no reconocidas",
        description = "Lo que la app no ha entendido al anotar comidas. Se guarda solo en el móvil. " +
            "Si una palabra es un alimento, enséñasela tocándola en «Dictar comida» la próxima vez que salga."
    ) {
        if (sorted.isEmpty()) {
            Text("Por ahora la app lo ha entendido todo.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        } else {
            val shown = if (showAll) sorted else sorted.take(8)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shown.forEach { (word, n) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("«$word»", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                        Text(if (n == 1) "1 vez" else "$n veces", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                if (sorted.size > 8) {
                    Text(
                        if (showAll) "Ver menos" else "Ver las ${sorted.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAll = !showAll }
                            .padding(vertical = 6.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(sorted.joinToString("\n") { "${it.key} (${it.value})" }))
                        showMessage("Lista copiada")
                    },
                    shape = ButtonShape,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copiar", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    shape = ButtonShape,
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Vaciar", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmDeleteDialog(
            title = "¿Vaciar la lista?",
            message = "Se borrará la lista de palabras no reconocidas. Tus comidas e INR no se tocan.",
            confirmLabel = "Vaciar",
            onConfirm = { confirmClear = false; UnknownWords.clear(context); showMessage("Lista vaciada") },
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun Stat(value: String, label: String) {
    val colors = MaterialTheme.colorScheme
    Column {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

/** Tarjeta de sección con icono, título, descripción y su contenido. */
@Composable
private fun Section(icon: ImageVector, title: String, description: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = Ui.CardShape,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = Ui.border()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            }
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            content()
        }
    }
}
