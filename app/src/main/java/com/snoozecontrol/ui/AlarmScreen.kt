package com.snoozecontrol.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snoozecontrol.R
import com.snoozecontrol.model.AlarmItem
import com.snoozecontrol.model.ChallengeType
import com.snoozecontrol.ui.theme.LocalAppDarkTheme
import com.snoozecontrol.ui.theme.SnoozeControlTheme
import com.snoozecontrol.util.AppSettings
import com.snoozecontrol.util.QuoteProvider
import com.snoozecontrol.util.TemperatureUnit
import com.snoozecontrol.util.Utils
import com.snoozecontrol.util.WeatherInfo
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    alarms: List<AlarmItem>,
    nextAlarm: AlarmItem?,
    weatherInfo: WeatherInfo?,
    isLoading: Boolean = false,
    onAddClick: () -> Unit,
    onEditClick: (Int) -> Unit,
    onToggleAlarm: (Int) -> Unit,
    onDeleteAlarm: (AlarmItem) -> Unit,
    onOpenSettings: () -> Unit = {},
    onAddWidgetClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val greeting = remember(context) { Utils.getGreeting(context) }
    val temperatureUnit = if (isInPreview) {
        TemperatureUnit.CELSIUS
    } else {
        AppSettings.observe(context).collectAsState().value.temperatureUnit
    }

    @OptIn(ExperimentalLayoutApi::class)
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    MainScreenHeader(
                        onOpenSettings = onOpenSettings,
                        onAddWidgetClick = onAddWidgetClick
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(12.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary
                    )
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_alarm_desc),
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        val isDark = LocalAppDarkTheme.current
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
                    .consumeWindowInsets(innerPadding),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 92.dp,
                    start = 18.dp,
                    end = 18.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "greeting_bar", contentType = "greeting_bar") {
                    FloatingGreetingBar(
                        greeting = greeting,
                        nextAlarm = nextAlarm,
                        weatherInfo = weatherInfo,
                        temperatureUnit = temperatureUnit
                    )
                }

                if (isLoading) {
                    item(key = "loading_state", contentType = "loading_state") {
                        LoadingStateView()
                    }
                } else if (alarms.isEmpty()) {
                    item(key = "empty_state", contentType = "empty_state") {
                        EmptyStateView()
                    }
                } else {
                    items(
                        items = alarms,
                        key = { it.id },
                        contentType = { "alarm_card" }
                    ) { alarm ->
                        SwipeToDismissRow(
                            modifier = Modifier.animateItem(),
                            alarm = alarm,
                            onDismiss = { onDeleteAlarm(alarm) },
                            onContentClick = { onEditClick(alarm.id) },
                            onToggle = { onToggleAlarm(alarm.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreenHeader(
    onOpenSettings: () -> Unit = {},
    onAddWidgetClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Add Home Screen Widget Button
        Surface(
            onClick = onAddWidgetClick,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = "Add home screen widget",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Settings Screen Button (Far Top Right, replacing Pro badge)
        Surface(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingGreetingBar(
    greeting: String,
    nextAlarm: AlarmItem?,
    weatherInfo: WeatherInfo?,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS
) {
    val todayQuote = remember { QuoteProvider.getTodayQuote() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (nextAlarm != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.next_alarm_format,
                                nextAlarm.displayTime
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (weatherInfo != null && weatherInfo.isSuccess) {
                    val conditionLower = weatherInfo.conditionText.lowercase()
                    val weatherIcon = when {
                        "thunder" in conditionLower || "storm" in conditionLower -> Icons.Default.Thunderstorm
                        "rain" in conditionLower || "drizzle" in conditionLower || "shower" in conditionLower -> Icons.Default.WaterDrop
                        "snow" in conditionLower -> Icons.Default.AcUnit
                        "cloud" in conditionLower || "overcast" in conditionLower || "fog" in conditionLower || "haze" in conditionLower -> Icons.Default.Cloud
                        else -> Icons.Default.WbSunny
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = weatherIcon,
                                contentDescription = weatherInfo.conditionText,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = AppSettings.formatTemperature(
                                    weatherInfo.temperatureCelsius,
                                    temperatureUnit
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "“${todayQuote.text}” — ${todayQuote.author}",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun LazyItemScope.LoadingStateView() {
    Box(
        modifier = Modifier
            .fillParentMaxHeight(0.60f)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(46.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.5.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading your alarms...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun LazyItemScope.EmptyStateView() {
    Box(
        modifier = Modifier
            .fillParentMaxHeight(0.65f)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val infiniteTransition = rememberInfiniteTransition(label = "floating")
            val floatAnim by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = -15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "float"
            )

            Surface(
                modifier = Modifier
                    .size(150.dp)
                    .offset { IntOffset(0, floatAnim.dp.toPx().roundToInt()) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(36.dp)
                        .fillMaxSize(),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.no_alarms_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.no_alarms_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDismissRow(
    alarm: AlarmItem,
    onDismiss: () -> Unit,
    onContentClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var hasTriggeredDismiss by remember(alarm.id) { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart && !hasTriggeredDismiss) {
                hasTriggeredDismiss = true
                onDismiss()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val isSwiping = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart ||
                    dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart

            val color by animateColorAsState(
                if (isSwiping) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
                label = "dismissColor"
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (isSwiping) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete_alarm_desc),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        },
        enableDismissFromStartToEnd = false,
        content = {
            AlarmItemRow(
                alarm = alarm,
                onToggle = onToggle,
                onClick = onContentClick
            )
        }
    )
}

@Composable
fun AlarmItemRow(
    alarm: AlarmItem,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (alarm.isEnabled)
            MaterialTheme.colorScheme.surface
        else
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
        animationSpec = tween(250),
        label = "alarmCardColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (alarm.isEnabled)
            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        else
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
        animationSpec = tween(250),
        label = "alarmBorderColor"
    )

    val cardElevation by animateDpAsState(
        targetValue = if (alarm.isEnabled) 6.dp else 1.dp,
        animationSpec = tween(250),
        label = "alarmCardElevation"
    )

    val contentAlpha by animateFloatAsState(
        targetValue = if (alarm.isEnabled) 1f else 0.45f,
        animationSpec = tween(250),
        label = "contentAlpha"
    )

    val density = LocalDensity.current
    val cardShape = remember { RoundedCornerShape(24.dp) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                shadowElevation = with(density) { cardElevation.toPx() }
                shape = cardShape
                clip = false
            },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer { alpha = contentAlpha }
                ) {
                    val challengeIcon = when (alarm.challengeType) {
                        ChallengeType.MATH -> Icons.Default.Calculate
                        ChallengeType.BARCODE -> Icons.Default.QrCodeScanner
                        ChallengeType.SHAKE -> Icons.Default.NotificationsActive
                        else -> Icons.Default.NotificationsActive
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = challengeIcon,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = alarm.challengeType.name.lowercase()
                                    .replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    val formattedTime12 = remember(alarm.hour12, alarm.minute) {
                        Utils.formatTimeDigits(alarm.hour12, alarm.minute)
                    }
                    Text(
                        text = formattedTime12,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 44.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = if (alarm.isEnabled)
                            MaterialTheme.colorScheme.onSurface
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = alarm.amPm,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (alarm.isEnabled)
                            MaterialTheme.colorScheme.secondary
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = alarm.getRepeatSummary(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (alarm.isEnabled)
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                    else
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AlarmScreenPreview() {
    val sampleAlarms = listOf(
        AlarmItem(1, 7, 0, true),
        AlarmItem(2, 8, 30, false),
        AlarmItem(3, 22, 15, true)
    )
    SnoozeControlTheme(darkTheme = false) {
        AlarmScreen(
            alarms = sampleAlarms,
            nextAlarm = sampleAlarms.first(),
            weatherInfo = null,
            onAddClick = {},
            onEditClick = {},
            onToggleAlarm = {},
            onDeleteAlarm = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AlarmScreenDarkPreview() {
    val sampleAlarms = listOf(
        AlarmItem(1, 7, 0, true),
        AlarmItem(2, 8, 30, false),
        AlarmItem(3, 22, 15, true)
    )
    SnoozeControlTheme(darkTheme = true) {
        AlarmScreen(
            alarms = sampleAlarms,
            nextAlarm = sampleAlarms.first(),
            weatherInfo = null,
            onAddClick = {},
            onEditClick = {},
            onToggleAlarm = {},
            onDeleteAlarm = {}
        )
    }
}
