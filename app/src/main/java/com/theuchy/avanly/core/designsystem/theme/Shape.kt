package com.theuchy.avanly.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AvanlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object AvanlyDimens {
    val ScreenHorizontalPadding = 16.dp
    val ScreenVerticalPadding = 12.dp
    val CardPadding = 16.dp
    val SectionSpacing = 16.dp
    val ItemSpacing = 12.dp
    val CardRadius = 18.dp
    val PillRadius = 50.dp
    val ButtonHeight = 52.dp
    val MinTouchTarget = 48.dp
    val ProjectBadgeSize = 48.dp
    val MaxContentWidth = 900.dp
}
