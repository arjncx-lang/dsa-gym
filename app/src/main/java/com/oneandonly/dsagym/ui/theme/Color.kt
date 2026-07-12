package com.oneandonly.dsagym.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * A calm, low saturation system. The rules that keep it restful:
 *  - Backgrounds are warm neutrals, never pure black or pure white.
 *  - Exactly one accent (sage). Nothing else competes for attention.
 *  - Progress states are tonal steps of that accent, not a rainbow. Mastery is the only
 *    place a second hue (clay) appears, so reaching it actually reads as an event.
 */

// Dark: soft charcoal, not black
val DarkBackground = Color(0xFF16181B)
val DarkSurface = Color(0xFF1D2024)
val DarkSurfaceHigh = Color(0xFF24282D)
val DarkOutline = Color(0xFF32373D)
val DarkText = Color(0xFFE4E6E8)
val DarkTextMuted = Color(0xFF959BA3)

// Light: warm paper, not white
val LightBackground = Color(0xFFF6F5F2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFEFEEEA)
val LightOutline = Color(0xFFDDDCD7)
val LightText = Color(0xFF23262A)
val LightTextMuted = Color(0xFF6E747B)

// The single accent
val SageDark = Color(0xFF7FA88C)
val SageLight = Color(0xFF4E7D62)

// Reserved for mastery only
val ClayDark = Color(0xFFC9A227)
val ClayLight = Color(0xFF9A7B10)

// Feedback, deliberately muted so a wrong answer does not shout
val WrongDark = Color(0xFFC98A8A)
val WrongLight = Color(0xFFA85A5A)

/** Tonal steps toward mastery. Same hue, gaining strength, so progress feels like one journey. */
data class ProgressPalette(
    val untouched: Color,
    val early: Color,
    val mid: Color,
    val strong: Color,
    val mastered: Color
)

val DarkProgress = ProgressPalette(
    untouched = Color(0xFF32373D),
    early = Color(0xFF4A6355),
    mid = Color(0xFF5E8570),
    strong = Color(0xFF7FA88C),
    mastered = ClayDark
)

val LightProgress = ProgressPalette(
    untouched = Color(0xFFDDDCD7),
    early = Color(0xFFA8BFB0),
    mid = Color(0xFF7CA089),
    strong = Color(0xFF4E7D62),
    mastered = ClayLight
)
