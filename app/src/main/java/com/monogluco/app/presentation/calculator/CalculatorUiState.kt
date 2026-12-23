package com.monogluco.app.presentation.calculator

import androidx.compose.runtime.Immutable
import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.CommonFoodItem
import com.monogluco.app.domain.model.DayTimeSlot
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PendingSplitDose
import com.monogluco.app.domain.model.SelectedMeal
import kotlin.math.round

enum class QuickExtraOption(
    val title: String,
    val example: String,
    val emoji: String,
    val carbsGrams: Int
) {
    NONE("Nada extra", "Solo lo elegido arriba", "✨", 0),
    LITTLE("Un poquito más", "Ej: 1 rodaja de pan, galletitas o fruta chica", "🍞", 15),
    SWEET_OR_DRINK("Postre o vaso dulce", "Ej: porción chica de torta, flan o gaseosa", "🍰", 30),
    BIG_DESSERT("Postre grande", "Ej: helado (2 bochas) o torta abundante", "🍨", 45);

    fun unitsFor(carbRatioGramsPerUnit: Int): Double {
        if (carbsGrams <= 0) return 0.0
        return carbsGrams.toDouble() / carbRatioGramsPerUnit.coerceAtLeast(1)
    }
}

@Immutable
data class SelectedCatalogFood(
    val item: CommonFoodItem,
    val quantity: Int = 1
) {
    val totalCarbsGrams: Double
        get() = round((item.carbsGramsPerServing * quantity.coerceAtLeast(1)) * 100.0) / 100.0

    fun unitsFor(carbRatioGramsPerUnit: Int): Double {
        return totalCarbsGrams / carbRatioGramsPerUnit.coerceAtLeast(1)
    }

    val displayLabel: String
        get() = if (quantity > 1) "${quantity}x ${item.name}" else item.name
}

@Immutable
data class CalculatorUiState(
    val glucoseInput: String = "",
    val selectedTrend: GlucoseTrend? = null,
    val availableMeals: List<MealPreset> = emptyList(),
    val selectedMeals: List<SelectedMeal> = emptyList(),
    val selectedQuickExtra: QuickExtraOption = QuickExtraOption.NONE,
    val selectedCatalogFoods: List<SelectedCatalogFood> = emptyList(),
    val manualExtraUnits: Double = 0.0,
    val isExtraSectionExpanded: Boolean = false,
    val isExercisePlanned: Boolean = false,
    val isHighFatMeal: Boolean = false,
    val activeInsulinUnits: Double = 0.0,
    val activeTimeSlot: DayTimeSlot = DayTimeSlot.AFTERNOON,
    val isTimeSlotOverridden: Boolean = false,
    val parameters: InsulinParameters = InsulinParameters(),
    val calculation: BolusCalculationResult = BolusCalculationResult.WaitingInput(),
    val isBasalAppliedToday: Boolean = false,
    val lastBasalTimeLabel: String? = null,
    val hypoTimerEndEpochMillis: Long? = null,
    val pendingSplitDose: PendingSplitDose? = null
) {
    val hasHighFatFoodSelected: Boolean
        get() = selectedMeals.any { it.preset.isHighFat } ||
            selectedCatalogFoods.any { it.item.isHighFat }

    val totalExtraUnits: Double
        get() {
            val ratio = parameters.carbRatioGramsPerUnit
            val quick = selectedQuickExtra.unitsFor(ratio)
            val catalog = selectedCatalogFoods.sumOf { it.unitsFor(ratio) }
            return quick + catalog + manualExtraUnits
        }
}

sealed interface CalculatorEffect {
    data class ShowMessage(val message: String) : CalculatorEffect
    data class ShowUndoableSave(val message: String, val recordId: String) : CalculatorEffect
    data class ShowUndoableBasalClear(val previousTimestampMillis: Long) : CalculatorEffect
}
