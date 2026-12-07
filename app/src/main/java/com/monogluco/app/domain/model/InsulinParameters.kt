package com.monogluco.app.domain.model

enum class PenStep(val stepUnits: Double, val label: String) {
    ONE_UNIT(1.0, "De a 1 unidad"),
    HALF_UNIT(0.5, "De a 0.5 unidades")
}

enum class DoseRoundingMode(val label: String) {
    NEAREST("Al más cercano"),
    FLOOR("Hacia abajo (conservador)")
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
    val activeInsulinDurationHours: Double = 4.0,
    val exerciseReductionPercent: Int = 20,
    val isVoiceMuted: Boolean = true,
    val hasCompletedOnboarding: Boolean = false
)
