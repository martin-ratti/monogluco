package com.monogluco.app.presentation.calculator

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.SelectedMeal

data class CalculatorUiState(
    val glucoseInput: String = "",
    val availableMeals: List<MealPreset> = emptyList(),
    val selectedMeals: List<SelectedMeal> = emptyList(),
    val manualExtraUnits: Double = 0.0,
    val isExercisePlanned: Boolean = false,
    val activeInsulinUnits: Double = 0.0,
    val parameters: InsulinParameters = InsulinParameters(),
    val calculation: BolusCalculationResult = BolusCalculationResult.WaitingInput,
    val isBasalAppliedToday: Boolean = false,
    val lastBasalTimeLabel: String? = null
)

sealed interface CalculatorEffect {
    data class ShowMessage(val message: String) : CalculatorEffect
}
