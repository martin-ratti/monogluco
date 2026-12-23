package com.monogluco.app.presentation.calculator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.PendingSplitDose
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.LocalIsDarkTheme
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors
import kotlinx.coroutines.delay

@Composable
internal fun HypoCountdownBanner(
    endEpochMillis: Long,
    onCancel: () -> Unit,
    onExpired: () -> Unit
) {
    val danger = dangerStatusColors()
    var remainingSeconds by remember(endEpochMillis) {
        mutableIntStateOf(((endEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0))
    }

    LaunchedEffect(endEpochMillis) {
        while (true) {
            val left = ((endEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
            if (left <= 0) {
                remainingSeconds = 0
                onExpired()
                break
            }
            remainingSeconds = left
            delay(1_000L)
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formatted = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = danger.container,
        border = BorderStroke(1.2.dp, danger.accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = danger.accent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Re-control por baja en $formatted",
                        style = MaterialTheme.typography.titleMedium,
                        color = danger.accent
                    )
                    Text(
                        text = "Regla de los 15 min · Medite al terminar para confirmar que subió",
                        style = MaterialTheme.typography.bodySmall,
                        color = danger.content
                    )
                }
            }
            TextButton(onClick = onCancel) {
                Text("Ya me medí", color = danger.accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
internal fun SplitDoseCountdownBanner(
    pending: PendingSplitDose,
    normalRangeMinMgDl: Int,
    penStepUnits: Double,
    onCompleteWithGlucose: (String, Double) -> Unit,
    onCompleteWithoutGlucose: () -> Unit,
    onDismiss: () -> Unit
) {
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val isDark = LocalIsDarkTheme.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var remainingSeconds by remember(pending.triggerAtEpochMillis) {
        mutableIntStateOf(((pending.triggerAtEpochMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0))
    }
    var isExpanded by rememberSaveable(pending.triggerAtEpochMillis) { mutableStateOf(false) }
    var glucoseText by rememberSaveable(pending.triggerAtEpochMillis) { mutableStateOf("") }
    var adjustedUnits by rememberSaveable(pending.triggerAtEpochMillis) { mutableDoubleStateOf(pending.remainingUnits) }

    LaunchedEffect(pending.triggerAtEpochMillis) {
        while (true) {
            val left = ((pending.triggerAtEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
            if (left <= 0) {
                remainingSeconds = 0
                break
            }
            remainingSeconds = left
            delay(1_000L)
        }
    }

    val isDue = remainingSeconds <= 0
    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val countdownText = if (hours > 0) {
        "${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
    val remainingUnitsText = UnitsFormatter.format(pending.remainingUnits)
    val adjustedUnitsText = UnitsFormatter.format(adjustedUnits)
    val stepLabel = UnitsFormatter.format(penStepUnits)
    val parsedGlucose = glucoseText.toIntOrNull()
    val isHypo = parsedGlucose != null && parsedGlucose in 20 until normalRangeMinMgDl
    val isNearMin = parsedGlucose != null && parsedGlucose in normalRangeMinMgDl..(normalRangeMinMgDl + 15)
    val isOutOfRange = parsedGlucose != null && (parsedGlucose < 20 || parsedGlucose > 600)
    val canSaveWithGlucose = parsedGlucose != null && parsedGlucose in normalRangeMinMgDl..600

    fun hideKeyboardAndCollapse() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        isExpanded = false
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = warning.container,
        border = BorderStroke(1.2.dp, warning.accent.copy(alpha = if (isDue) 0.85f else 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = warning.accent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDue) {
                            "¡Ya pasó 1 h 30 min! Te toca la 2.ª mitad ($remainingUnitsText U)"
                        } else {
                            "2.ª mitad ($remainingUnitsText U) en $countdownText"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = warning.accent
                    )
                    if (pending.mealSummary.isNotBlank()) {
                        Text(
                            text = "Comida grasa · ${pending.mealSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = warning.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { isExpanded = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = warning.accent,
                            contentColor = if (isDark) Color(0xFF1A1115) else Color.White
                        )
                    ) {
                        Text(
                            text = "Registrar 2.ª mitad",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Descartar", color = warning.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Si podés, medite antes de aplicar la 2.ª mitad ($remainingUnitsText U).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = glucoseText,
                            onValueChange = { glucoseText = it.filter(Char::isDigit).take(3) },
                            label = { Text("¿En cuánto estás ahora? (mg/dL)") },
                            placeholder = { Text("Ej: 155") },
                            singleLine = true,
                            isError = isHypo || isOutOfRange,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isHypo) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = danger.container,
                                border = BorderStroke(1.dp, danger.accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = danger.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "¡Ojo! Estás baja ($parsedGlucose mg/dL, debajo de tu mínimo de $normalRangeMinMgDl). No te apliques la 2.ª mitad todavía.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = danger.content
                                    )
                                }
                            }
                        } else if (isNearMin) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = warning.container,
                                border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = warning.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Estás cerquita de tu mínimo ($normalRangeMinMgDl mg/dL). Evaluá si conviene esperar o reducir esta 2.ª mitad.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = warning.content
                                    )
                                }
                            }
                        } else if (isOutOfRange) {
                            Text(
                                text = "Ingresá un valor válido entre 20 y 600 mg/dL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = danger.accent
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unidades 2.ª mitad:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = { adjustedUnits = (adjustedUnits - penStepUnits).coerceAtLeast(0.0) },
                                    enabled = adjustedUnits > 0.0,
                                    shape = CircleShape,
                                    modifier = Modifier.size(42.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        contentDescription = "Restar $stepLabel unidades",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "$adjustedUnitsText U",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(64.dp),
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalIconButton(
                                    onClick = { adjustedUnits = (adjustedUnits + penStepUnits).coerceAtMost(40.0) },
                                    enabled = adjustedUnits < 40.0,
                                    shape = CircleShape,
                                    modifier = Modifier.size(42.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Sumar $stepLabel unidades",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val submitted = glucoseText
                                val unitsToSave = adjustedUnits
                                hideKeyboardAndCollapse()
                                onCompleteWithGlucose(submitted, unitsToSave)
                            },
                            enabled = canSaveWithGlucose,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Guardar 2.ª mitad ($adjustedUnitsText U)")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    hideKeyboardAndCollapse()
                                    onCompleteWithoutGlucose()
                                }
                            ) {
                                Text("Ya me la puse (sin registro)")
                            }
                            TextButton(
                                onClick = {
                                    hideKeyboardAndCollapse()
                                }
                            ) {
                                Text("Cerrar")
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimeSlotSelectorCard(
    activeSlot: DayTimeSlot,
    isOverridden: Boolean,
    isf: Int,
    carbRatio: Int,
    onSelectSlot: (DayTimeSlot) -> Unit,
    onResetAuto: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Esquema por horario: ${activeSlot.label} (1 U = -$isf / ${carbRatio}g)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DayTimeSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = activeSlot == slot,
                        onClick = { onSelectSlot(slot) },
                        label = { Text(slot.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
                if (isOverridden) {
                    TextButton(onClick = onResetAuto) {
                        Text("Automático", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}


@Composable
internal fun BasalDailyCard(
    isAppliedToday: Boolean,
    appliedTimeLabel: String?,
    onToggle: () -> Unit
) {
    if (isAppliedToday) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, SafeGreen.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (appliedTimeLabel != null) {
                            "Basal aplicada · $appliedTimeLabel hs"
                        } else {
                            "Basal de hoy aplicada"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onToggle,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Desmarcar",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "¿Ya te pusiste la lenta (basal) hoy?",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tocá acá para marcarla y no dudar después",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}


@Composable
internal fun ActiveInsulinBanner(
    activeInsulinUnits: Double,
    windowHours: Double
) {
    val warning = warningStatusColors()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = warning.container,
        border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.HourglassTop,
                contentDescription = null,
                tint = warning.accent
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Insulina activa estimada: ${UnitsFormatter.format(activeInsulinUnits)} U",
                    style = MaterialTheme.typography.labelLarge,
                    color = warning.accent
                )
                Text(
                    text = "Todavía tenés dosis haciendo efecto (ventana de ${UnitsFormatter.format(windowHours)} hs). Si estás alta, se descuenta de la corrección.",
                    style = MaterialTheme.typography.bodySmall,
                    color = warning.content
                )
            }
        }
    }
}
