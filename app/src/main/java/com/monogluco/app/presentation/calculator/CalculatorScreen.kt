package com.monogluco.app.presentation.calculator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.components.MonkeyAvatarCard
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DangerRedContainer
import com.monogluco.app.presentation.theme.DoseBlue
import com.monogluco.app.presentation.theme.DoseBlueContainer
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.SafeGreenContainer
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.WarningAmberContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CalculatorEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Check diario rápido de insulina lenta (basal)
            BasalDailyCard(
                isAppliedToday = state.isBasalAppliedToday,
                appliedTimeLabel = state.lastBasalTimeLabel,
                onToggle = viewModel::onToggleBasalToday
            )

            // Banner de insulina activa (IOB)
            AnimatedVisibility(visible = state.activeInsulinUnits > 0.05) {
                ActiveInsulinBanner(
                    activeInsulinUnits = state.activeInsulinUnits,
                    windowHours = state.parameters.activeInsulinDurationHours
                )
            }

            // Avatar interactivo del monito
            MonkeyAvatarCard(
                mood = state.calculation.mood,
                message = state.calculation.monkeyMessage,
                isVoiceMuted = state.parameters.isVoiceMuted,
                onToggleMute = viewModel::onToggleVoiceMute
            )

            // Ingreso de glucemia actual
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "¿En cuánto estás ahora?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.glucoseInput,
                        onValueChange = viewModel::onGlucoseChanged,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Ej: 250") },
                        suffix = { Text("mg/dL", fontWeight = FontWeight.SemiBold) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            if (state.glucoseInput.isNotEmpty()) {
                                IconButton(onClick = viewModel::onClearGlucose) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar valor")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rango normal: ${state.parameters.normalRangeMinMgDl}–${state.parameters.normalRangeMaxMgDl} mg/dL · Objetivo: ${state.parameters.targetGlucoseMgDl} · 1 U = -${state.parameters.sensitivityFactorMgDlPerUnit} mg/dL o ${state.parameters.carbRatioGramsPerUnit} g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Selector rápido de comidas frecuentes
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "¿Vas a comer algo?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tocá tus comidas frecuentes para sumarlas sin hacer cuentas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.availableMeals.forEach { meal ->
                            val isSelected = state.selectedMeals.any { it.preset.id == meal.id }
                            val mealUnits = meal.effectiveUnits(state.parameters.carbRatioGramsPerUnit)
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onToggleMeal(meal) },
                                label = {
                                    Text("${meal.emoji} ${meal.name} (+${UnitsFormatter.format(mealUnits)} U)")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    // Selector de tamaño de porción para cada comida seleccionada
                    AnimatedVisibility(visible = state.selectedMeals.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider()
                            Text(
                                text = "Tamaño de la porción:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            state.selectedMeals.forEach { selected ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${selected.preset.emoji} ${selected.preset.name} (+${
                                            UnitsFormatter.format(
                                                selected.unitsFor(state.parameters.carbRatioGramsPerUnit)
                                            )
                                        } U)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PortionSize.entries.forEach { size ->
                                            FilterChip(
                                                selected = selected.portionSize == size,
                                                onClick = {
                                                    viewModel.onMealPortionChanged(selected.preset.id, size)
                                                },
                                                label = { Text(size.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    // Extra manual rápido (por ej. un postre fuera de lista)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Extra manual de comida",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Por si sumás un postre o algo fuera de la lista",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.onAdjustManualExtraUnits(-0.5) },
                                enabled = state.manualExtraUnits > 0.0
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Restar 0.5 unidades")
                            }
                            Text(
                                text = "+${UnitsFormatter.format(state.manualExtraUnits)} U",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.width(62.dp),
                                textAlign = TextAlign.Center
                            )
                            IconButton(onClick = { viewModel.onAdjustManualExtraUnits(0.5) }) {
                                Icon(Icons.Default.Add, contentDescription = "Sumar 0.5 unidades")
                            }
                        }
                    }
                }
            }

            // Switch de actividad física
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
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
                            imageVector = Icons.Default.DirectionsWalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Después voy a caminar / entrenar",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Reduce la dosis un ${state.parameters.exerciseReductionPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = state.isExercisePlanned,
                        onCheckedChange = viewModel::onToggleExercise
                    )
                }
            }

            // Tarjeta de Resultado + Desglose
            ResultSummaryCard(
                result = state.calculation,
                normalRangeMinMgDl = state.parameters.normalRangeMinMgDl,
                onRegisterDose = viewModel::onRegisterDose
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BasalDailyCard(
    isAppliedToday: Boolean,
    appliedTimeLabel: String?,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = if (isAppliedToday) SafeGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAppliedToday) SafeGreen.copy(alpha = 0.4f) else Color.Transparent
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (isAppliedToday) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isAppliedToday) SafeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isAppliedToday) {
                            "Insulina lenta (basal) de hoy aplicada"
                        } else {
                            "¿Ya te pusiste la lenta (basal) hoy?"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAppliedToday) SafeGreen else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isAppliedToday && appliedTimeLabel != null) {
                            "Registrada a las $appliedTimeLabel hs (tocá para desmarcar)"
                        } else {
                            "Tocá acá para marcarla y no dudar después"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveInsulinBanner(
    activeInsulinUnits: Double,
    windowHours: Double
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarningAmberContainer,
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f))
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
                tint = WarningAmber
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Insulina activa estimada: ${UnitsFormatter.format(activeInsulinUnits)} U",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarningAmber
                )
                Text(
                    text = "Todavía tenés dosis haciendo efecto (ventana de ${UnitsFormatter.format(windowHours)} hs). Se descuenta sola para evitar bajones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF5A3700)
                )
            }
        }
    }
}

