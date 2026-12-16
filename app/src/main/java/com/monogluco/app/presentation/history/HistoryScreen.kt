package com.monogluco.app.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseChartPoint
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.MomentPatternStats
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.highDoseStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import com.monogluco.app.presentation.theme.warningStatusColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDeleteRecord by remember { mutableStateOf<DoseRecord?>(null) }
    var editingRecord by remember { mutableStateOf<DoseRecord?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val safe = safeStatusColors()
    val danger = dangerStatusColors()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onTimeTick()
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Historial y resumen",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tus controles, tendencia, patrones por horario y reporte listo para el diabetólogo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Selector de período (7 días / 30 días / Todo)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryPeriodFilter.entries.forEach { period ->
                        FilterChip(
                            selected = state.selectedPeriod == period,
                            onClick = { viewModel.onPeriodSelected(period) },
                            label = { Text(period.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Tarjeta de estadísticas + botones de exportación
            if (state.stats.totalControls > 0) {
                item {
                    HistoryStatsCard(
                        stats = state.stats,
                        normalMin = state.parameters.normalRangeMinMgDl,
                        normalMax = state.parameters.normalRangeMaxMgDl,
                        isExporting = isExporting,
                        onExportPdf = {
                            scope.launch {
                                isExporting = true
                                HistoryReportExporter.sharePdfReport(
                                    context = context,
                                    records = state.records,
                                    stats = state.stats,
                                    params = state.parameters,
                                    period = state.selectedPeriod
                                ).onFailure {
                                    snackbarHostState.showSnackbar("No se pudo generar el PDF")
                                }
                                isExporting = false
                            }
                        },
                        onExportCsv = {
                            scope.launch {
                                isExporting = true
                                HistoryReportExporter.shareCsvReport(
                                    context = context,
                                    records = state.records,
                                    params = state.parameters
                                ).onFailure {
                                    snackbarHostState.showSnackbar("No se pudo generar el archivo CSV")
                                }
                                isExporting = false
                            }
                        }
                    )
                }

                // Gráfico liviano de tendencia en Canvas con banda de rango normal
                if (state.stats.chartPoints.size >= 2) {
                    item {
                        GlucoseTrendChartCard(
                            points = state.stats.chartPoints,
                            normalMin = state.parameters.normalRangeMinMgDl,
                            normalMax = state.parameters.normalRangeMaxMgDl
                        )
                    }
                }

                // Patrones por momento del día (Madrugada / Mañana / Tarde / Noche)
                if (state.stats.momentPatterns.any { it.count > 0 }) {
                    item {
                        MomentPatternsCard(
                            patterns = state.stats.momentPatterns,
                            normalMin = state.parameters.normalRangeMinMgDl,
                            normalMax = state.parameters.normalRangeMaxMgDl
                        )
                    }
                }
            }

            state.lastBasalTimestamp?.let { basalTs ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, safe.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Última insulina lenta (basal): ${formatDateTime(basalTs)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (state.records.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Sin controles en este período",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Cuando calcules tu dosis y toques \"Registrar aplicación\", va a aparecer acá.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.records, key = { it.id }) { record ->
                    HistoryRecordCard(
                        record = record,
                        normalMin = state.parameters.normalRangeMinMgDl,
                        normalMax = state.parameters.normalRangeMaxMgDl,
                        onRequestEdit = { editingRecord = record },
                        onRequestDelete = { pendingDeleteRecord = record }
                    )
                }
            }
        }
    }

    editingRecord?.let { target ->
        EditDoseRecordDialog(
            record = target,
            penStepUnits = state.parameters.penStepUnits.stepUnits,
            onDismiss = { editingRecord = null },
            onSave = { updated ->
                viewModel.updateRecord(updated)
                editingRecord = null
                scope.launch {
                    snackbarHostState.showSnackbar("Control actualizado")
                }
            }
        )
    }

    pendingDeleteRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecord = null },
            title = { Text("¿Eliminar este control?") },
            text = {
                Text(
                    "Se borrará el registro de ${target.glucoseMgDl} mg/dL (${UnitsFormatter.format(target.appliedUnits)} U) del ${formatDateTime(target.timestampEpochMillis)}."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRecord(target.id)
                        pendingDeleteRecord = null
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Registro eliminado",
                                actionLabel = "Deshacer",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.restoreRecord(target)
                            }
                        }
                    }
                ) {
                    Text("Eliminar", color = danger.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecord = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun GlucoseTrendChartCard(
    points: List<GlucoseChartPoint>,
    normalMin: Int,
    normalMax: Int
) {
    val safe = safeStatusColors()
    val danger = dangerStatusColors()
    val high = highDoseStatusColors()
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val guideColor = safe.accent.copy(alpha = 0.55f)

    val minVal = minOf(points.minOf { it.glucoseMgDl }, normalMin - 20).coerceAtLeast(30)
    val maxVal = maxOf(points.maxOf { it.glucoseMgDl }, normalMax + 40)
    val span = (maxVal - minVal).coerceAtLeast(40).toFloat()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.height(140.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$maxVal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$normalMax",
                        style = MaterialTheme.typography.labelSmall,
                        color = safe.accent
                    )
                    Text(
                        text = "$normalMin",
                        style = MaterialTheme.typography.labelSmall,
                        color = safe.accent
                    )
                    Text(
                        text = "$minVal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp)
                        .semantics {
                            contentDescription =
                                "Gráfico de tendencia de ${points.size} controles entre $minVal y $maxVal mg/dL, con banda verde de rango normal $normalMin a $normalMax"
                        }
                ) {
                    val padY = 10f
                    val plotH = (size.height - padY * 2).coerceAtLeast(1f)
                    val plotW = (size.width - 16f).coerceAtLeast(1f)

                    fun yFor(glucose: Int): Float {
                        val norm = ((glucose - minVal).toFloat() / span).coerceIn(0f, 1f)
                        return padY + plotH * (1f - norm)
                    }

                    // Banda de rango normal
                    val topNormalY = yFor(normalMax)
                    val bottomNormalY = yFor(normalMin)
                    drawRect(
                        color = safe.accent.copy(alpha = 0.14f),
                        topLeft = Offset(0f, topNormalY),
                        size = Size(size.width, (bottomNormalY - topNormalY).coerceAtLeast(2f))
                    )

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, topNormalY),
                        end = Offset(size.width, topNormalY),
                        strokeWidth = 1.6f,
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, bottomNormalY),
                        end = Offset(size.width, bottomNormalY),
                        strokeWidth = 1.6f,
                        pathEffect = dashEffect
                    )

                    val stepX = if (points.size > 1) plotW / (points.size - 1) else 0f
                    val path = Path()
                    val coords = points.mapIndexed { idx, pt ->
                        Offset(8f + idx * stepX, yFor(pt.glucoseMgDl))
                    }
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )

                    coords.forEachIndexed { idx, pt ->
                        val g = points[idx].glucoseMgDl
                        val dotColor = when {
                            g < normalMin -> danger.accent
                            g <= normalMax -> safe.accent
                            else -> high.accent
                        }
                        drawCircle(color = dotColor, radius = 5.5f, center = pt)
                    }
                }
            }
        }
    }
}

