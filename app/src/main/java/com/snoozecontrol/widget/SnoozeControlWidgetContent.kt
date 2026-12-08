package com.snoozecontrol.widget

import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.snoozecontrol.MainActivity
import com.snoozecontrol.R
import com.snoozecontrol.util.AppSettings
import com.snoozecontrol.util.TemperatureUnit
import com.snoozecontrol.util.WeatherInfo
import com.snoozecontrol.util.WidgetFontStyle

const val EXTRA_WIDGET_START_TAB = "EXTRA_START_TAB"
const val TAB_ALARMS = "alarm_list"
const val TAB_TASKS = "tasks"

private val TaskPillScrimColor =
    Color(0x38080C14) // Subtle ~22% translucent tint for the pending tasks pill
private val CrispWhite = Color(0xFFFFFFFF)
private val SoftIceWhite = Color(0xFFE2E8F0)
private val MintAccent = Color(0xFF34D399)

@Composable
fun SnoozeControlWidgetContent(
    state: SnoozeControlWidgetState,
    isPreview: Boolean = false
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isCompactWidth = size.width < 200.dp
    val isCompactHeight = size.height < 80.dp
    val fontStyle = state.widgetFontStyle
    val glanceFamily = fontStyle.toGlanceFontFamily()
    val primaryWeight = fontStyle.toPrimaryFontWeight()
    val secondaryWeight = fontStyle.toSecondaryFontWeight()

    val openAppAction = openAppAction(context)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(openAppAction)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Top Row: Live Clock & Date on Left + Transparent Weather on Right
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = GlanceModifier.defaultWeight()) {
                    if (isPreview) {
                        Column {
                            Text(
                                text = "5:38 PM",
                                style = TextStyle(
                                    color = ColorProvider(CrispWhite),
                                    fontSize = if (isCompactHeight) 26.sp else 35.sp,
                                    fontFamily = glanceFamily,
                                    fontWeight = primaryWeight
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "Tue, Dec 8",
                                style = TextStyle(
                                    color = ColorProvider(SoftIceWhite),
                                    fontSize = if (isCompactHeight) 11.sp else 13.sp,
                                    fontFamily = glanceFamily,
                                    fontWeight = secondaryWeight
                                ),
                                maxLines = 1
                            )
                        }
                    } else {
                        val clockLayout = fontStyle.toClockLayoutRes()
                        val remoteViews = RemoteViews(context.packageName, clockLayout).apply {
                            val timeSp = when {
                                isCompactHeight -> 26f
                                fontStyle == WidgetFontStyle.MONO -> 32f
                                else -> 35f
                            }
                            val dateSp = when {
                                isCompactHeight -> 11f
                                fontStyle == WidgetFontStyle.MONO -> 12f
                                else -> 13f
                            }
                            setTextViewTextSize(
                                R.id.widget_clock_time,
                                TypedValue.COMPLEX_UNIT_SP,
                                timeSp
                            )
                            setTextViewTextSize(
                                R.id.widget_clock_date,
                                TypedValue.COMPLEX_UNIT_SP,
                                dateSp
                            )
                        }
                        AndroidRemoteViews(remoteViews)
                    }
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                WeatherBadge(
                    weatherInfo = state.weatherInfo,
                    temperatureUnit = state.temperatureUnit,
                    fontStyle = fontStyle,
                    isCompactWidth = isCompactWidth,
                    isCompactHeight = isCompactHeight
                )
            }

            // Show only the pending task count section when pending tasks exist for today
            if (state.pendingTaskCount > 0) {
                Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 4.dp else 7.dp))

                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(if (isCompactHeight) 13.dp else 16.dp)
                        .background(TaskPillScrimColor)
                        .padding(
                            horizontal = 11.dp,
                            vertical = if (isCompactHeight) 5.dp else 7.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_tasks),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(ColorProvider(MintAccent)),
                        modifier = GlanceModifier.size(if (isCompactHeight) 14.dp else 16.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(7.dp))
                    val taskLabel = if (state.pendingTaskCount == 1) {
                        "1 pending task today"
                    } else {
                        "${state.pendingTaskCount} pending tasks today"
                    }
                    Text(
                        text = taskLabel,
                        style = TextStyle(
                            color = ColorProvider(CrispWhite),
                            fontSize = if (isCompactHeight) 12.sp else 13.sp,
                            fontFamily = glanceFamily,
                            fontWeight = secondaryWeight
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherBadge(
    weatherInfo: WeatherInfo?,
    temperatureUnit: TemperatureUnit,
    fontStyle: WidgetFontStyle,
    isCompactWidth: Boolean,
    isCompactHeight: Boolean
) {
    val hasValidWeather = weatherInfo != null && weatherInfo.isSuccess
    val condition = weatherInfo?.conditionText ?: "Weather"
    val iconRes = if (hasValidWeather) {
        resolveWeatherIconRes(condition)
    } else {
        R.drawable.ic_weather_partly_cloudy
    }
    val glanceFamily = fontStyle.toGlanceFontFamily()

    Row(
        modifier = GlanceModifier.padding(
            horizontal = 2.dp,
            vertical = 2.dp
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = condition,
            modifier = GlanceModifier.size(if (isCompactHeight) 24.dp else 30.dp)
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (hasValidWeather) {
                    AppSettings.formatTemperature(weatherInfo.temperatureCelsius, temperatureUnit)
                } else {
                    "--${temperatureUnit.symbol}"
                },
                style = TextStyle(
                    color = ColorProvider(CrispWhite),
                    fontSize = if (isCompactHeight) 15.sp else 19.sp,
                    fontFamily = glanceFamily,
                    fontWeight = fontStyle.toPrimaryFontWeight()
                ),
                maxLines = 1
            )
            if (!isCompactWidth) {
                Text(
                    text = condition,
                    style = TextStyle(
                        color = ColorProvider(SoftIceWhite),
                        fontSize = if (isCompactHeight) 10.sp else 11.sp,
                        fontFamily = glanceFamily,
                        fontWeight = fontStyle.toSecondaryFontWeight()
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@LayoutRes
private fun WidgetFontStyle.toClockLayoutRes(): Int {
    return when (this) {
        WidgetFontStyle.MODERN -> R.layout.widget_text_clock
        WidgetFontStyle.MINIMAL -> R.layout.widget_text_clock_minimal
        WidgetFontStyle.CLASSIC -> R.layout.widget_text_clock_classic
        WidgetFontStyle.CONDENSED -> R.layout.widget_text_clock_condensed
        WidgetFontStyle.MONO -> R.layout.widget_text_clock_mono
    }
}

private fun WidgetFontStyle.toGlanceFontFamily(): FontFamily {
    return when (this) {
        WidgetFontStyle.MODERN,
        WidgetFontStyle.MINIMAL,
        WidgetFontStyle.CONDENSED -> FontFamily.SansSerif

        WidgetFontStyle.CLASSIC -> FontFamily.Serif
        WidgetFontStyle.MONO -> FontFamily.Monospace
    }
}

private fun WidgetFontStyle.toPrimaryFontWeight(): FontWeight {
    return when (this) {
        WidgetFontStyle.MINIMAL -> FontWeight.Normal
        WidgetFontStyle.MODERN,
        WidgetFontStyle.CLASSIC,
        WidgetFontStyle.CONDENSED,
        WidgetFontStyle.MONO -> FontWeight.Bold
    }
}

private fun WidgetFontStyle.toSecondaryFontWeight(): FontWeight {
    return when (this) {
        WidgetFontStyle.MINIMAL -> FontWeight.Normal
        WidgetFontStyle.MODERN,
        WidgetFontStyle.CLASSIC,
        WidgetFontStyle.CONDENSED,
        WidgetFontStyle.MONO -> FontWeight.Medium
    }
}

@DrawableRes
internal fun resolveWeatherIconRes(conditionText: String?): Int {
    val text = conditionText.orEmpty().lowercase()
    return when {
        "thunder" in text || "storm" in text -> R.drawable.ic_weather_thunderstorm
        "rain" in text || "drizzle" in text || "shower" in text -> R.drawable.ic_weather_rainy
        "snow" in text || "sleet" in text -> R.drawable.ic_weather_snowy
        "fog" in text || "haze" in text || "mist" in text -> R.drawable.ic_weather_foggy
        "cloud" in text || "overcast" in text -> R.drawable.ic_weather_partly_cloudy
        else -> R.drawable.ic_weather_sunny
    }
}

private fun openAppAction(context: Context): Action {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    return actionStartActivity(intent)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 120)
@Preview(widthDp = 280, heightDp = 72)
@Preview(widthDp = 240, heightDp = 115)
@Composable
private fun SnoozeControlWidgetPreview() {
    SnoozeControlGlanceTheme {
        SnoozeControlWidgetContent(
            state = SnoozeControlWidgetState(
                pendingTaskCount = 3,
                weatherInfo = WeatherInfo(
                    temperatureCelsius = 24,
                    conditionText = "Partly Cloudy",
                    isSuccess = true
                )
            ),
            isPreview = true
        )
    }
}
