package com.monogluco.app.presentation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.monogluco.app.MainActivity
import com.monogluco.app.MonoGlucoApplication
import com.monogluco.app.R
import com.monogluco.app.di.AppContainer
import com.monogluco.app.domain.usecase.UnitsFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MonoGlucoWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_MARK_BASAL) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            val container = (appContext as? MonoGlucoApplication)?.container ?: AppContainer(appContext)
            CoroutineScope(SupervisorJob() + container.dispatchers.io).launch {
                try {
                    container.doseHistoryRepository.markBasalAppliedToday(System.currentTimeMillis())
                    refreshAllWidgets(appContext, container)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Ignora errores transitorios en background
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val container = (appContext as? MonoGlucoApplication)?.container ?: AppContainer(appContext)
        CoroutineScope(SupervisorJob() + container.dispatchers.io).launch {
            try {
                val views = buildRemoteViews(appContext, container)
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignora errores transitorios en background
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun refreshAllWidgets(context: Context, container: AppContainer) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MonoGlucoWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = buildRemoteViews(context, container)
        ids.forEach { widgetId ->
            manager.updateAppWidget(widgetId, views)
        }
    }

    private suspend fun buildRemoteViews(context: Context, container: AppContainer): RemoteViews {
        val params = container.settingsRepository.observeParameters().first()
        val history = container.doseHistoryRepository.observeHistory().first()
        val lastBasal = container.doseHistoryRepository.observeLastBasalTimestamp().first()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val latest = history.firstOrNull()
        val (lastHeadline, lastDetail) = if (latest == null) {
            "Sin controles registrados aún" to "Tocá para calcular tu dosis"
        } else {
            val status = when {
                latest.glucoseMgDl < params.normalRangeMinMgDl -> "Baja"
                latest.glucoseMgDl <= params.normalRangeMaxMgDl -> "En rango"
                else -> "Alta"
            }
            val dt = Instant.ofEpochMilli(latest.timestampEpochMillis).atZone(zone)
            val dateLabel = when (dt.toLocalDate()) {
                today -> "Hoy ${dt.format(TIME_FORMATTER)}"
                today.minusDays(1) -> "Ayer ${dt.format(TIME_FORMATTER)}"
                else -> dt.format(DATE_TIME_FORMATTER)
            }
            "Último: ${latest.glucoseMgDl} mg/dL · $status" to
                "${UnitsFormatter.format(latest.appliedUnits)} U · $dateLabel"
        }

        val basalDt = lastBasal?.let { Instant.ofEpochMilli(it).atZone(zone) }
        val basalTodayTime = basalDt?.takeIf { it.toLocalDate() == today }?.format(TIME_FORMATTER)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            401,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markBasalIntent = Intent(context, MonoGlucoWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_MARK_BASAL
        }
        val markBasalPendingIntent = PendingIntent.getBroadcast(
            context,
            402,
            markBasalIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return RemoteViews(context.packageName, R.layout.widget_monogluco).apply {
            setTextViewText(R.id.widget_last_control, lastHeadline)
            setTextViewText(R.id.widget_last_detail, lastDetail)
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
            setOnClickPendingIntent(R.id.widget_calc_button, openAppPendingIntent)

            if (basalTodayTime != null) {
                setTextViewText(
                    R.id.widget_basal_pill,
                    "✓ Lenta de hoy aplicada ($basalTodayTime hs)"
                )
                setInt(R.id.widget_basal_pill, "setBackgroundResource", R.drawable.bg_widget_pill_done)
                setTextColor(
                    R.id.widget_basal_pill,
                    ContextCompat.getColor(context, R.color.widget_pill_done_text)
                )
                setOnClickPendingIntent(R.id.widget_basal_pill, openAppPendingIntent)
            } else {
                setTextViewText(
                    R.id.widget_basal_pill,
                    "○ Lenta de hoy pendiente · Tocá para marcar"
                )
                setInt(R.id.widget_basal_pill, "setBackgroundResource", R.drawable.bg_widget_pill_pending)
                setTextColor(
                    R.id.widget_basal_pill,
                    ContextCompat.getColor(context, R.color.widget_pill_pending_text)
                )
                setOnClickPendingIntent(R.id.widget_basal_pill, markBasalPendingIntent)
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_MARK_BASAL = "com.monogluco.app.ACTION_WIDGET_MARK_BASAL"
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")
    }
}

object MonoGlucoWidgetUpdater {
    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, MonoGlucoWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        val intent = Intent(appContext, MonoGlucoWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        appContext.sendBroadcast(intent)
    }
}
