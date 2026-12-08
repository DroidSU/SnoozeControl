package com.snoozecontrol.ui

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snoozecontrol.ui.theme.LocalAppDarkTheme
import com.snoozecontrol.ui.theme.SnoozeControlTheme
import com.snoozecontrol.util.AppSettings
import com.snoozecontrol.util.AppSettingsState
import com.snoozecontrol.util.AppThemeMode
import com.snoozecontrol.util.ManufacturerPermissionHelper
import com.snoozecontrol.util.TemperatureUnit
import com.snoozecontrol.util.WeatherInfo
import com.snoozecontrol.util.WidgetFontStyle

@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    isProUser: Boolean,
    isDebugProEnabled: Boolean,
    formattedProPrice: String?,
    weatherInfo: WeatherInfo?,
    isWeatherRefreshing: Boolean,
    hasLocationPermission: Boolean,
    onBackClick: () -> Unit,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPro: (Boolean) -> Unit,
    onUpdateUserName: (String) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectWidgetFontStyle: (WidgetFontStyle) -> Unit,
    onSelectTemperatureUnit: (TemperatureUnit) -> Unit,
    onRefreshWeatherClick: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onSelectDefaultSnooze: (Int) -> Unit,
    onToggleAlarmVibration: (Boolean) -> Unit,
    onToggleAlarmCrescendo: (Boolean) -> Unit,
    onToggleMorningVoiceBriefing: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val isDark = LocalAppDarkTheme.current
    val isDebugBuild = remember(isInPreview) {
        if (isInPreview) {
            false
        } else {
            runCatching {
                (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            }.getOrDefault(false)
        }
    }
    val isBatteryUnrestricted = remember(isInPreview) {
        if (isInPreview) {
            true
        } else {
            runCatching {
                ManufacturerPermissionHelper.isIgnoringBatteryOptimizations(context)
            }.getOrDefault(true)
        }
    }
    val needsOemAutostart = remember(isInPreview) {
        if (isInPreview) {
            false
        } else {
            ManufacturerPermissionHelper.isOemDeviceRequiringAutostart()
        }
    }
    val appVersion = remember(isInPreview) {
        if (isInPreview) {
            "1.0"
        } else {
            runCatching {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                info.versionName ?: "1.0"
            }.getOrDefault("1.0")
        }
    }

    var showNameDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.4).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Preferences, weather & Snooze Pro",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        val primaryContainer = MaterialTheme.colorScheme.primaryContainer
        val background = MaterialTheme.colorScheme.background
        val backgroundBrush = remember(primaryContainer, background, isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    primaryContainer.copy(alpha = if (isDark) 0.65f else 0.70f),
                    primaryContainer.copy(alpha = if (isDark) 0.25f else 0.30f),
                    background
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .consumeWindowInsets(innerPadding),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = innerPadding.calculateTopPadding() + 14.dp,
                    bottom = innerPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Snooze Pro Card
                item(key = "pro_card", contentType = "pro_card") {
                    SnoozeProSettingsCard(
                        isProUser = isProUser,
                        isDebugBuild = isDebugBuild,
                        isDebugProEnabled = isDebugProEnabled,
                        formattedPrice = formattedProPrice ?: "₹50",
                        onOpenPaywall = onOpenPaywall,
                        onRestorePurchases = onRestorePurchases,
                        onToggleDebugPro = onToggleDebugPro
                    )
                }

                // 2. Personalization & Weather
                item(key = "personalization_section", contentType = "section_card") {
                    SettingsSectionCard(title = "PERSONALIZATION & WEATHER") {
                        SettingsActionRow(
                            icon = Icons.Default.Person,
                            title = "Display Name",
                            subtitle = "Used in Morning Briefing (${settings.userName})",
                            trailing = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit name",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { showNameDialog = true }
                        )

                        SettingsDivider()

                        SettingsSegmentedRow(
                            icon = Icons.Default.Palette,
                            title = "Appearance",
                            subtitle = "Choose light, dark, or system theme",
                            options = AppThemeMode.entries.map { it to it.label },
                            selected = settings.themeMode,
                            onSelect = onSelectThemeMode
                        )

                        SettingsDivider()

                        WidgetFontStyleRow(
                            selectedStyle = settings.widgetFontStyle,
                            onSelectStyle = onSelectWidgetFontStyle
                        )

                        SettingsDivider()

                        SettingsSegmentedRow(
                            icon = Icons.Default.Thermostat,
                            title = "Temperature Unit",
                            subtitle = "Applies to app screens and home widget",
                            options = listOf(
                                TemperatureUnit.CELSIUS to "°C",
                                TemperatureUnit.FAHRENHEIT to "°F"
                            ),
                            selected = settings.temperatureUnit,
                            onSelect = onSelectTemperatureUnit
                        )

                        SettingsDivider()

                        val weatherSummary = when {
                            !hasLocationPermission -> "Location permission required for temperature"
                            (weatherInfo != null && weatherInfo.isSuccess) -> {
                                val tempText = AppSettings.formatTemperature(
                                    weatherInfo.temperatureCelsius,
                                    settings.temperatureUnit
                                )
                                "$tempText · ${weatherInfo.conditionText}"
                            }

                            else -> weatherInfo?.conditionText ?: "Tap to fetch current temperature"
                        }

                        SettingsActionRow(
                            icon = Icons.Default.LocationOn,
                            title = "Current Temperature",
                            subtitle = weatherSummary,
                            trailing = {
                                if (isWeatherRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = 6.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (hasLocationPermission) "Refresh" else "Enable",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            },
                            onClick = {
                                if (hasLocationPermission) {
                                    onRefreshWeatherClick()
                                } else {
                                    onRequestLocationPermission()
                                }
                            }
                        )
                    }
                }

                // 3. Alarm & Wake-Up Behavior
                item(key = "alarms_section", contentType = "section_card") {
                    SettingsSectionCard(title = "ALARMS & WAKE-UP") {
                        SettingsSegmentedRow(
                            icon = Icons.Default.Snooze,
                            title = "Default Snooze Duration",
                            subtitle = "Initial snooze length for newly created alarms",
                            options = listOf(5 to "5 min", 10 to "10 min", 15 to "15 min"),
                            selected = settings.defaultSnoozeDurationMinutes,
                            onSelect = onSelectDefaultSnooze
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            icon = Icons.Default.Vibration,
                            title = "Alarm Vibration",
                            subtitle = "Vibrate device while alarm rings",
                            checked = settings.alarmVibrationEnabled,
                            onCheckedChange = onToggleAlarmVibration
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            title = "Gradual Volume Fade-In",
                            subtitle = "Softly ramp alarm volume up instead of full blast",
                            checked = settings.alarmCrescendoEnabled,
                            onCheckedChange = onToggleAlarmCrescendo
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            icon = Icons.Default.RecordVoiceOver,
                            title = "Morning Voice Briefing",
                            subtitle = "Automatically read greeting, weather, and today's tasks",
                            checked = settings.morningVoiceBriefingEnabled,
                            onCheckedChange = onToggleMorningVoiceBriefing
                        )
                    }
                }

                // 4. Reliability & Permissions
                item(key = "reliability_section", contentType = "section_card") {
                    SettingsSectionCard(title = "RELIABILITY & PERMISSIONS") {
                        SettingsActionRow(
                            icon = Icons.Default.BatteryChargingFull,
                            title = "Battery Optimization",
                            subtitle = if (isBatteryUnrestricted) {
                                "Unrestricted · Alarms can fire reliably in background"
                            } else {
                                "Optimized · Tap to exempt so alarms never get delayed"
                            },
                            trailing = {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isBatteryUnrestricted) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Text(
                                        text = if (isBatteryUnrestricted) "Optimal" else "Fix",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBatteryUnrestricted) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            },
                            onClick = {
                                ManufacturerPermissionHelper.requestIgnoreBatteryOptimizations(
                                    context
                                )
                            }
                        )

                        if (needsOemAutostart) {
                            SettingsDivider()

                            SettingsActionRow(
                                icon = Icons.Default.PowerSettingsNew,
                                title = "OEM Autostart Permission",
                                subtitle = "Required on ${Build.MANUFACTURER} devices after reboot",
                                trailing = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    ManufacturerPermissionHelper.openAutostartSettings(context)
                                }
                            )
                        }

                        SettingsDivider()

                        SettingsActionRow(
                            icon = Icons.Default.Security,
                            title = "App Permissions",
                            subtitle = "Manage notifications, camera & location in system settings",
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                val intent =
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                context.startActivity(intent)
                            }
                        )
                    }
                }

                // 5. About
                item(key = "about_section", contentType = "section_card") {
                    SettingsSectionCard(title = "ABOUT") {
                        SettingsActionRow(
                            icon = Icons.Default.Info,
                            title = "Snooze Control v$appVersion",
                            subtitle = "All alarms, schedules, and preferences are stored locally on your device.",
                            trailing = {},
                            onClick = null
                        )
                    }
                }
            }
        }
    }

    if (showNameDialog) {
        EditUserNameDialog(
            initialName = settings.userName,
            onDismiss = { showNameDialog = false },
            onConfirm = { newName ->
                onUpdateUserName(newName)
                showNameDialog = false
            }
        )
    }
}

