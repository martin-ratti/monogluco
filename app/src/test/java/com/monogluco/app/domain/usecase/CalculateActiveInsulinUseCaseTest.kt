package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.DoseRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateActiveInsulinUseCaseTest {

    private val useCase = CalculateActiveInsulinUseCase()
    private val oneHourMs = 3_600_000L

    @Test
    fun `dose applied 2 hours ago in 4-hour window leaves 50 percent active insulin`() {
        val now = 10_000_000_000L
        val record = DoseRecord(
            id = "1",
            timestampEpochMillis = now - (2 * oneHourMs),
            glucoseMgDl = 220,
            mealSummary = "Solo corrección",
            correctionUnits = 4.0,
            mealUnits = 0.0,
            appliedUnits = 4.0
        )

        val active = useCase(listOf(record), nowEpochMillis = now, durationHours = 4.0)
        assertEquals(2.0, active, 0.01)
    }

    @Test
    fun `dose older than window duration contributes zero active insulin`() {
        val now = 10_000_000_000L
        val record = DoseRecord(
            id = "2",
            timestampEpochMillis = now - (5 * oneHourMs),
            glucoseMgDl = 250,
            mealSummary = "Pastas",
            correctionUnits = 2.0,
            mealUnits = 4.0,
            appliedUnits = 6.0
        )

        val active = useCase(listOf(record), nowEpochMillis = now, durationHours = 4.0)
        assertEquals(0.0, active, 0.01)
    }

    @Test
    fun `multiple recent doses sum their remaining active fractions`() {
        val now = 10_000_000_000L
        val records = listOf(
            // Hace 1 hora de 4 hs -> 75% de 4 U = 3.0 U
            DoseRecord("a", now - oneHourMs, 220, "Almuerzo", 2.0, 2.0, 4.0),
            // Hace 3 horas de 4 hs -> 25% de 4 U = 1.0 U
            DoseRecord("b", now - (3 * oneHourMs), 200, "Desayuno", 1.0, 3.0, 4.0),
            // Hace 6 horas -> 0 U
            DoseRecord("c", now - (6 * oneHourMs), 180, "Ayer", 1.0, 1.0, 2.0)
        )

        val active = useCase(records, nowEpochMillis = now, durationHours = 4.0)
        assertEquals(4.0, active, 0.01)
    }
}
