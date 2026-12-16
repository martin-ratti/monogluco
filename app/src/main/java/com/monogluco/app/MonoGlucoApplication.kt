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
                val hypoEnd = container.doseHistoryRepository.observeHypoTimerEndMillis().first()
                if (hypoEnd != null && hypoEnd <= System.currentTimeMillis()) {
                    container.doseHistoryRepository.setHypoTimerEndMillis(null)
                }
                MonoGlucoWidgetUpdater.requestUpdate(this@MonoGlucoApplication)
            }
        }
    }
}
