package com.monogluco.app.presentation.calculator

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.CommonFoodsCatalog
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.DefaultMeals
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PendingSplitDose
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.domain.repository.ReminderScheduler
import com.monogluco.app.domain.repository.SettingsRepository
import com.monogluco.app.domain.repository.VoiceAnnouncementPlayer
import com.monogluco.app.domain.usecase.CalculateActiveInsulinUseCase
import com.monogluco.app.domain.usecase.CalculateBolusUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `entering glucose and toggling meal reactively computes bolus and schedules post-dose reminder`() = runTest {
        val settingsRepo = FakeSettingsRepository(InsulinParameters(postMealReminderEnabled = true))
        val mealsRepo = FakeMealPresetRepository()
        val historyRepo = FakeDoseHistoryRepository()
        val reminderScheduler = FakeReminderScheduler()
        val fakeClock = 1_765_100_000_000L

        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = mealsRepo,
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = reminderScheduler,
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { fakeClock },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onGlucoseChanged("220")
        val papas = DefaultMeals.list.first { it.id == "meal_papas" }
        viewModel.onToggleMeal(papas)
        advanceUntilIdle()

        val suggested = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        // 220 mg/dL (2 U) + papas 40g / 15g (2.67 U) = 4.67 U -> redondeado a 5 U
        assertEquals(5.0, suggested.suggestedUnits, 0.001)

        viewModel.onRegisterDose()
        advanceUntilIdle()

        assertEquals(1, historyRepo.records.value.size)
        assertEquals(5.0, historyRepo.records.value.first().appliedUnits, 0.001)
        assertEquals("", viewModel.uiState.value.glucoseInput)
        // Por defecto activeInsulinEnabled = false -> no descuenta insulina activa
        assertEquals(0.0, viewModel.uiState.value.activeInsulinUnits, 0.01)
        assertEquals(120, reminderScheduler.lastPostDoseDelayMinutes)

        // Si el usuario la habilita en Ajustes, entonces sí calcula insulina activa
        settingsRepo.updateParameters(settingsRepo.state.value.copy(activeInsulinEnabled = true))
        advanceUntilIdle()
        assertEquals(5.0, viewModel.uiState.value.activeInsulinUnits, 0.01)

        collectJob.cancel()
    }

    @Test
    fun `toggling basal today marks and clears daily basal status`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val mealsRepo = FakeMealPresetRepository()
        val historyRepo = FakeDoseHistoryRepository()
        val fakeClock = 1_765_100_000_000L

        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = mealsRepo,
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { fakeClock },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBasalAppliedToday)

        viewModel.onToggleBasalToday()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBasalAppliedToday)

        viewModel.onToggleBasalToday()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBasalAppliedToday)

        collectJob.cancel()
    }

    @Test
    fun `selecting quick extra and catalog food updates bolus and speech label`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val mealsRepo = FakeMealPresetRepository()
        val historyRepo = FakeDoseHistoryRepository()

        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = mealsRepo,
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { 1_765_100_000_000L },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        // En rango (120 mg/dL) + 3 masas de empanada (3 * 13.5g = 40.5g / 15g = 2.7 U -> 3 U)
        viewModel.onGlucoseChanged("120")
        val empanada = CommonFoodsCatalog.all.first { it.id == "cf_empanada" }
        viewModel.onAddCatalogFood(empanada, 3)
        advanceUntilIdle()

        val suggested = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        assertEquals(3.0, suggested.suggestedUnits, 0.001)
        assertTrue(suggested.monkeyMessage.contains("3x Masa de empanada"))

        collectJob.cancel()
    }

    @Test
    fun `registering dose with custom units and note stores them and reset clears draft`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val historyRepo = FakeDoseHistoryRepository()

        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { 1_765_100_000_000L },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onGlucoseChanged("220")
        advanceUntilIdle()
        viewModel.onRegisterDose(customAppliedUnits = 3.5, note = "  Cena cumple ")
        advanceUntilIdle()

        val saved = historyRepo.records.value.first()
        assertEquals(3.5, saved.appliedUnits, 0.001)
        assertEquals("Cena cumple", saved.note)

        viewModel.onGlucoseChanged("180")
        viewModel.onToggleMeal(DefaultMeals.list.first())
        viewModel.onToggleExercise(true)
        advanceUntilIdle()
        viewModel.onResetDraft()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.glucoseInput)
        assertTrue(state.selectedMeals.isEmpty())
        assertFalse(state.isExercisePlanned)

        collectJob.cancel()
    }

    @Test
    fun `registering hypoglycemia saves 0 U record and schedules 15-minute recheck timer`() = runTest {
        val historyRepo = FakeDoseHistoryRepository()
        val scheduler = FakeReminderScheduler()
        val now = 1_765_100_000_000L

        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = scheduler,
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { now },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onGlucoseChanged("64")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.calculation is BolusCalculationResult.HypoglycemiaAlert)

        viewModel.onRegisterHypoglycemia(startFifteenMinTimer = true)
        advanceUntilIdle()

        val saved = historyRepo.records.value.single()
        assertEquals(64, saved.glucoseMgDl)
        assertEquals(0.0, saved.appliedUnits, 0.001)
        assertEquals(now + 15 * 60_000L, scheduler.lastHypoTriggerAtMillis)
        assertEquals(now + 15 * 60_000L, viewModel.uiState.value.hypoTimerEndEpochMillis)

        viewModel.onCancelHypoTimer()
        advanceUntilIdle()
        assertEquals(null, scheduler.lastHypoTriggerAtMillis)
        assertEquals(null, viewModel.uiState.value.hypoTimerEndEpochMillis)

        collectJob.cancel()
    }

    @Test
    fun `undoing last dose deletes record, cancels post-dose reminder and restores draft`() = runTest {
        val historyRepo = FakeDoseHistoryRepository()
        val scheduler = FakeReminderScheduler()
        val now = 1_765_100_000_000L

        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(InsulinParameters(postMealReminderEnabled = true)),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = scheduler,
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { now },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onGlucoseChanged("220")
        viewModel.onToggleMeal(DefaultMeals.list.first())
        advanceUntilIdle()

        viewModel.onRegisterDose()
        advanceUntilIdle()
        val savedId = historyRepo.records.value.single().id
        assertEquals(120, scheduler.lastPostDoseDelayMinutes)
        assertEquals("", viewModel.uiState.value.glucoseInput)

        viewModel.onUndoLastDose(savedId)
        advanceUntilIdle()
        assertTrue(historyRepo.records.value.isEmpty())
        assertEquals(null, scheduler.lastPostDoseDelayMinutes)
        assertEquals("220", viewModel.uiState.value.glucoseInput)
        assertEquals(1, viewModel.uiState.value.selectedMeals.size)

        collectJob.cancel()
    }

    @Test
    fun `resetting draft clears manual time slot override`() = runTest {
        // 10:00 UTC -> MORNING automáticamente
        val morningUtc = 1_765_792_800_000L
        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(InsulinParameters(useTimeSlotParameters = true)),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = FakeDoseHistoryRepository(),
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { morningUtc },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        assertEquals(DayTimeSlot.MORNING, viewModel.uiState.value.activeTimeSlot)

        viewModel.onSelectTimeSlot(DayTimeSlot.NIGHT)
        advanceUntilIdle()
        assertEquals(DayTimeSlot.NIGHT, viewModel.uiState.value.activeTimeSlot)
        assertTrue(viewModel.uiState.value.isTimeSlotOverridden)

        viewModel.onResetDraft()
        advanceUntilIdle()
        assertEquals(DayTimeSlot.MORNING, viewModel.uiState.value.activeTimeSlot)
        assertFalse(viewModel.uiState.value.isTimeSlotOverridden)

        collectJob.cancel()
    }

    @Test
    fun `selecting trend arrow persists on dose record, clears on reset and restores on undo`() = runTest {
        val historyRepo = FakeDoseHistoryRepository()
        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { 1_765_100_000_000L },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.onGlucoseChanged("220")
        viewModel.onSelectTrend(GlucoseTrend.RISING_FAST)
        advanceUntilIdle()
        assertEquals(GlucoseTrend.RISING_FAST, viewModel.uiState.value.selectedTrend)

        // Tocar la misma flecha la deselecciona
        viewModel.onSelectTrend(GlucoseTrend.RISING_FAST)
        advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.selectedTrend)

        viewModel.onSelectTrend(GlucoseTrend.FALLING)
        advanceUntilIdle()
        viewModel.onRegisterDose()
        advanceUntilIdle()

        val saved = historyRepo.records.value.single()
        assertEquals(GlucoseTrend.FALLING, saved.glucoseTrend)
        assertEquals(null, viewModel.uiState.value.selectedTrend)

        viewModel.onUndoLastDose(saved.id)
        advanceUntilIdle()
        assertEquals(GlucoseTrend.FALLING, viewModel.uiState.value.selectedTrend)
        assertEquals("220", viewModel.uiState.value.glucoseInput)

        viewModel.onResetDraft()
        advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.selectedTrend)

        collectJob.cancel()
    }

    @Test
    fun `high-fat split dose flow registers first half, supports undo, completes and dismisses`() = runTest {
        val historyRepo = FakeDoseHistoryRepository()
        val scheduler = FakeReminderScheduler()
        val now = 1_765_100_000_000L

        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(InsulinParameters(postMealReminderEnabled = true)),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = scheduler,
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { now },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val asado = CommonFoodsCatalog.all.first { it.id == "cf_carne_asado" }
        viewModel.onGlucoseChanged("220")
        viewModel.onAddCatalogFood(asado, 1)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasHighFatFoodSelected)

        viewModel.onToggleHighFatMeal(true)
        advanceUntilIdle()
        val suggested = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        assertEquals(2.0, suggested.suggestedUnits, 0.001)
        assertEquals(1.0, suggested.splitDosePlan!!.firstDoseUnits, 0.001)
        assertEquals(1.0, suggested.splitDosePlan!!.secondDoseUnits, 0.001)

        viewModel.onRegisterSplitFirstDose()
        advanceUntilIdle()

        val firstRecord = historyRepo.records.value.single()
        assertEquals(1.0, firstRecord.appliedUnits, 0.001)
        assertEquals(null, scheduler.lastPostDoseDelayMinutes)
        assertEquals(now + 90 * 60_000L, scheduler.lastSplitTriggerAtMillis)
        assertEquals(1.0, scheduler.lastSplitRemainingUnits!!, 0.001)
        assertEquals(now + 90 * 60_000L, viewModel.uiState.value.pendingSplitDose?.triggerAtEpochMillis)

        // Deshacer cancela alarma, limpia pendiente y restaura borrador
        viewModel.onUndoLastDose(firstRecord.id)
        advanceUntilIdle()
        assertTrue(historyRepo.records.value.isEmpty())
        assertEquals(null, scheduler.lastSplitTriggerAtMillis)
        assertEquals(null, viewModel.uiState.value.pendingSplitDose)
        assertEquals("220", viewModel.uiState.value.glucoseInput)
        assertTrue(viewModel.uiState.value.isHighFatMeal)

        // Volver a registrar y completar 2.ª mitad con glucemia
        viewModel.onRegisterSplitFirstDose()
        advanceUntilIdle()
        viewModel.onCompleteSplitSecondDose("160")
        advanceUntilIdle()

        assertEquals(2, historyRepo.records.value.size)
        val secondRecord = historyRepo.records.value.first()
        assertEquals(160, secondRecord.glucoseMgDl)
        assertEquals(1.0, secondRecord.appliedUnits, 0.001)
        assertEquals(null, viewModel.uiState.value.pendingSplitDose)
        assertEquals(null, scheduler.lastSplitTriggerAtMillis)
        assertEquals(120, scheduler.lastPostDoseDelayMinutes)

        // Completar sin medir limpia pendiente sin crear registro con glucemia 0
        viewModel.onGlucoseChanged("220")
        viewModel.onToggleHighFatMeal(true)
        advanceUntilIdle()
        viewModel.onRegisterSplitFirstDose()
        advanceUntilIdle()
        val countBeforeWithoutGlucose = historyRepo.records.value.size
        viewModel.onCompleteSplitSecondDose(null)
        advanceUntilIdle()
        assertEquals(countBeforeWithoutGlucose, historyRepo.records.value.size)
        assertEquals(null, viewModel.uiState.value.pendingSplitDose)

        // Descartar limpia pendiente y cancela alarma
        viewModel.onGlucoseChanged("220")
        viewModel.onToggleHighFatMeal(true)
        advanceUntilIdle()
        viewModel.onRegisterSplitFirstDose()
        advanceUntilIdle()
        viewModel.onDismissPendingSplitDose()
        advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.pendingSplitDose)
        assertEquals(null, scheduler.lastSplitTriggerAtMillis)

        collectJob.cancel()
    }

    @Test
    fun `high-fat meal preset and catalog foods auto-activate split bolus and allow manual override`() = runTest {
        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = FakeDoseHistoryRepository(),
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { 1_765_100_000_000L },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val pizza = DefaultMeals.list.first { it.id == "meal_pizza" }
        viewModel.onGlucoseChanged("120")
        viewModel.onToggleMeal(pizza)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasHighFatFoodSelected)
        assertTrue(viewModel.uiState.value.isHighFatMeal)
        val pizzaCalc = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        assertTrue(pizzaCalc.splitDosePlan!!.isSplittable)

        // Apagar manualmente el switch mientras Pizza sigue seleccionada
        viewModel.onToggleHighFatMeal(false)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasHighFatFoodSelected)
        assertFalse(viewModel.uiState.value.isHighFatMeal)
        val pizzaOverridden = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        assertEquals(null, pizzaOverridden.splitDosePlan)

        // Quitar Pizza vuelve al estado automático (false)
        viewModel.onToggleMeal(pizza)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasHighFatFoodSelected)
        assertFalse(viewModel.uiState.value.isHighFatMeal)

        // Agregar Bizcochito desde el catálogo activa automáticamente comida grasa
        val bizcochito = CommonFoodsCatalog.all.first { it.id == "cf_bizcochito" }
        viewModel.onAddCatalogFood(bizcochito, 2)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasHighFatFoodSelected)
        assertTrue(viewModel.uiState.value.isHighFatMeal)

        // Reset limpia todo
        viewModel.onResetDraft()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isHighFatMeal)

        // Encender manualmente sin comidas grasas y limpiar con reset
        viewModel.onToggleHighFatMeal(true)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.hasHighFatFoodSelected)
        assertTrue(viewModel.uiState.value.isHighFatMeal)

        viewModel.onResetDraft()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isHighFatMeal)

        collectJob.cancel()
    }

    @Test
    fun `onToggleVoiceMute preserves base ISF and carbRatio when time slot parameters are enabled`() = runTest {
        val baseParams = InsulinParameters(
            sensitivityFactorMgDlPerUnit = 35,
            carbRatioGramsPerUnit = 15,
            useTimeSlotParameters = true,
            morningIsf = 28,
            morningCarbRatio = 10,
            afternoonIsf = 40,
            afternoonCarbRatio = 18,
            nightIsf = 50,
            nightCarbRatio = 20,
            isVoiceMuted = true
        )
        val settingsRepo = FakeSettingsRepository(baseParams)
        val morningUtc = 1_765_792_800_000L // 10:00 UTC -> MORNING
        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = FakeDoseHistoryRepository(),
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { morningUtc },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        assertEquals(28, viewModel.uiState.value.parameters.sensitivityFactorMgDlPerUnit)

        viewModel.onToggleVoiceMute()
        advanceUntilIdle()

        val persisted = settingsRepo.state.value
        assertFalse(persisted.isVoiceMuted)
        assertEquals(35, persisted.sensitivityFactorMgDlPerUnit)
        assertEquals(15, persisted.carbRatioGramsPerUnit)

        collectJob.cancel()
    }

    @Test
    fun `completing split second dose with customUnits records adjusted units`() = runTest {
        val historyRepo = FakeDoseHistoryRepository()
        val scheduler = FakeReminderScheduler()
        val now = 1_765_100_000_000L
        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = scheduler,
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { now },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onGlucoseChanged("220")
        viewModel.onToggleHighFatMeal(true)
        advanceUntilIdle()
        viewModel.onRegisterSplitFirstDose()
        advanceUntilIdle()

        viewModel.onCompleteSplitSecondDose("145", customUnits = 0.5)
        advanceUntilIdle()

        val secondRecord = historyRepo.records.value.first()
        assertEquals(145, secondRecord.glucoseMgDl)
        assertEquals(0.5, secondRecord.appliedUnits, 0.001)
        assertEquals(0.5, secondRecord.mealUnits, 0.001)
        assertEquals(null, viewModel.uiState.value.pendingSplitDose)

        collectJob.cancel()
    }

    @Test
    fun `onUndoClearBasal restores previous basal timestamp after clearing`() = runTest {
        val historyRepo = FakeDoseHistoryRepository()
        val now = 1_765_100_000_000L
        val viewModel = CalculatorViewModel(
            settingsRepository = FakeSettingsRepository(),
            mealPresetRepository = FakeMealPresetRepository(),
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            reminderScheduler = FakeReminderScheduler(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            computationDispatcher = testDispatcher,
            clockMillis = { now },
            zoneId = ZoneOffset.UTC
        )

        val emittedEffects = mutableListOf<CalculatorEffect>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        val effectsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { emittedEffects.add(it) }
        }
        advanceUntilIdle()

        viewModel.onToggleBasalToday()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBasalAppliedToday)

        viewModel.onToggleBasalToday()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBasalAppliedToday)
        val undoEffect = emittedEffects.filterIsInstance<CalculatorEffect.ShowUndoableBasalClear>().single()
        assertEquals(now, undoEffect.previousTimestampMillis)

        viewModel.onUndoClearBasal(undoEffect.previousTimestampMillis)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isBasalAppliedToday)

        effectsJob.cancel()
        collectJob.cancel()
    }
}

