package com.monogluco.app.presentation.settings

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
            penStep = PenStep.HALF_UNIT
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

        collectJob.cancel()
    }
}
