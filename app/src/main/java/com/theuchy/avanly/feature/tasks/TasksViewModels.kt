package com.theuchy.avanly.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import com.theuchy.avanly.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskFilterOption.ALL)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<TasksUiState> = combine(selectedFilter, searchQuery) { filter, query ->
        filter to query
    }.flatMapLatest { (filter, query) ->
        val statusFilter = when (filter) {
            TaskFilterOption.ALL -> null
            TaskFilterOption.PENDING -> TaskStatus.PENDING
            TaskFilterOption.IN_PROGRESS -> TaskStatus.IN_PROGRESS
            TaskFilterOption.COMPLETED -> TaskStatus.COMPLETED
        }
        taskRepository.observeFilteredTasks(statusFilter, query).map { tasks ->
            TasksUiState(
                isLoading = false,
                selectedFilter = filter,
                searchQuery = query,
                tasks = tasks
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(isLoading = true)
    )

    fun selectFilter(filter: TaskFilterOption) {
        selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            val nextStatus = if (task.status == TaskStatus.COMPLETED) {
                TaskStatus.PENDING
            } else {
                TaskStatus.COMPLETED
            }
            taskRepository.updateTaskStatus(task.id, nextStatus)
            if (nextStatus == TaskStatus.COMPLETED) {
                val linkedReminders = reminderRepository.observeAllReminders()
                    .first()
                    .filter { it.taskId == task.id && it.isEnabled }
                linkedReminders.forEach { reminder ->
                    reminderRepository.setReminderEnabled(reminder.id, false)
                    reminderScheduler.cancel(reminder.id)
                }
            }
        }
    }
}

data class TaskFormUiState(
    val taskId: Long = 0L,
    val isEditMode: Boolean = false,
    val title: String = "",
    val description: String = "",
    val priority: Priority = Priority.HIGH,
    val status: TaskStatus = TaskStatus.PENDING,
    val dueDate: Long? = null,
    val projectId: Long? = null,
    val availableProjects: List<Project> = emptyList(),
    val hasReminder: Boolean = false,
    val existingReminderId: Long = 0L,
    val reminderDateTime: Long? = null,
    val reminderRepeatMode: ReminderRepeatMode = ReminderRepeatMode.ONCE,
    val reminderIntervalMinutes: Int = 180,
    val reminderMaxOccurrencesText: String = "3",
    val createdAt: Long = System.currentTimeMillis(),
    val validationError: String? = null
) {
    val selectedProject: Project?
        get() = availableProjects.firstOrNull { it.id == projectId }

    val projectMinDateMillis: Long?
        get() = selectedProject?.startDate

    val projectMaxDateMillis: Long?
        get() = selectedProject?.endDate
}

