package com.theuchy.avanly.core.designsystem.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.theuchy.avanly.core.designsystem.theme.AvanlyTheme
import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import com.theuchy.avanly.domain.model.ThemeMode
import com.theuchy.avanly.domain.model.UserPreferences
import com.theuchy.avanly.feature.agenda.AgendaScreen
import com.theuchy.avanly.feature.agenda.AgendaUiState
import com.theuchy.avanly.feature.home.HomeScreen
import com.theuchy.avanly.feature.home.HomeUiState
import com.theuchy.avanly.feature.projects.ProjectsScreen
import com.theuchy.avanly.feature.projects.ProjectsUiState
import com.theuchy.avanly.feature.settings.PersonalizationScreen
import java.time.LocalDate

private val sampleHomeUiState = HomeUiState(
    stats = DashboardStats(
        activeProjectsCount = 3,
        totalProjectsCount = 4,
        completedProjectsCount = 1,
        totalTasksCount = 30,
        completedTasksCount = 18,
        inProgressTasksCount = 7,
        pendingTasksCount = 5,
        todayEventsCount = 2,
        totalEventsCount = 4,
        upcomingRemindersCount = 2,
        urgentTasksCount = 1,
        overdueTasksCount = 0
    ),
    todayTasks = listOf(
        TaskItem(id = 1, title = "Revisar avances del proyecto", priority = Priority.HIGH),
        TaskItem(id = 2, title = "Entregar informe", priority = Priority.MEDIUM, status = TaskStatus.IN_PROGRESS)
    )
)

@Preview(name = "Inicio - Teléfono Claro", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenLightPreview() {
    AvanlyTheme(themeMode = ThemeMode.LIGHT) {
        HomeScreen(
            uiState = sampleHomeUiState,
            onOpenReminders = {},
            onNavigateToProjects = {},
            onNavigateToTasks = {},
            onNavigateToAgenda = {},
            onOpenProject = {},
            onToggleTaskCompleted = {},
            onOpenTask = {}
        )
    }
}

@Preview(name = "Inicio - Tema Oscuro", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenDarkPreview() {
    AvanlyTheme(themeMode = ThemeMode.DARK, accentColor = AccentColorOption.RED) {
        HomeScreen(
            uiState = sampleHomeUiState,
            onOpenReminders = {},
            onNavigateToProjects = {},
            onNavigateToTasks = {},
            onNavigateToAgenda = {},
            onOpenProject = {},
            onToggleTaskCompleted = {},
            onOpenTask = {}
        )
    }
}

@Preview(name = "Proyectos - Tablet Adaptativo", showBackground = true, widthDp = 840, heightDp = 600)
@Composable
private fun ProjectsTabletPreview() {
    AvanlyTheme(themeMode = ThemeMode.LIGHT) {
        ProjectsScreen(
            uiState = ProjectsUiState(
                projects = listOf(
                    ProjectWithStats(
                        project = Project(id = 1, name = "Desarrollo web", colorHex = 0xFF7C3AED, iconKey = ProjectIconKey.CODE),
                        totalTasks = 8,
                        completedTasks = 5
                    ),
                    ProjectWithStats(
                        project = Project(id = 2, name = "Juego Roblox", colorHex = 0xFFF59E0B, iconKey = ProjectIconKey.GAME),
                        totalTasks = 6,
                        completedTasks = 2
                    )
                )
            ),
            isExpandedWidth = true,
            onSelectStatus = {},
            onSearchQueryChange = {},
            onCreateProject = {},
            onOpenProject = {},
            onEditProject = {},
            onChangeProjectStatus = { _, _ -> },
            onDeleteProject = {}
        )
    }
}

@Preview(name = "Agenda - Teléfono", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AgendaPreview() {
    AvanlyTheme(themeMode = ThemeMode.LIGHT) {
        AgendaScreen(
            uiState = AgendaUiState(
                selectedDate = LocalDate.of(2027, 1, 23),
                eventsForSelectedDate = listOf(
                    AgendaEvent(
                        id = 1,
                        title = "Reunión de equipo",
                        startDateTime = 1_800_700_000_000L,
                        eventType = AgendaEventType.EVENT
                    )
                )
            ),
            onSelectDate = {},
            onCreateEvent = {},
            onOpenEvent = {},
            onOpenTask = {},
            onToggleTaskCompleted = {}
        )
    }
}

@Preview(name = "Personalización", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PersonalizationPreview() {
    AvanlyTheme(themeMode = ThemeMode.LIGHT, accentColor = AccentColorOption.RED) {
        PersonalizationScreen(
            preferences = UserPreferences(
                themeMode = ThemeMode.LIGHT,
                accentColor = AccentColorOption.RED,
                iconStyle = IconStyle.MODERN
            ),
            onSelectAccentColor = {},
            onSelectThemeMode = {},
            onSelectIconStyle = {},
            onBackClick = {}
        )
    }
}
