package com.theuchy.avanly.data.local

import androidx.room.TypeConverter
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.Priority
import com.theuchy.avanly.domain.model.ProjectIconKey
import com.theuchy.avanly.domain.model.ProjectStatus
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import com.theuchy.avanly.domain.model.TaskStatus

class AvanlyTypeConverters {
    @TypeConverter
    fun fromProjectStatus(value: ProjectStatus): String = value.name

    @TypeConverter
    fun toProjectStatus(value: String): ProjectStatus =
        ProjectStatus.entries.firstOrNull { it.name == value } ?: ProjectStatus.ACTIVE

    @TypeConverter
    fun fromPriority(value: Priority): String = value.name

    @TypeConverter
    fun toPriority(value: String): Priority =
        Priority.entries.firstOrNull { it.name == value } ?: Priority.MEDIUM

    @TypeConverter
    fun fromProjectIconKey(value: ProjectIconKey): String = value.name

    @TypeConverter
    fun toProjectIconKey(value: String): ProjectIconKey =
        ProjectIconKey.entries.firstOrNull { it.name == value } ?: ProjectIconKey.FOLDER

    @TypeConverter
    fun fromTaskStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus =
        TaskStatus.entries.firstOrNull { it.name == value } ?: TaskStatus.PENDING

    @TypeConverter
    fun fromAgendaEventType(value: AgendaEventType): String = value.name

    @TypeConverter
    fun toAgendaEventType(value: String): AgendaEventType =
        AgendaEventType.entries.firstOrNull { it.name == value } ?: AgendaEventType.EVENT

    @TypeConverter
    fun fromReminderRepeatMode(value: ReminderRepeatMode): String = value.name

    @TypeConverter
    fun toReminderRepeatMode(value: String): ReminderRepeatMode =
        ReminderRepeatMode.entries.firstOrNull { it.name == value } ?: ReminderRepeatMode.ONCE
}
