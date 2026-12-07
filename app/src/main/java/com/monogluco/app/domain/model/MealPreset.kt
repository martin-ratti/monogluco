package com.monogluco.app.domain.model

enum class MealInputMode(val label: String) {
    CARBS_GRAMS("Gramos de carbos"),
    DIRECT_UNITS("Unidades fijas")
}

enum class PortionSize(val label: String, val multiplier: Double) {
    SMALL("Chica", 0.75),
    NORMAL("Normal", 1.0),
    LARGE("Abundante", 1.35)
}

data class MealPreset(
    val id: String,
    val name: String,
    val emoji: String,
    val inputMode: MealInputMode = MealInputMode.CARBS_GRAMS,
    val insulinUnits: Double = 0.0,
    val carbsGrams: Int = 0
) {
    fun effectiveUnits(carbRatioGramsPerUnit: Int): Double {
        return when (inputMode) {
            MealInputMode.DIRECT_UNITS -> insulinUnits.coerceAtLeast(0.0)
            MealInputMode.CARBS_GRAMS -> {
                val safeRatio = carbRatioGramsPerUnit.coerceAtLeast(1)
                (carbsGrams.coerceAtLeast(0).toDouble() / safeRatio)
            }
        }
    }
}

data class SelectedMeal(
    val preset: MealPreset,
    val portionSize: PortionSize = PortionSize.NORMAL
) {
    fun unitsFor(carbRatioGramsPerUnit: Int): Double {
        return preset.effectiveUnits(carbRatioGramsPerUnit) * portionSize.multiplier
    }
}

object DefaultMeals {
    val list: List<MealPreset> = listOf(
        MealPreset(
            id = "meal_pastas",
            name = "Plato de pastas",
            emoji = "🍝",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 4.0,
            carbsGrams = 60
        ),
        MealPreset(
            id = "meal_papas",
            name = "Porción de papas",
            emoji = "🥔",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 2.0,
            carbsGrams = 30
        ),
        MealPreset(
            id = "meal_pizza",
            name = "Pizza (2 porciones)",
            emoji = "🍕",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 3.0,
            carbsGrams = 45
        ),
        MealPreset(
            id = "meal_mila_pure",
            name = "Milanesa con puré",
            emoji = "🍽️",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 2.5,
            carbsGrams = 38
        ),
        MealPreset(
            id = "meal_desayuno",
            name = "Desayuno / Merienda",
            emoji = "🥐",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 1.5,
            carbsGrams = 23
        ),
        MealPreset(
            id = "meal_fruta",
            name = "Fruta / Colación",
            emoji = "🍎",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 1.0,
            carbsGrams = 15
        )
    )
}
