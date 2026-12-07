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
    val largeExample: String = ""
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
            insulinUnits = 4.0,
            carbsGrams = 60,
            smallExample = "Medio plato o cazuela chica",
            mediumExample = "1 plato normal al ras",
            largeExample = "Plato hondo lleno o repetís"
        ),
        MealPreset(
            id = "meal_papas",
            name = "Papas",
            emoji = "🥔",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 2.0,
            carbsGrams = 30,
            smallExample = "Puñadito / guarnición chica",
            mediumExample = "1 guarnición normal",
            largeExample = "Plato grande o bandeja"
        ),
        MealPreset(
            id = "meal_pizza",
            name = "Pizza",
            emoji = "🍕",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 3.0,
            carbsGrams = 45,
            smallExample = "1 porción y media",
            mediumExample = "2 porciones normales",
            largeExample = "3 porciones"
        ),
        MealPreset(
            id = "meal_mila_pure",
            name = "Mila con puré",
            emoji = "🍽️",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 2.5,
            carbsGrams = 38,
            smallExample = "Mila chica con poco puré",
            mediumExample = "1 mila con puré normal",
            largeExample = "2 milas o mucho puré"
        ),
        MealPreset(
            id = "meal_desayuno",
            name = "Desayuno / Merienda",
            emoji = "🥐",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 1.5,
            carbsGrams = 23,
            smallExample = "1 tostada o 1 medialuna",
            mediumExample = "2 tostadas o 2 medialunas",
            largeExample = "Tostado entero o 3 facturas"
        ),
        MealPreset(
            id = "meal_fruta",
            name = "Fruta / Colación",
            emoji = "🍎",
            inputMode = MealInputMode.CARBS_GRAMS,
            insulinUnits = 1.0,
            carbsGrams = 15,
            smallExample = "1 mandarina o fruta chica",
            mediumExample = "1 manzana o naranja",
            largeExample = "Banana grande o bowl"
        )
    )
}
