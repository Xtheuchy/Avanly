package com.theuchy.avanly.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.theuchy.avanly.domain.model.AgendaEventType
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.ProjectIconKey

object AvanlyNavIcons {
    fun home(selected: Boolean, style: IconStyle): ImageVector = when {
        style == IconStyle.MODERN && selected -> Icons.Filled.Home
        style == IconStyle.CLASSIC -> Icons.Outlined.Home
        else -> Icons.Outlined.Home
    }

    fun projects(selected: Boolean, style: IconStyle): ImageVector = when {
        style == IconStyle.MODERN && selected -> Icons.Filled.Folder
        style == IconStyle.CLASSIC -> Icons.Outlined.Folder
        else -> Icons.Outlined.Folder
    }

    fun tasks(selected: Boolean, style: IconStyle): ImageVector = when {
        style == IconStyle.MODERN && selected -> Icons.Filled.CheckBox
        style == IconStyle.CLASSIC -> Icons.Outlined.CheckBox
        else -> Icons.Outlined.CheckBox
    }

    fun agenda(selected: Boolean, style: IconStyle): ImageVector = when {
        style == IconStyle.MODERN && selected -> Icons.Filled.CalendarMonth
        style == IconStyle.CLASSIC -> Icons.Outlined.CalendarMonth
        else -> Icons.Outlined.CalendarMonth
    }

    fun settings(selected: Boolean, style: IconStyle): ImageVector = when {
        style == IconStyle.MODERN && selected -> Icons.Filled.Settings
        style == IconStyle.CLASSIC -> Icons.Outlined.Settings
        else -> Icons.Outlined.Settings
    }
}

fun ProjectIconKey.toImageVector(): ImageVector = when (this) {
    ProjectIconKey.CODE -> Icons.Filled.Code
    ProjectIconKey.GAME -> Icons.Filled.SportsEsports
    ProjectIconKey.VIDEO -> Icons.Filled.PlayArrow
    ProjectIconKey.FOLDER -> Icons.Filled.Folder
    ProjectIconKey.WORK -> Icons.Filled.Work
    ProjectIconKey.BOOK -> Icons.AutoMirrored.Filled.MenuBook
    ProjectIconKey.DESIGN -> Icons.Filled.Brush
    ProjectIconKey.STAR -> Icons.Filled.Star
}

fun AgendaEventType.toImageVector(): ImageVector = when (this) {
    AgendaEventType.EVENT -> Icons.Outlined.Event
    AgendaEventType.REMINDER -> Icons.Outlined.Notifications
    AgendaEventType.GOAL -> Icons.Outlined.Flag
}

fun AgendaEventType.accentColor(): Color = when (this) {
    AgendaEventType.EVENT -> Color(0xFF7C3AED)
    AgendaEventType.REMINDER -> Color(0xFF2563EB)
    AgendaEventType.GOAL -> Color(0xFFF59E0B)
}

fun AgendaEventType.containerTint(isDark: Boolean): Color = when (this) {
    AgendaEventType.EVENT -> if (isDark) Color(0xFF251B3A) else Color(0xFFF5F3FF)
    AgendaEventType.REMINDER -> if (isDark) Color(0xFF17263D) else Color(0xFFEFF6FF)
    AgendaEventType.GOAL -> if (isDark) Color(0xFF332610) else Color(0xFFFFFBEB)
}
