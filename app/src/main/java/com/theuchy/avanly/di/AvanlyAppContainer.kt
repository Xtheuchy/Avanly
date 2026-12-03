package com.theuchy.avanly.di

import android.content.Context
import com.theuchy.avanly.core.notifications.AndroidReminderScheduler
import com.theuchy.avanly.core.notifications.ReminderScheduler
import com.theuchy.avanly.data.local.AvanlyDatabase
import com.theuchy.avanly.data.preferences.DataStoreUserPreferencesRepository
import com.theuchy.avanly.data.repository.RoomAgendaEventRepository
import com.theuchy.avanly.data.repository.RoomDataManagementRepository
import com.theuchy.avanly.data.repository.RoomProjectRepository
import com.theuchy.avanly.data.repository.RoomReminderRepository
import com.theuchy.avanly.data.repository.RoomTaskRepository
import com.theuchy.avanly.domain.repository.AgendaEventRepository
import com.theuchy.avanly.domain.repository.DataManagementRepository
import com.theuchy.avanly.domain.repository.ProjectRepository
import com.theuchy.avanly.domain.repository.ReminderRepository
import com.theuchy.avanly.domain.repository.TaskRepository
import com.theuchy.avanly.domain.repository.UserPreferencesRepository

interface AvanlyAppContainer {
    val database: AvanlyDatabase
    val projectRepository: ProjectRepository
    val taskRepository: TaskRepository
    val agendaEventRepository: AgendaEventRepository
    val reminderRepository: ReminderRepository
    val userPreferencesRepository: UserPreferencesRepository
    val dataManagementRepository: DataManagementRepository
    val reminderScheduler: ReminderScheduler
}

class DefaultAvanlyAppContainer(
    private val appContext: Context
) : AvanlyAppContainer {

    override val database: AvanlyDatabase by lazy {
        AvanlyDatabase.create(appContext)
    }

    override val projectRepository: ProjectRepository by lazy {
        RoomProjectRepository(database.projectDao())
    }

    override val taskRepository: TaskRepository by lazy {
        RoomTaskRepository(database.taskDao())
    }

    override val agendaEventRepository: AgendaEventRepository by lazy {
        RoomAgendaEventRepository(database.agendaEventDao())
    }

    override val reminderRepository: ReminderRepository by lazy {
        RoomReminderRepository(database.reminderDao())
    }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(appContext)
    }

    override val dataManagementRepository: DataManagementRepository by lazy {
        RoomDataManagementRepository(database)
    }

    override val reminderScheduler: ReminderScheduler by lazy {
        AndroidReminderScheduler(appContext)
    }
}
