package com.theuchy.avanly.feature.reminders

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyConfirmDialog
import com.theuchy.avanly.core.designsystem.components.AvanlyEmptyState
import com.theuchy.avanly.core.designsystem.components.AvanlyFilterPill
import com.theuchy.avanly.core.designsystem.components.AvanlyLocalDatePickerModal
import com.theuchy.avanly.core.designsystem.components.AvanlyPrimaryButton
import com.theuchy.avanly.core.designsystem.components.AvanlyTimePickerModal
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.RepeatIntervalPreset
import java.time.LocalDate
import java.time.LocalTime

data class RemindersUiState(
    val isLoading: Boolean = false,
    val reminders: List<Reminder> = emptyList(),
    val errorMessage: String? = null
)

@Composable
fun RemindersScreen(
    uiState: RemindersUiState,
    onBackClick: () -> Unit,
    onCreateReminder: () -> Unit,
    onOpenReminder: (Long) -> Unit,
    onToggleReminder: (Reminder, Boolean) -> Unit,
    onSnoozeReminder: (Reminder, Int) -> Unit = { _, _ -> },
    onDeleteReminder: (Reminder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var reminderToDelete by remember { mutableStateOf<Reminder?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        AvanlyTopBar(
            title = "Recordatorios",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = onCreateReminder) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Nuevo recordatorio",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        if (uiState.reminders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                AvanlyEmptyState(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "No hay recordatorios creados",
                    subtitle = "Programa avisos únicos o periódicos para tus tareas y eventos importantes.",
                    actionLabel = "Crear recordatorio",
                    onActionClick = onCreateReminder,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = AvanlyDimens.ScreenHorizontalPadding,
                    vertical = 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.reminders,
                    key = { it.id }
                ) { reminder ->
                    ReminderRowCard(
                        reminder = reminder,
                        onClick = { onOpenReminder(reminder.id) },
                        onToggle = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onToggleReminder(reminder, enabled)
                        },
                        onSnooze = { mins -> onSnoozeReminder(reminder, mins) },
                        onDeleteRequest = { reminderToDelete = reminder }
                    )
                }
            }
        }
    }

    reminderToDelete?.let { target ->
        AvanlyConfirmDialog(
            title = "Eliminar recordatorio",
            message = "¿Deseas eliminar \"${target.title}\" y cancelar sus avisos programados?",
            confirmText = "Eliminar",
            onConfirm = {
                onDeleteReminder(target)
                reminderToDelete = null
            },
            onDismiss = { reminderToDelete = null }
        )
    }
}

@Composable
private fun ReminderRowCard(
    reminder: Reminder,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onSnooze: (Int) -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val recurrenceLabel = reminder.recurrenceBadgeText()

    AvanlyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (reminder.isEnabled) {
                    Icons.Outlined.NotificationsActive
                } else {
                    Icons.Outlined.NotificationsNone
                },
                contentDescription = null,
                tint = if (reminder.isEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateTimeFormatterUtil.formatRelativeDateTime(reminder.reminderDateTime),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recurrenceLabel != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = recurrenceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = reminder.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Más acciones",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Posponer 15 min") },
                        onClick = {
                            menuExpanded = false
                            onSnooze(15)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Posponer 1 hora") },
                        onClick = {
                            menuExpanded = false
                            onSnooze(60)
                        }
                    )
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

