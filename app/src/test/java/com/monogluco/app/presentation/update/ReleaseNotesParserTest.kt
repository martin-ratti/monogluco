package com.monogluco.app.presentation.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesParserTest {

    @Test
    fun `parse returns friendly fallback when notes only contain GitHub Full Changelog URL`() {
        val raw = "**Full Changelog**: https://github.com/martin-ratti/monogluco/compare/v1.1.0...v1.1.1"
        val items = ReleaseNotesParser.parse(raw)

        assertEquals(1, items.size)
        assertEquals(ChangeCategory.IMPROVEMENT, items[0].category)
        assertFalse(items[0].text.contains("http"))
        assertFalse(items[0].text.contains("**"))
        assertTrue(items[0].text.contains("Mejoras generales"))
    }

    @Test
    fun `parse cleans GitHub PR markdown and categorizes conventional commits`() {
        val raw = """
            ## What's Changed
            * feat(update): rediseño de la pantalla de actualización by @martin-ratti in https://github.com/martin-ratti/monogluco/pull/12
            * fix(ui): padding inferior en onboarding (#13)
            - security: endurecer validación de URLs HTTPS
            - perf: carga más rápida del historial
            **Full Changelog**: https://github.com/martin-ratti/monogluco/compare/v1.1.1...v1.1.2
        """.trimIndent()

        val items = ReleaseNotesParser.parse(raw)
        assertEquals(4, items.size)

        assertEquals(ChangeCategory.FEATURE, items[0].category)
        assertEquals("Rediseño de la pantalla de actualización", items[0].text)

        assertEquals(ChangeCategory.FIX, items[1].category)
        assertEquals("Padding inferior en onboarding", items[1].text)

        assertEquals(ChangeCategory.SECURITY, items[2].category)
        assertEquals("Endurecer validación de URLs HTTPS", items[2].text)

        assertEquals(ChangeCategory.IMPROVEMENT, items[3].category)
        assertEquals("Carga más rápida del historial", items[3].text)
    }

    @Test
    fun `parse handles explicit Spanish category bullets`() {
        val raw = """
            - Nuevo: Lista de cambios clara y bonita
            - Corrección: Ajuste menor en notificaciones
            - Mejora: Botones más grandes y cómodos
            - Seguridad: Verificación automática de descarga
        """.trimIndent()

        val items = ReleaseNotesParser.parse(raw)
        assertEquals(4, items.size)
        assertEquals(ChangeCategory.FEATURE, items[0].category)
        assertEquals("Lista de cambios clara y bonita", items[0].text)
        assertEquals(ChangeCategory.FIX, items[1].category)
        assertEquals("Ajuste menor en notificaciones", items[1].text)
        assertEquals(ChangeCategory.IMPROVEMENT, items[2].category)
        assertEquals(ChangeCategory.SECURITY, items[3].category)
    }

    @Test
    fun `parse deduplicates items and caps list at 8`() {
        val lines = buildList {
            add("- Mejora: Cambio repetido")
            add("- Mejora: cambio repetido")
            repeat(12) { idx -> add("- feat: Novedad número $idx") }
        }.joinToString("\n")

        val items = ReleaseNotesParser.parse(lines)
        assertEquals(8, items.size)
        assertEquals("Cambio repetido", items[0].text)
    }
}
