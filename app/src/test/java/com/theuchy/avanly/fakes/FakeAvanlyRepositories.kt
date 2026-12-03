package com.theuchy.avanly.fakes

import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectAttachment
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.model.ThemeMode
import com.theuchy.avanly.domain.model.UserPreferences
import com.theuchy.avanly.domain.repository.AgendaEventRepository
import com.theuchy.avanly.domain.repository.BackupRestoreSummary
import com.theuchy.avanly.domain.repository.DataManagementRepository
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import com.theuchy.avanly.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class FakeReminderScheduler : ReminderScheduler {
    val scheduledReminders = mutableMapOf<Long, Reminder>()
    val cancelledIds = mutableListOf<Long>()
    var notificationPermissionGranted = true
    var exactAlarmsAllowed = true

    override fun schedule(reminder: Reminder) {
        if (reminder.isEnabled) {
            scheduledReminders[reminder.id] = reminder
        } else {
            cancel(reminder.id)
        }
    }

    override fun cancel(reminderId: Long) {
        scheduledReminders.remove(reminderId)
        cancelledIds.add(reminderId)
    }

    override fun cancelAll(reminderIds: List<Long>) {
        reminderIds.forEach(::cancel)
    }

    override fun hasNotificationPermission(): Boolean = notificationPermissionGranted
    override fun canScheduleExactAlarms(): Boolean = exactAlarmsAllowed
}

class FakeTaskRepository : TaskRepository {
    val tasksFlow = MutableStateFlow<List<TaskItem>>(emptyList())
    private var nextId = 1L

    override fun observeAllTasks(): Flow<List<TaskItem>> = tasksFlow

    override fun observeFilteredTasks(status: TaskStatus?, searchQuery: String): Flow<List<TaskItem>> =
        tasksFlow.map { list ->
            val q = searchQuery.trim()
            list.filter { t ->
                (status == null || t.status == status) &&
                    (q.isEmpty() || t.title.contains(q, true) || t.description.contains(q, true) || (t.projectName?.contains(q, true) == true))
            }
        }

    override fun observeHomeActivityTasks(todayStartMillis: Long, todayEndMillis: Long, limit: Int): Flow<List<TaskItem>> =
        tasksFlow.map { list ->
            list.filter { (it.dueDate != null && it.dueDate in todayStartMillis..todayEndMillis) || it.status != TaskStatus.COMPLETED }
                .take(limit)
        }

    override fun observeTasksByProject(projectId: Long): Flow<List<TaskItem>> =
        tasksFlow.map { list -> list.filter { it.projectId == projectId } }

    override suspend fun getTasksByProjectSnapshot(projectId: Long): List<TaskItem> =
        tasksFlow.value.filter { it.projectId == projectId }

    override fun observeTasksInDateRange(startMillis: Long, endMillis: Long): Flow<List<TaskItem>> =
        tasksFlow.map { list ->
            list.filter { it.dueDate != null && it.dueDate in startMillis..endMillis }
        }

    override suspend fun getTaskById(taskId: Long): TaskItem? =
        tasksFlow.value.firstOrNull { it.id == taskId }

    override suspend fun saveTask(task: TaskItem): Long {
        return if (task.id == 0L) {
            val assigned = nextId++
            tasksFlow.update { it + task.copy(id = assigned) }
            assigned
        } else {
            tasksFlow.update { list -> list.map { if (it.id == task.id) task else it } }
            task.id
        }
    }

    override suspend fun updateTaskStatus(taskId: Long, status: TaskStatus) {
        tasksFlow.update { list ->
            list.map { if (it.id == taskId) it.copy(status = status) else it }
        }
    }

    override suspend fun deleteTask(taskId: Long) {
        tasksFlow.update { list -> list.filterNot { it.id == taskId } }
    }

    fun deleteByProject(projectId: Long) {
        tasksFlow.update { list -> list.filterNot { it.projectId == projectId } }
    }

    fun clear() {
        tasksFlow.value = emptyList()
    }
}

