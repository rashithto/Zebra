package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.FontChoice
import com.example.data.SurfaceStyle
import com.example.data.ThemeMode

@Immutable
data class LaunchPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val card: Color,
    val elevated: Color,
    val outline: Color,
    val onSurface: Color,
    val muted: Color,
    val inverseSurface: Color,
    val onInverseSurface: Color,
    val dotSubtle: Color,
    val accent: Color = SignalRed,
    val cornerRadius: Dp = 26.dp,
    val outlineThickness: Dp = 1.dp,
    val fontScale: Float = 1.0f,
    val clockFont: FontChoice = FontChoice.DOT_MATRIX,
    val labelFont: FontChoice = FontChoice.SANS,
    val widgetFont: FontChoice = FontChoice.DOT_MATRIX
)

fun FontChoice.toFontFamily(): FontFamily = when (this) {
    FontChoice.DOT_MATRIX -> DotDisplayFontFamily
    FontChoice.MONO -> SpaceMonoFontFamily
    FontChoice.SANS -> SpaceGroteskFontFamily
}

val DarkLaunchPalette = LaunchPalette(
    isDark = true,
    background = PureBlack,
    surface = VoidSurface,
    card = DarkCard,
    elevated = DarkElevated,
    outline = DarkOutline,
    onSurface = PureWhite,
    muted = DarkMuted,
    inverseSurface = PureWhite,
    onInverseSurface = PureBlack,
    dotSubtle = Color(0xFF262626),
    accent = SignalRed
)

val DarkGrayLaunchPalette = LaunchPalette(
    isDark = true,
    background = Color(0xFF161616),
    surface = Color(0xFF1E1E1E),
    card = Color(0xFF242424),
    elevated = Color(0xFF2E2E2E),
    outline = Color(0xFF3E3E3E),
    onSurface = PureWhite,
    muted = Color(0xFF9C9C9C),
    inverseSurface = PureWhite,
    onInverseSurface = Color(0xFF161616),
    dotSubtle = Color(0xFF323232),
    accent = SignalRed
)

val LightLaunchPalette = LaunchPalette(
    isDark = false,
    background = PureWhite,
    surface = LightSurface,
    card = LightCard,
    elevated = LightElevated,
    outline = LightOutline,
    onSurface = PureBlack,
    muted = LightMuted,
    inverseSurface = PureBlack,
    onInverseSurface = PureWhite,
    dotSubtle = Color(0xFFD5D5D5),
    accent = SignalRed
)

val LocalLaunchPalette = staticCompositionLocalOf { DarkLaunchPalette }

@Composable
fun LaunchTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    surfaceStyle: SurfaceStyle = SurfaceStyle.PURE_BLACK,
    accentColorHex: Long = 0xFFD71921,
    cornerRadiusDp: Int = 26,
    outlineThicknessDp: Float = 1.0f,
    fontScale: Float = 1.0f,
    clockFont: FontChoice = FontChoice.DOT_MATRIX,
    labelFont: FontChoice = FontChoice.SANS,
    widgetFont: FontChoice = FontChoice.DOT_MATRIX,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val basePalette = when (surfaceStyle) {
        SurfaceStyle.PURE_BLACK -> DarkLaunchPalette
        SurfaceStyle.DARK_GRAY -> DarkGrayLaunchPalette
        SurfaceStyle.WHITE -> LightLaunchPalette
        SurfaceStyle.AUTO -> {
            val useDark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }
            if (useDark) DarkLaunchPalette else LightLaunchPalette
        }
    }
    val accent = Color(accentColorHex)
    val palette = basePalette.copy(
        accent = accent,
        cornerRadius = cornerRadiusDp.coerceIn(4, 40).dp,
        outlineThickness = outlineThicknessDp.coerceIn(0f, 3.0f).dp,
        fontScale = fontScale,
        clockFont = clockFont,
        labelFont = labelFont,
        widgetFont = widgetFont
    )

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.onSurface,
            onPrimary = palette.background,
            primaryContainer = palette.elevated,
            onPrimaryContainer = palette.onSurface,
            secondary = palette.muted,
            onSecondary = palette.background,
            tertiary = accent,
            onTertiary = PureWhite,
            background = palette.background,
            onBackground = palette.onSurface,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.muted,
            outline = palette.outline,
            error = accent,
            onError = PureWhite
        )
    } else {
        lightColorScheme(
            primary = palette.onSurface,
            onPrimary = palette.background,
            primaryContainer = palette.elevated,
            onPrimaryContainer = palette.onSurface,
            secondary = palette.muted,
            onSecondary = palette.background,
            tertiary = accent,
            onTertiary = PureWhite,
            background = palette.background,
            onBackground = palette.onSurface,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.muted,
            outline = palette.outline,
            error = accent,
            onError = PureWhite
        )
    }

    val shapes = Shapes(
        small = RoundedCornerShape((cornerRadiusDp * 0.55f).dp),
        medium = RoundedCornerShape((cornerRadiusDp * 0.85f).dp),
        large = RoundedCornerShape(cornerRadiusDp.dp),
        extraLarge = RoundedCornerShape((cornerRadiusDp + 6).dp)
    )

    CompositionLocalProvider(LocalLaunchPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LaunchTypography,
            shapes = shapes,
            content = content
        )
    }
}

object LaunchTokens {
    val palette: LaunchPalette
        @Composable get() = LocalLaunchPalette.current
}
