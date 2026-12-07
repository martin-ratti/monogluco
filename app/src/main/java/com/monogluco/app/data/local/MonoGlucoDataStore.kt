package com.monogluco.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.monogluco.app.domain.model.DefaultMeals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.monoGlucoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "monogluco_preferences"
)

class MonoGlucoDataStore(context: Context) {

    private val dataStore = context.monoGlucoDataStore

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeParameters(): Flow<InsulinParametersDto> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_PARAMETERS]
        if (raw.isNullOrBlank()) {
            InsulinParametersDto()
        } else {
            runCatching { json.decodeFromString<InsulinParametersDto>(raw) }
                .getOrDefault(InsulinParametersDto())
        }
    }

    suspend fun saveParameters(dto: InsulinParametersDto) {
        dataStore.edit { prefs ->
            prefs[KEY_PARAMETERS] = json.encodeToString(dto)
        }
    }

    fun observeMeals(): Flow<List<MealPresetDto>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_MEALS]
        if (raw == null) {
            DefaultMeals.list.map { it.toDto() }
        } else {
            runCatching { json.decodeFromString<List<MealPresetDto>>(raw) }
                .getOrDefault(DefaultMeals.list.map { it.toDto() })
        }
    }

    suspend fun saveMeals(meals: List<MealPresetDto>) {
        dataStore.edit { prefs ->
            prefs[KEY_MEALS] = json.encodeToString(meals)
        }
    }

    fun observeHistory(): Flow<List<DoseRecordDto>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_HISTORY]
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<DoseRecordDto>>(raw) }
                .getOrDefault(emptyList())
        }
    }

    suspend fun saveHistory(records: List<DoseRecordDto>) {
        dataStore.edit { prefs ->
            prefs[KEY_HISTORY] = json.encodeToString(records)
        }
    }

    fun observeLastBasalTimestamp(): Flow<Long?> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_BASAL_TIMESTAMP]
    }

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
