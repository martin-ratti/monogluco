package com.monogluco.app.presentation.calculator

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DefaultMeals
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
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
    fun `entering glucose and toggling meal reactively computes bolus and registers dose`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val mealsRepo = FakeMealPresetRepository()
        val historyRepo = FakeDoseHistoryRepository()
        var fakeClock = 1_765_100_000_000L

        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = mealsRepo,
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            clockMillis = { fakeClock },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        // Ingresa 220 mg/dL (con ISF 35 -> 2 U) + Porción de papas (30g / 15g -> 2 U) = 4 U
        viewModel.onGlucoseChanged("220")
        val papas = DefaultMeals.list.first { it.id == "meal_papas" }
        viewModel.onToggleMeal(papas)
        advanceUntilIdle()

        val suggested = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        assertEquals(4.0, suggested.suggestedUnits, 0.001)

        // Registrar aplicación guarda en historial, limpia inputs y actualiza insulina activa
        viewModel.onRegisterDose()
        advanceUntilIdle()

        assertEquals(1, historyRepo.records.value.size)
        assertEquals(4.0, historyRepo.records.value.first().appliedUnits, 0.001)
        assertEquals("", viewModel.uiState.value.glucoseInput)
        assertEquals(4.0, viewModel.uiState.value.activeInsulinUnits, 0.01)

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
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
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
    fun `selecting quick extra option adds carbs-based units to suggested bolus`() = runTest {
        val settingsRepo = FakeSettingsRepository()
        val mealsRepo = FakeMealPresetRepository()
        val historyRepo = FakeDoseHistoryRepository()

        val viewModel = CalculatorViewModel(
            settingsRepository = settingsRepo,
            mealPresetRepository = mealsRepo,
            doseHistoryRepository = historyRepo,
            voicePlayer = FakeVoicePlayer(),
            calculateBolusUseCase = CalculateBolusUseCase(),
            calculateActiveInsulinUseCase = CalculateActiveInsulinUseCase(),
            clockMillis = { 1_765_100_000_000L },
            zoneId = ZoneOffset.UTC
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        // En rango (120 mg/dL) + Postre o vaso dulce (30g / ratio 15g = 2 U)
        viewModel.onGlucoseChanged("120")
        viewModel.onSelectQuickExtra(QuickExtraOption.SWEET_OR_DRINK)
        advanceUntilIdle()

        val suggested = viewModel.uiState.value.calculation as BolusCalculationResult.SuggestedDose
        assertEquals(2.0, suggested.suggestedUnits, 0.001)
        assertEquals(2.0, viewModel.uiState.value.totalExtraUnits, 0.001)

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

private class FakeMealPresetRepository(
    initial: List<MealPreset> = DefaultMeals.list
) : MealPresetRepository {
    private val meals = MutableStateFlow(initial)
    override fun observeMeals(): Flow<List<MealPreset>> = meals
    override suspend fun upsertMeal(meal: MealPreset) {
        meals.value = meals.value.filterNot { it.id == meal.id } + meal
    }
    override suspend fun deleteMeal(id: String) {
        meals.value = meals.value.filterNot { it.id == id }
    }
}

private class FakeDoseHistoryRepository : DoseHistoryRepository {
    val records = MutableStateFlow<List<DoseRecord>>(emptyList())
    private val lastBasal = MutableStateFlow<Long?>(null)

    override fun observeHistory(): Flow<List<DoseRecord>> = records
    override suspend fun addRecord(record: DoseRecord) {
        records.value = listOf(record) + records.value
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
}

private class FakeVoicePlayer : VoiceAnnouncementPlayer {
    override fun speak(result: BolusCalculationResult) = Unit
    override fun stop() = Unit
}
