package com.monogluco.app.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.monogluco.app.MonoGlucoApplication
import com.monogluco.app.di.AppContainer
import com.monogluco.app.domain.usecase.UnitsFormatter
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
                    ACTION_MARK_BASAL_FROM_NOTIFICATION,
                    ACTION_MARK_BASAL_FROM_WIDGET -> {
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
                    ACTION_SPLIT_DOSE_REMINDER -> {
                        val pending = container.doseHistoryRepository.observePendingSplitDose().first()
                        val units = pending?.remainingUnits
                            ?: intent.getDoubleExtra(EXTRA_SPLIT_UNITS, 0.0)
                        val meal = pending?.mealSummary
                            ?: intent.getStringExtra(EXTRA_SPLIT_MEAL).orEmpty()
                        val mealPart = if (meal.isNotBlank()) " por $meal" else ""
                        MonoGlucoNotificationHelper.showReminder(
                            context = appContext,
                            notificationId = MonoGlucoNotificationHelper.NOTIFICATION_ID_SPLIT_DOSE,
                            title = "🐵 Hora de tu 2.ª mitad (comida grasa)",
                            body = "Pasó 1 h 30 min. Te toca la 2.ª parte (${UnitsFormatter.format(units)} U$mealPart). Medite antes de aplicarla por las dudas.",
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
        val pendingSplit = container.doseHistoryRepository.observePendingSplitDose().first()
        if (pendingSplit != null && pendingSplit.triggerAtEpochMillis > System.currentTimeMillis()) {
            container.reminderScheduler.scheduleSplitDoseReminder(
                triggerAtEpochMillis = pendingSplit.triggerAtEpochMillis,
                remainingUnits = pendingSplit.remainingUnits,
                mealSummary = pendingSplit.mealSummary
            )
        }
        MonoGlucoWidgetUpdater.requestUpdate(context)
    }

    companion object {
        const val ACTION_BASAL_REMINDER = "com.monogluco.app.ACTION_BASAL_REMINDER"
        const val ACTION_MARK_BASAL_FROM_NOTIFICATION = "com.monogluco.app.ACTION_MARK_BASAL_FROM_NOTIFICATION"
        const val ACTION_MARK_BASAL_FROM_WIDGET = "com.monogluco.app.ACTION_MARK_BASAL_FROM_WIDGET"
        const val ACTION_POST_DOSE_REMINDER = "com.monogluco.app.ACTION_POST_DOSE_REMINDER"
        const val ACTION_HYPO_RECHECK_REMINDER = "com.monogluco.app.ACTION_HYPO_RECHECK_REMINDER"
        const val ACTION_SPLIT_DOSE_REMINDER = "com.monogluco.app.ACTION_SPLIT_DOSE_REMINDER"
        const val EXTRA_SPLIT_UNITS = "extra_split_units"
        const val EXTRA_SPLIT_MEAL = "extra_split_meal"
    }
}
