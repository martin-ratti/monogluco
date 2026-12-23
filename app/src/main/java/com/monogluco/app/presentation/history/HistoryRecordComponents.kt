package com.monogluco.app.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.highDoseStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val HISTORY_QUICK_NOTES = listOf(
    "Desayuno",
    "Almuerzo",
    "Merienda",
    "Cena",
    "Afuera",
    "Corrección"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditDoseRecordDialog(
    record: DoseRecord,
    penStepUnits: Double,
    onDismiss: () -> Unit,
    onSave: (DoseRecord) -> Unit
) {
    var glucoseText by rememberSaveable(record.id) { mutableStateOf(record.glucoseMgDl.toString()) }
    var appliedUnits by rememberSaveable(record.id) { mutableDoubleStateOf(record.appliedUnits) }
    var noteText by rememberSaveable(record.id) { mutableStateOf(record.note) }

    val parsedGlucose = glucoseText.toIntOrNull()
    val isGlucoseValid = parsedGlucose != null && parsedGlucose in 20..600
    val stepLabel = UnitsFormatter.format(penStepUnits)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar control") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = glucoseText,
                    onValueChange = { glucoseText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Glucemia") },
                    suffix = { Text("mg/dL") },
                    isError = !isGlucoseValid,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isGlucoseValid) {
                    Text(
                        text = "Ingresá un valor entre 20 y 600 mg/dL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Unidades aplicadas:",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { appliedUnits = (appliedUnits - penStepUnits).coerceAtLeast(0.0) },
                        enabled = appliedUnits > 0.0,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar $stepLabel unidades")
                    }
                    Text(
                        text = "${UnitsFormatter.format(appliedUnits)} U",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.width(96.dp),
                        textAlign = TextAlign.Center
                    )
                    FilledTonalIconButton(
                        onClick = { appliedUnits = (appliedUnits + penStepUnits).coerceAtMost(60.0) },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar $stepLabel unidades")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HISTORY_QUICK_NOTES.forEach { quickNote ->
                        FilterChip(
                            selected = noteText.trim().equals(quickNote, ignoreCase = true),
                            onClick = {
                                noteText = if (noteText.trim().equals(quickNote, ignoreCase = true)) "" else quickNote
                            },
                            label = { Text(quickNote, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(80) },
                    label = { Text("Nota (opcional)") },
                    placeholder = { Text("Ej: cena afuera, corrección") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val safeGlucose = parsedGlucose ?: return@TextButton
                    onSave(
                        record.copy(
                            glucoseMgDl = safeGlucose,
                            appliedUnits = appliedUnits,
                            note = noteText.trim()
                        )
                    )
                },
                enabled = isGlucoseValid
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}


@Composable
internal fun HistoryRecordCard(
    record: DoseRecord,
    normalMin: Int,
    normalMax: Int,
    onRequestEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val safe = safeStatusColors()
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val high = highDoseStatusColors()

    val (badgeBg, badgeFg) = when {
        record.glucoseMgDl < normalMin -> danger.container to danger.accent
        record.glucoseMgDl <= normalMax -> safe.container to safe.accent
        record.glucoseMgDl <= normalMax + 70 -> warning.container to warning.accent
        else -> high.container to high.accent
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = badgeBg
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val trendSuffix = record.glucoseTrend?.let { " ${it.symbol}" }.orEmpty()
                    Text(
                        text = "${record.glucoseMgDl}$trendSuffix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                        maxLines = 1
                    )
                    Text(
                        text = "mg/dL",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = UnitsFormatter.appliedUnitsLabel(record.appliedUnits),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = record.mealSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.note.isNotBlank()) {
                    Text(
                        text = "📝 ${record.note}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                val extras = if (record.hadExerciseAdjustment) " · Actividad física" else ""
                Text(
                    text = "${formatDateTime(record.timestampEpochMillis)}$extras",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onRequestEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar registro",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onRequestDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Eliminar registro",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


internal val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM · HH:mm")

internal val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")


internal val DAY_GROUP_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE dd/MM", Locale.forLanguageTag("es-AR"))

internal fun formatDayGroupHeader(day: java.time.LocalDate, zone: ZoneId): String {
    val today = java.time.LocalDate.now(zone)
    return when (day) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> day.format(DAY_GROUP_FORMATTER).replaceFirstChar { it.uppercaseChar() }
    }
}

internal fun formatDateTime(epochMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = java.time.LocalDate.now(zone)
    return when (dateTime.toLocalDate()) {
        today -> "Hoy · ${dateTime.format(TIME_FORMATTER)}"
        today.minusDays(1) -> "Ayer · ${dateTime.format(TIME_FORMATTER)}"
        else -> dateTime.format(DATE_TIME_FORMATTER)
    }
}
