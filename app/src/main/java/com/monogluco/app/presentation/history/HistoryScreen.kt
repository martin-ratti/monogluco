package com.monogluco.app.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.theme.DangerRed
import com.monogluco.app.presentation.theme.DangerRedContainer
import com.monogluco.app.presentation.theme.DoseBlue
import com.monogluco.app.presentation.theme.DoseBlueContainer
import com.monogluco.app.presentation.theme.SafeGreen
import com.monogluco.app.presentation.theme.SafeGreenContainer
import com.monogluco.app.presentation.theme.WarningAmber
import com.monogluco.app.presentation.theme.WarningAmberContainer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Historial de controles",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Cada vez que registrás una aplicación se guarda automáticamente acá para seguimiento médico.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            state.lastBasalTimestamp?.let { basalTs ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SafeGreenContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Última insulina lenta (basal): ${formatDateTime(basalTs)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SafeGreen,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (state.records.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Todavía no hay registros guardados",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Cuando calcules y toques \"Registrar aplicación\", aparecerá acá.",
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
                    onDelete = { viewModel.deleteRecord(record.id) }
                )
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(
    record: DoseRecord,
    normalMin: Int,
    normalMax: Int,
    onDelete: () -> Unit
) {
    val (badgeBg, badgeFg) = when {
        record.glucoseMgDl < normalMin -> DangerRedContainer to DangerRed
        record.glucoseMgDl <= normalMax -> SafeGreenContainer to SafeGreen
        record.glucoseMgDl <= normalMax + 70 -> WarningAmberContainer to WarningAmber
        else -> DoseBlueContainer to DoseBlue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = badgeBg
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${record.glucoseMgDl}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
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
                val extras = if (record.hadExerciseAdjustment) " · Con actividad física" else ""
                Text(
                    text = "${formatDateTime(record.timestampEpochMillis)}$extras",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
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

private fun formatDateTime(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DATE_TIME_FORMATTER)
}
