package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.DotMatrixText
import com.example.ui.theme.SignalRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

/** Pure-black dimmed AMOLED always-on dot-matrix clock with gentle pixel-shift against burn-in. */
@Composable
fun AlwaysOnClockScreen(
    batteryInfo: Pair<Int, Boolean>,
    hasUnreadNotifications: Boolean,
    onDismiss: () -> Unit
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val date = remember(now / 60_000L) { Date(now) }
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
    val dayStr = SimpleDateFormat("EEE dd MMM", Locale.getDefault()).format(date).uppercase()
    val shiftY = remember(now / 60_000L) { (sin((now / 60_000.0) * 0.4) * 28.0).dp }
    val (pct, charging) = batteryInfo

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = shiftY)
        ) {
            DotMatrixText(
                text = timeStr,
                dotSize = 7.dp,
                dotGap = 2.6.dp,
                charGap = 8.dp,
                color = Color.White.copy(alpha = 0.62f),
                accentCharIndices = if ((now / 1000L) % 2L == 0L) setOf(2) else emptySet(),
                accentColor = SignalRed.copy(alpha = 0.65f)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = dayStr,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.4f)
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (charging) "$pct% +" else "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.36f)
                )
                if (hasUnreadNotifications) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(SignalRed.copy(alpha = 0.7f))
                    )
                }
            }
            Spacer(Modifier.height(48.dp))
            Text(
                text = "TAP TO EXIT",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.16f)
            )
        }
    }
}
