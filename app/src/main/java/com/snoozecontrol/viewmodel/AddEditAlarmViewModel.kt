package com.snoozecontrol.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snoozecontrol.data.AlarmDao
import com.snoozecontrol.data.TaskRepository
import com.snoozecontrol.data.billing.BillingRepository
import com.snoozecontrol.model.AlarmItem
import com.snoozecontrol.model.CalendarSourceEntity
import com.snoozecontrol.model.ChallengeType
import com.snoozecontrol.model.MathDifficulty
import com.snoozecontrol.model.TaskEntity
import com.snoozecontrol.scheduler.AlarmScheduler
import com.snoozecontrol.util.AppSettings
import com.snoozecontrol.util.UpcomingAlarmNotificationManager
import com.snoozecontrol.util.Utils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class AddEditAlarmUiState(
    val alarmId: Int = -1,
    val currentStep: Int = 1,
    val hour12: Int = 7,
    val minute: Int = 0,
    val isAm: Boolean = true,
    val challengeType: ChallengeType = ChallengeType.MATH,
    val mathDifficulty: MathDifficulty = MathDifficulty.EASY,
    val targetBarcode: String? = null,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "Default Alarm Sound",
    val selectedDays: Set<Int> = emptySet(),
    val snoozeDurationMinutes: Int = 5,
    val isBedtimeReminderEnabled: Boolean = true,
    val isLoaded: Boolean = false,
    val isProUser: Boolean = false,
    val isDebugProEnabled: Boolean = false,
    val availableCalendars: List<CalendarSourceEntity> = emptyList(),
    val availableManualTasks: List<TaskEntity> = emptyList(),
    val linkedCalendarIds: Set<Long> = emptySet(),
    val linkedTaskIds: Set<Long> = emptySet()
) {
    val final24Hour: Int
        get() = Utils.toHour24(hour12, isAm)

    val repeatDaysString: String
        get() = selectedDays.sorted().joinToString(",")

    val isStep2Valid: Boolean
        get() = challengeType != ChallengeType.BARCODE || targetBarcode != null

    val isSaveEnabled: Boolean
        get() = challengeType != ChallengeType.BARCODE || targetBarcode != null
}

