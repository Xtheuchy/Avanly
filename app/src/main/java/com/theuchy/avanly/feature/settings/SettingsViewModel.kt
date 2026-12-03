package com.theuchy.avanly.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.domain.model.UserPreferences
import com.theuchy.avanly.domain.repository.AgendaEventRepository
import com.theuchy.avanly.domain.repository.DataManagementRepository
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import com.theuchy.avanly.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsDataSummaryUiState(
    val preferences: UserPreferences = UserPreferences(),
    val projectsCount: Int = 0,
    val tasksCount: Int = 0,
    val eventsCount: Int = 0,
    val remindersCount: Int = 0
)

class SettingsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val agendaEventRepository: AgendaEventRepository,
    private val reminderRepository: ReminderRepository,
    private val dataManagementRepository: DataManagementRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<SettingsDataSummaryUiState> = combine(
        userPreferencesRepository.preferencesFlow,
        projectRepository.observeAllProjectsWithStats(),
        taskRepository.observeAllTasks(),
        agendaEventRepository.observeAllEvents(),
        reminderRepository.observeAllReminders()
    ) { prefs, projects, tasks, events, reminders ->
        SettingsDataSummaryUiState(
            preferences = prefs,
            projectsCount = projects.size,
            tasksCount = tasks.size,
            eventsCount = events.size,
            remindersCount = reminders.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsDataSummaryUiState()
    )

    fun hasNotificationPermission(): Boolean = reminderScheduler.hasNotificationPermission()
    fun canScheduleExactAlarms(): Boolean = reminderScheduler.canScheduleExactAlarms()

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setNotificationsEnabled(enabled)
            val enabledReminders = reminderRepository.getEnabledRemindersSnapshot()
            if (enabled) {
                val now = System.currentTimeMillis()
                enabledReminders.filter { it.reminderDateTime > now }.forEach {
                    reminderScheduler.schedule(it)
                }
            } else {
                reminderScheduler.cancelAll(enabledReminders.map { it.id })
            }
        }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setDefaultSnoozeMinutes(minutes)
        }
    }

    fun clearAllLocalData(onCompleted: () -> Unit) {
        viewModelScope.launch {
            val allReminderIds = reminderRepository.observeAllReminders().first().map { it.id }
            reminderScheduler.cancelAll(allReminderIds)
            dataManagementRepository.clearAllLocalData()
            onCompleted()
        }
    }

    suspend fun exportBackupJson(): String = dataManagementRepository.exportBackupJson()

    fun importBackupJson(
        jsonContent: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val prevReminderIds = reminderRepository.observeAllReminders().first().map { it.id }
            reminderScheduler.cancelAll(prevReminderIds)

            val result = dataManagementRepository.importBackupJson(jsonContent)
            result.fold(
                onSuccess = { summary ->
                    val prefs = userPreferencesRepository.preferencesFlow.first()
                    if (prefs.notificationsEnabled) {
                        val now = System.currentTimeMillis()
                        reminderRepository.getEnabledRemindersSnapshot()
                            .filter { it.reminderDateTime > now }
                            .forEach { reminderScheduler.schedule(it) }
                    }
                    onSuccess(
                        "Restauración completada: ${summary.projectsRestored} proyectos, " +
                            "${summary.tasksRestored} tareas, ${summary.eventsRestored} eventos."
                    )
                },
                onFailure = { error ->
                    onError(error.message ?: "No se pudo restaurar la copia de seguridad.")
                }
            )
        }
    }
}
