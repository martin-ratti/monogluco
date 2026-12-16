package com.monogluco.app.presentation.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.SettingsRepository
import com.monogluco.app.domain.usecase.CalculateHistoryStatsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

@Immutable
data class HistoryUiState(
    val records: List<DoseRecord> = emptyList(),
    val selectedPeriod: HistoryPeriodFilter = HistoryPeriodFilter.DAYS_7,
    val stats: HistoryStats = HistoryStats(),
    val lastBasalTimestamp: Long? = null,
    val parameters: InsulinParameters = InsulinParameters()
)

class HistoryViewModel(
    private val doseHistoryRepository: DoseHistoryRepository,
    settingsRepository: SettingsRepository,
    private val calculateHistoryStatsUseCase: CalculateHistoryStatsUseCase,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(HistoryPeriodFilter.DAYS_7)
    private val timeTick = MutableStateFlow(0L)

    val uiState: StateFlow<HistoryUiState> = combine(
        doseHistoryRepository.observeHistory(),
        doseHistoryRepository.observeLastBasalTimestamp(),
        settingsRepository.observeParameters(),
        selectedPeriod,
        timeTick
    ) { allRecords, lastBasal, params, period, _ ->
        val now = clockMillis()
        val filtered = calculateHistoryStatsUseCase.filterRecords(allRecords, period, now)
        val stats = calculateHistoryStatsUseCase(
            records = allRecords,
            params = params,
            period = period,
            nowEpochMillis = now,
            zoneId = zoneId
        )
        HistoryUiState(
            records = filtered,
            selectedPeriod = period,
            stats = stats,
            lastBasalTimestamp = lastBasal,
            parameters = params
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun onTimeTick() {
        timeTick.value = clockMillis()
    }

    fun onPeriodSelected(period: HistoryPeriodFilter) {
        selectedPeriod.value = period
    }

    fun updateRecord(updated: DoseRecord) {
        val sanitized = updated.copy(
            glucoseMgDl = updated.glucoseMgDl.coerceIn(20, 600),
            appliedUnits = updated.appliedUnits.coerceIn(0.0, 60.0),
            note = updated.note.trim()
        )
        viewModelScope.launch {
            doseHistoryRepository.updateRecord(sanitized)
        }
    }

    fun restoreRecord(record: DoseRecord) {
        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
        }
    }

    fun deleteRecord(id: String) {
        viewModelScope.launch {
            doseHistoryRepository.deleteRecord(id)
        }
    }
}
