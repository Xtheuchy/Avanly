package com.theuchy.avanly.feature.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import com.theuchy.avanly.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class RemindersViewModel(
    private val reminderRepository: ReminderRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = reminderRepository.observeAllReminders()
        .map { reminders ->
            RemindersUiState(
                isLoading = false,
                reminders = reminders
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RemindersUiState(isLoading = true)
        )

    fun toggleReminder(reminder: Reminder, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val now = System.currentTimeMillis()
                val targetTime = if (reminder.reminderDateTime <= now) {
                    now + 15 * 60_000L
                } else {
                    reminder.reminderDateTime
                }
                val resetCount = if (
                    reminder.repeatMode == ReminderRepeatMode.COUNT &&
                    reminder.occurrencesCompleted >= reminder.maxOccurrences
                ) {
                    0
                } else {
                    reminder.occurrencesCompleted
                }
                val reactivated = reminder.copy(
                    reminderDateTime = targetTime,
                    occurrencesCompleted = resetCount,
                    isEnabled = true
                )
                reminderRepository.saveReminder(reactivated)
                val prefs = userPreferencesRepository.preferencesFlow.first()
                if (prefs.notificationsEnabled) {
                    reminderScheduler.schedule(reactivated)
                }
            } else {
                reminderRepository.setReminderEnabled(reminder.id, false)
                reminderScheduler.cancel(reminder.id)
            }
        }
    }

    fun snoozeReminderByMinutes(reminder: Reminder, minutes: Int) {
        viewModelScope.launch {
            val newTime = reminder.computeSnoozedDateTime(
                nowMillis = System.currentTimeMillis(),
                snoozeMinutes = minutes
            )
            reminderRepository.snoozeReminder(reminder.id, newTime)
            val prefs = userPreferencesRepository.preferencesFlow.first()
            if (prefs.notificationsEnabled) {
                reminderScheduler.schedule(reminder.copy(reminderDateTime = newTime, isEnabled = true))
            }
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            reminderScheduler.cancel(reminder.id)
            reminderRepository.deleteReminder(reminder.id)
        }
    }
}

data class ReminderFormUiState(
    val reminderId: Long = 0L,
    val isEditMode: Boolean = false,
    val title: String = "",
    val description: String = "",
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0),
    val repeatMode: ReminderRepeatMode = ReminderRepeatMode.ONCE,
    val repeatIntervalMinutes: Int = 60,
    val repeatUntilDate: LocalDate = LocalDate.now().plusDays(7),
    val maxOccurrencesText: String = "3",
    val occurrencesCompleted: Int = 0,
    val taskId: Long? = null,
    val availableTasks: List<TaskItem> = emptyList(),
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val validationError: String? = null
)

