package com.theuchy.avanly

import com.theuchy.avanly.data.local.AvanlyTypeConverters
import com.theuchy.avanly.data.mapper.toDomain
import com.theuchy.avanly.data.mapper.toEntity
import com.theuchy.avanly.domain.model.AgendaEvent
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.Project
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.Reminder
import com.theuchy.avanly.domain.model.TaskItem
import com.theuchy.avanly.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class AvanlyMappersAndConvertersTest {

    private val converters = AvanlyTypeConverters()

    @Test
    fun projectRoundTripMapping_preservesAllFields() {
        val original = Project(
            id = 7L,
            name = "Desarrollo web",
            description = "Creación del sitio web",
            colorHex = 0xFF7C3AED,
            iconKey = ProjectIconKey.CODE,
            priority = Priority.HIGH,
            startDate = 1_700_000_000_000L,
            endDate = 1_705_000_000_000L,
            status = ProjectStatus.ACTIVE,
            notes = "Notas técnicas",
            createdAt = 1_699_000_000_000L,
            updatedAt = 1_699_500_000_000L
        )
        assertEquals(original, original.toEntity().toDomain())
    }

    @Test
    fun taskRoundTripMapping_preservesAllFields() {
        val original = TaskItem(
            id = 12L,
            projectId = 7L,
            projectName = "Desarrollo web",
            title = "Programar funcionalidad",
            description = "Implementar Room",
            priority = Priority.URGENT,
            status = TaskStatus.IN_PROGRESS,
            dueDate = 1_701_000_000_000L,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_100_000_000L
        )
        assertEquals(original, original.toEntity().toDomain(projectName = "Desarrollo web"))
    }

    @Test
    fun agendaEventAndReminderRoundTripMapping_preservesAllFields() {
        val event = AgendaEvent(
            id = 3L,
            title = "Reunión de equipo",
            description = "Revisar entregas",
            startDateTime = 1_702_000_000_000L,
            endDateTime = 1_702_003_600_000L,
            eventType = AgendaEventType.EVENT,
            createdAt = 1_701_000_000_000L,
            updatedAt = 1_701_500_000_000L
        )
        assertEquals(event, event.toEntity().toDomain())

        val reminder = Reminder(
            id = 9L,
            taskId = 12L,
            eventId = null,
            title = "Entregar informe",
            description = "Antes de las 3 PM",
            reminderDateTime = 1_702_100_000_000L,
            isEnabled = true,
            createdAt = 1_701_000_000_000L
        )
        assertEquals(reminder, reminder.toEntity().toDomain())
    }

    @Test
    fun typeConverters_fallbackGracefullyOnUnknownStrings() {
        assertEquals(ProjectStatus.ACTIVE, converters.toProjectStatus("UNKNOWN"))
        assertEquals(Priority.MEDIUM, converters.toPriority("UNKNOWN"))
        assertEquals(ProjectIconKey.FOLDER, converters.toProjectIconKey("UNKNOWN"))
        assertEquals(TaskStatus.PENDING, converters.toTaskStatus("UNKNOWN"))
        assertEquals(AgendaEventType.EVENT, converters.toAgendaEventType("UNKNOWN"))
    }
}
