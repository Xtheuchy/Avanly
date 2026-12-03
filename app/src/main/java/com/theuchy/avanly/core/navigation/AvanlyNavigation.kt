package com.theuchy.avanly.core.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.theuchy.avanly.R
import com.theuchy.avanly.core.designsystem.components.AvanlyNavIcons
import com.theuchy.avanly.core.designsystem.theme.LocalIconStyle
import com.theuchy.avanly.di.AvanlyViewModelFactory
import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.ThemeMode
import com.theuchy.avanly.domain.model.UserPreferences
import com.theuchy.avanly.feature.agenda.AgendaScreen
import com.theuchy.avanly.feature.agenda.AgendaViewModel
import com.theuchy.avanly.feature.agenda.EventFormScreen
import com.theuchy.avanly.feature.agenda.EventFormViewModel
import com.theuchy.avanly.feature.home.HomeScreen
import com.theuchy.avanly.feature.home.HomeViewModel
import com.theuchy.avanly.feature.projects.ProjectDetailScreen
import com.theuchy.avanly.feature.projects.ProjectDetailViewModel
import com.theuchy.avanly.feature.projects.ProjectFormScreen
import com.theuchy.avanly.feature.projects.ProjectFormViewModel
import com.theuchy.avanly.feature.projects.ProjectsScreen
import com.theuchy.avanly.feature.projects.ProjectsViewModel
import com.theuchy.avanly.feature.reminders.ReminderFormScreen
import com.theuchy.avanly.feature.reminders.ReminderFormViewModel
import com.theuchy.avanly.feature.reminders.RemindersScreen
import com.theuchy.avanly.feature.reminders.RemindersViewModel
import com.theuchy.avanly.feature.settings.AboutScreen
import com.theuchy.avanly.feature.settings.DataManagementScreen
import com.theuchy.avanly.feature.settings.NotificationsSettingsScreen
import com.theuchy.avanly.feature.settings.PersonalizationScreen
import com.theuchy.avanly.feature.settings.SettingsScreen
import com.theuchy.avanly.feature.settings.SettingsViewModel
import com.theuchy.avanly.feature.tasks.TaskFormScreen
import com.theuchy.avanly.feature.tasks.TaskFormViewModel
import com.theuchy.avanly.feature.tasks.TasksScreen
import com.theuchy.avanly.feature.tasks.TasksViewModel
import kotlinx.coroutines.launch

object AvanlyRoutes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val TASKS = "tasks"
    const val AGENDA = "agenda"
    const val SETTINGS = "settings"

    const val REMINDERS = "reminders"
    const val PERSONALIZATION = "personalization"
    const val NOTIFICATIONS_SETTINGS = "notifications_settings"
    const val DATA_MANAGEMENT = "data_management"
    const val ABOUT = "about"

    const val PROJECT_DETAIL = "project_detail/{projectId}"
    const val PROJECT_FORM = "project_form?projectId={projectId}"
    const val TASK_FORM = "task_form?taskId={taskId}&projectId={projectId}&dueDate={dueDate}"
    const val EVENT_FORM = "event_form?eventId={eventId}&epochDay={epochDay}"
    const val REMINDER_FORM = "reminder_form?reminderId={reminderId}&taskId={taskId}"

    fun projectDetail(projectId: Long) = "project_detail/$projectId"
    fun projectForm(projectId: Long? = null) = "project_form?projectId=${projectId ?: -1L}"
    fun taskForm(taskId: Long? = null, projectId: Long? = null, dueDate: Long? = null) =
        "task_form?taskId=${taskId ?: -1L}&projectId=${projectId ?: -1L}&dueDate=${dueDate ?: -1L}"
    fun eventForm(eventId: Long? = null, epochDay: Long? = null) =
        "event_form?eventId=${eventId ?: -1L}&epochDay=${epochDay ?: -1L}"
    fun reminderForm(reminderId: Long? = null, taskId: Long? = null) =
        "reminder_form?reminderId=${reminderId ?: -1L}&taskId=${taskId ?: -1L}"
}

