package com.monogluco.app

import android.app.Application
import com.monogluco.app.di.AppContainer
import com.monogluco.app.presentation.widget.MonoGlucoWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MonoGlucoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CoroutineScope(SupervisorJob() + container.dispatchers.io).launch {
            runCatching {
                val params = container.settingsRepository.observeParameters().first()
                if (params.basalReminderEnabled) {
                    container.reminderScheduler.syncBasalDailyReminder(
                        enabled = true,
                        hour = params.basalReminderHour,
                        minute = params.basalReminderMinute
                    )
                }
                val now = System.currentTimeMillis()
                val hypoEnd = container.doseHistoryRepository.observeHypoTimerEndMillis().first()
                when {
                    hypoEnd != null && hypoEnd <= now ->
                        container.doseHistoryRepository.setHypoTimerEndMillis(null)
                    hypoEnd != null ->
                        container.reminderScheduler.scheduleHypoRecheckReminder(hypoEnd)
                }
                val pendingSplit = container.doseHistoryRepository.observePendingSplitDose().first()
                when {
                    pendingSplit != null && (now - pendingSplit.triggerAtEpochMillis) > SPLIT_DOSE_STALE_WINDOW_MILLIS ->
                        container.doseHistoryRepository.setPendingSplitDose(null)
                    pendingSplit != null && pendingSplit.triggerAtEpochMillis > now ->
                        container.reminderScheduler.scheduleSplitDoseReminder(
                            triggerAtEpochMillis = pendingSplit.triggerAtEpochMillis,
                            remainingUnits = pendingSplit.remainingUnits,
                            mealSummary = pendingSplit.mealSummary
                        )
                }
                MonoGlucoWidgetUpdater.requestUpdate(this@MonoGlucoApplication)
                container.appUpdateRepository.cleanupCachedApks()
            }
        }
    }

    private companion object {
        const val SPLIT_DOSE_STALE_WINDOW_MILLIS = 6 * 60 * 60_000L
    }
}
