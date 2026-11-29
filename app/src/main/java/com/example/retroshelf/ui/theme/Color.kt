package com.example.retroshelf.ui.theme

// Reference: GenAI (Claude, Anthropic) helped write the retro arcade colour palette in this file. See Entry 2 in the AI log.

import androidx.compose.ui.graphics.Color

// Retro arcade palette: neon colours on a deep indigo "arcade cabinet" background.
// Every text colour below has at least 4.5:1 contrast against the surfaces it is used on.

// Neon accents
val NeonPink = Color(0xFFFF4FA3)
val ArcadeYellow = Color(0xFFFFD23F)
val NeonMint = Color(0xFF3DF2C4)
val Lavender = Color(0xFFB9A8FF)

// Backgrounds and surfaces, darkest to lightest
val CabinetBlack = Color(0xFF0E0A1F)
val Surface0 = Color(0xFF130E28)
val Surface1 = Color(0xFF1A1333)
val Surface2 = Color(0xFF221A40)
val Surface3 = Color(0xFF2B2150)

// Text
val ScreenWhite = Color(0xFFF2E9FF)

// Lines
val GridPurple = Color(0xFF6B5AA6)
val GridPurpleDim = Color(0xFF3A2A66)

// Containers (dark tints of the accents, with light text on top)
val PinkContainer = Color(0xFF5C1E45)
val OnPinkContainer = Color(0xFFFFD6EA)
// Selected tabs, chips and tonal buttons: arcade purple with pale yellow on top.
val PurpleContainer = Color(0xFF3D2C7A)
val OnPurpleContainer = Color(0xFFFFE9A8)
val MintContainer = Color(0xFF0F4A3C)
val OnMintContainer = Color(0xFFB8FFEC)

// Errors
val ErrorRed = Color(0xFFFF6B6B)
val OnErrorRed = Color(0xFF3A0000)
val ErrorContainer = Color(0xFF5C1A1A)
val OnErrorContainer = Color(0xFFFFD9D9)
