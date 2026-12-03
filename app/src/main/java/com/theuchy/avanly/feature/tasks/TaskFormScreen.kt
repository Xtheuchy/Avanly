package com.theuchy.avanly.feature.tasks

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.designsystem.components.AvanlyConfirmDialog
import com.theuchy.avanly.core.designsystem.components.AvanlyDatePickerModal
import com.theuchy.avanly.core.designsystem.components.AvanlyFilterPill
import com.theuchy.avanly.core.designsystem.components.AvanlyLocalDatePickerModal
import com.theuchy.avanly.core.designsystem.components.AvanlyPrimaryButton
import com.theuchy.avanly.core.designsystem.components.AvanlyTimePickerModal
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.core.designsystem.theme.LocalIsDarkTheme
import com.theuchy.avanly.core.designsystem.theme.contentColor
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.RepeatIntervalPreset
import com.theuchy.avanly.domain.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun TaskFormScreen(
    uiState: TaskFormUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onStatusChange: (TaskStatus) -> Unit,
    onDueDateChange: (Long?) -> Unit,
    onProjectChange: (Long?) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onReminderDateTimeChange: (Long) -> Unit,
    onReminderRepeatModeChange: (ReminderRepeatMode) -> Unit,
    onReminderIntervalChange: (Int) -> Unit,
    onReminderMaxOccurrencesChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showProjectDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReminderDatePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    val todayStartMillis = remember {
        DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.now())
    }
    val effectiveMinDateMillis = maxOf(
        todayStartMillis,
        uiState.projectMinDateMillis ?: todayStartMillis
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onToggleReminder(true)
    }

    val selectedProject = uiState.selectedProject
    val selectedProjectName = selectedProject?.name ?: "Tarea independiente (sin proyecto)"

    val reminderLocalDt = remember(uiState.reminderDateTime) {
        uiState.reminderDateTime?.let { DateTimeFormatterUtil.millisToLocalDateTime(it) }
            ?: LocalDateTime.now().plusHours(1).withMinute(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        AvanlyTopBar(
            title = if (uiState.isEditMode) "Editar tarea" else "Nueva tarea",
            onBackClick = onBackClick,
            actions = {
                if (uiState.isEditMode) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar tarea",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = AvanlyDimens.ScreenHorizontalPadding,
                vertical = 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Título *",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        placeholder = { Text("Ej. Realizar diseño") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "description") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Descripción (opcional)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = onDescriptionChange,
                        placeholder = { Text("Agrega detalles...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "due_date") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (uiState.projectMaxDateMillis != null) "Fecha de entrega *" else "Fecha de entrega",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        onClick = { showDueDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (uiState.dueDate != null) {
                                    DateTimeFormatterUtil.formatDayDate(uiState.dueDate)
                                } else {
                                    "Seleccionar fecha"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (uiState.dueDate != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val minDate = uiState.projectMinDateMillis
                    val maxDate = uiState.projectMaxDateMillis
                    if (minDate != null || maxDate != null) {
                        val rangeInfo = when {
                            minDate != null && maxDate != null ->
                                "Rango del proyecto: ${DateTimeFormatterUtil.formatShortDate(minDate)} – ${DateTimeFormatterUtil.formatShortDate(maxDate)}"
                            maxDate != null ->
                                "Fecha límite del proyecto: hasta ${DateTimeFormatterUtil.formatShortDate(maxDate)}"
                            else ->
                                "Desde el inicio del proyecto: ${DateTimeFormatterUtil.formatShortDate(minDate)}"
                        }
                        Text(
                            text = rangeInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item(key = "priority") {
                val isDark = LocalIsDarkTheme.current
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Prioridad",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(Priority.HIGH, Priority.MEDIUM, Priority.LOW, Priority.URGENT).forEach { p ->
                            val selected = uiState.priority == p
                            val dotColor = p.contentColor(isDark)
                            Surface(
                                onClick = { onPriorityChange(p) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = p.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "status") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Estado",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskStatus.entries.forEach { status ->
                            AvanlyFilterPill(
                                label = status.label,
                                selected = uiState.status == status,
                                onClick = { onStatusChange(status) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "project_assign") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Asignar a proyecto",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        onClick = { showProjectDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = selectedProjectName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (uiState.projectId != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "reminder_section") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Programar recordatorio",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Avisos únicos o periódicos para esta tarea",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.hasReminder,
                                onCheckedChange = { checked ->
                                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onToggleReminder(checked)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        if (uiState.hasReminder) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { showReminderDatePicker = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = DateTimeFormatterUtil.formatDayDate(reminderLocalDt.toLocalDate()),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { showReminderTimePicker = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = DateTimeFormatterUtil.formatTime(reminderLocalDt.toLocalTime()),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReminderRepeatMode.entries.forEach { mode ->
                                    AvanlyFilterPill(
                                        label = mode.label,
                                        selected = uiState.reminderRepeatMode == mode,
                                        onClick = { onReminderRepeatModeChange(mode) }
                                    )
                                }
                            }

                            if (uiState.reminderRepeatMode != ReminderRepeatMode.ONCE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RepeatIntervalPreset.entries.forEach { preset ->
                                        AvanlyFilterPill(
                                            label = preset.label,
                                            selected = uiState.reminderIntervalMinutes == preset.minutes,
                                            onClick = { onReminderIntervalChange(preset.minutes) }
                                        )
                                    }
                                }
                            }

                            if (uiState.reminderRepeatMode == ReminderRepeatMode.COUNT) {
                                OutlinedTextField(
                                    value = uiState.reminderMaxOccurrencesText,
                                    onValueChange = onReminderMaxOccurrencesChange,
                                    label = { Text("Número de avisos") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.validationError != null) {
                item(key = "validation_error") {
                    Text(
                        text = uiState.validationError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item(key = "submit") {
                Spacer(modifier = Modifier.height(4.dp))
                AvanlyPrimaryButton(
                    text = "Guardar tarea",
                    onClick = onSaveClick
                )
            }
        }
    }

    if (showDueDatePicker) {
        AvanlyDatePickerModal(
            initialMillis = uiState.dueDate ?: uiState.projectMaxDateMillis ?: effectiveMinDateMillis,
            onDateSelected = { onDueDateChange(it) },
            onDismiss = { showDueDatePicker = false },
            allowClear = uiState.projectMaxDateMillis == null,
            onClear = { onDueDateChange(null) },
            minDateMillis = effectiveMinDateMillis,
            maxDateMillis = uiState.projectMaxDateMillis
        )
    }

    if (showReminderDatePicker) {
        AvanlyLocalDatePickerModal(
            initialDate = reminderLocalDt.toLocalDate(),
            onDateSelected = { pickedDate: LocalDate ->
                val combined = LocalDateTime.of(pickedDate, reminderLocalDt.toLocalTime())
                onReminderDateTimeChange(DateTimeFormatterUtil.localDateTimeToMillis(combined))
            },
            onDismiss = { showReminderDatePicker = false },
            minDateMillis = effectiveMinDateMillis,
            maxDateMillis = uiState.projectMaxDateMillis
        )
    }

    if (showReminderTimePicker) {
        AvanlyTimePickerModal(
            initialTime = reminderLocalDt.toLocalTime(),
            onTimeSelected = { pickedTime: LocalTime ->
                val combined = LocalDateTime.of(reminderLocalDt.toLocalDate(), pickedTime)
                onReminderDateTimeChange(DateTimeFormatterUtil.localDateTimeToMillis(combined))
            },
            onDismiss = { showReminderTimePicker = false }
        )
    }

    if (showProjectDialog) {
        AlertDialog(
            onDismissRequest = { showProjectDialog = false },
            title = { Text("Asignar a proyecto") },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.projectId == null,
                            onClick = {
                                onProjectChange(null)
                                showProjectDialog = false
                            }
                        )
                        Text(
                            text = "Sin proyecto (independiente)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    uiState.availableProjects.forEach { project ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.projectId == project.id,
                                onClick = {
                                    onProjectChange(project.id)
                                    showProjectDialog = false
                                }
                            )
                            Column {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (project.endDate != null) {
                                    Text(
                                        text = "Entrega: ${DateTimeFormatterUtil.formatShortDate(project.endDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AvanlyConfirmDialog(
            title = "Eliminar tarea",
            message = "¿Deseas eliminar esta tarea permanentemente?",
            confirmText = "Eliminar",
            onConfirm = {
                showDeleteDialog = false
                onDeleteClick()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
