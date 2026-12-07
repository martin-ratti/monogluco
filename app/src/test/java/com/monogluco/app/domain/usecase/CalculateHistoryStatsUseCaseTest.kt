package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.InsulinParameters
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateHistoryStatsUseCaseTest {

    private val useCase = CalculateHistoryStatsUseCase()
    private val oneDayMs = 86_400_000L
    private val params = InsulinParameters(normalRangeMinMgDl = 80, normalRangeMaxMgDl = 150)

    @Test
    fun `calculates in-range percentages, average glucose, and current streak`() {
        val now = 100_000_000_000L
        val records = listOf(
            DoseRecord("1", now - 1000, 110, "En rango 1", 0.0, 2.0, 2.0),
            DoseRecord("2", now - 2000, 140, "En rango 2", 0.0, 3.0, 3.0),
            DoseRecord("3", now - 3000, 210, "Alta", 2.0, 2.0, 4.0),
            DoseRecord("4", now - 4000, 68, "Baja", 0.0, 0.0, 0.0)
        )

        val stats = useCase(records, params, HistoryPeriodFilter.ALL, now)

        assertEquals(4, stats.totalControls)
        assertEquals(132, stats.averageGlucoseMgDl)
        assertEquals(2, stats.inRangeCount)
        assertEquals(1, stats.lowCount)
        assertEquals(1, stats.highCount)
        assertEquals(50, stats.inRangePercent)
        assertEquals(25, stats.lowPercent)
        assertEquals(25, stats.highPercent)
        assertEquals(9.0, stats.totalAppliedUnits, 0.01)
        assertEquals(2, stats.currentInRangeStreak)
    }

    @Test
    fun `filters records outside 7-day period window`() {
        val now = 100_000_000_000L
        val records = listOf(
            DoseRecord("recent", now - (2 * oneDayMs), 120, "Reciente", 0.0, 2.0, 2.0),
            DoseRecord("old", now - (12 * oneDayMs), 250, "Viejo", 3.0, 0.0, 3.0)
        )

        val filtered = useCase.filterRecords(records, HistoryPeriodFilter.DAYS_7, now)
        val stats = useCase(records, params, HistoryPeriodFilter.DAYS_7, now)

        assertEquals(1, filtered.size)
        assertEquals(1, stats.totalControls)
        assertEquals(100, stats.inRangePercent)
    }
}
