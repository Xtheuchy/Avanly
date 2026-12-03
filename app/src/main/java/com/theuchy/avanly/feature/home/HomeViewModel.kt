package com.theuchy.avanly.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HomeViewModel(
    projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    reminderRepository: ReminderRepository
) : ViewModel() {

    private val today = LocalDate.now()
    private val todayStart = DateTimeFormatterUtil.localDateToStartOfDayMillis(today)
    private val todayEnd = DateTimeFormatterUtil.localDateToEndOfDayMillis(today)
    private val initialNowMillis = System.currentTimeMillis()

    val uiState: StateFlow<HomeUiState> = combine(
        projectRepository.observeDashboardStats(todayStart, todayEnd, initialNowMillis),
        taskRepository.observeHomeActivityTasks(todayStart, todayEnd, limit = 5),
        projectRepository.observeRecentActiveProjectsWithStats(limit = 3),
        reminderRepository.observeUpcomingEnabledReminders(initialNowMillis, limit = 3)
    ) { stats, todayActivity, recentProjects, upcomingReminders ->
        HomeUiState(
            isLoading = false,
            stats = stats,
            todayTasks = todayActivity,
            recentProjects = recentProjects,
            upcomingReminders = upcomingReminders
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            val nextStatus = if (task.status == TaskStatus.COMPLETED) {
                TaskStatus.PENDING
            } else {
                TaskStatus.COMPLETED
            }
            taskRepository.updateTaskStatus(task.id, nextStatus)
        }
    }
}
