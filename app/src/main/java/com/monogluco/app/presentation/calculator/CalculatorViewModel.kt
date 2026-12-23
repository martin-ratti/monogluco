package com.monogluco.app.presentation.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.CommonFoodItem
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PendingSplitDose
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.max
import kotlin.math.round

private data class DraftInputs(
    val glucoseInput: String = "",
    val selectedTrend: GlucoseTrend? = null,
    val selectedMeals: List<SelectedMeal> = emptyList(),
    val selectedQuickExtra: QuickExtraOption = QuickExtraOption.NONE,
    val selectedCatalogFoods: List<SelectedCatalogFood> = emptyList(),
    val manualExtraUnits: Double = 0.0,
    val isExtraSectionExpanded: Boolean = false,
    val isExercisePlanned: Boolean = false,
    val manualHighFatOverride: Boolean? = null,
    val manualTimeSlotOverride: DayTimeSlot? = null,
    val overrideCreatedSlot: DayTimeSlot? = null
)

private data class LastRegisteredSnapshot(
    val recordId: String,
    val previousDraft: DraftInputs?,
    val scheduledPostDoseReminder: Boolean,
    val scheduledSplitDose: Boolean = false,
    val restoredPendingSplit: PendingSplitDose? = null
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
    private val timeTick = MutableStateFlow(0L)
    private var lastRegisteredSnapshot: LastRegisteredSnapshot? = null
    @Volatile
    private var latestRecordIds: Set<String> = emptySet()

    private val _effects = MutableSharedFlow<CalculatorEffect>()
    val effects: SharedFlow<CalculatorEffect> = _effects.asSharedFlow()

    // Precalcula racha e historial solo cuando cambian registros o parámetros (no en cada tecla)
    private val historyStreakFlow = combine(
        doseHistoryRepository.observeHistory(),
        settingsRepository.observeParameters()
    ) { history, baseParams ->
        latestRecordIds = history.mapTo(HashSet(history.size)) { it.id }
        history to calculateHistoryStatsUseCase(
            records = history,
            params = baseParams,
            zoneId = zoneId
        ).currentInRangeStreak
    }
        .distinctUntilChanged()
        .flowOn(computationDispatcher)

    private val basalAndTimerFlow = combine(
        doseHistoryRepository.observeLastBasalTimestamp(),
        doseHistoryRepository.observeHypoTimerEndMillis(),
        doseHistoryRepository.observePendingSplitDose(),
        timeTick
    ) { lastBasal, hypoTimerEnd, pendingSplit, _ ->
        Triple(lastBasal, hypoTimerEnd, pendingSplit)
    }

    val uiState: StateFlow<CalculatorUiState> = combine(
        draftInputs,
        settingsRepository.observeParameters(),
        mealPresetRepository.observeMeals(),
        historyStreakFlow,
        basalAndTimerFlow
    ) { draft, baseParams, meals, historyAndStreak, basalAndTimer ->
        val (history, inRangeStreak) = historyAndStreak
        val (lastBasalMillis, rawHypoTimerEnd, rawPendingSplit) = basalAndTimer
        val now = clockMillis()
        val currentHour = Instant.ofEpochMilli(now).atZone(zoneId).hour
        val autoSlot = DayTimeSlot.fromHour(currentHour)

        // Si el usuario eligió una franja manualmente, expira automáticamente cuando el reloj cambia de franja
        val effectiveOverride = if (draft.manualTimeSlotOverride != null &&
            (draft.overrideCreatedSlot == null || draft.overrideCreatedSlot == autoSlot)
        ) {
            draft.manualTimeSlotOverride
        } else {
            null
        }
        val activeSlot = effectiveOverride ?: autoSlot
        val isSlotOverridden = effectiveOverride != null && effectiveOverride != autoSlot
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

        val extraLabels = buildList {
            if (draft.selectedQuickExtra != QuickExtraOption.NONE) {
                add(draft.selectedQuickExtra.title)
            }
            draft.selectedCatalogFoods.forEach { add(it.displayLabel) }
            if (draft.manualExtraUnits > 0.0 && isEmpty()) {
                add("el ajuste extra")
            }
        }

        val hasHighFatFood = syncedSelected.any { it.preset.isHighFat } ||
            draft.selectedCatalogFoods.any { it.item.isHighFat }
        val effectiveHighFatMeal = draft.manualHighFatOverride ?: hasHighFatFood

        val calculation = calculateBolusUseCase(
            glucoseInput = draft.glucoseInput,
            selectedMeals = syncedSelected,
            manualExtraUnits = combinedExtraUnits,
            extraFoodLabels = extraLabels,
            isExercisePlanned = draft.isExercisePlanned,
            isHighFatMeal = effectiveHighFatMeal,
            activeInsulinUnits = activeInsulin,
            glucoseTrend = draft.selectedTrend,
            inRangeStreak = inRangeStreak,
            params = effectiveParams
        )

        val (basalToday, basalLabel) = evaluateBasalToday(lastBasalMillis, now, zoneId)
        val activeHypoEnd = rawHypoTimerEnd?.takeIf { it > now }
        val activePendingSplit = rawPendingSplit?.takeIf {
            (now - it.triggerAtEpochMillis) <= SPLIT_DOSE_STALE_WINDOW_MILLIS
        }

        CalculatorUiState(
            glucoseInput = draft.glucoseInput,
            selectedTrend = draft.selectedTrend,
            availableMeals = meals,
            selectedMeals = syncedSelected,
            selectedQuickExtra = draft.selectedQuickExtra,
            selectedCatalogFoods = draft.selectedCatalogFoods,
            manualExtraUnits = draft.manualExtraUnits,
            isExtraSectionExpanded = draft.isExtraSectionExpanded,
            isExercisePlanned = draft.isExercisePlanned,
            isHighFatMeal = effectiveHighFatMeal,
            activeInsulinUnits = activeInsulin,
            activeTimeSlot = activeSlot,
            isTimeSlotOverridden = isSlotOverridden,
            parameters = effectiveParams,
            calculation = calculation,
            isBasalAppliedToday = basalToday,
            lastBasalTimeLabel = basalLabel,
            hypoTimerEndEpochMillis = activeHypoEnd,
            pendingSplitDose = activePendingSplit
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalculatorUiState()
    )

    fun onTimeTick() {
        timeTick.value = clockMillis()
    }

    fun onGlucoseChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() }.take(4)
        draftInputs.update { it.copy(glucoseInput = filtered) }
    }

    fun onClearGlucose() {
        draftInputs.update { it.copy(glucoseInput = "") }
    }

    fun onSelectTrend(trend: GlucoseTrend) {
        draftInputs.update { current ->
            val next = if (current.selectedTrend == trend) null else trend
            current.copy(selectedTrend = next)
        }
    }

    fun onSelectTimeSlot(slot: DayTimeSlot) {
        val currentAutoSlot = DayTimeSlot.fromHour(
            Instant.ofEpochMilli(clockMillis()).atZone(zoneId).hour
        )
        draftInputs.update {
            if (slot == currentAutoSlot) {
                it.copy(manualTimeSlotOverride = null, overrideCreatedSlot = null)
            } else {
                it.copy(manualTimeSlotOverride = slot, overrideCreatedSlot = currentAutoSlot)
            }
        }
    }

    fun onClearTimeSlotOverride() {
        draftInputs.update { it.copy(manualTimeSlotOverride = null, overrideCreatedSlot = null) }
    }

    fun onToggleMeal(meal: MealPreset) {
        draftInputs.update { current ->
            val exists = current.selectedMeals.any { it.preset.id == meal.id }
            val updated = if (exists) {
                current.selectedMeals.filterNot { it.preset.id == meal.id }
            } else {
                current.selectedMeals + SelectedMeal(preset = meal, portionSize = PortionSize.MEDIUM)
            }
            val stillHasHighFat = updated.any { it.preset.isHighFat } ||
                current.selectedCatalogFoods.any { it.item.isHighFat }
            val nextOverride = when {
                !exists && meal.isHighFat -> null
                exists && !stillHasHighFat && current.manualHighFatOverride == false -> null
                else -> current.manualHighFatOverride
            }
            current.copy(selectedMeals = updated, manualHighFatOverride = nextOverride)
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
        val safeQty = quantity.coerceIn(1, 20)
        draftInputs.update { current ->
            val filtered = current.selectedCatalogFoods.filterNot { it.item.id == item.id }
            val nextOverride = if (item.isHighFat) null else current.manualHighFatOverride
            current.copy(
                selectedCatalogFoods = filtered + SelectedCatalogFood(item, safeQty),
                manualHighFatOverride = nextOverride
            )
        }
    }

    fun onRemoveCatalogFood(itemId: String) {
        draftInputs.update { current ->
            val updatedCatalog = current.selectedCatalogFoods.filterNot { it.item.id == itemId }
            val stillHasHighFat = current.selectedMeals.any { it.preset.isHighFat } ||
                updatedCatalog.any { it.item.isHighFat }
            val nextOverride = if (!stillHasHighFat && current.manualHighFatOverride == false) {
                null
            } else {
                current.manualHighFatOverride
            }
            current.copy(
                selectedCatalogFoods = updatedCatalog,
                manualHighFatOverride = nextOverride
            )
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

    fun onToggleHighFatMeal(enabled: Boolean) {
        val currentHasHighFat = uiState.value.hasHighFatFoodSelected
        draftInputs.update {
            val nextOverride = if (enabled == currentHasHighFat) null else enabled
            it.copy(manualHighFatOverride = nextOverride)
        }
    }

    fun onToggleVoiceMute() {
        viewModelScope.launch {
            val baseParams = settingsRepository.observeParameters().first()
            val nextMuted = !baseParams.isVoiceMuted
            settingsRepository.updateParameters(baseParams.copy(isVoiceMuted = nextMuted))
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
                val previousTimestamp = doseHistoryRepository.observeLastBasalTimestamp().first()
                doseHistoryRepository.clearBasalToday()
                if (previousTimestamp != null) {
                    _effects.emit(CalculatorEffect.ShowUndoableBasalClear(previousTimestamp))
                } else {
                    _effects.emit(CalculatorEffect.ShowMessage("Se desmarcó la insulina lenta de hoy"))
                }
            } else {
                doseHistoryRepository.markBasalAppliedToday(clockMillis())
                _effects.emit(CalculatorEffect.ShowMessage("¡Listo! Insulina lenta de hoy registrada"))
            }
        }
    }

    fun onUndoClearBasal(previousTimestampMillis: Long) {
        viewModelScope.launch {
            doseHistoryRepository.markBasalAppliedToday(previousTimestampMillis)
            _effects.emit(CalculatorEffect.ShowMessage("Insulina lenta restaurada"))
        }
    }

    fun onResetDraft() {
        draftInputs.value = DraftInputs()
    }

    fun onRegisterDose(customAppliedUnits: Double? = null, note: String = "") {
        val state = uiState.value
        val result = state.calculation
        if (result !is BolusCalculationResult.SuggestedDose) return

        val mealText = buildMealSummary(state)

        val now = clockMillis()
        val recordId = generateUniqueDoseId(now)
        val record = DoseRecord(
            id = recordId,
            timestampEpochMillis = now,
            glucoseMgDl = result.glucoseMgDl,
            mealSummary = mealText,
            correctionUnits = result.rawCorrectionUnits,
            mealUnits = result.rawMealUnits,
            appliedUnits = (customAppliedUnits ?: result.suggestedUnits).coerceAtLeast(0.0),
            hadExerciseAdjustment = state.isExercisePlanned,
            note = note.trim(),
            glucoseTrend = state.selectedTrend
        )

        val draftSnapshot = draftInputs.value
        val shouldSchedulePostDose = state.parameters.postMealReminderEnabled && record.appliedUnits > 0.0

        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
            if (shouldSchedulePostDose) {
                reminderScheduler.schedulePostDoseReminder(delayMinutes = 120)
            }
            if (!state.parameters.isVoiceMuted) {
                voicePlayer.speak(result)
            }
            lastRegisteredSnapshot = LastRegisteredSnapshot(
                recordId = record.id,
                previousDraft = draftSnapshot,
                scheduledPostDoseReminder = shouldSchedulePostDose
            )
            draftInputs.value = DraftInputs()
            val reminderNote = if (shouldSchedulePostDose) {
                " · Te aviso en 2 hs"
            } else {
                ""
            }
            _effects.emit(
                CalculatorEffect.ShowUndoableSave(
                    message = "Registro guardado (${UnitsFormatter.format(record.appliedUnits)} ${UnitsFormatter.unitWord(record.appliedUnits)})$reminderNote",
                    recordId = record.id
                )
            )
        }
    }

    fun onRegisterSplitFirstDose() {
        val state = uiState.value
        val result = state.calculation
        if (result !is BolusCalculationResult.SuggestedDose) return
        val split = result.splitDosePlan ?: return
        if (!split.isSplittable) return

        val mealText = buildMealSummary(state)
        val now = clockMillis()
        val recordId = generateUniqueDoseId(now)
        val triggerAtMillis = now + SPLIT_DOSE_DELAY_MILLIS
        val record = DoseRecord(
            id = recordId,
            timestampEpochMillis = now,
            glucoseMgDl = result.glucoseMgDl,
            mealSummary = mealText,
            correctionUnits = result.rawCorrectionUnits,
            mealUnits = result.rawMealUnits,
            appliedUnits = split.firstDoseUnits,
            hadExerciseAdjustment = state.isExercisePlanned,
            note = "Comida grasa · 1.ª mitad (faltan ${UnitsFormatter.format(split.secondDoseUnits)} U en 1 h 30 min)",
            glucoseTrend = state.selectedTrend
        )
        val pending = PendingSplitDose(
            triggerAtEpochMillis = triggerAtMillis,
            remainingUnits = split.secondDoseUnits,
            mealSummary = mealText
        )
        val draftSnapshot = draftInputs.value

        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
            doseHistoryRepository.setPendingSplitDose(pending)
            reminderScheduler.scheduleSplitDoseReminder(
                triggerAtEpochMillis = triggerAtMillis,
                remainingUnits = pending.remainingUnits,
                mealSummary = pending.mealSummary
            )
            lastRegisteredSnapshot = LastRegisteredSnapshot(
                recordId = record.id,
                previousDraft = draftSnapshot,
                scheduledPostDoseReminder = false,
                scheduledSplitDose = true
            )
            draftInputs.value = DraftInputs()
            _effects.emit(
                CalculatorEffect.ShowUndoableSave(
                    message = "1.ª mitad guardada (${UnitsFormatter.format(split.firstDoseUnits)} U) · Te aviso en 1 h 30 min para la 2.ª (${UnitsFormatter.format(split.secondDoseUnits)} U)",
                    recordId = record.id
                )
            )
        }
    }

    fun onCompleteSplitSecondDose(glucoseInput: String?, customUnits: Double? = null) {
        val state = uiState.value
        val pending = state.pendingSplitDose ?: return
        val trimmedGlucose = glucoseInput?.trim().orEmpty()

        if (trimmedGlucose.isEmpty()) {
            viewModelScope.launch {
                doseHistoryRepository.setPendingSplitDose(null)
                reminderScheduler.cancelSplitDoseReminder()
                _effects.emit(
                    CalculatorEffect.ShowMessage(
                        "¡Listo! 2.ª mitad (${UnitsFormatter.format(pending.remainingUnits)} U) marcada como aplicada"
                    )
                )
            }
            return
        }

        val parsedGlucose = trimmedGlucose.toIntOrNull()
        if (parsedGlucose == null ||
            parsedGlucose !in CalculateBolusUseCase.MIN_VALID_GLUCOSE..CalculateBolusUseCase.MAX_VALID_GLUCOSE
        ) {
            return
        }

        val appliedSplitUnits = (customUnits ?: pending.remainingUnits).coerceIn(0.0, 60.0)
        val now = clockMillis()
        val recordId = generateUniqueDoseId(now)
        val record = DoseRecord(
            id = recordId,
            timestampEpochMillis = now,
            glucoseMgDl = parsedGlucose,
            mealSummary = "2.ª mitad · ${pending.mealSummary}",
            correctionUnits = 0.0,
            mealUnits = appliedSplitUnits,
            appliedUnits = appliedSplitUnits,
            hadExerciseAdjustment = false,
            note = "Comida grasa · 2.ª mitad (1 h 30 min)"
        )
        val shouldSchedulePostDose = state.parameters.postMealReminderEnabled && record.appliedUnits > 0.0

        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
            doseHistoryRepository.setPendingSplitDose(null)
            reminderScheduler.cancelSplitDoseReminder()
            if (shouldSchedulePostDose) {
                reminderScheduler.schedulePostDoseReminder(delayMinutes = 120)
            }
            lastRegisteredSnapshot = LastRegisteredSnapshot(
                recordId = record.id,
                previousDraft = null,
                scheduledPostDoseReminder = shouldSchedulePostDose,
                scheduledSplitDose = false,
                restoredPendingSplit = pending
            )
            val reminderNote = if (shouldSchedulePostDose) " · Te aviso en 2 hs" else ""
            _effects.emit(
                CalculatorEffect.ShowUndoableSave(
                    message = "2.ª mitad guardada (${UnitsFormatter.format(record.appliedUnits)} ${UnitsFormatter.unitWord(record.appliedUnits)})$reminderNote",
                    recordId = record.id
                )
            )
        }
    }

    fun onDismissPendingSplitDose() {
        viewModelScope.launch {
            doseHistoryRepository.setPendingSplitDose(null)
            reminderScheduler.cancelSplitDoseReminder()
            _effects.emit(CalculatorEffect.ShowMessage("Recordatorio de 2.ª mitad cancelado"))
        }
    }

    private fun buildMealSummary(state: CalculatorUiState): String {
        return buildList {
            state.selectedMeals.forEach { selected ->
                add("${selected.preset.emoji} ${selected.preset.name} (${selected.portionSize.label})")
            }
            if (state.selectedQuickExtra != QuickExtraOption.NONE) {
                add("${state.selectedQuickExtra.emoji} Extra: ${state.selectedQuickExtra.title}")
            }
            state.selectedCatalogFoods.forEach { food ->
                add("${food.item.emoji} ${food.displayLabel} (${UnitsFormatter.format(food.totalCarbsGrams)}g)")
            }
            if (state.manualExtraUnits > 0.0) {
                add("Ajuste +${UnitsFormatter.format(state.manualExtraUnits)} U")
            }
        }.ifEmpty { listOf("Solo corrección") }.joinToString(", ")
    }

    fun onRegisterHypoglycemia(startFifteenMinTimer: Boolean) {
        val state = uiState.value
        val result = state.calculation
        if (result !is BolusCalculationResult.HypoglycemiaAlert) return

        val now = clockMillis()
        val recordId = generateUniqueDoseId(now)
        val record = DoseRecord(
            id = recordId,
            timestampEpochMillis = now,
            glucoseMgDl = result.glucoseMgDl,
            mealSummary = "Alerta de hipoglucemia (0 U)",
            correctionUnits = 0.0,
            mealUnits = 0.0,
            appliedUnits = 0.0,
            hadExerciseAdjustment = false,
            note = if (startFifteenMinTimer) "Rescate 15 g · control en 15 min" else "",
            glucoseTrend = state.selectedTrend
        )
        val draftSnapshot = draftInputs.value

        viewModelScope.launch {
            doseHistoryRepository.addRecord(record)
            if (startFifteenMinTimer) {
                val targetMillis = now + HYPO_RECHECK_DELAY_MILLIS
                doseHistoryRepository.setHypoTimerEndMillis(targetMillis)
                reminderScheduler.scheduleHypoRecheckReminder(targetMillis)
                lastRegisteredSnapshot = null
                draftInputs.update { it.copy(glucoseInput = "", selectedTrend = null) }
                _effects.emit(
                    CalculatorEffect.ShowMessage("Baja guardada (0 U) · Te aviso en 15 minutos para volver a medirte")
                )
            } else {
                lastRegisteredSnapshot = LastRegisteredSnapshot(
                    recordId = record.id,
                    previousDraft = draftSnapshot,
                    scheduledPostDoseReminder = false
                )
                draftInputs.update { it.copy(glucoseInput = "", selectedTrend = null) }
                _effects.emit(
                    CalculatorEffect.ShowUndoableSave(
                        message = "Baja guardada en el historial (0 U)",
                        recordId = record.id
                    )
                )
            }
        }
    }

    fun onCancelHypoTimer() {
        viewModelScope.launch {
            doseHistoryRepository.setHypoTimerEndMillis(null)
            reminderScheduler.cancelHypoRecheckReminder()
        }
    }

    fun onHypoTimerExpired() {
        viewModelScope.launch {
            doseHistoryRepository.setHypoTimerEndMillis(null)
            timeTick.value = clockMillis()
        }
    }

    fun onUndoLastDose(recordId: String) {
        val snapshot = lastRegisteredSnapshot ?: return
        if (snapshot.recordId != recordId) return
        lastRegisteredSnapshot = null

        viewModelScope.launch {
            doseHistoryRepository.deleteRecord(recordId)
            if (snapshot.scheduledPostDoseReminder) {
                reminderScheduler.cancelPostDoseReminder()
            }
            if (snapshot.scheduledSplitDose) {
                doseHistoryRepository.setPendingSplitDose(null)
                reminderScheduler.cancelSplitDoseReminder()
            }
            snapshot.restoredPendingSplit?.let { restored ->
                doseHistoryRepository.setPendingSplitDose(restored)
                if (restored.triggerAtEpochMillis > clockMillis()) {
                    reminderScheduler.scheduleSplitDoseReminder(
                        triggerAtEpochMillis = restored.triggerAtEpochMillis,
                        remainingUnits = restored.remainingUnits,
                        mealSummary = restored.mealSummary
                    )
                }
            }
            snapshot.previousDraft?.let { previous ->
                draftInputs.value = previous
            }
            _effects.emit(CalculatorEffect.ShowMessage("Registro deshecho"))
        }
    }

    private fun generateUniqueDoseId(now: Long): String {
        val baseId = "dose_$now"
        return if (baseId in latestRecordIds) {
            "${baseId}_${UUID.randomUUID().toString().take(6)}"
        } else {
            baseId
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
        const val HYPO_RECHECK_DELAY_MILLIS = 15 * 60_000L
        const val SPLIT_DOSE_DELAY_MILLIS = 90 * 60_000L
        const val SPLIT_DOSE_STALE_WINDOW_MILLIS = 6 * 60 * 60_000L
    }
}
