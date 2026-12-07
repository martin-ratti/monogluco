package com.monogluco.app.presentation.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.CommonFoodItem
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.model.SelectedMeal
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.domain.repository.ReminderScheduler
import com.monogluco.app.domain.repository.SettingsRepository
import com.monogluco.app.domain.repository.VoiceAnnouncementPlayer
import com.monogluco.app.domain.usecase.CalculateActiveInsulinUseCase
import com.monogluco.app.domain.usecase.CalculateBolusUseCase
import com.monogluco.app.domain.usecase.CalculateHistoryStatsUseCase
import com.monogluco.app.domain.usecase.UnitsFormatter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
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
    val selectedCatalogFoods: List<SelectedCatalogFood> = emptyList(),
    val manualExtraUnits: Double = 0.0,
    val isExtraSectionExpanded: Boolean = false,
    val isExercisePlanned: Boolean = false,
    val manualTimeSlotOverride: DayTimeSlot? = null
)

class CalculatorViewModel(
    private val settingsRepository: SettingsRepository,
    mealPresetRepository: MealPresetRepository,
    private val doseHistoryRepository: DoseHistoryRepository,
    private val voicePlayer: VoiceAnnouncementPlayer,
    private val reminderScheduler: ReminderScheduler,
    private val calculateBolusUseCase: CalculateBolusUseCase,
    private val calculateActiveInsulinUseCase: CalculateActiveInsulinUseCase,
    private val calculateHistoryStatsUseCase: CalculateHistoryStatsUseCase = CalculateHistoryStatsUseCase(),
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private val draftInputs = MutableStateFlow(DraftInputs())

    private val _effects = MutableSharedFlow<CalculatorEffect>()
    val effects: SharedFlow<CalculatorEffect> = _effects.asSharedFlow()

    // Precalcula racha e historial solo cuando cambian registros o parámetros (no en cada tecla)
    private val historyStreakFlow = combine(
        doseHistoryRepository.observeHistory(),
        settingsRepository.observeParameters()
    ) { history, baseParams ->
        history to calculateHistoryStatsUseCase(records = history, params = baseParams).currentInRangeStreak
    }
        .distinctUntilChanged()
        .flowOn(computationDispatcher)

    val uiState: StateFlow<CalculatorUiState> = combine(
        draftInputs,
        settingsRepository.observeParameters(),
        mealPresetRepository.observeMeals(),
        historyStreakFlow,
        doseHistoryRepository.observeLastBasalTimestamp()
    ) { draft, baseParams, meals, historyAndStreak, lastBasalMillis ->
        val (history, inRangeStreak) = historyAndStreak
        val now = clockMillis()
        val currentHour = Instant.ofEpochMilli(now).atZone(zoneId).hour
        val activeSlot = draft.manualTimeSlotOverride ?: DayTimeSlot.fromHour(currentHour)
        val effectiveParams = baseParams.effectiveForSlot(activeSlot)

        val activeInsulin = if (effectiveParams.activeInsulinEnabled) {
            calculateActiveInsulinUseCase(
                recentRecords = history,
                nowEpochMillis = now,
                durationHours = effectiveParams.activeInsulinDurationHours
            )
        } else {
            0.0
        }

        val syncedSelected = draft.selectedMeals.mapNotNull { selected ->
            val fresh = meals.find { it.id == selected.preset.id }
            fresh?.let { selected.copy(preset = it) }
        }

        val ratio = effectiveParams.carbRatioGramsPerUnit
        val catalogUnits = draft.selectedCatalogFoods.sumOf { it.unitsFor(ratio) }
        val combinedExtraUnits = draft.selectedQuickExtra.unitsFor(ratio) +
            catalogUnits +
            draft.manualExtraUnits

        val extraLabel = buildList {
            if (draft.selectedQuickExtra != QuickExtraOption.NONE) {
                add(draft.selectedQuickExtra.title)
            }
            draft.selectedCatalogFoods.forEach { add(it.displayLabel) }
            if (draft.manualExtraUnits > 0.0 && isEmpty()) {
                add("el ajuste extra")
            }
        }.joinToString(" y ").ifBlank { null }

        val calculation = calculateBolusUseCase(
            glucoseInput = draft.glucoseInput,
            selectedMeals = syncedSelected,
            manualExtraUnits = combinedExtraUnits,
            extraFoodLabel = extraLabel,
            isExercisePlanned = draft.isExercisePlanned,
            activeInsulinUnits = activeInsulin,
            inRangeStreak = inRangeStreak,
            params = effectiveParams
        )

        val (basalToday, basalLabel) = evaluateBasalToday(lastBasalMillis, now, zoneId)

        CalculatorUiState(
            glucoseInput = draft.glucoseInput,
            availableMeals = meals,
            selectedMeals = syncedSelected,
            selectedQuickExtra = draft.selectedQuickExtra,
            selectedCatalogFoods = draft.selectedCatalogFoods,
            manualExtraUnits = draft.manualExtraUnits,
            isExtraSectionExpanded = draft.isExtraSectionExpanded,
            isExercisePlanned = draft.isExercisePlanned,
            activeInsulinUnits = activeInsulin,
            activeTimeSlot = activeSlot,
            parameters = effectiveParams,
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

    fun onSelectTimeSlot(slot: DayTimeSlot) {
        draftInputs.update { it.copy(manualTimeSlotOverride = slot) }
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

    fun onAddCatalogFood(item: CommonFoodItem, quantity: Int) {
        val safeQty = quantity.coerceIn(1, 10)
        draftInputs.update { current ->
            val filtered = current.selectedCatalogFoods.filterNot { it.item.id == item.id }
            current.copy(selectedCatalogFoods = filtered + SelectedCatalogFood(item, safeQty))
        }
    }

    fun onRemoveCatalogFood(itemId: String) {
        draftInputs.update { current ->
            current.copy(selectedCatalogFoods = current.selectedCatalogFoods.filterNot { it.item.id == itemId })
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

    fun onResetDraft() {
        draftInputs.update {
            DraftInputs(manualTimeSlotOverride = it.manualTimeSlotOverride)
        }
    }

    fun onRegisterDose(customAppliedUnits: Double? = null, note: String = "") {
        val state = uiState.value
        val result = state.calculation
        if (result !is BolusCalculationResult.SuggestedDose) return

        val mealText = buildList {
            state.selectedMeals.forEach { selected ->
                add("${selected.preset.emoji} ${selected.preset.name} (${selected.portionSize.label})")
            }
            if (state.selectedQuickExtra != QuickExtraOption.NONE) {
                add("${state.selectedQuickExtra.emoji} Extra: ${state.selectedQuickExtra.title}")
            }
            state.selectedCatalogFoods.forEach { food ->
                add("${food.item.emoji} ${food.displayLabel} (${food.totalCarbsGrams}g)")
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
            appliedUnits = (customAppliedUnits ?: result.suggestedUnits).coerceAtLeast(0.0),
            hadExerciseAdjustment = state.isExercisePlanned,
            note = note.trim()
        )

        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
            if (state.parameters.postMealReminderEnabled && record.appliedUnits > 0.0) {
                reminderScheduler.schedulePostDoseReminder(delayMinutes = 120)
            }
            if (!state.parameters.isVoiceMuted) {
                voicePlayer.speak(result)
            }
            draftInputs.value = DraftInputs()
            val reminderNote = if (state.parameters.postMealReminderEnabled && record.appliedUnits > 0.0) {
                " · Te aviso en 2 hs para controlarte"
            } else {
                ""
            }
            _effects.emit(
                CalculatorEffect.ShowMessage(
                    "Registro guardado (${UnitsFormatter.format(record.appliedUnits)} ${UnitsFormatter.unitWord(record.appliedUnits)})$reminderNote"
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