enum class TopLevelDestination(
    val route: String,
    val label: String
) {
    HOME(AvanlyRoutes.HOME, "Inicio"),
    PROJECTS(AvanlyRoutes.PROJECTS, "Proyectos"),
    TASKS(AvanlyRoutes.TASKS, "Tareas"),
    AGENDA(AvanlyRoutes.AGENDA, "Agenda"),
    SETTINGS(AvanlyRoutes.SETTINGS, "Ajustes");

    fun icon(selected: Boolean, style: IconStyle): ImageVector = when (this) {
        HOME -> AvanlyNavIcons.home(selected, style)
        PROJECTS -> AvanlyNavIcons.projects(selected, style)
        TASKS -> AvanlyNavIcons.tasks(selected, style)
        AGENDA -> AvanlyNavIcons.agenda(selected, style)
        SETTINGS -> AvanlyNavIcons.settings(selected, style)
    }
}

@Composable
fun AvanlyApp(
    widthSizeClass: WindowWidthSizeClass,
    preferences: UserPreferences,
    onSelectAccentColor: (AccentColorOption) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectIconStyle: (IconStyle) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val topLevelRoutes = remember { TopLevelDestination.entries.map { it.route }.toSet() }
    val showNavigationChrome = currentDestination?.route in topLevelRoutes
    val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact
    val isExpandedWidth = widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    Row(modifier = modifier.fillMaxSize()) {
        if (useNavigationRail && showNavigationChrome) {
            AvanlyNavigationRail(
                currentRoute = currentDestination?.route,
                onNavigate = ::navigateTopLevel
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && showNavigationChrome) {
                    AvanlyBottomBar(
                        currentHierarchy = { route ->
                            currentDestination?.hierarchy?.any { it.route == route } == true
                        },
                        onNavigate = ::navigateTopLevel
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AvanlyRoutes.HOME
                ) {
                    composable(AvanlyRoutes.HOME) {
                        val vm: HomeViewModel = viewModel(factory = AvanlyViewModelFactory.Home)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        HomeScreen(
                            uiState = uiState,
                            onOpenReminders = { navController.navigate(AvanlyRoutes.REMINDERS) },
                            onNavigateToProjects = { navigateTopLevel(AvanlyRoutes.PROJECTS) },
                            onNavigateToTasks = { navigateTopLevel(AvanlyRoutes.TASKS) },
                            onNavigateToAgenda = { navigateTopLevel(AvanlyRoutes.AGENDA) },
                            onOpenProject = { id -> navController.navigate(AvanlyRoutes.projectDetail(id)) },
                            onToggleTaskCompleted = vm::toggleTaskCompleted,
                            onOpenTask = { id -> navController.navigate(AvanlyRoutes.taskForm(taskId = id)) }
                        )
                    }

                    composable(AvanlyRoutes.PROJECTS) {
                        val vm: ProjectsViewModel = viewModel(factory = AvanlyViewModelFactory.Projects)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        ProjectsScreen(
                            uiState = uiState,
                            isExpandedWidth = isExpandedWidth,
                            onSelectStatus = vm::selectStatus,
                            onSearchQueryChange = vm::updateSearchQuery,
                            onCreateProject = { navController.navigate(AvanlyRoutes.projectForm()) },
                            onOpenProject = { id -> navController.navigate(AvanlyRoutes.projectDetail(id)) },
                            onEditProject = { id -> navController.navigate(AvanlyRoutes.projectForm(id)) },
                            onChangeProjectStatus = vm::changeProjectStatus,
                            onDeleteProject = { project ->
                                vm.deleteProject(project)
                                showMessage("Proyecto eliminado.")
                            }
                        )
                    }

                    composable(
                        route = AvanlyRoutes.PROJECT_DETAIL,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType })
                    ) { entry ->
                        val projectId = entry.arguments?.getLong("projectId") ?: 0L
                        val vm: ProjectDetailViewModel = viewModel(
                            factory = AvanlyViewModelFactory.projectDetail(projectId)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        ProjectDetailScreen(
                            uiState = uiState,
                            onBackClick = { navController.popBackStack() },
                            onEditProject = { id -> navController.navigate(AvanlyRoutes.projectForm(id)) },
                            onCreateTaskForProject = { id ->
                                navController.navigate(AvanlyRoutes.taskForm(projectId = id))
                            },
                            onOpenTask = { id -> navController.navigate(AvanlyRoutes.taskForm(taskId = id)) },
                            onToggleTaskCompleted = vm::toggleTaskCompleted,
                            onSaveNotes = { notes ->
                                vm.saveNotes(notes)
                                showMessage("Notas actualizadas.")
                            },
                            onAddAttachment = vm::addAttachment,
                            onDeleteAttachment = vm::deleteAttachment,
                            onUpdateStatus = { status ->
                                vm.updateStatus(status)
                                showMessage("Estado actualizado a ${status.label}.")
                            },
                            onDeleteProject = {
                                vm.deleteProject {
                                    navController.popBackStack()
                                    showMessage("Proyecto eliminado.")
                                }
                            },
                            onShowMessage = ::showMessage
                        )
                    }

                    composable(
                        route = AvanlyRoutes.PROJECT_FORM,
                        arguments = listOf(
                            navArgument("projectId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { entry ->
                        val rawId = entry.arguments?.getLong("projectId") ?: -1L
                        val vm: ProjectFormViewModel = viewModel(
                            factory = AvanlyViewModelFactory.projectForm(rawId.takeIf { it > 0L })
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        ProjectFormScreen(
                            uiState = uiState,
                            onNameChange = vm::onNameChange,
                            onDescriptionChange = vm::onDescriptionChange,
                            onColorChange = vm::onColorChange,
                            onIconChange = vm::onIconChange,
                            onPriorityChange = vm::onPriorityChange,
                            onStatusChange = vm::onStatusChange,
                            onStartDateChange = vm::onStartDateChange,
                            onEndDateChange = vm::onEndDateChange,
                            onSaveClick = {
                                vm.saveProject {
                                    navController.popBackStack()
                                    showMessage("Proyecto guardado.")
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.TASKS) {
                        val vm: TasksViewModel = viewModel(factory = AvanlyViewModelFactory.Tasks)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        TasksScreen(
                            uiState = uiState,
                            isExpandedWidth = isExpandedWidth,
                            onSelectFilter = vm::selectFilter,
                            onSearchQueryChange = vm::updateSearchQuery,
                            onCreateTask = { navController.navigate(AvanlyRoutes.taskForm()) },
                            onOpenTask = { id -> navController.navigate(AvanlyRoutes.taskForm(taskId = id)) },
                            onToggleTaskCompleted = vm::toggleTaskCompleted
                        )
                    }

                    composable(
                        route = AvanlyRoutes.TASK_FORM,
                        arguments = listOf(
                            navArgument("taskId") { type = NavType.LongType; defaultValue = -1L },
                            navArgument("projectId") { type = NavType.LongType; defaultValue = -1L },
                            navArgument("dueDate") { type = NavType.LongType; defaultValue = -1L }
                        )
                    ) { entry ->
                        val taskId = entry.arguments?.getLong("taskId")?.takeIf { it > 0L }
                        val projId = entry.arguments?.getLong("projectId")?.takeIf { it > 0L }
                        val due = entry.arguments?.getLong("dueDate")?.takeIf { it > 0L }
                        val vm: TaskFormViewModel = viewModel(
                            factory = AvanlyViewModelFactory.taskForm(taskId, projId, due)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        TaskFormScreen(
                            uiState = uiState,
                            onTitleChange = vm::onTitleChange,
                            onDescriptionChange = vm::onDescriptionChange,
                            onPriorityChange = vm::onPriorityChange,
                            onStatusChange = vm::onStatusChange,
                            onDueDateChange = vm::onDueDateChange,
                            onProjectChange = vm::onProjectChange,
                            onToggleReminder = vm::onToggleReminder,
                            onReminderDateTimeChange = vm::onReminderDateTimeChange,
                            onReminderRepeatModeChange = vm::onReminderRepeatModeChange,
                            onReminderIntervalChange = vm::onReminderIntervalChange,
                            onReminderMaxOccurrencesChange = vm::onReminderMaxOccurrencesChange,
                            onSaveClick = {
                                vm.saveTask {
                                    navController.popBackStack()
                                    showMessage("Tarea guardada.")
                                }
                            },
                            onDeleteClick = {
                                vm.deleteTask {
                                    navController.popBackStack()
                                    showMessage("Tarea eliminada.")
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.AGENDA) {
                        val vm: AgendaViewModel = viewModel(factory = AvanlyViewModelFactory.Agenda)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        AgendaScreen(
                            uiState = uiState,
                            onSelectDate = vm::selectDate,
                            onCreateEvent = { date ->
                                navController.navigate(AvanlyRoutes.eventForm(epochDay = date.toEpochDay()))
                            },
                            onOpenEvent = { id -> navController.navigate(AvanlyRoutes.eventForm(eventId = id)) },
                            onOpenTask = { id -> navController.navigate(AvanlyRoutes.taskForm(taskId = id)) },
                            onToggleTaskCompleted = vm::toggleTaskCompleted
                        )
                    }

                    composable(
                        route = AvanlyRoutes.EVENT_FORM,
                        arguments = listOf(
                            navArgument("eventId") { type = NavType.LongType; defaultValue = -1L },
                            navArgument("epochDay") { type = NavType.LongType; defaultValue = -1L }
                        )
                    ) { entry ->
                        val eventId = entry.arguments?.getLong("eventId")?.takeIf { it > 0L }
                        val epochDay = entry.arguments?.getLong("epochDay")?.takeIf { it >= 0L }
                        val vm: EventFormViewModel = viewModel(
                            factory = AvanlyViewModelFactory.eventForm(eventId, epochDay)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        EventFormScreen(
                            uiState = uiState,
                            onTitleChange = vm::onTitleChange,
                            onDescriptionChange = vm::onDescriptionChange,
                            onDateChange = vm::onDateChange,
                            onStartTimeChange = vm::onStartTimeChange,
                            onToggleEndTime = vm::onToggleEndTime,
                            onEndTimeChange = vm::onEndTimeChange,
                            onEventTypeChange = vm::onEventTypeChange,
                            onToggleNotifyAtStart = vm::onToggleNotifyAtStart,
                            onSaveClick = {
                                vm.saveEvent {
                                    navController.popBackStack()
                                    showMessage("Evento guardado.")
                                }
                            },
                            onDeleteClick = {
                                vm.deleteEvent {
                                    navController.popBackStack()
                                    showMessage("Evento eliminado.")
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.SETTINGS) {
                        val vm: SettingsViewModel = viewModel(factory = AvanlyViewModelFactory.Settings)
                        SettingsScreen(
                            onOpenNotifications = { navController.navigate(AvanlyRoutes.NOTIFICATIONS_SETTINGS) },
                            onOpenPersonalization = { navController.navigate(AvanlyRoutes.PERSONALIZATION) },
                            onOpenDataManagement = { navController.navigate(AvanlyRoutes.DATA_MANAGEMENT) },
                            onClearAllData = {
                                vm.clearAllLocalData {
                                    showMessage("Todos los datos locales fueron eliminados.")
                                }
                            },
                            onOpenAbout = { navController.navigate(AvanlyRoutes.ABOUT) }
                        )
                    }

                    composable(AvanlyRoutes.NOTIFICATIONS_SETTINGS) {
                        val vm: SettingsViewModel = viewModel(factory = AvanlyViewModelFactory.Settings)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        NotificationsSettingsScreen(
                            preferences = uiState.preferences,
                            hasNotificationPermissionProvider = vm::hasNotificationPermission,
                            canScheduleExactAlarmsProvider = vm::canScheduleExactAlarms,
                            onSetNotificationsEnabled = vm::setNotificationsEnabled,
                            onSetDefaultSnoozeMinutes = vm::setDefaultSnoozeMinutes,
                            onOpenRemindersList = { navController.navigate(AvanlyRoutes.REMINDERS) },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.DATA_MANAGEMENT) {
                        val vm: SettingsViewModel = viewModel(factory = AvanlyViewModelFactory.Settings)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        DataManagementScreen(
                            uiState = uiState,
                            onExportJson = vm::exportBackupJson,
                            onImportJson = { json ->
                                vm.importBackupJson(
                                    jsonContent = json,
                                    onSuccess = ::showMessage,
                                    onError = ::showMessage
                                )
                            },
                            onClearAllData = {
                                vm.clearAllLocalData {
                                    showMessage("Todos los datos locales fueron eliminados.")
                                }
                            },
                            onShowMessage = ::showMessage,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.REMINDERS) {
                        val vm: RemindersViewModel = viewModel(factory = AvanlyViewModelFactory.Reminders)
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        RemindersScreen(
                            uiState = uiState,
                            onBackClick = { navController.popBackStack() },
                            onCreateReminder = { navController.navigate(AvanlyRoutes.reminderForm()) },
                            onOpenReminder = { id -> navController.navigate(AvanlyRoutes.reminderForm(reminderId = id)) },
                            onToggleReminder = vm::toggleReminder,
                            onSnoozeReminder = { rem, mins ->
                                vm.snoozeReminderByMinutes(rem, mins)
                                showMessage("Recordatorio pospuesto $mins min.")
                            },
                            onDeleteReminder = { rem ->
                                vm.deleteReminder(rem)
                                showMessage("Recordatorio eliminado.")
                            }
                        )
                    }

                    composable(
                        route = AvanlyRoutes.REMINDER_FORM,
                        arguments = listOf(
                            navArgument("reminderId") { type = NavType.LongType; defaultValue = -1L },
                            navArgument("taskId") { type = NavType.LongType; defaultValue = -1L }
                        )
                    ) { entry ->
                        val remId = entry.arguments?.getLong("reminderId")?.takeIf { it > 0L }
                        val taskId = entry.arguments?.getLong("taskId")?.takeIf { it > 0L }
                        val vm: ReminderFormViewModel = viewModel(
                            factory = AvanlyViewModelFactory.reminderForm(remId, taskId)
                        )
                        val uiState by vm.uiState.collectAsStateWithLifecycle()
                        ReminderFormScreen(
                            uiState = uiState,
                            onTitleChange = vm::onTitleChange,
                            onDescriptionChange = vm::onDescriptionChange,
                            onDateChange = vm::onDateChange,
                            onTimeChange = vm::onTimeChange,
                            onRepeatModeChange = vm::onRepeatModeChange,
                            onRepeatIntervalChange = vm::onRepeatIntervalChange,
                            onRepeatUntilDateChange = vm::onRepeatUntilDateChange,
                            onMaxOccurrencesChange = vm::onMaxOccurrencesChange,
                            onTaskChange = vm::onTaskChange,
                            onEnabledChange = vm::onEnabledChange,
                            onSaveClick = {
                                vm.saveReminder {
                                    navController.popBackStack()
                                    showMessage("Recordatorio programado.")
                                }
                            },
                            onDeleteClick = {
                                vm.deleteReminder {
                                    navController.popBackStack()
                                    showMessage("Recordatorio eliminado.")
                                }
                            },
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.PERSONALIZATION) {
                        PersonalizationScreen(
                            preferences = preferences,
                            onSelectAccentColor = onSelectAccentColor,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectIconStyle = onSelectIconStyle,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(AvanlyRoutes.ABOUT) {
                        AboutScreen(onBackClick = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

@Composable
private fun AvanlyBottomBar(
    currentHierarchy: (String) -> Boolean,
    onNavigate: (String) -> Unit
) {
    val iconStyle = LocalIconStyle.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        androidx.compose.foundation.layout.Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentHierarchy(destination.route)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onNavigate(destination.route) },
                        icon = {
                            Icon(
                                imageVector = destination.icon(selected, iconStyle),
                                contentDescription = destination.label
                            )
                        },
                        label = {
                            Text(
                                text = destination.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = Color.Transparent,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AvanlyNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val iconStyle = LocalIconStyle.current
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.avanly_isotipo),
                    contentDescription = "Avanly",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(40.dp)
                        .padding(5.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(destination.route) },
                icon = {
                    Icon(
                        imageVector = destination.icon(selected, iconStyle),
                        contentDescription = destination.label
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
