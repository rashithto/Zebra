package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.captureDataStore by preferencesDataStore(name = "launch_captures")

enum class CaptureKind(val label: String) {
    NOTE("Note"),
    VOICE("Voice"),
    PHOTO("Photo")
}

@Immutable
data class CaptureItem(
    val id: String,
    val kind: CaptureKind,
    val text: String,
    val tag: String,
    val photoPath: String? = null,
    val createdAt: Long
)

class CaptureStorage(private val context: Context) {
    private object Keys {
        val ITEMS = stringPreferencesKey("captures_json")
    }

    private val photosDir: File
        get() = File(context.filesDir, "captures").apply { if (!exists()) mkdirs() }

    val capturesFlow: Flow<List<CaptureItem>> = context.captureDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            parseItems(p[Keys.ITEMS].orEmpty()).sortedByDescending { it.createdAt }
        }

    suspend fun addNote(text: String, kind: CaptureKind = CaptureKind.NOTE): CaptureItem? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        val item = CaptureItem(
            id = UUID.randomUUID().toString(),
            kind = kind,
            text = clean,
            tag = autoTag(clean, kind),
            createdAt = System.currentTimeMillis()
        )
        runCatching {
            context.captureDataStore.edit { p ->
                val list = parseItems(p[Keys.ITEMS].orEmpty()).toMutableList()
                list.add(0, item)
                p[Keys.ITEMS] = serializeItems(list)
            }
        }
        return item
    }

    suspend fun addPhoto(uri: Uri, caption: String): CaptureItem? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext null
            if (bmp.width <= 0 || bmp.height <= 0) return@withContext null
            val maxSide = 960
            val scaled = if (bmp.width > maxSide || bmp.height > maxSide) {
                val ratio = minOf(maxSide.toFloat() / bmp.width, maxSide.toFloat() / bmp.height)
                Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt().coerceAtLeast(1), (bmp.height * ratio).toInt().coerceAtLeast(1), true)
            } else bmp
            val id = UUID.randomUUID().toString()
            val outFile = File(photosDir, "cap_$id.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            val text = caption.trim().ifBlank { "Captured photo" }
            val item = CaptureItem(
                id = id,
                kind = CaptureKind.PHOTO,
                text = text,
                tag = autoTag(text, CaptureKind.PHOTO),
                photoPath = outFile.absolutePath,
                createdAt = System.currentTimeMillis()
            )
            context.captureDataStore.edit { p ->
                val list = parseItems(p[Keys.ITEMS].orEmpty()).toMutableList()
                list.add(0, item)
                p[Keys.ITEMS] = serializeItems(list)
            }
            item
        }.getOrNull()
    }

    suspend fun deleteCapture(id: String) = withContext(Dispatchers.IO) {
        runCatching {
            context.captureDataStore.edit { p ->
                val list = parseItems(p[Keys.ITEMS].orEmpty())
                val target = list.firstOrNull { it.id == id }
                target?.photoPath?.let { runCatching { File(it).delete() } }
                p[Keys.ITEMS] = serializeItems(list.filterNot { it.id == id })
            }
        }
    }

    private fun autoTag(text: String, kind: CaptureKind): String {
        val lower = text.lowercase()
        return when {
            lower.contains("buy") || lower.contains("shop") || lower.contains("grocer") || lower.contains("order") -> "SHOPPING"
            lower.contains("work") || lower.contains("meet") || lower.contains("call") || lower.contains("email") || lower.contains("project") -> "WORK"
            lower.contains("idea") || lower.contains("design") || lower.contains("plan") || lower.contains("build") -> "IDEAS"
            lower.contains("remind") || lower.contains("todo") || lower.contains("tomorrow") || lower.contains("today") -> "TASKS"
            kind == CaptureKind.VOICE -> "VOICE"
            kind == CaptureKind.PHOTO -> "PHOTOS"
            else -> "NOTES"
        }
    }

    private fun serializeItems(list: List<CaptureItem>): String = JSONArray().apply {
        list.forEach { it ->
            put(JSONObject().apply {
                put("id", it.id)
                put("kind", it.kind.name)
                put("text", it.text)
                put("tag", it.tag)
                it.photoPath?.let { p -> put("photoPath", p) }
                put("createdAt", it.createdAt)
            })
        }
    }.toString()

    private fun parseItems(raw: String): List<CaptureItem> = runCatching {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                add(
                    CaptureItem(
                        id = id,
                        kind = runCatching { CaptureKind.valueOf(o.optString("kind")) }.getOrDefault(CaptureKind.NOTE),
                        text = o.optString("text", ""),
                        tag = o.optString("tag", "NOTES"),
                        photoPath = if (o.has("photoPath") && !o.isNull("photoPath")) o.optString("photoPath") else null,
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        fun dateBucketLabel(timestampMs: Long): String {
            val today = Calendar.getInstance()
            val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
            return when {
                today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                    today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "TODAY"
                today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                    today.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> "YESTERDAY"
                else -> SimpleDateFormat("MMM d", Locale.US).format(Date(timestampMs)).uppercase()
            }
        }
    }
}
