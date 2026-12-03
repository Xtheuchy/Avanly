package com.theuchy.avanly.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.theuchy.avanly.data.local.dao.AgendaEventDao
import com.theuchy.avanly.data.local.dao.ProjectDao
import com.theuchy.avanly.data.local.dao.ReminderDao
import com.theuchy.avanly.data.local.dao.TaskDao
import com.theuchy.avanly.data.local.entity.AgendaEventEntity
import com.theuchy.avanly.data.local.entity.ProjectAttachmentEntity
import com.theuchy.avanly.data.local.entity.ProjectEntity
import com.theuchy.avanly.data.local.entity.ReminderEntity
import com.theuchy.avanly.data.local.entity.TaskEntity

@Database(
    entities = [
        ProjectEntity::class,
        ProjectAttachmentEntity::class,
        TaskEntity::class,
        AgendaEventEntity::class,
        ReminderEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(AvanlyTypeConverters::class)
abstract class AvanlyDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun agendaEventDao(): AgendaEventDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        const val DATABASE_NAME = "avanly_database.db"

        fun create(context: Context): AvanlyDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AvanlyDatabase::class.java,
                DATABASE_NAME
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(*AvanlyMigrations.ALL)
                .addCallback(SqlitePerformanceCallback)
                .build()
        }

        private object SqlitePerformanceCallback : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA synchronous = NORMAL")
                db.execSQL("PRAGMA temp_store = MEMORY")
                db.execSQL("PRAGMA cache_size = -8000")
                db.execSQL("PRAGMA foreign_keys = ON")
            }
        }
    }
}

object AvanlyMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP INDEX IF EXISTS `index_projects_status`")
            db.execSQL("DROP INDEX IF EXISTS `index_projects_updated_at`")
            db.execSQL("DROP INDEX IF EXISTS `index_project_attachments_project_id`")
            db.execSQL("DROP INDEX IF EXISTS `index_tasks_project_id`")
            db.execSQL("DROP INDEX IF EXISTS `index_tasks_status`")
            db.execSQL("DROP INDEX IF EXISTS `index_tasks_due_date`")
            db.execSQL("DROP INDEX IF EXISTS `index_tasks_priority`")
            db.execSQL("DROP INDEX IF EXISTS `index_agenda_events_start_date_time`")
            db.execSQL("DROP INDEX IF EXISTS `index_agenda_events_event_type`")
            db.execSQL("DROP INDEX IF EXISTS `index_reminders_task_id`")
            db.execSQL("DROP INDEX IF EXISTS `index_reminders_event_id`")
            db.execSQL("DROP INDEX IF EXISTS `index_reminders_reminder_date_time`")
            db.execSQL("DROP INDEX IF EXISTS `index_reminders_is_enabled`")

            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_projects_status_updated` ON `projects` (`status`, `updated_at`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_projects_updated_at` ON `projects` (`updated_at`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_projects_end_date` ON `projects` (`end_date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_attachments_project_created` ON `project_attachments` (`project_id`, `created_at`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_project_status_due` ON `tasks` (`project_id`, `status`, `due_date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_status_due_updated` ON `tasks` (`status`, `due_date`, `updated_at`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_status_priority` ON `tasks` (`status`, `priority`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_due_date` ON `tasks` (`due_date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_events_start_datetime` ON `agenda_events` (`start_date_time`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_events_type_start` ON `agenda_events` (`event_type`, `start_date_time`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_reminders_enabled_datetime` ON `reminders` (`is_enabled`, `reminder_date_time`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_reminders_task_id` ON `reminders` (`task_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_reminders_event_id` ON `reminders` (`event_id`)")
        }
    }

    /**
     * Migration 2 -> 3: Adds recurring reminder scheduling columns (`repeat_mode`,
     * `repeat_interval_minutes`, `repeat_until_millis`, `max_occurrences`, `occurrences_completed`).
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `reminders` ADD COLUMN `repeat_mode` TEXT NOT NULL DEFAULT 'ONCE'")
            db.execSQL("ALTER TABLE `reminders` ADD COLUMN `repeat_interval_minutes` INTEGER NOT NULL DEFAULT 60")
            db.execSQL("ALTER TABLE `reminders` ADD COLUMN `repeat_until_millis` INTEGER")
            db.execSQL("ALTER TABLE `reminders` ADD COLUMN `max_occurrences` INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE `reminders` ADD COLUMN `occurrences_completed` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
}
