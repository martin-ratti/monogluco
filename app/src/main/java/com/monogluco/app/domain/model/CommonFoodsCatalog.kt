package com.monogluco.app.domain.model

import java.text.Normalizer

data class CommonFoodItem(
    val id: String,
    val name: String,
    val emoji: String,
    val servingDescription: String,
    val carbsGramsPerServing: Int
)

object CommonFoodsCatalog {
    val all: List<CommonFoodItem> = listOf(
        CommonFoodItem("cf_empanada", "Empanada", "🥟", "1 empanada", 20),
        CommonFoodItem("cf_tarta", "Porción de tarta", "🥧", "1 porción (¼ de tarta)", 25),
        CommonFoodItem("cf_arroz", "Arroz cocido", "🍚", "1 taza cocida", 45),
        CommonFoodItem("cf_noquis", "Ñoquis", "🍝", "1 plato normal", 55),
        CommonFoodItem("cf_ravioles", "Ravioles", "🥟", "1 plato normal", 50),
        CommonFoodItem("cf_miga", "Sándwich de miga", "🥪", "1 triple", 18),
        CommonFoodItem("cf_pan", "Pan miñón / rodaja", "🥖", "1 unidad mediana", 25),
        CommonFoodItem("cf_hamburguesa", "Hamburguesa con pan", "🍔", "1 unidad simple", 32),
        CommonFoodItem("cf_pancho", "Pancho", "🌭", "1 unidad con pan", 24),
        CommonFoodItem("cf_medialuna", "Medialuna", "🥐", "1 medialuna", 18),
        CommonFoodItem("cf_alfajor_simple", "Alfajor simple", "🍪", "1 alfajor", 30),
        CommonFoodItem("cf_alfajor_triple", "Alfajor triple", "🍫", "1 alfajor triple", 45),
        CommonFoodItem("cf_helado", "Helado", "🍨", "2 bochas / vasito", 45),
        CommonFoodItem("cf_torta", "Porción de torta", "🍰", "1 porción mediana", 45),
        CommonFoodItem("cf_flan", "Flan con dulce", "🍮", "1 porción", 35),
        CommonFoodItem("cf_gaseosa", "Gaseosa común", "🥤", "1 vaso (250 ml)", 26),
        CommonFoodItem("cf_jugo", "Jugo exprimido", "🍊", "1 vaso (250 ml)", 25),
        CommonFoodItem("cf_banana", "Banana", "🍌", "1 mediana", 25),
        CommonFoodItem("cf_manzana", "Manzana / Naranja", "🍎", "1 mediana", 18),
        CommonFoodItem("cf_papa_horno", "Papa o batata", "🍠", "1 unidad mediana", 30),
        CommonFoodItem("cf_choclo", "Choclo", "🌽", "1 entero", 22),
        CommonFoodItem("cf_sushi", "Sushi", "🍣", "8 piezas", 42),
        CommonFoodItem("cf_taco", "Taco / Fajita", "🌮", "1 unidad", 22),
        CommonFoodItem("cf_cerveza", "Cerveza", "🍺", "1 pinta (450 ml)", 18)
    )

    private val DIACRITICS_REGEX = Regex("\\p{Mn}+")

    private fun normalize(value: String): String =
        Normalizer.normalize(value.trim().lowercase(), Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")

    fun search(query: String): List<CommonFoodItem> {
        val clean = normalize(query)
        if (clean.isEmpty()) return all
        return all.filter {
            normalize(it.name).contains(clean) ||
                normalize(it.servingDescription).contains(clean)
        }
    }
}
