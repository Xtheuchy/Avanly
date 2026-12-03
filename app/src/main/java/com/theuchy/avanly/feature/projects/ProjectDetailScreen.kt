package com.theuchy.avanly.feature.projects

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyConfirmDialog
import com.theuchy.avanly.core.designsystem.components.AvanlyPriorityBadge
import com.theuchy.avanly.core.designsystem.components.AvanlyProjectIconBadge
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.domain.model.ProjectAttachment
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.feature.tasks.TaskListCard

private enum class DetailSection {
    TASKS,
    NOTES,
    ATTACHMENTS,
    PROGRESS
}

@Composable
fun ProjectDetailScreen(
    uiState: ProjectDetailUiState,
    onBackClick: () -> Unit,
    onEditProject: (Long) -> Unit,
    onCreateTaskForProject: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskCompleted: (TaskItem) -> Unit,
    onSaveNotes: (String) -> Unit,
    onAddAttachment: (String, String, String) -> Unit,
    onDeleteAttachment: (Long) -> Unit,
    onUpdateStatus: (ProjectStatus) -> Unit,
    onDeleteProject: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSection by remember { mutableStateOf(DetailSection.TASKS) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var attachmentToDelete by remember { mutableStateOf<ProjectAttachment?>(null) }

    val attachDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider may not offer persistable permission; URI reference is still stored locally
            }
            val mimeType = context.contentResolver.getType(uri).orEmpty()
            var displayName = uri.lastPathSegment ?: "Archivo"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(nameIndex) ?: displayName
                }
            }
            onAddAttachment(displayName, uri.toString(), mimeType)
            activeSection = DetailSection.ATTACHMENTS
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        val projectStats = uiState.projectWithStats
        AvanlyTopBar(
            title = "Proyecto",
            onBackClick = onBackClick,
            actions = {
                if (projectStats != null) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Más opciones"
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Editar proyecto") },
                                onClick = {
                                    menuExpanded = false
                                    onEditProject(projectStats.project.id)
                                }
                            )
                            if (projectStats.project.status != ProjectStatus.COMPLETED) {
                                DropdownMenuItem(
                                    text = { Text("Marcar como completado") },
                                    onClick = {
                                        menuExpanded = false
                                        onUpdateStatus(ProjectStatus.COMPLETED)
                                    }
                                )
                            }
                            if (projectStats.project.status != ProjectStatus.ACTIVE) {
                                DropdownMenuItem(
                                    text = { Text("Reactivar proyecto") },
                                    onClick = {
                                        menuExpanded = false
                                        onUpdateStatus(ProjectStatus.ACTIVE)
                                    }
                                )
                            }
                            if (projectStats.project.status != ProjectStatus.ARCHIVED) {
                                DropdownMenuItem(
                                    text = { Text("Archivar") },
                                    onClick = {
                                        menuExpanded = false
                                        onUpdateStatus(ProjectStatus.ARCHIVED)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Eliminar proyecto", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }
            }
        )

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        if (projectStats == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No se encontró el proyecto.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        val project = projectStats.project
        val projectColor = Color(project.colorHex)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AvanlyDimens.ScreenHorizontalPadding,
                end = AvanlyDimens.ScreenHorizontalPadding,
                top = 6.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header_card") {
                AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvanlyProjectIconBadge(
                            iconKey = project.iconKey,
                            colorHex = project.colorHex,
                            size = 54.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (project.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = project.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "${projectStats.progressPercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { projectStats.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = projectColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            item(key = "metadata_row") {
                AvanlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Inicio",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateTimeFormatterUtil.formatShortDate(project.startDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier.height(48.dp),
                            color = MaterialTheme.colorScheme.outline
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Entrega",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateTimeFormatterUtil.formatShortDate(project.endDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier.height(48.dp),
                            color = MaterialTheme.colorScheme.outline
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrackChanges,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Prioridad",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AvanlyPriorityBadge(priority = project.priority)
                        }
                    }
                }
            }

            item(key = "sections_card") {
                AvanlyCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    ProjectDetailMenuRow(
                        icon = Icons.Filled.CheckBox,
                        label = "Tareas (${uiState.tasks.size})",
                        selected = activeSection == DetailSection.TASKS,
                        onClick = { activeSection = DetailSection.TASKS }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    ProjectDetailMenuRow(
                        icon = Icons.Filled.Description,
                        label = "Notas",
                        selected = activeSection == DetailSection.NOTES,
                        onClick = { activeSection = DetailSection.NOTES }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    ProjectDetailMenuRow(
                        icon = Icons.Filled.AttachFile,
                        label = "Archivos (${uiState.attachments.size})",
                        selected = activeSection == DetailSection.ATTACHMENTS,
                        onClick = { activeSection = DetailSection.ATTACHMENTS }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    ProjectDetailMenuRow(
                        icon = Icons.Filled.BarChart,
                        label = "Progreso",
                        selected = activeSection == DetailSection.PROGRESS,
                        onClick = { activeSection = DetailSection.PROGRESS }
                    )
                }
            }

            when (activeSection) {
                DetailSection.TASKS -> {
                    item(key = "tasks_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tareas del proyecto",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = { onCreateTaskForProject(project.id) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nueva tarea")
                            }
                        }
                    }

                    if (uiState.tasks.isEmpty()) {
                        item(key = "no_project_tasks") {
                            AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Aún no hay tareas asociadas a este proyecto.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.tasks,
                            key = { "proj_task_${it.id}" }
                        ) { task ->
                            TaskListCard(
                                task = task,
                                onClick = { onOpenTask(task.id) },
                                onToggleCompleted = { onToggleTaskCompleted(task) }
                            )
                        }
                    }
                }

                DetailSection.NOTES -> {
                    item(key = "notes_section") {
                        AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Notas del proyecto",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { showNotesDialog = true }) {
                                    Text(if (project.notes.isBlank()) "Agregar nota" else "Editar")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = project.notes.ifBlank {
                                    "Sin notas registradas. Toca \"Agregar nota\" para guardar apuntes importantes."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (project.notes.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }

                DetailSection.ATTACHMENTS -> {
                    item(key = "attachments_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Archivos vinculados",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { attachDocumentLauncher.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Adjuntar")
                            }
                        }
                    }

                    if (uiState.attachments.isEmpty()) {
                        item(key = "no_attachments") {
                            AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Sin archivos vinculados. Puedes asociar documentos o imágenes de tu dispositivo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.attachments,
                            key = { "att_${it.id}" }
                        ) { attachment ->
                            AttachmentRowCard(
                                attachment = attachment,
                                onOpen = {
                                    try {
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(
                                                Uri.parse(attachment.uri),
                                                attachment.mimeType.ifBlank { "*/*" }
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(viewIntent)
                                    } catch (_: Exception) {
                                        onShowMessage("No se encontró una aplicación para abrir este archivo.")
                                    }
                                },
                                onDelete = { attachmentToDelete = attachment }
                            )
                        }
                    }
                }

                DetailSection.PROGRESS -> {
                    item(key = "progress_breakdown") {
                        AvanlyCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Resumen de avance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            ProgressBreakdownRow("Tareas totales", projectStats.totalTasks.toString())
                            ProgressBreakdownRow("Completadas", projectStats.completedTasks.toString())
                            ProgressBreakdownRow("En progreso", projectStats.inProgressTasks.toString())
                            ProgressBreakdownRow("Pendientes", projectStats.pendingTasks.toString())
                            ProgressBreakdownRow("Estado del proyecto", project.status.label)
                        }
                    }
                }
            }
        }

        if (showNotesDialog) {
            var draftNotes by remember(project.notes) { mutableStateOf(project.notes) }
            AlertDialog(
                onDismissRequest = { showNotesDialog = false },
                title = { Text("Notas del proyecto") },
                text = {
                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { draftNotes = it },
                        placeholder = { Text("Escribe ideas, enlaces o acuerdos...") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onSaveNotes(draftNotes)
                            showNotesDialog = false
                        }
                    ) {
                        Text("Guardar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNotesDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        if (showDeleteDialog) {
            AvanlyConfirmDialog(
                title = "Eliminar proyecto",
                message = "¿Deseas eliminar \"${project.name}\"? Se eliminarán también sus ${uiState.tasks.size} tareas asociadas.",
                confirmText = "Eliminar",
                onConfirm = {
                    showDeleteDialog = false
                    onDeleteProject()
                },
                onDismiss = { showDeleteDialog = false }
            )
        }

        attachmentToDelete?.let { targetAttachment ->
            AvanlyConfirmDialog(
                title = "Eliminar archivo vinculado",
                message = "¿Deseas desvincular y eliminar \"${targetAttachment.name}\" de este proyecto?",
                confirmText = "Eliminar",
                onConfirm = {
                    onDeleteAttachment(targetAttachment.id)
                    attachmentToDelete = null
                },
                onDismiss = { attachmentToDelete = null }
            )
        }
    }
}

@Composable
private fun ProjectDetailMenuRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AttachmentRowCard(
    attachment: ProjectAttachment,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    AvanlyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AttachFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachment.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateTimeFormatterUtil.formatShortDate(attachment.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Quitar archivo",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun ProgressBreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
