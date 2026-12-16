package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseTrend
import com.monogluco.app.domain.model.HistoryDayMoment
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.InsulinParameters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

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

    @Test
    fun `computes day moment patterns, chronological chart points and Hamilton 100 percent sum`() {
        fun utcMillis(hour: Int): Long = ZonedDateTime.of(2026, 12, 15, hour, 30, 0, 0, ZoneOffset.UTC)
            .toInstant().toEpochMilli()

        val records = listOf(
            DoseRecord("m1", utcMillis(9), 110, "Desayuno", 0.0, 2.0, 2.0),
            DoseRecord("a1", utcMillis(14), 65, "Baja tarde", 0.0, 0.0, 0.0),
            DoseRecord("n1", utcMillis(22), 210, "Cena", 2.0, 3.0, 5.0)
        )

        val stats = useCase(records, params, HistoryPeriodFilter.ALL, zoneId = ZoneOffset.UTC)

        // 1 baja, 1 en rango, 1 alta -> suma exacta 100% priorizando en rango sin sesgo a altas
        assertEquals(100, stats.lowPercent + stats.inRangePercent + stats.highPercent)
        assertEquals(34, stats.inRangePercent)
        assertEquals(33, stats.lowPercent)
        assertEquals(33, stats.highPercent)

        // Puntos de gráfico ordenados cronológicamente (09:30 -> 14:30 -> 22:30)
        assertEquals(listOf(110, 65, 210), stats.chartPoints.map { it.glucoseMgDl })

        // Patrones por momento del día
        val morning = stats.momentPatterns.first { it.moment == HistoryDayMoment.MORNING }
        val night = stats.momentPatterns.first { it.moment == HistoryDayMoment.NIGHT }
        val early = stats.momentPatterns.first { it.moment == HistoryDayMoment.EARLY_MORNING }
        assertEquals(1, morning.count)
        assertEquals(110, morning.averageGlucoseMgDl)
        assertEquals(100, morning.inRangePercent)
        assertEquals(1, night.count)
        assertEquals(210, night.averageGlucoseMgDl)
        assertEquals(0, early.count)
    }

    @Test
    fun `computes SD and CV from 3 controls, GMI from 14 controls, and enriches chart points`() {
        val now = 100_000_000_000L

        // Solo 2 controles: SD, CV y GMI siguen en null
        val twoRecords = listOf(
            DoseRecord("1", now - 1000, 100, "Desayuno", 0.0, 2.0, 2.0, glucoseTrend = GlucoseTrend.STABLE),
            DoseRecord("2", now - 2000, 150, "Almuerzo", 1.0, 2.0, 3.0, hadExerciseAdjustment = true)
        )
        val twoStats = useCase(twoRecords, params, HistoryPeriodFilter.ALL, now)
        assertNull(twoStats.glucoseStdDevMgDl)
        assertNull(twoStats.glucoseCvPercent)
        assertNull(twoStats.estimatedGmiPercent)
        assertEquals(3.0, twoStats.chartPoints[0].appliedUnits, 0.01)
        assertEquals("Almuerzo", twoStats.chartPoints[0].mealSummary)
        assertTrue(twoStats.chartPoints[0].hadExerciseAdjustment)
        assertEquals(GlucoseTrend.STABLE, twoStats.chartPoints[1].glucoseTrend)

        // 3 controles con media 120 y valores 90, 120, 150 -> varianza = 600, SD ≈ 24.49 -> 24, CV ≈ 20%
        val threeRecords = twoRecords + DoseRecord("3", now - 3000, 110, "Merienda", 0.0, 1.0, 1.0)
        val threeUniform = listOf(
            DoseRecord("u1", now - 1000, 90, "C1", 0.0, 1.0, 1.0),
            DoseRecord("u2", now - 2000, 120, "C2", 0.0, 2.0, 2.0),
            DoseRecord("u3", now - 3000, 150, "C3", 1.0, 2.0, 3.0)
        )
        val threeStats = useCase(threeUniform, params, HistoryPeriodFilter.ALL, now)
        assertEquals(24, threeStats.glucoseStdDevMgDl)
        assertEquals(20, threeStats.glucoseCvPercent)
        assertNull(threeStats.estimatedGmiPercent)
        assertEquals(3, useCase(threeRecords, params, HistoryPeriodFilter.ALL, now).totalControls)

        // 14 controles en 140 mg/dL -> GMI = 3.31 + 0.02392 * 140 = 6.6588 -> 6.7%
        val fourteenRecords = (1..14).map { idx ->
            DoseRecord("g$idx", now - idx * 3_600_000L, 140, "Control $idx", 0.0, 2.0, 2.0)
        }
        val gmiStats = useCase(fourteenRecords, params, HistoryPeriodFilter.DAYS_14, now)
        assertEquals(6.7, gmiStats.estimatedGmiPercent ?: 0.0, 0.01)
        assertEquals(0, gmiStats.glucoseCvPercent)
    }

    @Test
    fun `filters records accurately with 14-day period window`() {
        val now = 100_000_000_000L
        val records = listOf(
            DoseRecord("d3", now - (3 * oneDayMs), 115, "Día 3", 0.0, 2.0, 2.0),
            DoseRecord("d10", now - (10 * oneDayMs), 165, "Día 10", 1.0, 2.0, 3.0),
            DoseRecord("d20", now - (20 * oneDayMs), 220, "Día 20", 2.0, 2.0, 4.0)
        )

        val stats14 = useCase(records, params, HistoryPeriodFilter.DAYS_14, now)
        assertEquals(2, stats14.totalControls)
        assertEquals(140, stats14.averageGlucoseMgDl)
    }
}
