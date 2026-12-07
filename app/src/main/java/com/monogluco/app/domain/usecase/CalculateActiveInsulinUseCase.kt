package com.monogluco.app.domain.usecase

import com.monogluco.app.domain.model.DoseRecord
import kotlin.math.round

class CalculateActiveInsulinUseCase {

    operator fun invoke(
        recentRecords: List<DoseRecord>,
        nowEpochMillis: Long,
        durationHours: Double
    ): Double {
        if (durationHours <= 0.0 || recentRecords.isEmpty()) return 0.0

        val durationMillis = durationHours * MILLIS_PER_HOUR
        val totalRemaining = recentRecords.sumOf { record ->
            if (record.appliedUnits <= 0.0) {
                0.0
            } else {
                val elapsedMillis = nowEpochMillis - record.timestampEpochMillis
                if (elapsedMillis in 0L until durationMillis.toLong()) {
                    val remainingFraction = 1.0 - (elapsedMillis.toDouble() / durationMillis)
                    (record.appliedUnits * remainingFraction).coerceAtLeast(0.0)
                } else {
                    0.0
                }
            }
        }
        return round(totalRemaining * 100.0) / 100.0
    }

    private companion object {
        const val MILLIS_PER_HOUR = 3_600_000.0
    }
}
