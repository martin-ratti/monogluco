package com.monogluco.app.data.local

import com.monogluco.app.domain.model.InsulinParameterValidator
import com.monogluco.app.domain.repository.DoseHistoryRepository
import com.monogluco.app.domain.repository.MealPresetRepository
import com.monogluco.app.domain.repository.ReminderScheduler
import com.monogluco.app.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class MonoGlucoBackupManager(
    private val settingsRepository: SettingsRepository,
    private val mealPresetRepository: MealPresetRepository,
    private val doseHistoryRepository: DoseHistoryRepository,
    private val reminderScheduler: ReminderScheduler,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportBackupJson(): String = withContext(ioDispatcher) {
        val params = settingsRepository.observeParameters().first()
        val meals = mealPresetRepository.observeMeals().first()
        val history = doseHistoryRepository.observeHistory().first()
        val lastBasal = doseHistoryRepository.observeLastBasalTimestamp().first()

        val payload = MonoGlucoBackupPayload(
            version = CURRENT_BACKUP_VERSION,
            exportedAtEpochMillis = clockMillis(),
            parameters = params.toDto(),
            meals = meals.map { it.toDto() },
            history = history.map { it.toDto() },
            lastBasalEpochMillis = lastBasal
        )
        json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(ioDispatcher) {
        try {
            val payload = json.decodeFromString<MonoGlucoBackupPayload>(rawJson)
            val rawParams = payload.parameters.toDomain()
            val safeMin = rawParams.normalRangeMinMgDl.coerceIn(
                InsulinParameterValidator.MIN_NORMAL_LOW,
                InsulinParameterValidator.MIN_NORMAL_HIGH
            )
            val safeMax = rawParams.normalRangeMaxMgDl.coerceIn(
                maxOf(safeMin + InsulinParameterValidator.MIN_RANGE_GAP, InsulinParameterValidator.MAX_NORMAL_LOW),
                InsulinParameterValidator.MAX_NORMAL_HIGH
            )
            val safeTarget = InsulinParameterValidator.sanitizeTarget(rawParams.targetGlucoseMgDl, safeMin, safeMax)
            val sanitizedParams = rawParams.copy(
                normalRangeMinMgDl = safeMin,
                normalRangeMaxMgDl = safeMax,
                targetGlucoseMgDl = safeTarget,
                sensitivityFactorMgDlPerUnit = rawParams.sensitivityFactorMgDlPerUnit.coerceIn(5, 200),
                carbRatioGramsPerUnit = rawParams.carbRatioGramsPerUnit.coerceIn(1, 60),
                maxSafeDoseUnits = rawParams.maxSafeDoseUnits.coerceIn(1.0, 40.0),
                activeInsulinDurationHours = rawParams.activeInsulinDurationHours.coerceIn(2.0, 6.0),
                exerciseReductionPercent = rawParams.exerciseReductionPercent.coerceIn(0, 60),
                morningIsf = rawParams.morningIsf.coerceIn(5, 200),
                morningCarbRatio = rawParams.morningCarbRatio.coerceIn(1, 60),
                afternoonIsf = rawParams.afternoonIsf.coerceIn(5, 200),
                afternoonCarbRatio = rawParams.afternoonCarbRatio.coerceIn(1, 60),
                nightIsf = rawParams.nightIsf.coerceIn(5, 200),
                nightCarbRatio = rawParams.nightCarbRatio.coerceIn(1, 60),
                basalReminderHour = rawParams.basalReminderHour.coerceIn(0, 23),
                basalReminderMinute = rawParams.basalReminderMinute.coerceIn(0, 59),
                hasCompletedOnboarding = true
            )

            val restoredMeals = payload.meals.map { it.toDomain() }
            val restoredHistory = payload.history.map { it.toDomain() }

            settingsRepository.updateParameters(sanitizedParams)
            if (restoredMeals.isNotEmpty()) {
                mealPresetRepository.replaceAllMeals(restoredMeals)
            }
            doseHistoryRepository.replaceAllRecords(restoredHistory)
            if (payload.lastBasalEpochMillis != null) {
                doseHistoryRepository.markBasalAppliedToday(payload.lastBasalEpochMillis)
            } else {
                doseHistoryRepository.clearBasalToday()
            }

            reminderScheduler.syncBasalDailyReminder(
                enabled = sanitizedParams.basalReminderEnabled,
                hour = sanitizedParams.basalReminderHour,
                minute = sanitizedParams.basalReminderMinute
            )
            Result.success(restoredHistory.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val CURRENT_BACKUP_VERSION = 1
    }
}
