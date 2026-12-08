package com.snoozecontrol.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object SnoozeControlWidgetUpdater {
    private const val AUTO_REFRESH_WORK_NAME = "snooze_control_widget_auto_refresh"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun updateAll(context: Context) {
        try {
            val appContext = context.applicationContext
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(SnoozeControlWidget::class.java)
            if (glanceIds.isEmpty()) return

            val widget = SnoozeControlWidget()
            for (glanceId in glanceIds) {
                updateAppWidgetState(appContext, glanceId) { prefs ->
                    val nextRevision = (prefs[SnoozeControlWidget.KEY_REVISION] ?: 0) + 1
                    prefs[SnoozeControlWidget.KEY_REVISION] = nextRevision
                }
                widget.update(appContext, glanceId)
            }
        } catch (t: Throwable) {
            Log.e("SnoozeControlWidget", "Failed to update home screen widgets", t)
        }
    }

    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            updateAll(appContext)
        }
    }

    fun scheduleAutoRefresh(context: Context) {
        try {
            val request = PeriodicWorkRequestBuilder<WidgetAutoRefreshWorker>(
                15,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                AUTO_REFRESH_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (t: Throwable) {
            Log.e("SnoozeControlWidget", "Failed to schedule auto-refresh worker", t)
        }
    }
}

class WidgetAutoRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        SnoozeControlWidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}
