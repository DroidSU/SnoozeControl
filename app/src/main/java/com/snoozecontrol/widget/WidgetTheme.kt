package com.snoozecontrol.widget

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import com.snoozecontrol.ui.theme.DarkBackground
import com.snoozecontrol.ui.theme.DarkOnPrimary
import com.snoozecontrol.ui.theme.DarkOnPrimaryContainer
import com.snoozecontrol.ui.theme.DarkOnSecondary
import com.snoozecontrol.ui.theme.DarkOnSecondaryContainer
import com.snoozecontrol.ui.theme.DarkOnSurface
import com.snoozecontrol.ui.theme.DarkOnSurfaceVariant
import com.snoozecontrol.ui.theme.DarkOnTertiary
import com.snoozecontrol.ui.theme.DarkOnTertiaryContainer
import com.snoozecontrol.ui.theme.DarkOutline
import com.snoozecontrol.ui.theme.DarkPrimary
import com.snoozecontrol.ui.theme.DarkPrimaryContainer
import com.snoozecontrol.ui.theme.DarkSecondary
import com.snoozecontrol.ui.theme.DarkSecondaryContainer
import com.snoozecontrol.ui.theme.DarkSurface
import com.snoozecontrol.ui.theme.DarkSurfaceVariant
import com.snoozecontrol.ui.theme.DarkTertiary
import com.snoozecontrol.ui.theme.DarkTertiaryContainer
import com.snoozecontrol.ui.theme.ErrorRed
import com.snoozecontrol.ui.theme.LightBackground
import com.snoozecontrol.ui.theme.LightOnPrimary
import com.snoozecontrol.ui.theme.LightOnPrimaryContainer
import com.snoozecontrol.ui.theme.LightOnSecondary
import com.snoozecontrol.ui.theme.LightOnSecondaryContainer
import com.snoozecontrol.ui.theme.LightOnSurface
import com.snoozecontrol.ui.theme.LightOnSurfaceVariant
import com.snoozecontrol.ui.theme.LightOnTertiary
import com.snoozecontrol.ui.theme.LightOnTertiaryContainer
import com.snoozecontrol.ui.theme.LightOutline
import com.snoozecontrol.ui.theme.LightPrimary
import com.snoozecontrol.ui.theme.LightPrimaryContainer
import com.snoozecontrol.ui.theme.LightSecondary
import com.snoozecontrol.ui.theme.LightSecondaryContainer
import com.snoozecontrol.ui.theme.LightSurface
import com.snoozecontrol.ui.theme.LightSurfaceVariant
import com.snoozecontrol.ui.theme.LightTertiary
import com.snoozecontrol.ui.theme.LightTertiaryContainer

private val WidgetLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = ErrorRed,
    onError = LightBackground
)

private val WidgetDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = ErrorRed,
    onError = DarkBackground
)

val SnoozeControlGlanceColorProviders = ColorProviders(
    light = WidgetLightColorScheme,
    dark = WidgetDarkColorScheme
)

@Composable
fun SnoozeControlGlanceTheme(
    content: @Composable () -> Unit
) {
    GlanceTheme(
        colors = SnoozeControlGlanceColorProviders
    ) {
        content()
    }
}
