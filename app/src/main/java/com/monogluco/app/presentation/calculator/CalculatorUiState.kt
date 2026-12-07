package com.monogluco.app.presentation.calculator

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.SelectedMeal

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

data class CalculatorUiState(
    val glucoseInput: String = "",
    val availableMeals: List<MealPreset> = emptyList(),
    val selectedMeals: List<SelectedMeal> = emptyList(),
    val selectedQuickExtra: QuickExtraOption = QuickExtraOption.NONE,
    val manualExtraUnits: Double = 0.0,
    val isExtraSectionExpanded: Boolean = false,
    val isExercisePlanned: Boolean = false,
    val activeInsulinUnits: Double = 0.0,
    val parameters: InsulinParameters = InsulinParameters(),
    val calculation: BolusCalculationResult = BolusCalculationResult.WaitingInput,
    val isBasalAppliedToday: Boolean = false,
    val lastBasalTimeLabel: String? = null
) {
    val totalExtraUnits: Double
        get() = selectedQuickExtra.unitsFor(parameters.carbRatioGramsPerUnit) + manualExtraUnits
}

sealed interface CalculatorEffect {
    data class ShowMessage(val message: String) : CalculatorEffect
}
