package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CollectorSticker
import com.example.data.StickerCropShape
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens

@Composable
fun CollectorScreen(
    stickers: List<CollectorSticker>,
    onCreateSticker: (Uri, String, StickerCropShape, Boolean, Boolean) -> Unit,
    onPlaceSticker: (CollectorSticker) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    var selectedShape by remember { mutableStateOf(StickerCropShape.SQUIRCLE) }
    var cutoutBg by remember { mutableStateOf(false) }
    var monochrome by remember { mutableStateOf(false) }
    var labelDraft by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCreateSticker(uri, labelDraft, selectedShape, cutoutBg, monochrome)
            labelDraft = ""
        }
    }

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("COLLECTOR", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Collector", tint = palette.onSurface)
                }
            }

            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CREATE STICKER", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StickerCropShape.entries.forEach { sh ->
                            MonoPillChip(sh.label, selected = selectedShape == sh, onClick = { selectedShape = sh })
                        }
                    }
                    OutlinedTextField(
                        value = labelDraft,
                        onValueChange = { labelDraft = it },
                        label = { Text("Sticker label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.onSurface,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.onSurface,
                            unfocusedTextColor = palette.onSurface
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Edge cutout", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                            Text("Remove plain border background offline", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                        }
                        Switch(
                            checked = cutoutBg,
                            onCheckedChange = { cutoutBg = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.inverseSurface, checkedThumbColor = palette.onInverseSurface)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Monochrome finish", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                            Text("Turn off to keep full photo color", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                        }
                        Switch(
                            checked = monochrome,
                            onCheckedChange = { monochrome = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.inverseSurface, checkedThumbColor = palette.onInverseSurface)
                        )
                    }
                    FlatCard(
                        cornerRadius = 50.dp,
                        backgroundColor = palette.inverseSurface,
                        borderColor = palette.inverseSurface,
                        onClick = {
                            runCatching { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = palette.onInverseSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("PICK PHOTO & SAVE STICKER", style = MaterialTheme.typography.labelLarge, color = palette.onInverseSurface)
                        }
                    }
                }
            }

            SectionHeader("YOUR STICKERS · ${stickers.size}", accentDot = stickers.isNotEmpty())
            if (stickers.isEmpty()) {
                FlatCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No stickers yet. Pick any photo above to crop a die-cut sticker and place it on your Home screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(stickers, key = { it.id }) { sticker ->
                        val bmp = remember(sticker.filePath) {
                            runCatching { BitmapFactory.decodeFile(sticker.filePath)?.asImageBitmap() }.getOrNull()
                        }
                        FlatCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.elevated)
                                        .clickable { onPlaceSticker(sticker) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = sticker.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(6.dp)
                                        )
                                    }
                                }
                                Text(sticker.label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    MonoPillChip("Place", selected = true, onClick = { onPlaceSticker(sticker) }, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteSticker(sticker.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete sticker", tint = palette.muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
