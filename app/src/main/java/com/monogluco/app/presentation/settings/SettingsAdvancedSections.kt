package com.monogluco.app.presentation.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.warningStatusColors
import com.monogluco.app.presentation.update.AppUpdateUiState
import com.monogluco.app.presentation.update.ManualUpdateCheckStatus

@Composable
internal fun TimeSlotsSettingsCard(
    useTimeSlots: Boolean,
    morningIsfText: String,
    morningCarbText: String,
    afternoonIsfText: String,
    afternoonCarbText: String,
    nightIsfText: String,
    nightCarbText: String,
    expanded: Boolean,
    enabled: Boolean,
    fieldColors: TextFieldColors,
    onToggleExpanded: () -> Unit,
    onUseTimeSlotsChange: (Boolean) -> Unit,
    onMorningIsfChange: (String) -> Unit,
    onMorningCarbChange: (String) -> Unit,
    onAfternoonIsfChange: (String) -> Unit,
    onAfternoonCarbChange: (String) -> Unit,
    onNightIsfChange: (String) -> Unit,
    onNightCarbChange: (String) -> Unit
) {
    val summary = if (useTimeSlots) {
        "Activo · Mañana/Tarde/Noche diferenciados"
    } else {
        "Desactivado · Mismo esquema todo el día"
    }
    CollapsibleSettingsCard(
        title = "Valores según la hora del día",
        summary = summary,
        expanded = expanded,
        onToggle = onToggleExpanded
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Usar esquema por franja horaria",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Activá esto si tu esquema cambia entre mañana, tarde y noche",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = useTimeSlots,
                    onCheckedChange = { if (enabled) onUseTimeSlotsChange(it) },
                    enabled = enabled
                )
            }

            AnimatedVisibility(visible = useTimeSlots) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TimeSlotRow(
                        title = "Mañana (06:00–11:59)",
                        isfValue = morningIsfText,
                        onIsfChange = { onMorningIsfChange(it.filter(Char::isDigit).take(3)) },
                        carbValue = morningCarbText,
                        onCarbChange = { onMorningCarbChange(it.filter(Char::isDigit).take(3)) },
                        enabled = enabled,
                        fieldColors = fieldColors
                    )
                    TimeSlotRow(
                        title = "Tarde (12:00–18:59)",
                        isfValue = afternoonIsfText,
                        onIsfChange = { onAfternoonIsfChange(it.filter(Char::isDigit).take(3)) },
                        carbValue = afternoonCarbText,
                        onCarbChange = { onAfternoonCarbChange(it.filter(Char::isDigit).take(3)) },
                        enabled = enabled,
                        fieldColors = fieldColors
                    )
                    TimeSlotRow(
                        title = "Noche (19:00–05:59)",
                        isfValue = nightIsfText,
                        onIsfChange = { onNightIsfChange(it.filter(Char::isDigit).take(3)) },
                        carbValue = nightCarbText,
                        onCarbChange = { onNightCarbChange(it.filter(Char::isDigit).take(3)) },
                        enabled = enabled,
                        fieldColors = fieldColors
                    )
                }
            }
        }
    }
}