@Composable
fun ReminderFormScreen(
    uiState: ReminderFormUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onRepeatModeChange: (ReminderRepeatMode) -> Unit,
    onRepeatIntervalChange: (Int) -> Unit,
    onRepeatUntilDateChange: (LocalDate) -> Unit,
    onMaxOccurrencesChange: (String) -> Unit,
    onTaskChange: (Long?) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showUntilDatePicker by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val todayStartMillis = remember {
        DateTimeFormatterUtil.localDateToStartOfDayMillis(LocalDate.now())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onSaveClick()
    }

    val selectedTaskTitle = uiState.availableTasks
        .firstOrNull { it.id == uiState.taskId }
        ?.title ?: "Recordatorio independiente"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        AvanlyTopBar(
            title = if (uiState.isEditMode) "Editar recordatorio" else "Nuevo recordatorio",
            onBackClick = onBackClick,
            actions = {
                if (uiState.isEditMode) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar recordatorio",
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
                    Text("Título *", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        placeholder = { Text("Ej. Revisar avances") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "desc") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Descripción (opcional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = onDescriptionChange,
                        placeholder = { Text("Nota breve para la notificación...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "datetime") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Primer aviso (fecha y hora)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(DateTimeFormatterUtil.formatDayDate(uiState.date), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Surface(
                            onClick = { showTimePicker = true },
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(DateTimeFormatterUtil.formatTime(uiState.time), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            item(key = "recurrence_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Frecuencia del recordatorio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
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
                                    selected = uiState.repeatMode == mode,
                                    onClick = { onRepeatModeChange(mode) }
                                )
                            }
                        }

                        if (uiState.repeatMode != ReminderRepeatMode.ONCE) {
                            Text(
                                text = "¿Cada cuánto tiempo notificar?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RepeatIntervalPreset.entries.forEach { preset ->
                                    AvanlyFilterPill(
                                        label = preset.label,
                                        selected = uiState.repeatIntervalMinutes == preset.minutes,
                                        onClick = { onRepeatIntervalChange(preset.minutes) }
                                    )
                                }
                            }
                        }

                        if (uiState.repeatMode == ReminderRepeatMode.UNTIL_DEADLINE) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Repetir hasta la fecha límite",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    onClick = { showUntilDatePicker = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = DateTimeFormatterUtil.formatDayDate(uiState.repeatUntilDate),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                    }
                                }
                            }
                        }

                        if (uiState.repeatMode == ReminderRepeatMode.COUNT) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "¿Cuántas veces deseas recibir el aviso?",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("2", "3", "5", "10").forEach { presetCount ->
                                        AvanlyFilterPill(
                                            label = "$presetCount veces",
                                            selected = uiState.maxOccurrencesText == presetCount,
                                            onClick = { onMaxOccurrencesChange(presetCount) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = uiState.maxOccurrencesText,
                                    onValueChange = onMaxOccurrencesChange,
                                    label = { Text("Cantidad de avisos") },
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

            item(key = "task_link") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Vincular a tarea (opcional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Surface(
                        onClick = { showTaskDialog = true },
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
                            Icon(Icons.Filled.CheckBox, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = selectedTaskTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }

            item(key = "enabled_switch") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recordatorio activo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Programar alarma local en el dispositivo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = uiState.isEnabled,
                            onCheckedChange = onEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            if (uiState.validationError != null) {
                item(key = "error") {
                    Text(
                        text = uiState.validationError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item(key = "save_btn") {
                AvanlyPrimaryButton(
                    text = "Guardar recordatorio",
                    onClick = {
                        if (uiState.isEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSaveClick()
                        }
                    }
                )
            }
        }
    }

    if (showDatePicker) {
        AvanlyLocalDatePickerModal(
            initialDate = uiState.date,
            onDateSelected = onDateChange,
            onDismiss = { showDatePicker = false },
            minDateMillis = todayStartMillis
        )
    }

    if (showTimePicker) {
        AvanlyTimePickerModal(
            initialTime = uiState.time,
            onTimeSelected = onTimeChange,
            onDismiss = { showTimePicker = false }
        )
    }

    if (showUntilDatePicker) {
        val minUntilMillis = maxOf(
            todayStartMillis,
            DateTimeFormatterUtil.localDateToStartOfDayMillis(uiState.date)
        )
        AvanlyLocalDatePickerModal(
            initialDate = uiState.repeatUntilDate,
            onDateSelected = onRepeatUntilDateChange,
            onDismiss = { showUntilDatePicker = false },
            minDateMillis = minUntilMillis
        )
    }

    if (showTaskDialog) {
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text("Asociar con tarea") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = uiState.taskId == null,
                            onClick = {
                                onTaskChange(null)
                                showTaskDialog = false
                            }
                        )
                        Text("Independiente (sin tarea)", style = MaterialTheme.typography.bodyMedium)
                    }
                    uiState.availableTasks.take(15).forEach { task ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = uiState.taskId == task.id,
                                onClick = {
                                    onTaskChange(task.id)
                                    showTaskDialog = false
                                }
                            )
                            Text(task.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTaskDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showDeleteDialog) {
        AvanlyConfirmDialog(
            title = "Eliminar recordatorio",
            message = "¿Deseas eliminar permanentemente este recordatorio?",
            confirmText = "Eliminar",
            onConfirm = {
                showDeleteDialog = false
                onDeleteClick()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