class ReminderFormViewModel(
    reminderId: Long?,
    initialTaskId: Long?,
    private val reminderRepository: ReminderRepository,
    private val taskRepository: TaskRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ReminderFormUiState(taskId = initialTaskId?.takeIf { it > 0L })
    )
    val uiState: StateFlow<ReminderFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            taskRepository.observeAllTasks().collect { tasks ->
                _uiState.update { state ->
                    val linkedDue = tasks.firstOrNull { it.id == state.taskId }?.dueDate
                    val syncedUntil = if (!state.isEditMode && linkedDue != null) {
                        DateTimeFormatterUtil.millisToLocalDate(linkedDue)
                    } else {
                        state.repeatUntilDate
                    }
                    state.copy(
                        availableTasks = tasks,
                        repeatUntilDate = syncedUntil
                    )
                }
            }
        }

        if (reminderId != null && reminderId > 0L) {
            viewModelScope.launch {
                val existing = reminderRepository.getReminderById(reminderId)
                if (existing != null) {
                    val dt = DateTimeFormatterUtil.millisToLocalDateTime(existing.reminderDateTime)
                    val untilLocal = existing.repeatUntilMillis
                        ?.let { DateTimeFormatterUtil.millisToLocalDate(it) }
                        ?: dt.toLocalDate().plusDays(7)

                    _uiState.update { state ->
                        state.copy(
                            reminderId = existing.id,
                            isEditMode = true,
                            title = existing.title,
                            description = existing.description,
                            date = dt.toLocalDate(),
                            time = dt.toLocalTime(),
                            repeatMode = existing.repeatMode,
                            repeatIntervalMinutes = existing.repeatIntervalMinutes,
                            repeatUntilDate = untilLocal,
                            maxOccurrencesText = existing.maxOccurrences.coerceAtLeast(2).toString(),
                            occurrencesCompleted = existing.occurrencesCompleted,
                            taskId = existing.taskId,
                            isEnabled = existing.isEnabled,
                            createdAt = existing.createdAt
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, validationError = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onDateChange(date: LocalDate) = _uiState.update { state ->
        val updatedUntil = if (state.repeatUntilDate.isBefore(date)) date else state.repeatUntilDate
        state.copy(date = date, repeatUntilDate = updatedUntil, validationError = null)
    }
    fun onTimeChange(time: LocalTime) = _uiState.update { it.copy(time = time, validationError = null) }
    fun onRepeatModeChange(mode: ReminderRepeatMode) = _uiState.update { it.copy(repeatMode = mode, validationError = null) }
    fun onRepeatIntervalChange(minutes: Int) = _uiState.update { it.copy(repeatIntervalMinutes = minutes, validationError = null) }
    fun onRepeatUntilDateChange(date: LocalDate) = _uiState.update { it.copy(repeatUntilDate = date, validationError = null) }
    fun onMaxOccurrencesChange(text: String) = _uiState.update {
        it.copy(maxOccurrencesText = text.filter { ch -> ch.isDigit() }.take(3), validationError = null)
    }
    fun onTaskChange(taskId: Long?) = _uiState.update { state ->
        val taskDue = state.availableTasks.firstOrNull { it.id == taskId }?.dueDate
        val suggestedUntil = taskDue?.let { DateTimeFormatterUtil.millisToLocalDate(it) } ?: state.repeatUntilDate
        state.copy(taskId = taskId, repeatUntilDate = suggestedUntil, validationError = null)
    }
    fun onEnabledChange(enabled: Boolean) = _uiState.update { it.copy(isEnabled = enabled) }

    fun saveReminder(onSaved: () -> Unit) {
        val state = _uiState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(validationError = "El título del recordatorio es obligatorio.") }
            return
        }

        val today = LocalDate.now()
        if (state.date.isBefore(today)) {
            _uiState.update { it.copy(validationError = "La fecha del recordatorio no puede ser anterior a la fecha actual.") }
            return
        }

        val dateTimeMillis = DateTimeFormatterUtil.localDateTimeToMillis(
            LocalDateTime.of(state.date, state.time)
        )
        if (state.isEnabled && dateTimeMillis <= System.currentTimeMillis()) {
            _uiState.update { it.copy(validationError = "Selecciona una fecha y hora futura.") }
            return
        }

        val repeatUntilMillis = when (state.repeatMode) {
            ReminderRepeatMode.UNTIL_DEADLINE -> {
                if (state.repeatUntilDate.isBefore(today)) {
                    _uiState.update {
                        it.copy(validationError = "La fecha límite de repetición no puede ser anterior a hoy.")
                    }
                    return
                }
                val endMillis = DateTimeFormatterUtil.localDateToEndOfDayMillis(state.repeatUntilDate)
                if (endMillis < dateTimeMillis) {
                    _uiState.update {
                        it.copy(validationError = "La fecha límite debe ser igual o posterior al primer recordatorio.")
                    }
                    return
                }
                endMillis
            }
            else -> null
        }

        val maxOccurrences = when (state.repeatMode) {
            ReminderRepeatMode.COUNT -> {
                val parsed = state.maxOccurrencesText.toIntOrNull()
                if (parsed == null || parsed !in 2..365) {
                    _uiState.update {
                        it.copy(validationError = "Ingresa cuántas veces repetir (entre 2 y 365).")
                    }
                    return
                }
                parsed
            }
            ReminderRepeatMode.ONCE -> 1
            ReminderRepeatMode.UNTIL_DEADLINE -> 1
        }

        viewModelScope.launch {
            val reminder = Reminder(
                id = state.reminderId,
                taskId = state.taskId,
                title = trimmedTitle,
                description = state.description.trim(),
                reminderDateTime = dateTimeMillis,
                repeatMode = state.repeatMode,
                repeatIntervalMinutes = state.repeatIntervalMinutes,
                repeatUntilMillis = repeatUntilMillis,
                maxOccurrences = maxOccurrences,
                occurrencesCompleted = if (state.isEditMode) {
                    state.occurrencesCompleted.coerceAtMost(maxOccurrences - 1).coerceAtLeast(0)
                } else {
                    0
                },
                isEnabled = state.isEnabled,
                createdAt = state.createdAt
            )
            val savedId = reminderRepository.saveReminder(reminder)
            val prefs = userPreferencesRepository.preferencesFlow.first()
            if (state.isEnabled && prefs.notificationsEnabled) {
                reminderScheduler.schedule(reminder.copy(id = savedId))
            } else {
                reminderScheduler.cancel(savedId)
            }
            onSaved()
        }
    }

    fun deleteReminder(onDeleted: () -> Unit) {
        val id = _uiState.value.reminderId
        if (id <= 0L) return
        viewModelScope.launch {
            reminderScheduler.cancel(id)
            reminderRepository.deleteReminder(id)
            onDeleted()
        }
    }
}