@HiltViewModel
class AddEditAlarmViewModel @Inject constructor(
    application: Application,
    private val alarmDao: AlarmDao,
    private val taskRepository: TaskRepository,
    private val scheduler: AlarmScheduler,
    private val billingRepository: BillingRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AddEditAlarmUiState())
    val uiState: StateFlow<AddEditAlarmUiState> = _uiState.asStateFlow()

    init {
        observeBillingStatus()
        observeTasksAndCalendars()
    }

    private fun observeTasksAndCalendars() {
        viewModelScope.launch {
            taskRepository.observeCalendarSources().collect { calendars ->
                _uiState.update { it.copy(availableCalendars = calendars) }
            }
        }
        viewModelScope.launch {
            taskRepository.observeAllTasksRaw().collect { tasks ->
                val manual = tasks.filter { it.isManual }
                _uiState.update { it.copy(availableManualTasks = manual) }
            }
        }
    }

    private fun observeBillingStatus() {
        viewModelScope.launch {
            billingRepository.isProUser.collect { isPro ->
                _uiState.update {
                    it.copy(
                        isProUser = isPro,
                        isDebugProEnabled = billingRepository.isDebugProEnabled()
                    )
                }
            }
        }
    }

    fun toggleDebugProOverride() {
        val next = billingRepository.toggleDebugProOverride()
        _uiState.update {
            it.copy(
                isDebugProEnabled = next,
                isProUser = next || billingRepository.isProUser.value
            )
        }
    }

    fun launchBillingFlow(activity: Activity): Boolean {
        return billingRepository.launchBillingFlow(activity)
    }

    fun initAlarm(alarm: AlarmItem?, barcodeResult: String? = null) {
        if (_uiState.value.isLoaded) {
            if (barcodeResult != null) {
                _uiState.update { it.copy(targetBarcode = barcodeResult) }
            }
            return
        }

        if (alarm != null) {
            val isAm = Utils.isAm(alarm.hour)
            val hour12 = Utils.toHour12(alarm.hour)
            val days = if (alarm.repeatDays.isBlank()) emptySet()
            else alarm.repeatDays.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

            _uiState.update {
                it.copy(
                    alarmId = alarm.id,
                    currentStep = 1,
                    hour12 = hour12,
                    minute = alarm.minute,
                    isAm = isAm,
                    challengeType = alarm.challengeType,
                    mathDifficulty = alarm.mathDifficulty,
                    targetBarcode = barcodeResult ?: alarm.targetBarcode,
                    ringtoneUri = alarm.ringtoneUri,
                    ringtoneTitle = alarm.ringtoneTitle,
                    selectedDays = days,
                    snoozeDurationMinutes = alarm.snoozeDurationMinutes,
                    isBedtimeReminderEnabled = alarm.isBedtimeReminderEnabled,
                    isLoaded = true
                )
            }
            viewModelScope.launch {
                val (taskIds, calendarIds) = taskRepository.getLinksForAlarm(alarm.id)
                _uiState.update {
                    it.copy(
                        linkedTaskIds = taskIds,
                        linkedCalendarIds = calendarIds
                    )
                }
            }
        } else {
            // Default time for new alarm (now + 1 min)
            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 1) }
            val h24 = cal.get(Calendar.HOUR_OF_DAY)
            val min = cal.get(Calendar.MINUTE)
            val isAm = Utils.isAm(h24)
            val h12 = Utils.toHour12(h24)

            val defaultSnooze = AppSettings.getState(getApplication()).defaultSnoozeDurationMinutes
            _uiState.update {
                it.copy(
                    alarmId = -1,
                    currentStep = 1,
                    hour12 = h12,
                    minute = min,
                    isAm = isAm,
                    challengeType = ChallengeType.MATH,
                    mathDifficulty = MathDifficulty.EASY,
                    targetBarcode = barcodeResult,
                    selectedDays = emptySet(),
                    snoozeDurationMinutes = defaultSnooze,
                    isBedtimeReminderEnabled = true,
                    isLoaded = true
                )
            }
        }
    }

    fun setStep(step: Int) {
        if (step in 1..3) {
            _uiState.update { it.copy(currentStep = step) }
        }
    }

    fun nextStep() {
        val current = _uiState.value.currentStep
        if (current < 3) {
            _uiState.update { it.copy(currentStep = current + 1) }
        }
    }

    fun prevStep() {
        val current = _uiState.value.currentStep
        if (current > 1) {
            _uiState.update { it.copy(currentStep = current - 1) }
        }
    }

    fun onHourChange(hour12: Int) {
        _uiState.update { it.copy(hour12 = hour12) }
    }

    fun onMinuteChange(minute: Int) {
        _uiState.update { it.copy(minute = minute) }
    }

    fun onAmPmChange(isAm: Boolean) {
        _uiState.update { it.copy(isAm = isAm) }
    }

    fun onChallengeTypeChange(type: ChallengeType) {
        if (type == ChallengeType.SHAKE && !_uiState.value.isProUser) {
            return
        }
        _uiState.update { it.copy(challengeType = type) }
    }

    fun onRingtoneSelected(uriStr: String?, title: String) {
        _uiState.update { it.copy(ringtoneUri = uriStr, ringtoneTitle = title) }
    }

    fun onBarcodeResult(barcode: String?) {
        if (barcode != null) {
            _uiState.update { it.copy(targetBarcode = barcode) }
        }
    }

    fun onDaysChange(days: Set<Int>) {
        _uiState.update { it.copy(selectedDays = days) }
    }

    fun onSnoozeDurationChange(minutes: Int) {
        _uiState.update { it.copy(snoozeDurationMinutes = minutes) }
    }

    fun onBedtimeReminderToggle(enabled: Boolean) {
        _uiState.update { it.copy(isBedtimeReminderEnabled = enabled) }
    }

    fun toggleCalendarLink(sourceId: Long) {
        _uiState.update { state ->
            val updated = if (sourceId in state.linkedCalendarIds) {
                state.linkedCalendarIds - sourceId
            } else {
                state.linkedCalendarIds + sourceId
            }
            state.copy(linkedCalendarIds = updated)
        }
    }

    fun toggleTaskLink(taskId: Long) {
        _uiState.update { state ->
            val updated = if (taskId in state.linkedTaskIds) {
                state.linkedTaskIds - taskId
            } else {
                state.linkedTaskIds + taskId
            }
            state.copy(linkedTaskIds = updated)
        }
    }

    fun saveAlarm(context: Context, onSaved: () -> Unit) {
        val state = _uiState.value
        viewModelScope.launch {
            val alarmItem = AlarmItem(
                id = if (state.alarmId == -1) 0 else state.alarmId,
                hour = state.final24Hour,
                minute = state.minute,
                isEnabled = true,
                challengeType = state.challengeType,
                mathDifficulty = state.mathDifficulty,
                targetBarcode = state.targetBarcode,
                ringtoneUri = state.ringtoneUri,
                ringtoneTitle = state.ringtoneTitle,
                repeatDays = state.repeatDaysString,
                snoozeDurationMinutes = state.snoozeDurationMinutes,
                maxSnoozeCount = 3,
                isBedtimeReminderEnabled = state.isBedtimeReminderEnabled
            )

            val savedAlarmId = if (state.alarmId == -1) {
                val newId = alarmDao.insertAlarm(alarmItem).toInt()
                scheduler.schedule(alarmItem.copy(id = newId))
                newId
            } else {
                alarmDao.updateAlarm(alarmItem)
                scheduler.schedule(alarmItem)
                alarmItem.id
            }
            taskRepository.replaceLinksForAlarm(
                alarmId = savedAlarmId,
                taskIds = state.linkedTaskIds,
                calendarSourceIds = state.linkedCalendarIds
            )
            UpcomingAlarmNotificationManager.refreshUpcomingNotification(getApplication())
            onSaved()
        }
    }
}
