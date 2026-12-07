package com.monogluco.app.domain.model

enum class HistoryPeriodFilter(val label: String, val days: Int?) {
    DAYS_7("7 días", 7),
    DAYS_30("30 días", 30),
    ALL("Todo", null)
}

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
    val currentInRangeStreak: Int = 0
)
