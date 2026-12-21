package com.monogluco.app.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.monogluco.app.domain.repository.ReminderScheduler
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmReminderScheduler(
    private val context: Context
) : ReminderScheduler {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun syncBasalDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_BASAL_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BASAL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            manager.cancel(pendingIntent)
            return
        }

        val now = ZonedDateTime.now(ZoneId.systemDefault())
        var trigger = now
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        // Margen de 2 segundos para evitar doble disparo si una alarma se ejecuta milisegundos antes
        if (!trigger.isAfter(now.plusSeconds(2))) {
            trigger = trigger.plusDays(1)
        }

        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.toInstant().toEpochMilli(),
            pendingIntent
        )
    }

    override fun schedulePostDoseReminder(delayMinutes: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_POST_DOSE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_POST_DOSE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMillis = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1) * 60_000L)
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            pendingIntent
        )
    }

    override fun cancelPostDoseReminder() {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_POST_DOSE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_POST_DOSE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pendingIntent)
    }

    override fun scheduleHypoRecheckReminder(triggerAtEpochMillis: Long) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_HYPO_RECHECK_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_HYPO_RECHECK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = maxOf(triggerAtEpochMillis, System.currentTimeMillis() + 5_000L)
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            safeTrigger,
            pendingIntent
        )
    }

    override fun cancelHypoRecheckReminder() {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_HYPO_RECHECK_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_HYPO_RECHECK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pendingIntent)
    }

    override fun scheduleSplitDoseReminder(
        triggerAtEpochMillis: Long,
        remainingUnits: Double,
        mealSummary: String
    ) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_SPLIT_DOSE_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_SPLIT_UNITS, remainingUnits)
            putExtra(ReminderBroadcastReceiver.EXTRA_SPLIT_MEAL, mealSummary)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SPLIT_DOSE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = maxOf(triggerAtEpochMillis, System.currentTimeMillis() + 5_000L)
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            safeTrigger,
            pendingIntent
        )
    }

    override fun cancelSplitDoseReminder() {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_SPLIT_DOSE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SPLIT_DOSE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pendingIntent)
    }

    private companion object {
        const val REQUEST_CODE_BASAL = 301
        const val REQUEST_CODE_POST_DOSE = 302
        const val REQUEST_CODE_HYPO_RECHECK = 303
        const val REQUEST_CODE_SPLIT_DOSE = 304
    }
}
