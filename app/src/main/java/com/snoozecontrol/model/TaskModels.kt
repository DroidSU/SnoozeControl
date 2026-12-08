package com.snoozecontrol.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class TaskCategory(val label: String) {
    GENERAL("General"),
    WORK("Work"),
    PERSONAL("Personal"),
    ERRANDS("Errands"),
    STUDY("Study"),
    HEALTH("Health"),
    FITNESS("Fitness");

    companion object {
        fun fromName(raw: String?): TaskCategory {
            if (raw.isNullOrBlank()) return GENERAL
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: GENERAL
        }
    }
}

enum class TaskPriority(val label: String, val sortWeight: Int) {
    LOW("Low", 0),
    MEDIUM("Medium", 1),
    HIGH("High", 2);

    companion object {
        fun fromName(raw: String?): TaskPriority {
            if (raw.isNullOrBlank()) return MEDIUM
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: MEDIUM
        }
    }
}

enum class TaskRepeatRule(val label: String, val shortLabel: String) {
    ONCE("Once", "Once"),
    DAILY("Every day", "Daily"),
    WEEKDAYS("Weekdays", "Weekdays"),
    WEEKLY("Weekly", "Weekly"),
    MONTHLY("Monthly", "Monthly");

    fun toRRule(): String? {
        return when (this) {
            ONCE -> null
            DAILY -> "FREQ=DAILY"
            WEEKDAYS -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
            WEEKLY -> "FREQ=WEEKLY"
            MONTHLY -> "FREQ=MONTHLY"
        }
    }

    companion object {
        fun fromRRule(rrule: String?): TaskRepeatRule {
            if (rrule.isNullOrBlank()) return ONCE
            val upper = rrule.uppercase(Locale.US)
            return when {
                upper.contains("FREQ=DAILY") -> DAILY
                upper.contains("FREQ=WEEKLY") && upper.contains("BYDAY=MO,TU,WE,TH,FR") -> WEEKDAYS
                upper.contains("FREQ=WEEKLY") -> WEEKLY
                upper.contains("FREQ=MONTHLY") -> MONTHLY
                else -> ONCE
            }
        }

        fun summaryForRRule(rrule: String?): String? {
            if (rrule.isNullOrBlank()) return null
            val upper = rrule.uppercase(Locale.US)
            return when {
                upper.contains("FREQ=DAILY") -> "Daily"
                upper.contains("FREQ=WEEKLY") && upper.contains("BYDAY=MO,TU,WE,TH,FR") -> "Weekdays"
                upper.contains("FREQ=WEEKLY") -> "Weekly"
                upper.contains("FREQ=MONTHLY") -> "Monthly"
                upper.contains("FREQ=YEARLY") -> "Yearly"
                else -> "Repeating"
            }
        }
    }
}

@Entity(tableName = "calendar_sources")
data class CalendarSourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val fileName: String,
    val importedAtMillis: Long = System.currentTimeMillis(),
    val eventCount: Int = 0
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CalendarSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sourceId")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sourceId: Long? = null,
    val uid: String? = null,
    val title: String,
    val description: String = "",
    val location: String? = null,
    val startDateIso: String,
    val endDateIso: String,
    val startTimeMinutes: Int? = null,
    val endTimeMinutes: Int? = null,
    val isAllDay: Boolean = true,
    val rrule: String? = null,
    val exdatesIso: String = "",
    val isManual: Boolean = false,
    val category: String = TaskCategory.GENERAL.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "task_completions",
    primaryKeys = ["taskId", "occurrenceDateIso"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId"), Index("occurrenceDateIso")]
)
data class TaskCompletionEntity(
    val taskId: Long,
    val occurrenceDateIso: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "alarm_task_links",
    primaryKeys = ["alarmId", "taskId"],
    foreignKeys = [
        ForeignKey(
            entity = AlarmItem::class,
            parentColumns = ["id"],
            childColumns = ["alarmId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("alarmId"), Index("taskId")]
)
data class AlarmTaskLinkEntity(
    val alarmId: Int,
    val taskId: Long
)

@Entity(
    tableName = "alarm_calendar_links",
    primaryKeys = ["alarmId", "sourceId"],
    foreignKeys = [
        ForeignKey(
            entity = AlarmItem::class,
            parentColumns = ["id"],
            childColumns = ["alarmId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CalendarSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("alarmId"), Index("sourceId")]
)
data class AlarmCalendarLinkEntity(
    val alarmId: Int,
    val sourceId: Long
)

data class DailyTaskItem(
    val id: Long,
    val sourceId: Long?,
    val sourceName: String?,
    val title: String,
    val description: String,
    val location: String?,
    val occurrenceDate: LocalDate,
    val startTimeMinutes: Int?,
    val endTimeMinutes: Int?,
    val isAllDay: Boolean,
    val isManual: Boolean,
    val isCompleted: Boolean,
    val linkedAlarmIds: Set<Int>,
    val category: TaskCategory = TaskCategory.GENERAL,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val rrule: String? = null
) {
    val repeatSummary: String?
        get() = TaskRepeatRule.summaryForRRule(rrule)

    fun formattedTimeRange(): String {
        if (isAllDay || startTimeMinutes == null) return "All Day"
        val start = formatMinutes(startTimeMinutes)
        return if (endTimeMinutes != null && endTimeMinutes > startTimeMinutes) {
            "$start – ${formatMinutes(endTimeMinutes)}"
        } else {
            start
        }
    }

    private fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        val time = LocalTime.of(clamped / 60, clamped % 60)
        return time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }
}

data class AlarmTasksSnapshot(
    val tasks: List<DailyTaskItem> = emptyList(),
    val isExplicitlyLinked: Boolean = false
)
