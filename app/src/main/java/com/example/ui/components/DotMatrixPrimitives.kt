package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.DotBadgeStyle
import com.example.data.IconShapeStyle
import com.example.data.IconStyleMode
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.OffWhiteSurface
import com.example.ui.theme.SageOliveBadge
import com.example.ui.theme.SpaceMonoFontFamily

// 5x7 dot-matrix glyphs for crisp AMOLED numerals and clock punctuation
private val DOT_GLYPHS: Map<Char, Array<String>> = mapOf(
    '0' to arrayOf(".###.", "#..##", "#.#.#", "#.#.#", "##..#", "#...#", ".###."),
    '1' to arrayOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    '2' to arrayOf(".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"),
    '3' to arrayOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
    '4' to arrayOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    '5' to arrayOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    '6' to arrayOf(".###.", "#...#", "#....", "####.", "#...#", "#...#", ".###."),
    '7' to arrayOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    '8' to arrayOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    '9' to arrayOf(".###.", "#...#", "#...#", ".####", "....#", "#...#", ".###."),
    ':' to arrayOf(".....", "..#..", "..#..", ".....", "..#..", "..#..", "....."),
    '.' to arrayOf(".....", ".....", ".....", ".....", ".....", "..#..", "..#.."),
    '-' to arrayOf(".....", ".....", ".....", ".###.", ".....", ".....", "....."),
    '%' to arrayOf("##..#", "##.#.", "...#.", "..#..", ".#...", ".#.##", "#..##"),
    '°' to arrayOf(".##..", "#..#.", ".##..", ".....", ".....", ".....", "....."),
    ' ' to arrayOf(".....", ".....", ".....", ".....", ".....", ".....", "....."),
    'A' to arrayOf(".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'B' to arrayOf("####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."),
    'C' to arrayOf(".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."),
    'D' to arrayOf("####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."),
    'E' to arrayOf("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
    'F' to arrayOf("#####", "#....", "#....", "####.", "#....", "#....", "#...."),
    'G' to arrayOf(".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."),
    'H' to arrayOf("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'I' to arrayOf(".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."),
    'J' to arrayOf("..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."),
    'K' to arrayOf("#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"),
    'L' to arrayOf("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
    'M' to arrayOf("#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"),
    'N' to arrayOf("#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"),
    'O' to arrayOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'P' to arrayOf("####.", "#...#", "#...#", "####.", "#....", "#....", "#...."),
    'Q' to arrayOf(".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"),
    'R' to arrayOf("####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"),
    'S' to arrayOf(".####", "#....", "#....", ".###.", "....#", "....#", "####."),
    'T' to arrayOf("#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."),
    'U' to arrayOf("#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'V' to arrayOf("#...#", "#...#", "#...#", "#...#", ".#.#.", ".#.#.", "..#.."),
    'W' to arrayOf("#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"),
    'X' to arrayOf("#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"),
    'Y' to arrayOf("#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."),
    'Z' to arrayOf("#####", "....#", "...#.", "..#..", ".#...", "#....", "#####")
)

/** Crisp vector-drawn circular or square dot-matrix text for clocks, temperatures, and counters. */
@Composable
fun DotMatrixText(
    text: String,
    dotSize: Dp = 4.dp,
    dotGap: Dp = 1.6.dp,
    charGap: Dp = 5.dp,
    color: Color = LaunchTokens.palette.onSurface,
    inactiveColor: Color = Color.Transparent,
    accentCharIndices: Set<Int> = emptySet(),
    accentColor: Color = LaunchTokens.palette.accent,
    squareDots: Boolean = false,
    modifier: Modifier = Modifier
) {
    val upper = text.uppercase()
    val colsPerChar = 5
    val rows = 7
    val charWidth = dotSize * colsPerChar + dotGap * (colsPerChar - 1)
    val totalWidth = if (upper.isEmpty()) 0.dp else charWidth * upper.length + charGap * (upper.length - 1)
    val totalHeight = dotSize * rows + dotGap * (rows - 1)

    Canvas(modifier = modifier.size(totalWidth, totalHeight)) {
        val dPx = dotSize.toPx()
        val rPx = dPx / 2f
        val gapPx = dotGap.toPx()
        val cGapPx = charGap.toPx()
        val step = dPx + gapPx
        val charW = colsPerChar * dPx + (colsPerChar - 1) * gapPx

        upper.forEachIndexed { idx, ch ->
            val glyph = DOT_GLYPHS[ch] ?: DOT_GLYPHS[' ']!!
            val baseX = idx * (charW + cGapPx)
            val active = if (idx in accentCharIndices) accentColor else color
            for (row in 0 until rows) {
                val line = glyph[row]
                for (col in 0 until colsPerChar) {
                    val isOn = line[col] == '#'
                    if (isOn || inactiveColor.alpha > 0f) {
                        val cx = baseX + col * step
                        val cy = row * step
                        val tint = if (isOn) active else inactiveColor
                        if (squareDots) {
                            drawRect(
                                color = tint,
                                topLeft = Offset(cx, cy),
                                size = androidx.compose.ui.geometry.Size(dPx, dPx)
                            )
                        } else {
                            drawCircle(
                                color = tint,
                                radius = rPx,
                                center = Offset(x = cx + rPx, y = cy + rPx)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Crisp 5x5 dot-matrix weather icon drawn on Canvas for Weather widget & previews. */
@Composable
fun DotMatrixWeatherIcon(
    conditionCode: Int,
    color: Color = LaunchTokens.palette.onSurface,
    accentColor: Color = LaunchTokens.palette.accent,
    dotSize: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    val grid = remember(conditionCode) {
        when (conditionCode) {
            0 -> arrayOf(
                "..#..",
                ".###.",
                "#####",
                ".###.",
                "..#.."
            ) // Sun
            1, 2, 3 -> arrayOf(
                "..#..",
                ".###.",
                "#####",
                "#####",
                "....."
            ) // Cloud
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> arrayOf(
                ".###.",
                "#####",
                ".....",
                "#.#.#",
                ".#.#."
            ) // Rain
            95, 96, 99 -> arrayOf(
                ".###.",
                "#####",
                "..#..",
                ".##..",
                "..#.."
            ) // Storm
            else -> arrayOf(
                ".###.",
                "#...#",
                "#####",
                "#...#",
                ".###."
            )
        }
    }
    val gap = 1.4.dp
    val side = dotSize * 5 + gap * 4
    Canvas(modifier = modifier.size(side)) {
        val d = dotSize.toPx()
        val g = gap.toPx()
        val step = d + g
        for (r in 0..4) {
            for (c in 0..4) {
                if (grid[r][c] == '#') {
                    val isDrop = conditionCode >= 51 && r >= 3
                    drawCircle(
                        color = if (isDrop || conditionCode == 0) accentColor else color,
                        radius = d / 2f,
                        center = Offset(c * step + d / 2f, r * step + d / 2f)
                    )
                }
            }
        }
    }
}

/** Subtle repeating dot-grid backdrop decoration matching flat industrial aesthetics. */
@Composable
fun DotGridBackground(
    modifier: Modifier = Modifier,
    dotColor: Color = LaunchTokens.palette.dotSubtle,
    spacing: Dp = 18.dp,
    dotRadius: Dp = 1.dp
) {
    Canvas(modifier = modifier) {
        val step = spacing.toPx()
        val radius = dotRadius.toPx()
        if (step <= 0f) return@Canvas
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/** Flat frosted glass card — translucent tinted surface + 1dp faint 10% inner outline, zero shadows. */
@Composable
fun FrostedCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LaunchTokens.palette.frostedCard,
    borderColor: Color = LaunchTokens.palette.frostedOutline,
    cornerRadius: Dp = LaunchTokens.palette.smallCardRadius,
    outlineWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = backgroundColor,
        border = if (outlineWidth > 0.dp) BorderStroke(outlineWidth, borderColor) else null,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        content()
    }
}

/** Flat rounded card with thin monochrome outline — zero shadow, zero gradient. */
@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LaunchTokens.palette.frostedCard,
    borderColor: Color = LaunchTokens.palette.frostedOutline,
    cornerRadius: Dp = LaunchTokens.palette.smallCardRadius,
    outlineWidth: Dp = LaunchTokens.palette.outlineThickness,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = backgroundColor,
        border = if (outlineWidth > 0.dp) BorderStroke(outlineWidth, borderColor) else null,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        content()
    }
}

/** Spring press-scale modifier (0.94f on press, damping 0.8, medium stiffness) for Nothing OS 5.0 feel. */
@Composable
fun Modifier.pressScale(pressed: Boolean, targetScale: Float = 0.94f): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Flat Nothing OS 5.0 pill toggle switch with accent active track and light haptic tick. */
@Composable
fun NothingToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LaunchTokens.palette.accent
) {
    val palette = LaunchTokens.palette
    val haptic = LocalHapticFeedback.current
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "switch_thumb"
    )
    val trackColor = if (checked) accentColor else palette.onSurface.copy(alpha = 0.14f)
    val thumbColor = if (checked) Color.White else palette.onSurface
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(1.dp, if (checked) accentColor else palette.frostedOutline, RoundedCornerShape(50))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = (20.dp * thumbOffset))
                .size(24.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/** Thin-track Nothing OS 5.0 slider with round white thumb and accent active track. */
@Composable
fun NothingThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    accentColor: Color = LaunchTokens.palette.accent
) {
    val palette = LaunchTokens.palette
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = if (palette.isDark) OffWhiteSurface else Color.White,
            activeTrackColor = accentColor,
            inactiveTrackColor = palette.onSurface.copy(alpha = 0.16f)
        )
    )
}

/** Compact uppercase monospace section header with optional red indicator dot. */
@Composable
fun SectionHeader(
    title: String,
    accentDot: Boolean = false,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LaunchTokens.palette
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (accentDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = palette.muted,
                fontFamily = SpaceMonoFontFamily
            )
        }
        trailing?.invoke()
    }
}

/** Builds a crisp high-contrast grayscale ColorFilter for monochrome app icons. */
fun monochromeContrastFilter(contrast: Float): ColorFilter {
    val sat = ColorMatrix().apply { setToSaturation(0f) }
    val c = contrast.coerceIn(0.8f, 1.8f)
    val translate = (-0.5f * c + 0.5f) * 255f
    val ctr = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    sat.timesAssign(ctr)
    return ColorFilter.colorMatrix(sat)
}

/** Grayscale high-contrast filter matrix for monochrome app icons. */
val MonochromeIconFilter: ColorFilter = monochromeContrastFilter(1.25f)

/** Builds a tinted icon ColorFilter blending monochrome luminance toward the chosen tint color. */
fun tintedIconFilter(tintColor: Color, strength: Float, contrast: Float): ColorFilter {
    val s = strength.coerceIn(0f, 1f)
    val c = contrast.coerceIn(0.8f, 1.8f)
    val rT = tintColor.red
    val gT = tintColor.green
    val bT = tintColor.blue
    // Grayscale luminance weights mixed with identity based on strength
    val inv = 1f - s
    val lr = 0.2126f * c
    val lg = 0.7152f * c
    val lb = 0.0722f * c
    val m = floatArrayOf(
        inv + s * lr * rT, s * lg * rT, s * lb * rT, 0f, 0f,
        s * lr * gT, inv + s * lg * gT, s * lb * gT, 0f, 0f,
        s * lr * bT, s * lg * bT, inv + s * lb * bT, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
    return ColorFilter.colorMatrix(ColorMatrix(m))
}

/** Nothing OS 5.0 app icon: circle with centered 56% monochrome glyph, 4 style modes, sage-olive 10dp badge. */
@Composable
fun LaunchAppIcon(
    bitmap: Bitmap?,
    label: String,
    size: Dp,
    monochrome: Boolean,
    monochromeGlyph: Bitmap? = null,
    overrideCode: String? = null,
    notificationCount: Int = 0,
    showNotificationBadge: Boolean = true,
    isWorkProfile: Boolean = false,
    iconShape: IconShapeStyle = IconShapeStyle.CIRCLE,
    badgeStyle: DotBadgeStyle = DotBadgeStyle.DOT,
    badgeColor: Color = SageOliveBadge,
    iconStyleMode: IconStyleMode = LaunchTokens.palette.iconStyleMode,
    modifier: Modifier = Modifier
) {
    val palette = LaunchTokens.palette
    val effectiveMode = when {
        overrideCode == "ORIGINAL" -> IconStyleMode.ORIGINAL
        !monochrome && iconStyleMode == IconStyleMode.TINTED -> IconStyleMode.ORIGINAL
        else -> iconStyleMode
    }
    val imageBitmap: ImageBitmap? = remember(bitmap) { bitmap?.asImageBitmap() }
    val glyphBitmap: ImageBitmap? = remember(monochromeGlyph) { monochromeGlyph?.asImageBitmap() }
    val shape = remember(iconShape, size) {
        when (iconShape) {
            IconShapeStyle.CIRCLE -> CircleShape
            IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(size * 0.28f)
            IconShapeStyle.SQUIRCLE -> RoundedCornerShape(size * 0.36f)
            IconShapeStyle.SQUARE -> RoundedCornerShape(8.dp)
            IconShapeStyle.DOT_MATRIX -> RoundedCornerShape(size * 0.24f)
        }
    }

    val circleBg = when (effectiveMode) {
        IconStyleMode.TINTED -> {
            if (palette.iconTintEnabled) {
                lerp(OffWhiteSurface, palette.iconTintColor, palette.iconTintStrength * 0.45f)
            } else {
                OffWhiteSurface
            }
        }
        IconStyleMode.DARK_CIRCLES -> Color(0xFF1F1F1D)
        IconStyleMode.OUTLINE_ONLY -> Color.Transparent
        IconStyleMode.ORIGINAL -> Color.Transparent
    }
    val glyphTint = when (effectiveMode) {
        IconStyleMode.TINTED -> Color(0xFF111111)
        IconStyleMode.DARK_CIRCLES -> OffWhiteSurface
        IconStyleMode.OUTLINE_ONLY -> palette.onSurface
        IconStyleMode.ORIGINAL -> Color.Unspecified
    }
    val borderStroke = when (effectiveMode) {
        IconStyleMode.OUTLINE_ONLY -> BorderStroke(1.25.dp, palette.onSurface.copy(alpha = 0.72f))
        IconStyleMode.TINTED -> if (palette.iconBorderEnabled) BorderStroke(1.dp, palette.frostedOutline) else null
        IconStyleMode.DARK_CIRCLES -> BorderStroke(1.dp, Color(0x1FFFFFFF))
        IconStyleMode.ORIGINAL -> null
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(circleBg)
                .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (iconShape == IconShapeStyle.DOT_MATRIX) {
                DotGridBackground(
                    modifier = Modifier.fillMaxSize(),
                    dotColor = glyphTint.copy(alpha = if (effectiveMode == IconStyleMode.ORIGINAL) 0.10f else 0.14f),
                    spacing = 7.dp,
                    dotRadius = 0.9.dp
                )
            }
            when {
                overrideCode == "RED_DOT" -> {
                    Box(
                        modifier = Modifier
                            .size(size * 0.36f)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }
                overrideCode == "MONO_LETTER" -> {
                    Text(
                        text = label.take(1).uppercase(),
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (size.value * 0.42f).sp,
                        color = if (effectiveMode == IconStyleMode.ORIGINAL) palette.onSurface else glyphTint
                    )
                }
                overrideCode == "RING" -> {
                    Box(
                        modifier = Modifier
                            .size(size * 0.50f)
                            .border(2.5.dp, if (effectiveMode == IconStyleMode.ORIGINAL) palette.onSurface else glyphTint, CircleShape)
                    )
                }
                overrideCode == "GRID" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(2) {
                                    Box(
                                        modifier = Modifier
                                            .size(size * 0.13f)
                                            .clip(CircleShape)
                                            .background(if (effectiveMode == IconStyleMode.ORIGINAL) palette.onSurface else glyphTint)
                                    )
                                }
                            }
                        }
                    }
                }
                effectiveMode == IconStyleMode.ORIGINAL && imageBitmap != null -> {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(palette.iconPaddingDp.dp)
                            .clip(shape)
                            .graphicsLayer {
                                scaleX = palette.iconScale
                                scaleY = palette.iconScale
                            }
                    )
                }
                glyphBitmap != null -> {
                    // Single solid monochrome glyph centered at ~56% of the circle size
                    Image(
                        bitmap = glyphBitmap,
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(glyphTint),
                        modifier = Modifier
                            .size(size * 0.56f)
                            .graphicsLayer {
                                scaleX = palette.iconScale
                                scaleY = palette.iconScale
                            }
                    )
                }
                imageBitmap != null -> {
                    val monoFilter = remember(palette.iconContrast, effectiveMode, glyphTint) {
                        tintedIconFilter(glyphTint, 1f, palette.iconContrast)
                    }
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        colorFilter = monoFilter,
                        modifier = Modifier
                            .size(size * 0.56f)
                            .clip(CircleShape)
                            .graphicsLayer {
                                scaleX = palette.iconScale
                                scaleY = palette.iconScale
                            }
                    )
                }
                else -> {
                    Text(
                        text = label.trim().take(1).uppercase().ifEmpty { "•" },
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (size.value * 0.42f).sp,
                        color = if (effectiveMode == IconStyleMode.ORIGINAL) palette.onSurface else glyphTint
                    )
                }
            }
        }

        if (isWorkProfile) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(palette.onSurface)
                    .border(1.5.dp, palette.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WorkOutline,
                    contentDescription = "Work profile app",
                    tint = palette.background,
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        if (showNotificationBadge && notificationCount > 0 && badgeStyle != DotBadgeStyle.HIDDEN) {
            val showNum = badgeStyle == DotBadgeStyle.NUMBER && notificationCount > 0
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(1.5.dp, palette.background, CircleShape)
                    .padding(horizontal = if (showNum) 4.dp else 0.dp)
                    .size(
                        width = if (showNum && notificationCount > 9) 22.dp else if (showNum) 17.dp else 10.dp,
                        height = if (showNum) 17.dp else 10.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (showNum) {
                    Text(
                        text = if (notificationCount > 99) "99" else notificationCount.toString(),
                        color = Color(0xFF111111),
                        fontSize = 8.sp,
                        fontFamily = GeistMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 9.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Labelled pill toggle chip used across Settings, Drawer, and Control Panel. */
@Composable
fun MonoPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useAccent: Boolean = false
) {
    val palette = LaunchTokens.palette
    val bg = when {
        selected && useAccent -> palette.accent
        selected -> palette.inverseSurface
        else -> Color.Transparent
    }
    val fg = when {
        selected && useAccent -> Color.White
        selected -> palette.onInverseSurface
        else -> palette.onSurface
    }
    val borderColor = if (selected) bg else palette.outline

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
