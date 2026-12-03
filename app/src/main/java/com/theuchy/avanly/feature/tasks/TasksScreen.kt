package com.theuchy.avanly.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyEmptyState
import com.theuchy.avanly.core.designsystem.components.AvanlyFilterPill
import com.theuchy.avanly.core.designsystem.components.AvanlyPriorityBadge
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus

enum class TaskFilterOption(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    IN_PROGRESS("En progreso"),
    COMPLETED("Completadas")
}

data class TasksUiState(
    val isLoading: Boolean = false,
    val selectedFilter: TaskFilterOption = TaskFilterOption.ALL,
    val searchQuery: String = "",
    val tasks: List<TaskItem> = emptyList(),
    val errorMessage: String? = null
)

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    isExpandedWidth: Boolean,
    onSelectFilter: (TaskFilterOption) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCreateTask: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskCompleted: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AvanlyTopBar(
                title = "Tareas",
                actions = {
                    IconButton(onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchQueryChange("")
                    }) {
                        Icon(
                            imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = if (showSearch) "Cerrar búsqueda" else "Buscar tareas"
                        )
                    }
                }
            )

            if (showSearch) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Buscar tarea...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                        .padding(bottom = 10.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskFilterOption.entries.forEach { option ->
                    AvanlyFilterPill(
                        label = option.label,
                        selected = uiState.selectedFilter == option,
                        onClick = { onSelectFilter(option) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AvanlyEmptyState(
                        icon = Icons.Outlined.CheckBox,
                        title = "No hay tareas en esta vista",
                        subtitle = "Crea tareas independientes o vincúlalas a un proyecto para darles seguimiento.",
                        actionLabel = "Nueva tarea",
                        onActionClick = onCreateTask,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = if (isExpandedWidth) GridCells.Adaptive(340.dp) else GridCells.Fixed(1),
                    contentPadding = PaddingValues(
                        start = AvanlyDimens.ScreenHorizontalPadding,
                        end = AvanlyDimens.ScreenHorizontalPadding,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.tasks,
                        key = { it.id }
                    ) { task ->
                        TaskListCard(
                            task = task,
                            onClick = { onOpenTask(task.id) },
                            onToggleCompleted = { onToggleTaskCompleted(task) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateTask,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Nueva tarea"
            )
        }
    }
}

@Composable
fun TaskListCard(
    task: TaskItem,
    onClick: () -> Unit,
    onToggleCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompleted = task.status == TaskStatus.COMPLETED
    AvanlyCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isCompleted,
                onCheckedChange = { onToggleCompleted() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary
                )
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (task.dueDate != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = DateTimeFormatterUtil.formatDayDate(task.dueDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!task.projectName.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = task.projectName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            AvanlyPriorityBadge(priority = task.priority)
        }
    }
}
