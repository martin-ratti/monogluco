package com.monogluco.app.presentation.history

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.usecase.CalculateHistoryStatsUseCase
import com.monogluco.app.presentation.calculator.FakeDoseHistoryRepository
import com.monogluco.app.presentation.calculator.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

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
    fun `switching period filters records and recomputes stats accurately`() = runTest {
        val dayMillis = 24L * 60L * 60L * 1000L
        val now = 1_765_100_000_000L

        val historyRepo = FakeDoseHistoryRepository().apply {
            records.value = listOf(
                DoseRecord(
                    id = "recent",
                    timestampEpochMillis = now - 2 * dayMillis,
                    glucoseMgDl = 120,
                    mealSummary = "Pasta",
                    correctionUnits = 0.0,
                    mealUnits = 3.0,
                    appliedUnits = 3.0
                ),
                DoseRecord(
                    id = "month",
                    timestampEpochMillis = now - 15 * dayMillis,
                    glucoseMgDl = 210,
                    mealSummary = "Solo corrección",
                    correctionUnits = 2.0,
                    mealUnits = 0.0,
                    appliedUnits = 2.0
                ),
                DoseRecord(
                    id = "old",
                    timestampEpochMillis = now - 45 * dayMillis,
                    glucoseMgDl = 130,
                    mealSummary = "Papas",
                    correctionUnits = 0.0,
                    mealUnits = 2.0,
                    appliedUnits = 2.0
                )
            )
        }

        val viewModel = HistoryViewModel(
            doseHistoryRepository = historyRepo,
            settingsRepository = FakeSettingsRepository(),
            calculateHistoryStatsUseCase = CalculateHistoryStatsUseCase(),
            clockMillis = { now }
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        // Default DAYS_7 -> solo el registro de hace 2 días (100% en rango)
        assertEquals(1, viewModel.uiState.value.records.size)
        assertEquals(100, viewModel.uiState.value.stats.inRangePercent)

        // DAYS_14 -> sigue incluyendo solo hace 2 días (excluye el de hace 15 días)
        viewModel.onPeriodSelected(HistoryPeriodFilter.DAYS_14)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.records.size)

        viewModel.onPeriodSelected(HistoryPeriodFilter.DAYS_30)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.records.size)
        assertEquals(50, viewModel.uiState.value.stats.inRangePercent)

        viewModel.onPeriodSelected(HistoryPeriodFilter.ALL)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.records.size)
        assertEquals(3, viewModel.uiState.value.stats.totalControls)

        collectJob.cancel()
    }

    @Test
    fun `deleteRecord removes entry from history state`() = runTest {
        val now = 1_765_100_000_000L
        val historyRepo = FakeDoseHistoryRepository().apply {
            records.value = listOf(
                DoseRecord(
                    id = "to_delete",
                    timestampEpochMillis = now,
                    glucoseMgDl = 140,
                    mealSummary = "Pasta",
                    correctionUnits = 0.0,
                    mealUnits = 3.0,
                    appliedUnits = 3.0
                )
            )
        }

        val viewModel = HistoryViewModel(
            doseHistoryRepository = historyRepo,
            settingsRepository = FakeSettingsRepository(),
            calculateHistoryStatsUseCase = CalculateHistoryStatsUseCase(),
            clockMillis = { now }
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.records.size)

        viewModel.deleteRecord("to_delete")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.records.any { it.id == "to_delete" })

        collectJob.cancel()
    }

    @Test
    fun `updateRecord and restoreRecord persist edits and undo deletions`() = runTest {
        val now = 1_765_100_000_000L
        val initial = DoseRecord(
            id = "rec_1",
            timestampEpochMillis = now,
            glucoseMgDl = 140,
            mealSummary = "Pasta",
            correctionUnits = 0.0,
            mealUnits = 3.0,
            appliedUnits = 3.0
        )
        val historyRepo = FakeDoseHistoryRepository().apply {
            records.value = listOf(initial)
        }

        val viewModel = HistoryViewModel(
            doseHistoryRepository = historyRepo,
            settingsRepository = FakeSettingsRepository(),
            calculateHistoryStatsUseCase = CalculateHistoryStatsUseCase(),
            clockMillis = { now }
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.updateRecord(initial.copy(glucoseMgDl = 155, appliedUnits = 3.5, note = "  Cena  "))
        advanceUntilIdle()

        val updated = viewModel.uiState.value.records.single()
        assertEquals(155, updated.glucoseMgDl)
        assertEquals(3.5, updated.appliedUnits, 0.001)
        assertEquals("Cena", updated.note)

        viewModel.deleteRecord("rec_1")
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.records.size)

        viewModel.restoreRecord(updated)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.records.size)

        collectJob.cancel()
    }
}