class TaskFormViewModel(
    taskId: Long?,
    initialProjectId: Long?,
    initialDueDate: Long?,
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val reminderRepository: ReminderRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TaskFormUiState(
            projectId = initialProjectId?.takeIf { it > 0L },
            dueDate = initialDueDate?.takeIf { it > 0L }
        )
    )
    val uiState: StateFlow<TaskFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepository.observeAllProjectsWithStats().collect { items ->
                val projects = items.map { it.project }
                _uiState.update { state ->
                    val targetProject = projects.firstOrNull { it.id == state.projectId }
                    val adjustedDueDate = if (!state.isEditMode && targetProject != null) {
                        clampDateToProjectBounds(state.dueDate, targetProject)
                    } else {
                        state.dueDate
                    }
                    state.copy(
                        availableProjects = projects,
                        dueDate = adjustedDueDate
                    )
                }
            }
        }

        if (taskId != null && taskId > 0L) {
            viewModelScope.launch {
                val existing = taskRepository.getTaskById(taskId)
                if (existing != null) {
                    val linkedReminder = reminderRepository.observeAllReminders()
                        .first()
                        .firstOrNull { it.taskId == existing.id }

                    _uiState.update { state ->
                        state.copy(
                            taskId = existing.id,
                            isEditMode = true,
                            title = existing.title,
                            description = existing.description,
                            priority = existing.priority,
                            status = existing.status,
                            dueDate = existing.dueDate,
                            projectId = existing.projectId,
                            hasReminder = linkedReminder?.isEnabled == true,
                            existingReminderId = linkedReminder?.id ?: 0L,
                            reminderDateTime = linkedReminder?.reminderDateTime,
                            reminderRepeatMode = linkedReminder?.repeatMode ?: ReminderRepeatMode.ONCE,
                            reminderIntervalMinutes = linkedReminder?.repeatIntervalMinutes ?: 180,
                            reminderMaxOccurrencesText = (linkedReminder?.maxOccurrences ?: 3).coerceAtLeast(2).toString(),
                            createdAt = existing.createdAt
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, validationError = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onPriorityChange(priority: Priority) = _uiState.update { it.copy(priority = priority) }
    fun onStatusChange(status: TaskStatus) = _uiState.update { it.copy(status = status) }
    fun onDueDateChange(millis: Long?) = _uiState.update { it.copy(dueDate = millis, validationError = null) }

    fun onProjectChange(projectId: Long?) {
        _uiState.update { state ->
            val project = state.availableProjects.firstOrNull { it.id == projectId }
            val clampedDue = clampDateToProjectBounds(state.dueDate, project)
            state.copy(
                projectId = projectId,
                dueDate = clampedDue,
                validationError = null
            )
        }
    }

    fun onToggleReminder(enabled: Boolean) {
        _uiState.update { state ->
            val defaultTime = state.reminderDateTime
                ?: (System.currentTimeMillis() + 3_600_000L)
            state.copy(
                hasReminder = enabled,
                reminderDateTime = if (enabled) defaultTime else state.reminderDateTime,
                validationError = null
            )
        }
    }

    fun onReminderDateTimeChange(millis: Long) {
        _uiState.update { it.copy(reminderDateTime = millis, validationError = null) }
    }

    fun onReminderRepeatModeChange(mode: ReminderRepeatMode) {
        _uiState.update { it.copy(reminderRepeatMode = mode, validationError = null) }
    }

    fun onReminderIntervalChange(minutes: Int) {
        _uiState.update { it.copy(reminderIntervalMinutes = minutes, validationError = null) }
    }

    fun onReminderMaxOccurrencesChange(text: String) {
        _uiState.update {
            it.copy(
                reminderMaxOccurrencesText = text.filter { ch -> ch.isDigit() }.take(3),
                validationError = null
            )
        }
    }

    fun saveTask(onSaved: () -> Unit) {
        val state = _uiState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(validationError = "El título de la tarea es obligatorio.") }
            return
        }

        val today = LocalDate.now()
        if (state.dueDate != null) {
            val dueLocal = DateTimeFormatterUtil.millisToLocalDate(state.dueDate)
            if (dueLocal.isBefore(today)) {
                _uiState.update {
                    it.copy(validationError = "La fecha de entrega no puede ser anterior a la fecha actual.")
                }
                return
            }
        }

        if (state.hasReminder && (state.reminderDateTime == null || state.reminderDateTime <= System.currentTimeMillis())) {
            _uiState.update { it.copy(validationError = "Selecciona una fecha y hora futura para el recordatorio.") }
            return
        }

        viewModelScope.launch {
            val project = state.selectedProject
                ?: state.projectId?.let { projectRepository.getProjectById(it) }

            if (project != null) {
                val projStart = project.startDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
                val projEnd = project.endDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }

                if (projEnd != null) {
                    if (projEnd.isBefore(today)) {
                        _uiState.update {
                            it.copy(
                                validationError = "La fecha límite de este proyecto (${DateTimeFormatterUtil.formatShortDate(project.endDate)}) ya venció. Actualiza primero la fecha de entrega del proyecto."
                            )
                        }
                        return@launch
                    }
                    if (state.dueDate == null) {
                        _uiState.update {
                            it.copy(
                                validationError = "El proyecto tiene fecha límite (${DateTimeFormatterUtil.formatShortDate(project.endDate)}). " +
                                    "Selecciona una fecha para la tarea dentro de ese límite."
                            )
                        }
                        return@launch
                    }
                    val dueLocal = DateTimeFormatterUtil.millisToLocalDate(state.dueDate)
                    if (dueLocal.isAfter(projEnd)) {
                        _uiState.update {
                            it.copy(
                                validationError = "La fecha de la tarea no puede superar la fecha límite del proyecto (${DateTimeFormatterUtil.formatShortDate(project.endDate)})."
                            )
                        }
                        return@launch
                    }
                }

                if (projStart != null && state.dueDate != null) {
                    val dueLocal = DateTimeFormatterUtil.millisToLocalDate(state.dueDate)
                    if (dueLocal.isBefore(projStart)) {
                        _uiState.update {
                            it.copy(
                                validationError = "La fecha de la tarea no puede ser anterior al inicio del proyecto (${DateTimeFormatterUtil.formatShortDate(project.startDate)})."
                            )
                        }
                        return@launch
                    }
                }

                if (state.hasReminder && state.reminderDateTime != null && projEnd != null) {
                    val remLocal = DateTimeFormatterUtil.millisToLocalDate(state.reminderDateTime)
                    if (remLocal.isAfter(projEnd)) {
                        _uiState.update {
                            it.copy(
                                validationError = "El recordatorio no puede superar la fecha límite del proyecto (${DateTimeFormatterUtil.formatShortDate(project.endDate)})."
                            )
                        }
                        return@launch
                    }
                }
            }

            val repeatUntilMillis = if (state.hasReminder && state.reminderRepeatMode == ReminderRepeatMode.UNTIL_DEADLINE) {
                val deadlineDate = state.dueDate ?: project?.endDate
                if (deadlineDate == null) {
                    _uiState.update {
                        it.copy(validationError = "Selecciona una fecha de entrega para repetir el recordatorio hasta la fecha límite.")
                    }
                    return@launch
                }
                val endOfDay = DateTimeFormatterUtil.localDateToEndOfDayMillis(
                    DateTimeFormatterUtil.millisToLocalDate(deadlineDate)
                )
                if (state.reminderDateTime != null && endOfDay < state.reminderDateTime) {
                    _uiState.update {
                        it.copy(validationError = "El primer recordatorio no puede ser posterior a la fecha de entrega.")
                    }
                    return@launch
                }
                endOfDay
            } else {
                null
            }

            val maxOccurrences = if (state.hasReminder && state.reminderRepeatMode == ReminderRepeatMode.COUNT) {
                val parsed = state.reminderMaxOccurrencesText.toIntOrNull()
                if (parsed == null || parsed !in 2..365) {
                    _uiState.update {
                        it.copy(validationError = "Ingresa cuántas veces repetir el recordatorio (entre 2 y 365).")
                    }
                    return@launch
                }
                parsed
            } else {
                1
            }

            val savedTaskId = taskRepository.saveTask(
                TaskItem(
                    id = state.taskId,
                    projectId = state.projectId,
                    title = trimmedTitle,
                    description = state.description.trim(),
                    priority = state.priority,
                    status = state.status,
                    dueDate = state.dueDate,
                    createdAt = state.createdAt
                )
            )

            val prefs = userPreferencesRepository.preferencesFlow.first()
            if (state.hasReminder && state.reminderDateTime != null && state.status != TaskStatus.COMPLETED) {
                val reminderToSave = Reminder(
                    id = state.existingReminderId,
                    taskId = savedTaskId,
                    title = trimmedTitle,
                    description = state.description.trim().ifBlank { "Tarea pendiente en Avanly" },
                    reminderDateTime = state.reminderDateTime,
                    repeatMode = state.reminderRepeatMode,
                    repeatIntervalMinutes = state.reminderIntervalMinutes,
                    repeatUntilMillis = repeatUntilMillis,
                    maxOccurrences = maxOccurrences,
                    occurrencesCompleted = 0,
                    isEnabled = true
                )
                val savedReminderId = reminderRepository.saveReminder(reminderToSave)
                if (prefs.notificationsEnabled) {
                    reminderScheduler.schedule(reminderToSave.copy(id = savedReminderId))
                }
            } else if (state.existingReminderId > 0L) {
                reminderRepository.setReminderEnabled(state.existingReminderId, false)
                reminderScheduler.cancel(state.existingReminderId)
            }

            onSaved()
        }
    }

    fun deleteTask(onDeleted: () -> Unit) {
        val id = _uiState.value.taskId
        if (id <= 0L) return
        viewModelScope.launch {
            if (_uiState.value.existingReminderId > 0L) {
                reminderScheduler.cancel(_uiState.value.existingReminderId)
            }
            taskRepository.deleteTask(id)
            onDeleted()
        }
    }

    companion object {
        fun clampDateToProjectBounds(
            currentDueMillis: Long?,
            project: Project?,
            today: LocalDate = LocalDate.now()
        ): Long? {
            if (project == null) {
                if (currentDueMillis == null) return null
                val currentLocal = DateTimeFormatterUtil.millisToLocalDate(currentDueMillis)
                return if (currentLocal.isBefore(today)) {
                    DateTimeFormatterUtil.localDateToStartOfDayMillis(today)
                } else {
                    currentDueMillis
                }
            }

            val projStart = project.startDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
            val projEnd = project.endDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
            val effectiveMin = if (projStart != null && projStart.isAfter(today)) projStart else today

            return when {
                projEnd != null -> {
                    val base = currentDueMillis?.let { DateTimeFormatterUtil.millisToLocalDate(it) } ?: today
                    val afterMin = if (base.isBefore(effectiveMin)) effectiveMin else base
                    val clamped = if (afterMin.isAfter(projEnd)) projEnd else afterMin
                    DateTimeFormatterUtil.localDateToStartOfDayMillis(clamped)
                }
                currentDueMillis != null -> {
                    val base = DateTimeFormatterUtil.millisToLocalDate(currentDueMillis)
                    val clamped = if (base.isBefore(effectiveMin)) effectiveMin else base
                    DateTimeFormatterUtil.localDateToStartOfDayMillis(clamped)
                }
                else -> null
            }
        }
    }
}