@Composable
private fun MomentPatternsCard(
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
private fun EditDoseRecordDialog(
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
                    IconButton(
                        onClick = { appliedUnits = (appliedUnits - penStepUnits).coerceAtLeast(0.0) },
                        enabled = appliedUnits > 0.0
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar $stepLabel unidades")
                    }
                    Text(
                        text = "${UnitsFormatter.format(appliedUnits)} U",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.width(96.dp),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { appliedUnits = (appliedUnits + penStepUnits).coerceAtMost(60.0) }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar $stepLabel unidades")
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(80) },
                    label = { Text("Nota (opcional)") },
                    placeholder = { Text("Ej: cena afuera, corrección") },
                    singleLine = true,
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
private fun HistoryStatsCard(
    stats: HistoryStats,
    normalMin: Int,
    normalMax: Int,
    isExporting: Boolean,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit
) {
    val safe = safeStatusColors()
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
                    Text(
                        text = "${stats.inRangePercent}% en tu rango",
                        style = MaterialTheme.typography.headlineSmall,
                        color = safe.accent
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportPdf,
                    enabled = !isExporting,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reporte PDF")
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = !isExporting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV")
                }
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(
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
                    text = "${UnitsFormatter.format(record.appliedUnits)} ${UnitsFormatter.unitWord(record.appliedUnits)} aplicadas",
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

private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM · HH:mm")

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun formatDateTime(epochMillis: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val today = java.time.LocalDate.now(zone)
    return when (dateTime.toLocalDate()) {
        today -> "Hoy · ${dateTime.format(TIME_FORMATTER)}"
        today.minusDays(1) -> "Ayer · ${dateTime.format(TIME_FORMATTER)}"
        else -> dateTime.format(DATE_TIME_FORMATTER)
    }
}
