package com.theuchy.avanly.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.Priority

object AvanlyColors {
    // Brand default red
    val BrandRed = Color(0xFFDC2626)
    val BrandRedDark = Color(0xFFB91C1C)

    // Light neutral palette (clean white + very light gray surfaces)
    val LightBackground = Color(0xFFF5F6F8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFF0F1F5)
    val LightOutline = Color(0xFFE5E7EB)
    val LightTextPrimary = Color(0xFF111827)
    val LightTextSecondary = Color(0xFF6B7280)

    // Dark neutral palette
    val DarkBackground = Color(0xFF0F1115)
    val DarkSurface = Color(0xFF191C24)
    val DarkSurfaceVariant = Color(0xFF232834)
    val DarkOutline = Color(0xFF2F3545)
    val DarkTextPrimary = Color(0xFFF3F4F6)
    val DarkTextSecondary = Color(0xFF9CA3AF)

    // Semantic status colors
    val StatusSuccess = Color(0xFF16A34A)
    val StatusSuccessContainerLight = Color(0xFFDCFCE7)
    val StatusSuccessContainerDark = Color(0xFF123822)

    val StatusInfo = Color(0xFF2563EB)
    val StatusInfoContainerLight = Color(0xFFDBEAFE)
    val StatusInfoContainerDark = Color(0xFF172B4D)

    val StatusWarning = Color(0xFFD97706)
    val StatusWarningContainerLight = Color(0xFFFEF3C7)
    val StatusWarningContainerDark = Color(0xFF422C08)

    val StatusDanger = Color(0xFFDC2626)
    val StatusDangerContainerLight = Color(0xFFFEE2E2)
    val StatusDangerContainerDark = Color(0xFF451618)

    val StatusUrgent = Color(0xFF991B1B)
    val StatusUrgentContainerLight = Color(0xFFFECACA)
    val StatusUrgentContainerDark = Color(0xFF5C1515)

    // Quick-summary card icon colors matching design reference
    val SummaryProjectsAmber = Color(0xFFF59E0B)
    val SummaryTasksPurple = Color(0xFF7C3AED)
    val SummaryAgendaRed = Color(0xFFDC2626)

    // Selectable project palette colors
    val ProjectColorOptions: List<Long> = listOf(
        0xFF7C3AED, // Purple
        0xFFF59E0B, // Amber
        0xFFDC2626, // Red
        0xFF2563EB, // Blue
        0xFF16A34A, // Green
        0xFF0891B2, // Cyan
        0xFFDB2777, // Pink
        0xFF475569  // Slate
    )
}

fun AccentColorOption.toColor(): Color = Color(primaryHex)
fun AccentColorOption.toDarkColor(): Color = Color(darkPrimaryHex)
fun AccentColorOption.toContainerColor(isDark: Boolean): Color =
    Color(if (isDark) containerDarkHex else containerLightHex)

fun Priority.contentColor(isDark: Boolean): Color = when (this) {
    Priority.LOW -> if (isDark) Color(0xFF60A5FA) else AvanlyColors.StatusInfo
    Priority.MEDIUM -> if (isDark) Color(0xFFFBBF24) else AvanlyColors.StatusWarning
    Priority.HIGH -> if (isDark) Color(0xFFF87171) else AvanlyColors.StatusDanger
    Priority.URGENT -> if (isDark) Color(0xFFFCA5A5) else AvanlyColors.StatusUrgent
}

fun Priority.containerColor(isDark: Boolean): Color = when (this) {
    Priority.LOW -> if (isDark) AvanlyColors.StatusInfoContainerDark else AvanlyColors.StatusInfoContainerLight
    Priority.MEDIUM -> if (isDark) AvanlyColors.StatusWarningContainerDark else AvanlyColors.StatusWarningContainerLight
    Priority.HIGH -> if (isDark) AvanlyColors.StatusDangerContainerDark else AvanlyColors.StatusDangerContainerLight
    Priority.URGENT -> if (isDark) AvanlyColors.StatusUrgentContainerDark else AvanlyColors.StatusUrgentContainerLight
}
