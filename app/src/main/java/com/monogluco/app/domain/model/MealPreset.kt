package com.monogluco.app.domain.model

enum class MealInputMode(val label: String) {
    CARBS_GRAMS("Gramos de carbos"),
    DIRECT_UNITS("Unidades fijas")
}

enum class PortionSize(
    val label: String,
    val multiplier: Double,
    val defaultExample: String
) {
    SMALL("Chica", 0.75, "Menos de lo habitual (~¾ plato)"),
    MEDIUM("Mediana", 1.0, "Tu porción normal de siempre"),
    LARGE("Grande", 1.35, "Plato bien lleno o repetís")
}

data class MealPreset(
    val id: String,
    val name: String,
    val emoji: String,
    val inputMode: MealInputMode = MealInputMode.CARBS_GRAMS,
    val insulinUnits: Double = 0.0,
    val carbsGrams: Int = 0,
    val smallExample: String = "",
    val mediumExample: String = "",
    val largeExample: String = "",
    val isHighFat: Boolean = false
) {
    fun effectiveUnits(carbRatioGramsPerUnit: Int): Double {
        return when (inputMode) {
            MealInputMode.DIRECT_UNITS -> insulinUnits.coerceAtLeast(0.0)
            MealInputMode.CARBS_GRAMS -> {
                val safeRatio = carbRatioGramsPerUnit.coerceAtLeast(1)
                carbsGrams.coerceAtLeast(0).toDouble() / safeRatio
            }
        }
    }

    fun exampleFor(size: PortionSize): String {
        val own = when (size) {
            PortionSize.SMALL -> smallExample
            PortionSize.MEDIUM -> mediumExample
            PortionSize.LARGE -> largeExample
        }.trim()

        if (own.isNotEmpty()) return own

        val defaultMatch = DefaultMeals.list.find { it.id == id }
        val fromDefault = when (size) {
            PortionSize.SMALL -> defaultMatch?.smallExample
            PortionSize.MEDIUM -> defaultMatch?.mediumExample
            PortionSize.LARGE -> defaultMatch?.largeExample
        }?.trim().orEmpty()

        return fromDefault.ifEmpty { size.defaultExample }
    }
}

data class SelectedMeal(
    val preset: MealPreset,
    val portionSize: PortionSize = PortionSize.MEDIUM
) {
    fun unitsFor(carbRatioGramsPerUnit: Int): Double {
        return preset.effectiveUnits(carbRatioGramsPerUnit) * portionSize.multiplier
    }
}

object DefaultMeals {
    val list: List<MealPreset> = listOf(
        MealPreset(
            id = "meal_pastas",
            name = "Pastas",
            emoji = "🍝",
            inputMode = MealInputMode.CARBS_GRAMS,
            carbsGrams = 50,
            smallExample = "Medio plato de fideos",
            mediumExample = "1 plato cocido (~200 g)",
            largeExample = "Plato hondo lleno o ravioles (60 g)"
        ),
        MealPreset(
            id = "meal_papas",
            name = "Papas",
            emoji = "🥔",
            inputMode = MealInputMode.CARBS_GRAMS,
            carbsGrams = 40,
            smallExample = "1 papa chica (~100 g = 20 g)",
            mediumExample = "1 papa mediana (~200 g)",
            largeExample = "Plato abundante o puré grande"
        ),
        MealPreset(
            id = "meal_pizza",
            name = "Pizza",
            emoji = "🍕",
            inputMode = MealInputMode.CARBS_GRAMS,
            carbsGrams = 47,
            smallExample = "1 porción común o 2 a la piedra",
            mediumExample = "2 porciones de pizza común",
            largeExample = "3 porciones",
            isHighFat = true
        ),
        MealPreset(
            id = "meal_mila_pure",
            name = "Mila con puré",
            emoji = "🍽️",
            inputMode = MealInputMode.CARBS_GRAMS,
            carbsGrams = 45,
            smallExample = "Mila con poco puré (~100 g papa)",
            mediumExample = "1 mila con puré mediano (~200 g)",
            largeExample = "2 milas o mucho puré"
        ),
        MealPreset(
            id = "meal_desayuno",
            name = "Desayuno / Merienda",
            emoji = "🥐",
            inputMode = MealInputMode.CARBS_GRAMS,
            carbsGrams = 26,
            smallExample = "1 bizcochito (19 g) o 1 medialuna",
            mediumExample = "2 reb. pan lactal o bizcochito + leche",
            largeExample = "2 bizcochitos o 2 medialunas manteca"
        ),
        MealPreset(
            id = "meal_fruta",
            name = "Fruta / Colación",
            emoji = "🍎",
            inputMode = MealInputMode.CARBS_GRAMS,
            carbsGrams = 20,
            smallExample = "1 mandarina, kiwi o durazno (10 g)",
            mediumExample = "1 manzana, pera o naranja (200 g)",
            largeExample = "1 banana (24 g) o manzana grande"
        )
    )
}
