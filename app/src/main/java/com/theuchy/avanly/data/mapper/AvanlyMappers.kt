package com.theuchy.avanly.data.mapper

import com.theuchy.avanly.data.local.entity.AgendaEventEntity
import com.theuchy.avanly.data.local.entity.DashboardMetricsTuple
import com.theuchy.avanly.data.local.entity.ProjectAttachmentEntity
import com.theuchy.avanly.data.local.entity.ProjectEntity
import com.theuchy.avanly.data.local.entity.ProjectWithStatsTuple
import com.theuchy.avanly.data.local.entity.ReminderEntity
import com.theuchy.avanly.data.local.entity.TaskEntity
import com.theuchy.avanly.data.local.entity.TaskWithProjectTuple
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectAttachment
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem

fun ProjectEntity.toDomain(): Project = Project(
    id = id,
    name = name,
    description = description,
    colorHex = colorHex,
    iconKey = iconKey,
    priority = priority,
    startDate = startDate,
    endDate = endDate,
    status = status,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Project.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    name = name,
    description = description,
    colorHex = colorHex,
    iconKey = iconKey,
    priority = priority,
    startDate = startDate,
    endDate = endDate,
    status = status,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ProjectWithStatsTuple.toDomain(): ProjectWithStats = ProjectWithStats(
    project = project.toDomain(),
    totalTasks = totalTasks,
    completedTasks = completedTasks,
    inProgressTasks = inProgressTasks,
    pendingTasks = pendingTasks,
    attachmentsCount = attachmentsCount
)

fun DashboardMetricsTuple.toDomain(): DashboardStats = DashboardStats(
    activeProjectsCount = activeProjectsCount,
    totalProjectsCount = totalProjectsCount,
    completedProjectsCount = completedProjectsCount,
    totalTasksCount = totalTasksCount,
    completedTasksCount = completedTasksCount,
    inProgressTasksCount = inProgressTasksCount,
    pendingTasksCount = pendingTasksCount,
    todayEventsCount = todayEventsCount,
    totalEventsCount = totalEventsCount,
    upcomingRemindersCount = upcomingRemindersCount,
    urgentTasksCount = urgentTasksCount,
    overdueTasksCount = overdueTasksCount
)

fun ProjectAttachmentEntity.toDomain(): ProjectAttachment = ProjectAttachment(
    id = id,
    projectId = projectId,
    name = name,
    uri = uri,
    mimeType = mimeType,
    createdAt = createdAt
)

fun ProjectAttachment.toEntity(): ProjectAttachmentEntity = ProjectAttachmentEntity(
    id = id,
    projectId = projectId,
    name = name,
    uri = uri,
    mimeType = mimeType,
    createdAt = createdAt
)

fun TaskEntity.toDomain(projectName: String? = null): TaskItem = TaskItem(
    id = id,
    projectId = projectId,
    projectName = projectName,
    title = title,
    description = description,
    priority = priority,
    status = status,
    dueDate = dueDate,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TaskWithProjectTuple.toDomain(): TaskItem = task.toDomain(projectName = projectName)

fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    projectId = projectId,
    title = title,
    description = description,
    priority = priority,
    status = status,
    dueDate = dueDate,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun AgendaEventEntity.toDomain(): AgendaEvent = AgendaEvent(
    id = id,
    title = title,
    description = description,
    startDateTime = startDateTime,
    endDateTime = endDateTime,
    eventType = eventType,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun AgendaEvent.toEntity(): AgendaEventEntity = AgendaEventEntity(
    id = id,
    title = title,
    description = description,
    startDateTime = startDateTime,
    endDateTime = endDateTime,
    eventType = eventType,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ReminderEntity.toDomain(): Reminder = Reminder(
    id = id,
    taskId = taskId,
    eventId = eventId,
    title = title,
    description = description,
    reminderDateTime = reminderDateTime,
    repeatMode = repeatMode,
    repeatIntervalMinutes = repeatIntervalMinutes,
    repeatUntilMillis = repeatUntilMillis,
    maxOccurrences = maxOccurrences,
    occurrencesCompleted = occurrencesCompleted,
    isEnabled = isEnabled,
    createdAt = createdAt
)

fun Reminder.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    taskId = taskId,
    eventId = eventId,
    title = title,
    description = description,
    reminderDateTime = reminderDateTime,
    repeatMode = repeatMode,
    repeatIntervalMinutes = repeatIntervalMinutes,
    repeatUntilMillis = repeatUntilMillis,
    maxOccurrences = maxOccurrences,
    occurrencesCompleted = occurrencesCompleted,
    isEnabled = isEnabled,
    createdAt = createdAt
)
