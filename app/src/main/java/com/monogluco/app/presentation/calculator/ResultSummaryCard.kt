package com.monogluco.app.presentation.calculator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.model.SplitDosePlan
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.CalmPlum
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DoseRose
import com.monogluco.app.presentation.theme.LocalIsDarkTheme
import com.monogluco.app.presentation.theme.RoseBright
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResultSummaryCard(
    result: BolusCalculationResult,
    normalRangeMinMgDl: Int,
    penStepUnits: Double,
    penStepLabel: String,
    maxSafeDoseUnits: Double,
    onRegisterDose: (Double?, String) -> Unit,
    onRegisterSplitFirstDose: () -> Unit,
    onRegisterHypoglycemia: (Boolean) -> Unit
) {
    var pendingHighDoseUnits by rememberSaveable { mutableStateOf<Double?>(null) }
    var pendingHighDoseNote by rememberSaveable { mutableStateOf("") }
    var pendingHighDoseIsSplit by rememberSaveable { mutableStateOf(false) }
    var showHighDoseConfirm by rememberSaveable { mutableStateOf(false) }
    var showAdjustDialog by rememberSaveable { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    when (result) {
        is BolusCalculationResult.WaitingInput -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Escribí tu glucemia arriba para ver la dosis sugerida y el desglose paso a paso.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is BolusCalculationResult.InvalidInput -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = warning.container),
                border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = warning.accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Freno de seguridad activado",
                            style = MaterialTheme.typography.titleMedium,
                            color = warning.accent
                        )
                        Text(
                            text = "Por precaución solo calculamos valores entre 20 y 600 mg/dL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = warning.content
                        )
                    }
                }
            }
        }

        is BolusCalculationResult.HypoglycemiaAlert -> {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Assertive },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = danger.container),
                border = BorderStroke(1.2.dp, danger.accent.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = danger.accent,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "0 U — Alerta de Hipoglucemia",
                            style = MaterialTheme.typography.titleMedium,
                            color = danger.accent
                        )
                    }
                    Text(
                        text = "No te apliques insulina con ${result.glucoseMgDl} mg/dL (está debajo de tu mínimo normal de $normalRangeMinMgDl mg/dL). Regla de los 15 minutos: consumí 15 g de azúcar rápida y volvé a medirte en 15 min.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = danger.content
                    )

                    Text(
                        text = "Ejemplos rápidos de 15 g de rescate:",
                        style = MaterialTheme.typography.labelLarge,
                        color = danger.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RescueOptionMiniCard(
                            emoji = "🧃",
                            title = "Medio vaso",
                            detail = "150 ml jugo o gaseosa común",
                            contentColor = danger.content,
                            modifier = Modifier.weight(1f)
                        )
                        RescueOptionMiniCard(
                            emoji = "🍬",
                            title = "3 sobrecitos",
                            detail = "Azúcar común en agua",
                            contentColor = danger.content,
                            modifier = Modifier.weight(1f)
                        )
                        RescueOptionMiniCard(
                            emoji = "🍭",
                            title = "3–4 caramelos",
                            detail = "Masticables (no diet)",
                            contentColor = danger.content,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = { onRegisterHypoglycemia(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = danger.accent,
                            contentColor = if (isDark) Color(0xFF1A1115) else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Guardar baja y avisarme en 15 min",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = { onRegisterHypoglycemia(false) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Solo guardar baja (0 U) en el historial",
                            color = danger.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        is BolusCalculationResult.SuggestedDose -> {
            // Alineado 100% con result.mood para que coincida siempre con el monito
            val (gradient, accentColor) = if (isDark) {
                when {
                    result.exceedsMaxSafeDose -> listOf(Color(0xFF47181D), Color(0xFF2B1518)) to Color(0xFFFF8A80)
                    result.mood == MonkeyMood.VERY_HIGH_WORRIED -> listOf(Color(0xFF4C1C1B), Color(0xFF2D1617)) to Color(0xFFFF8A80)
                    result.mood == MonkeyMood.HIGH_WORRIED || result.mood == MonkeyMood.STACKING_WARNING -> listOf(Color(0xFF422C12), Color(0xFF2B2015)) to Color(0xFFFFB74D)
                    result.mood == MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFF133B2B), Color(0xFF1A2923)) to Color(0xFF6EE7B7)
                    result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> listOf(Color(0xFF341F3D), Color(0xFF251A2B)) to Color(0xFFCE93D8)
                    else -> listOf(Color(0xFF3A1D2B), Color(0xFF281620)) to RoseBright
                }
            } else {
                when {
                    result.exceedsMaxSafeDose -> listOf(Color(0xFFFFD8D8), Color(0xFFFFF1F1)) to DangerRed
                    result.mood == MonkeyMood.VERY_HIGH_WORRIED -> listOf(Color(0xFFFFD8D4), Color(0xFFFFF2F0)) to DangerRed
                    result.mood == MonkeyMood.HIGH_WORRIED || result.mood == MonkeyMood.STACKING_WARNING -> listOf(Color(0xFFFFE9C2), Color(0xFFFFF8E8)) to WarningAmber
                    result.mood == MonkeyMood.HAPPY_IN_RANGE -> listOf(Color(0xFFD6F9E8), Color(0xFFF0FDF6)) to SafeGreen
                    result.mood == MonkeyMood.CALM_SLIGHTLY_HIGH -> listOf(Color(0xFFF3E5F5), Color(0xFFFFF7FC)) to CalmPlum
                    else -> listOf(Color(0xFFFFD6E7), Color(0xFFFFF1F7)) to DoseRose
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.3f)),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(colors = gradient))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Tu dosis sugerida",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Detalle de la cuenta",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            BreakdownRow(
                                label = "Por glucemia (${result.glucoseMgDl} mg/dL)",
                                value = signedUnits(result.rawCorrectionUnits)
                            )
                            if (result.rawMealUnits > 0.0) {
                                BreakdownRow(
                                    label = "Por comidas y extras",
                                    value = "+${UnitsFormatter.format(result.rawMealUnits)} U"
                                )
                            }
                            if (result.activeInsulinSubtractedUnits > 0.0) {
                                BreakdownRow(
                                    label = "Insulina activa descontada",
                                    value = "-${UnitsFormatter.format(result.activeInsulinSubtractedUnits)} U"
                                )
                            }
                            val trend = result.glucoseTrend
                            if (trend != null && trend != GlucoseTrend.STABLE) {
                                when {
                                    abs(result.trendAdjustmentUnits) >= 0.01 -> {
                                        BreakdownRow(
                                            label = "Por tendencia (${trend.symbol} ${trend.label})",
                                            value = signedUnits(result.trendAdjustmentUnits)
                                        )
                                    }
                                    result.isTrendUpwardBlockedByIob -> {
                                        BreakdownRow(
                                            label = "Tendencia (${trend.symbol})",
                                            value = "Sin extra por IOB"
                                        )
                                    }
                                    else -> {
                                        BreakdownRow(
                                            label = "Tendencia (${trend.symbol} ${trend.label})",
                                            value = "Solo aviso"
                                        )
                                    }
                                }
                            }
                            if (result.exerciseDiscountUnits > 0.0) {
                                BreakdownRow(
                                    label = "Descuento por actividad física",
                                    value = "-${UnitsFormatter.format(result.exerciseDiscountUnits)} U"
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            BreakdownRow(
                                label = "Cuenta exacta",
                                value = "${UnitsFormatter.format(result.unroundedTotalUnits)} U"
                            )
                            if (abs(result.unroundedTotalUnits - result.suggestedUnits) >= 0.01) {
                                BreakdownRow(
                                    label = "Redondeo ($penStepLabel)",
                                    value = "${UnitsFormatter.format(result.unroundedTotalUnits)} → ${UnitsFormatter.format(result.suggestedUnits)} U"
                                )
                            }
                        }
                    }

                    if (result.isImpendingHypoglycemia) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = warning.container,
                            border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = warning.accent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Tendencia en baja cerca de tu mínimo: confirmá con pinchazo si sentís síntomas y evitá quedar baja.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = warning.content
                                )
                            }
                        }
                    }

                    val splitPlan = result.splitDosePlan
                    if (splitPlan != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        SplitDosePlanCard(
                            plan = splitPlan,
                            penStepLabel = penStepLabel,
                            accentColor = accentColor
                        )
                    }

                    if (result.exceedsMaxSafeDose) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DangerRed.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Esta dosis supera tu tope máximo configurado. Chequeá glucemia y comidas antes de aplicar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) Color(0xFFFFDAD6) else Color(0xFF7F1D1D)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val splittable = splitPlan?.takeIf { it.isSplittable }
                    Button(
                        onClick = {
                            if (result.exceedsMaxSafeDose) {
                                pendingHighDoseUnits = null
                                pendingHighDoseNote = ""
                                pendingHighDoseIsSplit = splittable != null
                                showHighDoseConfirm = true
                            } else if (splittable != null) {
                                onRegisterSplitFirstDose()
                            } else {
                                onRegisterDose(null, "")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = if (isDark) Color(0xFF1A1115) else Color.White
                        )
                    ) {
                        Text(
                            text = when {
                                splittable != null ->
                                    "Registrar 1.ª mitad (${UnitsFormatter.format(splittable.firstDoseUnits)} U) y avisarme en 1 h 30 min"
                                result.suggestedUnits > 0.0 ->
                                    "Registrar aplicación (${UnitsFormatter.format(result.suggestedUnits)} U)"
                                else ->
                                    "Guardar control en el historial"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                    TextButton(
                        onClick = { showAdjustDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "¿Aplicaste otra cantidad o querés dejar una nota?",
                            color = accentColor,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (showHighDoseConfirm) {
                HighDoseConfirmDialog(
                    unitsToConfirm = pendingHighDoseUnits ?: result.suggestedUnits,
                    maxSafeDoseUnits = maxSafeDoseUnits,
                    onConfirm = {
                        showHighDoseConfirm = false
                        if (pendingHighDoseIsSplit) {
                            pendingHighDoseIsSplit = false
                            onRegisterSplitFirstDose()
                        } else {
                            onRegisterDose(pendingHighDoseUnits, pendingHighDoseNote)
                        }
                    },
                    onDismiss = { showHighDoseConfirm = false }
                )
            }

            if (showAdjustDialog) {
                AdjustDoseDialog(
                    initialSuggestedUnits = result.suggestedUnits,
                    penStepUnits = penStepUnits,
                    maxSafeDoseUnits = maxSafeDoseUnits,
                    onSave = { customUnits, noteText ->
                        showAdjustDialog = false
                        if (customUnits > maxSafeDoseUnits) {
                            pendingHighDoseUnits = customUnits
                            pendingHighDoseNote = noteText
                            pendingHighDoseIsSplit = false
                            showHighDoseConfirm = true
                        } else {
                            onRegisterDose(customUnits, noteText)
                        }
                    },
                    onDismiss = { showAdjustDialog = false }
                )
            }
        }
    }
}

@Composable
internal fun SplitDosePlanCard(
    plan: SplitDosePlan,
    penStepLabel: String,
    accentColor: Color
) {
    val warning = warningStatusColors()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = warning.container,
        border = BorderStroke(1.dp, warning.accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = warning.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Plan dividido (comida muy grasa)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = warning.accent
                )
            }
            if (plan.isSplittable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "1.ª mitad · ${plan.preMealMinutes} min antes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${UnitsFormatter.format(plan.firstDoseUnits)} U",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "2.ª mitad · en 1 h 30 min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${UnitsFormatter.format(plan.secondDoseUnits)} U",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = warning.accent
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Con tu lapicera ($penStepLabel) no se puede partir esta dosis. Aplicá ${UnitsFormatter.format(plan.firstDoseUnits)} U y volvé a medirte a la 1 h 30 min.",
                    style = MaterialTheme.typography.bodySmall,
                    color = warning.content
                )
            }
        }
    }
}


@Composable
internal fun RescueOptionMiniCard(
    emoji: String,
    title: String,
    detail: String,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(text = emoji, fontSize = 20.sp)
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = contentColor.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
internal fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

internal fun signedUnits(value: Double): String {
    return when {
        value > 0.005 -> "+${UnitsFormatter.format(value)} U"
        value < -0.005 -> "-${UnitsFormatter.format(-value)} U"
        else -> "0 U"
    }
}
