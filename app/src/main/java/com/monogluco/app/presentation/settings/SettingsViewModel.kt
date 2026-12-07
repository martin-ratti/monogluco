package com.monogluco.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val loadedParameters: StateFlow<InsulinParameters?> = settingsRepository.observeParameters()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val parameters: StateFlow<InsulinParameters> = settingsRepository.observeParameters()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InsulinParameters()
        )

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun completeOnboarding(
        normalRangeMin: Int,
        normalRangeMax: Int,
        targetGlucose: Int,
        sensitivityFactor: Int,
        carbRatio: Int,
        penStep: PenStep
    ) {
        val current = loadedParameters.value ?: parameters.value
        val safeMin = normalRangeMin.coerceIn(50, 130)
        val safeMax = normalRangeMax.coerceIn(maxOf(safeMin + 10, 100), 260)
        val sanitized = current.copy(
            normalRangeMinMgDl = safeMin,
            normalRangeMaxMgDl = safeMax,
            targetGlucoseMgDl = targetGlucose.coerceIn(80, 240),
            sensitivityFactorMgDlPerUnit = sensitivityFactor.coerceIn(5, 200),
            carbRatioGramsPerUnit = carbRatio.coerceIn(1, 60),
            penStepUnits = penStep,
            hasCompletedOnboarding = true
        )
        viewModelScope.launch {
            settingsRepository.updateParameters(sanitized)
        }
    }

    fun saveParameters(
        normalRangeMin: Int,
        normalRangeMax: Int,
        targetGlucose: Int,
        sensitivityFactor: Int,
        carbRatio: Int,
        maxSafeDose: Double,
        penStep: PenStep,
        roundingMode: DoseRoundingMode,
        activeInsulinHours: Double,
        exerciseReductionPercent: Int
    ) {
        val current = parameters.value
        val safeMin = normalRangeMin.coerceIn(50, 130)
        val safeMax = normalRangeMax.coerceIn(maxOf(safeMin + 10, 100), 260)
        val sanitized = current.copy(
            normalRangeMinMgDl = safeMin,
            normalRangeMaxMgDl = safeMax,
            targetGlucoseMgDl = targetGlucose.coerceIn(80, 240),
            sensitivityFactorMgDlPerUnit = sensitivityFactor.coerceIn(5, 200),
            carbRatioGramsPerUnit = carbRatio.coerceIn(1, 60),
            maxSafeDoseUnits = maxSafeDose.coerceIn(4.0, 40.0),
            penStepUnits = penStep,
            roundingMode = roundingMode,
            activeInsulinDurationHours = activeInsulinHours.coerceIn(2.0, 6.0),
            exerciseReductionPercent = exerciseReductionPercent.coerceIn(0, 60),
            hasCompletedOnboarding = true
        )
        viewModelScope.launch {
            settingsRepository.updateParameters(sanitized)
            _messages.emit("Parámetros guardados correctamente")
        }
    }
}
