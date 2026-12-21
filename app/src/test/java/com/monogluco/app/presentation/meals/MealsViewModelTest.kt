package com.monogluco.app.presentation.meals

import com.monogluco.app.domain.model.DefaultMeals
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.presentation.calculator.FakeMealPresetRepository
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
class MealsViewModelTest {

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
    fun `saveMeal trims name, applies default emoji with deterministic id, and ignores blank names`() = runTest {
        val mealsRepo = FakeMealPresetRepository(initial = emptyList())
        val viewModel = MealsViewModel(
            mealPresetRepository = mealsRepo,
            settingsRepository = FakeSettingsRepository(),
            clockMillis = { 123_456L }
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.saveMeal(
            existingId = null,
            name = "   ",
            emoji = "",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 0.0,
            carbsGrams = 30
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.meals.isEmpty())

        viewModel.saveMeal(
            existingId = null,
            name = "  Tarta de jamón y queso  ",
            emoji = "   ",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = -1.0,
            carbsGrams = 30,
            smallExample = " 1 porción ",
            mediumExample = " 2 porciones ",
            largeExample = " 3 porciones ",
            isHighFat = true
        )
        advanceUntilIdle()

        val saved = viewModel.uiState.value.meals.single()
        assertEquals("meal_123456", saved.id)
        assertEquals("Tarta de jamón y queso", saved.name)
        assertEquals("🍽️", saved.emoji)
        assertEquals(0.0, saved.insulinUnits, 0.001)
        assertEquals(30, saved.carbsGrams)
        assertEquals("1 porción", saved.smallExample)
        assertTrue(saved.isHighFat)
        assertTrue(DefaultMeals.list.first { it.id == "meal_pizza" }.isHighFat)

        collectJob.cancel()
    }

    @Test
    fun `deleteMeal removes preset by id`() = runTest {
        val mealsRepo = FakeMealPresetRepository()
        val viewModel = MealsViewModel(
            mealPresetRepository = mealsRepo,
            settingsRepository = FakeSettingsRepository()
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val targetId = DefaultMeals.list.first().id
        viewModel.deleteMeal(targetId)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.meals.any { it.id == targetId })
        collectJob.cancel()
    }

    @Test
    fun `restoreDefaults repopulates default meals when list is empty`() = runTest {
        val mealsRepo = FakeMealPresetRepository(initial = emptyList())
        val viewModel = MealsViewModel(
            mealPresetRepository = mealsRepo,
            settingsRepository = FakeSettingsRepository()
        )

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.meals.isEmpty())

        viewModel.restoreDefaults()
        advanceUntilIdle()

        assertEquals(DefaultMeals.list.size, viewModel.uiState.value.meals.size)
        collectJob.cancel()
    }
}
