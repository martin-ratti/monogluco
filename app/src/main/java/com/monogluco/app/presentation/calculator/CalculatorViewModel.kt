package com.monogluco.app.presentation.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.model.SelectedMeal
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.domain.repository.SettingsRepository
import com.monogluco.app.domain.repository.VoiceAnnouncementPlayer
import com.monogluco.app.domain.usecase.CalculateActiveInsulinUseCase
import com.monogluco.app.domain.usecase.CalculateBolusUseCase
import com.monogluco.app.domain.usecase.UnitsFormatter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.round

private data class DraftInputs(
    val glucoseInput: String = "",
    val selectedMeals: List<SelectedMeal> = emptyList(),
    val selectedQuickExtra: QuickExtraOption = QuickExtraOption.NONE,
    val manualExtraUnits: Double = 0.0,
    val isExtraSectionExpanded: Boolean = false,
    val isExercisePlanned: Boolean = false
)

class CalculatorViewModel(
    private val settingsRepository: SettingsRepository,
    mealPresetRepository: MealPresetRepository,
    private val doseHistoryRepository: DoseHistoryRepository,
    private val voicePlayer: VoiceAnnouncementPlayer,
    private val calculateBolusUseCase: CalculateBolusUseCase,
    private val calculateActiveInsulinUseCase: CalculateActiveInsulinUseCase,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val draftInputs = MutableStateFlow(DraftInputs())

    private val _effects = MutableSharedFlow<CalculatorEffect>()
    val effects: SharedFlow<CalculatorEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<CalculatorUiState> = combine(
        draftInputs,
        settingsRepository.observeParameters(),
        mealPresetRepository.observeMeals(),
        doseHistoryRepository.observeHistory(),
        doseHistoryRepository.observeLastBasalTimestamp()
    ) { draft, params, meals, history, lastBasalMillis ->
        val now = clockMillis()
        val activeInsulin = calculateActiveInsulinUseCase(
            recentRecords = history,
            nowEpochMillis = now,
            durationHours = params.activeInsulinDurationHours
        )

        val syncedSelected = draft.selectedMeals.mapNotNull { selected ->
            val fresh = meals.find { it.id == selected.preset.id }
            fresh?.let { selected.copy(preset = it) }
        }

        val combinedExtraUnits = draft.selectedQuickExtra.unitsFor(params.carbRatioGramsPerUnit) +
            draft.manualExtraUnits

        val calculation = calculateBolusUseCase(
            glucoseInput = draft.glucoseInput,
            selectedMeals = syncedSelected,
            manualExtraUnits = combinedExtraUnits,
            isExercisePlanned = draft.isExercisePlanned,
            activeInsulinUnits = activeInsulin,
            params = params
        )

        val (basalToday, basalLabel) = evaluateBasalToday(lastBasalMillis, now, zoneId)

        CalculatorUiState(
            glucoseInput = draft.glucoseInput,
            availableMeals = meals,
            selectedMeals = syncedSelected,
            selectedQuickExtra = draft.selectedQuickExtra,
            manualExtraUnits = draft.manualExtraUnits,
            isExtraSectionExpanded = draft.isExtraSectionExpanded,
            isExercisePlanned = draft.isExercisePlanned,
            activeInsulinUnits = activeInsulin,
            parameters = params,
            calculation = calculation,
            isBasalAppliedToday = basalToday,
            lastBasalTimeLabel = basalLabel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalculatorUiState()
    )

    fun onGlucoseChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(4)
        draftInputs.update { it.copy(glucoseInput = filtered) }
    }

    fun onClearGlucose() {
        draftInputs.update { it.copy(glucoseInput = "") }
    }

    fun onToggleMeal(meal: MealPreset) {
        draftInputs.update { current ->
            val exists = current.selectedMeals.any { it.preset.id == meal.id }
            val updated = if (exists) {
                current.selectedMeals.filterNot { it.preset.id == meal.id }
            } else {
                current.selectedMeals + SelectedMeal(preset = meal, portionSize = PortionSize.MEDIUM)
            }
            current.copy(selectedMeals = updated)
        }
    }

    fun onMealPortionChanged(mealId: String, portionSize: PortionSize) {
        draftInputs.update { current ->
            val updated = current.selectedMeals.map { item ->
                if (item.preset.id == mealId) item.copy(portionSize = portionSize) else item
            }
            current.copy(selectedMeals = updated)
        }
    }

    fun onToggleExtraSection() {
        draftInputs.update { it.copy(isExtraSectionExpanded = !it.isExtraSectionExpanded) }
    }

    fun onSelectQuickExtra(option: QuickExtraOption) {
        draftInputs.update { current ->
            val next = if (current.selectedQuickExtra == option) QuickExtraOption.NONE else option
            current.copy(selectedQuickExtra = next)
        }
    }

    fun onAdjustManualExtraUnits(delta: Double) {
        draftInputs.update { current ->
            val next = round(max(0.0, current.manualExtraUnits + delta) * 10.0) / 10.0
            current.copy(manualExtraUnits = next.coerceAtMost(20.0))
        }
    }

    fun onToggleExercise(enabled: Boolean) {
        draftInputs.update { it.copy(isExercisePlanned = enabled) }
    }

    fun onToggleVoiceMute() {
        val currentParams = uiState.value.parameters
        viewModelScope.launch {
            val nextMuted = !currentParams.isVoiceMuted
            settingsRepository.updateParameters(currentParams.copy(isVoiceMuted = nextMuted))
            if (nextMuted) {
                voicePlayer.stop()
            } else {
                _effects.emit(
                    CalculatorEffect.ShowMessage("Los audios con tu voz se sumarán en la próxima etapa")
                )
            }
        }
    }

    fun onToggleBasalToday() {
        val alreadyDone = uiState.value.isBasalAppliedToday
        viewModelScope.launch {
            if (alreadyDone) {
                doseHistoryRepository.clearBasalToday()
                _effects.emit(CalculatorEffect.ShowMessage("Se desmarcó la insulina lenta de hoy"))
            } else {
                doseHistoryRepository.markBasalAppliedToday(clockMillis())
                _effects.emit(CalculatorEffect.ShowMessage("¡Listo! Insulina lenta de hoy registrada"))
            }
        }
    }

    fun onRegisterDose() {
        val state = uiState.value
        val result = state.calculation
        if (result !is BolusCalculationResult.SuggestedDose) return

        val mealText = buildList {
            state.selectedMeals.forEach { selected ->
                val portion = " (${selected.portionSize.label})"
                add("${selected.preset.emoji} ${selected.preset.name}$portion")
            }
            if (state.selectedQuickExtra != QuickExtraOption.NONE) {
                add("${state.selectedQuickExtra.emoji} Extra: ${state.selectedQuickExtra.title}")
            }
            if (state.manualExtraUnits > 0.0) {
                add("Ajuste +${UnitsFormatter.format(state.manualExtraUnits)} U")
            }
        }.ifEmpty { listOf("Solo corrección") }.joinToString(", ")

        val now = clockMillis()
        val record = DoseRecord(
            id = "dose_$now",
            timestampEpochMillis = now,
            glucoseMgDl = result.glucoseMgDl,
            mealSummary = mealText,
            correctionUnits = result.rawCorrectionUnits,
            mealUnits = result.rawMealUnits,
            appliedUnits = result.suggestedUnits,
            hadExerciseAdjustment = state.isExercisePlanned
        )

        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
            if (!state.parameters.isVoiceMuted) {
                voicePlayer.speak(result)
            }
            draftInputs.value = DraftInputs()
            _effects.emit(
                CalculatorEffect.ShowMessage(
                    "Registro guardado (${UnitsFormatter.format(result.suggestedUnits)} ${UnitsFormatter.unitWord(result.suggestedUnits)})"
                )
            )
        }
    }

    private fun evaluateBasalToday(
        lastBasalMillis: Long?,
        nowMillis: Long,
        zone: ZoneId
    ): Pair<Boolean, String?> {
        if (lastBasalMillis == null) return false to null
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val basalDateTime = Instant.ofEpochMilli(lastBasalMillis).atZone(zone)
        return if (basalDateTime.toLocalDate() == today) {
            true to basalDateTime.format(TIME_FORMATTER)
        } else {
            false to null
        }
    }

    private companion object {
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
