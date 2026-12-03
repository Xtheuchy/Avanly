package com.theuchy.avanly.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.TaskStatus

@Entity(
    tableName = "projects",
    indices = [
        Index(name = "idx_projects_status_updated", value = ["status", "updated_at"]),
        Index(name = "idx_projects_updated_at", value = ["updated_at"]),
        Index(name = "idx_projects_end_date", value = ["end_date"])
    ]
)
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "color_hex")
    val colorHex: Long = 0xFF7C3AED,
    @ColumnInfo(name = "icon_key")
    val iconKey: ProjectIconKey = ProjectIconKey.FOLDER,
    val priority: Priority = Priority.MEDIUM,
    @ColumnInfo(name = "start_date")
    val startDate: Long? = null,
    @ColumnInfo(name = "end_date")
    val endDate: Long? = null,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val notes: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "project_attachments",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(name = "idx_attachments_project_created", value = ["project_id", "created_at"])
    ]
)
data class ProjectAttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "project_id")
    val projectId: Long,
    val name: String,
    val uri: String,
    @ColumnInfo(name = "mime_type")
    val mimeType: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        // Covering index for project stats aggregation & project task lists
        Index(name = "idx_tasks_project_status_due", value = ["project_id", "status", "due_date"]),
        // Composite index for filtered task lists & ordering
        Index(name = "idx_tasks_status_due_updated", value = ["status", "due_date", "updated_at"]),
        // Covering index for urgent/status counts
        Index(name = "idx_tasks_status_priority", value = ["status", "priority"]),
        // Range scan index for calendar / due-date queries
        Index(name = "idx_tasks_due_date", value = ["due_date"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "project_id")
    val projectId: Long? = null,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val status: TaskStatus = TaskStatus.PENDING,
    @ColumnInfo(name = "due_date")
    val dueDate: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "agenda_events",
    indices = [
        Index(name = "idx_events_start_datetime", value = ["start_date_time"]),
        Index(name = "idx_events_type_start", value = ["event_type", "start_date_time"])
    ]
)
data class AgendaEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    @ColumnInfo(name = "start_date_time")
    val startDateTime: Long,
    @ColumnInfo(name = "end_date_time")
    val endDateTime: Long? = null,
    @ColumnInfo(name = "event_type")
    val eventType: AgendaEventType = AgendaEventType.EVENT,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["task_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AgendaEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["event_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(name = "idx_reminders_enabled_datetime", value = ["is_enabled", "reminder_date_time"]),
        Index(name = "idx_reminders_task_id", value = ["task_id"]),
        Index(name = "idx_reminders_event_id", value = ["event_id"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "task_id")
    val taskId: Long? = null,
    @ColumnInfo(name = "event_id")
    val eventId: Long? = null,
    val title: String,
    val description: String = "",
    @ColumnInfo(name = "reminder_date_time")
    val reminderDateTime: Long,
    @ColumnInfo(name = "repeat_mode")
    val repeatMode: ReminderRepeatMode = ReminderRepeatMode.ONCE,
    @ColumnInfo(name = "repeat_interval_minutes")
    val repeatIntervalMinutes: Int = 60,
    @ColumnInfo(name = "repeat_until_millis")
    val repeatUntilMillis: Long? = null,
    @ColumnInfo(name = "max_occurrences")
    val maxOccurrences: Int = 1,
    @ColumnInfo(name = "occurrences_completed")
    val occurrencesCompleted: Int = 0,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

data class ProjectWithStatsTuple(
    @Embedded val project: ProjectEntity,
    @ColumnInfo(name = "total_tasks") val totalTasks: Int,
    @ColumnInfo(name = "completed_tasks") val completedTasks: Int,
    @ColumnInfo(name = "in_progress_tasks") val inProgressTasks: Int,
    @ColumnInfo(name = "pending_tasks") val pendingTasks: Int,
    @ColumnInfo(name = "attachments_count") val attachmentsCount: Int
)

data class TaskWithProjectTuple(
    @Embedded val task: TaskEntity,
    @ColumnInfo(name = "project_name") val projectName: String?
)

data class DashboardMetricsTuple(
    @ColumnInfo(name = "active_projects") val activeProjectsCount: Int,
    @ColumnInfo(name = "total_projects") val totalProjectsCount: Int,
    @ColumnInfo(name = "completed_projects") val completedProjectsCount: Int,
    @ColumnInfo(name = "total_tasks") val totalTasksCount: Int,
    @ColumnInfo(name = "completed_tasks") val completedTasksCount: Int,
    @ColumnInfo(name = "in_progress_tasks") val inProgressTasksCount: Int,
    @ColumnInfo(name = "pending_tasks") val pendingTasksCount: Int,
    @ColumnInfo(name = "urgent_tasks") val urgentTasksCount: Int,
    @ColumnInfo(name = "overdue_tasks") val overdueTasksCount: Int,
    @ColumnInfo(name = "today_events") val todayEventsCount: Int,
    @ColumnInfo(name = "total_events") val totalEventsCount: Int,
    @ColumnInfo(name = "upcoming_reminders") val upcomingRemindersCount: Int
)
