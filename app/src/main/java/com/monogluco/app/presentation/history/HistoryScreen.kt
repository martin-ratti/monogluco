package com.monogluco.app.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.dangerStatusColors
import com.monogluco.app.presentation.theme.safeStatusColors
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId

private enum class HistoryStatusFilter(val label: String) {
    ALL("Todos"),
    LOW("Bajas"),
    IN_RANGE("En rango"),
    HIGH("Altas"),
    WITH_NOTE("Con nota")
}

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