class FakeProjectRepository(
    private val taskRepository: FakeTaskRepository,
    private val eventRepository: FakeAgendaEventRepository,
    private val reminderRepository: FakeReminderRepository
) : ProjectRepository {
    val projectsFlow = MutableStateFlow<List<Project>>(emptyList())
    private val attachmentsFlow = MutableStateFlow<List<ProjectAttachment>>(emptyList())
    private var nextId = 1L
    private var nextAttachmentId = 1L

    override fun observeAllProjectsWithStats(): Flow<List<ProjectWithStats>> =
        combine(projectsFlow, taskRepository.tasksFlow, attachmentsFlow) { projects, tasks, attachments ->
            projects.map { project ->
                val pTasks = tasks.filter { it.projectId == project.id }
                ProjectWithStats(
                    project = project,
                    totalTasks = pTasks.size,
                    completedTasks = pTasks.count { it.status == TaskStatus.COMPLETED },
                    inProgressTasks = pTasks.count { it.status == TaskStatus.IN_PROGRESS },
                    pendingTasks = pTasks.count { it.status == TaskStatus.PENDING },
                    attachmentsCount = attachments.count { it.projectId == project.id }
                )
            }
        }

    override fun observeFilteredProjectsWithStats(
        status: ProjectStatus,
        searchQuery: String
    ): Flow<List<ProjectWithStats>> =
        observeAllProjectsWithStats().map { list ->
            val q = searchQuery.trim()
            list.filter {
                it.project.status == status &&
                    (q.isEmpty() || it.project.name.contains(q, true) || it.project.description.contains(q, true))
            }
        }

    override fun observeRecentActiveProjectsWithStats(limit: Int): Flow<List<ProjectWithStats>> =
        observeAllProjectsWithStats().map { list ->
            list.filter { it.project.status == ProjectStatus.ACTIVE }.take(limit)
        }

    override fun observeDashboardStats(
        todayStartMillis: Long,
        todayEndMillis: Long,
        nowMillis: Long
    ): Flow<DashboardStats> =
        combine(
            projectsFlow,
            taskRepository.tasksFlow,
            eventRepository.eventsFlow,
            reminderRepository.remindersFlow
        ) { projects, tasks, events, reminders ->
            DashboardStats(
                activeProjectsCount = projects.count { it.status == ProjectStatus.ACTIVE },
                totalProjectsCount = projects.size,
                completedProjectsCount = projects.count { it.status == ProjectStatus.COMPLETED },
                totalTasksCount = tasks.size,
                completedTasksCount = tasks.count { it.status == TaskStatus.COMPLETED },
                inProgressTasksCount = tasks.count { it.status == TaskStatus.IN_PROGRESS },
                pendingTasksCount = tasks.count { it.status == TaskStatus.PENDING },
                todayEventsCount = events.count { it.startDateTime in todayStartMillis..todayEndMillis },
                totalEventsCount = events.size,
                upcomingRemindersCount = reminders.count { it.isEnabled && it.reminderDateTime >= nowMillis },
                urgentTasksCount = tasks.count { it.status != TaskStatus.COMPLETED && it.priority == Priority.URGENT },
                overdueTasksCount = tasks.count { it.status != TaskStatus.COMPLETED && it.dueDate != null && it.dueDate < todayStartMillis }
            )
        }

    override fun observeProjectWithStats(projectId: Long): Flow<ProjectWithStats?> =
        observeAllProjectsWithStats().map { list -> list.firstOrNull { it.project.id == projectId } }

    override suspend fun getProjectById(projectId: Long): Project? =
        projectsFlow.value.firstOrNull { it.id == projectId }

    override suspend fun saveProject(project: Project): Long {
        return if (project.id == 0L) {
            val id = nextId++
            projectsFlow.update { it + project.copy(id = id) }
            id
        } else {
            projectsFlow.update { list -> list.map { if (it.id == project.id) project else it } }
            project.id
        }
    }

    override suspend fun updateProjectStatus(projectId: Long, status: ProjectStatus) {
        projectsFlow.update { list ->
            list.map { if (it.id == projectId) it.copy(status = status) else it }
        }
    }

    override suspend fun updateProjectNotes(projectId: Long, notes: String) {
        projectsFlow.update { list ->
            list.map { if (it.id == projectId) it.copy(notes = notes) else it }
        }
    }

    override suspend fun deleteProject(projectId: Long) {
        taskRepository.deleteByProject(projectId)
        attachmentsFlow.update { list -> list.filterNot { it.projectId == projectId } }
        projectsFlow.update { list -> list.filterNot { it.id == projectId } }
    }

    override fun observeAttachments(projectId: Long): Flow<List<ProjectAttachment>> =
        attachmentsFlow.map { list -> list.filter { it.projectId == projectId } }

    override suspend fun addAttachment(attachment: ProjectAttachment): Long {
        val id = nextAttachmentId++
        attachmentsFlow.update { it + attachment.copy(id = id) }
        return id
    }

    override suspend fun deleteAttachment(attachmentId: Long) {
        attachmentsFlow.update { list -> list.filterNot { it.id == attachmentId } }
    }

    fun clear() {
        projectsFlow.value = emptyList()
        attachmentsFlow.value = emptyList()
    }
}

