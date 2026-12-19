package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

val QUICK_ACCENT_SWATCHES = listOf(
    0xFFD71921, // Classic Signal Red
    0xFFFFFFFF, // Pure White
    0xFF000000, // Pure Black
    0xFFFF5A1F, // Amber Orange
    0xFF00C2A8, // Mint Teal
    0xFF3B82F6, // Electric Blue
    0xFFEAB308  // Industrial Yellow
)

/** Interactive HSV color wheel + quick swatches + hex input for Theme Accent & Widget styling. */
@Composable
fun AccentColorWheelPicker(
    selectedColorHex: Long,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LaunchTokens.palette
    val initialHsv = remember(selectedColorHex) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(selectedColorHex.toInt(), arr)
        arr
    }
    var hue by remember(selectedColorHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(selectedColorHex) { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.05f)) }
    var hexInput by remember(selectedColorHex) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and selectedColorHex.toInt()))
    }

    val wheelColors = remember {
        listOf(
            Color.Red, Color.Yellow, Color.Green,
            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
        )
    }

    fun emitColor(h: Float, s: Float) {
        val intColor = android.graphics.Color.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), 1f))
        val longColor = (0xFF000000L or (intColor.toLong() and 0x00FFFFFFL))
        hexInput = String.format("#%06X", 0xFFFFFF and intColor)
        onColorSelected(longColor)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick monochrome & signal swatches
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            QUICK_ACCENT_SWATCHES.forEach { swatch ->
                val isSelected = (swatch and 0xFFFFFFL) == (selectedColorHex and 0xFFFFFFL)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(swatch))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) palette.onSurface else palette.outline,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(swatch) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Color wheel
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = min(cx, cy)
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()
                            val dist = (hypot(dx.toDouble(), dy.toDouble()).toFloat() / r).coerceIn(0f, 1f)
                            hue = angle
                            sat = dist
                            emitColor(hue, sat)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = min(cx, cy)
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()
                            val dist = (hypot(dx.toDouble(), dy.toDouble()).toFloat() / r).coerceIn(0f, 1f)
                            hue = angle
                            sat = dist
                            emitColor(hue, sat)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(136.dp)) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(brush = Brush.sweepGradient(wheelColors, center), radius = radius, center = center)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius),
                        radius = radius,
                        center = center
                    )
                    drawCircle(color = palette.outline, radius = radius, center = center, style = Stroke(width = 2f))
                    val rad = Math.toRadians(hue.toDouble())
                    val kx = center.x + (cos(rad) * radius * sat).toFloat()
                    val ky = center.y + (sin(rad) * radius * sat).toFloat()
                    drawCircle(color = Color.Black, radius = 10f, center = Offset(kx, ky), style = Stroke(width = 3f))
                    drawCircle(color = Color.White, radius = 7f, center = Offset(kx, ky), style = Stroke(width = 2f))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(selectedColorHex))
                            .border(1.dp, palette.outline, RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = hexInput,
                        fontFamily = SpaceMonoFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSurface
                    )
                }
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.trim().take(7)
                        hexInput = cleaned
                        val hex = cleaned.removePrefix("#")
                        if (hex.length == 6 && hex.all { it.isDigit() || it.uppercaseChar() in 'A'..'F' }) {
                            val parsed = 0xFF000000L or hex.toLong(16)
                            onColorSelected(parsed)
                        }
                    },
                    label = { Text("HEX") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.onSurface,
                        unfocusedBorderColor = palette.outline,
                        focusedTextColor = palette.onSurface,
                        unfocusedTextColor = palette.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
