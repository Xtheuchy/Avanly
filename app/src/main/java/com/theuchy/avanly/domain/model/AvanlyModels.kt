package com.theuchy.avanly.domain.model

enum class ProjectStatus(val label: String) {
    ACTIVE("Activos"),
    COMPLETED("Completados"),
    ARCHIVED("Archivados")
}

enum class Priority(val label: String, val sortWeight: Int) {
    LOW("Baja", 1),
    MEDIUM("Media", 2),
    HIGH("Alta", 3),
    URGENT("Urgente", 4)
}

enum class ProjectIconKey(val label: String) {
    CODE("Desarrollo"),
    GAME("Videojuegos"),
    VIDEO("Contenido"),
    FOLDER("General"),
    WORK("Trabajo"),
    BOOK("Estudio"),
    DESIGN("Diseño"),
    STAR("Metas")
}

enum class TaskStatus(val label: String) {
    PENDING("Pendiente"),
    IN_PROGRESS("En progreso"),
    COMPLETED("Completada")
}

enum class AgendaEventType(val label: String) {
    EVENT("Evento"),
    REMINDER("Recordatorio"),
    GOAL("Meta")
}

enum class ReminderRepeatMode(val label: String) {
    ONCE("Una vez"),
    UNTIL_DEADLINE("Hasta fecha límite"),
    COUNT("Por repeticiones")
}

enum class RepeatIntervalPreset(val minutes: Int, val label: String) {
    MIN_15(15, "Cada 15 min"),
    MIN_30(30, "Cada 30 min"),
    HOUR_1(60, "Cada 1 hora"),
    HOUR_3(180, "Cada 3 horas"),
    HOUR_6(360, "Cada 6 horas"),
    HOUR_12(720, "Cada 12 horas"),
    DAY_1(1440, "Cada día"),
    DAY_2(2880, "Cada 2 días"),
    WEEK_1(10080, "Cada semana");

    companion object {
        fun formatInterval(minutes: Int): String {
            entries.firstOrNull { it.minutes == minutes }?.let { return it.label }
            return when {
                minutes >= 1440 && minutes % 1440 == 0 -> "Cada ${minutes / 1440} días"
                minutes >= 60 && minutes % 60 == 0 -> "Cada ${minutes / 60} h"
                else -> "Cada $minutes min"
            }
        }
    }
}

data class Project(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val colorHex: Long = 0xFF7C3AED,
    val iconKey: ProjectIconKey = ProjectIconKey.FOLDER,
    val priority: Priority = Priority.MEDIUM,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ProjectAttachment(
    val id: Long = 0L,
    val projectId: Long,
    val name: String,
    val uri: String,
    val mimeType: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ProjectWithStats(
    val project: Project,
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val inProgressTasks: Int = 0,
    val pendingTasks: Int = 0,
    val attachmentsCount: Int = 0
) {
    val progressPercent: Int
        get() = when {
            totalTasks > 0 -> ((completedTasks * 100f) / totalTasks).toInt().coerceIn(0, 100)
            project.status == ProjectStatus.COMPLETED -> 100
            else -> 0
        }

    val progressFraction: Float
        get() = progressPercent / 100f
}

data class TaskItem(
    val id: Long = 0L,
    val projectId: Long? = null,
    val projectName: String? = null,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val status: TaskStatus = TaskStatus.PENDING,
    val dueDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class AgendaEvent(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val startDateTime: Long,
    val endDateTime: Long? = null,
    val eventType: AgendaEventType = AgendaEventType.EVENT,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Reminder(
    val id: Long = 0L,
    val taskId: Long? = null,
    val eventId: Long? = null,
    val title: String,
    val description: String = "",
    val reminderDateTime: Long,
    val repeatMode: ReminderRepeatMode = ReminderRepeatMode.ONCE,
    val repeatIntervalMinutes: Int = 60,
    val repeatUntilMillis: Long? = null,
    val maxOccurrences: Int = 1,
    val occurrencesCompleted: Int = 0,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * Pushes a reminder forward by [snoozeMinutes] starting from whichever is later:
     * its scheduled [reminderDateTime] (if still in the future) or [nowMillis] (if already triggered).
     */
    fun computeSnoozedDateTime(nowMillis: Long, snoozeMinutes: Int): Long {
        val baseMillis = maxOf(reminderDateTime, nowMillis)
        return baseMillis + snoozeMinutes.coerceAtLeast(1) * 60_000L
    }

    /**
     * Computes the updated [Reminder] state right after a notification triggers at [nowMillis].
     */
    fun advanceAfterTrigger(nowMillis: Long): Reminder {
        val updatedCount = occurrencesCompleted + 1
        val intervalMs = repeatIntervalMinutes.coerceAtLeast(1) * 60_000L

        return when (repeatMode) {
            ReminderRepeatMode.ONCE -> copy(
                occurrencesCompleted = updatedCount,
                isEnabled = false
            )

            ReminderRepeatMode.COUNT -> {
                val targetMax = maxOccurrences.coerceAtLeast(1)
                if (updatedCount >= targetMax) {
                    copy(occurrencesCompleted = updatedCount, isEnabled = false)
                } else {
                    var nextTime = reminderDateTime + intervalMs
                    while (nextTime <= nowMillis) {
                        nextTime += intervalMs
                    }
                    copy(
                        reminderDateTime = nextTime,
                        occurrencesCompleted = updatedCount,
                        isEnabled = true
                    )
                }
            }

            ReminderRepeatMode.UNTIL_DEADLINE -> {
                val limit = repeatUntilMillis
                if (limit == null) {
                    copy(occurrencesCompleted = updatedCount, isEnabled = false)
                } else {
                    var nextTime = reminderDateTime + intervalMs
                    while (nextTime <= nowMillis) {
                        nextTime += intervalMs
                    }
                    if (nextTime <= limit) {
                        copy(
                            reminderDateTime = nextTime,
                            occurrencesCompleted = updatedCount,
                            isEnabled = true
                        )
                    } else {
                        copy(occurrencesCompleted = updatedCount, isEnabled = false)
                    }
                }
            }
        }
    }

    fun recurrenceBadgeText(): String? = when (repeatMode) {
        ReminderRepeatMode.ONCE -> null
        ReminderRepeatMode.COUNT ->
            "${RepeatIntervalPreset.formatInterval(repeatIntervalMinutes)} · ${occurrencesCompleted}/${maxOccurrences.coerceAtLeast(1)} veces"
        ReminderRepeatMode.UNTIL_DEADLINE ->
            "${RepeatIntervalPreset.formatInterval(repeatIntervalMinutes)} (hasta límite)"
    }
}

data class DashboardStats(
    val activeProjectsCount: Int = 0,
    val totalProjectsCount: Int = 0,
    val completedProjectsCount: Int = 0,
    val totalTasksCount: Int = 0,
    val completedTasksCount: Int = 0,
    val inProgressTasksCount: Int = 0,
    val pendingTasksCount: Int = 0,
    val todayEventsCount: Int = 0,
    val totalEventsCount: Int = 0,
    val upcomingRemindersCount: Int = 0,
    val urgentTasksCount: Int = 0,
    val overdueTasksCount: Int = 0
) {
    val overallProgressPercent: Int
        get() = if (totalTasksCount > 0) {
            ((completedTasksCount * 100f) / totalTasksCount).toInt().coerceIn(0, 100)
        } else {
            0
        }
}
