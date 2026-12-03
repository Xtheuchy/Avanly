package com.theuchy.avanly.feature.projects

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyConfirmDialog
import com.theuchy.avanly.core.designsystem.components.AvanlyEmptyState
import com.theuchy.avanly.core.designsystem.components.AvanlyFilterPill
import com.theuchy.avanly.core.designsystem.components.AvanlyProjectIconBadge
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ProjectWithStats

data class ProjectsUiState(
    val isLoading: Boolean = false,
    val selectedStatus: ProjectStatus = ProjectStatus.ACTIVE,
    val searchQuery: String = "",
    val projects: List<ProjectWithStats> = emptyList(),
    val errorMessage: String? = null
)

@Composable
fun ProjectsScreen(
    uiState: ProjectsUiState,
    isExpandedWidth: Boolean,
    onSelectStatus: (ProjectStatus) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCreateProject: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onEditProject: (Long) -> Unit,
    onChangeProjectStatus: (Project, ProjectStatus) -> Unit,
    onDeleteProject: (Project) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<Project?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AvanlyTopBar(
                title = "Proyectos",
                actions = {
                    IconButton(onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchQueryChange("")
                    }) {
                        Icon(
                            imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = if (showSearch) "Cerrar búsqueda" else "Buscar proyectos"
                        )
                    }
                }
            )

            if (showSearch) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Buscar proyecto...") },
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
                    .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProjectStatus.entries.forEach { status ->
                    AvanlyFilterPill(
                        label = status.label,
                        selected = uiState.selectedStatus == status,
                        onClick = { onSelectStatus(status) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.projects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AvanlyEmptyState(
                        icon = Icons.Outlined.FolderOpen,
                        title = when (uiState.selectedStatus) {
                            ProjectStatus.ACTIVE -> "No hay proyectos activos"
                            ProjectStatus.COMPLETED -> "No hay proyectos completados"
                            ProjectStatus.ARCHIVED -> "No hay proyectos archivados"
                        },
                        subtitle = "Crea un proyecto para organizar tus tareas, fechas y progreso.",
                        actionLabel = if (uiState.selectedStatus == ProjectStatus.ACTIVE) "Nuevo proyecto" else null,
                        onActionClick = if (uiState.selectedStatus == ProjectStatus.ACTIVE) onCreateProject else null,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = if (isExpandedWidth) GridCells.Adaptive(320.dp) else GridCells.Fixed(1),
                    contentPadding = PaddingValues(
                        start = AvanlyDimens.ScreenHorizontalPadding,
                        end = AvanlyDimens.ScreenHorizontalPadding,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.projects,
                        key = { it.project.id }
                    ) { item ->
                        ProjectListCard(
                            item = item,
                            onClick = { onOpenProject(item.project.id) },
                            onEdit = { onEditProject(item.project.id) },
                            onChangeStatus = { newStatus -> onChangeProjectStatus(item.project, newStatus) },
                            onDeleteRequest = { projectToDelete = item.project }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateProject,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Crear proyecto"
            )
        }
    }

    projectToDelete?.let { project ->
        AvanlyConfirmDialog(
            title = "Eliminar proyecto",
            message = "¿Seguro que deseas eliminar \"${project.name}\"? También se eliminarán las tareas y archivos asociados.",
            confirmText = "Eliminar",
            onConfirm = {
                onDeleteProject(project)
                projectToDelete = null
            },
            onDismiss = { projectToDelete = null }
        )
    }
}

@Composable
private fun ProjectListCard(
    item: ProjectWithStats,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onChangeStatus: (ProjectStatus) -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val projectColor = Color(item.project.colorHex)

    AvanlyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvanlyProjectIconBadge(
                iconKey = item.project.iconKey,
                colorHex = item.project.colorHex
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.totalTasks} tareas · ${item.progressPercent}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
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
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Opciones del proyecto",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Editar") },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    if (item.project.status != ProjectStatus.ACTIVE) {
                        DropdownMenuItem(
                            text = { Text("Mover a activos") },
                            onClick = {
                                menuExpanded = false
                                onChangeStatus(ProjectStatus.ACTIVE)
                            }
                        )
                    }
                    if (item.project.status != ProjectStatus.COMPLETED) {
                        DropdownMenuItem(
                            text = { Text("Marcar como completado") },
                            onClick = {
                                menuExpanded = false
                                onChangeStatus(ProjectStatus.COMPLETED)
                            }
                        )
                    }
                    if (item.project.status != ProjectStatus.ARCHIVED) {
                        DropdownMenuItem(
                            text = { Text("Archivar") },
                            onClick = {
                                menuExpanded = false
                                onChangeStatus(ProjectStatus.ARCHIVED)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDeleteRequest()
                        }
                    )
                }
            }
        }
    }
}
