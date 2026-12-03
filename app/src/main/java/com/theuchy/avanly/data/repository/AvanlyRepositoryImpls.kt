package com.theuchy.avanly.data.repository

import androidx.room.withTransaction
import com.theuchy.avanly.data.local.AvanlyDatabase
import com.theuchy.avanly.data.local.dao.AgendaEventDao
import com.theuchy.avanly.data.local.dao.ProjectDao
import com.theuchy.avanly.data.local.dao.ReminderDao
import com.theuchy.avanly.data.local.dao.TaskDao
import com.theuchy.avanly.data.local.entity.AgendaEventEntity
import com.theuchy.avanly.data.local.entity.ProjectAttachmentEntity
import com.theuchy.avanly.data.local.entity.ProjectEntity
import com.theuchy.avanly.data.local.entity.ReminderEntity
import com.theuchy.avanly.data.local.entity.TaskEntity
import com.theuchy.avanly.data.mapper.toDomain
import com.theuchy.avanly.data.mapper.toEntity
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectAttachment
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.repository.AgendaEventRepository
import com.theuchy.avanly.domain.repository.BackupRestoreSummary
import com.theuchy.avanly.domain.repository.DataManagementRepository
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class RoomProjectRepository(
    private val projectDao: ProjectDao
) : ProjectRepository {

    override fun observeAllProjectsWithStats(): Flow<List<ProjectWithStats>> =
        projectDao.observeAllProjectsWithStats()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeFilteredProjectsWithStats(
        status: ProjectStatus,
        searchQuery: String
    ): Flow<List<ProjectWithStats>> =
        projectDao.observeFilteredProjectsWithStats(status, searchQuery.trim())
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeRecentActiveProjectsWithStats(limit: Int): Flow<List<ProjectWithStats>> =
        projectDao.observeRecentActiveProjectsWithStats(limit)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeDashboardStats(
        todayStartMillis: Long,
        todayEndMillis: Long,
        nowMillis: Long
    ): Flow<DashboardStats> =
        projectDao.observeDashboardMetrics(todayStartMillis, todayEndMillis, nowMillis)
            .distinctUntilChanged()
            .map { it.toDomain() }
            .flowOn(Dispatchers.Default)

    override fun observeProjectWithStats(projectId: Long): Flow<ProjectWithStats?> =
        projectDao.observeProjectWithStatsById(projectId)
            .distinctUntilChanged()
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    override suspend fun getProjectById(projectId: Long): Project? =
        projectDao.getProjectById(projectId)?.toDomain()

    override suspend fun saveProject(project: Project): Long {
        val now = System.currentTimeMillis()
        return if (project.id == 0L) {
            projectDao.insertProject(project.copy(createdAt = now, updatedAt = now).toEntity())
        } else {
            projectDao.updateProject(project.copy(updatedAt = now).toEntity())
            project.id
        }
    }

    override suspend fun updateProjectStatus(projectId: Long, status: ProjectStatus) {
        projectDao.updateProjectStatus(projectId, status, System.currentTimeMillis())
    }

    override suspend fun updateProjectNotes(projectId: Long, notes: String) {
        projectDao.updateProjectNotes(projectId, notes, System.currentTimeMillis())
    }

    override suspend fun deleteProject(projectId: Long) {
        projectDao.deleteProjectById(projectId)
    }

    override fun observeAttachments(projectId: Long): Flow<List<ProjectAttachment>> =
        projectDao.observeAttachmentsForProject(projectId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun addAttachment(attachment: ProjectAttachment): Long =
        projectDao.insertAttachment(attachment.toEntity())

    override suspend fun deleteAttachment(attachmentId: Long) {
        projectDao.deleteAttachmentById(attachmentId)
    }
}

class RoomTaskRepository(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<TaskItem>> =
        taskDao.observeAllTasksWithProject()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeFilteredTasks(status: TaskStatus?, searchQuery: String): Flow<List<TaskItem>> =
        taskDao.observeFilteredTasksWithProject(
            filterByStatus = if (status == null) 0 else 1,
            status = status ?: TaskStatus.PENDING,
            searchQuery = searchQuery.trim()
        )
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeHomeActivityTasks(
        todayStartMillis: Long,
        todayEndMillis: Long,
        limit: Int
    ): Flow<List<TaskItem>> =
        taskDao.observeHomeActivityTasks(todayStartMillis, todayEndMillis, limit)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeTasksByProject(projectId: Long): Flow<List<TaskItem>> =
        taskDao.observeTasksByProject(projectId)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun getTasksByProjectSnapshot(projectId: Long): List<TaskItem> =
        taskDao.getTasksByProjectSnapshot(projectId).map { it.toDomain() }

    override fun observeTasksInDateRange(startMillis: Long, endMillis: Long): Flow<List<TaskItem>> =
        taskDao.observeTasksInDateRange(startMillis, endMillis)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun getTaskById(taskId: Long): TaskItem? =
        taskDao.getTaskById(taskId)?.toDomain()

    override suspend fun saveTask(task: TaskItem): Long {
        val now = System.currentTimeMillis()
        return if (task.id == 0L) {
            taskDao.insertTask(task.copy(createdAt = now, updatedAt = now).toEntity())
        } else {
            taskDao.updateTask(task.copy(updatedAt = now).toEntity())
            task.id
        }
    }

    override suspend fun updateTaskStatus(taskId: Long, status: TaskStatus) {
        taskDao.updateTaskStatus(taskId, status, System.currentTimeMillis())
    }

    override suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
    }
}

