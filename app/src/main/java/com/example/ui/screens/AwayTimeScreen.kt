package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.services.AwayTimeState
import com.example.services.AwayTimeTracker
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SpaceMonoFontFamily

@Composable
fun AwayTimeScreen(
    awayState: AwayTimeState,
    onClearHistory: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val maxDayMs = awayState.dailyStats.maxOfOrNull { it.longestBreakMs }?.coerceAtLeast(1L) ?: 1L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Away Time", fontFamily = GeistFontFamily, fontWeight = FontWeight.Medium, fontSize = 28.sp, color = palette.onSurface)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Away Time", tint = palette.onSurface)
                }
            }

            Text(
                "Tracks how long your phone stays put down using screen on/off events. All data stays strictly on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted
            )

            // Hero longest break today
            FlatCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                        Spacer(Modifier.width(8.dp))
                        Text("LONGEST BREAK TODAY", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    }
                    Text(
                        text = AwayTimeTracker.formatDuration(awayState.longestTodayMs),
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 48.sp,
                        color = palette.onSurface
                    )
                    Text(
                        "Last break: ${AwayTimeTracker.formatDuration(awayState.lastBreakMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FlatCard(cornerRadius = 24.dp, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("WEEK BEST", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Text(
                            AwayTimeTracker.formatDuration(awayState.longestWeekMs),
                            fontFamily = SpaceMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = palette.onSurface
                        )
                    }
                }
                FlatCard(cornerRadius = 24.dp, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val todayTotal = awayState.dailyStats.lastOrNull()?.totalAwayMs ?: 0L
                        Text("TODAY TOTAL", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Text(
                            AwayTimeTracker.formatDuration(todayTotal),
                            fontFamily = SpaceMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = palette.accent
                        )
                    }
                }
            }

            SectionHeader("7-DAY DOT CHART", accentDot = true)
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val maxDots = 10
                        awayState.dailyStats.forEachIndexed { idx, day ->
                            val isToday = idx == awayState.dailyStats.lastIndex
                            val filledDots = if (day.longestBreakMs <= 0L) 0
                            else ((day.longestBreakMs.toFloat() / maxDayMs) * maxDots).toInt().coerceIn(1, maxDots)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (day.longestBreakMs > 0L) AwayTimeTracker.formatDuration(day.longestBreakMs) else "–",
                                    fontFamily = SpaceMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = if (isToday) palette.onSurface else palette.muted,
                                    maxLines = 1
                                )
                                Canvas(modifier = Modifier.width(18.dp).height(110.dp)) {
                                    val dotR = 3.5.dp.toPx()
                                    val stepY = size.height / maxDots
                                    for (row in 0 until maxDots) {
                                        val fromBottom = maxDots - 1 - row
                                        val active = fromBottom < filledDots
                                        drawCircle(
                                            color = when {
                                                active && isToday -> palette.accent
                                                active -> palette.onSurface
                                                else -> palette.outline.copy(alpha = 0.5f)
                                            },
                                            radius = dotR,
                                            center = Offset(size.width / 2f, row * stepY + stepY / 2f)
                                        )
                                    }
                                }
                                Text(
                                    text = day.dayShort,
                                    fontFamily = SpaceMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = if (isToday) palette.accent else palette.muted
                                )
                            }
                        }
                    }
                }
            }

            FlatCard(
                cornerRadius = 22.dp,
                onClick = onClearHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("CLEAR AWAY TIME HISTORY", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                }
            }
        }
    }
}
