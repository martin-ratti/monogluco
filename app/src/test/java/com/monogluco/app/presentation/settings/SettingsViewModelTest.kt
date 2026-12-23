package com.monogluco.app.presentation.settings

import com.monogluco.app.domain.model.AppThemeMode
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.presentation.calculator.FakeReminderScheduler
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun `completeOnboarding saves custom normal range, ISF, carb ratio and marks onboarding done`() = runTest {
        val repo = FakeSettingsRepository(InsulinParameters(hasCompletedOnboarding = false))
        val scheduler = FakeReminderScheduler()
        val viewModel = SettingsViewModel(repo, scheduler)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.loadedParameters.collect {}
        }
        advanceUntilIdle()

        assertFalse(viewModel.loadedParameters.value!!.hasCompletedOnboarding)

        viewModel.completeOnboarding(
            normalRangeMin = 85,
            normalRangeMax = 160,
            targetGlucose = 150,
            sensitivityFactor = 35,
            carbRatio = 15,
            penStep = PenStep.HALF_UNIT,
            patientName = "  Mora  "
        )
        advanceUntilIdle()

        val saved = repo.state.value
        assertTrue(saved.hasCompletedOnboarding)
        assertEquals(85, saved.normalRangeMinMgDl)
        assertEquals(160, saved.normalRangeMaxMgDl)
        assertEquals(150, saved.targetGlucoseMgDl)
        assertEquals(35, saved.sensitivityFactorMgDlPerUnit)
        assertEquals(15, saved.carbRatioGramsPerUnit)
        assertEquals(PenStep.HALF_UNIT, saved.penStepUnits)
        assertEquals("Mora", saved.patientName)

        collectJob.cancel()
    }

    @Test
    fun `saveParameters clamps values, syncs basal reminder and cancels post-dose reminder when disabled`() = runTest {
        val repo = FakeSettingsRepository(InsulinParameters(postMealReminderEnabled = true))
        val scheduler = FakeReminderScheduler().apply { lastPostDoseDelayMinutes = 120 }
        val viewModel = SettingsViewModel(repo, scheduler)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.parameters.collect {}
        }
        advanceUntilIdle()

        viewModel.saveParameters(
            normalRangeMin = 40,
            normalRangeMax = 300,
            targetGlucose = 150,
            sensitivityFactor = 35,
            carbRatio = 15,
            maxSafeDose = 2.0,
            penStep = PenStep.ONE_UNIT,
            roundingMode = DoseRoundingMode.NEAREST,
            activeInsulinEnabled = true,
            activeInsulinHours = 8.0,
            exerciseReductionPercent = 20,
            basalReminderEnabled = true,
            basalReminderHour = 22,
            basalReminderMinute = 15,
            postMealReminderEnabled = false
        )
        advanceUntilIdle()

        val saved = repo.state.value
        assertEquals(50, saved.normalRangeMinMgDl)
        assertEquals(260, saved.normalRangeMaxMgDl)
        assertEquals(2.0, saved.maxSafeDoseUnits, 0.001)
        assertEquals(6.0, saved.activeInsulinDurationHours, 0.001)
        assertTrue(saved.activeInsulinEnabled)
        assertEquals(true, scheduler.lastBasalEnabled)
        assertEquals(22, scheduler.lastBasalHour)
        assertEquals(null, scheduler.lastPostDoseDelayMinutes)

        collectJob.cancel()
    }

    @Test
    fun `setThemeMode persists chosen dark or light mode immediately`() = runTest {
        val repo = FakeSettingsRepository(InsulinParameters(themeMode = AppThemeMode.SYSTEM))
        val viewModel = SettingsViewModel(repo, FakeReminderScheduler())

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.loadedParameters.collect {}
        }
        advanceUntilIdle()

        viewModel.setThemeMode(AppThemeMode.DARK)
        advanceUntilIdle()
        assertEquals(AppThemeMode.DARK, repo.state.value.themeMode)

        viewModel.setThemeMode(AppThemeMode.LIGHT)
        advanceUntilIdle()
        assertEquals(AppThemeMode.LIGHT, repo.state.value.themeMode)

        collectJob.cancel()
    }

    @Test
    fun `setThemeMode before loadedParameters emits preserves hasCompletedOnboarding and settings`() = runTest {
        val repo = FakeSettingsRepository(
            InsulinParameters(
                hasCompletedOnboarding = true,
                targetGlucoseMgDl = 135,
                themeMode = AppThemeMode.SYSTEM
            )
        )
        val viewModel = SettingsViewModel(repo, FakeReminderScheduler())

        // Sin colectar loadedParameters aún (loadedParameters.value == null)
        viewModel.setThemeMode(AppThemeMode.DARK)
        advanceUntilIdle()

        assertTrue(repo.state.value.hasCompletedOnboarding)
        assertEquals(135, repo.state.value.targetGlucoseMgDl)
        assertEquals(AppThemeMode.DARK, repo.state.value.themeMode)
    }

    @Test
    fun `saveParameters clamps target within normal range and preserves basal reminder minutes`() = runTest {
        val repo = FakeSettingsRepository()
        val scheduler = FakeReminderScheduler()
        val viewModel = SettingsViewModel(repo, scheduler)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.parameters.collect {}
        }
        advanceUntilIdle()

        viewModel.saveParameters(
            normalRangeMin = 90,
            normalRangeMax = 140,
            targetGlucose = 180,
            sensitivityFactor = 35,
            carbRatio = 15,
            maxSafeDose = 15.0,
            penStep = PenStep.ONE_UNIT,
            roundingMode = DoseRoundingMode.NEAREST,
            activeInsulinEnabled = false,
            activeInsulinHours = 4.0,
            exerciseReductionPercent = 20,
            basalReminderEnabled = true,
            basalReminderHour = 21,
            basalReminderMinute = 30,
            postMealReminderEnabled = false
        )
        advanceUntilIdle()

        assertEquals(140, repo.state.value.targetGlucoseMgDl)
        assertEquals(21, repo.state.value.basalReminderHour)
        assertEquals(30, repo.state.value.basalReminderMinute)
        assertEquals(30, scheduler.lastBasalMinute)

        collectJob.cancel()
    }

    @Test
    fun `saveParameters persists trendAdjustmentEnabled preference`() = runTest {
        val repo = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repo, FakeReminderScheduler())

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.parameters.collect {}
        }
        advanceUntilIdle()

        assertFalse(repo.state.value.trendAdjustmentEnabled)

        viewModel.saveParameters(
            normalRangeMin = 80,
            normalRangeMax = 150,
            targetGlucose = 150,
            sensitivityFactor = 35,
            carbRatio = 15,
            maxSafeDose = 15.0,
            penStep = PenStep.ONE_UNIT,
            roundingMode = DoseRoundingMode.NEAREST,
            activeInsulinEnabled = false,
            activeInsulinHours = 4.0,
            trendAdjustmentEnabled = true,
            exerciseReductionPercent = 20
        )
        advanceUntilIdle()

        assertTrue(repo.state.value.trendAdjustmentEnabled)
        collectJob.cancel()
    }

    @Test
    fun `setPatientName trims, caps at 60 chars, clears, and preserves existing settings`() = runTest {
        val repo = FakeSettingsRepository(
            InsulinParameters(
                hasCompletedOnboarding = true,
                targetGlucoseMgDl = 140
            )
        )
        val viewModel = SettingsViewModel(repo, FakeReminderScheduler())

        val longName = "  " + "A".repeat(75) + "  "
        viewModel.setPatientName(longName)
        advanceUntilIdle()

        assertEquals("A".repeat(60), repo.state.value.patientName)
        assertTrue(repo.state.value.hasCompletedOnboarding)
        assertEquals(140, repo.state.value.targetGlucoseMgDl)

        viewModel.setPatientName("   ")
        advanceUntilIdle()
        assertEquals("", repo.state.value.patientName)
    }
}
