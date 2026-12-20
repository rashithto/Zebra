package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.CornerShapeMode
import com.example.data.GlowMode
import com.example.data.SurfaceMaterialStyle
import com.example.ui.theme.LaunchTokens

/**
 * Resolves the active corner geometry from user preference (Round / Squircle / Square).
 */
fun resolveCornerShape(mode: CornerShapeMode, radiusDp: Int): Shape = when (mode) {
    CornerShapeMode.ROUND -> RoundedCornerShape(radiusDp.coerceIn(0, 40).dp)
    CornerShapeMode.SQUIRCLE -> RoundedCornerShape(
        topStart = (radiusDp.coerceIn(0, 40) * 1.15f).dp,
        topEnd = (radiusDp.coerceIn(0, 40) * 1.15f).dp,
        bottomEnd = (radiusDp.coerceIn(0, 40) * 1.15f).dp,
        bottomStart = (radiusDp.coerceIn(0, 40) * 1.15f).dp
    )
    CornerShapeMode.SQUARE -> RoundedCornerShape(radiusDp.coerceIn(0, 6).dp)
}

/**
 * AGSL liquid-glass refraction shader for Android 13+ (API 33+).
 * Applies a subtle optical lens bend + edge sheen without hurting legibility.
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float strength;

half4 main(float2 coord) {
    float2 uv = coord / max(size, float2(1.0, 1.0));
    float2 centered = uv - float2(0.5, 0.5);
    float dist = length(centered);
    float edge = smoothstep(0.28, 0.52, dist);
    float2 refractOffset = centered * edge * strength * 10.0;
    float2 samplePos = clamp(coord - refractOffset, float2(0.0, 0.0), size);
    half4 col = content.eval(samplePos);
    // Subtle top-left specular highlight edge
    float sheen = smoothstep(0.55, 0.0, uv.x + uv.y) * 0.08 * strength;
    return half4(col.rgb + half3(sheen), col.a);
}
"""

/**
 * Applies real RenderEffect blur on Android 12+ ONLY while idle (never during scroll/drag
 * and never in Performance mode or low-battery auto mode).
 */
fun Modifier.applyIdleBackgroundBlur(
    enabled: Boolean,
    isInteracting: Boolean,
    radiusPx: Float = 24f,
    useLiquidShader: Boolean = false
): Modifier {
    if (!enabled || isInteracting || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this.graphicsLayer {
        runCatching {
            val safeRadius = radiusPx.coerceAtLeast(0.5f)
            val effect = if (useLiquidShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
                    setFloatUniform("size", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    setFloatUniform("strength", 0.65f)
                }
                val blur = AndroidRenderEffect.createBlurEffect(safeRadius * 0.7f, safeRadius * 0.7f, Shader.TileMode.CLAMP)
                val glass = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
                AndroidRenderEffect.createChainEffect(glass, blur).asComposeRenderEffect()
            } else {
                AndroidRenderEffect.createBlurEffect(safeRadius, safeRadius, Shader.TileMode.CLAMP).asComposeRenderEffect()
            }
            renderEffect = effect
        }
    }
}

/**
 * Unified surface modifier honoring Standard / Blur / Liquid Glass, GlowMode, and CornerShapeMode.
 * When materialStyle == STANDARD and glowMode == OFF, matches Launch's exact existing look.
 */
@Composable
fun Modifier.styledSurface(
    cornerRadiusDp: Int = LaunchTokens.palette.cornerRadius.value.toInt(),
    baseBackground: Color = LaunchTokens.palette.frostedCard,
    outlineColor: Color = LaunchTokens.palette.frostedOutline,
    outlineWidth: Dp = LaunchTokens.palette.outlineThickness,
    isInteracting: Boolean = false
): Modifier {
    val palette = LaunchTokens.palette
    val effectiveStyle = if (palette.performanceReduced) SurfaceMaterialStyle.STANDARD else palette.materialStyle
    val safeRadiusDp = cornerRadiusDp.coerceAtLeast(0)
    val shape = resolveCornerShape(palette.cornerShapeMode, safeRadiusDp)
    val cornerDpVal = when (palette.cornerShapeMode) {
        CornerShapeMode.SQUARE -> safeRadiusDp.coerceAtMost(6).dp
        CornerShapeMode.SQUIRCLE -> (safeRadiusDp.coerceAtMost(40) * 1.15f).dp
        CornerShapeMode.ROUND -> safeRadiusDp.coerceAtMost(40).dp
    }

    val glowMod = when {
        palette.glowMode == GlowMode.OFF || palette.performanceReduced -> Modifier
        palette.glowMode == GlowMode.SOFT -> Modifier.shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Color(palette.glowColorHex).copy(alpha = 0.45f),
            spotColor = Color(palette.glowColorHex).copy(alpha = 0.45f)
        )
        else -> Modifier.shadow(
            elevation = 20.dp,
            shape = shape,
            ambientColor = Color(palette.glowColorHex).copy(alpha = 0.85f),
            spotColor = Color(palette.glowColorHex).copy(alpha = 0.85f)
        )
    }

    val bg = when {
        isInteracting && effectiveStyle != SurfaceMaterialStyle.STANDARD ->
            palette.card.copy(alpha = if (palette.isDark) 0.94f else 0.96f)
        effectiveStyle == SurfaceMaterialStyle.LIQUID_GLASS ->
            palette.surface.copy(alpha = if (palette.isDark) 0.34f else 0.42f)
        effectiveStyle == SurfaceMaterialStyle.BLUR ->
            palette.surface.copy(alpha = if (palette.isDark) 0.56f else 0.64f)
        else -> baseBackground
    }

    val glassOverlay = if (effectiveStyle == SurfaceMaterialStyle.LIQUID_GLASS && !isInteracting) {
        val highlightColor = if (palette.isDark) Color.White else Color.White
        Modifier.drawWithContent {
            drawContent()
            // Soft inner glow sheen (top-left light refraction)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        highlightColor.copy(alpha = 0.22f),
                        Color.Transparent,
                        Color(palette.glowColorHex).copy(alpha = if (palette.glowMode == GlowMode.OFF) 0.04f else 0.14f)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                cornerRadius = CornerRadius(cornerDpVal.toPx())
            )
            // Specular highlight edge
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        highlightColor.copy(alpha = 0.48f),
                        highlightColor.copy(alpha = 0.08f),
                        highlightColor.copy(alpha = 0.24f)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                cornerRadius = CornerRadius(cornerDpVal.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    } else Modifier

    val borderMod = if (outlineWidth > 0.dp && effectiveStyle != SurfaceMaterialStyle.LIQUID_GLASS) {
        Modifier.border(outlineWidth, outlineColor, shape)
    } else Modifier

    return this
        .then(glowMod)
        .clip(shape)
        .background(bg)
        .then(glassOverlay)
        .then(borderMod)
}
