package com.theuchy.avanly

import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.fakes.FakeAgendaEventRepository
import com.theuchy.avanly.fakes.FakeDataManagementRepository
import com.theuchy.avanly.fakes.FakeProjectRepository
import com.theuchy.avanly.fakes.FakeReminderRepository
import com.theuchy.avanly.fakes.FakeReminderScheduler
import com.theuchy.avanly.fakes.FakeTaskRepository
import com.theuchy.avanly.fakes.FakeUserPreferencesRepository
import com.theuchy.avanly.fakes.MainDispatcherRule
import com.theuchy.avanly.feature.agenda.AgendaViewModel
import com.theuchy.avanly.feature.agenda.EventFormViewModel
import com.theuchy.avanly.feature.home.HomeViewModel
import com.theuchy.avanly.feature.projects.ProjectFormViewModel
import com.theuchy.avanly.feature.projects.ProjectsViewModel
import com.theuchy.avanly.feature.reminders.RemindersViewModel
import com.theuchy.avanly.feature.settings.SettingsViewModel
import com.theuchy.avanly.feature.tasks.TaskFilterOption
import com.theuchy.avanly.feature.tasks.TaskFormViewModel
import com.theuchy.avanly.feature.tasks.TasksViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class AvanlyViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var taskRepo: FakeTaskRepository
    private lateinit var projectRepo: FakeProjectRepository
    private lateinit var eventRepo: FakeAgendaEventRepository
    private lateinit var reminderRepo: FakeReminderRepository
    private lateinit var prefsRepo: FakeUserPreferencesRepository
    private lateinit var dataRepo: FakeDataManagementRepository
    private lateinit var scheduler: FakeReminderScheduler

    @Before
    fun setup() {
        taskRepo = FakeTaskRepository()
        eventRepo = FakeAgendaEventRepository()
        reminderRepo = FakeReminderRepository()
        projectRepo = FakeProjectRepository(taskRepo, eventRepo, reminderRepo)
        prefsRepo = FakeUserPreferencesRepository()
        dataRepo = FakeDataManagementRepository(projectRepo, taskRepo, eventRepo, reminderRepo)
        scheduler = FakeReminderScheduler()
    }

    @Test
    fun homeViewModel_computesLiveDashboardStatsAndReactsToTaskCompletion() = runTest {
        val projId = projectRepo.saveProject(Project(name = "App Android", status = ProjectStatus.ACTIVE))
        val task1Id = taskRepo.saveTask(
            TaskItem(projectId = projId, title = "UI", status = TaskStatus.COMPLETED, priority = Priority.HIGH)
        )
        val task2Id = taskRepo.saveTask(
            TaskItem(projectId = projId, title = "Room", status = TaskStatus.PENDING, priority = Priority.URGENT)
        )
        reminderRepo.saveReminder(
            Reminder(
                taskId = task2Id,
                title = "Revisar Room",
                reminderDateTime = System.currentTimeMillis() + 3_600_000L,
                isEnabled = true
            )
        )

        val vm = HomeViewModel(projectRepo, taskRepo, reminderRepo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        val initialStats = vm.uiState.value.stats
        assertEquals(1, initialStats.activeProjectsCount)
        assertEquals(2, initialStats.totalTasksCount)
        assertEquals(1, initialStats.completedTasksCount)
        assertEquals(1, initialStats.pendingTasksCount)
        assertEquals(1, initialStats.urgentTasksCount)
        assertEquals(50, initialStats.overallProgressPercent)
        assertEquals(1, initialStats.upcomingRemindersCount)

        val pendingTask = taskRepo.getTaskById(task2Id)!!
        vm.toggleTaskCompleted(pendingTask)

        val updatedStats = vm.uiState.value.stats
        assertEquals(2, updatedStats.completedTasksCount)
        assertEquals(0, updatedStats.pendingTasksCount)
        assertEquals(0, updatedStats.urgentTasksCount)
        assertEquals(100, updatedStats.overallProgressPercent)
        assertTrue(task1Id > 0L)

        collectJob.cancel()
    }

    @Test
    fun projectFormAndProjectsViewModel_validateFilterAndCancelTaskRemindersOnDelete() = runTest {
        val formVm = ProjectFormViewModel(
            projectId = null,
            projectRepository = projectRepo,
            taskRepository = taskRepo
        )
        var savedId = -1L
        formVm.saveProject { savedId = it }
        assertNotNull(formVm.uiState.value.validationError)
        assertEquals(-1L, savedId)

        formVm.onNameChange("Juego Roblox")
        formVm.onStartDateChange(2_000_000_000_000L)
        formVm.onEndDateChange(1_900_000_000_000L)
        formVm.saveProject { savedId = it }
        assertNotNull(formVm.uiState.value.validationError)

        formVm.onEndDateChange(2_100_000_000_000L)
        formVm.saveProject { savedId = it }
        assertNull(formVm.uiState.value.validationError)
        assertTrue(savedId > 0L)

        val taskId = taskRepo.saveTask(TaskItem(projectId = savedId, title = "Diseñar mapa"))
        val remId = reminderRepo.saveReminder(
            Reminder(taskId = taskId, title = "Mapa", reminderDateTime = System.currentTimeMillis() + 60_000L)
        )
        scheduler.schedule(reminderRepo.getReminderById(remId)!!)

        val listVm = ProjectsViewModel(projectRepo, taskRepo, reminderRepo, scheduler)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { listVm.uiState.collect {} }

        assertEquals(1, listVm.uiState.value.projects.size)
        listVm.selectStatus(ProjectStatus.COMPLETED)
        assertEquals(0, listVm.uiState.value.projects.size)
        listVm.selectStatus(ProjectStatus.ACTIVE)
        assertEquals(1, listVm.uiState.value.projects.size)

        val project = projectRepo.getProjectById(savedId)!!
        listVm.deleteProject(project)
        assertTrue(scheduler.cancelledIds.contains(remId))
        assertEquals(0, listVm.uiState.value.projects.size)

        job.cancel()
    }

    @Test
    fun taskDates_areStrictlyConstrainedWithinProjectDeadlineRange() = runTest {
        val projStart = DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.of(2027, 2, 10))
        val projEnd = DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.of(2027, 2, 20))
        val projectId = projectRepo.saveProject(
            Project(
                name = "Entrega Final",
                startDate = projStart,
                endDate = projEnd
            )
        )

        val taskFormVm = TaskFormViewModel(
            taskId = null,
            initialProjectId = projectId,
            initialDueDate = null,
            taskRepository = taskRepo,
            projectRepository = projectRepo,
            reminderRepository = reminderRepo,
            userPreferencesRepository = prefsRepo,
            reminderScheduler = scheduler
        )
        taskFormVm.onTitleChange("Preparar documentación")

        // Automatic clamping puts initial dueDate inside [projStart, projEnd]
        val autoClamped = taskFormVm.uiState.value.dueDate
        assertNotNull(autoClamped)
        val autoLocal = DateTimeFormatterUtil.millisToLocalDate(autoClamped!!)
        assertFalse(autoLocal.isBefore(LocalDate.of(2027, 2, 10)))
        assertFalse(autoLocal.isAfter(LocalDate.of(2027, 2, 20)))

        // Clearing dueDate on a project with deadline is rejected
        taskFormVm.onDueDateChange(null)
        var saved = false
        taskFormVm.saveTask { saved = true }
        assertFalse(saved)
        assertNotNull(taskFormVm.uiState.value.validationError)

        // Setting dueDate after project deadline (Feb 25 > Feb 20) is rejected
        val tooLate = DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.of(2027, 2, 25))
        taskFormVm.onDueDateChange(tooLate)
        taskFormVm.saveTask { saved = true }
        assertFalse(saved)
        assertNotNull(taskFormVm.uiState.value.validationError)

        // Setting dueDate before project startDate (Feb 5 < Feb 10) is rejected
        val tooEarly = DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.of(2027, 2, 5))
        taskFormVm.onDueDateChange(tooEarly)
        taskFormVm.saveTask { saved = true }
        assertFalse(saved)
        assertNotNull(taskFormVm.uiState.value.validationError)

        // Setting dueDate within [Feb 10, Feb 20] succeeds
        val validDate = DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.of(2027, 2, 18))
        taskFormVm.onDueDateChange(validDate)
        taskFormVm.saveTask { saved = true }
        assertTrue(saved)
        assertNull(taskFormVm.uiState.value.validationError)

        // Editing the project to shorten endDate before Feb 18 is rejected to protect task integrity
        val editProjVm = ProjectFormViewModel(
            projectId = projectId,
            projectRepository = projectRepo,
            taskRepository = taskRepo
        )
        editProjVm.onEndDateChange(
            DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.of(2027, 2, 15))
        )
        var projectUpdated = false
        editProjVm.saveProject { projectUpdated = true }
        assertFalse(projectUpdated)
        assertNotNull(editProjVm.uiState.value.validationError)
    }

    @Test
    fun taskFormAndTasksViewModel_scheduleAndCancelLinkedReminderOnCompletion() = runTest {
        val formVm = TaskFormViewModel(
            taskId = null,
            initialProjectId = null,
            initialDueDate = null,
            taskRepository = taskRepo,
            projectRepository = projectRepo,
            reminderRepository = reminderRepo,
            userPreferencesRepository = prefsRepo,
            reminderScheduler = scheduler
        )

        var saved = false
        formVm.saveTask { saved = true }
        assertFalse(saved)
        assertNotNull(formVm.uiState.value.validationError)

        val futureReminder = System.currentTimeMillis() + 7_200_000L
        formVm.onTitleChange("Entregar informe")
        formVm.onPriorityChange(Priority.HIGH)
        formVm.onToggleReminder(true)
        formVm.onReminderDateTimeChange(futureReminder)
        formVm.saveTask { saved = true }

        assertTrue(saved)
        assertEquals(1, scheduler.scheduledReminders.size)

        val tasksVm = TasksViewModel(taskRepo, reminderRepo, scheduler)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { tasksVm.uiState.collect {} }

        tasksVm.selectFilter(TaskFilterOption.PENDING)
        assertEquals(1, tasksVm.uiState.value.tasks.size)

        val createdTask = tasksVm.uiState.value.tasks.first()
        tasksVm.toggleTaskCompleted(createdTask)

        assertTrue(scheduler.scheduledReminders.isEmpty())
        tasksVm.selectFilter(TaskFilterOption.COMPLETED)
        assertEquals(1, tasksVm.uiState.value.tasks.size)

        job.cancel()
    }

    @Test
    fun agendaAndEventForm_validateEndTimeAndTrackDatesWithActivity() = runTest {
        val targetDate = LocalDate.now().plusDays(2)
        val eventFormVm = EventFormViewModel(
            eventId = null,
            initialEpochDay = targetDate.toEpochDay(),
            agendaEventRepository = eventRepo,
            reminderRepository = reminderRepo,
            userPreferencesRepository = prefsRepo,
            reminderScheduler = scheduler
        )

        eventFormVm.onTitleChange("Reunión de equipo")
        eventFormVm.onStartTimeChange(LocalTime.of(15, 0))
        eventFormVm.onToggleEndTime(true)
        eventFormVm.onEndTimeChange(LocalTime.of(14, 0))

        var eventSaved = false
        eventFormVm.saveEvent { eventSaved = true }
        assertFalse(eventSaved)
        assertNotNull(eventFormVm.uiState.value.validationError)

        eventFormVm.onEndTimeChange(LocalTime.of(16, 0))
        eventFormVm.onEventTypeChange(AgendaEventType.GOAL)
        eventFormVm.saveEvent { eventSaved = true }
        assertTrue(eventSaved)

        val agendaVm = AgendaViewModel(eventRepo, taskRepo)
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { agendaVm.uiState.collect {} }

        assertTrue(agendaVm.uiState.value.datesWithActivity.contains(targetDate))
        agendaVm.selectDate(targetDate)
        assertEquals(1, agendaVm.uiState.value.eventsForSelectedDate.size)
        assertEquals("Reunión de equipo", agendaVm.uiState.value.eventsForSelectedDate.first().title)

        job.cancel()
    }

    @Test
    fun remindersAndSettingsViewModels_handleSnoozeGlobalToggleAndClearData() = runTest {
        val futureTime = DateTimeFormatterUtil.localDateTimeToMillis(LocalDateTime.now().plusHours(3))
        val remId = reminderRepo.saveReminder(
            Reminder(title = "Respaldar archivos", reminderDateTime = futureTime, isEnabled = true)
        )
        val initialReminder = reminderRepo.getReminderById(remId)!!
        scheduler.schedule(initialReminder)

        val remVm = RemindersViewModel(reminderRepo, prefsRepo, scheduler)
        remVm.snoozeReminderByMinutes(initialReminder, 30)
        assertTrue(scheduler.scheduledReminders.containsKey(remId))

        val settingsVm = SettingsViewModel(
            userPreferencesRepository = prefsRepo,
            projectRepository = projectRepo,
            taskRepository = taskRepo,
            agendaEventRepository = eventRepo,
            reminderRepository = reminderRepo,
            dataManagementRepository = dataRepo,
            reminderScheduler = scheduler
        )

        settingsVm.setNotificationsEnabled(false)
        assertTrue(scheduler.scheduledReminders.isEmpty())

        settingsVm.setNotificationsEnabled(true)
        assertTrue(scheduler.scheduledReminders.containsKey(remId))

        var cleared = false
        settingsVm.clearAllLocalData { cleared = true }
        assertTrue(cleared)
        assertTrue(scheduler.scheduledReminders.isEmpty())
        assertTrue(reminderRepo.getEnabledRemindersSnapshot().isEmpty())
    }
}
