package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.model.SelectedMeal
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round

class CalculateBolusUseCase {

    operator fun invoke(
        glucoseInput: String,
        selectedMeals: List<SelectedMeal>,
        manualExtraUnits: Double = 0.0,
        isExercisePlanned: Boolean = false,
        activeInsulinUnits: Double = 0.0,
        params: InsulinParameters = InsulinParameters()
    ): BolusCalculationResult {
        val trimmed = glucoseInput.trim()
        if (trimmed.isEmpty()) {
            return BolusCalculationResult.WaitingInput
        }

        val glucose = trimmed.toIntOrNull()
            ?: return BolusCalculationResult.InvalidInput(
                rawGlucose = 0,
                monkeyMessage = "Ese valor no parece un número válido. Ingresá tu glucemia en mg/dL."
            )

        if (glucose < MIN_VALID_GLUCOSE || glucose > MAX_VALID_GLUCOSE) {
            return BolusCalculationResult.InvalidInput(
                rawGlucose = glucose,
                monkeyMessage = "Mmm, ¿pusiste un número de más? Revisá el valor ($glucose mg/dL) antes de calcular."
            )
        }

        if (glucose < params.normalRangeMinMgDl) {
            return BolusCalculationResult.HypoglycemiaAlert(
                glucoseMgDl = glucose,
                monkeyMessage = "¡Ojo, estás por debajo de tu rango normal ($glucose mg/dL, mínimo ${params.normalRangeMinMgDl})! No te pongas insulina ahora. Tomá algo con azúcar rápida y volvé a medirte en 15 minutos."
            )
        }

        val safeIsf = params.sensitivityFactorMgDlPerUnit.coerceAtLeast(1).toDouble()
        val rawMealUnits = round2(
            selectedMeals.sumOf { it.unitsFor(params.carbRatioGramsPerUnit) } +
                manualExtraUnits.coerceAtLeast(0.0)
        )

        val isWithinNormalRange = glucose in params.normalRangeMinMgDl..params.normalRangeMaxMgDl

        val rawCorrectionUnits = round2(
            if (glucose > params.normalRangeMaxMgDl && glucose > params.targetGlucoseMgDl) {
                (glucose - params.targetGlucoseMgDl) / safeIsf
            } else {
                0.0
            }
        )

        val safeIob = activeInsulinUnits.coerceAtLeast(0.0)
        val preIobTotal = max(0.0, rawCorrectionUnits + rawMealUnits)
        val appliedIobDeduction = round2(minOf(preIobTotal, safeIob))
        val afterIob = max(0.0, preIobTotal - appliedIobDeduction)

        val exerciseDiscount = if (isExercisePlanned && params.exerciseReductionPercent > 0) {
            round2(afterIob * (params.exerciseReductionPercent.coerceIn(0, 80) / 100.0))
        } else {
            0.0
        }

        val unroundedTotal = round2(max(0.0, afterIob - exerciseDiscount))
        val suggestedUnits = roundToPenStep(
            value = unroundedTotal,
            step = params.penStepUnits.stepUnits,
            mode = params.roundingMode
        )

        val hasActiveInsulinWarning = safeIob > 0.1
        val exceedsMaxSafeDose = suggestedUnits > params.maxSafeDoseUnits

        val mood = when {
            exceedsMaxSafeDose || hasActiveInsulinWarning -> MonkeyMood.STACKING_WARNING
            suggestedUnits <= 0.0 -> MonkeyMood.HAPPY_IN_RANGE
            else -> MonkeyMood.SPEAKING_DOSE
        }

        val message = buildMonkeyMessage(
            glucose = glucose,
            isWithinNormalRange = isWithinNormalRange,
            selectedMeals = selectedMeals,
            rawCorrectionUnits = rawCorrectionUnits,
            rawMealUnits = rawMealUnits,
            appliedIobDeduction = appliedIobDeduction,
            safeIob = safeIob,
            exerciseDiscount = exerciseDiscount,
            suggestedUnits = suggestedUnits,
            exceedsMaxSafeDose = exceedsMaxSafeDose,
            params = params
        )

        return BolusCalculationResult.SuggestedDose(
            glucoseMgDl = glucose,
            rawCorrectionUnits = rawCorrectionUnits,
            rawMealUnits = rawMealUnits,
            activeInsulinSubtractedUnits = appliedIobDeduction,
            exerciseDiscountUnits = exerciseDiscount,
            unroundedTotalUnits = unroundedTotal,
            suggestedUnits = suggestedUnits,
            exceedsMaxSafeDose = exceedsMaxSafeDose,
            hasActiveInsulinWarning = hasActiveInsulinWarning,
            mood = mood,
            monkeyMessage = message
        )
    }

