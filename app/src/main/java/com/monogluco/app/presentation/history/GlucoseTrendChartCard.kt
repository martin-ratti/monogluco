package com.monogluco.app.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogluco.app.domain.model.GlucoseChartPoint
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.highDoseStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun GlucoseTrendChartCard(
    points: List<GlucoseChartPoint>,
    normalMin: Int,
    normalMax: Int,
    averageGlucoseMgDl: Int
) {
    val safe = safeStatusColors()
    val danger = dangerStatusColors()
    val high = highDoseStatusColors()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val lineColor = MaterialTheme.colorScheme.primary
    val guideColor = safe.accent.copy(alpha = 0.6f)
    val avgLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val textMeasurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current

    val axisStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        color = axisColor
    )
    val normalAxisStyle = axisStyle.copy(
        color = safe.accent,
        fontWeight = FontWeight.Bold
    )

    val rawMin = minOf(points.minOf { it.glucoseMgDl }, normalMin - 20).coerceAtLeast(30)
    val rawMax = maxOf(points.maxOf { it.glucoseMgDl }, normalMax + 40)
    val minVal = (rawMin / 10) * 10
    val maxVal = ((rawMax + 9) / 10) * 10
    val span = (maxVal - minVal).coerceAtLeast(40).toFloat()

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val selectedPoint = selectedIndex?.let { idx -> points.getOrNull(idx) }

    val zone = ZoneId.systemDefault()
    val firstZdt = Instant.ofEpochMilli(points.first().timestampEpochMillis).atZone(zone)
    val lastZdt = Instant.ofEpochMilli(points.last().timestampEpochMillis).atZone(zone)
    val sameDay = firstZdt.toLocalDate() == lastZdt.toLocalDate()
    val xFormatter = if (sameDay) CHART_TIME_FORMATTER else CHART_DATE_FORMATTER

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Evolución de glucemia",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Últimos ${points.size} controles",
                    style = MaterialTheme.typography.labelMedium,
                    color = axisColor
                )
            }

            if (selectedPoint != null) {
                val (pillBg, pillFg) = when {
                    selectedPoint.glucoseMgDl < normalMin -> danger.container to danger.accent
                    selectedPoint.glucoseMgDl <= normalMax -> safe.container to safe.accent
                    else -> high.container to high.accent
                }
                val trendSuffix = selectedPoint.glucoseTrend?.let { " ${it.symbol}" }.orEmpty()
                val activityTag = if (selectedPoint.hadExerciseAdjustment) " · Act. física" else ""
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = pillBg.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, pillFg.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPoint.glucoseMgDl}$trendSuffix mg/dL · ${UnitsFormatter.format(selectedPoint.appliedUnits)} U · ${formatDateTime(selectedPoint.timestampEpochMillis)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = pillFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedPoint.mealSummary.ifBlank { "Control registrado" }}$activityTag",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { selectedIndex = null },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar detalle del punto",
                                tint = pillFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Tocá o deslizá sobre la curva para ver cada control",
                    style = MaterialTheme.typography.labelSmall,
                    color = axisColor
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val leftAxisPx = 36.dp.toPx()
                            val rightPadPx = 12.dp.toPx()
                            val plotW = (size.width - leftAxisPx - rightPadPx).coerceAtLeast(1f)
                            val clampedX = (offset.x - leftAxisPx).coerceIn(0f, plotW)
                            val idx = if (points.size > 1) {
                                ((clampedX / plotW) * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            } else {
                                0
                            }
                            val nextIndex = if (selectedIndex == idx) null else idx
                            if (nextIndex != selectedIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            selectedIndex = nextIndex
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val leftAxisPx = 36.dp.toPx()
                            val rightPadPx = 12.dp.toPx()
                            val plotW = (size.width - leftAxisPx - rightPadPx).coerceAtLeast(1f)
                            val clampedX = (change.position.x - leftAxisPx).coerceIn(0f, plotW)
                            val idx = if (points.size > 1) {
                                ((clampedX / plotW) * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            } else {
                                0
                            }
                            if (selectedIndex != idx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIndex = idx
                            }
                        }
                    }
                    .semantics {
                        contentDescription =
                            "Gráfico interactivo de evolución de ${points.size} controles entre $minVal y $maxVal mg/dL, promedio $averageGlucoseMgDl mg/dL, con banda verde de rango normal $normalMin a $normalMax"
                    }
            ) {
                val leftAxisPx = 36.dp.toPx()
                val rightPadPx = 12.dp.toPx()
                val topPadPx = 10.dp.toPx()
                val bottomAxisPx = 22.dp.toPx()
                val plotLeft = leftAxisPx
                val plotRight = size.width - rightPadPx
                val plotW = (plotRight - plotLeft).coerceAtLeast(1f)
                val plotTop = topPadPx
                val plotBottom = (size.height - bottomAxisPx).coerceAtLeast(plotTop + 1f)
                val plotH = plotBottom - plotTop

                fun yFor(glucose: Int): Float {
                    val norm = ((glucose - minVal).toFloat() / span).coerceIn(0f, 1f)
                    return plotTop + plotH * (1f - norm)
                }

                // Líneas guía sutiles superior e inferior
                drawLine(
                    color = gridColor,
                    start = Offset(plotLeft, yFor(maxVal)),
                    end = Offset(plotRight, yFor(maxVal)),
                    strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                    color = gridColor,
                    start = Offset(plotLeft, yFor(minVal)),
                    end = Offset(plotRight, yFor(minVal)),
                    strokeWidth = 0.8.dp.toPx()
                )

                // Banda de rango normal
                val topNormalY = yFor(normalMax)
                val bottomNormalY = yFor(normalMin)
                drawRect(
                    color = safe.accent.copy(alpha = 0.13f),
                    topLeft = Offset(plotLeft, topNormalY),
                    size = Size(plotW, (bottomNormalY - topNormalY).coerceAtLeast(2.dp.toPx()))
                )

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
                drawLine(
                    color = guideColor,
                    start = Offset(plotLeft, topNormalY),
                    end = Offset(plotRight, topNormalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawLine(
                    color = guideColor,
                    start = Offset(plotLeft, bottomNormalY),
                    end = Offset(plotRight, bottomNormalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )

                // Línea de promedio del período
                val avgY = yFor(averageGlucoseMgDl)
                drawLine(
                    color = avgLineColor,
                    start = Offset(plotLeft, avgY),
                    end = Offset(plotRight, avgY),
                    strokeWidth = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f)
                )

                // Etiquetas Y alineadas exactamente con cada línea horizontal
                val labelGapPx = 4.dp.toPx()
                val minLabelSpacingPx = 18.dp.toPx()
                fun drawYLabel(value: Int, style: androidx.compose.ui.text.TextStyle) {
                    val layout = textMeasurer.measure("$value", style = style)
                    val labelX = (plotLeft - labelGapPx - layout.size.width).coerceAtLeast(0f)
                    val labelY = (yFor(value) - layout.size.height / 2f)
                        .coerceIn(0f, plotBottom - layout.size.height)
                    drawText(layout, topLeft = Offset(labelX, labelY))
                }
                drawYLabel(normalMax, normalAxisStyle)
                drawYLabel(normalMin, normalAxisStyle)
                if (abs(yFor(maxVal) - topNormalY) >= minLabelSpacingPx) {
                    drawYLabel(maxVal, axisStyle)
                }
                if (abs(yFor(minVal) - bottomNormalY) >= minLabelSpacingPx) {
                    drawYLabel(minVal, axisStyle)
                }

                // Puntos y curva Bezier suave (sin overshoot entre extremos)
                val stepX = if (points.size > 1) plotW / (points.size - 1) else 0f
                val coords = points.mapIndexed { idx, pt ->
                    Offset(plotLeft + idx * stepX, yFor(pt.glucoseMgDl))
                }

                val curvePath = Path()
                val fillPath = Path()
                curvePath.moveTo(coords.first().x, coords.first().y)
                fillPath.moveTo(coords.first().x, plotBottom)
                fillPath.lineTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    curvePath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    fillPath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
                fillPath.lineTo(coords.last().x, plotBottom)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                        startY = plotTop,
                        endY = plotBottom
                    )
                )
                drawPath(
                    path = curvePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Guía vertical del punto seleccionado
                selectedIndex?.let { selIdx ->
                    coords.getOrNull(selIdx)?.let { selCoord ->
                        drawLine(
                            color = axisColor.copy(alpha = 0.45f),
                            start = Offset(selCoord.x, plotTop),
                            end = Offset(selCoord.x, plotBottom),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f)
                        )
                    }
                }

                // Puntos escalados en dp con halo del color de superficie
                val haloRadius = if (points.size > 20) 4.2.dp.toPx() else 5.2.dp.toPx()
                val dotRadius = if (points.size > 20) 2.8.dp.toPx() else 3.6.dp.toPx()
                coords.forEachIndexed { idx, pt ->
                    val g = points[idx].glucoseMgDl
                    val dotColor = when {
                        g < normalMin -> danger.accent
                        g <= normalMax -> safe.accent
                        else -> high.accent
                    }
                    if (selectedIndex == idx) {
                        drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 9.5.dp.toPx(), center = pt)
                        drawCircle(color = surfaceColor, radius = 6.8.dp.toPx(), center = pt)
                        drawCircle(color = dotColor, radius = 4.8.dp.toPx(), center = pt)
                    } else {
                        drawCircle(color = surfaceColor, radius = haloRadius, center = pt)
                        drawCircle(color = dotColor, radius = dotRadius, center = pt)
                    }
                }

                // Etiquetas del eje X (inicio, medio, fin)
                val xTextY = plotBottom + 5.dp.toPx()
                val firstLabel = textMeasurer.measure(firstZdt.format(xFormatter), style = axisStyle)
                val lastLabel = textMeasurer.measure(lastZdt.format(xFormatter), style = axisStyle)
                drawText(firstLabel, topLeft = Offset(plotLeft, xTextY))
                drawText(lastLabel, topLeft = Offset(plotRight - lastLabel.size.width, xTextY))

                if (points.size >= 5) {
                    val midZdt = Instant.ofEpochMilli(points[points.size / 2].timestampEpochMillis).atZone(zone)
                    val midLabel = textMeasurer.measure(midZdt.format(xFormatter), style = axisStyle)
                    val midX = plotLeft + (plotW - midLabel.size.width) / 2f
                    val gap = 8.dp.toPx()
                    if (midX > plotLeft + firstLabel.size.width + gap &&
                        midX + midLabel.size.width + gap < plotRight - lastLabel.size.width
                    ) {
                        drawText(midLabel, topLeft = Offset(midX, xTextY))
                    }
                }
            }

            // Mini-leyenda de colores y línea promedio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendDot(color = danger.accent, label = "Baja")
                ChartLegendDot(color = safe.accent, label = "En rango")
                ChartLegendDot(color = high.accent, label = "Alta")
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "⋯ Prom. $averageGlucoseMgDl",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}


@Composable
internal fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


internal val CHART_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

internal val CHART_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
