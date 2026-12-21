package com.monogluco.app.data.local

import com.monogluco.app.domain.model.AppThemeMode
import com.monogluco.app.domain.model.DefaultMeals
import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MealInputMode
import com.monogluco.app.domain.model.MealPreset
import com.monogluco.app.domain.model.PenStep
import com.monogluco.app.domain.model.PendingSplitDose
import kotlinx.serialization.Serializable

@Serializable
data class InsulinParametersDto(
    val targetGlucoseMgDl: Int = 150,
    val sensitivityFactorMgDlPerUnit: Int = 35,
    val carbRatioGramsPerUnit: Int = 15,
    val normalRangeMinMgDl: Int = 80,
    val normalRangeMaxMgDl: Int = 150,
    val maxSafeDoseUnits: Double = 15.0,
    val penStepUnits: String = PenStep.ONE_UNIT.name,
    val roundingMode: String = DoseRoundingMode.NEAREST.name,
    val activeInsulinEnabled: Boolean = false,
    val activeInsulinDurationHours: Double = 4.0,
    val trendAdjustmentEnabled: Boolean = false,
    val exerciseReductionPercent: Int = 20,
    val isVoiceMuted: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val useTimeSlotParameters: Boolean = false,
    val morningIsf: Int = 35,
    val morningCarbRatio: Int = 15,
    val afternoonIsf: Int = 35,
    val afternoonCarbRatio: Int = 15,
    val nightIsf: Int = 35,
    val nightCarbRatio: Int = 15,
    val basalReminderEnabled: Boolean = false,
    val basalReminderHour: Int = 22,
    val basalReminderMinute: Int = 0,
    val postMealReminderEnabled: Boolean = false,
    val themeMode: String = AppThemeMode.SYSTEM.name,
    val patientName: String = ""
)

@Serializable
data class MealPresetDto(
    val id: String,
    val name: String,
    val emoji: String,
    val inputMode: String = MealInputMode.CARBS_GRAMS.name,
    val insulinUnits: Double = 0.0,
    val carbsGrams: Int = 0,
    val smallExample: String = "",
    val mediumExample: String = "",
    val largeExample: String = "",
    val isHighFat: Boolean? = null
)

@Serializable
data class DoseRecordDto(
    val id: String,
    val timestampEpochMillis: Long,
    val glucoseMgDl: Int,
    val mealSummary: String,
    val correctionUnits: Double,
    val mealUnits: Double,
    val appliedUnits: Double,
    val hadExerciseAdjustment: Boolean = false,
    val note: String = "",
    val glucoseTrend: String? = null
)

@Serializable
data class PendingSplitDoseDto(
    val triggerAtEpochMillis: Long,
    val remainingUnits: Double,
    val mealSummary: String = ""
)

@Serializable
data class MonoGlucoBackupPayload(
    val version: Int = 1,
    val exportedAtEpochMillis: Long,
    val parameters: InsulinParametersDto,
    val meals: List<MealPresetDto>,
    val history: List<DoseRecordDto>,
    val lastBasalEpochMillis: Long? = null
)

fun InsulinParametersDto.toDomain(): InsulinParameters = InsulinParameters(
    targetGlucoseMgDl = targetGlucoseMgDl,
    sensitivityFactorMgDlPerUnit = sensitivityFactorMgDlPerUnit,
    carbRatioGramsPerUnit = carbRatioGramsPerUnit,
    normalRangeMinMgDl = normalRangeMinMgDl,
    normalRangeMaxMgDl = normalRangeMaxMgDl,
    maxSafeDoseUnits = maxSafeDoseUnits,
    penStepUnits = runCatching { PenStep.valueOf(penStepUnits) }.getOrDefault(PenStep.ONE_UNIT),
    roundingMode = runCatching { DoseRoundingMode.valueOf(roundingMode) }.getOrDefault(DoseRoundingMode.NEAREST),
    activeInsulinEnabled = activeInsulinEnabled,
    activeInsulinDurationHours = activeInsulinDurationHours,
    trendAdjustmentEnabled = trendAdjustmentEnabled,
    exerciseReductionPercent = exerciseReductionPercent,
    isVoiceMuted = isVoiceMuted,
    hasCompletedOnboarding = hasCompletedOnboarding,
    useTimeSlotParameters = useTimeSlotParameters,
    morningIsf = morningIsf,
    morningCarbRatio = morningCarbRatio,
    afternoonIsf = afternoonIsf,
    afternoonCarbRatio = afternoonCarbRatio,
    nightIsf = nightIsf,
    nightCarbRatio = nightCarbRatio,
    basalReminderEnabled = basalReminderEnabled,
    basalReminderHour = basalReminderHour,
    basalReminderMinute = basalReminderMinute,
    postMealReminderEnabled = postMealReminderEnabled,
    themeMode = runCatching { AppThemeMode.valueOf(themeMode) }.getOrDefault(AppThemeMode.SYSTEM),
    patientName = patientName
)