    private fun roundToPenStep(
        value: Double,
        step: Double,
        mode: DoseRoundingMode
    ): Double {
        if (value <= 0.0) return 0.0
        val safeStep = if (step <= 0.0) 1.0 else step
        val scaled = value / safeStep
        val roundedScaled = when (mode) {
            DoseRoundingMode.NEAREST -> round(scaled)
            DoseRoundingMode.FLOOR -> floor(scaled + 1e-9)
        }
        return round2(max(0.0, roundedScaled * safeStep))
    }

    private fun buildMonkeyMessage(
        glucose: Int,
        isWithinNormalRange: Boolean,
        selectedMeals: List<SelectedMeal>,
        rawCorrectionUnits: Double,
        rawMealUnits: Double,
        appliedIobDeduction: Double,
        safeIob: Double,
        exerciseDiscount: Double,
        suggestedUnits: Double,
        exceedsMaxSafeDose: Boolean,
        params: InsulinParameters
    ): String {
        val mealSummary = selectedMeals.joinToString(" y ") { it.preset.name }
        val base = when {
            suggestedUnits <= 0.0 && appliedIobDeduction > 0.05 && (rawCorrectionUnits + rawMealUnits) > 0.05 -> {
                "Todavía tenés ${UnitsFormatter.format(safeIob)} U de insulina activa haciendo efecto, así que por ahora no te pongas más."
            }
            suggestedUnits <= 0.0 && isWithinNormalRange -> {
                "¡Estás dentro de tu rango normal ($glucose mg/dL, rango ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl})! No necesitás ponerte insulina."
            }
            suggestedUnits <= 0.0 -> {
                "Estás en $glucose mg/dL. Por ahora no necesitás ponerte insulina."
            }
            selectedMeals.isNotEmpty() && rawCorrectionUnits > 0.05 -> {
                val roundedCorr = roundToPenStep(
                    value = rawCorrectionUnits,
                    step = params.penStepUnits.stepUnits,
                    mode = params.roundingMode
                )
                "Por estar en $glucose serían ${UnitsFormatter.format(roundedCorr)} ${UnitsFormatter.unitWord(roundedCorr)}, pero como vas a comer $mealSummary te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
            }
            selectedMeals.isNotEmpty() -> {
                "Estás en tu rango normal ($glucose mg/dL). Como vas a comer $mealSummary, te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
            }
            else -> {
                "Estás en $glucose. Te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
            }
        }

        val extras = buildList {
            if (safeIob > 0.1 && suggestedUnits > 0.0) {
                add("Ya desconté ${UnitsFormatter.format(appliedIobDeduction)} U de insulina activa.")
            }
            if (exerciseDiscount > 0.05) {
                add("Apliqué ajuste por actividad física.")
            }
            if (exceedsMaxSafeDose) {
                add("¡Ojo! Supera tu tope habitual (${UnitsFormatter.format(params.maxSafeDoseUnits)} U), chequeá bien antes de aplicarla.")
            }
        }

        return if (extras.isEmpty()) base else "$base ${extras.joinToString(" ")}"
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0

    companion object {
        const val MIN_VALID_GLUCOSE = 20
        const val MAX_VALID_GLUCOSE = 600
    }
}