@Composable
private fun ResultSummaryCard(
    result: BolusCalculationResult,
    normalRangeMinMgDl: Int,
    onRegisterDose: () -> Unit
) {
    when (result) {
        BolusCalculationResult.WaitingInput -> {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Ingresá tu glucemia arriba para ver la dosis sugerida y el desglose completo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is BolusCalculationResult.InvalidInput -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = WarningAmberContainer)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Freno de seguridad activado",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarningAmber
                        )
                        Text(
                            text = "Por precaución solo calculamos valores entre 20 y 600 mg/dL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5A3700)
                        )
                    }
                }
            }
        }

        is BolusCalculationResult.HypoglycemiaAlert -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DangerRedContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "0 U — Alerta de Hipoglucemia",
                            style = MaterialTheme.typography.titleMedium,
                            color = DangerRed
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No te apliques insulina con ${result.glucoseMgDl} mg/dL (está debajo de tu mínimo normal de $normalRangeMinMgDl mg/dL). Consumí 15 g de azúcar rápida (jugo, caramelos o agua con azúcar) y volvé a medirte en 15 minutos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF6B1010)
                    )
                }
            }
        }

        is BolusCalculationResult.SuggestedDose -> {
            val cardColor = when {
                result.exceedsMaxSafeDose -> DangerRedContainer
                result.suggestedUnits <= 0.0 -> SafeGreenContainer
                result.hasActiveInsulinWarning -> WarningAmberContainer
                else -> DoseBlueContainer
            }
            val accentColor = when {
                result.exceedsMaxSafeDose -> DangerRed
                result.suggestedUnits <= 0.0 -> SafeGreen
                result.hasActiveInsulinWarning -> WarningAmber
                else -> DoseBlue
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Dosis sugerida",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = UnitsFormatter.format(result.suggestedUnits),
                            style = MaterialTheme.typography.displaySmall,
                            color = accentColor
                        )
                        Text(
                            text = "${UnitsFormatter.unitWord(result.suggestedUnits)} de insulina",
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = accentColor.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Desglose transparente
                    Text(
                        text = "Desglose del cálculo",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF231A12)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BreakdownRow(
                        label = "Corrección (glucemia ${result.glucoseMgDl})",
                        value = signedUnits(result.rawCorrectionUnits)
                    )
                    if (result.rawMealUnits > 0.0) {
                        BreakdownRow(
                            label = "Comidas elegidas",
                            value = "+${UnitsFormatter.format(result.rawMealUnits)} U"
                        )
                    }
                    if (result.activeInsulinSubtractedUnits > 0.0) {
                        BreakdownRow(
                            label = "Insulina activa descontada",
                            value = "-${UnitsFormatter.format(result.activeInsulinSubtractedUnits)} U"
                        )
                    }
                    if (result.exerciseDiscountUnits > 0.0) {
                        BreakdownRow(
                            label = "Descuento por actividad física",
                            value = "-${UnitsFormatter.format(result.exerciseDiscountUnits)} U"
                        )
                    }
                    BreakdownRow(
                        label = "Cálculo exacto antes de redondear",
                        value = "${UnitsFormatter.format(result.unroundedTotalUnits)} U"
                    )

                    if (result.exceedsMaxSafeDose) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Esta dosis supera tu tope máximo seguro configurado. Verificá glucemia y comidas antes de inyectar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF6B1010)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRegisterDose,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) {
                        Text(
                            text = if (result.suggestedUnits > 0.0) {
                                "Registrar aplicación (${UnitsFormatter.format(result.suggestedUnits)} U)"
                            } else {
                                "Guardar control en el historial"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF473A2F)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF231A12)
        )
    }
}

private fun signedUnits(value: Double): String {
    return when {
        value > 0.005 -> "+${UnitsFormatter.format(value)} U"
        value < -0.005 -> "-${UnitsFormatter.format(-value)} U"
        else -> "0 U"
    }
}
