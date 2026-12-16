package com.monogluco.app.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsFormatterTest {

    @Test
    fun `formatCompact rounds to 1 decimal and drops dot-zero`() {
        assertEquals("0", UnitsFormatter.formatCompact(0.02))
        assertEquals("2.5", UnitsFormatter.formatCompact(2.53))
        assertEquals("1.5", UnitsFormatter.formatCompact(1.53))
        assertEquals("3.7", UnitsFormatter.formatCompact(3.67))
        assertEquals("4", UnitsFormatter.formatCompact(4.0))
        assertEquals("3", UnitsFormatter.formatCompact(2.98))
    }
}
