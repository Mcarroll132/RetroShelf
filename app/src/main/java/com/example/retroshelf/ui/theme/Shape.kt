package com.example.retroshelf.ui.theme

// Reference: GenAI (Claude, Anthropic) helped write the corner shapes in this file. See Entry 2 in the AI log.

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Small, chunky corners instead of Material's soft rounded ones, for a pixel/arcade feel. */
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp)
)
