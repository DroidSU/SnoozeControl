package com.snoozecontrol.util

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class AppThemeMode(val storageValue: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromStorage(value: String?): AppThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

enum class TemperatureUnit(val storageValue: String, val symbol: String, val label: String) {
    CELSIUS("c", "°C", "Celsius (°C)"),
    FAHRENHEIT("f", "°F", "Fahrenheit (°F)");

    companion object {
        fun fromStorage(value: String?): TemperatureUnit =
            entries.firstOrNull { it.storageValue == value } ?: CELSIUS
    }
}

enum class WidgetFontStyle(val storageValue: String, val label: String) {
    MODERN("modern", "Modern"),
    MINIMAL("minimal", "Minimal"),
    CLASSIC("classic", "Classic"),
    CONDENSED("condensed", "Condensed"),
    MONO("mono", "Mono");

    companion object {
        fun fromStorage(value: String?): WidgetFontStyle =
            entries.firstOrNull { it.storageValue == value } ?: MODERN
    }
}

data class AppSettingsState(
    val userName: String = "Sujoy",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val widgetFontStyle: WidgetFontStyle = WidgetFontStyle.MODERN,
    val defaultSnoozeDurationMinutes: Int = 5,
    val alarmVibrationEnabled: Boolean = true,
    val alarmCrescendoEnabled: Boolean = true,
    val morningVoiceBriefingEnabled: Boolean = true
)

object AppSettings {

    private const val PREFS_NAME = "user_prefs"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_TEMP_UNIT = "temperature_unit"
    private const val KEY_WIDGET_FONT_STYLE = "widget_font_style"
    private const val KEY_DEFAULT_SNOOZE = "default_snooze_minutes"
    private const val KEY_ALARM_VIBRATION = "alarm_vibration_enabled"
    private const val KEY_ALARM_CRESCENDO = "alarm_crescendo_enabled"
    private const val KEY_MORNING_VOICE_BRIEFING = "morning_voice_briefing_enabled"

    private val _state = MutableStateFlow(AppSettingsState())

    @Volatile
    private var initialized = false

    fun observe(context: Context): StateFlow<AppSettingsState> {
        ensureLoaded(context)
        return _state.asStateFlow()
    }

    fun getState(context: Context): AppSettingsState {
        ensureLoaded(context)
        return _state.value
    }

    private fun ensureLoaded(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs =
                context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _state.value = AppSettingsState(
                userName = prefs.getString(KEY_USER_NAME, "Sujoy").orEmpty().ifBlank { "Sujoy" },
                themeMode = AppThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, null)),
                temperatureUnit = TemperatureUnit.fromStorage(prefs.getString(KEY_TEMP_UNIT, null)),
                widgetFontStyle = WidgetFontStyle.fromStorage(
                    prefs.getString(
                        KEY_WIDGET_FONT_STYLE,
                        null
                    )
                ),
                defaultSnoozeDurationMinutes = prefs.getInt(KEY_DEFAULT_SNOOZE, 5)
                    .takeIf { it in listOf(5, 10, 15) } ?: 5,
                alarmVibrationEnabled = prefs.getBoolean(KEY_ALARM_VIBRATION, true),
                alarmCrescendoEnabled = prefs.getBoolean(KEY_ALARM_CRESCENDO, true),
                morningVoiceBriefingEnabled = prefs.getBoolean(KEY_MORNING_VOICE_BRIEFING, true)
            )
            initialized = true
        }
    }

    fun setUserName(context: Context, name: String) {
        ensureLoaded(context)
        val sanitized = name.trim().ifBlank { "Sujoy" }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_USER_NAME, sanitized)
        }
        _state.value = _state.value.copy(userName = sanitized)
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_THEME_MODE, mode.storageValue)
        }
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setTemperatureUnit(context: Context, unit: TemperatureUnit) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_TEMP_UNIT, unit.storageValue)
        }
        _state.value = _state.value.copy(temperatureUnit = unit)
    }

    fun setWidgetFontStyle(context: Context, style: WidgetFontStyle) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_WIDGET_FONT_STYLE, style.storageValue)
        }
        _state.value = _state.value.copy(widgetFontStyle = style)
    }

    fun setDefaultSnoozeDuration(context: Context, minutes: Int) {
        ensureLoaded(context)
        val valid = if (minutes in listOf(5, 10, 15)) minutes else 5
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_DEFAULT_SNOOZE, valid)
        }
        _state.value = _state.value.copy(defaultSnoozeDurationMinutes = valid)
    }

    fun setAlarmVibrationEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ALARM_VIBRATION, enabled)
        }
        _state.value = _state.value.copy(alarmVibrationEnabled = enabled)
    }

    fun setAlarmCrescendoEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ALARM_CRESCENDO, enabled)
        }
        _state.value = _state.value.copy(alarmCrescendoEnabled = enabled)
    }

    fun setMorningVoiceBriefingEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_MORNING_VOICE_BRIEFING, enabled)
        }
        _state.value = _state.value.copy(morningVoiceBriefingEnabled = enabled)
    }

    fun formatTemperature(
        tempCelsius: Int,
        unit: TemperatureUnit
    ): String {
        val converted = convertCelsius(tempCelsius, unit)
        return "$converted${unit.symbol}"
    }

    fun convertCelsius(
        tempCelsius: Int,
        unit: TemperatureUnit
    ): Int {
        return when (unit) {
            TemperatureUnit.CELSIUS -> tempCelsius
            TemperatureUnit.FAHRENHEIT -> (tempCelsius * 9.0 / 5.0 + 32.0).roundToInt()
        }
    }
}
