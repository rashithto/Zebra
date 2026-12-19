package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.CaptureItem
import com.example.data.CaptureKind
import com.example.data.CaptureStorage
import com.example.services.PermissionHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaptureScreen(
    captures: List<CaptureItem>,
    onAddNote: (String, CaptureKind) -> Unit,
    onAddPhoto: (Uri, String) -> Unit,
    onDeleteCapture: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var groupByTag by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    DisposableEffect(recognizer) {
        onDispose { runCatching { recognizer?.destroy() } }
    }

    fun startVoice() {
        val sr = recognizer ?: run {
            onShowMessage("Speech recognition unavailable on this device")
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                onShowMessage("Voice capture stopped")
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    onAddNote(spoken, CaptureKind.VOICE)
                    onShowMessage("Voice note saved")
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) draft = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
        runCatching { sr.startListening(intent) }.onFailure {
            listening = false
            onShowMessage("Could not start microphone")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice() else onShowMessage("Microphone permission needed for voice notes")
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onAddPhoto(uri, draft)
            draft = ""
        }
    }

    val filtered = remember(captures, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) captures else captures.filter {
            it.text.lowercase().contains(q) || it.tag.lowercase().contains(q)
        }
    }

    val grouped = remember(filtered, groupByTag) {
        if (groupByTag) filtered.groupBy { it.tag }
        else filtered.groupBy { CaptureStorage.dateBucketLabel(it.createdAt) }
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
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(palette.accent))
                    Spacer(Modifier.width(8.dp))
                    Text("CAPTURE", style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Capture", tint = palette.onSurface)
                }
            }

            // Composer
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text(if (listening) "Listening..." else "Quick note, idea, or reminder") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (listening) palette.accent else palette.onSurface,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.onSurface,
                            unfocusedTextColor = palette.onSurface
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FlatCard(
                            cornerRadius = 50.dp,
                            backgroundColor = if (listening) palette.accent else palette.elevated,
                            borderColor = if (listening) palette.accent else palette.outline,
                            onClick = {
                                if (listening) {
                                    runCatching { recognizer?.stopListening() }
                                    listening = false
                                } else if (PermissionHelper.hasMicrophone(context)) {
                                    startVoice()
                                } else {
                                    runCatching { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (listening) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                                    contentDescription = "Voice Note",
                                    tint = if (listening) androidx.compose.ui.graphics.Color.White else palette.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (listening) "STOP" else "VOICE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (listening) androidx.compose.ui.graphics.Color.White else palette.onSurface
                                )
                            }
                        }
                        FlatCard(
                            cornerRadius = 50.dp,
                            backgroundColor = palette.elevated,
                            onClick = { runCatching { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Photo", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PHOTO", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                            }
                        }
                        FlatCard(
                            cornerRadius = 50.dp,
                            backgroundColor = palette.inverseSurface,
                            borderColor = palette.inverseSurface,
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onAddNote(draft, CaptureKind.NOTE)
                                    draft = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.EditNote, contentDescription = "Save Note", tint = palette.onInverseSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SAVE", style = MaterialTheme.typography.labelMedium, color = palette.onInverseSurface)
                            }
                        }
                    }
                }
            }

            // Search + grouping toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Search captures...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.onSurface,
                        unfocusedBorderColor = palette.outline,
                        focusedTextColor = palette.onSurface,
                        unfocusedTextColor = palette.onSurface
                    )
                )
                MonoPillChip(
                    label = if (groupByTag) "Tag" else "Date",
                    selected = true,
                    onClick = { groupByTag = !groupByTag }
                )
            }

            // Grouped captures feed
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (grouped.isEmpty()) {
                    item {
                        FlatCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Save quick thoughts, live voice transcripts, or photos. Captures auto-group by date or keyword.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    grouped.forEach { (bucket, list) ->
                        item(key = "hdr_$bucket") {
                            SectionHeader("$bucket · ${list.size}", accentDot = bucket == "TODAY")
                        }
                        items(list, key = { it.id }) { item ->
                            CaptureEntryCard(item = item, onDelete = { onDeleteCapture(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptureEntryCard(item: CaptureItem, onDelete: () -> Unit) {
    val palette = LaunchTokens.palette
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val bmp = remember(item.photoPath) {
        item.photoPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    FlatCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.kind.label.uppercase(), fontFamily = SpaceMonoFontFamily, color = palette.accent, style = MaterialTheme.typography.labelMedium)
                    Text("· ${item.tag}", fontFamily = SpaceMonoFontFamily, color = palette.muted, style = MaterialTheme.typography.labelMedium)
                    Text("· ${timeFmt.format(Date(item.createdAt))}", fontFamily = SpaceMonoFontFamily, color = palette.muted, style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete capture", tint = palette.muted, modifier = Modifier.size(18.dp))
                }
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = item.text,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp))
                )
            }
            Text(item.text, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
        }
    }
}
