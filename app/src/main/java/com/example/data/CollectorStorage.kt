package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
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
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val Context.collectorDataStore by preferencesDataStore(name = "launch_collector")

enum class StickerCropShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED("Rounded"),
    DIAMOND("Diamond"),
    STAR("Star")
}

@Immutable
data class CollectorSticker(
    val id: String,
    val label: String,
    val filePath: String,
    val shape: StickerCropShape,
    val createdAt: Long
)

@Immutable
data class PlacedSticker(
    val instanceId: String,
    val stickerId: String,
    val filePath: String,
    val page: Int,
    val xFraction: Float, // 0..1 across page
    val yFraction: Float, // 0..1 across page
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f
)

class CollectorStorage(private val context: Context) {
    private object Keys {
        val STICKERS = stringPreferencesKey("stickers_json")
        val PLACED = stringPreferencesKey("placed_stickers_json")
    }

    private val stickersDir: File
        get() = File(context.filesDir, "stickers").apply { if (!exists()) mkdirs() }

    private val safeData = context.collectorDataStore.data.catch { emit(emptyPreferences()) }

    val stickersFlow: Flow<List<CollectorSticker>> = safeData.map { p ->
        parseStickers(p[Keys.STICKERS].orEmpty()).filter { File(it.filePath).exists() }
    }

    val placedFlow: Flow<List<PlacedSticker>> = safeData.map { p ->
        parsePlaced(p[Keys.PLACED].orEmpty()).filter { File(it.filePath).exists() }
    }

