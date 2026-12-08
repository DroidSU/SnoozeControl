package com.snoozecontrol.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.snoozecontrol.R

sealed interface PinWidgetResult {
    data object Requested : PinWidgetResult
    data object Unsupported : PinWidgetResult
    data class Failed(val reason: String) : PinWidgetResult
}

object WidgetPinHelper {

    /**
     * Checks whether the device (API 26+) and current default launcher support
     * pinning a widget directly from inside the app.
     */
    fun isPinWidgetSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return false
        return appWidgetManager.isRequestPinAppWidgetSupported
    }

    /**
     * Returns how many instances of the Snooze Control widget are currently active
     * on the user's home screen.
     */
    fun getActiveWidgetCount(context: Context): Int {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return 0
        val provider = ComponentName(context, SnoozeControlWidgetReceiver::class.java)
        return appWidgetManager.getAppWidgetIds(provider).size
    }

    /**
     * Requests the Android launcher to add (pin) the Snooze Control home screen widget
     * onto the user's home page.
     */
    fun requestAddWidgetToHomeScreen(context: Context): PinWidgetResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return PinWidgetResult.Unsupported
        }

        val appWidgetManager = AppWidgetManager.getInstance(context)
            ?: return PinWidgetResult.Unsupported

        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            return PinWidgetResult.Unsupported
        }

        return try {
            val provider = ComponentName(context, SnoozeControlWidgetReceiver::class.java)
            val pinnedCallbackIntent = Intent(context, WidgetPinnedReceiver::class.java).apply {
                action = WidgetPinnedReceiver.ACTION_WIDGET_PINNED
            }
            val successCallback = PendingIntent.getBroadcast(
                context,
                PIN_WIDGET_REQUEST_CODE,
                pinnedCallbackIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val accepted = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
            if (accepted) {
                PinWidgetResult.Requested
            } else {
                PinWidgetResult.Unsupported
            }
        } catch (t: Throwable) {
            Log.e("WidgetPinHelper", "Failed to request pinning widget", t)
            PinWidgetResult.Failed(t.message ?: "Unable to pin widget")
        }
    }

    private const val PIN_WIDGET_REQUEST_CODE = 8042
}

class WidgetPinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_WIDGET_PINNED) {
            Toast.makeText(
                context,
                context.getString(R.string.widget_pin_success),
                Toast.LENGTH_SHORT
            ).show()
            SnoozeControlWidgetUpdater.refreshAsync(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_PINNED = "com.snoozecontrol.ACTION_WIDGET_PINNED"
    }
}
