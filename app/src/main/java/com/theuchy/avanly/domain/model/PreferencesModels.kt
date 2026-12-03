package com.theuchy.avanly.domain.model

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class AccentColorOption(
    val displayName: String,
    val primaryHex: Long,
    val darkPrimaryHex: Long,
    val containerLightHex: Long,
    val containerDarkHex: Long
) {
    RED(
        displayName = "Rojo Avanly",
        primaryHex = 0xFFDC2626,
        darkPrimaryHex = 0xFFEF4444,
        containerLightHex = 0xFFFEE2E2,
        containerDarkHex = 0xFF451216
    ),
    BLUE(
        displayName = "Azul",
        primaryHex = 0xFF2563EB,
        darkPrimaryHex = 0xFF60A5FA,
        containerLightHex = 0xFFDBEAFE,
        containerDarkHex = 0xFF172554
    ),
    PURPLE(
        displayName = "Púrpura",
        primaryHex = 0xFF7C3AED,
        darkPrimaryHex = 0xFFA78BFA,
        containerLightHex = 0xFFEDE9FE,
        containerDarkHex = 0xFF2E1065
    ),
    GREEN(
        displayName = "Verde",
        primaryHex = 0xFF16A34A,
        darkPrimaryHex = 0xFF4ADE80,
        containerLightHex = 0xFFDCFCE7,
        containerDarkHex = 0xFF052E16
    ),
    ORANGE(
        displayName = "Naranja",
        primaryHex = 0xFFEA580C,
        darkPrimaryHex = 0xFFFB923C,
        containerLightHex = 0xFFFFEDD5,
        containerDarkHex = 0xFF431407
    ),
    PINK(
        displayName = "Rosa",
        primaryHex = 0xFFDB2777,
        darkPrimaryHex = 0xFFF472B6,
        containerLightHex = 0xFFFCE7F3,
        containerDarkHex = 0xFF500724
    )
}

enum class IconStyle {
    MODERN,
    CLASSIC
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentColor: AccentColorOption = AccentColorOption.RED,
    val iconStyle: IconStyle = IconStyle.MODERN,
    val notificationsEnabled: Boolean = true,
    val defaultSnoozeMinutes: Int = 15
)
