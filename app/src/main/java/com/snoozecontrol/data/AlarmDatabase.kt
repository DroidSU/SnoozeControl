package com.snoozecontrol.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.snoozecontrol.model.AlarmCalendarLinkEntity
import com.snoozecontrol.model.AlarmItem
import com.snoozecontrol.model.AlarmTaskLinkEntity
import com.snoozecontrol.model.CalendarSourceEntity
import com.snoozecontrol.model.TaskCompletionEntity
import com.snoozecontrol.model.TaskEntity

@Database(
    entities = [
        AlarmItem::class,
        CalendarSourceEntity::class,
        TaskEntity::class,
        TaskCompletionEntity::class,
        AlarmTaskLinkEntity::class,
        AlarmCalendarLinkEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: AlarmDatabase? = null

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN skippedOccurrenceMillis INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS calendar_sources (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        importedAtMillis INTEGER NOT NULL,
                        eventCount INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sourceId INTEGER,
                        uid TEXT,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        location TEXT,
                        startDateIso TEXT NOT NULL,
                        endDateIso TEXT NOT NULL,
                        startTimeMinutes INTEGER,
                        endTimeMinutes INTEGER,
                        isAllDay INTEGER NOT NULL,
                        rrule TEXT,
                        exdatesIso TEXT NOT NULL,
                        isManual INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        FOREIGN KEY(sourceId) REFERENCES calendar_sources(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_sourceId ON tasks (sourceId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS task_completions (
                        taskId INTEGER NOT NULL,
                        occurrenceDateIso TEXT NOT NULL,
                        completedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(taskId, occurrenceDateIso),
                        FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_completions_taskId ON task_completions (taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_completions_occurrenceDateIso ON task_completions (occurrenceDateIso)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS alarm_task_links (
                        alarmId INTEGER NOT NULL,
                        taskId INTEGER NOT NULL,
                        PRIMARY KEY(alarmId, taskId),
                        FOREIGN KEY(alarmId) REFERENCES alarms(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_alarm_task_links_alarmId ON alarm_task_links (alarmId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_alarm_task_links_taskId ON alarm_task_links (taskId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS alarm_calendar_links (
                        alarmId INTEGER NOT NULL,
                        sourceId INTEGER NOT NULL,
                        PRIMARY KEY(alarmId, sourceId),
                        FOREIGN KEY(alarmId) REFERENCES alarms(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(sourceId) REFERENCES calendar_sources(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_alarm_calendar_links_alarmId ON alarm_calendar_links (alarmId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_alarm_calendar_links_sourceId ON alarm_calendar_links (sourceId)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN category TEXT NOT NULL DEFAULT 'GENERAL'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN priority TEXT NOT NULL DEFAULT 'MEDIUM'")
            }
        }

        fun getDatabase(context: Context): AlarmDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlarmDatabase::class.java,
                    "alarm_database"
                )
                    .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
