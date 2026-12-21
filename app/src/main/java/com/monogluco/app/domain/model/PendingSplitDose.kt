package com.monogluco.app.domain.model

data class PendingSplitDose(
    val triggerAtEpochMillis: Long,
    val remainingUnits: Double,
    val mealSummary: String
)
