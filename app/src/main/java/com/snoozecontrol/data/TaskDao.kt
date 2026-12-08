package com.snoozecontrol.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.snoozecontrol.model.AlarmCalendarLinkEntity
import com.snoozecontrol.model.AlarmTaskLinkEntity
import com.snoozecontrol.model.CalendarSourceEntity
import com.snoozecontrol.model.TaskCompletionEntity
import com.snoozecontrol.model.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM calendar_sources ORDER BY importedAtMillis DESC")
    fun observeCalendarSources(): Flow<List<CalendarSourceEntity>>

    @Query("SELECT * FROM calendar_sources ORDER BY importedAtMillis DESC")
    suspend fun getAllCalendarSources(): List<CalendarSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarSource(source: CalendarSourceEntity): Long

    @Query("DELETE FROM calendar_sources WHERE id = :sourceId")
    suspend fun deleteCalendarSource(sourceId: Long)

    @Query("DELETE FROM calendar_sources")
    suspend fun deleteAllCalendarSources()

    @Query("SELECT * FROM tasks ORDER BY isAllDay DESC, startTimeMinutes ASC, id ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY isAllDay DESC, startTimeMinutes ASC, id ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long>

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("SELECT * FROM task_completions WHERE occurrenceDateIso = :dateIso")
    fun observeCompletionsForDate(dateIso: String): Flow<List<TaskCompletionEntity>>

    @Query("SELECT * FROM task_completions WHERE occurrenceDateIso = :dateIso")
    suspend fun getCompletionsForDate(dateIso: String): List<TaskCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: TaskCompletionEntity)

    @Query("DELETE FROM task_completions WHERE taskId = :taskId AND occurrenceDateIso = :dateIso")
    suspend fun deleteCompletion(taskId: Long, dateIso: String)

    @Query("SELECT * FROM alarm_task_links")
    fun observeAllAlarmTaskLinks(): Flow<List<AlarmTaskLinkEntity>>

    @Query("SELECT * FROM alarm_calendar_links")
    fun observeAllAlarmCalendarLinks(): Flow<List<AlarmCalendarLinkEntity>>

    @Query("SELECT taskId FROM alarm_task_links WHERE alarmId = :alarmId")
    suspend fun getLinkedTaskIdsForAlarm(alarmId: Int): List<Long>

    @Query("SELECT sourceId FROM alarm_calendar_links WHERE alarmId = :alarmId")
    suspend fun getLinkedCalendarIdsForAlarm(alarmId: Int): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlarmTaskLinks(links: List<AlarmTaskLinkEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlarmCalendarLinks(links: List<AlarmCalendarLinkEntity>)

    @Query("DELETE FROM alarm_task_links WHERE alarmId = :alarmId")
    suspend fun clearAlarmTaskLinks(alarmId: Int)

    @Query("DELETE FROM alarm_calendar_links WHERE alarmId = :alarmId")
    suspend fun clearAlarmCalendarLinks(alarmId: Int)

    @Query("DELETE FROM alarm_task_links WHERE taskId = :taskId")
    suspend fun clearLinksForTask(taskId: Long)

    @Query("DELETE FROM alarm_calendar_links WHERE sourceId = :sourceId")
    suspend fun clearLinksForCalendar(sourceId: Long)

    @Transaction
    suspend fun replaceLinksForAlarm(
        alarmId: Int,
        taskIds: Set<Long>,
        calendarSourceIds: Set<Long>
    ) {
        clearAlarmTaskLinks(alarmId)
        clearAlarmCalendarLinks(alarmId)
        if (taskIds.isNotEmpty()) {
            insertAlarmTaskLinks(taskIds.map { AlarmTaskLinkEntity(alarmId, it) })
        }
        if (calendarSourceIds.isNotEmpty()) {
            insertAlarmCalendarLinks(calendarSourceIds.map { AlarmCalendarLinkEntity(alarmId, it) })
        }
    }

    @Transaction
    suspend fun replaceLinksForTask(taskId: Long, alarmIds: Set<Int>) {
        clearLinksForTask(taskId)
        if (alarmIds.isNotEmpty()) {
            insertAlarmTaskLinks(alarmIds.map { AlarmTaskLinkEntity(it, taskId) })
        }
    }

    @Transaction
    suspend fun replaceLinksForCalendar(sourceId: Long, alarmIds: Set<Int>) {
        clearLinksForCalendar(sourceId)
        if (alarmIds.isNotEmpty()) {
            insertAlarmCalendarLinks(alarmIds.map { AlarmCalendarLinkEntity(it, sourceId) })
        }
    }
}
