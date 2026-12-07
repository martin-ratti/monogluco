package com.monogluco.app.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val records: List<DoseRecord> = emptyList(),
    val lastBasalTimestamp: Long? = null,
    val parameters: InsulinParameters = InsulinParameters()
)

class HistoryViewModel(
    private val doseHistoryRepository: DoseHistoryRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        doseHistoryRepository.observeHistory(),
        doseHistoryRepository.observeLastBasalTimestamp(),
        settingsRepository.observeParameters()
    ) { records, lastBasal, params ->
        HistoryUiState(
            records = records,
            lastBasalTimestamp = lastBasal,
            parameters = params
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun deleteRecord(id: String) {
        viewModelScope.launch {
            doseHistoryRepository.deleteRecord(id)
        }
    }
}
