package com.monogluco.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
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
                val parsed = runCatching { json.decodeFromString<List<MealPresetDto>>(raw) }
                if (parsed.isFailure && raw.isNotBlank()) {
                    prefs[KEY_CORRUPTED_MEALS_BACKUP] = raw
                }
                parsed.getOrDefault(defaultMealDtos)
            }
            prefs[KEY_MEALS] = json.encodeToString(transform(current))
        }
    }

    suspend fun replaceAllMeals(meals: List<MealPresetDto>) {
        val encoded = json.encodeToString(meals)
        dataStore.edit { prefs ->
            prefs[KEY_MEALS] = encoded
        }
    }

    /**
     * Lee el historial legado guardado en DataStore JSON una sola vez para migrarlo a SQLite.
     * Si el JSON legado estuviera corrupto, preserva el string crudo en KEY_CORRUPTED_HISTORY_BACKUP.
     */
    suspend fun consumeLegacyHistoryForMigration(): List<DoseRecordDto>? {
        var migratedRecords: List<DoseRecordDto>? = null
        dataStore.edit { prefs ->
            if (prefs[KEY_HISTORY_MIGRATED_SQLITE] == true) {
                migratedRecords = null
                return@edit
            }
            val raw = prefs[KEY_HISTORY]
            if (raw.isNullOrBlank()) {
                prefs[KEY_HISTORY_MIGRATED_SQLITE] = true
                migratedRecords = emptyList()
                return@edit
            }
            val parsed = runCatching { json.decodeFromString<List<DoseRecordDto>>(raw) }
            if (parsed.isSuccess) {
                migratedRecords = parsed.getOrThrow()
                prefs.remove(KEY_HISTORY)
                prefs[KEY_HISTORY_MIGRATED_SQLITE] = true
            } else {
                prefs[KEY_CORRUPTED_HISTORY_BACKUP] = raw
                prefs[KEY_HISTORY_MIGRATED_SQLITE] = true
                migratedRecords = emptyList()
            }
        }
        return migratedRecords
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

    fun observeHypoTimerEndMillis(): Flow<Long?> = dataStore.data
        .map { prefs -> prefs[KEY_HYPO_TIMER_END_MILLIS] }
        .distinctUntilChanged()

    suspend fun saveHypoTimerEndMillis(epochMillis: Long?) {
        dataStore.edit { prefs ->
            if (epochMillis == null) {
                prefs.remove(KEY_HYPO_TIMER_END_MILLIS)
            } else {
                prefs[KEY_HYPO_TIMER_END_MILLIS] = epochMillis
            }
        }
    }

    fun observePendingSplitDose(): Flow<PendingSplitDoseDto?> = dataStore.data
        .map { prefs -> prefs[KEY_PENDING_SPLIT_DOSE] }
        .distinctUntilChanged()
        .map { raw ->
            if (raw.isNullOrBlank()) {
                null
            } else {
                runCatching { json.decodeFromString<PendingSplitDoseDto>(raw) }.getOrNull()
            }
        }
        .flowOn(defaultDispatcher)

    suspend fun savePendingSplitDose(dto: PendingSplitDoseDto?) {
        val encoded = dto?.let { json.encodeToString(it) }
        dataStore.edit { prefs ->
            if (encoded == null) {
                prefs.remove(KEY_PENDING_SPLIT_DOSE)
            } else {
                prefs[KEY_PENDING_SPLIT_DOSE] = encoded
            }
        }
    }

    fun observeSkippedUpdateVersionCode(): Flow<Int?> = dataStore.data
        .map { prefs -> prefs[KEY_SKIPPED_UPDATE_VERSION_CODE] }
        .distinctUntilChanged()

    suspend fun saveSkippedUpdateVersionCode(versionCode: Int?) {
        dataStore.edit { prefs ->
            if (versionCode == null) {
                prefs.remove(KEY_SKIPPED_UPDATE_VERSION_CODE)
            } else {
                prefs[KEY_SKIPPED_UPDATE_VERSION_CODE] = versionCode
            }
        }
    }

    fun observeAutoCheckUpdatesOnWifi(): Flow<Boolean> = dataStore.data
        .map { prefs -> prefs[KEY_AUTO_CHECK_UPDATES_WIFI] ?: true }
        .distinctUntilChanged()

    suspend fun saveAutoCheckUpdatesOnWifi(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_CHECK_UPDATES_WIFI] = enabled
        }
    }

    private companion object {
        val KEY_PARAMETERS = stringPreferencesKey("insulin_parameters_json")
        val KEY_MEALS = stringPreferencesKey("meal_presets_json")
        val KEY_HISTORY = stringPreferencesKey("dose_history_json")
        val KEY_HISTORY_MIGRATED_SQLITE = booleanPreferencesKey("dose_history_migrated_sqlite")
        val KEY_CORRUPTED_HISTORY_BACKUP = stringPreferencesKey("dose_history_corrupted_backup")
        val KEY_CORRUPTED_MEALS_BACKUP = stringPreferencesKey("meal_presets_corrupted_backup")
        val KEY_LAST_BASAL_TIMESTAMP = longPreferencesKey("last_basal_epoch_millis")
        val KEY_HYPO_TIMER_END_MILLIS = longPreferencesKey("hypo_timer_end_epoch_millis")
        val KEY_PENDING_SPLIT_DOSE = stringPreferencesKey("pending_split_dose_json")
        val KEY_SKIPPED_UPDATE_VERSION_CODE = intPreferencesKey("skipped_update_version_code")
        val KEY_AUTO_CHECK_UPDATES_WIFI = booleanPreferencesKey("auto_check_updates_wifi")
    }
}
