package com.monogluco.app.domain.repository

import com.monogluco.app.domain.model.MealPreset
import kotlinx.coroutines.flow.Flow

interface MealPresetRepository {
    fun observeMeals(): Flow<List<MealPreset>>
    suspend fun upsertMeal(meal: MealPreset)
    suspend fun replaceAllMeals(meals: List<MealPreset>)
    suspend fun deleteMeal(id: String)
    suspend fun restoreDefaultMeals()
}
