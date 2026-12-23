package com.monogluco.app.presentation.calculator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.usecase.CalculateBolusUseCase
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.highDoseStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors

@Composable
internal fun StepNumberBadge(number: String) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlucoseInputStepCard(
    glucoseInput: String,
    selectedTrend: GlucoseTrend?,
    trendAdjustmentEnabled: Boolean,
    normalMin: Int,
    normalMax: Int,
    target: Int,
    isf: Int,
    carbRatio: Int,
    onGlucoseChanged: (String) -> Unit,
    onClear: () -> Unit,
    onSelectTrend: (GlucoseTrend) -> Unit,
    hasDraftData: Boolean,
    onResetAll: () -> Unit,
    onDone: () -> Unit
) {
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val safe = safeStatusColors()
    val high = highDoseStatusColors()

    val numeric = glucoseInput.toIntOrNull()
    val statusPill: Pair<String, Pair<Color, Color>>? = when {
        numeric == null -> null
        glucoseInput.length == 1 && numeric in 1..9 -> null
        numeric < CalculateBolusUseCase.MIN_VALID_GLUCOSE || numeric > CalculateBolusUseCase.MAX_VALID_GLUCOSE ->
            "Revisar" to (warning.container to warning.accent)
        numeric < normalMin -> "Baja" to (danger.container to danger.accent)
        numeric <= normalMax -> "En tu rango" to (safe.container to safe.accent)
        numeric >= normalMax + CalculateBolusUseCase.VERY_HIGH_WORRIED_DELTA_MG_DL ->
            "Muy alta" to (danger.container to danger.accent)
        numeric >= normalMax + CalculateBolusUseCase.HIGH_WORRIED_DELTA_MG_DL ->
            "Un poco alta" to (warning.container to warning.accent)
        else -> "Arriba del rango" to (high.container to high.content)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepNumberBadge("1")
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "¿En cuánto estás ahora?",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (statusPill != null) {
                    val (label, colors) = statusPill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.first
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.second,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = glucoseInput,
                onValueChange = onGlucoseChanged,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Ej: 220",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                },
                suffix = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "mg/dL",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                trailingIcon = {
                    if (glucoseInput.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar valor")
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            TrendArrowSelector(
                selectedTrend = selectedTrend,
                trendAdjustmentEnabled = trendAdjustmentEnabled,
                onSelectTrend = onSelectTrend
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniInfoChip("Rango $normalMin–$normalMax")
                MiniInfoChip("Meta $target")
                MiniInfoChip("1 U = -$isf / ${carbRatio}g")
            }

            AnimatedVisibility(visible = hasDraftData) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    Surface(
                        onClick = onResetAll,
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Limpiar todo",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
internal fun TrendArrowSelector(
    selectedTrend: GlucoseTrend?,
    trendAdjustmentEnabled: Boolean,
    onSelectTrend: (GlucoseTrend) -> Unit
) {
    val safe = safeStatusColors()
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val haptic = LocalHapticFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tendencia del sensor (opcional)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (trendAdjustmentEnabled) "Ajusta dosis" else "Solo consejos",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlucoseTrend.entries.forEach { trend ->
                val isSelected = selectedTrend == trend
                val (selectedBg, selectedAccent) = when (trend) {
                    GlucoseTrend.FALLING_FAST -> danger.container to danger.accent
                    GlucoseTrend.FALLING, GlucoseTrend.RISING_FAST -> warning.container to warning.accent
                    GlucoseTrend.STABLE -> safe.container to safe.accent
                    GlucoseTrend.RISING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                }
                val icon = when (trend) {
                    GlucoseTrend.RISING_FAST -> Icons.Rounded.ArrowUpward
                    GlucoseTrend.RISING -> Icons.Rounded.NorthEast
                    GlucoseTrend.STABLE -> Icons.AutoMirrored.Rounded.ArrowForward
                    GlucoseTrend.FALLING -> Icons.Rounded.SouthEast
                    GlucoseTrend.FALLING_FAST -> Icons.Rounded.ArrowDownward
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTrend(trend)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .semantics {
                            contentDescription = "${trend.label} (${trend.symbol})"
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) selectedBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) selectedAccent else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = "${trend.label} (${trend.symbol})",
                            tint = if (isSelected) selectedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (selectedTrend != null) {
            val (pillBg, pillFg) = when (selectedTrend) {
                GlucoseTrend.FALLING_FAST -> danger.container to danger.accent
                GlucoseTrend.FALLING, GlucoseTrend.RISING_FAST -> warning.container to warning.accent
                GlucoseTrend.STABLE -> safe.container to safe.accent
                GlucoseTrend.RISING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pillBg
            ) {
                Text(
                    text = "${selectedTrend.symbol} ${selectedTrend.label} · ${selectedTrend.rateDescription}",
                    style = MaterialTheme.typography.labelMedium,
                    color = pillFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}


@Composable
internal fun MiniInfoChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