fun InsulinParameters.toDto(): InsulinParametersDto = InsulinParametersDto(
    targetGlucoseMgDl = targetGlucoseMgDl,
    sensitivityFactorMgDlPerUnit = sensitivityFactorMgDlPerUnit,
    carbRatioGramsPerUnit = carbRatioGramsPerUnit,
    normalRangeMinMgDl = normalRangeMinMgDl,
    normalRangeMaxMgDl = normalRangeMaxMgDl,
    maxSafeDoseUnits = maxSafeDoseUnits,
    penStepUnits = penStepUnits.name,
    roundingMode = roundingMode.name,
    activeInsulinEnabled = activeInsulinEnabled,
    activeInsulinDurationHours = activeInsulinDurationHours,
    trendAdjustmentEnabled = trendAdjustmentEnabled,
    exerciseReductionPercent = exerciseReductionPercent,
    isVoiceMuted = isVoiceMuted,
    hasCompletedOnboarding = hasCompletedOnboarding,
    useTimeSlotParameters = useTimeSlotParameters,
    morningIsf = morningIsf,
    morningCarbRatio = morningCarbRatio,
    afternoonIsf = afternoonIsf,
    afternoonCarbRatio = afternoonCarbRatio,
    nightIsf = nightIsf,
    nightCarbRatio = nightCarbRatio,
    basalReminderEnabled = basalReminderEnabled,
    basalReminderHour = basalReminderHour,
    basalReminderMinute = basalReminderMinute,
    postMealReminderEnabled = postMealReminderEnabled,
    themeMode = themeMode.name,
    patientName = patientName
)

fun MealPresetDto.toDomain(): MealPreset = MealPreset(
    id = id,
    name = name,
    emoji = emoji,
    inputMode = runCatching { MealInputMode.valueOf(inputMode) }.getOrDefault(MealInputMode.CARBS_GRAMS),
    insulinUnits = insulinUnits,
    carbsGrams = carbsGrams,
    smallExample = smallExample,
    mediumExample = mediumExample,
    largeExample = largeExample,
    isHighFat = isHighFat ?: (DefaultMeals.list.find { it.id == id }?.isHighFat ?: false)
)

fun MealPreset.toDto(): MealPresetDto = MealPresetDto(
    id = id,
    name = name,
    emoji = emoji,
    inputMode = inputMode.name,
    insulinUnits = insulinUnits,
    carbsGrams = carbsGrams,
    smallExample = smallExample,
    mediumExample = mediumExample,
    largeExample = largeExample,
    isHighFat = isHighFat
)

fun DoseRecordDto.toDomain(): DoseRecord = DoseRecord(
    id = id,
    timestampEpochMillis = timestampEpochMillis,
    glucoseMgDl = glucoseMgDl,
    mealSummary = mealSummary,
    correctionUnits = correctionUnits,
    mealUnits = mealUnits,
    appliedUnits = appliedUnits,
    hadExerciseAdjustment = hadExerciseAdjustment,
    note = note,
    glucoseTrend = GlucoseTrend.fromNameOrNull(glucoseTrend)
)

fun DoseRecord.toDto(): DoseRecordDto = DoseRecordDto(
    id = id,
    timestampEpochMillis = timestampEpochMillis,
    glucoseMgDl = glucoseMgDl,
    mealSummary = mealSummary,
    correctionUnits = correctionUnits,
    mealUnits = mealUnits,
    appliedUnits = appliedUnits,
    hadExerciseAdjustment = hadExerciseAdjustment,
    note = note,
    glucoseTrend = glucoseTrend?.name
)

fun PendingSplitDoseDto.toDomain(): PendingSplitDose = PendingSplitDose(
    triggerAtEpochMillis = triggerAtEpochMillis,
    remainingUnits = remainingUnits,
    mealSummary = mealSummary
)

fun PendingSplitDose.toDto(): PendingSplitDoseDto = PendingSplitDoseDto(
    triggerAtEpochMillis = triggerAtEpochMillis,
    remainingUnits = remainingUnits,
    mealSummary = mealSummary
)
