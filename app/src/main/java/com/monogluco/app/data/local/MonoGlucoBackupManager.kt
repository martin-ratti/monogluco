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
import java.util.UUID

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
            if (rawJson.length > MAX_BACKUP_JSON_CHARS) {
                return@withContext Result.failure(
                    IllegalArgumentException("El archivo de respaldo supera el tamaño máximo permitido (5 MB).")
                )
            }
            val payload = json.decodeFromString<MonoGlucoBackupPayload>(rawJson)
            if (payload.version !in 1..CURRENT_BACKUP_VERSION) {
                return@withContext Result.failure(
                    IllegalArgumentException("Versión de respaldo no compatible: ${payload.version}")
                )
            }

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
                maxSafeDoseUnits = sanitizeFinite(rawParams.maxSafeDoseUnits, 15.0, 1.0, 40.0),
                activeInsulinDurationHours = sanitizeFinite(rawParams.activeInsulinDurationHours, 4.0, 2.0, 6.0),
                exerciseReductionPercent = rawParams.exerciseReductionPercent.coerceIn(0, 60),
                morningIsf = rawParams.morningIsf.coerceIn(5, 200),
                morningCarbRatio = rawParams.morningCarbRatio.coerceIn(1, 60),
                afternoonIsf = rawParams.afternoonIsf.coerceIn(5, 200),
                afternoonCarbRatio = rawParams.afternoonCarbRatio.coerceIn(1, 60),
                nightIsf = rawParams.nightIsf.coerceIn(5, 200),
                nightCarbRatio = rawParams.nightCarbRatio.coerceIn(1, 60),
                basalReminderHour = rawParams.basalReminderHour.coerceIn(0, 23),
                basalReminderMinute = rawParams.basalReminderMinute.coerceIn(0, 59),
                patientName = rawParams.patientName.trim().take(60),
                hasCompletedOnboarding = true
            )

            val restoredMeals = payload.meals
                .map { it.toDomain() }
                .mapNotNull { meal ->
                    val cleanName = meal.name.trim().take(80)
                    if (cleanName.isBlank()) {
                        null
                    } else {
                        meal.copy(
                            id = meal.id.trim().takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString(),
                            name = cleanName,
                            emoji = meal.emoji.trim().take(8),
                            insulinUnits = sanitizeFinite(meal.insulinUnits, 0.0, 0.0, 50.0),
                            carbsGrams = meal.carbsGrams.coerceIn(0, 1000),
                            smallExample = meal.smallExample.trim().take(120),
                            mediumExample = meal.mediumExample.trim().take(120),
                            largeExample = meal.largeExample.trim().take(120)
                        )
                    }
                }

            val restoredHistory = payload.history
                .map { it.toDomain() }
                .map { rec ->
                    rec.copy(
                        id = rec.id.trim().takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString(),
                        glucoseMgDl = rec.glucoseMgDl.coerceIn(1, 1500),
                        mealSummary = rec.mealSummary.trim().take(200),
                        correctionUnits = sanitizeFinite(rec.correctionUnits, 0.0, 0.0, 100.0),
                        mealUnits = sanitizeFinite(rec.mealUnits, 0.0, 0.0, 100.0),
                        appliedUnits = sanitizeFinite(rec.appliedUnits, 0.0, 0.0, 100.0),
                        note = rec.note.trim().take(500)
                    )
                }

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

    private fun sanitizeFinite(value: Double, fallback: Double, min: Double, max: Double): Double {
        return if (value.isFinite()) value.coerceIn(min, max) else fallback
    }

    private companion object {
        const val CURRENT_BACKUP_VERSION = 1
        const val MAX_BACKUP_JSON_CHARS = 5 * 1024 * 1024
    }
}
