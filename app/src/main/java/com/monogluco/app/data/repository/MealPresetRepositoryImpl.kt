package com.monogluco.app.data.repository

import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.local.toDomain
import com.monogluco.app.data.local.toDto
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.repository.MealPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class MealPresetRepositoryImpl(
    private val dataStore: MonoGlucoDataStore
) : MealPresetRepository {

    override fun observeMeals(): Flow<List<MealPreset>> =
        dataStore.observeMeals().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertMeal(meal: MealPreset) {
        val current = dataStore.observeMeals().first().toMutableList()
        val index = current.indexOfFirst { it.id == meal.id }
        if (index >= 0) {
            current[index] = meal.toDto()
        } else {
            current.add(meal.toDto())
        }
        dataStore.saveMeals(current)
    }

    override suspend fun deleteMeal(id: String) {
        val updated = dataStore.observeMeals().first().filterNot { it.id == id }
        dataStore.saveMeals(updated)
    }
}
