package com.theuchy.avanly.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.theuchy.avanly.AvanlyApplication
import com.theuchy.avanly.feature.agenda.AgendaViewModel
import com.theuchy.avanly.feature.agenda.EventFormViewModel
import com.theuchy.avanly.feature.home.HomeViewModel
import com.theuchy.avanly.feature.projects.ProjectDetailViewModel
import com.theuchy.avanly.feature.projects.ProjectFormViewModel
import com.theuchy.avanly.feature.projects.ProjectsViewModel
import com.theuchy.avanly.feature.reminders.ReminderFormViewModel
import com.theuchy.avanly.feature.reminders.RemindersViewModel
import com.theuchy.avanly.feature.settings.SettingsViewModel
import com.theuchy.avanly.feature.tasks.TaskFormViewModel
import com.theuchy.avanly.feature.tasks.TasksViewModel

object AvanlyViewModelFactory {

    private fun CreationExtras.avanlyContainer(): AvanlyAppContainer {
        val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AvanlyApplication
        return app.container
    }

    val Home: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            HomeViewModel(
                projectRepository = c.projectRepository,
                taskRepository = c.taskRepository,
                reminderRepository = c.reminderRepository
            )
        }
    }

    val Projects: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            ProjectsViewModel(
                projectRepository = c.projectRepository,
                taskRepository = c.taskRepository,
                reminderRepository = c.reminderRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    fun projectDetail(projectId: Long): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            ProjectDetailViewModel(
                projectId = projectId,
                projectRepository = c.projectRepository,
                taskRepository = c.taskRepository,
                reminderRepository = c.reminderRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    fun projectForm(projectId: Long?): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            ProjectFormViewModel(
                projectId = projectId,
                projectRepository = c.projectRepository,
                taskRepository = c.taskRepository
            )
        }
    }

    val Tasks: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            TasksViewModel(
                taskRepository = c.taskRepository,
                reminderRepository = c.reminderRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    fun taskForm(
        taskId: Long?,
        initialProjectId: Long?,
        initialDueDate: Long?
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            TaskFormViewModel(
                taskId = taskId,
                initialProjectId = initialProjectId,
                initialDueDate = initialDueDate,
                taskRepository = c.taskRepository,
                projectRepository = c.projectRepository,
                reminderRepository = c.reminderRepository,
                userPreferencesRepository = c.userPreferencesRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    val Agenda: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            AgendaViewModel(
                agendaEventRepository = c.agendaEventRepository,
                taskRepository = c.taskRepository
            )
        }
    }

    fun eventForm(
        eventId: Long?,
        initialEpochDay: Long?
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            EventFormViewModel(
                eventId = eventId,
                initialEpochDay = initialEpochDay,
                agendaEventRepository = c.agendaEventRepository,
                reminderRepository = c.reminderRepository,
                userPreferencesRepository = c.userPreferencesRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    val Reminders: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            RemindersViewModel(
                reminderRepository = c.reminderRepository,
                userPreferencesRepository = c.userPreferencesRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    fun reminderForm(
        reminderId: Long?,
        initialTaskId: Long?
    ): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            ReminderFormViewModel(
                reminderId = reminderId,
                initialTaskId = initialTaskId,
                reminderRepository = c.reminderRepository,
                taskRepository = c.taskRepository,
                userPreferencesRepository = c.userPreferencesRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }

    val Settings: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = avanlyContainer()
            SettingsViewModel(
                userPreferencesRepository = c.userPreferencesRepository,
                projectRepository = c.projectRepository,
                taskRepository = c.taskRepository,
                agendaEventRepository = c.agendaEventRepository,
                reminderRepository = c.reminderRepository,
                dataManagementRepository = c.dataManagementRepository,
                reminderScheduler = c.reminderScheduler
            )
        }
    }
}
