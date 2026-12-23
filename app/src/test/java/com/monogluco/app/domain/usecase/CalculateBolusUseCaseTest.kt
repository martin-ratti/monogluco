package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.DefaultMeals
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.GlucoseTrend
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
        name = "Papas",
        emoji = "🥔",
        inputMode = MealInputMode.CARBS_GRAMS,
        carbsGrams = 30
    )

    private val pastasMeal = MealPreset(
        id = "pastas",
        name = "Pastas",
        emoji = "🍝",
        inputMode = MealInputMode.CARBS_GRAMS,
        carbsGrams = 60
    )

    @Test
    fun `empty input returns WaitingInput with IDLE mood and names selected meal if any`() {
        val plain = useCase(glucoseInput = "   ", selectedMeals = emptyList(), params = defaultParams)
        assertTrue(plain is BolusCalculationResult.WaitingInput)
        assertEquals(MonkeyMood.IDLE, plain.mood)

        val withMeal = useCase(
            glucoseInput = "",
            selectedMeals = listOf(SelectedMeal(pastasMeal)),
            params = defaultParams
        )
        assertTrue(withMeal is BolusCalculationResult.WaitingInput)
        assertTrue(withMeal.monkeyMessage.contains("Pastas"))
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
        assertEquals(MonkeyMood.HIGH_WORRIED, result.mood)
        assertTrue(result.monkeyMessage.contains("2 unidades"))
    }

    @Test
    fun `high glucose moods scale relative to configured normalRangeMax`() {
        // Default max = 150 -> 185 = SPEAKING_DOSE, 200 & 269 = HIGH_WORRIED, 270 = VERY_HIGH_WORRIED
        val mildHigh = useCase("185", emptyList(), params = defaultParams) as BolusCalculationResult.SuggestedDose
        val modLowBound = useCase("200", emptyList(), params = defaultParams) as BolusCalculationResult.SuggestedDose
        val modHighBound = useCase("269", emptyList(), params = defaultParams) as BolusCalculationResult.SuggestedDose
        val veryHigh = useCase("270", emptyList(), params = defaultParams) as BolusCalculationResult.SuggestedDose

        assertEquals(MonkeyMood.SPEAKING_DOSE, mildHigh.mood)
        assertEquals(MonkeyMood.HIGH_WORRIED, modLowBound.mood)
        assertEquals(MonkeyMood.HIGH_WORRIED, modHighBound.mood)
        assertEquals(MonkeyMood.VERY_HIGH_WORRIED, veryHigh.mood)
        assertTrue(veryHigh.monkeyMessage.contains("bastante alta"))
        assertTrue(veryHigh.monkeyMessage.contains("tomá agua"))

        // Custom max = 140 -> 190 = HIGH_WORRIED (+50), 260 = VERY_HIGH_WORRIED (+120)
        val customParams = defaultParams.copy(normalRangeMaxMgDl = 140, targetGlucoseMgDl = 130)
        val customMod = useCase("190", emptyList(), params = customParams) as BolusCalculationResult.SuggestedDose
        val customVery = useCase("260", emptyList(), params = customParams) as BolusCalculationResult.SuggestedDose
        assertEquals(MonkeyMood.HIGH_WORRIED, customMod.mood)
        assertEquals(MonkeyMood.VERY_HIGH_WORRIED, customVery.mood)
    }

    @Test
    fun `single digit 1 to 9 waits calmly while 0 and 10 to 19 show invalid low message`() {
        listOf("1", "2", "9").forEach { digit ->
            val waiting = useCase(digit, emptyList(), params = defaultParams)
            assertTrue("Expected WaitingInput for $digit", waiting is BolusCalculationResult.WaitingInput)
            assertEquals(MonkeyMood.IDLE, waiting.mood)
            assertTrue(waiting.monkeyMessage.contains("Seguí escribiendo"))
        }

        val zero = useCase("0", emptyList(), params = defaultParams)
        assertTrue(zero is BolusCalculationResult.InvalidInput)
        assertEquals(MonkeyMood.TYPO_BLOCKED, zero.mood)
        assertTrue(zero.monkeyMessage.contains("demasiado bajo"))

        val fifteen = useCase("15", emptyList(), params = defaultParams)
        assertTrue(fifteen is BolusCalculationResult.InvalidInput)
        assertEquals(MonkeyMood.TYPO_BLOCKED, fifteen.mood)
        assertTrue(fifteen.monkeyMessage.contains("demasiado bajo"))
    }

    @Test
    fun `patientName personalizes greeting and in-range streak celebrations`() {
        val namedParams = defaultParams.copy(patientName = "Mora Gómez")

        val greeting = useCase("", emptyList(), params = namedParams) as BolusCalculationResult.WaitingInput
        assertTrue(greeting.monkeyMessage.contains("¡Hola Mora!"))

        val inRange = useCase("120", emptyList(), params = namedParams) as BolusCalculationResult.SuggestedDose
        assertEquals(MonkeyMood.HAPPY_IN_RANGE, inRange.mood)
        assertTrue(inRange.monkeyMessage.contains("Mora"))

        val streak = useCase("120", emptyList(), inRangeStreak = 3, params = namedParams) as BolusCalculationResult.SuggestedDose
        assertTrue(streak.monkeyMessage.contains("Mora"))
        assertTrue(streak.monkeyMessage.contains("4 controles seguidos"))
    }

    @Test
    fun `slightly high glucose rounding to 0 U uses CALM_SLIGHTLY_HIGH instead of HAPPY_IN_RANGE`() {
        val result = useCase(
            glucoseInput = "160",
            selectedMeals = emptyList(),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.suggestedUnits, 0.001)
        assertEquals(MonkeyMood.CALM_SLIGHTLY_HIGH, result.mood)
        assertTrue(result.monkeyMessage.contains("apenitas arriba"))
        assertTrue(result.monkeyMessage.contains("0 unidades"))
    }

    @Test
    fun `slightly high glucose plus meal never says serian 0 unidades pero`() {
        val result = useCase(
            glucoseInput = "160",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.MEDIUM)),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.0, result.suggestedUnits, 0.001)
        assertFalse(result.monkeyMessage.contains("serían 0"))
        assertTrue(result.monkeyMessage.contains("Papas"))
        assertTrue(result.monkeyMessage.contains("2 unidades"))
    }

    @Test
    fun `in range glucose with earlier active insulin and no meal stays HAPPY_IN_RANGE`() {
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = emptyList(),
            activeInsulinUnits = 2.0,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.suggestedUnits, 0.001)
        assertEquals(0.0, result.activeInsulinSubtractedUnits, 0.001)
        assertFalse(result.hasActiveInsulinWarning)
        assertEquals(MonkeyMood.HAPPY_IN_RANGE, result.mood)
    }

    @Test
    fun `extra food without main meal mentions extra food name in speech`() {
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = emptyList(),
            manualExtraUnits = 2.0,
            extraFoodLabel = "Postre o vaso dulce",
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(2.0, result.suggestedUnits, 0.001)
        assertTrue(result.monkeyMessage.contains("Postre o vaso dulce"))
        assertTrue(result.monkeyMessage.contains("rango"))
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
        assertTrue(result.monkeyMessage.contains("Papas"))
        assertTrue(result.monkeyMessage.contains("4 unidades"))
    }

    @Test
    fun `changing carb ratio automatically recalculates carb-based meals`() {
        val updatedParams = defaultParams.copy(carbRatioGramsPerUnit = 10)
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.MEDIUM)),
            params = updatedParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.rawCorrectionUnits, 0.001)
        assertEquals(3.0, result.rawMealUnits, 0.001)
        assertEquals(3.0, result.suggestedUnits, 0.001)
    }

    @Test
    fun `glucose within custom normal range returns 0 correction and celebrates streak`() {
        val customRangeParams = defaultParams.copy(
            normalRangeMinMgDl = 85,
            normalRangeMaxMgDl = 165,
            targetGlucoseMgDl = 150
        )
        val result = useCase(
            glucoseInput = "160",
            selectedMeals = emptyList(),
            inRangeStreak = 3,
            params = customRangeParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.rawCorrectionUnits, 0.001)
        assertEquals(0.0, result.suggestedUnits, 0.001)
        assertEquals(MonkeyMood.HAPPY_IN_RANGE, result.mood)
        assertTrue(result.monkeyMessage.contains("4 controles seguidos"))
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
        val pizza = DefaultMeals.list.first { it.id == "meal_pizza" }
        assertEquals("1 porción común o 2 a la piedra", pizza.exampleFor(PortionSize.SMALL))
        assertEquals("2 porciones de pizza común", pizza.exampleFor(PortionSize.MEDIUM))
        assertEquals("3 porciones", pizza.exampleFor(PortionSize.LARGE))

        val custom = MealPreset(id = "custom_1", name = "Arroz", emoji = "🍚", carbsGrams = 45)
        assertEquals(PortionSize.SMALL.defaultExample, custom.exampleFor(PortionSize.SMALL))
    }

    @Test
    fun `effectiveForSlot applies morning afternoon and night parameters when enabled`() {
        val slotParams = defaultParams.copy(
            useTimeSlotParameters = true,
            morningIsf = 30,
            morningCarbRatio = 10,
            afternoonIsf = 35,
            afternoonCarbRatio = 15,
            nightIsf = 45,
            nightCarbRatio = 18
        )

        val morning = slotParams.effectiveForSlot(DayTimeSlot.MORNING)
        val night = slotParams.effectiveForSlot(DayTimeSlot.NIGHT)

        assertEquals(30, morning.sensitivityFactorMgDlPerUnit)
        assertEquals(10, morning.carbRatioGramsPerUnit)
        assertEquals(45, night.sensitivityFactorMgDlPerUnit)
        assertEquals(18, night.carbRatioGramsPerUnit)
    }

    @Test
    fun `active insulin offsets correction but never subtracts from new meal carbohydrates`() {
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = listOf(SelectedMeal(papasMeal, PortionSize.MEDIUM)),
            activeInsulinUnits = 3.0,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.rawCorrectionUnits, 0.001)
        assertEquals(2.0, result.rawMealUnits, 0.001)
        assertEquals(0.0, result.activeInsulinSubtractedUnits, 0.001)
        assertEquals(2.0, result.suggestedUnits, 0.001)
        assertFalse(result.hasActiveInsulinWarning)
    }

    @Test
    fun `nearest rounding uses symmetric half-up on 0_5, 1_5 and 2_5 boundaries`() {
        val halfMeal = MealPreset("m1", "Colación", "🍎", MealInputMode.DIRECT_UNITS, insulinUnits = 0.5)
        val oneHalfMeal = MealPreset("m2", "Desayuno", "🥐", MealInputMode.DIRECT_UNITS, insulinUnits = 1.5)
        val twoHalfMeal = MealPreset("m3", "Mila", "🍽️", MealInputMode.DIRECT_UNITS, insulinUnits = 2.5)

        val r05 = useCase("110", listOf(SelectedMeal(halfMeal)), params = defaultParams) as BolusCalculationResult.SuggestedDose
        val r15 = useCase("110", listOf(SelectedMeal(oneHalfMeal)), params = defaultParams) as BolusCalculationResult.SuggestedDose
        val r25 = useCase("110", listOf(SelectedMeal(twoHalfMeal)), params = defaultParams) as BolusCalculationResult.SuggestedDose

        assertEquals(1.0, r05.suggestedUnits, 0.001)
        assertEquals(2.0, r15.suggestedUnits, 0.001)
        assertEquals(3.0, r25.suggestedUnits, 0.001)
    }

    @Test
    fun `small meal in normal range rounding to 0 U explains pen rounding and names meal`() {
        val smallFruit = MealPreset("f1", "Fruta", "🍎", MealInputMode.CARBS_GRAMS, carbsGrams = 15)
        val result = useCase(
            glucoseInput = "110",
            selectedMeals = listOf(SelectedMeal(smallFruit, PortionSize.SMALL)),
            params = defaultParams.copy(roundingMode = DoseRoundingMode.FLOOR)
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, result.suggestedUnits, 0.001)
        assertTrue(result.monkeyMessage.contains("Fruta"))
        assertTrue(result.monkeyMessage.contains("redondeado para tu lapicera da 0 unidades"))
    }

    @Test
    fun `three or more food items are formatted with Spanish comma and y conjunction`() {
        val result = useCase(
            glucoseInput = "120",
            selectedMeals = listOf(SelectedMeal(pastasMeal), SelectedMeal(papasMeal)),
            manualExtraUnits = 2.0,
            extraFoodLabels = listOf("Helado"),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertTrue(result.monkeyMessage.contains("Pastas, Papas y Helado"))
    }

    @Test
    fun `glucose near normal range minimum with meal adds gentle pre-meal eating tip`() {
        val result = useCase(
            glucoseInput = "84",
            selectedMeals = listOf(SelectedMeal(pastasMeal)),
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(4.0, result.suggestedUnits, 0.001)
        assertTrue(result.monkeyMessage.contains("cerquita de tu mínimo"))
    }

    @Test
    fun `trend arrows default to advice-only mode without altering dose and warn on impending low`() {
        GlucoseTrend.entries.forEach { trend ->
            val result = useCase(
                glucoseInput = "220",
                selectedMeals = emptyList(),
                glucoseTrend = trend,
                params = defaultParams
            ) as BolusCalculationResult.SuggestedDose

            assertEquals(0.0, result.trendAdjustmentUnits, 0.001)
            assertEquals(2.0, result.suggestedUnits, 0.001)
            assertEquals(trend, result.glucoseTrend)
        }

        val impending = useCase(
            glucoseInput = "95",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.FALLING_FAST,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose

        assertEquals(0.0, impending.suggestedUnits, 0.001)
        assertTrue(impending.isImpendingHypoglycemia)
        assertEquals(MonkeyMood.STACKING_WARNING, impending.mood)
        assertTrue(impending.monkeyMessage.contains("bajando rápido"))
    }

    @Test
    fun `enabled trend adjustment adds and subtracts units conservatively according to ISF`() {
        val trendParams = defaultParams.copy(trendAdjustmentEnabled = true)

        val risingFast = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.RISING_FAST,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(1.29, risingFast.trendAdjustmentUnits, 0.01)
        assertEquals(3.0, risingFast.suggestedUnits, 0.001)

        val risingHalfPen = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.RISING_FAST,
            params = trendParams.copy(penStepUnits = PenStep.HALF_UNIT)
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(3.5, risingHalfPen.suggestedUnits, 0.001)

        val risingDiagonal = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.RISING,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(0.71, risingDiagonal.trendAdjustmentUnits, 0.01)

        val fallingFast = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.FALLING_FAST,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(-1.29, fallingFast.trendAdjustmentUnits, 0.01)
        assertEquals(1.0, fallingFast.suggestedUnits, 0.001)

        val stable = useCase(
            glucoseInput = "120",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.STABLE,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(0.0, stable.trendAdjustmentUnits, 0.001)
        assertEquals(0.0, stable.suggestedUnits, 0.001)
    }

    @Test
    fun `upward trend adjustment is blocked when active insulin is present or in normal range without meal`() {
        val trendParams = defaultParams.copy(trendAdjustmentEnabled = true)

        val blockedByIob = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            activeInsulinUnits = 1.0,
            glucoseTrend = GlucoseTrend.RISING_FAST,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(0.0, blockedByIob.trendAdjustmentUnits, 0.001)
        assertTrue(blockedByIob.isTrendUpwardBlockedByIob)
        assertTrue(blockedByIob.monkeyMessage.contains("insulina activa"))

        val inRangeNoMeal = useCase(
            glucoseInput = "115",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.RISING_FAST,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(0.0, inRangeNoMeal.trendAdjustmentUnits, 0.001)
        assertEquals(0.0, inRangeNoMeal.suggestedUnits, 0.001)
        assertEquals(MonkeyMood.CALM_SLIGHTLY_HIGH, inRangeNoMeal.mood)
    }

    @Test
    fun `trend adjustment caps at 3 units for very low ISF and keeps hypoglycemia alert at 0 U`() {
        val trendParams = defaultParams.copy(
            trendAdjustmentEnabled = true,
            sensitivityFactorMgDlPerUnit = 10
        )

        val capped = useCase(
            glucoseInput = "200",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.RISING_FAST,
            params = trendParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(3.0, capped.trendAdjustmentUnits, 0.001)

        val hypoFalling = useCase(
            glucoseInput = "68",
            selectedMeals = listOf(SelectedMeal(pastasMeal)),
            glucoseTrend = GlucoseTrend.FALLING_FAST,
            params = trendParams
        ) as BolusCalculationResult.HypoglycemiaAlert
        assertEquals(GlucoseTrend.FALLING_FAST, hypoFalling.glucoseTrend)
        assertTrue(hypoFalling.monkeyMessage.contains("sigue bajando"))

        val hypoRising = useCase(
            glucoseInput = "68",
            selectedMeals = emptyList(),
            glucoseTrend = GlucoseTrend.RISING,
            params = trendParams
        ) as BolusCalculationResult.HypoglycemiaAlert
        assertEquals(GlucoseTrend.RISING, hypoRising.glucoseTrend)
        assertTrue(hypoRising.monkeyMessage.contains("empezó a subir"))
    }

    @Test
    fun `high fat meal splits bolus 50-50 according to pen step`() {
        val twoUnits = useCase(
            glucoseInput = "220",
            selectedMeals = emptyList(),
            isHighFatMeal = true,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose
        val plan2 = twoUnits.splitDosePlan!!
        assertTrue(twoUnits.isHighFatMeal)
        assertEquals(1.0, plan2.firstDoseUnits, 0.001)
        assertEquals(1.0, plan2.secondDoseUnits, 0.001)
        assertEquals(15, plan2.preMealMinutes)
        assertEquals(90, plan2.secondDoseDelayMinutes)
        assertTrue(plan2.isSplittable)
        assertTrue(twoUnits.monkeyMessage.contains("15 min antes"))
        assertTrue(twoUnits.monkeyMessage.contains("1 h 30 min"))

        val threeUnits = useCase(
            glucoseInput = "255",
            selectedMeals = emptyList(),
            isHighFatMeal = true,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose
        val plan3 = threeUnits.splitDosePlan!!
        assertEquals(2.0, plan3.firstDoseUnits, 0.001)
        assertEquals(1.0, plan3.secondDoseUnits, 0.001)
        assertTrue(plan3.isSplittable)

        val oneUnitWholePen = useCase(
            glucoseInput = "185",
            selectedMeals = emptyList(),
            isHighFatMeal = true,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose
        val plan1Whole = oneUnitWholePen.splitDosePlan!!
        assertEquals(1.0, plan1Whole.firstDoseUnits, 0.001)
        assertEquals(0.0, plan1Whole.secondDoseUnits, 0.001)
        assertFalse(plan1Whole.isSplittable)

        val oneUnitHalfPen = useCase(
            glucoseInput = "185",
            selectedMeals = emptyList(),
            isHighFatMeal = true,
            params = defaultParams.copy(penStepUnits = PenStep.HALF_UNIT)
        ) as BolusCalculationResult.SuggestedDose
        val plan1Half = oneUnitHalfPen.splitDosePlan!!
        assertEquals(0.5, plan1Half.firstDoseUnits, 0.001)
        assertEquals(0.5, plan1Half.secondDoseUnits, 0.001)
        assertTrue(plan1Half.isSplittable)

        val zeroUnits = useCase(
            glucoseInput = "120",
            selectedMeals = emptyList(),
            isHighFatMeal = true,
            params = defaultParams
        ) as BolusCalculationResult.SuggestedDose
        assertEquals(null, zeroUnits.splitDosePlan)
    }
}
