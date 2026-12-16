package com.monogluco.app.domain.model

data class DoseRecord(
    val id: String,
    val timestampEpochMillis: Long,
    val glucoseMgDl: Int,
    val mealSummary: String,
    val correctionUnits: Double,
    val mealUnits: Double,
    val appliedUnits: Double,
    val hadExerciseAdjustment: Boolean = false,
    val note: String = "",
    val glucoseTrend: GlucoseTrend? = null
)
