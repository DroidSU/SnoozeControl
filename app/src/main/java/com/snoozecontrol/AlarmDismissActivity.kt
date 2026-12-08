package com.snoozecontrol

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.snoozecontrol.model.ChallengeType
import com.snoozecontrol.service.AlarmService
import com.snoozecontrol.ui.AlarmDismissScreen
import com.snoozecontrol.ui.MorningDashboardScreen
import com.snoozecontrol.ui.TtsManager
import com.snoozecontrol.ui.theme.SnoozeControlTheme
import com.snoozecontrol.util.PermissionManager
import com.snoozecontrol.util.ShakeDetector
import com.snoozecontrol.viewmodel.AlarmDismissViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AlarmDismissActivity : ComponentActivity() {
    private val viewModel: AlarmDismissViewModel by viewModels()

    private var sensorManager: SensorManager? = null
    private var shakeDetector: ShakeDetector? = null

    private val hasCameraPermission = mutableStateOf(false)

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission.value = isGranted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        TtsManager.prewarm(this)
        setupLockScreenFlags()
        enableEdgeToEdge()

        hasCameraPermission.value = PermissionManager.hasCameraPermission(this)

        sensorManager = getSystemService(SENSOR_SERVICE) as? SensorManager
        shakeDetector = ShakeDetector {
            viewModel.onPhoneShaken()
        }

        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        viewModel.loadDismissChallenge(alarmId)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val weatherInfo by viewModel.weatherInfo.collectAsState()

            LaunchedEffect(uiState.challengeType) {
                if (uiState.challengeType == ChallengeType.BARCODE) {
                    if (!PermissionManager.hasCameraPermission(this@AlarmDismissActivity)) {
                        cameraPermissionLauncher.launch(PermissionManager.getCameraPermission())
                    } else {
                        hasCameraPermission.value = true
                    }
                }
            }

            LaunchedEffect(uiState.isDismissed) {
                if (uiState.isDismissed) {
                    stopAlarmService()
                    if (uiState.isSnoozed) {
                        finishAndRemoveTask()
                    }
                }
            }

            SnoozeControlTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = uiState.showMorningDashboard,
                        transitionSpec = {
                            fadeIn(tween(280, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(200, easing = FastOutSlowInEasing))
                        },
                        label = "dismissToDashboardTransition"
                    ) { showDashboard ->
                        if (showDashboard) {
                            MorningDashboardScreen(
                                weatherInfo = weatherInfo,
                                isWeatherLoading = uiState.isWeatherLoading,
                                quote = uiState.quote,
                                userName = uiState.userName,
                                tasks = uiState.todayTasks,
                                tasksExplicitlyLinked = uiState.tasksExplicitlyLinked,
                                onToggleTaskComplete = viewModel::toggleDashboardTaskCompletion,
                                onStartDayClick = { finishAndRemoveTask() }
                            )
                        } else {
                            AlarmDismissScreen(
                                isSuccess = uiState.isDismissed,
                                challengeType = uiState.challengeType,
                                equation = uiState.equation,
                                answerInput = uiState.answerInput,
                                errorMessage = uiState.errorMessage,
                                canSnooze = uiState.canSnooze,
                                snoozeDurationMinutes = uiState.snoozeDurationMinutes,
                                remainingSnoozes = uiState.remainingSnoozes,
                                shakeProgress = uiState.shakeProgress,
                                currentShakes = uiState.currentShakes,
                                requiredShakes = uiState.requiredShakes,
                                failedAttempts = uiState.failedAttempts,
                                isProUser = uiState.isProUser,
                                isDebugMode = uiState.isDebugProEnabled,
                                onAnswerChange = viewModel::onAnswerChange,
                                onBarcodeScanned = { scannedBarcode ->
                                    viewModel.onBarcodeScanned(scannedBarcode) {}
                                },
                                onBarcodeScanFailed = viewModel::onBarcodeScanFailed,
                                onDismissClick = {
                                    viewModel.onDismissClick()
                                },
                                onEmergencyBypassClick = {
                                    viewModel.emergencyBypass {}
                                },
                                onShakeFallbackClick = {
                                    viewModel.switchToShakeEmergencyFallback()
                                },
                                onSnoozeClick = {
                                    viewModel.snoozeAlarm(this@AlarmDismissActivity) {}
                                },
                                onUnlockProClick = {
                                    viewModel.launchBillingFlow(this@AlarmDismissActivity)
                                },
                                onToggleDebugMode = {
                                    viewModel.toggleDebugProOverride()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null && shakeDetector != null) {
            sensorManager?.registerListener(
                shakeDetector,
                accelerometer,
                SensorManager.SENSOR_DELAY_GAME
            )
        }
    }

    override fun onPause() {
        super.onPause()
        shakeDetector?.let { sensorManager?.unregisterListener(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            TtsManager.shutdown()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        if (alarmId != -1) {
            viewModel.loadDismissChallenge(alarmId)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_MUTE -> true // Block physical volume key muting
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_MUTE -> true // Block physical volume key muting
            else -> super.onKeyUp(keyCode, event)
        }
    }

    private fun stopAlarmService() {
        val serviceIntent = Intent(this, AlarmService::class.java).apply {
            action = AlarmService.ACTION_DISMISS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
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

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"

        fun createIntent(context: Context, alarmId: Int): Intent {
            return Intent(context, AlarmDismissActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_ALARM_ID, alarmId)
            }
        }
    }
}
