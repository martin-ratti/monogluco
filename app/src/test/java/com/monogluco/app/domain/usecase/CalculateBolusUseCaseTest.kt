package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.model.PortionSize
import com.monogluco.app.domain.model.SelectedMeal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateBolusUseCaseTest {

    private val useCase = CalculateBolusUseCase()

    // Parámetros reales actuales: objetivo 150, 1U = -35 mg/dL, 1U = 15g carbos, rango normal 80..150
    private val defaultParams = InsulinParameters(
        targetGlucoseMgDl = 150,
        sensitivityFactorMgDlPerUnit = 35,
        carbRatioGramsPerUnit = 15,
        normalRangeMinMgDl = 80,
        normalRangeMaxMgDl = 150,
        maxSafeDoseUnits = 15.0,
        penStepUnits = PenStep.ONE_UNIT,
        roundingMode = DoseRoundingMode.NEAREST,
        activeInsulinDurationHours = 4.0,
        exerciseReductionPercent = 20
    )

    private val papasMeal = MealPreset(
        id = "papas",
        name = "Porción de papas",
        emoji = "🥔",
        inputMode = MealInputMode.CARBS_GRAMS,
        carbsGrams = 30
    )

    private val pastasMeal = MealPreset(
        id = "pastas",
        name = "Plato de pastas",
        emoji = "🍝",
        inputMode = MealInputMode.CARBS_GRAMS,
        carbsGrams = 60
    )

    @Test
    fun `empty input returns WaitingInput with IDLE mood`() {
        val result = useCase(glucoseInput = "   ", selectedMeals = emptyList(), params = defaultParams)
        assertTrue(result is BolusCalculationResult.WaitingInput)
        assertEquals(MonkeyMood.IDLE, result.mood)
    }

    @Test
    fun `correction only with real ISF 35 calculates exact 2 units for 220 mgdL`() {
        val result = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.0, result.rawCorrectionUnits, 0.001)
        assertEquals(0.0, result.rawMealUnits, 0.001)
        assertEquals(2.0, result.suggestedUnits, 0.001)
        assertEquals(MonkeyMood.SPEAKING_DOSE, result.mood)
        assertTrue(result.monkeyMessage.contains("2 unidades"))
    }

    @Test
    fun `correction plus papas 30g at ratio 15 calculates 4 units and mentions meal`() {
        val result = useCase(
            glucoseInput = "220",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.MEDIUM)),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.0, result.rawCorrectionUnits, 0.001)
        assertEquals(2.0, result.rawMealUnits, 0.001)
        assertEquals(4.0, result.suggestedUnits, 0.001)
        assertTrue(result.monkeyMessage.contains("Porción de papas"))
        assertTrue(result.monkeyMessage.contains("4 unidades"))
    }

    @Test
    fun `correction plus pastas 60g at ratio 15 calculates 6 units`() {
        val result = useCase(
            glucoseInput = "220",
            selectedMeals = listOf(SelectedMeal(pastasMeal, PortionSize.MEDIUM)),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.0, result.rawCorrectionUnits, 0.001)
        assertEquals(4.0, result.rawMealUnits, 0.001)
        assertEquals(6.0, result.suggestedUnits, 0.001)
    }

    @Test
    fun `changing carb ratio in settings automatically recalculates carb-based meals`() {
        val updatedParams = defaultParams.copy(carbRatioGramsPerUnit = 10)
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.MEDIUM)),
            params = updatedParams
        ) as BolusCalculationResult.SuggestedDose

        // 30g / 10g = 3.0 U (en vez de 2.0 U cuando el ratio era 15g)
        assertEquals(0.0, result.rawCorrectionUnits, 0.001)
        assertEquals(3.0, result.rawMealUnits, 0.001)
        assertEquals(3.0, result.suggestedUnits, 0.001)
    }

    @Test
    fun `glucose within custom normal range returns 0 correction and HAPPY_IN_RANGE mood`() {
        val customRangeParams = defaultParams.copy(
            normalRangeMinMgDl = 85,
            normalRangeMaxMgDl = 165,
            targetGlucoseMgDl = 150
        )
        val result = useCase(
            glucoseInput = "160",
            selectedMeals = emptyList(),
            params = customRangeParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.rawCorrectionUnits, 0.001)
        assertEquals(0.0, result.suggestedUnits, 0.001)
        assertEquals(MonkeyMood.HAPPY_IN_RANGE, result.mood)
        assertTrue(result.monkeyMessage.contains("85–165"))
    }

    @Test
    fun `glucose in normal range with meal suggests only meal units`() {
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.MEDIUM)),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.rawCorrectionUnits, 0.001)
        assertEquals(2.0, result.rawMealUnits, 0.001)
        assertEquals(2.0, result.suggestedUnits, 0.001)
        assertEquals(MonkeyMood.SPEAKING_DOSE, result.mood)
    }

    @Test
    fun `glucose below normalRangeMin triggers HypoglycemiaAlert even when meal is selected`() {
        val result = useCase(
            glucoseInput = "75",
            selectedMeals = listOf(SelectedMeal(pastasMeal, PortionSize.MEDIUM)),
            params = defaultParams
        )

        assertTrue(result is BolusCalculationResult.HypoglycemiaAlert)
        assertEquals(MonkeyMood.HYPO_ALERT, result.mood)
        assertTrue(result.monkeyMessage.contains("No te pongas insulina"))
    }

    @Test
    fun `unrealistic typo values are blocked with InvalidInput`() {
        val tooHigh = useCase(glucoseInput = "2500", selectedMeals = emptyList(), params = defaultParams)
        val tooLow = useCase(glucoseInput = "12", selectedMeals = emptyList(), params = defaultParams)

        assertTrue(tooHigh is BolusCalculationResult.InvalidInput)
        assertEquals(MonkeyMood.TYPO_BLOCKED, tooHigh.mood)
        assertTrue(tooLow is BolusCalculationResult.InvalidInput)
        assertEquals(MonkeyMood.TYPO_BLOCKED, tooLow.mood)
    }

    @Test
    fun `active insulin is subtracted to prevent stacking and triggers STACKING_WARNING`() {
        val result = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            activeInsulinUnits = 1.5,
            params = defaultParams.copy(penStepUnits = PenStep.HALF_UNIT)
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.0, result.rawCorrectionUnits, 0.001)
        assertEquals(1.5, result.activeInsulinSubtractedUnits, 0.001)
        assertEquals(0.5, result.suggestedUnits, 0.001)
        assertTrue(result.hasActiveInsulinWarning)
        assertEquals(MonkeyMood.STACKING_WARNING, result.mood)
    }

    @Test
    fun `exercise discount and floor rounding with half-unit pen work accurately`() {
        // 220 mg/dL (+2 U) + papas abundante (2 U * 1.35 = 2.7 U) = 4.7 U
        // Con ejercicio (-20%): 4.7 - 0.94 = 3.76 U
        // Con paso 0.5 U y FLOOR: 3.5 U
        val result = useCase(
            glucoseInput = "220",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.LARGE)),
            isExercisePlanned = true,
            params = defaultParams.copy(
                penStepUnits = PenStep.HALF_UNIT,
                roundingMode = DoseRoundingMode.FLOOR
            )
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.7, result.rawMealUnits, 0.01)
        assertEquals(0.94, result.exerciseDiscountUnits, 0.01)
        assertEquals(3.76, result.unroundedTotalUnits, 0.01)
        assertEquals(3.5, result.suggestedUnits, 0.001)
        assertFalse(result.exceedsMaxSafeDose)
    }

    @Test
    fun `dose above maxSafeDoseUnits sets exceedsMaxSafeDose warning flag`() {
        // 500 mg/dL -> (500 - 150) / 35 = 10 U + pastas (4 U) + extra 3 U = 17 U > max 15 U
        val result = useCase(
            glucoseInput = "500",
            selectedMeals = listOf(SelectedMeal(pastasMeal)),
            manualExtraUnits = 3.0,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(17.0, result.suggestedUnits, 0.001)
        assertTrue(result.exceedsMaxSafeDose)
        assertEquals(MonkeyMood.STACKING_WARNING, result.mood)
    }

    @Test
    fun `meal presets provide concrete everyday examples for small medium and large portions`() {
        val pizza = com.monogluco.app.domain.model.DefaultMeals.list.first { it.id == "meal_pizza" }
        assertEquals("1 porción y media", pizza.exampleFor(PortionSize.SMALL))
        assertEquals("2 porciones normales", pizza.exampleFor(PortionSize.MEDIUM))
        assertEquals("3 porciones", pizza.exampleFor(PortionSize.LARGE))

        // Comida personalizada sin ejemplos propios cae al texto guía por defecto
        val custom = MealPreset(id = "custom_1", name = "Arroz", emoji = "🍚", carbsGrams = 45)
        assertEquals(PortionSize.SMALL.defaultExample, custom.exampleFor(PortionSize.SMALL))
        assertEquals(PortionSize.MEDIUM.defaultExample, custom.exampleFor(PortionSize.MEDIUM))
        assertEquals(PortionSize.LARGE.defaultExample, custom.exampleFor(PortionSize.LARGE))
    }
}
