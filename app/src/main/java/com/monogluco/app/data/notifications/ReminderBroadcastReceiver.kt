package com.monogluco.app.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.monogluco.app.MonoGlucoApplication
import com.monogluco.app.di.AppContainer
import com.monogluco.app.presentation.widget.MonoGlucoWidgetUpdater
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
                    ACTION_MARK_BASAL_FROM_NOTIFICATION -> {
                        container.doseHistoryRepository.markBasalAppliedToday(System.currentTimeMillis())
                        MonoGlucoNotificationHelper.cancelNotification(
                            appContext,
                            MonoGlucoNotificationHelper.NOTIFICATION_ID_BASAL
                        )
                        MonoGlucoWidgetUpdater.requestUpdate(appContext)
                    }
                    ACTION_POST_DOSE_REMINDER -> {
                        MonoGlucoNotificationHelper.showReminder(
                            context = appContext,
                            notificationId = MonoGlucoNotificationHelper.NOTIFICATION_ID_POST_DOSE,
                            title = "🐵 Hora de controlarte",
                            body = "Pasaron 2 horas desde tu última aplicación. Cuando puedas, medite para ver cómo quedaste."
                        )
                    }
                    ACTION_HYPO_RECHECK_REMINDER -> {
                        container.doseHistoryRepository.setHypoTimerEndMillis(null)
                        MonoGlucoNotificationHelper.showReminder(
                            context = appContext,
                            notificationId = MonoGlucoNotificationHelper.NOTIFICATION_ID_HYPO_RECHECK,
                            title = "🐵 Pasaron 15 minutos — Volvé a medirte",
                            body = "Chequeá si tu glucemia ya subió de tu mínimo normal. Si sigue baja, repetí otros 15 g de azúcar rápida.",
                            urgent = true
                        )
                    }
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        resyncRemindersAfterSystemEvent(appContext, container)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Evita crashear el proceso en background si ocurre un fallo transitorio de I/O o permisos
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
            MonoGlucoNotificationHelper.showBasalReminder(context)
        }

        // Reprogramar para mañana si sigue habilitado
        if (params.basalReminderEnabled) {
            container.reminderScheduler.syncBasalDailyReminder(
                enabled = true,
                hour = params.basalReminderHour,
                minute = params.basalReminderMinute
            )
        }
        MonoGlucoWidgetUpdater.requestUpdate(context)
    }

    private suspend fun resyncRemindersAfterSystemEvent(context: Context, container: AppContainer) {
        val params = container.settingsRepository.observeParameters().first()
        container.reminderScheduler.syncBasalDailyReminder(
            enabled = params.basalReminderEnabled,
            hour = params.basalReminderHour,
            minute = params.basalReminderMinute
        )
        val hypoEndMillis = container.doseHistoryRepository.observeHypoTimerEndMillis().first()
        if (hypoEndMillis != null && hypoEndMillis > System.currentTimeMillis()) {
            container.reminderScheduler.scheduleHypoRecheckReminder(hypoEndMillis)
        }
        MonoGlucoWidgetUpdater.requestUpdate(context)
    }

    companion object {
        const val ACTION_BASAL_REMINDER = "com.monogluco.app.ACTION_BASAL_REMINDER"
        const val ACTION_MARK_BASAL_FROM_NOTIFICATION = "com.monogluco.app.ACTION_MARK_BASAL_FROM_NOTIFICATION"
        const val ACTION_POST_DOSE_REMINDER = "com.monogluco.app.ACTION_POST_DOSE_REMINDER"
        const val ACTION_HYPO_RECHECK_REMINDER = "com.monogluco.app.ACTION_HYPO_RECHECK_REMINDER"
    }
}
