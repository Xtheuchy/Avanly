package com.theuchy.avanly.feature.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.repository.AgendaEventRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import com.theuchy.avanly.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class AgendaViewModel(
    private val agendaEventRepository: AgendaEventRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<AgendaUiState> = combine(
        selectedDate,
        agendaEventRepository.observeAllEvents(),
        taskRepository.observeAllTasks()
    ) { date, allEvents, allTasks ->
        val eventDates = allEvents.map { DateTimeFormatterUtil.millisToLocalDate(it.startDateTime) }
        val taskDates = allTasks.mapNotNull { task ->
            task.dueDate?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
        }
        val eventsForDay = allEvents
            .filter { DateTimeFormatterUtil.isSameLocalDate(it.startDateTime, date) }
            .sortedBy { it.startDateTime }
        val tasksForDay = allTasks
            .filter { task -> task.dueDate != null && DateTimeFormatterUtil.isSameLocalDate(task.dueDate, date) }

        AgendaUiState(
            isLoading = false,
            selectedDate = date,
            eventsForSelectedDate = eventsForDay,
            tasksForSelectedDate = tasksForDay,
            datesWithActivity = (eventDates + taskDates).toSet()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AgendaUiState(isLoading = true)
    )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            val next = if (task.status == TaskStatus.COMPLETED) TaskStatus.PENDING else TaskStatus.COMPLETED
            taskRepository.updateTaskStatus(task.id, next)
        }
    }
}

data class EventFormUiState(
    val eventId: Long = 0L,
    val isEditMode: Boolean = false,
    val title: String = "",
    val description: String = "",
    val date: LocalDate = LocalDate.now(),
    val startTime: LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0),
    val hasEndTime: Boolean = false,
    val endTime: LocalTime = LocalTime.now().plusHours(2).withMinute(0).withSecond(0).withNano(0),
    val eventType: AgendaEventType = AgendaEventType.EVENT,
    val notifyAtStart: Boolean = true,
    val existingReminderId: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val validationError: String? = null
)

class EventFormViewModel(
    eventId: Long?,
    initialEpochDay: Long?,
    private val agendaEventRepository: AgendaEventRepository,
    private val reminderRepository: ReminderRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EventFormUiState(
            date = initialEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
        )
    )
    val uiState: StateFlow<EventFormUiState> = _uiState.asStateFlow()

    init {
        if (eventId != null && eventId > 0L) {
            viewModelScope.launch {
                val existing = agendaEventRepository.getEventById(eventId)
                if (existing != null) {
                    val startDt = DateTimeFormatterUtil.millisToLocalDateTime(existing.startDateTime)
                    val endDt = existing.endDateTime?.let { DateTimeFormatterUtil.millisToLocalDateTime(it) }
                    val linkedReminder = reminderRepository.observeAllReminders()
                        .first()
                        .firstOrNull { it.eventId == existing.id }

                    _uiState.update { state ->
                        state.copy(
                            eventId = existing.id,
                            isEditMode = true,
                            title = existing.title,
                            description = existing.description,
                            date = startDt.toLocalDate(),
                            startTime = startDt.toLocalTime(),
                            hasEndTime = endDt != null,
                            endTime = endDt?.toLocalTime() ?: startDt.toLocalTime().plusHours(1),
                            eventType = existing.eventType,
                            notifyAtStart = linkedReminder?.isEnabled == true,
                            existingReminderId = linkedReminder?.id ?: 0L,
                            createdAt = existing.createdAt
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, validationError = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onDateChange(date: LocalDate) = _uiState.update { it.copy(date = date, validationError = null) }
    fun onStartTimeChange(time: LocalTime) = _uiState.update { it.copy(startTime = time, validationError = null) }
    fun onToggleEndTime(enabled: Boolean) = _uiState.update { it.copy(hasEndTime = enabled, validationError = null) }
    fun onEndTimeChange(time: LocalTime) = _uiState.update { it.copy(endTime = time, validationError = null) }
    fun onEventTypeChange(type: AgendaEventType) = _uiState.update { it.copy(eventType = type) }
    fun onToggleNotifyAtStart(enabled: Boolean) = _uiState.update { it.copy(notifyAtStart = enabled) }

    fun saveEvent(onSaved: () -> Unit) {
        val state = _uiState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(validationError = "El título del evento es obligatorio.") }
            return
        }
        if (!state.isEditMode && state.date.isBefore(LocalDate.now())) {
            _uiState.update { it.copy(validationError = "La fecha del evento no puede ser anterior a la fecha actual.") }
            return
        }
        val startMillis = DateTimeFormatterUtil.localDateTimeToMillis(
            LocalDateTime.of(state.date, state.startTime)
        )
        val endMillis = if (state.hasEndTime) {
            DateTimeFormatterUtil.localDateTimeToMillis(LocalDateTime.of(state.date, state.endTime))
        } else {
            null
        }
        if (endMillis != null && endMillis < startMillis) {
            _uiState.update {
                it.copy(validationError = "La hora de finalización no puede ser anterior al inicio.")
            }
            return
        }

        viewModelScope.launch {
            val savedEventId = agendaEventRepository.saveEvent(
                AgendaEvent(
                    id = state.eventId,
                    title = trimmedTitle,
                    description = state.description.trim(),
                    startDateTime = startMillis,
                    endDateTime = endMillis,
                    eventType = state.eventType,
                    createdAt = state.createdAt
                )
            )

            val prefs = userPreferencesRepository.preferencesFlow.first()
            if (state.notifyAtStart && startMillis > System.currentTimeMillis()) {
                val reminder = Reminder(
                    id = state.existingReminderId,
                    eventId = savedEventId,
                    title = trimmedTitle,
                    description = state.description.trim().ifBlank { "${state.eventType.label} en Agenda" },
                    reminderDateTime = startMillis,
                    isEnabled = true
                )
                val savedRemId = reminderRepository.saveReminder(reminder)
                if (prefs.notificationsEnabled) {
                    reminderScheduler.schedule(reminder.copy(id = savedRemId))
                }
            } else if (state.existingReminderId > 0L) {
                reminderRepository.setReminderEnabled(state.existingReminderId, false)
                reminderScheduler.cancel(state.existingReminderId)
            }

            onSaved()
        }
    }

    fun deleteEvent(onDeleted: () -> Unit) {
        val id = _uiState.value.eventId
        if (id <= 0L) return
        viewModelScope.launch {
            if (_uiState.value.existingReminderId > 0L) {
                reminderScheduler.cancel(_uiState.value.existingReminderId)
            }
            agendaEventRepository.deleteEvent(id)
            onDeleted()
        }
    }
}
