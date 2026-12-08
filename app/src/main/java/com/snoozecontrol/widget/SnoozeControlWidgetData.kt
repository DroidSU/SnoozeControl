package com.snoozecontrol.widget

import android.content.Context
import com.snoozecontrol.data.AlarmDatabase
import com.snoozecontrol.data.TaskRepository
import com.snoozecontrol.util.AppSettings
import com.snoozecontrol.util.TemperatureUnit
import com.snoozecontrol.util.WeatherInfo
import com.snoozecontrol.util.WeatherRepository
import com.snoozecontrol.util.WidgetFontStyle
import java.time.LocalDate

data class SnoozeControlWidgetState(
    val pendingTaskCount: Int = 0,
    val weatherInfo: WeatherInfo? = null,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val widgetFontStyle: WidgetFontStyle = WidgetFontStyle.MODERN
)

object SnoozeControlWidgetDataLoader {

    suspend fun load(context: Context): SnoozeControlWidgetState {
        val appContext = context.applicationContext
        val db = AlarmDatabase.getDatabase(appContext)

        val taskRepository = TaskRepository(db, db.taskDao())
        val todaySnapshot = taskRepository.getTasksForAlarmOnDate(
            alarmId = -1,
            date = LocalDate.now()
        )
        val pendingCount = todaySnapshot.tasks.count { !it.isCompleted }

        val weather = runCatching {
            WeatherRepository.fetchCurrentWeather(appContext, forceRefresh = false)
        }.getOrNull()

        val settings = AppSettings.getState(appContext)

        return SnoozeControlWidgetState(
            pendingTaskCount = pendingCount,
            weatherInfo = weather,
            temperatureUnit = settings.temperatureUnit,
            widgetFontStyle = settings.widgetFontStyle
        )
    }
}
