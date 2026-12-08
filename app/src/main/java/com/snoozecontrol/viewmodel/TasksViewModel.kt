package com.snoozecontrol.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snoozecontrol.data.AlarmDao
import com.snoozecontrol.data.TaskRepository
import com.snoozecontrol.model.AlarmCalendarLinkEntity
import com.snoozecontrol.model.AlarmItem
import com.snoozecontrol.model.CalendarSourceEntity
import com.snoozecontrol.model.DailyTaskItem
import com.snoozecontrol.model.TaskCategory
import com.snoozecontrol.model.TaskPriority
import com.snoozecontrol.model.TaskRepeatRule
import com.snoozecontrol.util.IcsParser
import com.snoozecontrol.widget.SnoozeControlWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

enum class TaskStatusFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Done")
}

data class PendingIcsImport(
    val content: String,
    val fileName: String,
    val calendarName: String,
    val eventCount: Int
)

data class TasksUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val tasks: List<DailyTaskItem> = emptyList(),
    val datesWithTasks: Set<LocalDate> = emptySet(),
    val statusFilter: TaskStatusFilter = TaskStatusFilter.ALL,
    val categoryFilter: TaskCategory? = null,
    val calendarSources: List<CalendarSourceEntity> = emptyList(),
    val alarms: List<AlarmItem> = emptyList(),
    val calendarAlarmLinks: Map<Long, Set<Int>> = emptyMap(),
    val pendingIcsImport: PendingIcsImport? = null,
    val isImporting: Boolean = false
) {
    val completedCount: Int
        get() = tasks.count { it.isCompleted }

    val pendingCount: Int
        get() = tasks.count { !it.isCompleted }

    val totalCount: Int
        get() = tasks.size

    val availableCategories: List<TaskCategory>
        get() = tasks.map { it.category }.distinct().sortedBy { it.ordinal }

    val filteredTasks: List<DailyTaskItem>
        get() = tasks.filter { task ->
            val matchesStatus = when (statusFilter) {
                TaskStatusFilter.ALL -> true
                TaskStatusFilter.PENDING -> !task.isCompleted
                TaskStatusFilter.COMPLETED -> task.isCompleted
            }
            val matchesCategory = categoryFilter == null || task.category == categoryFilter
            matchesStatus && matchesCategory
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TasksViewModel @Inject constructor(
    application: Application,
    private val taskRepository: TaskRepository,
    alarmDao: AlarmDao
) : AndroidViewModel(application) {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _statusFilter = MutableStateFlow(TaskStatusFilter.ALL)
    private val _categoryFilter = MutableStateFlow<TaskCategory?>(null)
    private val _pendingIcsImport = MutableStateFlow<PendingIcsImport?>(null)
    private val _isImporting = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val tasksForSelectedDate = _selectedDate.flatMapLatest { date ->
        taskRepository.observeTasksForDate(date)
    }

    private val datesWithTasksInWindow = _selectedDate.flatMapLatest { date ->
        taskRepository.observeTaskDatesInRange(
            startDate = date.minusDays(7),
            endDate = date.plusDays(14)
        )
    }

    val todayRemainingTaskCount: StateFlow<Int> =
        taskRepository.observeTasksForDate(LocalDate.now())
            .combine(_selectedDate) { todayTasks, _ ->
                todayTasks.count { !it.isCompleted }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0
            )

    private val baseDataFlow = combine(
        _selectedDate,
        tasksForSelectedDate,
        datesWithTasksInWindow,
        taskRepository.observeCalendarSources(),
        alarmDao.getAllAlarms(),
        taskRepository.observeAllAlarmCalendarLinks()
    ) { values ->
        val date = values[0] as LocalDate

        @Suppress("UNCHECKED_CAST")
        val tasks = values[1] as List<DailyTaskItem>

        @Suppress("UNCHECKED_CAST")
        val taskDates = values[2] as Set<LocalDate>

        @Suppress("UNCHECKED_CAST")
        val sources = values[3] as List<CalendarSourceEntity>

        @Suppress("UNCHECKED_CAST")
        val alarms = values[4] as List<AlarmItem>

        @Suppress("UNCHECKED_CAST")
        val calLinks = values[5] as List<AlarmCalendarLinkEntity>

        val calLinkMap = calLinks.groupBy({ it.sourceId }, { it.alarmId })
            .mapValues { it.value.toSet() }
        TasksUiState(
            selectedDate = date,
            tasks = tasks,
            datesWithTasks = taskDates,
            calendarSources = sources,
            alarms = alarms,
            calendarAlarmLinks = calLinkMap
        )
    }

    private val filterFlow = combine(
        _statusFilter,
        _categoryFilter,
        _pendingIcsImport,
        _isImporting
    ) { status, category, pending, importing ->
        FilterBundle(status, category, pending, importing)
    }

    val uiState: StateFlow<TasksUiState> = combine(
        baseDataFlow,
        filterFlow
    ) { base, filters ->
        val activeCategory = filters.categoryFilter?.takeIf { cat ->
            base.tasks.any { it.category == cat }
        }
        base.copy(
            statusFilter = filters.statusFilter,
            categoryFilter = activeCategory,
            pendingIcsImport = filters.pendingIcsImport,
            isImporting = filters.isImporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState()
    )

    private data class FilterBundle(
        val statusFilter: TaskStatusFilter,
        val categoryFilter: TaskCategory?,
        val pendingIcsImport: PendingIcsImport?,
        val isImporting: Boolean
    )

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun setStatusFilter(filter: TaskStatusFilter) {
        _statusFilter.value = filter
    }

    fun setCategoryFilter(category: TaskCategory?) {
        _categoryFilter.value = if (_categoryFilter.value == category) null else category
    }

    fun toggleTaskCompletion(task: DailyTaskItem) {
        viewModelScope.launch {
            taskRepository.setTaskCompleted(
                taskId = task.id,
                date = task.occurrenceDate,
                completed = !task.isCompleted
            )
            SnoozeControlWidgetUpdater.refreshAsync(getApplication())
        }
    }

    fun quickAddTask(
        title: String,
        category: TaskCategory = TaskCategory.GENERAL
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val targetDate = _selectedDate.value
        viewModelScope.launch {
            taskRepository.saveManualTask(
                taskId = null,
                title = clean,
                description = "",
                date = targetDate,
                startTimeMinutes = null,
                endTimeMinutes = null,
                isAllDay = true,
                category = category,
                priority = TaskPriority.MEDIUM,
                repeatRule = TaskRepeatRule.ONCE,
                linkedAlarmIds = emptySet()
            )
            _messages.tryEmit("Task added")
            SnoozeControlWidgetUpdater.refreshAsync(getApplication())
        }
    }

    fun saveManualTask(
        taskId: Long? = null,
        title: String,
        description: String,
        date: LocalDate,
        startTimeMinutes: Int?,
        endTimeMinutes: Int?,
        isAllDay: Boolean,
        category: TaskCategory = TaskCategory.GENERAL,
        priority: TaskPriority = TaskPriority.MEDIUM,
        repeatRule: TaskRepeatRule = TaskRepeatRule.ONCE,
        linkedAlarmIds: Set<Int>
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            taskRepository.saveManualTask(
                taskId = taskId,
                title = title,
                description = description,
                date = date,
                startTimeMinutes = startTimeMinutes,
                endTimeMinutes = endTimeMinutes,
                isAllDay = isAllDay,
                category = category,
                priority = priority,
                repeatRule = repeatRule,
                linkedAlarmIds = linkedAlarmIds
            )
            _selectedDate.value = date
            _messages.tryEmit(if (taskId == null) "Task added" else "Task updated")
            SnoozeControlWidgetUpdater.refreshAsync(getApplication())
        }
    }

    fun skipTaskOccurrence(task: DailyTaskItem) {
        viewModelScope.launch {
            taskRepository.skipTaskOccurrence(task.id, task.occurrenceDate)
            _messages.tryEmit("Skipped for this date")
            SnoozeControlWidgetUpdater.refreshAsync(getApplication())
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
            _messages.tryEmit("Task deleted")
            SnoozeControlWidgetUpdater.refreshAsync(getApplication())
        }
    }

    fun updateTaskAlarmLinks(taskId: Long, alarmIds: Set<Int>) {
        viewModelScope.launch {
            taskRepository.updateTaskAlarmLinks(taskId, alarmIds)
        }
    }

    fun updateCalendarAlarmLinks(sourceId: Long, alarmIds: Set<Int>) {
        viewModelScope.launch {
            taskRepository.updateCalendarAlarmLinks(sourceId, alarmIds)
        }
    }

    fun deleteCalendarSource(sourceId: Long) {
        viewModelScope.launch {
            taskRepository.deleteCalendarSource(sourceId)
            _messages.tryEmit("Schedule removed")
            SnoozeControlWidgetUpdater.refreshAsync(getApplication())
        }
    }

    fun handlePickedIcsUri(uri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val app = getApplication<Application>()
                try {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Not all document providers grant persistable permissions; single read still works.
                }

                val fileName = resolveFileName(uri)
                val content = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader()
                        ?.use { it.readText() }
                } ?: throw IllegalStateException("Could not read selected file")

                val parsed = withContext(Dispatchers.Default) {
                    IcsParser.parse(content)
                }
                if (parsed.events.isEmpty()) {
                    _messages.tryEmit("No events found in $fileName")
                    return@launch
                }

                val calendarName = parsed.name
                    ?: fileName.substringBeforeLast('.').replace('_', ' ')
                        .ifBlank { "Imported Schedule" }

                val hasExisting = taskRepository.hasAnyCalendarSources()
                if (hasExisting) {
                    _pendingIcsImport.value = PendingIcsImport(
                        content = content,
                        fileName = fileName,
                        calendarName = calendarName,
                        eventCount = parsed.events.size
                    )
                } else {
                    performImport(content, fileName, replaceExisting = false)
                }
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Failed to import .ics file")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun confirmPendingImport(replaceExisting: Boolean) {
        val pending = _pendingIcsImport.value ?: return
        _pendingIcsImport.value = null
        viewModelScope.launch {
            _isImporting.value = true
            try {
                performImport(pending.content, pending.fileName, replaceExisting)
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Failed to import .ics file")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun dismissPendingImport() {
        _pendingIcsImport.value = null
    }

    private suspend fun performImport(
        content: String,
        fileName: String,
        replaceExisting: Boolean
    ) {
        val result = withContext(Dispatchers.IO) {
            taskRepository.importIcsContent(
                icsContent = content,
                fileName = fileName,
                replaceExisting = replaceExisting
            )
        }
        _messages.tryEmit("Imported ${result.importedCount} events from ${result.calendarName}")
        SnoozeControlWidgetUpdater.refreshAsync(getApplication())
    }

    private fun resolveFileName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "schedule.ics"
    }
}
