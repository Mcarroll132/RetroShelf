package com.example.retroshelf.ui.theme

// Reference: GenAI (Claude, Anthropic) helped write the dark arcade theme in this file. See Entry 2 in the AI log.

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Material 3 colour roles filled with the arcade palette (see Color.kt). */
private val ArcadeColors = darkColorScheme(
    primary = NeonPink,
    onPrimary = Color(0xFF2A0B1C),
    primaryContainer = PinkContainer,
    onPrimaryContainer = OnPinkContainer,
    secondary = ArcadeYellow,
    onSecondary = Color(0xFF2B2100),
    secondaryContainer = PurpleContainer,
    onSecondaryContainer = OnPurpleContainer,
    tertiary = NeonMint,
    onTertiary = Color(0xFF00382B),
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    error = ErrorRed,
    onError = OnErrorRed,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    background = CabinetBlack,
    onBackground = ScreenWhite,
    surface = CabinetBlack,
    onSurface = ScreenWhite,
    surfaceVariant = Surface2,
    onSurfaceVariant = Lavender,
    outline = GridPurple,
    outlineVariant = GridPurpleDim,
    surfaceContainerLowest = Surface0,
    surfaceContainerLow = Surface1,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface3,
    inverseSurface = ScreenWhite,
    inverseOnSurface = CabinetBlack,
    inversePrimary = PinkContainer
)

/** RetroShelf theme: always the dark arcade look, whatever the phone's light/dark setting. */
@Composable
fun RetroShelfTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArcadeColors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
