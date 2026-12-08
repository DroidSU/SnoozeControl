package com.snoozecontrol

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.snoozecontrol.ui.AlarmScreen
import com.snoozecontrol.ui.PaywallBottomSheet
import com.snoozecontrol.ui.SettingsScreen
import com.snoozecontrol.ui.TasksScreen
import com.snoozecontrol.ui.theme.SnoozeControlTheme
import com.snoozecontrol.util.AppSettings
import com.snoozecontrol.util.ManufacturerPermissionHelper
import com.snoozecontrol.util.PermissionManager
import com.snoozecontrol.viewmodel.AlarmViewModel
import com.snoozecontrol.viewmodel.TasksViewModel
import com.snoozecontrol.widget.EXTRA_WIDGET_START_TAB
import com.snoozecontrol.widget.PinWidgetResult
import com.snoozecontrol.widget.SnoozeControlWidgetUpdater
import com.snoozecontrol.widget.TAB_ALARMS
import com.snoozecontrol.widget.TAB_TASKS
import com.snoozecontrol.widget.WidgetPinHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: AlarmViewModel by viewModels()
    private val tasksViewModel: TasksViewModel by viewModels()

    private val icsFilePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            tasksViewModel.handlePickedIcsUri(uri)
        }
    }

    private val hasLocationPermissionState = mutableStateOf(false)

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        hasLocationPermissionState.value = fine || coarse
        if (fine || coarse) {
            viewModel.getCurrentWeather(forceRefresh = true)
        }
    }

    private var pendingToggleAlarmId: Int? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        pendingToggleAlarmId?.let { id ->
            viewModel.toggleAlarm(this, id)
            pendingToggleAlarmId = null
        }
    }

    private val pendingTabState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupLockScreenFlags()
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        // Check & request background execution / battery optimization exemption on app launch
        checkAndRequestBackgroundExecutionPermissions()

        handleIntent(intent)

        setContent {
            val navController = rememberNavController()
            val currentBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = currentBackStackEntry?.destination?.route ?: TAB_ALARMS
            val scope = rememberCoroutineScope()
            val context = LocalContext.current
            val hasLocationPermission by hasLocationPermissionState

            LaunchedEffect(Unit) {
                hasLocationPermissionState.value = PermissionManager.hasLocationPermission(context)
            }

            val pendingTab by pendingTabState
            LaunchedEffect(pendingTab) {
                val target = pendingTab ?: return@LaunchedEffect
                if (target == TAB_ALARMS || target == TAB_TASKS) {
                    navController.navigate(target) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
                pendingTabState.value = null
            }

            var showLocationRationale by remember {
                mutableStateOf(!PermissionManager.hasLocationPermission(context))
            }
            var showPaywallSheet by remember { mutableStateOf(false) }
            var showAddWidgetDialog by remember { mutableStateOf(false) }
            var isDebugProEnabled by remember { mutableStateOf(viewModel.isDebugProEnabled()) }

            SnoozeControlTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val snackbarHostState = remember { SnackbarHostState() }

                    LaunchedEffect(Unit) {
                        tasksViewModel.messages.collect { message ->
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = message,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    Scaffold(
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState)
                        },
                        bottomBar = {
                            if (currentRoute != "settings") {
                                val todayRemainingTasks by tasksViewModel.todayRemainingTaskCount.collectAsState()
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 8.dp
                                ) {
                                    NavigationBarItem(
                                        selected = currentRoute == "alarm_list",
                                        onClick = {
                                            if (currentRoute != "alarm_list") {
                                                navController.navigate("alarm_list") {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Default.Alarm,
                                                contentDescription = "Alarms"
                                            )
                                        },
                                        label = { Text("Alarms") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute == "tasks",
                                        onClick = {
                                            if (currentRoute != "tasks") {
                                                navController.navigate("tasks") {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (todayRemainingTasks > 0) {
                                                        Badge { Text(todayRemainingTasks.toString()) }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Checklist,
                                                    contentDescription = "Tasks"
                                                )
                                            }
                                        },
                                        label = { Text("Tasks") }
                                    )
                                }
                            }
                        }
                    ) { outerPadding ->
                        val bottomPadding =
                            PaddingValues(bottom = outerPadding.calculateBottomPadding())
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottomPadding)
                                .consumeWindowInsets(bottomPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = "alarm_list",
                                enterTransition = {
                                    if (targetState.destination.route == "settings") {
                                        slideInHorizontally(
                                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                                        ) { it / 4 } + fadeIn(
                                            tween(
                                                220,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    } else {
                                        fadeIn(
                                            animationSpec = tween(
                                                180,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    }
                                },
                                exitTransition = {
                                    if (targetState.destination.route == "settings") {
                                        slideOutHorizontally(
                                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                                        ) { -it / 10 } + fadeOut(tween(180))
                                    } else {
                                        fadeOut(
                                            animationSpec = tween(
                                                150,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    }
                                },
                                popEnterTransition = {
                                    if (initialState.destination.route == "settings") {
                                        slideInHorizontally(
                                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                                        ) { -it / 10 } + fadeIn(
                                            tween(
                                                220,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    } else {
                                        fadeIn(
                                            animationSpec = tween(
                                                180,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    }
                                },
                                popExitTransition = {
                                    if (initialState.destination.route == "settings") {
                                        slideOutHorizontally(
                                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                                        ) { it / 4 } + fadeOut(tween(180))
                                    } else {
                                        fadeOut(
                                            animationSpec = tween(
                                                150,
                                                easing = FastOutSlowInEasing
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable("alarm_list") {
                                    val alarms by viewModel.alarms.collectAsState()
                                    val nextAlarm by viewModel.nextAlarm.collectAsState()
                                    val weather by viewModel.weatherInfo.collectAsState()
                                    val isLoading by viewModel.isLoading.collectAsState()

                                    AlarmScreen(
                                        alarms = alarms,
                                        nextAlarm = nextAlarm,
                                        weatherInfo = weather,
                                        isLoading = isLoading,
                                        onAddClick = {
                                            context.startActivity(
                                                AddAlarmActivity.createIntent(context, null)
                                            )
                                        },
                                        onEditClick = { id ->
                                            val alarm = alarms.find { it.id == id }
                                            context.startActivity(
                                                AddAlarmActivity.createIntent(context, alarm)
                                            )
                                        },
                                        onToggleAlarm = { id ->
                                            if (!PermissionManager.hasNotificationPermission(this@MainActivity)) {
                                                pendingToggleAlarmId = id
                                                PermissionManager.getNotificationPermission()
                                                    ?.let { perm ->
                                                        notificationPermissionLauncher.launch(perm)
                                                    } ?: viewModel.toggleAlarm(
                                                    this@MainActivity,
                                                    id
                                                )
                                            } else {
                                                viewModel.toggleAlarm(
                                                    this@MainActivity,
                                                    id
                                                )
                                            }
                                        },
                                        onDeleteAlarm = { alarm ->
                                            viewModel.deleteAlarm(this@MainActivity, alarm)
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            scope.launch {
                                                val result = snackbarHostState.showSnackbar(
                                                    message = getString(R.string.snackbar_alarm_deleted),
                                                    actionLabel = getString(R.string.snackbar_undo),
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    viewModel.undoDelete(this@MainActivity)
                                                }
                                            }
                                        },
                                        onOpenSettings = {
                                            navController.navigate("settings") {
                                                launchSingleTop = true
                                            }
                                        },
                                        onAddWidgetClick = { showAddWidgetDialog = true }
                                    )
                                }

                                composable("tasks") {
                                    val tasksUiState by tasksViewModel.uiState.collectAsState()

                                    TasksScreen(
                                        uiState = tasksUiState,
                                        onSelectDate = tasksViewModel::selectDate,
                                        onToggleTask = tasksViewModel::toggleTaskCompletion,
                                        onQuickAddTask = tasksViewModel::quickAddTask,
                                        onStatusFilterChange = tasksViewModel::setStatusFilter,
                                        onCategoryFilterChange = tasksViewModel::setCategoryFilter,
                                        onImportIcsClick = {
                                            icsFilePickerLauncher.launch(
                                                arrayOf(
                                                    "text/calendar",
                                                    "application/ics",
                                                    "text/*",
                                                    "*/*"
                                                )
                                            )
                                        },
                                        onConfirmPendingImport = tasksViewModel::confirmPendingImport,
                                        onDismissPendingImport = tasksViewModel::dismissPendingImport,
                                        onSaveManualTask = tasksViewModel::saveManualTask,
                                        onSkipTaskOccurrence = tasksViewModel::skipTaskOccurrence,
                                        onDeleteTask = tasksViewModel::deleteTask,
                                        onUpdateTaskAlarmLinks = tasksViewModel::updateTaskAlarmLinks,
                                        onUpdateCalendarAlarmLinks = tasksViewModel::updateCalendarAlarmLinks,
                                        onDeleteCalendarSource = tasksViewModel::deleteCalendarSource
                                    )
                                }

                                composable("settings") {
                                    val appSettings by AppSettings.observe(context).collectAsState()
                                    val isProUser by viewModel.isProUser.collectAsState()
                                    val formattedProPrice by viewModel.formattedProPrice.collectAsState()
                                    val weather by viewModel.weatherInfo.collectAsState()
                                    val isWeatherRefreshing by viewModel.isWeatherRefreshing.collectAsState()

                                    SettingsScreen(
                                        settings = appSettings,
                                        isProUser = isProUser,
                                        isDebugProEnabled = isDebugProEnabled,
                                        formattedProPrice = formattedProPrice,
                                        weatherInfo = weather,
                                        isWeatherRefreshing = isWeatherRefreshing,
                                        hasLocationPermission = hasLocationPermission,
                                        onBackClick = { navController.popBackStack() },
                                        onOpenPaywall = { showPaywallSheet = true },
                                        onRestorePurchases = {
                                            viewModel.restorePurchases()
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(
                                                    message = "Checking Google Play purchases…",
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        },
                                        onToggleDebugPro = {
                                            isDebugProEnabled = viewModel.toggleDebugProOverride()
                                        },
                                        onUpdateUserName = { name ->
                                            AppSettings.setUserName(context, name)
                                        },
                                        onSelectThemeMode = { mode ->
                                            AppSettings.setThemeMode(context, mode)
                                        },
                                        onSelectWidgetFontStyle = { style ->
                                            AppSettings.setWidgetFontStyle(context, style)
                                            SnoozeControlWidgetUpdater.refreshAsync(context)
                                        },
                                        onSelectTemperatureUnit = { unit ->
                                            AppSettings.setTemperatureUnit(context, unit)
                                            SnoozeControlWidgetUpdater.refreshAsync(context)
                                        },
                                        onRefreshWeatherClick = {
                                            viewModel.getCurrentWeather(forceRefresh = true)
                                        },
                                        onRequestLocationPermission = {
                                            locationPermissionLauncher.launch(PermissionManager.getLocationPermissions())
                                        },
                                        onSelectDefaultSnooze = { mins ->
                                            AppSettings.setDefaultSnoozeDuration(context, mins)
                                        },
                                        onToggleAlarmVibration = { enabled ->
                                            AppSettings.setAlarmVibrationEnabled(context, enabled)
                                        },
                                        onToggleAlarmCrescendo = { enabled ->
                                            AppSettings.setAlarmCrescendoEnabled(context, enabled)
                                        },
                                        onToggleMorningVoiceBriefing = { enabled ->
                                            AppSettings.setMorningVoiceBriefingEnabled(
                                                context,
                                                enabled
                                            )
                                        }
                                    )
                                }
                            }

                            if (showPaywallSheet) {
                                val isProUser by viewModel.isProUser.collectAsState()
                                val formattedProPrice by viewModel.formattedProPrice.collectAsState()
                                PaywallBottomSheet(
                                    isProUser = isProUser,
                                    isDebugMode = isDebugProEnabled,
                                    formattedPrice = formattedProPrice ?: "₹50",
                                    onDismiss = { showPaywallSheet = false },
                                    onUnlockProClick = {
                                        showPaywallSheet = false
                                        viewModel.launchBillingFlow(this@MainActivity)
                                    },
                                    onRestoreClick = {
                                        viewModel.restorePurchases()
                                        scope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "Checking Google Play purchases…",
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    },
                                    onToggleDebugMode = {
                                        isDebugProEnabled = viewModel.toggleDebugProOverride()
                                    }
                                )
                            }

                            if (showLocationRationale) {
                                AlertDialog(
                                    onDismissRequest = { showLocationRationale = false },
                                    title = { Text("Local Weather Forecast") },
                                    text = {
                                        Text("Snooze Control uses your approximate location to display live local weather conditions and temperature on your morning wake-up dashboard.")
                                    },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                showLocationRationale = false
                                                locationPermissionLauncher.launch(PermissionManager.getLocationPermissions())
                                            }
                                        ) {
                                            Text("Continue")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showLocationRationale = false }) {
                                            Text("Not Now")
                                        }
                                    }
                                )
                            }

                            if (showAddWidgetDialog) {
                                val activeCount = remember(showAddWidgetDialog) {
                                    WidgetPinHelper.getActiveWidgetCount(context)
                                }
                                val pinSupported = remember {
                                    WidgetPinHelper.isPinWidgetSupported(context)
                                }

                                AlertDialog(
                                    onDismissRequest = { showAddWidgetDialog = false },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.Widgets,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    title = { Text("Home Screen Widget") },
                                    text = {
                                        val statusText = if (activeCount > 0) {
                                            "Active on your home screen: $activeCount widget${if (activeCount > 1) "s" else ""}."
                                        } else {
                                            "Not added to your home screen yet."
                                        }
                                        Text(
                                            "Add the Snooze Control widget to see live time, local weather, and today's pending tasks right from your home screen.\n\n$statusText"
                                        )
                                    },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                showAddWidgetDialog = false
                                                when (val result =
                                                    WidgetPinHelper.requestAddWidgetToHomeScreen(
                                                        context
                                                    )) {
                                                    PinWidgetResult.Requested -> Unit
                                                    PinWidgetResult.Unsupported -> {
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar(
                                                                message = getString(R.string.widget_pin_unsupported),
                                                                duration = SnackbarDuration.Long
                                                            )
                                                        }
                                                    }

                                                    is PinWidgetResult.Failed -> {
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar(
                                                                message = result.reason,
                                                                duration = SnackbarDuration.Short
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        ) {
                                            Text(if (pinSupported) "Add to Home Screen" else "How to Add")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showAddWidgetDialog = false }) {
                                            Text("Close")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val hasLoc = PermissionManager.hasLocationPermission(this)
        hasLocationPermissionState.value = hasLoc
        if (hasLoc) {
            viewModel.getCurrentWeather(forceRefresh = false)
        } else {
            SnoozeControlWidgetUpdater.refreshAsync(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("ALARM_TRIGGERED", false) == true) {
            val alarmId = intent.getIntExtra("ALARM_ID", -1)
            startActivity(AlarmDismissActivity.createIntent(this, alarmId))
        } else {
            val requestedTab = intent?.getStringExtra(EXTRA_WIDGET_START_TAB)
            if (requestedTab == TAB_ALARMS || requestedTab == TAB_TASKS) {
                pendingTabState.value = requestedTab
                intent.removeExtra(EXTRA_WIDGET_START_TAB)
            }
        }
    }

    private fun checkAndRequestBackgroundExecutionPermissions() {
        if (ManufacturerPermissionHelper.shouldPromptBatteryOptimization(this)) {
            ManufacturerPermissionHelper.requestIgnoreBatteryOptimizations(this)
        } else if (ManufacturerPermissionHelper.isOemDeviceRequiringAutostart() &&
            !ManufacturerPermissionHelper.hasUserDismissedAutostartPrompt(this)
        ) {
            ManufacturerPermissionHelper.openAutostartSettings(this)
        }
    }

    private fun setupLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}
