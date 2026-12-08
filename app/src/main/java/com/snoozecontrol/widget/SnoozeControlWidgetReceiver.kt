package com.snoozecontrol.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class SnoozeControlWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SnoozeControlWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        SnoozeControlWidgetUpdater.scheduleAutoRefresh(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        SnoozeControlWidgetUpdater.scheduleAutoRefresh(context)
    }
}
