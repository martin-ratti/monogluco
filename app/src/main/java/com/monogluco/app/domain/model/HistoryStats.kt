package com.monogluco.app.domain.model

enum class HistoryPeriodFilter(val label: String, val days: Int?) {
    DAYS_7("7 días", 7),
    DAYS_14("14 días", 14),
    DAYS_30("30 días", 30),
    ALL("Todo", null)
}

enum class HistoryDayMoment(val label: String, val hoursLabel: String) {
    EARLY_MORNING("Madrugada", "00:00–05:59"),
    MORNING("Mañana", "06:00–11:59"),
    AFTERNOON("Tarde", "12:00–18:59"),
    NIGHT("Noche", "19:00–23:59");

    companion object {
        fun fromHour(hour: Int): HistoryDayMoment = when (hour) {
            in 0..5 -> EARLY_MORNING
            in 6..11 -> MORNING
            in 12..18 -> AFTERNOON
            else -> NIGHT
        }
    }
}

data class MomentPatternStats(
    val moment: HistoryDayMoment,
    val count: Int = 0,
    val averageGlucoseMgDl: Int = 0,
    val inRangePercent: Int = 0,
    val lowCount: Int = 0,
    val highCount: Int = 0
)

data class GlucoseChartPoint(
    val timestampEpochMillis: Long,
    val glucoseMgDl: Int,
    val appliedUnits: Double = 0.0,
    val mealSummary: String = "",
    val glucoseTrend: GlucoseTrend? = null,
    val hadExerciseAdjustment: Boolean = false
)

data class HistoryStats(
    val totalControls: Int = 0,
    val averageGlucoseMgDl: Int = 0,
    val lowCount: Int = 0,
    val inRangeCount: Int = 0,
    val highCount: Int = 0,
    val lowPercent: Int = 0,
    val inRangePercent: Int = 0,
    val highPercent: Int = 0,
    val totalAppliedUnits: Double = 0.0,
    val currentInRangeStreak: Int = 0,
    val glucoseStdDevMgDl: Int? = null,
    val glucoseCvPercent: Int? = null,
    val estimatedGmiPercent: Double? = null,
    val momentPatterns: List<MomentPatternStats> = emptyList(),
    val chartPoints: List<GlucoseChartPoint> = emptyList()
)
