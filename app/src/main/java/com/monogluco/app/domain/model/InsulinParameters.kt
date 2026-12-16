package com.monogluco.app.domain.model

enum class PenStep(val stepUnits: Double, val label: String) {
    ONE_UNIT(1.0, "De a 1 unidad"),
    HALF_UNIT(0.5, "De a 0.5 unidades")
}

enum class DoseRoundingMode(val label: String) {
    NEAREST("Al más cercano"),
    FLOOR("Hacia abajo (conservador)")
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Automático"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

enum class DayTimeSlot(val label: String, val rangeLabel: String) {
    MORNING("Mañana", "06:00–11:59"),
    AFTERNOON("Tarde", "12:00–18:59"),
    NIGHT("Noche", "19:00–05:59");

    companion object {
        fun fromHour(hourOfDay: Int): DayTimeSlot = when (hourOfDay) {
            in 6..11 -> MORNING
            in 12..18 -> AFTERNOON
            else -> NIGHT
        }
    }
}

data class InsulinParameters(
    val targetGlucoseMgDl: Int = 150,
    val sensitivityFactorMgDlPerUnit: Int = 35,
    val carbRatioGramsPerUnit: Int = 15,
    val normalRangeMinMgDl: Int = 80,
    val normalRangeMaxMgDl: Int = 150,
    val maxSafeDoseUnits: Double = 15.0,
    val penStepUnits: PenStep = PenStep.ONE_UNIT,
    val roundingMode: DoseRoundingMode = DoseRoundingMode.NEAREST,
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
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val patientName: String = ""
) {
    fun effectiveForSlot(slot: DayTimeSlot): InsulinParameters {
        if (!useTimeSlotParameters) return this
        return when (slot) {
            DayTimeSlot.MORNING -> copy(
                sensitivityFactorMgDlPerUnit = morningIsf,
                carbRatioGramsPerUnit = morningCarbRatio
            )
            DayTimeSlot.AFTERNOON -> copy(
                sensitivityFactorMgDlPerUnit = afternoonIsf,
                carbRatioGramsPerUnit = afternoonCarbRatio
            )
            DayTimeSlot.NIGHT -> copy(
                sensitivityFactorMgDlPerUnit = nightIsf,
                carbRatioGramsPerUnit = nightCarbRatio
            )
        }
    }
}

object InsulinParameterValidator {

    const val MIN_NORMAL_LOW = 50
    const val MIN_NORMAL_HIGH = 140
    const val MAX_NORMAL_LOW = 80
    const val MAX_NORMAL_HIGH = 260
    const val MIN_RANGE_GAP = 10
    const val MIN_ISF = 5
    const val MAX_ISF = 200
    const val MIN_CARB_RATIO = 1
    const val MAX_CARB_RATIO = 60

    fun validateCore(
        minNormal: Int?,
        maxNormal: Int?,
        target: Int?,
        isf: Int?,
        carbRatio: Int?
    ): String? = when {
        minNormal == null || maxNormal == null || target == null || isf == null || carbRatio == null ->
            "Completá todos los campos numéricos."
        minNormal !in MIN_NORMAL_LOW..MIN_NORMAL_HIGH ->
            "El mínimo normal debe estar entre $MIN_NORMAL_LOW y $MIN_NORMAL_HIGH mg/dL."
        maxNormal !in MAX_NORMAL_LOW..MAX_NORMAL_HIGH ->
            "El máximo normal debe estar entre $MAX_NORMAL_LOW y $MAX_NORMAL_HIGH mg/dL."
        maxNormal < minNormal + MIN_RANGE_GAP ->
            "El máximo del rango normal debe superar al mínimo por al menos $MIN_RANGE_GAP mg/dL."
        target !in minNormal..maxNormal ->
            "La glucemia objetivo debe estar dentro de tu rango normal ($minNormal–$maxNormal mg/dL)."
        isf !in MIN_ISF..MAX_ISF ->
            "Cuánto baja 1 U debe estar entre $MIN_ISF y $MAX_ISF mg/dL."
        carbRatio !in MIN_CARB_RATIO..MAX_CARB_RATIO ->
            "El ratio de carbohidratos debe estar entre $MIN_CARB_RATIO y $MAX_CARB_RATIO g."
        else -> null
    }

    fun sanitizeTarget(target: Int, safeMin: Int, safeMax: Int): Int =
        target.coerceIn(safeMin, safeMax)
}
