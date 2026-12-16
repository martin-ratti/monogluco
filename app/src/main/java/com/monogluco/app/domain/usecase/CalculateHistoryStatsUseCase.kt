package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.GlucoseChartPoint
import com.monogluco.app.domain.model.HistoryDayMoment
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.InsulinParameters
import com.monogluco.app.domain.model.MomentPatternStats
import java.time.Instant
import java.time.ZoneId
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sqrt

class CalculateHistoryStatsUseCase {

    fun filterRecords(
        records: List<DoseRecord>,
        period: HistoryPeriodFilter,
        nowEpochMillis: Long
    ): List<DoseRecord> {
        val days = period.days ?: return records
        val cutoffMillis = nowEpochMillis - (days.toLong() * MILLIS_PER_DAY)
        return records.filter { it.timestampEpochMillis >= cutoffMillis }
    }

    operator fun invoke(
        records: List<DoseRecord>,
        params: InsulinParameters,
        period: HistoryPeriodFilter = HistoryPeriodFilter.ALL,
        nowEpochMillis: Long = Long.MAX_VALUE,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): HistoryStats {
        val scoped = if (period.days != null && nowEpochMillis != Long.MAX_VALUE) {
            filterRecords(records, period, nowEpochMillis)
        } else {
            records
        }

        val sortedDesc = scoped.sortedByDescending { it.timestampEpochMillis }
        val total = sortedDesc.size
        if (total == 0) return HistoryStats()

        var lowCount = 0
        var inRangeCount = 0
        var highCount = 0
        var sumGlucose = 0L
        var sumUnits = 0.0

        val byMoment = HistoryDayMoment.entries.associateWith { mutableListOf<DoseRecord>() }

        sortedDesc.forEach { rec ->
            sumGlucose += rec.glucoseMgDl
            sumUnits += rec.appliedUnits
            when {
                rec.glucoseMgDl < params.normalRangeMinMgDl -> lowCount++
                rec.glucoseMgDl <= params.normalRangeMaxMgDl -> inRangeCount++
                else -> highCount++
            }
            val hour = Instant.ofEpochMilli(rec.timestampEpochMillis).atZone(zoneId).hour
            byMoment[HistoryDayMoment.fromHour(hour)]?.add(rec)
        }

        var streak = 0
        for (rec in sortedDesc) {
            if (rec.glucoseMgDl in params.normalRangeMinMgDl..params.normalRangeMaxMgDl) {
                streak++
            } else {
                break
            }
        }

        val meanExact = sumGlucose.toDouble() / total
        val avgGlucose = floor(meanExact + 0.5).toInt()
        val (lowPct, inRangePct, highPct) = distributePercentagesHamilton(lowCount, inRangeCount, highCount, total)

        val (stdDevMgDl, cvPercent) = if (total >= MIN_CONTROLS_FOR_VARIABILITY) {
            val variance = sortedDesc.sumOf { rec ->
                val diff = rec.glucoseMgDl - meanExact
                diff * diff
            } / total
            val sdExact = sqrt(variance)
            val roundedSd = floor(sdExact + 0.5).toInt()
            val roundedCv = if (meanExact > 0.0) floor(((sdExact / meanExact) * 100.0) + 0.5).toInt() else 0
            roundedSd to roundedCv
        } else {
            null to null
        }

        // GMI (Bergenstal et al., 2018): solo se estima con al menos 14 controles en el período
        val estimatedGmi = if (total >= MIN_CONTROLS_FOR_GMI) {
            val rawGmi = 3.31 + (0.02392 * meanExact)
            floor((rawGmi * 10.0) + 0.5) / 10.0
        } else {
            null
        }

        val momentPatterns = HistoryDayMoment.entries.map { moment ->
            val list = byMoment[moment].orEmpty()
            if (list.isEmpty()) {
                MomentPatternStats(moment = moment)
            } else {
                val mAvg = floor((list.sumOf { it.glucoseMgDl }.toDouble() / list.size) + 0.5).toInt()
                val mLow = list.count { it.glucoseMgDl < params.normalRangeMinMgDl }
                val mInRange = list.count { it.glucoseMgDl in params.normalRangeMinMgDl..params.normalRangeMaxMgDl }
                val mHigh = list.size - mLow - mInRange
                val (_, mInRangePct, _) = distributePercentagesHamilton(mLow, mInRange, mHigh, list.size)
                MomentPatternStats(
                    moment = moment,
                    count = list.size,
                    averageGlucoseMgDl = mAvg,
                    inRangePercent = mInRangePct,
                    lowCount = mLow,
                    highCount = mHigh
                )
            }
        }

        val chartPoints = sortedDesc
            .take(MAX_CHART_POINTS)
            .asReversed()
            .map {
                GlucoseChartPoint(
                    timestampEpochMillis = it.timestampEpochMillis,
                    glucoseMgDl = it.glucoseMgDl,
                    appliedUnits = it.appliedUnits,
                    mealSummary = it.mealSummary,
                    glucoseTrend = it.glucoseTrend,
                    hadExerciseAdjustment = it.hadExerciseAdjustment
                )
            }

        return HistoryStats(
            totalControls = total,
            averageGlucoseMgDl = avgGlucose,
            lowCount = lowCount,
            inRangeCount = inRangeCount,
            highCount = highCount,
            lowPercent = lowPct,
            inRangePercent = inRangePct,
            highPercent = highPct,
            totalAppliedUnits = round(sumUnits * 10.0) / 10.0,
            currentInRangeStreak = streak,
            glucoseStdDevMgDl = stdDevMgDl,
            glucoseCvPercent = cvPercent,
            estimatedGmiPercent = estimatedGmi,
            momentPatterns = momentPatterns,
            chartPoints = chartPoints
        )
    }

    private fun distributePercentagesHamilton(
        low: Int,
        inRange: Int,
        high: Int,
        total: Int
    ): Triple<Int, Int, Int> {
        if (total <= 0) return Triple(0, 0, 0)
        val exact = doubleArrayOf(
            (low * 100.0) / total,
            (inRange * 100.0) / total,
            (high * 100.0) / total
        )
        val floored = IntArray(3) { floor(exact[it]).toInt() }
        var remainder = 100 - floored.sum()
        // Desempate determinista priorizando en-rango, luego baja, luego alta
        val priorityOrder = intArrayOf(1, 0, 2)
        val indicesByFrac = priorityOrder.sortedByDescending { idx -> exact[idx] - floored[idx] }
        var pos = 0
        while (remainder > 0) {
            floored[indicesByFrac[pos % 3]]++
            remainder--
            pos++
        }
        return Triple(floored[0], floored[1], floored[2])
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
        private const val MAX_CHART_POINTS = 40
        const val MIN_CONTROLS_FOR_VARIABILITY = 3
        const val MIN_CONTROLS_FOR_GMI = 14
    }
}
