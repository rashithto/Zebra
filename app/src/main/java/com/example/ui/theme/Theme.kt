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
import com.example.data.CornerShapeMode
import com.example.data.FontChoice
import com.example.data.GlowMode
import com.example.data.IconStyleMode
import com.example.data.SurfaceMaterialStyle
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
    val frostedCard: Color,
    val frostedSheet: Color,
    val frostedOutline: Color,
    val badgeDefault: Color = SageOliveBadge,
    val smallCardRadius: Dp = 24.dp,
    val bigCardRadius: Dp = 32.dp,
    val sheetRadius: Dp = 36.dp,
    val accent: Color = SignalRed,
    val cornerRadius: Dp = 24.dp,
    val outlineThickness: Dp = 1.dp,
    val fontScale: Float = 1.0f,
    val clockFont: FontChoice = FontChoice.DOT_MATRIX,
    val labelFont: FontChoice = FontChoice.SANS,
    val widgetFont: FontChoice = FontChoice.DOT_MATRIX,
    val iconScale: Float = 1.0f,
    val iconPaddingDp: Int = 0,
    val iconBorderEnabled: Boolean = true,
    val iconContrast: Float = 1.25f,
    val iconTintEnabled: Boolean = false,
    val iconTintColor: Color = OffWhiteSurface,
    val iconTintStrength: Float = 0.72f,
    val iconStyleMode: IconStyleMode = IconStyleMode.TINTED,
    val materialStyle: SurfaceMaterialStyle = SurfaceMaterialStyle.STANDARD,
    val glowMode: GlowMode = GlowMode.OFF,
    val glowColorHex: Long = 0xFFD71921,
    val cornerShapeMode: CornerShapeMode = CornerShapeMode.ROUND,
    val performanceReduced: Boolean = false
)

fun FontChoice.toFontFamily(): FontFamily = when (this) {
    FontChoice.DOT_MATRIX -> DotoFontFamily
    FontChoice.MONO -> GeistMonoFontFamily
    FontChoice.SANS -> GeistFontFamily
}

val DarkLaunchPalette = LaunchPalette(
    isDark = true,
    background = DarkSurface,
    surface = DarkSurface,
    card = FrostedDarkCard,
    elevated = Color(0xFF262626),
    outline = FrostedDarkOutline,
    onSurface = DarkText,
    muted = DarkMuted,
    inverseSurface = OffWhiteSurface,
    onInverseSurface = LightText,
    dotSubtle = Color(0xFF2C2C2A),
    frostedCard = FrostedDarkCard,
    frostedSheet = FrostedDarkSheet,
    frostedOutline = FrostedDarkOutline,
    badgeDefault = SageOliveBadge,
    accent = SignalRed
)

val PureBlackLaunchPalette = LaunchPalette(
    isDark = true,
    background = PureBlack,
    surface = VoidSurface,
    card = FrostedDarkCard,
    elevated = Color(0xFF1E1E1E),
    outline = FrostedDarkOutline,
    onSurface = DarkText,
    muted = DarkMuted,
    inverseSurface = OffWhiteSurface,
    onInverseSurface = LightText,
    dotSubtle = Color(0xFF242422),
    frostedCard = Color(0x80000000),
    frostedSheet = Color(0xA60E0E0E),
    frostedOutline = FrostedDarkOutline,
    badgeDefault = SageOliveBadge,
    accent = SignalRed
)

val DarkGrayLaunchPalette = DarkLaunchPalette

val LightLaunchPalette = LaunchPalette(
    isDark = false,
    background = OffWhiteSurface,
    surface = OffWhiteSurface,
    card = FrostedLightCard,
    elevated = Color(0xFFE5E5DF),
    outline = FrostedLightOutline,
    onSurface = LightText,
    muted = LightMuted,
    inverseSurface = LightText,
    onInverseSurface = OffWhiteSurface,
    dotSubtle = Color(0xFFD2D2CA),
    frostedCard = FrostedLightCard,
    frostedSheet = FrostedLightSheet,
    frostedOutline = FrostedLightOutline,
    badgeDefault = SageOliveBadge,
    accent = SignalRed
)

val LocalLaunchPalette = staticCompositionLocalOf { DarkLaunchPalette }

