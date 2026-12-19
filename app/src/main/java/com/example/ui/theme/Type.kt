package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// UI Sans: Geist (for Search, labels, settings, and dialogs)
val GeistFontFamily: FontFamily = runCatching {
    FontFamily(
        Font(R.font.geist, FontWeight.Normal),
        Font(R.font.geist, FontWeight.Medium),
        Font(R.font.geist, FontWeight.SemiBold),
        Font(R.font.geist, FontWeight.Bold)
    )
}.getOrDefault(FontFamily.SansSerif)

// Dot-matrix: Doto (for clock digits, temperature, counters, "REC", and widget numerals)
val DotoFontFamily: FontFamily = runCatching {
    FontFamily(
        Font(R.font.doto, FontWeight.Normal),
        Font(R.font.doto, FontWeight.Medium),
        Font(R.font.doto, FontWeight.Bold)
    )
}.getOrDefault(FontFamily.Monospace)

// Mono uppercase: Geist Mono (for status-line text and small labels, +6% tracking)
val GeistMonoFontFamily: FontFamily = runCatching {
    FontFamily(
        Font(R.font.geist_mono, FontWeight.Normal),
        Font(R.font.geist_mono, FontWeight.Medium),
        Font(R.font.geist_mono, FontWeight.Bold)
    )
}.getOrDefault(FontFamily.Monospace)

// Display serif: Playfair Display (for big date number and "3h 19m")
val PlayfairDisplayFontFamily: FontFamily = runCatching {
    FontFamily(
        Font(R.font.playfair_display, FontWeight.Normal),
        Font(R.font.playfair_display, FontWeight.Medium),
        Font(R.font.playfair_display, FontWeight.SemiBold),
        Font(R.font.playfair_display, FontWeight.Bold)
    )
}.getOrDefault(FontFamily.Serif)

// Kept for backward compatibility across existing screens — now mapped to the new Nothing OS 5.0 families
val SpaceGroteskFontFamily: FontFamily = GeistFontFamily
val SpaceMonoFontFamily: FontFamily = GeistMonoFontFamily
val DotDisplayFontFamily: FontFamily = DotoFontFamily

val LaunchTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = 1.sp
    ),
    displayMedium = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.8.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.72.sp // +6% tracking on 12sp
    ),
    labelMedium = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.66.sp // +6% tracking on 11sp
    ),
    labelSmall = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.sp
    )
)
