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
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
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
