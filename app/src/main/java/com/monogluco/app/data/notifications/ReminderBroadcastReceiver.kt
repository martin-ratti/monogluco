package com.monogluco.app.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.monogluco.app.MonoGlucoApplication
import com.monogluco.app.di.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ReminderBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val container = (appContext as? MonoGlucoApplication)?.container ?: AppContainer(appContext)

        CoroutineScope(SupervisorJob() + container.dispatchers.io).launch {
            try {
                when (action) {
                    ACTION_BASAL_REMINDER -> handleBasalReminder(appContext, container)
                    ACTION_POST_DOSE_REMINDER -> {
                        MonoGlucoNotificationHelper.showReminder(
                            context = appContext,
                            notificationId = MonoGlucoNotificationHelper.NOTIFICATION_ID_POST_DOSE,
                            title = "🐵 Hora de controlarte",
                            body = "Pasaron 2 horas desde tu última aplicación. Cuando puedas, medite para ver cómo quedaste."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleBasalReminder(context: Context, container: AppContainer) {
        val params = container.settingsRepository.observeParameters().first()
        val lastBasalMillis = container.doseHistoryRepository.observeLastBasalTimestamp().first()

        val today = LocalDate.now(ZoneId.systemDefault())
        val alreadyAppliedToday = lastBasalMillis != null &&
            Instant.ofEpochMilli(lastBasalMillis).atZone(ZoneId.systemDefault()).toLocalDate() == today

        if (!alreadyAppliedToday && params.basalReminderEnabled) {
            MonoGlucoNotificationHelper.showReminder(
                context = context,
                notificationId = MonoGlucoNotificationHelper.NOTIFICATION_ID_BASAL,
                title = "🐵 ¿Ya te pusiste la lenta hoy?",
                body = "Todavía no marcaste la insulina basal de hoy en MonoGluco. Tocá para registrarla."
            )
        }

        // Reprogramar para mañana si sigue habilitado
        if (params.basalReminderEnabled) {
            container.reminderScheduler.syncBasalDailyReminder(
                enabled = true,
                hour = params.basalReminderHour,
                minute = params.basalReminderMinute
            )
        }
    }

    companion object {
        const val ACTION_BASAL_REMINDER = "com.monogluco.app.ACTION_BASAL_REMINDER"
        const val ACTION_POST_DOSE_REMINDER = "com.monogluco.app.ACTION_POST_DOSE_REMINDER"
    }
}
