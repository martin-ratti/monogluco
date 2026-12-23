package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.BolusCalculationResult
import com.monogluco.app.domain.model.DoseRoundingMode
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MonkeyMood
import com.monogluco.app.domain.model.SelectedMeal
import com.monogluco.app.domain.model.SplitDosePlan
import kotlin.math.abs
import kotlin.math.ceil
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
        isHighFatMeal: Boolean = false,
        activeInsulinUnits: Double = 0.0,
        glucoseTrend: GlucoseTrend? = null,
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
        val firstName = params.patientName.trim().substringBefore(" ").takeIf { it.isNotEmpty() }

        val trimmed = glucoseInput.trim()
        if (trimmed.isEmpty()) {
            return if (foodItems.isNotEmpty()) {
                BolusCalculationResult.WaitingInput(
                    monkeyMessage = "¡Qué rico, $foodSummary! Poné arriba en cuánto estás así te calculo cuántas unidades te tocan."
                )
            } else {
                val greeting = if (firstName != null) {
                    "¡Hola $firstName! Poné en cuánto está tu glucemia y si vas a comer algo así te digo cuántas unidades te tocan."
                } else {
                    "¡Hola! Poné en cuánto está tu glucemia y si vas a comer algo así te digo cuántas unidades te tocan."
                }
                BolusCalculationResult.WaitingInput(monkeyMessage = greeting)
            }
        }

        val glucose = trimmed.toIntOrNull()
            ?: return BolusCalculationResult.InvalidInput(
                rawGlucose = 0,
                monkeyMessage = "Ese valor no parece un número válido. Ingresá tu glucemia en mg/dL."
            )

        if (trimmed.length == 1 && glucose in 1..9) {
            val typingMessage = if (foodItems.isNotEmpty()) {
                "Seguí escribiendo tu glucemia para calcular con $foodSummary..."
            } else {
                "Seguí escribiendo tu glucemia en mg/dL..."
            }
            return BolusCalculationResult.WaitingInput(
                monkeyMessage = typingMessage,
                mood = MonkeyMood.IDLE
            )
        }

        if (glucose < MIN_VALID_GLUCOSE || glucose > MAX_VALID_GLUCOSE) {
            val errorMessage = if (glucose < MIN_VALID_GLUCOSE) {
                "Ese valor ($glucose mg/dL) es demasiado bajo para calcular. Revisá si falta algún dígito."
            } else {
                "Mmm, ¿pusiste un número de más? Revisá ese $glucose mg/dL antes de calcular."
            }
            return BolusCalculationResult.InvalidInput(
                rawGlucose = glucose,
                monkeyMessage = errorMessage
            )
        }

        if (glucose < params.normalRangeMinMgDl) {
            val hypoMessage = when {
                glucoseTrend?.isFalling == true ->
                    "¡Ojo, estás baja ($glucose mg/dL) y sigue bajando (${glucoseTrend.symbol})! No te pongas insulina ahora. Tomá 15 g de azúcar rápida ya mismo, confirmá con pinchazo si podés y medite de nuevo en 15 minutos."
                glucoseTrend?.isRising == true ->
                    "Estás baja ($glucose mg/dL, debajo de tu mínimo de ${params.normalRangeMinMgDl}), aunque la flecha (${glucoseTrend.symbol}) muestra que ya empezó a subir. Igual 0 unidades ahora y volvé a medirte en 15 minutos para confirmar que entraste en rango."
                else ->
                    "¡Ojo, estás baja ($glucose mg/dL, debajo de tu mínimo de ${params.normalRangeMinMgDl})! No te pongas insulina ahora. Tomá algo dulce rápido y medite de nuevo en 15 minutos."
            }
            return BolusCalculationResult.HypoglycemiaAlert(
                glucoseMgDl = glucose,
                glucoseTrend = glucoseTrend,
                monkeyMessage = hypoMessage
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
        val subtotalBeforeTrend = max(0.0, netCorrectionUnits + rawMealUnits)

        val isImpendingHypo =
            (glucoseTrend == GlucoseTrend.FALLING_FAST && glucose <= params.normalRangeMinMgDl + 35) ||
                (glucoseTrend == GlucoseTrend.FALLING && glucose <= params.normalRangeMinMgDl + 20)

        var isTrendUpwardBlockedByIob = false
        val trendAdjustmentUnits = if (!params.trendAdjustmentEnabled || glucoseTrend == null || glucoseTrend == GlucoseTrend.STABLE) {
            0.0
        } else {
            val rawDelta = round2(
                (glucoseTrend.projectedDeltaMgDl / safeIsf)
                    .coerceIn(-MAX_TREND_ADJUSTMENT_UNITS, MAX_TREND_ADJUSTMENT_UNITS)
            )
            when {
                rawDelta > 0.0 -> when {
                    safeIob > 0.05 -> {
                        isTrendUpwardBlockedByIob = true
                        0.0
                    }
                    isWithinNormalRange && rawMealUnits <= 0.01 -> 0.0
                    else -> rawDelta
                }
                rawDelta < 0.0 -> {
                    if (subtotalBeforeTrend <= 0.0) {
                        0.0
                    } else {
                        -round2(minOf(subtotalBeforeTrend, abs(rawDelta)))
                    }
                }
                else -> 0.0
            }
        }

        val afterTrend = max(0.0, subtotalBeforeTrend + trendAdjustmentUnits)

        val exerciseDiscount = if (isExercisePlanned && params.exerciseReductionPercent > 0) {
            round2(afterTrend * (params.exerciseReductionPercent.coerceIn(0, 80) / 100.0))
        } else {
            0.0
        }

        val unroundedTotal = round2(max(0.0, afterTrend - exerciseDiscount))
        val suggestedUnits = roundToPenStep(
            value = unroundedTotal,
            step = params.penStepUnits.stepUnits,
            mode = params.roundingMode
        )

        val splitDosePlan = if (isHighFatMeal && suggestedUnits > 0.0) {
            val step = params.penStepUnits.stepUnits.takeIf { it > 0.0 } ?: 1.0
            val half = suggestedUnits / 2.0
            val firstDose = round2(ceil((half / step) - 1e-9) * step).coerceAtMost(suggestedUnits)
            val secondDose = round2(max(0.0, suggestedUnits - firstDose))
            SplitDosePlan(
                firstDoseUnits = firstDose,
                secondDoseUnits = secondDose,
                preMealMinutes = 15,
                secondDoseDelayMinutes = 90
            )
        } else {
            null
        }

        // Solo marca alerta de stacking si la insulina activa realmente descontó de una dosis > 0
        val hasActiveInsulinWarning = appliedIobDeduction > 0.05
        val exceedsMaxSafeDose = suggestedUnits > params.maxSafeDoseUnits

        val aboveNormalMax = glucose - params.normalRangeMaxMgDl
        val isVeryHigh = aboveNormalMax >= VERY_HIGH_WORRIED_DELTA_MG_DL
        val isModeratelyHigh = aboveNormalMax >= HIGH_WORRIED_DELTA_MG_DL

        val mood = when {
            exceedsMaxSafeDose || hasActiveInsulinWarning || isImpendingHypo -> MonkeyMood.STACKING_WARNING
            suggestedUnits <= 0.0 && isWithinNormalRange && glucoseTrend == GlucoseTrend.RISING_FAST -> MonkeyMood.CALM_SLIGHTLY_HIGH
            suggestedUnits <= 0.0 && isWithinNormalRange -> MonkeyMood.HAPPY_IN_RANGE
            suggestedUnits <= 0.0 && !isWithinNormalRange -> MonkeyMood.CALM_SLIGHTLY_HIGH
            isVeryHigh -> MonkeyMood.VERY_HIGH_WORRIED
            isModeratelyHigh -> MonkeyMood.HIGH_WORRIED
            else -> MonkeyMood.SPEAKING_DOSE
        }

        val message = buildMonkeyMessage(
            glucose = glucose,
            isWithinNormalRange = isWithinNormalRange,
            isModeratelyHigh = isModeratelyHigh,
            isVeryHigh = isVeryHigh,
            firstName = firstName,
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
            glucoseTrend = glucoseTrend,
            trendAdjustmentUnits = trendAdjustmentUnits,
            isImpendingHypo = isImpendingHypo,
            isTrendUpwardBlockedByIob = isTrendUpwardBlockedByIob,
            splitDosePlan = splitDosePlan,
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
            glucoseTrend = glucoseTrend,
            trendAdjustmentUnits = trendAdjustmentUnits,
            isImpendingHypoglycemia = isImpendingHypo,
            isTrendUpwardBlockedByIob = isTrendUpwardBlockedByIob,
            isHighFatMeal = isHighFatMeal,
            splitDosePlan = splitDosePlan,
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
        isModeratelyHigh: Boolean,
        isVeryHigh: Boolean,
        firstName: String?,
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
        glucoseTrend: GlucoseTrend?,
        trendAdjustmentUnits: Double,
        isImpendingHypo: Boolean,
        isTrendUpwardBlockedByIob: Boolean,
        splitDosePlan: SplitDosePlan?,
        params: InsulinParameters
    ): String {
        val base = when {
            // Caso 0a: Da 0 U y hay tendencia de baja cerca del mínimo normal (baja inminente)
            suggestedUnits <= 0.0 && isImpendingHypo && glucoseTrend != null -> {
                val fastText = if (glucoseTrend == GlucoseTrend.FALLING_FAST) " rápido" else ""
                "¡Ojo! Aunque ahora marca $glucose mg/dL, la flecha (${glucoseTrend.symbol}) muestra que está bajando$fastText. 0 unidades: tené algo dulce a mano, confirmá con pinchazo si sentís síntomas y medite en 15 minutos."
            }

            // Caso 0b: Da 0 U porque el ajuste por flecha en bajada compensó la dosis
            suggestedUnits <= 0.0 && trendAdjustmentUnits < -0.05 && glucoseTrend != null -> {
                "Como viene bajando (${glucoseTrend.symbol}), el ajuste por tendencia compensó la cuenta y ahora son 0 unidades. Medite de nuevo en 15–30 minutos para confirmar que frena."
            }

            // Caso 1: Da 0 U porque la insulina activa ya cubrió la cuenta
            suggestedUnits <= 0.0 && appliedIobDeduction > 0.05 -> {
                "Todavía tenés ${UnitsFormatter.format(safeIob)} U de insulina activa cubriendo esto, así que ahora son 0 unidades (no te pongas más)."
            }

            // Caso 2a: Da 0 U estando en rango, pero seleccionó comida/extra que redondeó a 0 U
            suggestedUnits <= 0.0 && isWithinNormalRange && foodItems.isNotEmpty() && unroundedTotal > 0.05 -> {
                "Estás bien en tu rango ($glucose mg/dL). Por comer $foodSummary serían ${UnitsFormatter.format(unroundedTotal)} U, que redondeado para tu lapicera da 0 unidades."
            }

            // Caso 2b-trend: En rango sin comidas pero subiendo rápido (↑)
            suggestedUnits <= 0.0 && isWithinNormalRange && foodItems.isEmpty() && glucoseTrend == GlucoseTrend.RISING_FAST -> {
                "Ahora estás en $glucose mg/dL, pero la flecha (↑) muestra que está subiendo rápido. No te corrijas estando en rango: volvé a chequear en 30 minutos."
            }

            // Caso 2b: Da 0 U y está dentro de su rango normal (sin comidas)
            suggestedUnits <= 0.0 && isWithinNormalRange -> {
                if (inRangeStreak >= 2) {
                    if (firstName != null) {
                        "¡Qué crack, $firstName! Ya llevás ${inRangeStreak + 1} controles seguidos en tu rango ($glucose mg/dL). 0 unidades."
                    } else {
                        "¡Qué crack! Ya llevás ${inRangeStreak + 1} controles seguidos en tu rango ($glucose mg/dL). 0 unidades."
                    }
                } else {
                    val namePart = if (firstName != null) ", $firstName" else ""
                    when (glucose % 3) {
                        0 -> "¡Estás impecable$namePart en $glucose mg/dL (rango ${params.normalRangeMinMgDl}–${params.normalRangeMaxMgDl})! No necesitás insulina."
                        1 -> "¡Genial ese $glucose mg/dL$namePart! Estás re bien dentro de tu rango, 0 unidades."
                        else -> "¡Qué buen control$namePart ($glucose mg/dL)! Estás en tu rango normal, no hace falta ponerte insulina."
                    }
                }
            }

            // Caso 3: Da 0 U pero está apenitas arriba del rango normal (no llega al paso mínimo de lapicera)
            suggestedUnits <= 0.0 -> {
                "Estás apenitas arriba en $glucose mg/dL (${UnitsFormatter.format(unroundedTotal)} U exactas), pero redondeando para tu lapicera da 0 unidades, así que no hace falta inyectarte."
            }

            // Caso 4: Dosis > 0 U, SIN comida ni extras (solo corrección)
            foodItems.isEmpty() -> when {
                isVeryHigh ->
                    "¡Epa, está bastante alta ($glucose mg/dL)! Para bajar a ${params.targetGlucoseMgDl} ponete ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina, tomá agua y chequeate en 2 hs."
                isModeratelyHigh ->
                    "Uh, subió un poco ($glucose mg/dL). Tranqui, para bajar a ${params.targetGlucoseMgDl} te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
                else ->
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
                    isVeryHigh -> {
                        "¡Uff, está bastante alta ($glucose mg/dL)! Entre bajarla y comer $foodSummary te tocan ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina. Tomá agua y chequeate en 2 hs."
                    }
                    isModeratelyHigh && roundedCorr > 0.0 && abs(roundedCorr - suggestedUnits) >= 0.01 -> {
                        "Subió un poco ($glucose mg/dL: ${UnitsFormatter.format(roundedCorr)} ${UnitsFormatter.unitWord(roundedCorr)}), y sumando $foodSummary te tenés que poner ${UnitsFormatter.format(suggestedUnits)} ${UnitsFormatter.unitWord(suggestedUnits)} de insulina."
                    }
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
            if (splitDosePlan != null) {
                if (splitDosePlan.isSplittable) {
                    add("Por comida grasa, dividila: ${UnitsFormatter.format(splitDosePlan.firstDoseUnits)} U unos 15 min antes de comer y ${UnitsFormatter.format(splitDosePlan.secondDoseUnits)} U a la 1 h 30 min después.")
                } else {
                    add("Al ser comida grasa, con tu lapicera (${params.penStepUnits.label}) no se puede partir esta dosis; aplicate ${UnitsFormatter.format(suggestedUnits)} U y chequeate a la 1 h 30 min.")
                }
            }
            if (glucoseTrend != null && glucoseTrend != GlucoseTrend.STABLE) {
                when {
                    isImpendingHypo && suggestedUnits > 0.0 -> {
                        add("¡Cuidado! Estás en $glucose mg/dL y bajando (${glucoseTrend.symbol}): conviene comer primero o esperar a que frene la bajada y confirmar con pinchazo si tenés dudas.")
                    }
                    trendAdjustmentUnits > 0.05 -> {
                        add("Sumé +${UnitsFormatter.format(trendAdjustmentUnits)} U por la tendencia (${glucoseTrend.symbol}).")
                    }
                    trendAdjustmentUnits < -0.05 && suggestedUnits > 0.0 -> {
                        add("Desconté ${UnitsFormatter.format(abs(trendAdjustmentUnits))} U porque viene bajando (${glucoseTrend.symbol}).")
                    }
                    isTrendUpwardBlockedByIob -> {
                        add("Como tenés insulina activa, no sumé extra por la flecha (${glucoseTrend.symbol}) para evitar apilar insulina.")
                    }
                    !params.trendAdjustmentEnabled && suggestedUnits > 0.0 -> {
                        when {
                            glucoseTrend.isRising && foodItems.isNotEmpty() && glucose > params.normalRangeMinMgDl + 20 -> {
                                add("Como está subiendo (${glucoseTrend.symbol}), si tu médico lo aprueba suele ayudar aplicarte unos 10–15 min antes de comer.")
                            }
                            glucoseTrend.isRising -> {
                                add("La flecha (${glucoseTrend.symbol}) indica suba: chequeá en 30–60 min (en Ajustes podés activar el ajuste por flecha si tu médico lo aprueba).")
                            }
                            glucoseTrend.isFalling && !isImpendingHypo -> {
                                add("La flecha (${glucoseTrend.symbol}) indica bajada: revisá si conviene esperar unos minutos o empezar a comer enseguida.")
                            }
                        }
                    }
                }
            }
            if (!isImpendingHypo && isWithinNormalRange && suggestedUnits > 0.0 && foodItems.isNotEmpty() && glucose <= params.normalRangeMinMgDl + 10) {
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
        const val MAX_TREND_ADJUSTMENT_UNITS = 3.0
        const val HIGH_WORRIED_DELTA_MG_DL = 50
        const val VERY_HIGH_WORRIED_DELTA_MG_DL = 120
    }
}
