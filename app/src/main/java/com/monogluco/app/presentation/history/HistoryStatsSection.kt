package com.monogluco.app.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.MomentPatternStats
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.highDoseStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors
import java.util.Locale

@Composable
internal fun MomentPatternsCard(
    patterns: List<MomentPatternStats>,
    normalMin: Int,
    normalMax: Int
) {
    val safe = safeStatusColors()
    val danger = dangerStatusColors()
    val high = highDoseStatusColors()

    val highestSlot = patterns
        .filter { it.count >= 2 && it.averageGlucoseMgDl > normalMax }
        .maxByOrNull { it.averageGlucoseMgDl }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Patrones por momento del día",
                style = MaterialTheme.typography.titleMedium
            )
            patterns.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val tone = when {
                            item.count == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                            item.averageGlucoseMgDl < normalMin -> danger.accent
                            item.averageGlucoseMgDl <= normalMax -> safe.accent
                            else -> high.accent
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = item.moment.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.moment.hoursLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.count == 0) {
                                    Text(
                                        text = "Sin controles",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "${item.averageGlucoseMgDl} mg/dL",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tone
                                    )
                                    Text(
                                        text = "${item.inRangePercent}% en rango · ${item.count} ctrl",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (highestSlot != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "💡 Donde más sube tu promedio es en la ${highestSlot.moment.label} (${highestSlot.averageGlucoseMgDl} mg/dL). Buen dato para llevar al turno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}


@Composable
internal fun HistoryStatsCard(
    stats: HistoryStats,
    normalMin: Int,
    normalMax: Int,
    isExporting: Boolean,
    onSharePdf: () -> Unit,
    onOpenPdf: () -> Unit,
    onExportCsv: () -> Unit
) {
    val safe = safeStatusColors()
    val warning = warningStatusColors()
    val danger = dangerStatusColors()
    val high = highDoseStatusColors()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val tirColor = when {
                        stats.inRangePercent >= 70 -> safe.accent
                        stats.inRangePercent >= 50 -> warning.accent
                        else -> high.accent
                    }
                    Text(
                        text = "${stats.inRangePercent}% en tu rango",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tirColor
                    )
                    Text(
                        text = "Rango configurado: $normalMin–$normalMax mg/dL",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${stats.averageGlucoseMgDl}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "prom. mg/dL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Barra proporcional Baja / En rango / Alta
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(50))
                    .semantics {
                        contentDescription =
                            "Distribución de controles: ${stats.lowPercent}% bajas, ${stats.inRangePercent}% en rango y ${stats.highPercent}% altas"
                    }
            ) {
                if (stats.lowPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(stats.lowPercent.toFloat())
                            .fillMaxHeight()
                            .background(danger.accent)
                    )
                }
                if (stats.inRangePercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(stats.inRangePercent.toFloat())
                            .fillMaxHeight()
                            .background(safe.accent)
                    )
                }
                if (stats.highPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(stats.highPercent.toFloat())
                            .fillMaxHeight()
                            .background(high.accent)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Bajas: ${stats.lowPercent}% (${stats.lowCount})",
                    style = MaterialTheme.typography.labelMedium,
                    color = danger.accent
                )
                Text(
                    text = "En rango: ${stats.inRangePercent}% (${stats.inRangeCount})",
                    style = MaterialTheme.typography.labelMedium,
                    color = safe.accent
                )
                Text(
                    text = "Altas: ${stats.highPercent}% (${stats.highCount})",
                    style = MaterialTheme.typography.labelMedium,
                    color = high.accent
                )
            }

            if (stats.currentInRangeStreak >= 2) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Racha actual: ${stats.currentInRangeStreak} controles seguidos dentro de tu rango",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Métricas clínicas resumidas (HbA1c estimada, Variabilidad CV%, Total insulina)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val gmiValue = stats.estimatedGmiPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                val gmiCaption = if (stats.estimatedGmiPercent != null) "GMI est." else "≥ 14 ctrl"
                ClinicalMetricTile(
                    label = "HbA1c est.",
                    value = gmiValue,
                    caption = gmiCaption,
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                val cvValue = stats.glucoseCvPercent?.let { "$it%" } ?: "—"
                val cvColor = when {
                    stats.glucoseCvPercent == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    stats.glucoseCvPercent <= 36 -> safe.accent
                    else -> warning.accent
                }
                val cvCaption = stats.glucoseStdDevMgDl?.let { "CV · ±$it" } ?: "≥ 3 ctrl"
                ClinicalMetricTile(
                    label = "Variabilidad",
                    value = cvValue,
                    caption = cvCaption,
                    valueColor = cvColor,
                    modifier = Modifier.weight(1f)
                )

                ClinicalMetricTile(
                    label = "Insulina",
                    value = "${UnitsFormatter.format(stats.totalAppliedUnits)} U",
                    caption = "${stats.totalControls} ctrl",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSharePdf,
                        enabled = !isExporting,
                        modifier = Modifier.weight(1.15f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir PDF", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onOpenPdf,
                        enabled = !isExporting,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ver PDF", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = !isExporting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar tabla CSV (Excel)", maxLines = 1)
                }
            }
        }
    }
}


@Composable
internal fun ClinicalMetricTile(
    label: String,
    value: String,
    caption: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
