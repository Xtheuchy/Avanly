package com.theuchy.avanly.domain.repository

import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectAttachment
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.model.ThemeMode
import com.theuchy.avanly.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun observeAllProjectsWithStats(): Flow<List<ProjectWithStats>>
    fun observeFilteredProjectsWithStats(status: ProjectStatus, searchQuery: String): Flow<List<ProjectWithStats>>
    fun observeRecentActiveProjectsWithStats(limit: Int = 3): Flow<List<ProjectWithStats>>
    fun observeDashboardStats(todayStartMillis: Long, todayEndMillis: Long, nowMillis: Long): Flow<DashboardStats>
    fun observeProjectWithStats(projectId: Long): Flow<ProjectWithStats?>
    suspend fun getProjectById(projectId: Long): Project?
    suspend fun saveProject(project: Project): Long
    suspend fun updateProjectStatus(projectId: Long, status: ProjectStatus)
    suspend fun updateProjectNotes(projectId: Long, notes: String)
    suspend fun deleteProject(projectId: Long)

    fun observeAttachments(projectId: Long): Flow<List<ProjectAttachment>>
    suspend fun addAttachment(attachment: ProjectAttachment): Long
    suspend fun deleteAttachment(attachmentId: Long)
}

interface TaskRepository {
    fun observeAllTasks(): Flow<List<TaskItem>>
    fun observeFilteredTasks(status: TaskStatus?, searchQuery: String): Flow<List<TaskItem>>
    fun observeHomeActivityTasks(todayStartMillis: Long, todayEndMillis: Long, limit: Int = 5): Flow<List<TaskItem>>
    fun observeTasksByProject(projectId: Long): Flow<List<TaskItem>>
    suspend fun getTasksByProjectSnapshot(projectId: Long): List<TaskItem>
    fun observeTasksInDateRange(startMillis: Long, endMillis: Long): Flow<List<TaskItem>>
    suspend fun getTaskById(taskId: Long): TaskItem?
    suspend fun saveTask(task: TaskItem): Long
    suspend fun updateTaskStatus(taskId: Long, status: TaskStatus)
    suspend fun deleteTask(taskId: Long)
}

interface AgendaEventRepository {
    fun observeAllEvents(): Flow<List<AgendaEvent>>
    fun observeEventsInRange(startMillis: Long, endMillis: Long): Flow<List<AgendaEvent>>
    suspend fun getEventById(eventId: Long): AgendaEvent?
    suspend fun saveEvent(event: AgendaEvent): Long
    suspend fun deleteEvent(eventId: Long)
}

interface ReminderRepository {
    fun observeAllReminders(): Flow<List<Reminder>>
    fun observeUpcomingEnabledReminders(fromMillis: Long, limit: Int = 10): Flow<List<Reminder>>
    suspend fun getReminderById(reminderId: Long): Reminder?
    suspend fun getEnabledRemindersSnapshot(): List<Reminder>
    suspend fun saveReminder(reminder: Reminder): Long
    suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean)
    suspend fun snoozeReminder(reminderId: Long, newDateTimeMillis: Long)
    suspend fun deleteReminder(reminderId: Long)
}

interface UserPreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setAccentColor(accentColor: AccentColorOption)
    suspend fun setIconStyle(iconStyle: IconStyle)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setDefaultSnoozeMinutes(minutes: Int)
}

interface DataManagementRepository {
    suspend fun clearAllLocalData()
    suspend fun exportBackupJson(): String
    suspend fun importBackupJson(jsonContent: String): Result<BackupRestoreSummary>
}

data class BackupRestoreSummary(
    val projectsRestored: Int,
    val tasksRestored: Int,
    val eventsRestored: Int,
    val remindersRestored: Int
)
