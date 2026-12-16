package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.model.SelectedMeal
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round

class CalculateBolusUseCase {

    operator fun invoke(
        glucoseInput: String,
        selectedMeals: List<SelectedMeal>,
        manualExtraUnits: Double = 0.0,
        extraFoodLabel: String? = null,
        extraFoodLabels: List<String> = emptyList(),
        isExercisePlanned: Boolean = false,
        activeInsulinUnits: Double = 0.0,
        inRangeStreak: Int = 0,
        params: InsulinParameters = InsulinParameters()
    ): BolusCalculationResult {
        val foodItems = buildList {
            selectedMeals.forEach { add(it.preset.name) }
            if (manualExtraUnits > 0.01) {
                val cleanLabels = extraFoodLabels.map { it.trim() }.filter { it.isNotEmpty() }
                val cleanSingle = extraFoodLabel?.trim().orEmpty()
                when {
                    cleanLabels.isNotEmpty() -> addAll(cleanLabels)
                    cleanSingle.isNotEmpty() -> add(cleanSingle)
                    else -> add("el extra de comida")
                }
            }
        }
        val foodSummary = UnitsFormatter.joinSpanishList(foodItems)

        val trimmed = glucoseInput.trim()
        if (trimmed.isEmpty()) {
            return if (foodItems.isNotEmpty()) {
                BolusCalculationResult.WaitingInput(
                    monkeyMessage = "¡Qué rico, $foodSummary! Poné arriba en cuánto estás así te calculo cuántas unidades te tocan."
                )
            } else {
                BolusCalculationResult.WaitingInput()
            }
        }

        val glucose = trimmed.toIntOrNull()
            ?: return BolusCalculationResult.InvalidInput(
                rawGlucose = 0,
                monkeyMessage = "Ese valor no parece un número válido. Ingresá tu glucemia en mg/dL."
            )

        if (glucose < MIN_VALID_GLUCOSE || glucose > MAX_VALID_GLUCOSE) {
            return BolusCalculationResult.InvalidInput(
                rawGlucose = glucose,
                monkeyMessage = "Mmm, ¿pusiste un número de más? Revisá ese $glucose mg/dL antes de calcular."
            )
        }

        if (glucose < params.normalRangeMinMgDl) {
            return BolusCalculationResult.HypoglycemiaAlert(
                glucoseMgDl = glucose,
                monkeyMessage = "¡Ojo, estás baja ($glucose mg/dL, debajo de tu mínimo de ${params.normalRangeMinMgDl})! No te pongas insulina ahora. Tomá algo dulce rápido y medite de nuevo en 15 minutos."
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
        // Sin modelo de Carbs on Board (COB), el IOB solo descuenta de la corrección, nunca de carbos nuevos
        val appliedIobDeduction = round2(minOf(rawCorrectionUnits, safeIob))
        val netCorrectionUnits = max(0.0, rawCorrectionUnits - appliedIobDeduction)
        val afterIob = max(0.0, netCorrectionUnits + rawMealUnits)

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

        // Solo marca alerta de stacking si la insulina activa realmente descontó de una dosis > 0
        val hasActiveInsulinWarning = appliedIobDeduction > 0.05
        val exceedsMaxSafeDose = suggestedUnits > params.maxSafeDoseUnits

        val mood = when {
            exceedsMaxSafeDose || hasActiveInsulinWarning -> MonkeyMood.STACKING_WARNING
            suggestedUnits <= 0.0 && isWithinNormalRange -> MonkeyMood.HAPPY_IN_RANGE
            suggestedUnits <= 0.0 && !isWithinNormalRange -> MonkeyMood.CALM_SLIGHTLY_HIGH
            else -> MonkeyMood.SPEAKING_DOSE
        }

        val message = buildMonkeyMessage(
            glucose = glucose,
            isWithinNormalRange = isWithinNormalRange,
            foodItems = foodItems,
            foodSummary = foodSummary,
            rawCorrectionUnits = rawCorrectionUnits,
            appliedIobDeduction = appliedIobDeduction,
            safeIob = safeIob,
            exerciseDiscount = exerciseDiscount,
            unroundedTotal = unroundedTotal,
            suggestedUnits = suggestedUnits,
            exceedsMaxSafeDose = exceedsMaxSafeDose,
            inRangeStreak = inRangeStreak,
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
            DoseRoundingMode.NEAREST -> floor(scaled + 0.5 + 1e-9)
            DoseRoundingMode.FLOOR -> floor(scaled + 1e-9)
        }
        return round2(max(0.0, roundedScaled * safeStep))
    }

    private fun buildMonkeyMessage(
        glucose: Int,
        isWithinNormalRange: Boolean,
        foodItems: List<String>,
        foodSummary: String,
        rawCorrectionUnits: Double,
        appliedIobDeduction: Double,
        safeIob: Double,
        exerciseDiscount: Double,
        unroundedTotal: Double,
        suggestedUnits: Double,
        exceedsMaxSafeDose: Boolean,
        inRangeStreak: Int,
        params: InsulinParameters
    ): String {
        val base = when {
            // Caso 1: Da 0 U porque la insulina activa ya cubrió la cuenta
            suggestedUnits <= 0.0 && appliedIobDeduction > 0.05 -> {
                "Todavía tenés ${UnitsFormatter.format(safeIob)} U de insulina activa cubriendo esto, así que ahora son 0 unidades (no te pongas más)."
            }

            // Caso 2a: Da 0 U estando en rango, pero seleccionó comida/extra que redondeó a 0 U
            suggestedUnits <= 0.0 && isWithinNormalRange && foodItems.isNotEmpty() && unroundedTotal > 0.05 -> {
                "Estás bien en tu rango ($glucose mg/dL). Por comer $foodSummary serían ${UnitsFormatter.format(unroundedTotal)} U, que redondeado para tu lapicera da 0 unidades."
            }

            // Caso 2b: Da 0 U y está dentro de su rango normal (sin comidas)
            suggestedUnits <= 0.0 && isWithinNormalRange -> {
                if (inRangeStreak >= 2) {
                    "¡Qué crack! Ya llevás ${inRangeStreak + 1} controles seguidos en tu rango ($glucose mg/dL). 0 unidades."
                } else {
                    when (glucose % 3) {
                        0 -> "¡Estás impecable en $glucose mg/dL (rango ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl})! No necesitás insulina."
                        1 -> "¡Genial ese $glucose mg/dL! Estás re bien dentro de tu rango, 0 unidades."
                        else -> "¡Qué buen control ($glucose mg/dL)! Estás en tu rango normal, no hace falta ponerte insulina."
                    }
                }
            }

            // Caso 3: Da 0 U pero está apenitas arriba del rango normal (no llega al paso mínimo de lapicera)
            suggestedUnits <= 0.0 -> {
                "Estás apenitas arriba en $glucose mg/dL (${UnitsFormatter.format(unroundedTotal)} U exactas), pero redondeando para tu lapicera da 0 unidades, así que no hace falta inyectarte."
            }

            // Caso 4: Dosis > 0 U, SIN comida ni extras (solo corrección)
            foodItems.isEmpty() -> {
                "Estás en $glucose mg/dL. Para bajar a ${params.targetGlucoseMgDl} te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
            }

            // Caso 5: Dosis > 0 U, CON comida/extra y dentro del rango normal (sin corrección por glucemia)
            rawCorrectionUnits <= 0.05 -> {
                val roundingShiftedNoticeably =
                    abs(suggestedUnits - unroundedTotal) >= 0.2 &&
                        appliedIobDeduction < 0.05 &&
                        exerciseDiscount < 0.05
                if (roundingShiftedNoticeably) {
                    "Estás bien en tu rango ($glucose mg/dL). Por comer $foodSummary serían ${UnitsFormatter.format(unroundedTotal)} U; redondeado para tu lapicera te tocan ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)}."
                } else {
                    "Estás bien en tu rango ($glucose mg/dL). Por comer $foodSummary te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
                }
            }

            // Caso 6: Dosis > 0 U, CON comida/extra y arriba del rango normal
            else -> {
                val roundedCorr = roundToPenStep(
                    value = rawCorrectionUnits,
                    step = params.penStepUnits.stepUnits,
                    mode = params.roundingMode
                )
                when {
                    roundedCorr <= 0.0 -> {
                        "Estás apenitas arriba ($glucose mg/dL) y vas a comer $foodSummary; sumando todo te tocan ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
                    }
                    abs(roundedCorr - suggestedUnits) < 0.01 -> {
                        "Entre estar en $glucose mg/dL y comer $foodSummary, con el ajuste aplicado te quedan ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
                    }
                    else -> {
                        "Por estar en $glucose serían ${UnitsFormatter.format(roundedCorr)} ${UnitsFormatter.unitWord(roundedCorr)}, y sumando $foodSummary te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
                    }
                }
            }
        }

        val extras = buildList {
            if (appliedIobDeduction > 0.05 && suggestedUnits > 0.0) {
                add("Ya desconté ${UnitsFormatter.format(appliedIobDeduction)} U de insulina activa.")
            }
            if (exerciseDiscount > 0.05 && suggestedUnits > 0.0) {
                add("Incluye descuento por actividad física.")
            }
            if (isWithinNormalRange && suggestedUnits > 0.0 && foodItems.isNotEmpty() && glucose <= params.normalRangeMinMgDl + 10) {
                add("Como estás cerquita de tu mínimo (${params.normalRangeMinMgDl} mg/dL), empezá a comer tranquila apenas te apliques.")
            }
            if (exceedsMaxSafeDose) {
                add("¡Ojo! Supera tu tope habitual (${UnitsFormatter.format(params.maxSafeDoseUnits)} U), chequeá todo bien antes de aplicarla.")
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
