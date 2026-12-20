package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.styledSurface
import com.example.ui.theme.LaunchTokens

data class GlassMenuItem(
    val icon: ImageVector,
    val label: String,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Glass/Blur long-press context menu used for Home, Icons, and Widgets
 * ONLY when SurfaceMaterialStyle is BLUR or LIQUID_GLASS (Standard keeps the plain menu).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassMenuDialog(
    title: String,
    subtitle: String? = null,
    items: List<GlassMenuItem>,
    onDismiss: () -> Unit
) {
    val palette = LaunchTokens.palette
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .styledSurface(cornerRadiusDp = 28)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = palette.outline.copy(alpha = 0.5f))
            Spacer(Modifier.height(4.dp))
            items.forEach { entry ->
                val tint: Color = if (entry.destructive) palette.accent else palette.onSurface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable {
                            onDismiss()
                            entry.onClick()
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(entry.icon, contentDescription = entry.label, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(entry.label, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
