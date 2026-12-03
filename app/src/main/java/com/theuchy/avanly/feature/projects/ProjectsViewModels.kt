package com.theuchy.avanly.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectAttachment
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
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
class ProjectsViewModel(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val selectedStatus = MutableStateFlow(ProjectStatus.ACTIVE)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<ProjectsUiState> = combine(selectedStatus, searchQuery) { status, query ->
        status to query
    }.flatMapLatest { (status, query) ->
        projectRepository.observeFilteredProjectsWithStats(status, query).map { filtered ->
            ProjectsUiState(
                isLoading = false,
                selectedStatus = status,
                searchQuery = query,
                projects = filtered
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProjectsUiState(isLoading = true)
    )

    fun selectStatus(status: ProjectStatus) {
        selectedStatus.value = status
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun changeProjectStatus(project: Project, newStatus: ProjectStatus) {
        viewModelScope.launch {
            projectRepository.updateProjectStatus(project.id, newStatus)
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            val projectTaskIds = taskRepository.getTasksByProjectSnapshot(project.id)
                .map { it.id }
                .toSet()
            if (projectTaskIds.isNotEmpty()) {
                val linkedReminderIds = reminderRepository.observeAllReminders()
                    .first()
                    .filter { it.taskId in projectTaskIds }
                    .map { it.id }
                reminderScheduler.cancelAll(linkedReminderIds)
            }
            projectRepository.deleteProject(project.id)
        }
    }
}

data class ProjectDetailUiState(
    val isLoading: Boolean = true,
    val projectWithStats: ProjectWithStats? = null,
    val tasks: List<TaskItem> = emptyList(),
    val attachments: List<ProjectAttachment> = emptyList()
)

class ProjectDetailViewModel(
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<ProjectDetailUiState> = combine(
        projectRepository.observeProjectWithStats(projectId),
        taskRepository.observeTasksByProject(projectId),
        projectRepository.observeAttachments(projectId)
    ) { projectWithStats, tasks, attachments ->
        ProjectDetailUiState(
            isLoading = false,
            projectWithStats = projectWithStats,
            tasks = tasks,
            attachments = attachments
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProjectDetailUiState(isLoading = true)
    )

    fun saveNotes(notes: String) {
        viewModelScope.launch {
            projectRepository.updateProjectNotes(projectId, notes)
        }
    }

    fun addAttachment(name: String, uri: String, mimeType: String) {
        viewModelScope.launch {
            projectRepository.addAttachment(
                ProjectAttachment(
                    projectId = projectId,
                    name = name.ifBlank { "Archivo adjunto" },
                    uri = uri,
                    mimeType = mimeType
                )
            )
        }
    }

    fun deleteAttachment(attachmentId: Long) {
        viewModelScope.launch {
            projectRepository.deleteAttachment(attachmentId)
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            val next = if (task.status == TaskStatus.COMPLETED) TaskStatus.PENDING else TaskStatus.COMPLETED
            taskRepository.updateTaskStatus(task.id, next)
        }
    }

    fun updateStatus(status: ProjectStatus) {
        viewModelScope.launch {
            projectRepository.updateProjectStatus(projectId, status)
        }
    }

    fun deleteProject(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val taskIds = uiState.value.tasks.map { it.id }.toSet()
            if (taskIds.isNotEmpty()) {
                val reminderIds = reminderRepository.observeAllReminders()
                    .first()
                    .filter { it.taskId in taskIds }
                    .map { it.id }
                reminderScheduler.cancelAll(reminderIds)
            }
            projectRepository.deleteProject(projectId)
            onDeleted()
        }
    }
}

data class ProjectFormUiState(
    val projectId: Long = 0L,
    val isEditMode: Boolean = false,
    val name: String = "",
    val description: String = "",
    val colorHex: Long = 0xFF7C3AED,
    val iconKey: ProjectIconKey = ProjectIconKey.CODE,
    val priority: Priority = Priority.MEDIUM,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val validationError: String? = null,
    val isSaved: Boolean = false
)

class ProjectFormViewModel(
    projectId: Long?,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectFormUiState())
    val uiState: StateFlow<ProjectFormUiState> = _uiState.asStateFlow()

    init {
        if (projectId != null && projectId > 0L) {
            viewModelScope.launch {
                val existing = projectRepository.getProjectById(projectId)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            projectId = existing.id,
                            isEditMode = true,
                            name = existing.name,
                            description = existing.description,
                            colorHex = existing.colorHex,
                            iconKey = existing.iconKey,
                            priority = existing.priority,
                            status = existing.status,
                            startDate = existing.startDate,
                            endDate = existing.endDate,
                            notes = existing.notes,
                            createdAt = existing.createdAt
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, validationError = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onColorChange(hex: Long) = _uiState.update { it.copy(colorHex = hex) }
    fun onIconChange(iconKey: ProjectIconKey) = _uiState.update { it.copy(iconKey = iconKey) }
    fun onPriorityChange(priority: Priority) = _uiState.update { it.copy(priority = priority) }
    fun onStatusChange(status: ProjectStatus) = _uiState.update { it.copy(status = status) }
    fun onStartDateChange(millis: Long?) = _uiState.update { it.copy(startDate = millis, validationError = null) }
    fun onEndDateChange(millis: Long?) = _uiState.update { it.copy(endDate = millis, validationError = null) }

    fun saveProject(onSuccess: (Long) -> Unit) {
        val state = _uiState.value
        val trimmedName = state.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(validationError = "El nombre del proyecto es obligatorio.") }
            return
        }

        val today = LocalDate.now()
        val projStartLocal = state.startDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
        val projEndLocal = state.endDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }

        if (!state.isEditMode && projStartLocal != null && projStartLocal.isBefore(today)) {
            _uiState.update {
                it.copy(validationError = "La fecha de inicio no puede ser anterior a la fecha actual.")
            }
            return
        }

        if (projEndLocal != null && projEndLocal.isBefore(today)) {
            _uiState.update {
                it.copy(validationError = "La fecha de entrega no puede ser anterior a la fecha actual.")
            }
            return
        }

        if (projStartLocal != null && projEndLocal != null && projEndLocal.isBefore(projStartLocal)) {
            _uiState.update {
                it.copy(validationError = "La fecha de entrega no puede ser anterior a la fecha de inicio.")
            }
            return
        }

        viewModelScope.launch {
            if (state.isEditMode && state.projectId > 0L) {
                val existingTasks = taskRepository.getTasksByProjectSnapshot(state.projectId)
                if (projEndLocal != null) {
                    val taskAfterEnd = existingTasks.firstOrNull { task ->
                        task.dueDate != null &&
                            DateTimeFormatterUtil.millisToLocalDate(task.dueDate).isAfter(projEndLocal)
                    }
                    if (taskAfterEnd != null) {
                        _uiState.update {
                            it.copy(
                                validationError = "La tarea \"${taskAfterEnd.title}\" vence el " +
                                    "${DateTimeFormatterUtil.formatShortDate(taskAfterEnd.dueDate)}, " +
                                    "después de la nueva fecha límite."
                            )
                        }
                        return@launch
                    }
                }
                if (projStartLocal != null) {
                    val taskBeforeStart = existingTasks.firstOrNull { task ->
                        task.dueDate != null &&
                            DateTimeFormatterUtil.millisToLocalDate(task.dueDate).isBefore(projStartLocal)
                    }
                    if (taskBeforeStart != null) {
                        _uiState.update {
                            it.copy(
                                validationError = "La tarea \"${taskBeforeStart.title}\" tiene fecha anterior al inicio del proyecto."
                            )
                        }
                        return@launch
                    }
                }
                // Align any undated existing tasks to the project's deadline so all tasks remain inside the deadline
                if (state.endDate != null) {
                    existingTasks.filter { it.dueDate == null }.forEach { undated ->
                        taskRepository.saveTask(undated.copy(dueDate = state.endDate))
                    }
                }
            }

            val savedId = projectRepository.saveProject(
                Project(
                    id = state.projectId,
                    name = trimmedName,
                    description = state.description.trim(),
                    colorHex = state.colorHex,
                    iconKey = state.iconKey,
                    priority = state.priority,
                    startDate = state.startDate,
                    endDate = state.endDate,
                    status = state.status,
                    notes = state.notes,
                    createdAt = state.createdAt
                )
            )
            _uiState.update { it.copy(isSaved = true) }
            onSuccess(savedId)
        }
    }
}
