package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.DoseRecord
import com.monogluco.app.domain.model.HistoryPeriodFilter
import com.monogluco.app.domain.model.HistoryStats
import com.monogluco.app.domain.model.InsulinParameters
import kotlin.math.round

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
        nowEpochMillis: Long = Long.MAX_VALUE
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

        sortedDesc.forEach { rec ->
            sumGlucose += rec.glucoseMgDl
            sumUnits += rec.appliedUnits
            when {
                rec.glucoseMgDl < params.normalRangeMinMgDl -> lowCount++
                rec.glucoseMgDl <= params.normalRangeMaxMgDl -> inRangeCount++
                else -> highCount++
            }
        }

        var streak = 0
        for (rec in sortedDesc) {
            if (rec.glucoseMgDl in params.normalRangeMinMgDl..params.normalRangeMaxMgDl) {
                streak++
            } else {
                break
            }
        }

        val avgGlucose = round(sumGlucose.toDouble() / total).toInt()
        val lowPct = round((lowCount * 100.0) / total).toInt()
        val inRangePct = round((inRangeCount * 100.0) / total).toInt()
        val highPct = (100 - lowPct - inRangePct).coerceAtLeast(0)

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
            currentInRangeStreak = streak
        )
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
