package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.WallpaperPalette
import com.example.data.WallpaperStyle
import com.example.services.WallpaperGenerator
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpaperStudioScreen(
    settings: com.example.data.LauncherSettings,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var style by remember { mutableStateOf(WallpaperStyle.DOT_GRID) }
    var wallPalette by remember { mutableStateOf(WallpaperPalette.BLACK) }
    var dotSpacing by remember(settings.wallDotSpacing) { mutableFloatStateOf(settings.wallDotSpacing.toFloat().coerceIn(12f, 40f)) }
    var accentDensity by remember(settings.wallHalftoneStrength) { mutableFloatStateOf(settings.wallHalftoneStrength.coerceIn(0.1f, 1f)) }
    var sourcePhoto by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var applying by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = WallpaperGenerator.decodePhotoFromUri(context, uri)
                if (bmp != null) {
                    sourcePhoto = bmp
                    style = WallpaperStyle.PHOTO_HALFTONE
                } else {
                    onShowMessage("Could not load photo")
                }
            }
        }
    }

    LaunchedEffect(style, wallPalette, dotSpacing, accentDensity, sourcePhoto) {
        previewBitmap = withContext(Dispatchers.Default) {
            WallpaperGenerator.generate(
                style = style,
                palette = wallPalette,
                width = 480,
                height = 1040,
                dotSpacing = dotSpacing.toInt(),
                accentDensity = accentDensity,
                sourcePhoto = sourcePhoto
            )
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WALLPAPERS", style = MaterialTheme.typography.headlineMedium, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.onSurface)
                }
            }

            // Preview card
            FlatCard(
                cornerRadius = 30.dp,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .aspectRatio(9f / 19.5f)
                    .align(Alignment.CenterHorizontally)
            ) {
                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Wallpaper preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp))
                    )
                }
            }

            SectionHeader("STYLE", accentDot = true)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallpaperStyle.entries.forEach { s ->
                    MonoPillChip(
                        label = s.label,
                        selected = style == s,
                        onClick = { style = s },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionHeader("PALETTE")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallpaperPalette.entries.forEach { p ->
                    MonoPillChip(
                        label = p.label,
                        selected = wallPalette == p,
                        useAccent = p == WallpaperPalette.RED,
                        onClick = { wallPalette = p },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            FlatCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DOT SPACING · ${dotSpacing.toInt()}", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Slider(
                        value = dotSpacing,
                        onValueChange = { dotSpacing = it },
                        valueRange = 12f..40f,
                        colors = SliderDefaults.colors(thumbColor = palette.onSurface, activeTrackColor = palette.onSurface)
                    )
                    Text("CONTRAST / DENSITY", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Slider(
                        value = accentDensity,
                        onValueChange = { accentDensity = it },
                        valueRange = 0.1f..1f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.onSurface)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FlatCard(
                    cornerRadius = 50.dp,
                    onClick = {
                        runCatching { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PICK PHOTO", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                    }
                }
                FlatCard(
                    cornerRadius = 50.dp,
                    backgroundColor = palette.inverseSurface,
                    borderColor = palette.inverseSurface,
                    onClick = {
                        if (applying) return@FlatCard
                        applying = true
                        scope.launch {
                            val hiRes = withContext(Dispatchers.Default) {
                                WallpaperGenerator.generate(
                                    style = style,
                                    palette = wallPalette,
                                    width = 1080,
                                    height = 2400,
                                    dotSpacing = (dotSpacing * 2f).toInt(),
                                    accentDensity = accentDensity,
                                    sourcePhoto = sourcePhoto
                                )
                            }
                            val ok = WallpaperGenerator.applyWallpaper(context, hiRes)
                            applying = false
                            onShowMessage(if (ok) "Wallpaper applied" else "Could not apply wallpaper")
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (applying) "APPLYING..." else "SET WALLPAPER",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onInverseSurface
                        )
                    }
                }
            }
        }
    }
}
