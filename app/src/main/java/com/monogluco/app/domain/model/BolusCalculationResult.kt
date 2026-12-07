package com.monogluco.app.domain.model

sealed interface BolusCalculationResult {
    val mood: MonkeyMood
    val monkeyMessage: String

    data object WaitingInput : BolusCalculationResult {
        override val mood: MonkeyMood = MonkeyMood.IDLE
        override val monkeyMessage: String =
            "¡Hola! Poné en cuánto está tu glucemia y elegí si vas a comer algo así hacemos la cuenta juntos."
    }

    data class InvalidInput(
        val rawGlucose: Int,
        override val monkeyMessage: String,
        override val mood: MonkeyMood = MonkeyMood.TYPO_BLOCKED
    ) : BolusCalculationResult

    data class HypoglycemiaAlert(
        val glucoseMgDl: Int,
        override val monkeyMessage: String,
        override val mood: MonkeyMood = MonkeyMood.HYPO_ALERT
    ) : BolusCalculationResult

    data class SuggestedDose(
        val glucoseMgDl: Int,
        val rawCorrectionUnits: Double,
        val rawMealUnits: Double,
        val activeInsulinSubtractedUnits: Double,
        val exerciseDiscountUnits: Double,
        val unroundedTotalUnits: Double,
        val suggestedUnits: Double,
        val exceedsMaxSafeDose: Boolean,
        val hasActiveInsulinWarning: Boolean,
        override val mood: MonkeyMood,
        override val monkeyMessage: String
    ) : BolusCalculationResult
}