class FakeAgendaEventRepository : AgendaEventRepository {
    val eventsFlow = MutableStateFlow<List<AgendaEvent>>(emptyList())
    private var nextId = 1L

    override fun observeAllEvents(): Flow<List<AgendaEvent>> = eventsFlow

    override fun observeEventsInRange(startMillis: Long, endMillis: Long): Flow<List<AgendaEvent>> =
        eventsFlow.map { list -> list.filter { it.startDateTime in startMillis..endMillis } }

    override suspend fun getEventById(eventId: Long): AgendaEvent? =
        eventsFlow.value.firstOrNull { it.id == eventId }

    override suspend fun saveEvent(event: AgendaEvent): Long {
        return if (event.id == 0L) {
            val id = nextId++
            eventsFlow.update { it + event.copy(id = id) }
            id
        } else {
            eventsFlow.update { list -> list.map { if (it.id == event.id) event else it } }
            event.id
        }
    }

    override suspend fun deleteEvent(eventId: Long) {
        eventsFlow.update { list -> list.filterNot { it.id == eventId } }
    }

    fun clear() {
        eventsFlow.value = emptyList()
    }
}

class FakeReminderRepository : ReminderRepository {
    val remindersFlow = MutableStateFlow<List<Reminder>>(emptyList())
    private var nextId = 1L

    override fun observeAllReminders(): Flow<List<Reminder>> = remindersFlow

    override fun observeUpcomingEnabledReminders(fromMillis: Long, limit: Int): Flow<List<Reminder>> =
        remindersFlow.map { list ->
            list.filter { it.isEnabled && it.reminderDateTime >= fromMillis }
                .sortedBy { it.reminderDateTime }
                .take(limit)
        }

    override suspend fun getReminderById(reminderId: Long): Reminder? =
        remindersFlow.value.firstOrNull { it.id == reminderId }

    override suspend fun getEnabledRemindersSnapshot(): List<Reminder> =
        remindersFlow.value.filter { it.isEnabled }

    override suspend fun saveReminder(reminder: Reminder): Long {
        return if (reminder.id == 0L) {
            val id = nextId++
            remindersFlow.update { it + reminder.copy(id = id) }
            id
        } else {
            remindersFlow.update { list -> list.map { if (it.id == reminder.id) reminder else it } }
            reminder.id
        }
    }

    override suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean) {
        remindersFlow.update { list ->
            list.map { if (it.id == reminderId) it.copy(isEnabled = enabled) else it }
        }
    }

    override suspend fun snoozeReminder(reminderId: Long, newDateTimeMillis: Long) {
        remindersFlow.update { list ->
            list.map {
                if (it.id == reminderId) it.copy(reminderDateTime = newDateTimeMillis, isEnabled = true) else it
            }
        }
    }

    override suspend fun deleteReminder(reminderId: Long) {
        remindersFlow.update { list -> list.filterNot { it.id == reminderId } }
    }

    fun clear() {
        remindersFlow.value = emptyList()
    }
}

class FakeUserPreferencesRepository : UserPreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val preferencesFlow: Flow<UserPreferences> = state

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun setAccentColor(accentColor: AccentColorOption) {
        state.update { it.copy(accentColor = accentColor) }
    }

    override suspend fun setIconStyle(iconStyle: IconStyle) {
        state.update { it.copy(iconStyle = iconStyle) }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        state.update { it.copy(notificationsEnabled = enabled) }
    }

    override suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        state.update { it.copy(defaultSnoozeMinutes = minutes) }
    }
}

class FakeDataManagementRepository(
    private val projectRepo: FakeProjectRepository,
    private val taskRepo: FakeTaskRepository,
    private val eventRepo: FakeAgendaEventRepository,
    private val reminderRepo: FakeReminderRepository
) : DataManagementRepository {
    override suspend fun clearAllLocalData() {
        reminderRepo.clear()
        eventRepo.clear()
        taskRepo.clear()
        projectRepo.clear()
    }

    override suspend fun exportBackupJson(): String = """{"app":"Avanly","schemaVersion":2}"""

    override suspend fun importBackupJson(jsonContent: String): Result<BackupRestoreSummary> =
        Result.success(BackupRestoreSummary(1, 2, 1, 1))
}
