package com.monogluco.app.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.WarningAmberContainer

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val params by viewModel.parameters.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var isEditUnlocked by remember { mutableStateOf(false) }

    var minNormalText by remember(params) { mutableStateOf(params.normalRangeMinMgDl.toString()) }
    var maxNormalText by remember(params) { mutableStateOf(params.normalRangeMaxMgDl.toString()) }
    var targetText by remember(params) { mutableStateOf(params.targetGlucoseMgDl.toString()) }
    var isfText by remember(params) { mutableStateOf(params.sensitivityFactorMgDlPerUnit.toString()) }
    var carbRatioText by remember(params) { mutableStateOf(params.carbRatioGramsPerUnit.toString()) }
    var maxDoseText by remember(params) { mutableStateOf(UnitsFormatter.format(params.maxSafeDoseUnits)) }
    var activeHoursText by remember(params) { mutableStateOf(UnitsFormatter.format(params.activeInsulinDurationHours)) }
    var exercisePctText by remember(params) { mutableStateOf(params.exerciseReductionPercent.toString()) }
    var selectedPenStep by remember(params) { mutableStateOf(params.penStepUnits) }
    var selectedRounding by remember(params) { mutableStateOf(params.roundingMode) }

    val parsedMin = minNormalText.toIntOrNull()
    val parsedMax = maxNormalText.toIntOrNull()
    val rangeError = if (parsedMin != null && parsedMax != null && parsedMax <= parsedMin) {
        "El máximo del rango normal debe ser mayor que el mínimo."
    } else {
        null
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Ajustes de insulina",
                style = MaterialTheme.typography.headlineSmall
            )

            // Switch candado anti-cambios accidentales
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isEditUnlocked) WarningAmberContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isEditUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isEditUnlocked) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                        Column {
                            Text(
                                text = if (isEditUnlocked) "Edición habilitada" else "Parámetros protegidos",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Activá este switch cuando el médico te ajuste valores",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isEditUnlocked,
                        onCheckedChange = { isEditUnlocked = it }
                    )
                }
            }

            // Rango de glucosa normal en sangre
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Rango de glucosa normal", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Debajo del mínimo dispara alerta de hipoglucemia (0 U); arriba del máximo calcula corrección.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = minNormalText,
                            onValueChange = { minNormalText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Mínimo") },
                            suffix = { Text("mg/dL") },
                            enabled = isEditUnlocked,
                            singleLine = true,
                            isError = rangeError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxNormalText,
                            onValueChange = { maxNormalText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Máximo") },
                            suffix = { Text("mg/dL") },
                            enabled = isEditUnlocked,
                            singleLine = true,
                            isError = rangeError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rangeError != null) {
                        Text(
                            text = rangeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Parámetros principales de insulina
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Fórmula principal", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Glucemia objetivo deseada") },
                        suffix = { Text("mg/dL") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = isfText,
                        onValueChange = { isfText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Factor de sensibilidad (cuánto baja 1 U)") },
                        suffix = { Text("mg/dL") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = carbRatioText,
                        onValueChange = { carbRatioText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Ratio de carbohidratos (gramos por 1 U)") },
                        suffix = { Text("g/U") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Lapicera y redondeo
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Lapicera y redondeo", style = MaterialTheme.typography.titleMedium)

                    Text("Paso de tu lapicera:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PenStep.entries.forEach { step ->
                            FilterChip(
                                selected = selectedPenStep == step,
                                onClick = { if (isEditUnlocked) selectedPenStep = step },
                                enabled = isEditUnlocked,
                                label = { Text(step.label) }
                            )
                        }
                    }

                    Text("Modo de redondeo:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DoseRoundingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedRounding == mode,
                                onClick = { if (isEditUnlocked) selectedRounding = mode },
                                enabled = isEditUnlocked,
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }

            // Límites de seguridad y actividad
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Seguridad y actividad", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = maxDoseText,
                        onValueChange = { maxDoseText = it },
                        label = { Text("Tope máximo de aviso por dosis") },
                        suffix = { Text("U") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = activeHoursText,
                        onValueChange = { activeHoursText = it },
                        label = { Text("Duración de insulina activa") },
                        suffix = { Text("hs") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = exercisePctText,
                        onValueChange = { exercisePctText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Reducción al hacer actividad física") },
                        suffix = { Text("%") },
                        enabled = isEditUnlocked,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.saveParameters(
                        normalRangeMin = parsedMin ?: params.normalRangeMinMgDl,
                        normalRangeMax = parsedMax ?: params.normalRangeMaxMgDl,
                        targetGlucose = targetText.toIntOrNull() ?: params.targetGlucoseMgDl,
                        sensitivityFactor = isfText.toIntOrNull() ?: params.sensitivityFactorMgDlPerUnit,
                        carbRatio = carbRatioText.toIntOrNull() ?: params.carbRatioGramsPerUnit,
                        maxSafeDose = maxDoseText.replace(',', '.').toDoubleOrNull() ?: params.maxSafeDoseUnits,
                        penStep = selectedPenStep,
                        roundingMode = selectedRounding,
                        activeInsulinHours = activeHoursText.replace(',', '.').toDoubleOrNull()
                            ?: params.activeInsulinDurationHours,
                        exerciseReductionPercent = exercisePctText.toIntOrNull()
                            ?: params.exerciseReductionPercent
                    )
                    isEditUnlocked = false
                },
                enabled = isEditUnlocked && rangeError == null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Guardar parámetros")
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Aviso importante: MonoGluco es una herramienta personal de apoyo para evitar cuentas a mano. Todos los parámetros deben coincidir siempre con las indicaciones de tu médico diabetólogo.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
