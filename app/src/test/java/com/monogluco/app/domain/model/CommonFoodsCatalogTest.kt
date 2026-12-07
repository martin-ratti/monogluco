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
    fun `search matches accent-insensitive and case-insensitive queries`() {
        val noquis = CommonFoodsCatalog.search("noquis")
        assertTrue(noquis.any { it.id == "cf_noquis" })

        val empanada = CommonFoodsCatalog.search("EMPANADA")
        assertTrue(empanada.any { it.id == "cf_empanada" })
    }

    @Test
    fun `unknown query returns empty list`() {
        val result = CommonFoodsCatalog.search("alimento_inexistente_xyz")
        assertTrue(result.isEmpty())
    }
}
