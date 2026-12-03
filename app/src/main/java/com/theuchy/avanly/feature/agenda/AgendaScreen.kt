package com.theuchy.avanly.feature.agenda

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theuchy.avanly.core.common.DateTimeFormatterUtil
import com.theuchy.avanly.core.designsystem.components.AvanlyCard
import com.theuchy.avanly.core.designsystem.components.AvanlyEmptyState
import com.theuchy.avanly.core.designsystem.components.AvanlyTopBar
import com.theuchy.avanly.core.designsystem.components.accentColor
import com.theuchy.avanly.core.designsystem.components.containerTint
import com.theuchy.avanly.core.designsystem.components.toImageVector
import com.theuchy.avanly.core.designsystem.theme.AvanlyDimens
import com.theuchy.avanly.core.designsystem.theme.LocalIsDarkTheme
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.feature.tasks.TaskListCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class AgendaUiState(
    val isLoading: Boolean = false,
    val selectedDate: LocalDate = LocalDate.now(),
    val eventsForSelectedDate: List<AgendaEvent> = emptyList(),
    val tasksForSelectedDate: List<TaskItem> = emptyList(),
    val datesWithActivity: Set<LocalDate> = emptySet(),
    val errorMessage: String? = null
)

@Composable
fun AgendaScreen(
    uiState: AgendaUiState,
    onSelectDate: (LocalDate) -> Unit,
    onCreateEvent: (LocalDate) -> Unit,
    onOpenEvent: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTaskCompleted: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedMonthView by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "agenda_top_bar") {
                AvanlyTopBar(
                    title = "Agenda",
                    actions = {
                        IconButton(onClick = { expandedMonthView = !expandedMonthView }) {
                            Icon(
                                imageVector = if (expandedMonthView) {
                                    Icons.Filled.CalendarViewWeek
                                } else {
                                    Icons.Filled.CalendarViewMonth
                                },
                                contentDescription = if (expandedMonthView) "Vista semanal" else "Vista mensual"
                            )
                        }
                    }
                )
            }

            item(key = "calendar_card") {
                AgendaCalendarCard(
                    selectedDate = uiState.selectedDate,
                    datesWithActivity = uiState.datesWithActivity,
                    expandedMonthView = expandedMonthView,
                    onSelectDate = onSelectDate,
                    modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                )
            }

            item(key = "events_section_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AvanlyDimens.ScreenHorizontalPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Eventos del día",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = DateTimeFormatterUtil.formatDayDate(uiState.selectedDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.eventsForSelectedDate.isEmpty()) {
                item(key = "events_empty") {
                    AvanlyEmptyState(
                        icon = Icons.AutoMirrored.Outlined.EventNote,
                        title = "Sin eventos programados",
                        subtitle = "Agrega un evento, recordatorio o meta para esta fecha.",
                        actionLabel = "Nuevo evento",
                        onActionClick = { onCreateEvent(uiState.selectedDate) },
                        modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                    )
                }
            } else {
                items(
                    items = uiState.eventsForSelectedDate,
                    key = { "event_${it.id}" }
                ) { event ->
                    AgendaEventCard(
                        event = event,
                        onClick = { onOpenEvent(event.id) },
                        modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                    )
                }
            }

            if (uiState.tasksForSelectedDate.isNotEmpty()) {
                item(key = "tasks_for_day_header") {
                    Text(
                        text = "Tareas con entrega este día",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                    )
                }
                items(
                    items = uiState.tasksForSelectedDate,
                    key = { "agenda_task_${it.id}" }
                ) { task ->
                    TaskListCard(
                        task = task,
                        onClick = { onOpenTask(task.id) },
                        onToggleCompleted = { onToggleTaskCompleted(task) },
                        modifier = Modifier.padding(horizontal = AvanlyDimens.ScreenHorizontalPadding)
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { onCreateEvent(uiState.selectedDate) },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Nuevo evento"
            )
        }
    }
}

@Composable
private fun AgendaCalendarCard(
    selectedDate: LocalDate,
    datesWithActivity: Set<LocalDate>,
    expandedMonthView: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val yearMonth = YearMonth.from(selectedDate)
    val dayHeaders = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

    AvanlyCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    val target = if (expandedMonthView) selectedDate.minusMonths(1) else selectedDate.minusWeeks(1)
                    onSelectDate(target)
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Periodo anterior"
                )
            }
            Text(
                text = DateTimeFormatterUtil.formatMonthYear(yearMonth),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = {
                    val target = if (expandedMonthView) selectedDate.plusMonths(1) else selectedDate.plusWeeks(1)
                    onSelectDate(target)
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Periodo siguiente"
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!expandedMonthView) {
            val startOfWeek = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekDays = (0..6).map { startOfWeek.plusDays(it.toLong()) }
            CalendarWeekRow(
                days = weekDays,
                selectedDate = selectedDate,
                currentMonth = yearMonth,
                datesWithActivity = datesWithActivity,
                onSelectDate = onSelectDate
            )
        } else {
            val firstDay = yearMonth.atDay(1)
            val gridStart = firstDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weeks = (0..5).map { weekIndex ->
                (0..6).map { dayOffset -> gridStart.plusDays((weekIndex * 7 + dayOffset).toLong()) }
            }.filter { week -> week.any { YearMonth.from(it) == yearMonth } }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                weeks.forEach { weekDays ->
                    CalendarWeekRow(
                        days = weekDays,
                        selectedDate = selectedDate,
                        currentMonth = yearMonth,
                        datesWithActivity = datesWithActivity,
                        onSelectDate = onSelectDate
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarWeekRow(
    days: List<LocalDate>,
    selectedDate: LocalDate,
    currentMonth: YearMonth,
    datesWithActivity: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        days.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == LocalDate.now()
            val isCurrentMonth = YearMonth.from(date) == currentMonth
            val hasActivity = date in datesWithActivity

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectDate(date) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                else -> Color.Transparent
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            !isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasActivity) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                )
            }
        }
    }
}

@Composable
private fun AgendaEventCard(
    event: AgendaEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val accent = event.eventType.accentColor()
    val tint = event.eventType.containerTint(isDark)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AvanlyDimens.CardRadius),
        color = tint
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = event.eventType.toImageVector(),
                    contentDescription = event.eventType.label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val timeText = buildString {
                    append(DateTimeFormatterUtil.formatTime(event.startDateTime))
                    if (event.endDateTime != null) {
                        append(" - ")
                        append(DateTimeFormatterUtil.formatTime(event.endDateTime))
                    }
                }
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
