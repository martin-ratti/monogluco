package com.monogluco.app.presentation.meals

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class MealsUiState(
    val meals: List<MealPreset> = emptyList(),
    val parameters: InsulinParameters = InsulinParameters()
)

class MealsViewModel(
    private val mealPresetRepository: MealPresetRepository,
    settingsRepository: SettingsRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    val uiState: StateFlow<MealsUiState> = combine(
        mealPresetRepository.observeMeals(),
        settingsRepository.observeParameters()
    ) { meals, params ->
        MealsUiState(meals = meals, parameters = params)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MealsUiState()
    )

    fun saveMeal(
        existingId: String?,
        name: String,
        emoji: String,
        inputMode: MealInputMode,
        insulinUnits: Double,
        carbsGrams: Int,
        smallExample: String = "",
        mediumExample: String = "",
        largeExample: String = "",
        isHighFat: Boolean = false
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val mealId = existingId ?: run {
            val baseId = "meal_${clockMillis()}"
            if (uiState.value.meals.any { it.id == baseId }) {
                "${baseId}_${UUID.randomUUID().toString().take(6)}"
            } else {
                baseId
            }
        }
        val meal = MealPreset(
            id = mealId,
            name = trimmedName,
            emoji = emoji.trim().ifEmpty { "🍽️" },
            inputMode = inputMode,
            insulinUnits = insulinUnits.coerceAtLeast(0.0),
            carbsGrams = carbsGrams.coerceAtLeast(0),
            smallExample = smallExample.trim(),
            mediumExample = mediumExample.trim(),
            largeExample = largeExample.trim(),
            isHighFat = isHighFat
        )
        viewModelScope.launch {
            mealPresetRepository.upsertMeal(meal)
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch {
            mealPresetRepository.deleteMeal(id)
        }
    }

    fun restoreDefaults() {
        viewModelScope.launch {
            mealPresetRepository.restoreDefaultMeals()
        }
    }
}