@Composable
private fun SnoozeProSettingsCard(
    isProUser: Boolean,
    isDebugBuild: Boolean,
    isDebugProEnabled: Boolean,
    formattedPrice: String,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPro: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = if (isProUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        },
        tonalElevation = 6.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isProUser) 0.45f else 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isProUser) Icons.Default.CheckCircle else Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isProUser) "Snooze Pro Active" else "Upgrade to Snooze Pro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isProUser) {
                            "Shake Challenge, Quick Calc & 1-Tap Bypass unlocked"
                        } else {
                            "Unlock Shake Challenge, Quick Calc & 1-Tap Bypass · $formattedPrice lifetime"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenPaywall,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isProUser) "View Pro Perks" else "Get Pro — $formattedPrice",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isProUser) {
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Restore",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isDebugBuild) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Developer Pro Override",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = isDebugProEnabled,
                            onCheckedChange = onToggleDebugPro
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 4.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(10.dp))
        trailing()
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    SettingsActionRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange
        ),
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null
            )
        }
    )
}

@Composable
private fun <T> SettingsSegmentedRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    onClick = { onSelect(value) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Transparent
                    },
                    shadowElevation = if (isSelected) 2.dp else 0.dp
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetFontStyleRow(
    selectedStyle: WidgetFontStyle,
    onSelectStyle: (WidgetFontStyle) -> Unit
) {
    val isInPreview = LocalInspectionMode.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.TextFields,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Widget Font Style",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Choose clock, temperature & task font on home widget",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val condensedFamily = remember(isInPreview) {
            if (isInPreview) {
                FontFamily.SansSerif
            } else {
                runCatching {
                    FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))
                }.getOrDefault(FontFamily.SansSerif)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = WidgetFontStyle.entries,
                key = { it.name },
                contentType = { "font_style_chip" }
            ) { style ->
                val isSelected = style == selectedStyle
                val previewFamily = when (style) {
                    WidgetFontStyle.MODERN,
                    WidgetFontStyle.MINIMAL -> FontFamily.SansSerif

                    WidgetFontStyle.CLASSIC -> FontFamily.Serif
                    WidgetFontStyle.CONDENSED -> condensedFamily
                    WidgetFontStyle.MONO -> FontFamily.Monospace
                }
                val previewWeight = when (style) {
                    WidgetFontStyle.MINIMAL -> FontWeight.Light
                    else -> FontWeight.Bold
                }

                Surface(
                    onClick = { onSelectStyle(style) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.5.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                        }
                    ),
                    modifier = Modifier.width(86.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "9:41",
                            fontFamily = previewFamily,
                            fontWeight = previewWeight,
                            fontSize = 19.sp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1
                        )
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditUserNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var draftName by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Display Name", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Used in your morning greeting and voice briefing after dismissing an alarm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(draftName) },
                enabled = draftName.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    SnoozeControlTheme(darkTheme = false) {
        SettingsScreen(
            settings = AppSettingsState(),
            isProUser = false,
            isDebugProEnabled = false,
            formattedProPrice = "₹50",
            weatherInfo = WeatherInfo(27, "Clear Sky", isSuccess = true),
            isWeatherRefreshing = false,
            hasLocationPermission = true,
            onBackClick = {},
            onOpenPaywall = {},
            onRestorePurchases = {},
            onToggleDebugPro = {},
            onUpdateUserName = {},
            onSelectThemeMode = {},
            onSelectWidgetFontStyle = {},
            onSelectTemperatureUnit = {},
            onRefreshWeatherClick = {},
            onRequestLocationPermission = {},
            onSelectDefaultSnooze = {},
            onToggleAlarmVibration = {},
            onToggleAlarmCrescendo = {},
            onToggleMorningVoiceBriefing = {}
        )
    }
}
