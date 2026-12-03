package com.theuchy.avanly.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.theuchy.avanly.domain.model.AccentColorOption
import com.theuchy.avanly.domain.model.IconStyle
import com.theuchy.avanly.domain.model.ThemeMode

val LocalIconStyle = staticCompositionLocalOf { IconStyle.MODERN }
val LocalAccentColorOption = staticCompositionLocalOf { AccentColorOption.RED }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun AvanlyTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentColor: AccentColorOption = AccentColorOption.RED,
    iconStyle: IconStyle = IconStyle.MODERN,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentColor.toDarkColor(),
            onPrimary = Color.White,
            primaryContainer = accentColor.toContainerColor(isDark = true),
            onPrimaryContainer = accentColor.toDarkColor(),
            secondary = AvanlyColors.DarkTextSecondary,
            onSecondary = Color.White,
            secondaryContainer = AvanlyColors.DarkSurfaceVariant,
            onSecondaryContainer = AvanlyColors.DarkTextPrimary,
            background = AvanlyColors.DarkBackground,
            onBackground = AvanlyColors.DarkTextPrimary,
            surface = AvanlyColors.DarkSurface,
            onSurface = AvanlyColors.DarkTextPrimary,
            surfaceVariant = AvanlyColors.DarkSurfaceVariant,
            onSurfaceVariant = AvanlyColors.DarkTextSecondary,
            outline = AvanlyColors.DarkOutline,
            outlineVariant = AvanlyColors.DarkOutline,
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A)
        )
    } else {
        lightColorScheme(
            primary = accentColor.toColor(),
            onPrimary = Color.White,
            primaryContainer = accentColor.toContainerColor(isDark = false),
            onPrimaryContainer = accentColor.toColor(),
            secondary = AvanlyColors.LightTextSecondary,
            onSecondary = Color.White,
            secondaryContainer = AvanlyColors.LightSurfaceVariant,
            onSecondaryContainer = AvanlyColors.LightTextPrimary,
            background = AvanlyColors.LightBackground,
            onBackground = AvanlyColors.LightTextPrimary,
            surface = AvanlyColors.LightSurface,
            onSurface = AvanlyColors.LightTextPrimary,
            surfaceVariant = AvanlyColors.LightSurfaceVariant,
            onSurfaceVariant = AvanlyColors.LightTextSecondary,
            outline = AvanlyColors.LightOutline,
            outlineVariant = AvanlyColors.LightOutline,
            error = AvanlyColors.StatusDanger,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalIconStyle provides iconStyle,
        LocalAccentColorOption provides accentColor,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AvanlyTypography,
            shapes = AvanlyShapes,
            content = content
        )
    }
}
