package com.monogluco.app.domain.repository

interface ReminderScheduler {
    fun syncBasalDailyReminder(enabled: Boolean, hour: Int, minute: Int)
    fun schedulePostDoseReminder(delayMinutes: Int = 120)
    fun cancelPostDoseReminder()
    fun scheduleHypoRecheckReminder(triggerAtEpochMillis: Long)
    fun cancelHypoRecheckReminder()
    fun scheduleSplitDoseReminder(triggerAtEpochMillis: Long, remainingUnits: Double, mealSummary: String)
    fun cancelSplitDoseReminder()
}
