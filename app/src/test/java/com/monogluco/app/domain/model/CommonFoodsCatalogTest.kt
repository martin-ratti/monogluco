package com.monogluco.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonFoodsCatalogTest {

    @Test
    fun `blank query returns full catalog`() {
        val result = CommonFoodsCatalog.search("   ")
        assertEquals(CommonFoodsCatalog.all.size, result.size)
        assertTrue(result.isNotEmpty())
    }

    @Test
    fun `search matches accent-insensitive, case-insensitive and alias queries`() {
        assertTrue(CommonFoodsCatalog.search("noquis").any { it.id == "cf_noquis" })
        assertTrue(CommonFoodsCatalog.search("EMPANADA").any { it.id == "cf_empanada" })
        assertTrue(CommonFoodsCatalog.search("bizcochos").any { it.id == "cf_bizcochito" })
        assertTrue(CommonFoodsCatalog.search("chipacito").any { it.id == "cf_chipa" })
        assertTrue(CommonFoodsCatalog.search("lechuga").any { it.id == "cf_verdes_crudos" })
        assertTrue(CommonFoodsCatalog.search("mandarina").any { it.id == "cf_fruta_chica" })
        assertTrue(CommonFoodsCatalog.search("asado").any { it.id == "cf_carne_asado" })
    }

    @Test
    fun `unknown query returns empty list`() {
        val result = CommonFoodsCatalog.search("alimento_inexistente_xyz")
        assertTrue(result.isEmpty())
    }

    @Test
    fun `category filter narrows catalog accurately`() {
        val dairy = CommonFoodsCatalog.search("", FoodCategory.DAIRY)
        assertTrue(dairy.isNotEmpty())
        assertTrue(dairy.all { it.category == FoodCategory.DAIRY })
        assertTrue(dairy.any { it.id == "cf_leche" })

        val bread = CommonFoodsCatalog.search("", FoodCategory.BREAD_BAKERY)
        assertTrue(bread.any { it.id == "cf_bizcochito" })
        assertTrue(bread.any { it.id == "cf_chipa" })

        val heladoInVegetables = CommonFoodsCatalog.search("helado", FoodCategory.VEGETABLES)
        assertTrue(heladoInVegetables.isEmpty())

        val sweets = CommonFoodsCatalog.search("", FoodCategory.SWEETS_DRINKS)
        assertTrue(sweets.any { it.id == "cf_helado" })
        assertTrue(sweets.any { it.id == "cf_gaseosa_diet" })

        val fruits = CommonFoodsCatalog.search("", FoodCategory.FRUITS)
        assertTrue(fruits.any { it.id == "cf_frutillas" })
    }

    @Test
    fun `catalog preserves exact Paraguay leaflet values and bizcochito range`() {
        val byId = CommonFoodsCatalog.all.associateBy { it.id }

        val bizcochito = byId.getValue("cf_bizcochito")
        assertEquals(19.0, bizcochito.carbsGramsPerServing, 0.001)
        assertTrue(bizcochito.servingDescription.contains("18–20"))
        assertTrue(bizcochito.isHighFat)

        assertEquals(13.5, byId.getValue("cf_empanada").carbsGramsPerServing, 0.001)
        assertEquals(26.5, byId.getValue("cf_pan_lactal").carbsGramsPerServing, 0.001)
        assertEquals(47.0, byId.getValue("cf_pizza_comun").carbsGramsPerServing, 0.001)
        assertEquals(22.5, byId.getValue("cf_pizza_piedra").carbsGramsPerServing, 0.001)
        assertEquals(21.0, byId.getValue("cf_helado").carbsGramsPerServing, 0.001)
        assertEquals(2.5, byId.getValue("cf_galletita_agua_chica").carbsGramsPerServing, 0.001)
        assertEquals(0.0, byId.getValue("cf_gaseosa_diet").carbsGramsPerServing, 0.001)
        assertEquals(38.0, byId.getValue("cf_mandioca_100").carbsGramsPerServing, 0.001)
        assertEquals(31.0, byId.getValue("cf_chipa").carbsGramsPerServing, 0.001)
    }
}