internal class FakeSettingsRepository(
    initial: InsulinParameters = InsulinParameters()
) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override fun observeParameters(): Flow<InsulinParameters> = state
    override suspend fun updateParameters(params: InsulinParameters) {
        state.value = params
    }
}

internal class FakeReminderScheduler : ReminderScheduler {
    var lastBasalEnabled: Boolean? = null
    var lastBasalHour: Int? = null
    var lastBasalMinute: Int? = null
    var lastPostDoseDelayMinutes: Int? = null
    var lastHypoTriggerAtMillis: Long? = null
    var lastSplitTriggerAtMillis: Long? = null
    var lastSplitRemainingUnits: Double? = null
    var lastSplitMealSummary: String? = null

    override fun syncBasalDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        lastBasalEnabled = enabled
        lastBasalHour = hour
        lastBasalMinute = minute
    }

    override fun schedulePostDoseReminder(delayMinutes: Int) {
        lastPostDoseDelayMinutes = delayMinutes
    }

    override fun cancelPostDoseReminder() {
        lastPostDoseDelayMinutes = null
    }

    override fun scheduleHypoRecheckReminder(triggerAtEpochMillis: Long) {
        lastHypoTriggerAtMillis = triggerAtEpochMillis
    }

    override fun cancelHypoRecheckReminder() {
        lastHypoTriggerAtMillis = null
    }

    override fun scheduleSplitDoseReminder(
        triggerAtEpochMillis: Long,
        remainingUnits: Double,
        mealSummary: String
    ) {
        lastSplitTriggerAtMillis = triggerAtEpochMillis
        lastSplitRemainingUnits = remainingUnits
        lastSplitMealSummary = mealSummary
    }

    override fun cancelSplitDoseReminder() {
        lastSplitTriggerAtMillis = null
        lastSplitRemainingUnits = null
        lastSplitMealSummary = null
    }
}