@Composable
fun LaunchTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    surfaceStyle: SurfaceStyle = SurfaceStyle.AUTO,
    accentColorHex: Long = 0xFFD71921,
    cornerRadiusDp: Int = 24,
    outlineThicknessDp: Float = 1.0f,
    fontScale: Float = 1.0f,
    clockFont: FontChoice = FontChoice.DOT_MATRIX,
    labelFont: FontChoice = FontChoice.SANS,
    widgetFont: FontChoice = FontChoice.DOT_MATRIX,
    iconScale: Float = 1.0f,
    iconPaddingDp: Int = 0,
    iconBorderEnabled: Boolean = true,
    iconContrast: Float = 1.25f,
    iconTintEnabled: Boolean = false,
    iconTintColorHex: Long = 0xFFF1F1EC,
    iconTintStrength: Float = 0.72f,
    iconStyleMode: IconStyleMode = IconStyleMode.TINTED,
    customSurfaceHex: Long? = null,
    customTextHex: Long? = null,
    materialYouEnabled: Boolean = false,
    customFontFamily: FontFamily? = null,
    customFontWeight: Int = 400,
    materialStyle: SurfaceMaterialStyle = SurfaceMaterialStyle.STANDARD,
    glowMode: GlowMode = GlowMode.OFF,
    glowColorHex: Long = 0xFFD71921,
    cornerShapeMode: CornerShapeMode = CornerShapeMode.ROUND,
    performanceReduced: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = androidx.compose.ui.platform.LocalContext.current
    val basePalette = when (surfaceStyle) {
        SurfaceStyle.PURE_BLACK -> PureBlackLaunchPalette
        SurfaceStyle.DARK_GRAY -> DarkLaunchPalette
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
    val dynScheme = if (materialYouEnabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        runCatching {
            if (basePalette.isDark) androidx.compose.material3.dynamicDarkColorScheme(context)
            else androidx.compose.material3.dynamicLightColorScheme(context)
        }.getOrNull()
    } else null
    val resolvedSurface = customSurfaceHex?.let { Color(it) } ?: dynScheme?.background ?: basePalette.surface
    val resolvedBackground = customSurfaceHex?.let { Color(it) } ?: dynScheme?.background ?: basePalette.background
    val resolvedOnSurface = customTextHex?.let { Color(it) } ?: dynScheme?.onBackground ?: basePalette.onSurface
    val accent = if (dynScheme != null && accentColorHex == 0xFFD71921L) dynScheme.primary else Color(accentColorHex)
    val palette = basePalette.copy(
        background = resolvedBackground,
        surface = resolvedSurface,
        onSurface = resolvedOnSurface,
        accent = accent,
        cornerRadius = cornerRadiusDp.coerceIn(4, 40).dp,
        smallCardRadius = cornerRadiusDp.coerceIn(16, 32).dp,
        bigCardRadius = (cornerRadiusDp + 8).coerceIn(24, 38).dp,
        sheetRadius = 36.dp,
        outlineThickness = outlineThicknessDp.coerceIn(0f, 3.0f).dp,
        fontScale = fontScale,
        clockFont = clockFont,
        labelFont = labelFont,
        widgetFont = widgetFont,
        iconScale = iconScale.coerceIn(0.75f, 1.35f),
        iconPaddingDp = iconPaddingDp.coerceIn(0, 12),
        iconBorderEnabled = iconBorderEnabled,
        iconContrast = iconContrast.coerceIn(0.8f, 1.8f),
        iconTintEnabled = iconTintEnabled,
        iconTintColor = Color(iconTintColorHex),
        iconTintStrength = iconTintStrength.coerceIn(0f, 1f),
        iconStyleMode = iconStyleMode,
        materialStyle = materialStyle,
        glowMode = glowMode,
        glowColorHex = glowColorHex,
        cornerShapeMode = cornerShapeMode,
        performanceReduced = performanceReduced
    )

    val colorScheme = if (dynScheme != null) {
        dynScheme.copy(
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.onSurface,
            onSurface = palette.onSurface,
            tertiary = accent
        )
    } else if (palette.isDark) {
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
            surfaceVariant = palette.elevated,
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
            surfaceVariant = palette.elevated,
            onSurfaceVariant = palette.muted,
            outline = palette.outline,
            error = accent,
            onError = PureWhite
        )
    }

    val typography = androidx.compose.runtime.remember(customFontFamily, customFontWeight, fontScale) {
        val base = LaunchTypography
        if (customFontFamily == null && customFontWeight == 400 && fontScale == 1.0f) {
            base
        } else {
            val w = androidx.compose.ui.text.font.FontWeight(customFontWeight.coerceIn(200, 900))
            fun androidx.compose.ui.text.TextStyle.applyCustom(): androidx.compose.ui.text.TextStyle = copy(
                fontFamily = customFontFamily ?: fontFamily,
                fontWeight = if (customFontFamily != null || customFontWeight != 400) w else fontWeight,
                fontSize = if (fontScale != 1.0f) fontSize * fontScale.coerceIn(0.8f, 1.4f) else fontSize
            )
            base.copy(
                displayLarge = base.displayLarge.applyCustom(),
                displayMedium = base.displayMedium.applyCustom(),
                displaySmall = base.displaySmall.applyCustom(),
                headlineLarge = base.headlineLarge.applyCustom(),
                headlineMedium = base.headlineMedium.applyCustom(),
                headlineSmall = base.headlineSmall.applyCustom(),
                titleLarge = base.titleLarge.applyCustom(),
                titleMedium = base.titleMedium.applyCustom(),
                titleSmall = base.titleSmall.applyCustom(),
                bodyLarge = base.bodyLarge.applyCustom(),
                bodyMedium = base.bodyMedium.applyCustom(),
                bodySmall = base.bodySmall.applyCustom(),
                labelLarge = base.labelLarge.applyCustom(),
                labelMedium = base.labelMedium.applyCustom(),
                labelSmall = base.labelSmall.applyCustom()
            )
        }
    }

    val shapes = Shapes(
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(32.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )

    CompositionLocalProvider(LocalLaunchPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

object LaunchTokens {
    val palette: LaunchPalette
        @Composable get() = LocalLaunchPalette.current
}
