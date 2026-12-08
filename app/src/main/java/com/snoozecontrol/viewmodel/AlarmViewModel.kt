package com.snoozecontrol.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snoozecontrol.data.AlarmDao
import com.snoozecontrol.data.billing.BillingRepository
import com.snoozecontrol.model.AlarmItem
import com.snoozecontrol.scheduler.AlarmScheduler
import com.snoozecontrol.util.UpcomingAlarmNotificationManager
import com.snoozecontrol.util.WeatherInfo
import com.snoozecontrol.util.WeatherRepository
import com.snoozecontrol.widget.SnoozeControlWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmViewModel @Inject constructor(
    application: Application,
    private val alarmDao: AlarmDao,
    private val scheduler: AlarmScheduler,
    private val billingRepository: BillingRepository
) : AndroidViewModel(application) {

    val isProUser: StateFlow<Boolean> = billingRepository.isProUser

    val formattedProPrice: StateFlow<String?> = billingRepository.productDetails
        .map { details -> details?.oneTimePurchaseOfferDetails?.formattedPrice }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun isDebugProEnabled(): Boolean = billingRepository.isDebugProEnabled()

    fun toggleDebugProOverride(): Boolean = billingRepository.toggleDebugProOverride()

    fun launchBillingFlow(activity: Activity): Boolean =
        billingRepository.launchBillingFlow(activity)

    fun restorePurchases() {
        billingRepository.queryPurchases()
    }

    private val _weatherInfo = MutableStateFlow<WeatherInfo?>(null)
    val weatherInfo = _weatherInfo.asStateFlow()

    private val _isWeatherRefreshing = MutableStateFlow(false)
    val isWeatherRefreshing: StateFlow<Boolean> = _isWeatherRefreshing.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val alarms: StateFlow<List<AlarmItem>> = alarmDao.getAllAlarms()
        .onEach { _isLoading.value = false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val nextAlarm: StateFlow<AlarmItem?> = alarms.map { alarmList ->
        val nowMs = System.currentTimeMillis()
        val activeAlarms = alarmList.filter { it.isEnabled && it.calculateNextCalendar().timeInMillis > nowMs }
        if (activeAlarms.isEmpty()) return@map null

        activeAlarms.minByOrNull { it.calculateNextCalendar().timeInMillis }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun getCurrentWeather(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            _isWeatherRefreshing.value = true
            try {
                _weatherInfo.value = WeatherRepository.fetchCurrentWeather(
                    getApplication(),
                    forceRefresh = forceRefresh
                )
                SnoozeControlWidgetUpdater.refreshAsync(getApplication())
            } finally {
                _isWeatherRefreshing.value = false
            }
        }
    }

    init {
        getCurrentWeather()
        viewModelScope.launch {
            nextAlarm.collect { alarm ->
                UpcomingAlarmNotificationManager.updateUpcomingAlarmNotification(
                    getApplication(),
                    alarm
                )
            }
        }
    }

    private var recentlyDeletedAlarm: AlarmItem? = null

    fun toggleAlarm(context: Context, alarmId: Int) {
        viewModelScope.launch {
            val alarm = alarms.value.find { it.id == alarmId } ?: return@launch
            val newEnabled = !alarm.isEnabled
            val updatedAlarm = alarm.copy(
                isEnabled = newEnabled,
                skippedOccurrenceMillis = if (newEnabled) null else alarm.skippedOccurrenceMillis
            )
            alarmDao.updateAlarm(updatedAlarm)

            if (updatedAlarm.isEnabled) {
                scheduler.schedule(updatedAlarm)
            } else {
                scheduler.cancel(updatedAlarm)
            }
            UpcomingAlarmNotificationManager.refreshUpcomingNotification(getApplication())
        }
    }

    fun deleteAlarm(context: Context, alarm: AlarmItem) {
        viewModelScope.launch {
            recentlyDeletedAlarm = alarm
            alarmDao.deleteAlarm(alarm)
            scheduler.cancel(alarm)
            UpcomingAlarmNotificationManager.refreshUpcomingNotification(getApplication())
        }
    }

    fun undoDelete(context: Context) {
        recentlyDeletedAlarm?.let { alarm ->
            viewModelScope.launch {
                val id = alarmDao.insertAlarm(alarm.copy(id = 0))
                val restoredAlarm = alarm.copy(id = id.toInt())
                if (restoredAlarm.isEnabled) {
                    scheduler.schedule(restoredAlarm)
                }
                UpcomingAlarmNotificationManager.refreshUpcomingNotification(getApplication())
                recentlyDeletedAlarm = null
            }
        }
    }
}
