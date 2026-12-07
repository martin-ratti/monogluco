package com.monogluco.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.monogluco.app.domain.model.DefaultMeals
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.monoGlucoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "monogluco_preferences"
)

class MonoGlucoDataStore(
    context: Context,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val dataStore = context.monoGlucoDataStore

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val defaultMealDtos: List<MealPresetDto> by lazy {
        DefaultMeals.list.map { it.toDto() }
    }

    fun observeParameters(): Flow<InsulinParametersDto> = dataStore.data
        .map { prefs -> prefs[KEY_PARAMETERS] }
        .distinctUntilChanged()
        .map { raw ->
            if (raw.isNullOrBlank()) {
                InsulinParametersDto()
            } else {
                runCatching { json.decodeFromString<InsulinParametersDto>(raw) }
                    .getOrDefault(InsulinParametersDto())
            }
        }
        .flowOn(defaultDispatcher)

    suspend fun saveParameters(dto: InsulinParametersDto) {
        val encoded = json.encodeToString(dto)
        dataStore.edit { prefs ->
            prefs[KEY_PARAMETERS] = encoded
        }
    }

    fun observeMeals(): Flow<List<MealPresetDto>> = dataStore.data
        .map { prefs -> prefs[KEY_MEALS] }
        .distinctUntilChanged()
        .map { raw ->
            if (raw == null) {
                defaultMealDtos
            } else {
                runCatching { json.decodeFromString<List<MealPresetDto>>(raw) }
                    .getOrDefault(defaultMealDtos)
            }
        }
        .flowOn(defaultDispatcher)

    suspend fun updateMeals(transform: (List<MealPresetDto>) -> List<MealPresetDto>) {
        dataStore.edit { prefs ->
            val raw = prefs[KEY_MEALS]
            val current = if (raw == null) {
                defaultMealDtos
            } else {
                runCatching { json.decodeFromString<List<MealPresetDto>>(raw) }
                    .getOrDefault(defaultMealDtos)
            }
            prefs[KEY_MEALS] = json.encodeToString(transform(current))
        }
    }

    fun observeHistory(): Flow<List<DoseRecordDto>> = dataStore.data
        .map { prefs -> prefs[KEY_HISTORY] }
        .distinctUntilChanged()
        .map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { json.decodeFromString<List<DoseRecordDto>>(raw) }
                    .getOrDefault(emptyList())
            }
        }
        .flowOn(defaultDispatcher)

    suspend fun updateHistory(transform: (List<DoseRecordDto>) -> List<DoseRecordDto>) {
        dataStore.edit { prefs ->
            val raw = prefs[KEY_HISTORY]
            val current = if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { json.decodeFromString<List<DoseRecordDto>>(raw) }
                    .getOrDefault(emptyList())
            }
            prefs[KEY_HISTORY] = json.encodeToString(transform(current))
        }
    }

    fun observeLastBasalTimestamp(): Flow<Long?> = dataStore.data
        .map { prefs -> prefs[KEY_LAST_BASAL_TIMESTAMP] }
        .distinctUntilChanged()

    suspend fun saveLastBasalTimestamp(epochMillis: Long?) {
        dataStore.edit { prefs ->
            if (epochMillis == null) {
                prefs.remove(KEY_LAST_BASAL_TIMESTAMP)
            } else {
                prefs[KEY_LAST_BASAL_TIMESTAMP] = epochMillis
            }
        }
    }

    private companion object {
        val KEY_PARAMETERS = stringPreferencesKey("insulin_parameters_json")
        val KEY_MEALS = stringPreferencesKey("meal_presets_json")
        val KEY_HISTORY = stringPreferencesKey("dose_history_json")
        val KEY_LAST_BASAL_TIMESTAMP = longPreferencesKey("last_basal_epoch_millis")
    }
}
