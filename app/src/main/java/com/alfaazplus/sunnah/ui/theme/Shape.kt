package com.alfaazplus.sunnah.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Markaz Sunnah radius scale (DESIGN.md §7). */
object MarkazRadius {
    val xs = 10.dp
    val sm = 14.dp
    val md = 18.dp
    val lg = 24.dp
    val xl = 30.dp
    val full = 999.dp
}

val MarkazShapes = Shapes(
    extraSmall = RoundedCornerShape(MarkazRadius.xs),
    small = RoundedCornerShape(MarkazRadius.sm),
    medium = RoundedCornerShape(MarkazRadius.md),
    large = RoundedCornerShape(MarkazRadius.lg),
    extraLarge = RoundedCornerShape(MarkazRadius.xl),
)

val MarkazPillShape = RoundedCornerShape(MarkazRadius.full)
