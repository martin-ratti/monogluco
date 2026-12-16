package com.monogluco.app.data.repository

import com.monogluco.app.data.local.MonoGlucoDataStore
import com.monogluco.app.data.local.toDomain
import com.monogluco.app.data.local.toDto
import com.monogluco.app.domain.model.DefaultMeals
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.repository.MealPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MealPresetRepositoryImpl(
    private val dataStore: MonoGlucoDataStore
) : MealPresetRepository {

    override fun observeMeals(): Flow<List<MealPreset>> =
        dataStore.observeMeals().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertMeal(meal: MealPreset) {
        val dto = meal.toDto()
        dataStore.updateMeals { current ->
            val mutable = current.toMutableList()
            val index = mutable.indexOfFirst { it.id == meal.id }
            if (index >= 0) {
                mutable[index] = dto
            } else {
                mutable.add(dto)
            }
            mutable
        }
    }

    override suspend fun deleteMeal(id: String) {
        dataStore.updateMeals { current ->
            current.filterNot { it.id == id }
        }
    }

    override suspend fun replaceAllMeals(meals: List<MealPreset>) {
        dataStore.replaceAllMeals(meals.map { it.toDto() })
    }

    override suspend fun restoreDefaultMeals() {
        val defaults = DefaultMeals.list.map { it.toDto() }
        dataStore.updateMeals { defaults }
    }
}
