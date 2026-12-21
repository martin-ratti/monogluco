package com.monogluco.app.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.monogluco.app.MainActivity
import com.monogluco.app.R

object MonoGlucoNotificationHelper {

    const val CHANNEL_ID = "monogluco_reminders"
    const val URGENT_CHANNEL_ID = "monogluco_urgent_reminders"
    const val NOTIFICATION_ID_BASAL = 1001
    const val NOTIFICATION_ID_POST_DOSE = 1002
    const val NOTIFICATION_ID_HYPO_RECHECK = 1003
    const val NOTIFICATION_ID_SPLIT_DOSE = 1004

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val standardChannel = NotificationChannel(
            CHANNEL_ID,
            "Recordatorios de MonoGluco",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Avisos diarios de insulina lenta (basal) y controles post-comida"
        }
        val urgentChannel = NotificationChannel(
            URGENT_CHANNEL_ID,
            "Avisos prioritarios (15 min y 2.ª dosis)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos con sonido y banner para control de hipoglucemia (15 min) y 2.ª mitad por comida grasa (1 h 30 min)"
            enableVibration(true)
        }
        manager.createNotificationChannel(standardChannel)
        manager.createNotificationChannel(urgentChannel)
    }

    fun showReminder(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        urgent: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)

        val channelId = if (urgent) URGENT_CHANNEL_ID else CHANNEL_ID
        val priority = if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_monogluco)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, notificationId))
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun showBasalReminder(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)

        val title = "🐵 ¿Ya te pusiste la lenta hoy?"
        val body = "Todavía no marcaste la insulina basal de hoy en MonoGluco. Tocá para registrarla."

        val markAppliedIntent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_MARK_BASAL_FROM_NOTIFICATION
        }
        val markAppliedPendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_BASAL + 100,
            markAppliedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_monogluco)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, NOTIFICATION_ID_BASAL))
            .addAction(0, "✓ Ya me la puse", markAppliedPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BASAL, notification)
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
