package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Lo que una pantalla en modo selección pide mostrar en lugar de la barra de pestañas. */
class SelectionBar(val count: Int, val onCancel: () -> Unit, val onDelete: () -> Unit)

/** Hueco de la barra de pestañas: si hay una selección activa, se muestra «✕ · Borrar N» en su lugar. */
class SelectionBarHost {
    var current by mutableStateOf<SelectionBar?>(null)
}

val LocalSelectionBarHost = staticCompositionLocalOf { SelectionBarHost() }

/**
 * Publica la selección de una pantalla para que la raíz de la app sustituya las pestañas por
 * los botones de borrar y cancelar. Al salir de la selección (o de la pantalla) vuelven las pestañas.
 */
@Composable
fun PublishSelectionBar(active: Boolean, count: Int, onCancel: () -> Unit, onDelete: () -> Unit) {
    val host = LocalSelectionBarHost.current
    val cancel by rememberUpdatedState(onCancel)
    val delete by rememberUpdatedState(onDelete)
    LaunchedEffect(active, count) {
        host.current = if (active) SelectionBar(count, { cancel() }, { delete() }) else null
    }
    DisposableEffect(host) { onDispose { host.current = null } }
}

/** Confirmación antes de borrar (mediciones o comidas): nada se borra sin pasar por aquí. */
@Composable
fun ConfirmDeleteDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = colors.error) },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                shape = RoundedCornerShape(14.dp)
            ) { Text(confirmLabel, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.onSurface) }
        },
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp)
    )
}

/** Acabado de la barra de pestañas: cristal esmerilado translúcido. */
private fun Modifier.floatingSurface(shape: Shape): Modifier = glassSurface(shape)

/**
 * Botones flotantes del modo selección: "Borrar N" en rojo, centrado en la pantalla, y a su
 * izquierda una ✕ redonda para salir de la selección.
 */
@Composable
fun SelectionDeletePill(count: Int, onCancel: () -> Unit, onDelete: () -> Unit, height: Dp = 56.dp) {
    val colors = MaterialTheme.colorScheme
    val pill = RoundedCornerShape(percent = 50)
    val gap = 10.dp
    val button = height
    Row(verticalAlignment = Alignment.CenterVertically) {
        // ✕ para salir de la selección
        Box(
            Modifier
                .size(button)
                .floatingSurface(CircleShape)
                .clickable(onClickLabel = "Salir de la selección") { onCancel() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Cancelar selección", tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(gap))
        Box(
            Modifier
                .height(button)
                .floatingSurface(pill)
                .padding(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(pill)
                    .background(colors.error)
                    .clickable(onClickLabel = "Borrar seleccionados") { onDelete() }
                    .padding(horizontal = 22.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = colors.onError, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Borrar $count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.onError)
            }
        }
        // Hueco igual al de la ✕ al otro lado: así «Borrar» queda justo en el centro de la pantalla
        Spacer(Modifier.width(gap + button))
    }
}

/**
 * Menú desplegable con la estética de la app: blanco, esquinas redondeadas, borde fino y sombra
 * suave como la barra flotante.
 */
@Composable
fun AppMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
        modifier = Modifier.padding(horizontal = 6.dp)
    ) {
        Column(Modifier.width(IntrinsicSize.Max).widthIn(min = 168.dp), content = content)
    }
}

/** Opción del menú: icono en un círculo con tinte suave y texto; [destructive] en rojo. */
@Composable
fun AppMenuItem(text: String, icon: ImageVector, destructive: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tint = if (destructive) colors.error else colors.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (destructive) colors.error.copy(alpha = 0.10f) else colors.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = tint)
    }
}

/**
 * Círculo para seleccionar todo, igual que el de cada elemento: marcado si está todo
 * seleccionado; al tocarlo selecciona todo o quita la selección.
 */
@Composable
fun SelectAllCircle(allSelected: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = if (allSelected) "Quitar selección" else "Seleccionar todo") { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (allSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (allSelected) "Todo seleccionado" else "Seleccionar todo",
            tint = if (allSelected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )
    }
}
