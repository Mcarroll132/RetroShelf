package com.example.retroshelf.ui.theme

// Reference: GenAI (Claude, Anthropic) helped write the pixel font text styles in this file. See Entry 2 in the AI log.

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.example.retroshelf.R

// Two bundled Google Fonts (SIL Open Font License, see /licenses):
// Press Start 2P, a blocky 8-bit arcade font, for titles, tabs and prices;
// VT323, a readable retro terminal font, for everything else.
val PixelFont = FontFamily(Font(R.font.press_start_2p))
val RetroFont = FontFamily(Font(R.font.vt323))

private fun pixel(size: Int, lineHeight: Int) =
    TextStyle(fontFamily = PixelFont, fontSize = size.sp, lineHeight = lineHeight.sp)

// VT323 looks smaller than a normal font at the same size, so its sizes are larger than
// Material's defaults. All sizes are in sp, so text still follows the user's font-size setting.
private fun retro(size: Int, lineHeight: Int) =
    TextStyle(fontFamily = RetroFont, fontSize = size.sp, lineHeight = lineHeight.sp)

val Typography = Typography(
    displayLarge = pixel(28, 40),
    displayMedium = pixel(24, 34),
    displaySmall = pixel(20, 30),
    headlineLarge = pixel(20, 30),
    headlineMedium = pixel(17, 26),
    headlineSmall = pixel(14, 22),
    // Top bar titles
    titleLarge = pixel(15, 24),
    titleMedium = retro(25, 28),
    titleSmall = retro(23, 26),
    bodyLarge = retro(23, 28),
    bodyMedium = retro(21, 25),
    bodySmall = retro(19, 22),
    labelLarge = retro(21, 24),
    labelMedium = retro(19, 22),
    labelSmall = retro(17, 20)
)

/** Prices and other numbers that should look like an arcade score. */
val PriceStyle = pixel(12, 18)

/** Big score-style numbers on the Statistics screen. */
val ScoreStyle = pixel(18, 26)

/** Labels under the navigation tabs. */
val TabLabelStyle = pixel(8, 12)