@Composable
internal fun TimeSlotRow(
    title: String,
    isfValue: String,
    onIsfChange: (String) -> Unit,
    carbValue: String,
    onCarbChange: (String) -> Unit,
    enabled: Boolean,
    fieldColors: TextFieldColors
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = isfValue,
                onValueChange = onIsfChange,
                label = { Text("1 U baja") },
                suffix = { Text("mg/dL") },
                enabled = enabled,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = carbValue,
                onValueChange = onCarbChange,
                label = { Text("1 U cubre") },
                suffix = { Text("g") },
                enabled = enabled,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun RemindersSettingsCard(
    basalReminderEnabled: Boolean,
    basalHour: Int,
    basalMinute: Int,
    postMealReminderEnabled: Boolean,
    hasNotificationPermission: Boolean,
    expanded: Boolean,
    enabled: Boolean,
    onToggleExpanded: () -> Unit,
    onBasalReminderChange: (Boolean) -> Unit,
    onOpenTimePicker: () -> Unit,
    onPostMealReminderChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val warning = warningStatusColors()
    val remindersSummary = buildList {
        if (basalReminderEnabled) {
            add("Basal ${basalHour.toString().padStart(2, '0')}:${basalMinute.toString().padStart(2, '0')} hs")
        }
        if (postMealReminderEnabled) add("Control 2 hs")
    }.joinToString(" · ").ifEmpty { "Sin avisos activos" }

    CollapsibleSettingsCard(
        title = "Recordatorios en el celular",
        summary = remindersSummary,
        expanded = expanded,
        onToggle = onToggleExpanded,
        leadingIcon = Icons.Default.NotificationsActive
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if ((basalReminderEnabled || postMealReminderEnabled) && !hasNotificationPermission) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = warning.container,
                    border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = warning.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Notificaciones bloqueadas en Android",
                                style = MaterialTheme.typography.labelLarge,
                                color = warning.accent
                            )
                        }
                        Text(
                            text = "Activá el permiso de notificaciones para que los avisos puedan sonar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = warning.content
                        )
                        TextButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        ) {
                            Text("Abrir ajustes de notificaciones", color = warning.accent)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Insulina lenta (basal) diaria",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Te avisa a la hora elegida solo si todavía no la marcaste hoy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = basalReminderEnabled,
                    onCheckedChange = { if (enabled) onBasalReminderChange(it) },
                    enabled = enabled
                )
            }

            AnimatedVisibility(visible = basalReminderEnabled) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Hora del aviso diario:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "${basalHour.toString().padStart(2, '0')}:${basalMinute.toString().padStart(2, '0')} hs",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedButton(
                            onClick = { if (enabled) onOpenTimePicker() },
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cambiar hora")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Control a las 2 horas post-aplicación",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Cuando registrás una dosis, te recuerda medirte 2 horas después",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = postMealReminderEnabled,
                    onCheckedChange = { if (enabled) onPostMealReminderChange(it) },
                    enabled = enabled
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PenRoundingSettingsCard(
    selectedPenStep: PenStep,
    selectedRounding: DoseRoundingMode,
    expanded: Boolean,
    enabled: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectPenStep: (PenStep) -> Unit,
    onSelectRounding: (DoseRoundingMode) -> Unit
) {
    CollapsibleSettingsCard(
        title = "Lapicera y redondeo",
        summary = "${selectedPenStep.label} · ${selectedRounding.label}",
        expanded = expanded,
        onToggle = onToggleExpanded
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Paso de tu lapicera:", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PenStep.entries.forEach { step ->
                    FilterChip(
                        selected = selectedPenStep == step,
                        onClick = { if (enabled) onSelectPenStep(step) },
                        enabled = enabled,
                        label = { Text(step.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Text("Modo de redondeo:", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DoseRoundingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedRounding == mode,
                        onClick = { if (enabled) onSelectRounding(mode) },
                        enabled = enabled,
                        label = { Text(mode.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun SafetySettingsCard(
    maxDoseText: String,
    activeInsulinEnabled: Boolean,
    activeHoursText: String,
    trendAdjustmentEnabled: Boolean,
    exercisePctText: String,
    expanded: Boolean,
    enabled: Boolean,
    fieldColors: TextFieldColors,
    onToggleExpanded: () -> Unit,
    onMaxDoseChange: (String) -> Unit,
    onActiveInsulinChange: (Boolean) -> Unit,
    onActiveHoursChange: (String) -> Unit,
    onTrendAdjustmentChange: (Boolean) -> Unit,
    onExercisePctChange: (String) -> Unit
) {
    val safetySummary = buildString {
        append("Tope ${maxDoseText.ifBlank { "15" }} U")
        append(if (activeInsulinEnabled) " · IOB activa" else " · Sin IOB")
        append(if (trendAdjustmentEnabled) " · Flecha ajusta" else " · Flecha consejo")
    }
    CollapsibleSettingsCard(
        title = "Seguridad, flechas y actividad",
        summary = safetySummary,
        expanded = expanded,
        onToggle = onToggleExpanded
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = maxDoseText,
                onValueChange = { onMaxDoseChange(UnitsFormatter.sanitizeDecimalInput(it)) },
                label = { Text("Tope máximo de aviso por dosis") },
                suffix = { Text("U") },
                enabled = enabled,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Descontar insulina activa",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Desactivado por defecto. Si lo activás, resta el efecto remanente de dosis recientes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = activeInsulinEnabled,
                    onCheckedChange = { if (enabled) onActiveInsulinChange(it) },
                    enabled = enabled
                )
            }

            AnimatedVisibility(visible = activeInsulinEnabled) {
                OutlinedTextField(
                    value = activeHoursText,
                    onValueChange = { onActiveHoursChange(UnitsFormatter.sanitizeDecimalInput(it)) },
                    label = { Text("Duración de insulina activa") },
                    suffix = { Text("hs") },
                    enabled = enabled,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ajustar dosis por flecha del sensor",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Desactivado por defecto (solo consejos). Si tu diabetólogo lo aprueba, suma o resta unidades de forma conservadora según la flecha y tu sensibilidad (sin apilar si hay insulina activa).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = trendAdjustmentEnabled,
                    onCheckedChange = { if (enabled) onTrendAdjustmentChange(it) },
                    enabled = enabled
                )
            }

            OutlinedTextField(
                value = exercisePctText,
                onValueChange = { onExercisePctChange(it.filter(Char::isDigit).take(2)) },
                label = { Text("Reducción al hacer actividad física") },
                suffix = { Text("%") },
                enabled = enabled,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun BackupSettingsCard(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    CollapsibleSettingsCard(
        title = "Copia de seguridad local",
        summary = "Exportar o restaurar archivo .json",
        expanded = expanded,
        onToggle = onToggleExpanded
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Guardá o restaurá un archivo .json con tus ajustes, comidas frecuentes e historial completo por si cambiás de celular.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar")
                }
                OutlinedButton(
                    onClick = onImport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar")
                }
            }
        }
    }
}

@Composable
internal fun UpdatesSettingsCard(
    currentVersionName: String,
    updateState: AppUpdateUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAutoCheckWifiChange: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onOpenAvailableUpdate: () -> Unit
) {
    val summary = when {
        updateState.availableUpdate != null ->
            "Nueva v${updateState.availableUpdate.versionName} disponible"
        updateState.autoCheckOnWifi ->
            "v$currentVersionName · Aviso automático con Wi-Fi"
        else ->
            "v$currentVersionName · Chequeo manual"
    }
    CollapsibleSettingsCard(
        title = "Actualizaciones de la app",
        summary = summary,
        expanded = expanded,
        onToggle = onToggleExpanded,
        leadingIcon = Icons.Default.SystemUpdate
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buscar al abrir solo con Wi-Fi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "En segundo plano y sin bloquear la app. Ningún dato de salud sale del celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = updateState.autoCheckOnWifi,
                    onCheckedChange = onAutoCheckWifiChange
                )
            }

            val isChecking = updateState.manualCheckStatus is ManualUpdateCheckStatus.Checking
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCheckNow,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscando...")
                    } else {
                        Text("Buscar actualizaciones")
                    }
                }
                updateState.availableUpdate?.let { available ->
                    Button(
                        onClick = onOpenAvailableUpdate,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Ver v${available.versionName}")
                    }
                }
            }

            val statusMessage = when (val status = updateState.manualCheckStatus) {
                ManualUpdateCheckStatus.Idle,
                ManualUpdateCheckStatus.Checking -> null
                ManualUpdateCheckStatus.UpToDate ->
                    "Ya tenés la última versión instalada (v$currentVersionName)."
                is ManualUpdateCheckStatus.Available ->
                    "Se encontró MonoGluco v${status.update.versionName}."
                ManualUpdateCheckStatus.Offline ->
                    "Sin conexión a internet en este momento."
                is ManualUpdateCheckStatus.Error ->
                    status.message
            }
            if (statusMessage != null) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (updateState.manualCheckStatus is ManualUpdateCheckStatus.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BasalTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir hora del aviso") },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) {
                Text("Aceptar")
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
internal fun ImportBackupConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Restaurar copia de seguridad?") },
        text = {
            Text("Se reemplazarán tus parámetros, comidas frecuentes e historial actual por los datos del archivo elegido.")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Restaurar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
