package com.monogluco.app.domain.model

import com.monogluco.app.domain.usecase.UnitsFormatter
import com.monogluco.app.presentation.history.HistoryReportExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InsulinParameterValidatorTest {

    @Test
    fun `validateCore accepts coherent clinical values and rejects out-of-range target or narrow gap`() {
        assertNull(
            InsulinParameterValidator.validateCore(
                minNormal = 80,
                maxNormal = 150,
                target = 120,
                isf = 35,
                carbRatio = 15
            )
        )

        // Gap menor a 10 mg/dL
        assertNotNull(
            InsulinParameterValidator.validateCore(
                minNormal = 80,
                maxNormal = 85,
                target = 82,
                isf = 35,
                carbRatio = 15
            )
        )

        // Objetivo fuera del rango normal
        assertNotNull(
            InsulinParameterValidator.validateCore(
                minNormal = 90,
                maxNormal = 140,
                target = 160,
                isf = 35,
                carbRatio = 15
            )
        )

        // Máximo por encima de 260
        assertNotNull(
            InsulinParameterValidator.validateCore(
                minNormal = 80,
                maxNormal = 300,
                target = 150,
                isf = 35,
                carbRatio = 15
            )
        )
    }

    @Test
    fun `UnitsFormatter formats Spanish lists and sanitizes decimal inputs`() {
        assertEquals("", UnitsFormatter.joinSpanishList(emptyList()))
        assertEquals("Pastas", UnitsFormatter.joinSpanishList(listOf("Pastas")))
        assertEquals("Pastas y Pan", UnitsFormatter.joinSpanishList(listOf("Pastas", "Pan")))
        assertEquals(
            "Pastas, Pan y Helado",
            UnitsFormatter.joinSpanishList(listOf("Pastas", "Pan", "Helado"))
        )

        assertEquals("12.59", UnitsFormatter.sanitizeDecimalInput("12.5.9abc"))
        assertEquals("0,5", UnitsFormatter.sanitizeDecimalInput(",5"))
    }

    @Test
    fun `HistoryReportExporter neutralizes CSV formula injection prefixes`() {
        assertEquals("\"'=SUM(A1:A2)\"", HistoryReportExporter.escapeCsvTextField("=SUM(A1:A2)"))
        assertEquals("\"'-1 U por caminata\"", HistoryReportExporter.escapeCsvTextField("-1 U por caminata"))
        assertEquals("\"Cena \"\"cumple\"\"\"", HistoryReportExporter.escapeCsvTextField("Cena \"cumple\""))
    }
}
