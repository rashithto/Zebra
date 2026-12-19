package com.example.ui.components

import android.view.Choreographer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GeistMonoFontFamily
import kotlin.math.roundToInt

/** Lightweight non-interactive frame-time HUD driven by Choreographer.FrameCallback (active only when enabled). */
@Composable
fun FrameTimeOverlay(
    modifier: Modifier = Modifier
) {
    var metricsText by remember { mutableStateOf("FPS -- · --ms") }
    var isJanky by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val choreographer = Choreographer.getInstance()
        var lastFrameNs = 0L
        var accumMs = 0f
        var frameCount = 0
        var maxMs = 0f
        var slowFrames = 0
        var lastReportNs = System.nanoTime()

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastFrameNs != 0L) {
                    val deltaMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                    if (deltaMs in 0.5f..250f) {
                        accumMs += deltaMs
                        frameCount++
                        if (deltaMs > maxMs) maxMs = deltaMs
                        if (deltaMs > 16.7f) slowFrames++
                    }
                }
                lastFrameNs = frameTimeNanos

                if (frameTimeNanos - lastReportNs >= 500_000_000L && frameCount > 0) {
                    val avgMs = accumMs / frameCount
                    val fps = (1000f / avgMs.coerceAtLeast(1f)).roundToInt()
                    isJanky = maxMs > 18f || slowFrames > 0
                    metricsText = "${fps} FPS · ${avgMs.roundToInt()}ms (max ${maxMs.roundToInt()}ms · ${slowFrames}j)"
                    accumMs = 0f
                    frameCount = 0
                    maxMs = 0f
                    slowFrames = 0
                    lastReportNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose { choreographer.removeFrameCallback(callback) }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xD8000000))
            .border(1.dp, if (isJanky) Color(0xFFD71921) else Color(0x55FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = metricsText,
            fontFamily = GeistMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            color = if (isJanky) Color(0xFFFF6B6B) else Color(0xFF7BE382)
        )
    }
}