class RoomAgendaEventRepository(
    private val agendaEventDao: AgendaEventDao
) : AgendaEventRepository {

    override fun observeAllEvents(): Flow<List<AgendaEvent>> =
        agendaEventDao.observeAllEvents()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeEventsInRange(startMillis: Long, endMillis: Long): Flow<List<AgendaEvent>> =
        agendaEventDao.observeEventsInRange(startMillis, endMillis)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun getEventById(eventId: Long): AgendaEvent? =
        agendaEventDao.getEventById(eventId)?.toDomain()

    override suspend fun saveEvent(event: AgendaEvent): Long {
        val now = System.currentTimeMillis()
        return if (event.id == 0L) {
            agendaEventDao.insertEvent(event.copy(createdAt = now, updatedAt = now).toEntity())
        } else {
            agendaEventDao.updateEvent(event.copy(updatedAt = now).toEntity())
            event.id
        }
    }

    override suspend fun deleteEvent(eventId: Long) {
        agendaEventDao.deleteEventById(eventId)
    }
}

class RoomReminderRepository(
    private val reminderDao: ReminderDao
) : ReminderRepository {

    override fun observeAllReminders(): Flow<List<Reminder>> =
        reminderDao.observeAllReminders()
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override fun observeUpcomingEnabledReminders(fromMillis: Long, limit: Int): Flow<List<Reminder>> =
        reminderDao.observeUpcomingEnabledReminders(fromMillis, limit)
            .distinctUntilChanged()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    override suspend fun getReminderById(reminderId: Long): Reminder? =
        reminderDao.getReminderById(reminderId)?.toDomain()

    override suspend fun getEnabledRemindersSnapshot(): List<Reminder> =
        reminderDao.getEnabledRemindersSnapshot().map { it.toDomain() }

    override suspend fun saveReminder(reminder: Reminder): Long {
        return if (reminder.id == 0L) {
            reminderDao.insertReminder(reminder.copy(createdAt = System.currentTimeMillis()).toEntity())
        } else {
            reminderDao.updateReminder(reminder.toEntity())
            reminder.id
        }
    }

    override suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean) {
        reminderDao.setReminderEnabled(reminderId, enabled)
    }

    override suspend fun snoozeReminder(reminderId: Long, newDateTimeMillis: Long) {
        reminderDao.snoozeReminder(reminderId, newDateTimeMillis)
    }

    override suspend fun deleteReminder(reminderId: Long) {
        reminderDao.deleteReminderById(reminderId)
    }
}