internal class FakeMealPresetRepository(
    initial: List<MealPreset> = DefaultMeals.list
) : MealPresetRepository {
    private val meals = MutableStateFlow(initial)
    override fun observeMeals(): Flow<List<MealPreset>> = meals
    override suspend fun upsertMeal(meal: MealPreset) {
        meals.value = meals.value.filterNot { it.id == meal.id } + meal
    }
    override suspend fun replaceAllMeals(meals: List<MealPreset>) {
        this.meals.value = meals
    }
    override suspend fun deleteMeal(id: String) {
        meals.value = meals.value.filterNot { it.id == id }
    }
    override suspend fun restoreDefaultMeals() {
        meals.value = DefaultMeals.list
    }
}

internal class FakeDoseHistoryRepository : DoseHistoryRepository {
    val records = MutableStateFlow<List<DoseRecord>>(emptyList())
    private val lastBasal = MutableStateFlow<Long?>(null)
    private val hypoTimerEnd = MutableStateFlow<Long?>(null)
    private val pendingSplitDose = MutableStateFlow<PendingSplitDose?>(null)

    override fun observeHistory(): Flow<List<DoseRecord>> = records
    override suspend fun addRecord(record: DoseRecord) {
        records.value = listOf(record) + records.value.filterNot { it.id == record.id }
    }
    override suspend fun updateRecord(record: DoseRecord) {
        records.value = records.value.map { if (it.id == record.id) record else it }
    }
    override suspend fun replaceAllRecords(records: List<DoseRecord>) {
        this.records.value = records
    }
    override suspend fun deleteRecord(id: String) {
        records.value = records.value.filterNot { it.id == id }
    }
    override fun observeLastBasalTimestamp(): Flow<Long?> = lastBasal
    override suspend fun markBasalAppliedToday(epochMillis: Long) {
        lastBasal.value = epochMillis
    }
    override suspend fun clearBasalToday() {
        lastBasal.value = null
    }
    override fun observeHypoTimerEndMillis(): Flow<Long?> = hypoTimerEnd
    override suspend fun setHypoTimerEndMillis(epochMillis: Long?) {
        hypoTimerEnd.value = epochMillis
    }

    override fun observePendingSplitDose(): Flow<PendingSplitDose?> = pendingSplitDose

    override suspend fun setPendingSplitDose(pending: PendingSplitDose?) {
        pendingSplitDose.value = pending
    }
}

private class FakeVoicePlayer : VoiceAnnouncementPlayer {
    override fun speak(result: BolusCalculationResult) = Unit
    override fun stop() = Unit
}
