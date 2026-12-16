package com.monogluco.app.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class HistoryStatusFilter(val label: String) {
    ALL("Todos"),
    LOW("Bajas"),
    IN_RANGE("En rango"),
    HIGH("Altas"),
    WITH_NOTE("Con nota")
}

private val HISTORY_QUICK_NOTES = listOf(
    "Desayuno",
    "Almuerzo",
    "Merienda",
    "Cena",
    "Afuera",
    "Corrección"
)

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
    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var statusFilter by rememberSaveable { mutableStateOf(HistoryStatusFilter.ALL) }

    val zone = ZoneId.systemDefault()
    val displayedRecords = remember(state.records, statusFilter, state.parameters.normalRangeMinMgDl, state.parameters.normalRangeMaxMgDl) {
        when (statusFilter) {
            HistoryStatusFilter.ALL -> state.records
            HistoryStatusFilter.LOW -> state.records.filter { it.glucoseMgDl < state.parameters.normalRangeMinMgDl }
            HistoryStatusFilter.IN_RANGE -> state.records.filter {
                it.glucoseMgDl in state.parameters.normalRangeMinMgDl..state.parameters.normalRangeMaxMgDl
            }
            HistoryStatusFilter.HIGH -> state.records.filter { it.glucoseMgDl > state.parameters.normalRangeMaxMgDl }
            HistoryStatusFilter.WITH_NOTE -> state.records.filter { it.note.isNotBlank() }
        }
    }
    val groupedByDay = remember(displayedRecords) {
        displayedRecords.groupBy { rec ->
            Instant.ofEpochMilli(rec.timestampEpochMillis).atZone(zone).toLocalDate()
        }
    }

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

                // Selector de período (7 días / 14 días / 30 días / Todo)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                        onSharePdf = {
                            scope.launch {
                                isExporting = true
                                HistoryReportExporter.sharePdfReport(
                                    context = context,
                                    records = state.records,
                                    stats = state.stats,
                                    params = state.parameters,
                                    period = state.selectedPeriod,
                                    lastBasalTimestamp = state.lastBasalTimestamp
                                ).onFailure {
                                    snackbarHostState.showSnackbar("No se pudo generar el PDF")
                                }
                                isExporting = false
                            }
                        },
                        onOpenPdf = {
                            scope.launch {
                                isExporting = true
                                HistoryReportExporter.createPdfForPreview(
                                    context = context,
                                    records = state.records,
                                    stats = state.stats,
                                    params = state.parameters,
                                    period = state.selectedPeriod,
                                    lastBasalTimestamp = state.lastBasalTimestamp
                                ).onSuccess { file ->
                                    previewPdfFile = file
                                }.onFailure {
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

                // Gráfico interactivo de evolución en Canvas con banda de rango normal y promedio
                if (state.stats.chartPoints.size >= 2) {
                    item {
                        GlucoseTrendChartCard(
                            points = state.stats.chartPoints,
                            normalMin = state.parameters.normalRangeMinMgDl,
                            normalMax = state.parameters.normalRangeMaxMgDl,
                            averageGlucoseMgDl = state.stats.averageGlucoseMgDl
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
                // Filtros rápidos por estado / nota sobre la lista del período
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Controles registrados (${displayedRecords.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HistoryStatusFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = statusFilter == filter,
                                    onClick = { statusFilter = filter },
                                    label = { Text(filter.label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }

                if (displayedRecords.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No hay registros con el filtro \"${statusFilter.label}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { statusFilter = HistoryStatusFilter.ALL }) {
                                    Text("Ver todos")
                                }
                            }
                        }
                    }
                } else {
                    groupedByDay.forEach { (day, dayRecords) ->
                        item(key = "day_header_$day") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDayGroupHeader(day, zone),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${dayRecords.size} ${if (dayRecords.size == 1) "control" else "controles"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(dayRecords, key = { it.id }) { record ->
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
        }
    }

    previewPdfFile?.let { file ->
        PdfPreviewDialog(
            pdfFile = file,
            onDismiss = { previewPdfFile = null },
            onShare = { target ->
                HistoryReportExporter.shareExistingPdf(context, target).onFailure {
                    scope.launch {
                        snackbarHostState.showSnackbar("No se pudo compartir el PDF")
                    }
                }
            }
        )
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
private fun ChartLegendDot(color: Color, label: String) {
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

@OptIn(ExperimentalLayoutApi::class)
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
private fun HistoryStatsCard(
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
                        shape = RoundedCornerShape(14.dp)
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
private fun ClinicalMetricTile(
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

private val CHART_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

private val CHART_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private val DAY_GROUP_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE dd/MM", Locale("es", "AR"))

private fun formatDayGroupHeader(day: java.time.LocalDate, zone: ZoneId): String {
    val today = java.time.LocalDate.now(zone)
    return when (day) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> day.format(DAY_GROUP_FORMATTER).replaceFirstChar { it.uppercaseChar() }
    }
}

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
