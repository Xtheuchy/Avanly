package com.theuchy.avanly.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.R
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyCircularProgressRing
import com.theuchy.avanly.core.designsystem.components.AvanlyEmptyState
import com.theuchy.avanly.core.designsystem.components.AvanlyPriorityBadge
import com.theuchy.avanly.core.designsystem.components.AvanlyProjectIconBadge
import com.theuchy.avanly.core.designsystem.components.AvanlySectionHeader
import com.theuchy.avanly.core.designsystem.theme.AvanlyColors
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.domain.model.DashboardStats
import com.theuchy.avanly.domain.model.ProjectWithStats
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus

data class HomeUiState(
    val isLoading: Boolean = false,
    val stats: DashboardStats = DashboardStats(),
    val todayTasks: List<TaskItem> = emptyList(),
    val recentProjects: List<ProjectWithStats> = emptyList(),
    val upcomingReminders: List<Reminder> = emptyList(),
    val errorMessage: String? = null
)

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenReminders: () -> Unit,
    onNavigateToProjects: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToAgenda: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onToggleTaskCompleted: (TaskItem) -> Unit,
    onOpenTask: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(AvanlyDimens.SectionSpacing)
    ) {
        item(key = "header") {
            AvanlyHomeCurvedHeader(
                upcomingRemindersCount = uiState.stats.upcomingRemindersCount,
                onBellClick = onOpenReminders
            )
        }

        item(key = "greeting") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
            ) {
                Text(
                    text = "Hola",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Organiza tus proyectos, tareas y metas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "progress_card") {
            OverallProgressCard(
                stats = uiState.stats,
                modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
            )
        }

        item(key = "quick_summary") {
            QuickSummaryRow(
                stats = uiState.stats,
                onProjectsClick = onNavigateToProjects,
                onTasksClick = onNavigateToTasks,
                onAgendaClick = onNavigateToAgenda,
                modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
            )
        }

        item(key = "today_header") {
            AvanlySectionHeader(
                title = "Actividad de hoy",
                actionLabel = "Ver todo",
                onActionClick = onNavigateToTasks,
                modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
            )
        }

        if (uiState.todayTasks.isEmpty()) {
            item(key = "today_empty") {
                AvanlyEmptyState(
                    icon = Icons.Outlined.EventAvailable,
                    title = "Sin actividades para hoy",
                    subtitle = "Tus tareas con fecha de hoy o pendientes aparecerán aquí.",
                    modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                )
            }
        } else {
            item(key = "today_list") {
                AvanlyCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    uiState.todayTasks.forEachIndexed { index, task ->
                        TodayTaskRow(
                            task = task,
                            onToggle = { onToggleTaskCompleted(task) },
                            onClick = { onOpenTask(task.id) }
                        )
                        if (index < uiState.todayTasks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        if (uiState.recentProjects.isNotEmpty()) {
            item(key = "recent_projects_header") {
                AvanlySectionHeader(
                    title = "Proyectos recientes",
                    actionLabel = "Ver todos",
                    onActionClick = onNavigateToProjects,
                    modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                )
            }
            items(
                items = uiState.recentProjects.take(3),
                key = { "recent_project_${it.project.id}" }
            ) { item ->
                RecentProjectMiniCard(
                    item = item,
                    onClick = { onOpenProject(item.project.id) },
                    modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                )
            }
        }

        item(key = "upcoming_reminders_header") {
            AvanlySectionHeader(
                title = "Próximos recordatorios",
                actionLabel = "Gestionar",
                onActionClick = onOpenReminders,
                modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
            )
        }

        if (uiState.upcomingReminders.isEmpty()) {
            item(key = "reminders_empty") {
                AvanlyEmptyState(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "Sin recordatorios próximos",
                    subtitle = "Activa recordatorios desde tareas o desde la campana superior.",
                    modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                )
            }
        } else {
            item(key = "reminders_card") {
                AvanlyCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    uiState.upcomingReminders.take(3).forEachIndexed { index, reminder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenReminders)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reminder.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateTimeFormatterUtil.formatRelativeDateTime(reminder.reminderDateTime),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (index < uiState.upcomingReminders.take(3).lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        item(key = "integrated_reports") {
            IntegratedReportsCard(
                stats = uiState.stats,
                modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
            )
        }
    }
}

@Composable
private fun AvanlyHomeCurvedHeader(
    upcomingRemindersCount: Int,
    onBellClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryDark = Color(
        red = (primary.red * 0.82f).coerceIn(0f, 1f),
        green = (primary.green * 0.82f).coerceIn(0f, 1f),
        blue = (primary.blue * 0.82f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(primaryDark, primary))
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, h * 0.55f)
                cubicTo(
                    w * 0.28f, -h * 0.15f,
                    w * 0.72f, h * 1.15f,
                    w, h * 0.35f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = path, color = bgColor)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 34.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.avanly_isotipo),
                        contentDescription = "Isotipo de Avanly",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(34.dp)
                            .padding(4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Avanly",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Box {
                IconButton(onClick = onBellClick) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Recordatorios",
                        tint = Color.White
                    )
                }
                if (upcomingRemindersCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
private fun OverallProgressCard(
    stats: DashboardStats,
    modifier: Modifier = Modifier
) {
    AvanlyCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Tu progreso general",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AvanlyCircularProgressRing(
                percent = stats.overallProgressPercent,
                size = 94.dp,
                strokeWidth = 10.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProgressMetricRow(
                    icon = Icons.Filled.CheckCircle,
                    iconTint = AvanlyColors.StatusSuccess,
                    label = "Completadas",
                    count = stats.completedTasksCount
                )
                ProgressMetricRow(
                    icon = Icons.Filled.HourglassBottom,
                    iconTint = AvanlyColors.StatusInfo,
                    label = "En progreso",
                    count = stats.inProgressTasksCount
                )
                ProgressMetricRow(
                    icon = Icons.Filled.RadioButtonUnchecked,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "Pendientes",
                    count = stats.pendingTasksCount
                )
            }
        }
    }
}

@Composable
private fun ProgressMetricRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    count: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickSummaryRow(
    stats: DashboardStats,
    onProjectsClick: () -> Unit,
    onTasksClick: () -> Unit,
    onAgendaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SummaryMetricTile(
            icon = Icons.Filled.Folder,
            iconTint = AvanlyColors.SummaryProjectsAmber,
            title = "Proyectos",
            subtitle = "${stats.activeProjectsCount} activos",
            onClick = onProjectsClick,
            modifier = Modifier.weight(1f)
        )
        SummaryMetricTile(
            icon = Icons.Filled.TaskAlt,
            iconTint = AvanlyColors.SummaryTasksPurple,
            title = "Tareas",
            subtitle = "${stats.totalTasksCount} en total",
            onClick = onTasksClick,
            modifier = Modifier.weight(1f)
        )
        SummaryMetricTile(
            icon = Icons.Filled.CalendarMonth,
            iconTint = AvanlyColors.SummaryAgendaRed,
            title = "Agenda",
            subtitle = "${stats.totalEventsCount} eventos",
            onClick = onAgendaClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryMetricTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AvanlyCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TodayTaskRow(
    task: TaskItem,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val isCompleted = task.status == TaskStatus.COMPLETED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Checkbox(
            checked = isCompleted,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (task.projectName != null) {
                Text(
                    text = task.projectName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (task.dueDate != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = DateTimeFormatterUtil.formatShortDate(task.dueDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
            AvanlyPriorityBadge(priority = task.priority)
        }
    }
}

@Composable
private fun RecentProjectMiniCard(
    item: ProjectWithStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val projectColor = Color(item.project.colorHex)
    AvanlyCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvanlyProjectIconBadge(
                iconKey = item.project.iconKey,
                colorHex = item.project.colorHex,
                size = 44.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.totalTasks} tareas · ${item.progressPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = projectColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun IntegratedReportsCard(
    stats: DashboardStats,
    modifier: Modifier = Modifier
) {
    AvanlyCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Assessment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Reportes y métricas",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReportStatPill(
                label = "Completados",
                value = "${stats.completedProjectsCount}/${stats.totalProjectsCount}",
                subtitle = "Proyectos",
                modifier = Modifier.weight(1f)
            )
            ReportStatPill(
                label = "Urgentes",
                value = stats.urgentTasksCount.toString(),
                subtitle = "Tareas activas",
                modifier = Modifier.weight(1f)
            )
            ReportStatPill(
                label = "Vencidas",
                value = stats.overdueTasksCount.toString(),
                subtitle = "Por atender",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ReportStatPill(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
