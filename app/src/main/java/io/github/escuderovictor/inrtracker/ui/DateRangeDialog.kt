package io.github.escuderovictor.inrtracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate

/**
 * Elegir el periodo del historial con el mismo selector tipo cryptex que al añadir un INR:
 * un apartado "Fecha de inicio" y otro "Fecha de fin". Nunca se pasa de hoy y el inicio
 * no puede quedar después del fin (si se cruzan, la otra fecha se ajusta sola).
 */
@Composable
fun DateRangeDialog(
    initial: ClosedRange<LocalDate>,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }
    var start by remember { mutableStateOf(minOf(initial.start, today)) }
    var end by remember { mutableStateOf(minOf(initial.endInclusive, today)) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Cabecera, igual que la del registro de INR
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = CircleShape, color = Accent.copy(alpha = 0.15f), modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.DateRange, contentDescription = null, tint = Accent, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Periodo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                        Text(
                            "Mediciones que se muestran",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                FormSection(label = "Fecha de inicio") {
                    CryptexDatePicker(
                        selectedDate = start,
                        onDateChanged = { start = it; if (it.isAfter(end)) end = it },
                        maxDate = today
                    )
                }

                FormSection(
                    label = "Fecha de fin",
                    trailing = if (end != today) {
                        {
                            // Mismo atajo "Hoy" que en el registro de INR
                            Text(
                                "Hoy",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { end = today }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else null
                ) {
                    CryptexDatePicker(
                        selectedDate = end,
                        onDateChanged = { end = it; if (it.isBefore(start)) start = it },
                        maxDate = today
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = FieldShape,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) { Text("Cancelar", fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = { onConfirm(start, end) },
                        shape = FieldShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aplicar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
