package com.monogluco.app.domain.model

import java.text.Normalizer

enum class FoodCategory(val label: String) {
    ALL("Todos"),
    SAVORY("Salado"),
    SWEET("Dulce"),
    DRINKS_FRUIT("Bebidas y fruta")
}

data class CommonFoodItem(
    val id: String,
    val name: String,
    val emoji: String,
    val servingDescription: String,
    val carbsGramsPerServing: Int,
    val category: FoodCategory = FoodCategory.SAVORY
)

object CommonFoodsCatalog {
    val all: List<CommonFoodItem> = listOf(
        CommonFoodItem("cf_empanada", "Empanada", "🥟", "1 empanada", 20, FoodCategory.SAVORY),
        CommonFoodItem("cf_tarta", "Porción de tarta", "🥧", "1 porción (¼ de tarta)", 25, FoodCategory.SAVORY),
        CommonFoodItem("cf_arroz", "Arroz cocido", "🍚", "1 taza cocida", 45, FoodCategory.SAVORY),
        CommonFoodItem("cf_noquis", "Ñoquis", "🍝", "1 plato normal", 55, FoodCategory.SAVORY),
        CommonFoodItem("cf_ravioles", "Ravioles", "🥟", "1 plato normal", 50, FoodCategory.SAVORY),
        CommonFoodItem("cf_miga", "Sándwich de miga", "🥪", "1 triple", 18, FoodCategory.SAVORY),
        CommonFoodItem("cf_pan", "Pan miñón / rodaja", "🥖", "1 unidad mediana", 25, FoodCategory.SAVORY),
        CommonFoodItem("cf_hamburguesa", "Hamburguesa con pan", "🍔", "1 unidad simple", 32, FoodCategory.SAVORY),
        CommonFoodItem("cf_pancho", "Pancho", "🌭", "1 unidad con pan", 24, FoodCategory.SAVORY),
        CommonFoodItem("cf_medialuna", "Medialuna", "🥐", "1 medialuna", 18, FoodCategory.SWEET),
        CommonFoodItem("cf_alfajor_simple", "Alfajor simple", "🍪", "1 alfajor", 30, FoodCategory.SWEET),
        CommonFoodItem("cf_alfajor_triple", "Alfajor triple", "🍫", "1 alfajor triple", 45, FoodCategory.SWEET),
        CommonFoodItem("cf_helado", "Helado", "🍨", "2 bochas / vasito", 45, FoodCategory.SWEET),
        CommonFoodItem("cf_torta", "Porción de torta", "🍰", "1 porción mediana", 45, FoodCategory.SWEET),
        CommonFoodItem("cf_flan", "Flan con dulce", "🍮", "1 porción", 35, FoodCategory.SWEET),
        CommonFoodItem("cf_gaseosa", "Gaseosa común", "🥤", "1 vaso (250 ml)", 26, FoodCategory.DRINKS_FRUIT),
        CommonFoodItem("cf_jugo", "Jugo exprimido", "🍊", "1 vaso (250 ml)", 25, FoodCategory.DRINKS_FRUIT),
        CommonFoodItem("cf_banana", "Banana", "🍌", "1 mediana", 25, FoodCategory.DRINKS_FRUIT),
        CommonFoodItem("cf_manzana", "Manzana / Naranja", "🍎", "1 mediana", 18, FoodCategory.DRINKS_FRUIT),
        CommonFoodItem("cf_papa_horno", "Papa o batata", "🍠", "1 unidad mediana", 30, FoodCategory.SAVORY),
        CommonFoodItem("cf_choclo", "Choclo", "🌽", "1 entero", 22, FoodCategory.SAVORY),
        CommonFoodItem("cf_sushi", "Sushi", "🍣", "8 piezas", 42, FoodCategory.SAVORY),
        CommonFoodItem("cf_taco", "Taco / Fajita", "🌮", "1 unidad", 22, FoodCategory.SAVORY),
        CommonFoodItem("cf_cerveza", "Cerveza", "🍺", "1 pinta (450 ml)", 18, FoodCategory.DRINKS_FRUIT)
    )

    private val DIACRITICS_REGEX = Regex("\\p{Mn}+")

    private fun normalize(value: String): String =
        Normalizer.normalize(value.trim().lowercase(), Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")

    fun search(query: String, category: FoodCategory = FoodCategory.ALL): List<CommonFoodItem> {
        val clean = normalize(query)
        val byCategory = if (category == FoodCategory.ALL) all else all.filter { it.category == category }
        if (clean.isEmpty()) return byCategory
        return byCategory.filter {
            normalize(it.name).contains(clean) ||
                normalize(it.servingDescription).contains(clean)
        }
    }
}
