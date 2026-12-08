package com.snoozecontrol.data

import androidx.room.withTransaction
import com.snoozecontrol.model.AlarmCalendarLinkEntity
import com.snoozecontrol.model.AlarmTaskLinkEntity
import com.snoozecontrol.model.AlarmTasksSnapshot
import com.snoozecontrol.model.CalendarSourceEntity
import com.snoozecontrol.model.DailyTaskItem
import com.snoozecontrol.model.TaskCategory
import com.snoozecontrol.model.TaskCompletionEntity
import com.snoozecontrol.model.TaskEntity
import com.snoozecontrol.model.TaskPriority
import com.snoozecontrol.model.TaskRepeatRule
import com.snoozecontrol.util.IcsParser
import com.snoozecontrol.util.TaskRecurrenceExpander
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class IcsImportResult(
    val sourceId: Long,
    val calendarName: String,
    val importedCount: Int
)

@Singleton
class TaskRepository @Inject constructor(
    private val database: AlarmDatabase,
    private val taskDao: TaskDao
) {

    fun observeCalendarSources(): Flow<List<CalendarSourceEntity>> =
        taskDao.observeCalendarSources()

    fun observeAllAlarmCalendarLinks(): Flow<List<AlarmCalendarLinkEntity>> =
        taskDao.observeAllAlarmCalendarLinks()

    fun observeAllAlarmTaskLinks(): Flow<List<AlarmTaskLinkEntity>> =
        taskDao.observeAllAlarmTaskLinks()

    fun observeAllTasksRaw(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    fun observeTaskDatesInRange(startDate: LocalDate, endDate: LocalDate): Flow<Set<LocalDate>> {
        return taskDao.observeAllTasks().map { tasks ->
            val dates = mutableSetOf<LocalDate>()
            var cursor = startDate
            while (!cursor.isAfter(endDate)) {
                val date = cursor
                if (tasks.any { occursOnDate(it, date) }) {
                    dates.add(date)
                }
                cursor = cursor.plusDays(1)
            }
            dates
        }
    }

    fun observeTasksForDate(date: LocalDate): Flow<List<DailyTaskItem>> {
        val dateIso = date.toString()
        return combine(
            taskDao.observeAllTasks(),
            taskDao.observeCalendarSources(),
            taskDao.observeCompletionsForDate(dateIso),
            taskDao.observeAllAlarmTaskLinks(),
            taskDao.observeAllAlarmCalendarLinks()
        ) { tasks, sources, completions, taskLinks, calendarLinks ->
            val sourceMap = sources.associateBy { it.id }
            val completedIds = completions.map { it.taskId }.toSet()
            val taskAlarmMap = taskLinks.groupBy({ it.taskId }, { it.alarmId })
            val calendarAlarmMap = calendarLinks.groupBy({ it.sourceId }, { it.alarmId })

            tasks.filter { task ->
                occursOnDate(task, date)
            }.map { task ->
                val directAlarms = taskAlarmMap[task.id].orEmpty()
                val sourceAlarms = task.sourceId?.let { calendarAlarmMap[it].orEmpty() }.orEmpty()
                DailyTaskItem(
                    id = task.id,
                    sourceId = task.sourceId,
                    sourceName = task.sourceId?.let { sourceMap[it]?.name },
                    title = task.title,
                    description = task.description,
                    location = task.location,
                    occurrenceDate = date,
                    startTimeMinutes = task.startTimeMinutes,
                    endTimeMinutes = task.endTimeMinutes,
                    isAllDay = task.isAllDay,
                    isManual = task.isManual,
                    isCompleted = task.id in completedIds,
                    linkedAlarmIds = (directAlarms + sourceAlarms).toSet(),
                    category = TaskCategory.fromName(task.category),
                    priority = TaskPriority.fromName(task.priority),
                    rrule = task.rrule
                )
            }.sortedWith(
                compareBy<DailyTaskItem>(
                    { it.isCompleted },
                    { it.isAllDay },
                    { -it.priority.sortWeight },
                    { it.startTimeMinutes ?: Int.MAX_VALUE },
                    { it.title.lowercase(Locale.getDefault()) }
                )
            )
        }
    }

    suspend fun getTasksForAlarmOnDate(
        alarmId: Int,
        date: LocalDate = LocalDate.now()
    ): AlarmTasksSnapshot {
        val dateIso = date.toString()
        val allTasks = taskDao.getAllTasks()
        val sources = taskDao.getAllCalendarSources().associateBy { it.id }
        val completedIds = taskDao.getCompletionsForDate(dateIso).map { it.taskId }.toSet()

        val todaysTasks = allTasks.filter { occursOnDate(it, date) }
        if (todaysTasks.isEmpty() && alarmId == -1) {
            return AlarmTasksSnapshot(emptyList(), isExplicitlyLinked = false)
        }

        val linkedTaskIds =
            if (alarmId != -1) taskDao.getLinkedTaskIdsForAlarm(alarmId).toSet() else emptySet()
        val linkedCalendarIds =
            if (alarmId != -1) taskDao.getLinkedCalendarIdsForAlarm(alarmId).toSet() else emptySet()
        val hasExplicitLinks = linkedTaskIds.isNotEmpty() || linkedCalendarIds.isNotEmpty()

        val selectedEntities = if (hasExplicitLinks) {
            todaysTasks.filter { task ->
                task.id in linkedTaskIds || (task.sourceId != null && task.sourceId in linkedCalendarIds)
            }
        } else {
            todaysTasks
        }

        val items = selectedEntities.map { task ->
            DailyTaskItem(
                id = task.id,
                sourceId = task.sourceId,
                sourceName = task.sourceId?.let { sources[it]?.name },
                title = task.title,
                description = task.description,
                location = task.location,
                occurrenceDate = date,
                startTimeMinutes = task.startTimeMinutes,
                endTimeMinutes = task.endTimeMinutes,
                isAllDay = task.isAllDay,
                isManual = task.isManual,
                isCompleted = task.id in completedIds,
                linkedAlarmIds = if (alarmId != -1 && hasExplicitLinks) setOf(alarmId) else emptySet(),
                category = TaskCategory.fromName(task.category),
                priority = TaskPriority.fromName(task.priority),
                rrule = task.rrule
            )
        }.sortedWith(
            compareBy<DailyTaskItem>(
                { it.isCompleted },
                { it.isAllDay },
                { -it.priority.sortWeight },
                { it.startTimeMinutes ?: Int.MAX_VALUE },
                { it.title.lowercase(Locale.getDefault()) }
            )
        )

        return AlarmTasksSnapshot(
            tasks = items,
            isExplicitlyLinked = hasExplicitLinks
        )
    }

    suspend fun hasAnyCalendarSources(): Boolean {
        return taskDao.getAllCalendarSources().isNotEmpty()
    }

    suspend fun importIcsContent(
        icsContent: String,
        fileName: String,
        replaceExisting: Boolean
    ): IcsImportResult {
        val parsed = IcsParser.parse(icsContent)
        if (parsed.events.isEmpty()) {
            throw IllegalArgumentException("No calendar events found in $fileName")
        }

        val displayName = parsed.name
            ?: fileName.substringBeforeLast('.').replace('_', ' ').ifBlank { "Imported Schedule" }

        return database.withTransaction {
            if (replaceExisting) {
                taskDao.deleteAllCalendarSources()
            }

            val sourceId = taskDao.insertCalendarSource(
                CalendarSourceEntity(
                    name = displayName,
                    fileName = fileName,
                    importedAtMillis = System.currentTimeMillis(),
                    eventCount = parsed.events.size
                )
            )

            val taskEntities = parsed.events.map { event ->
                val inferredCategory = inferCategoryFromText(
                    "${event.title} ${event.description} $displayName"
                )
                TaskEntity(
                    sourceId = sourceId,
                    uid = event.uid,
                    title = event.title,
                    description = event.description,
                    location = event.location,
                    startDateIso = event.startDate.toString(),
                    endDateIso = event.endDate.toString(),
                    startTimeMinutes = event.startTimeMinutes,
                    endTimeMinutes = event.endTimeMinutes,
                    isAllDay = event.isAllDay,
                    rrule = event.rrule,
                    exdatesIso = event.exdates.joinToString(",") { it.toString() },
                    isManual = false,
                    category = inferredCategory.name,
                    priority = TaskPriority.MEDIUM.name
                )
            }
            taskDao.insertTasks(taskEntities)

            IcsImportResult(
                sourceId = sourceId,
                calendarName = displayName,
                importedCount = taskEntities.size
            )
        }
    }

    suspend fun saveManualTask(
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
    ): Long {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val dateIso = date.toString()

        return database.withTransaction {
            val existing = if (taskId != null && taskId != 0L) taskDao.getTaskById(taskId) else null
            val entity = TaskEntity(
                id = existing?.id ?: 0L,
                sourceId = null,
                uid = null,
                title = cleanTitle,
                description = cleanDesc,
                location = existing?.location,
                startDateIso = dateIso,
                endDateIso = dateIso,
                startTimeMinutes = if (isAllDay) null else startTimeMinutes,
                endTimeMinutes = if (isAllDay) null else endTimeMinutes,
                isAllDay = isAllDay,
                rrule = repeatRule.toRRule(),
                exdatesIso = existing?.exdatesIso.orEmpty(),
                isManual = true,
                category = category.name,
                priority = priority.name,
                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
            )
            val savedId = if (existing == null) {
                taskDao.insertTask(entity)
            } else {
                taskDao.updateTask(entity)
                existing.id
            }
            taskDao.replaceLinksForTask(savedId, linkedAlarmIds)
            savedId
        }
    }

    suspend fun skipTaskOccurrence(taskId: Long, date: LocalDate) {
        val task = taskDao.getTaskById(taskId) ?: return
        val dateIso = date.toString()
        val existingExdates = task.exdatesIso
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        if (existingExdates.add(dateIso)) {
            taskDao.updateTask(
                task.copy(exdatesIso = existingExdates.sorted().joinToString(","))
            )
        }
    }

    suspend fun setTaskCompleted(taskId: Long, date: LocalDate, completed: Boolean) {
        val dateIso = date.toString()
        if (completed) {
            taskDao.insertCompletion(
                TaskCompletionEntity(
                    taskId = taskId,
                    occurrenceDateIso = dateIso
                )
            )
        } else {
            taskDao.deleteCompletion(taskId = taskId, dateIso = dateIso)
        }
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
    }

    suspend fun deleteCalendarSource(sourceId: Long) {
        taskDao.deleteCalendarSource(sourceId)
    }

    suspend fun updateTaskAlarmLinks(taskId: Long, alarmIds: Set<Int>) {
        taskDao.replaceLinksForTask(taskId, alarmIds)
    }

    suspend fun updateCalendarAlarmLinks(sourceId: Long, alarmIds: Set<Int>) {
        taskDao.replaceLinksForCalendar(sourceId, alarmIds)
    }

    suspend fun getLinksForAlarm(alarmId: Int): Pair<Set<Long>, Set<Long>> {
        if (alarmId == -1) return emptySet<Long>() to emptySet()
        val taskIds = taskDao.getLinkedTaskIdsForAlarm(alarmId).toSet()
        val calendarIds = taskDao.getLinkedCalendarIdsForAlarm(alarmId).toSet()
        return taskIds to calendarIds
    }

    suspend fun replaceLinksForAlarm(
        alarmId: Int,
        taskIds: Set<Long>,
        calendarSourceIds: Set<Long>
    ) {
        taskDao.replaceLinksForAlarm(alarmId, taskIds, calendarSourceIds)
    }

    private fun occursOnDate(task: TaskEntity, targetDate: LocalDate): Boolean {
        val startDate =
            runCatching { LocalDate.parse(task.startDateIso) }.getOrNull() ?: return false
        val endDate = runCatching { LocalDate.parse(task.endDateIso) }.getOrNull() ?: startDate
        val exdates = if (task.exdatesIso.isBlank()) {
            emptySet()
        } else {
            task.exdatesIso.split(',')
                .mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }.toSet()
        }
        return TaskRecurrenceExpander.occursOnDate(
            startDate = startDate,
            endDate = endDate,
            rrule = task.rrule,
            exdates = exdates,
            targetDate = targetDate
        )
    }

    private fun inferCategoryFromText(text: String): TaskCategory {
        val lower = text.lowercase(Locale.US)
        return when {
            listOf(
                "workout",
                "squat",
                "bench",
                "deadlift",
                "gym",
                "cardio",
                "run ",
                "running",
                "yoga",
                "powerlifting"
            )
                .any { it in lower } -> TaskCategory.FITNESS

            listOf(
                "standup",
                "meeting",
                "sprint",
                "sync",
                "review",
                "deadline",
                "client",
                "project",
                "office",
                "deploy"
            )
                .any { it in lower } -> TaskCategory.WORK

            listOf(
                "exam",
                "lecture",
                "class",
                "homework",
                "assignment",
                "study",
                "course",
                "quiz",
                "lab "
            )
                .any { it in lower } -> TaskCategory.STUDY

            listOf(
                "doctor",
                "dentist",
                "therapy",
                "medication",
                "vitamin",
                "checkup",
                "clinic",
                "hospital"
            )
                .any { it in lower } -> TaskCategory.HEALTH

            listOf(
                "grocery",
                "groceries",
                "errand",
                "bank",
                "post office",
                "pickup",
                "pick up",
                "shopping"
            )
                .any { it in lower } -> TaskCategory.ERRANDS

            else -> TaskCategory.GENERAL
        }
    }
}