    suspend fun createStickerFromUri(
        uri: Uri,
        label: String,
        shape: StickerCropShape,
        cutoutBackground: Boolean,
        monochrome: Boolean
    ): CollectorSticker? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext null
            if (raw.width <= 0 || raw.height <= 0) return@withContext null
            val square = centerSquareCrop(raw, 420)
            val cutout = if (cutoutBackground) removeEdgeBackground(square) else square
            val shaped = applyShapeMask(cutout, shape, monochrome)
            val id = UUID.randomUUID().toString()
            val outFile = File(stickersDir, "sticker_$id.png")
            FileOutputStream(outFile).use { fos ->
                shaped.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            val sticker = CollectorSticker(
                id = id,
                label = label.trim().ifBlank { "Sticker" },
                filePath = outFile.absolutePath,
                shape = shape,
                createdAt = System.currentTimeMillis()
            )
            context.collectorDataStore.edit { p ->
                val list = parseStickers(p[Keys.STICKERS].orEmpty()).toMutableList()
                list.add(0, sticker)
                p[Keys.STICKERS] = serializeStickers(list)
            }
            sticker
        }.getOrNull()
    }

    suspend fun deleteSticker(stickerId: String) = withContext(Dispatchers.IO) {
        runCatching {
            context.collectorDataStore.edit { p ->
                val list = parseStickers(p[Keys.STICKERS].orEmpty())
                val removed = list.firstOrNull { it.id == stickerId }
                if (removed != null) runCatching { File(removed.filePath).delete() }
                p[Keys.STICKERS] = serializeStickers(list.filterNot { it.id == stickerId })
                val placed = parsePlaced(p[Keys.PLACED].orEmpty()).filterNot { it.stickerId == stickerId }
                p[Keys.PLACED] = serializePlaced(placed)
            }
        }
    }

    suspend fun placeStickerOnHome(sticker: CollectorSticker, page: Int) {
        val instance = PlacedSticker(
            instanceId = UUID.randomUUID().toString(),
            stickerId = sticker.id,
            filePath = sticker.filePath,
            page = page,
            xFraction = 0.5f,
            yFraction = 0.42f,
            scale = 1.0f,
            rotationDeg = 0f
        )
        runCatching {
            context.collectorDataStore.edit { p ->
                val list = parsePlaced(p[Keys.PLACED].orEmpty()).toMutableList()
                list.add(instance)
                p[Keys.PLACED] = serializePlaced(list)
            }
        }
    }

    suspend fun updatePlacedSticker(updated: PlacedSticker) {
        runCatching {
            context.collectorDataStore.edit { p ->
                val list = parsePlaced(p[Keys.PLACED].orEmpty()).map {
                    if (it.instanceId == updated.instanceId) updated else it
                }
                p[Keys.PLACED] = serializePlaced(list)
            }
        }
    }

    suspend fun removePlacedSticker(instanceId: String) {
        runCatching {
            context.collectorDataStore.edit { p ->
                val list = parsePlaced(p[Keys.PLACED].orEmpty()).filterNot { it.instanceId == instanceId }
                p[Keys.PLACED] = serializePlaced(list)
            }
        }
    }

    private fun centerSquareCrop(src: Bitmap, size: Int): Bitmap {
        val minDim = min(src.width, src.height)
        if (minDim <= 0) return src
        val x = (src.width - minDim) / 2
        val y = (src.height - minDim) / 2
        val crop = Bitmap.createBitmap(src, x, y, minDim, minDim)
        return Bitmap.createScaledBitmap(crop, size.coerceAtLeast(1), size.coerceAtLeast(1), true)
    }

    /** Offline edge-color cutout: samples the 4 corners and removes matching border background pixels. */
    private fun removeEdgeBackground(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val corners = listOf(
            pixels[0], pixels[w - 1],
            pixels[(h - 1) * w], pixels[w * h - 1]
        )
        val avgR = corners.map { Color.red(it) }.average().toInt()
        val avgG = corners.map { Color.green(it) }.average().toInt()
        val avgB = corners.map { Color.blue(it) }.average().toInt()
        val threshold = 48

        for (i in pixels.indices) {
            val c = pixels[i]
            val dr = abs(Color.red(c) - avgR)
            val dg = abs(Color.green(c) - avgG)
            val db = abs(Color.blue(c) - avgB)
            if (dr + dg + db < threshold * 2) {
                pixels[i] = Color.TRANSPARENT
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyShapeMask(src: Bitmap, shape: StickerCropShape, monochrome: Boolean): Bitmap {
        val size = src.width
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = Path()
        val f = size.toFloat()
        val pad = f * 0.04f
        val rect = RectF(pad, pad, f - pad, f - pad)

        when (shape) {
            StickerCropShape.CIRCLE -> path.addOval(rect, Path.Direction.CW)
            StickerCropShape.SQUIRCLE -> path.addRoundRect(rect, f * 0.34f, f * 0.34f, Path.Direction.CW)
            StickerCropShape.ROUNDED -> path.addRoundRect(rect, f * 0.18f, f * 0.18f, Path.Direction.CW)
            StickerCropShape.DIAMOND -> {
                path.moveTo(f / 2f, pad)
                path.lineTo(f - pad, f / 2f)
                path.lineTo(f / 2f, f - pad)
                path.lineTo(pad, f / 2f)
                path.close()
            }
            StickerCropShape.STAR -> {
                val cx = f / 2f
                val cy = f / 2f
                val outer = (f / 2f) - pad
                val inner = outer * 0.62f
                val spikes = 8
                for (i in 0 until spikes * 2) {
                    val r = if (i % 2 == 0) outer else inner
                    val angle = (i * PI / spikes) - (PI / 2.0)
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
        }

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawPath(path, maskPaint)

        val srcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            if (monochrome) {
                colorFilter = android.graphics.ColorMatrixColorFilter(
                    android.graphics.ColorMatrix().apply { setSaturation(0f) }
                )
            }
        }
        canvas.drawBitmap(src, 0f, 0f, srcPaint)

        // Subtle crisp sticker die-cut outline
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = f * 0.024f
        }
        canvas.drawPath(path, strokePaint)
        return out
    }

    private fun serializeStickers(list: List<CollectorSticker>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("label", s.label)
                put("filePath", s.filePath)
                put("shape", s.shape.name)
                put("createdAt", s.createdAt)
            })
        }
    }.toString()

    private fun parseStickers(raw: String): List<CollectorSticker> = runCatching {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val filePath = o.optString("filePath").takeIf { it.isNotBlank() } ?: continue
                add(
                    CollectorSticker(
                        id = id,
                        label = o.optString("label", "Sticker"),
                        filePath = filePath,
                        shape = runCatching { StickerCropShape.valueOf(o.optString("shape")) }
                            .getOrDefault(StickerCropShape.CIRCLE),
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun serializePlaced(list: List<PlacedSticker>): String = JSONArray().apply {
        list.forEach { s ->
            put(JSONObject().apply {
                put("instanceId", s.instanceId)
                put("stickerId", s.stickerId)
                put("filePath", s.filePath)
                put("page", s.page)
                put("x", s.xFraction.toDouble())
                put("y", s.yFraction.toDouble())
                put("scale", s.scale.toDouble())
                put("rot", s.rotationDeg.toDouble())
            })
        }
    }.toString()

    private fun parsePlaced(raw: String): List<PlacedSticker> = runCatching {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val instanceId = o.optString("instanceId").takeIf { it.isNotBlank() } ?: continue
                val stickerId = o.optString("stickerId").takeIf { it.isNotBlank() } ?: continue
                val filePath = o.optString("filePath").takeIf { it.isNotBlank() } ?: continue
                add(
                    PlacedSticker(
                        instanceId = instanceId,
                        stickerId = stickerId,
                        filePath = filePath,
                        page = o.optInt("page", 0),
                        xFraction = o.optDouble("x", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                        yFraction = o.optDouble("y", 0.42).toFloat().coerceIn(0.08f, 0.88f),
                        scale = o.optDouble("scale", 1.0).toFloat().coerceIn(0.45f, 2.2f),
                        rotationDeg = o.optDouble("rot", 0.0).toFloat()
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