class RoomDataManagementRepository(
    private val database: AvanlyDatabase
) : DataManagementRepository {

    override suspend fun clearAllLocalData() {
        database.withTransaction {
            database.reminderDao().deleteAllReminders()
            database.agendaEventDao().deleteAllEvents()
            database.taskDao().deleteAllTasks()
            database.projectDao().deleteAllAttachments()
            database.projectDao().deleteAllProjects()
        }
    }

    override suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val projects = database.projectDao().getAllProjectsSnapshot()
        val attachments = database.projectDao().getAllAttachmentsSnapshot()
        val tasks = database.taskDao().getAllTasksSnapshot()
        val events = database.agendaEventDao().getAllEventsSnapshot()
        val reminders = database.reminderDao().getAllRemindersSnapshot()

        val root = JSONObject().apply {
            put("app", "Avanly")
            put("schemaVersion", 3)
            put("exportedAt", System.currentTimeMillis())

            put("projects", JSONArray().apply {
                projects.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("description", p.description)
                        put("colorHex", p.colorHex)
                        put("iconKey", p.iconKey.name)
                        put("priority", p.priority.name)
                        put("startDate", p.startDate ?: JSONObject.NULL)
                        put("endDate", p.endDate ?: JSONObject.NULL)
                        put("status", p.status.name)
                        put("notes", p.notes)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })

            put("attachments", JSONArray().apply {
                attachments.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("projectId", a.projectId)
                        put("name", a.name)
                        put("uri", a.uri)
                        put("mimeType", a.mimeType)
                        put("createdAt", a.createdAt)
                    })
                }
            })

            put("tasks", JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("projectId", t.projectId ?: JSONObject.NULL)
                        put("title", t.title)
                        put("description", t.description)
                        put("priority", t.priority.name)
                        put("status", t.status.name)
                        put("dueDate", t.dueDate ?: JSONObject.NULL)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })

            put("events", JSONArray().apply {
                events.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("description", e.description)
                        put("startDateTime", e.startDateTime)
                        put("endDateTime", e.endDateTime ?: JSONObject.NULL)
                        put("eventType", e.eventType.name)
                        put("createdAt", e.createdAt)
                        put("updatedAt", e.updatedAt)
                    })
                }
            })

            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("taskId", r.taskId ?: JSONObject.NULL)
                        put("eventId", r.eventId ?: JSONObject.NULL)
                        put("title", r.title)
                        put("description", r.description)
                        put("reminderDateTime", r.reminderDateTime)
                        put("repeatMode", r.repeatMode.name)
                        put("repeatIntervalMinutes", r.repeatIntervalMinutes)
                        put("repeatUntilMillis", r.repeatUntilMillis ?: JSONObject.NULL)
                        put("maxOccurrences", r.maxOccurrences)
                        put("occurrencesCompleted", r.occurrencesCompleted)
                        put("isEnabled", r.isEnabled)
                        put("createdAt", r.createdAt)
                    })
                }
            })
        }
        root.toString(2)
    }

    override suspend fun importBackupJson(jsonContent: String): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject(jsonContent)
                if (root.optString("app") != "Avanly") {
                    return@withContext Result.failure(
                        IllegalArgumentException("El archivo no corresponde a una copia de seguridad válida de Avanly.")
                    )
                }

                val projectsArray = root.optJSONArray("projects") ?: JSONArray()
                val attachmentsArray = root.optJSONArray("attachments") ?: JSONArray()
                val tasksArray = root.optJSONArray("tasks") ?: JSONArray()
                val eventsArray = root.optJSONArray("events") ?: JSONArray()
                val remindersArray = root.optJSONArray("reminders") ?: JSONArray()

                val projectEntities = buildList {
                    for (i in 0 until projectsArray.length()) {
                        val o = projectsArray.getJSONObject(i)
                        add(
                            ProjectEntity(
                                id = o.getLong("id"),
                                name = o.getString("name"),
                                description = o.optString("description", ""),
                                colorHex = o.optLong("colorHex", 0xFF7C3AED),
                                iconKey = ProjectIconKey.entries.firstOrNull { it.name == o.optString("iconKey") }
                                    ?: ProjectIconKey.FOLDER,
                                priority = Priority.entries.firstOrNull { it.name == o.optString("priority") }
                                    ?: Priority.MEDIUM,
                                startDate = if (o.isNull("startDate")) null else o.getLong("startDate"),
                                endDate = if (o.isNull("endDate")) null else o.getLong("endDate"),
                                status = ProjectStatus.entries.firstOrNull { it.name == o.optString("status") }
                                    ?: ProjectStatus.ACTIVE,
                                notes = o.optString("notes", ""),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val validProjectIds = projectEntities.map { it.id }.toSet()

                val attachmentEntities = buildList {
                    for (i in 0 until attachmentsArray.length()) {
                        val o = attachmentsArray.getJSONObject(i)
                        val projectId = o.getLong("projectId")
                        if (projectId in validProjectIds) {
                            add(
                                ProjectAttachmentEntity(
                                    id = o.getLong("id"),
                                    projectId = projectId,
                                    name = o.getString("name"),
                                    uri = o.getString("uri"),
                                    mimeType = o.optString("mimeType", ""),
                                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }

                val taskEntities = buildList {
                    for (i in 0 until tasksArray.length()) {
                        val o = tasksArray.getJSONObject(i)
                        val rawProjectId = if (o.isNull("projectId")) null else o.getLong("projectId")
                        add(
                            TaskEntity(
                                id = o.getLong("id"),
                                projectId = rawProjectId?.takeIf { it in validProjectIds },
                                title = o.getString("title"),
                                description = o.optString("description", ""),
                                priority = Priority.entries.firstOrNull { it.name == o.optString("priority") }
                                    ?: Priority.MEDIUM,
                                status = TaskStatus.entries.firstOrNull { it.name == o.optString("status") }
                                    ?: TaskStatus.PENDING,
                                dueDate = if (o.isNull("dueDate")) null else o.getLong("dueDate"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val validTaskIds = taskEntities.map { it.id }.toSet()

                val eventEntities = buildList {
                    for (i in 0 until eventsArray.length()) {
                        val o = eventsArray.getJSONObject(i)
                        add(
                            AgendaEventEntity(
                                id = o.getLong("id"),
                                title = o.getString("title"),
                                description = o.optString("description", ""),
                                startDateTime = o.getLong("startDateTime"),
                                endDateTime = if (o.isNull("endDateTime")) null else o.getLong("endDateTime"),
                                eventType = AgendaEventType.entries.firstOrNull { it.name == o.optString("eventType") }
                                    ?: AgendaEventType.EVENT,
                                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                val validEventIds = eventEntities.map { it.id }.toSet()

                val reminderEntities = buildList {
                    for (i in 0 until remindersArray.length()) {
                        val o = remindersArray.getJSONObject(i)
                        val rawTaskId = if (o.isNull("taskId")) null else o.getLong("taskId")
                        val rawEventId = if (o.isNull("eventId")) null else o.getLong("eventId")
                        add(
                            ReminderEntity(
                                id = o.getLong("id"),
                                taskId = rawTaskId?.takeIf { it in validTaskIds },
                                eventId = rawEventId?.takeIf { it in validEventIds },
                                title = o.getString("title"),
                                description = o.optString("description", ""),
                                reminderDateTime = o.getLong("reminderDateTime"),
                                repeatMode = ReminderRepeatMode.entries.firstOrNull {
                                    it.name == o.optString("repeatMode")
                                } ?: ReminderRepeatMode.ONCE,
                                repeatIntervalMinutes = o.optInt("repeatIntervalMinutes", 60),
                                repeatUntilMillis = if (o.isNull("repeatUntilMillis")) null else o.getLong("repeatUntilMillis"),
                                maxOccurrences = o.optInt("maxOccurrences", 1),
                                occurrencesCompleted = o.optInt("occurrencesCompleted", 0),
                                isEnabled = o.optBoolean("isEnabled", true),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                database.withTransaction {
                    database.reminderDao().deleteAllReminders()
                    database.agendaEventDao().deleteAllEvents()
                    database.taskDao().deleteAllTasks()
                    database.projectDao().deleteAllAttachments()
                    database.projectDao().deleteAllProjects()

                    projectEntities.forEach { database.projectDao().insertProject(it) }
                    attachmentEntities.forEach { database.projectDao().insertAttachment(it) }
                    taskEntities.forEach { database.taskDao().insertTask(it) }
                    eventEntities.forEach { database.agendaEventDao().insertEvent(it) }
                    reminderEntities.forEach { database.reminderDao().insertReminder(it) }
                }

                Result.success(
                    BackupRestoreSummary(
                        projectsRestored = projectEntities.size,
                        tasksRestored = taskEntities.size,
                        eventsRestored = eventEntities.size,
                        remindersRestored = reminderEntities.size
                    )
                )
            } catch (e: JSONException) {
                Result.failure(IllegalArgumentException("El archivo JSON está dañado o tiene un formato inválido.", e))
            } catch (e: IllegalArgumentException) {
                Result.failure(e)
            }
        }
}
