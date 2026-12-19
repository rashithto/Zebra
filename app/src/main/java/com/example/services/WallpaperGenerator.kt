package com.example.services

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import com.example.data.WallpaperPalette
import com.example.data.WallpaperStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object WallpaperGenerator {

    fun generate(
        style: WallpaperStyle,
        palette: WallpaperPalette,
        width: Int = 540,
        height: Int = 1200,
        dotSpacing: Int = 26,
        accentDensity: Float = 0.5f,
        sourcePhoto: Bitmap? = null
    ): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
        }

        canvas.drawColor(palette.bgHex)

        when (style) {
            WallpaperStyle.DOT_GRID -> {
                val step = dotSpacing.coerceIn(16, 48).toFloat()
                paint.color = palette.fgHex
                paint.alpha = 48
                var y = step / 2f
                while (y < height) {
                    var x = step / 2f
                    while (x < width) {
                        val isAccent = ((x.toInt() * 7 + y.toInt() * 13) % 97) == 0 && accentDensity > 0.25f
                        paint.color = if (isAccent) palette.accentHex else palette.fgHex
                        paint.alpha = if (isAccent) 230 else 44
                        canvas.drawCircle(x, y, if (isAccent) 4.5f else 2.1f, paint)
                        x += step
                    }
                    y += step
                }
            }

            WallpaperStyle.DOT_CLOCK -> {
                val step = 18f
                paint.color = palette.fgHex
                paint.alpha = 26
                var y = step / 2f
                while (y < height) {
                    var x = step / 2f
                    while (x < width) {
                        canvas.drawCircle(x, y, 1.5f, paint)
                        x += step
                    }
                    y += step
                }
                // Crisp centered analog-dot dial
                val cx = width / 2f
                val cy = height * 0.42f
                val radius = min(width, height) * 0.34f
                for (i in 0 until 60) {
                    val angle = Math.toRadians((i * 6 - 90).toDouble())
                    val isHour = i % 5 == 0
                    val px = cx + (radius * kotlin.math.cos(angle)).toFloat()
                    val py = cy + (radius * sin(angle)).toFloat()
                    paint.color = if (i == 0) palette.accentHex else palette.fgHex
                    paint.alpha = if (isHour) 240 else 80
                    canvas.drawCircle(px, py, if (isHour) 6f else 2.4f, paint)
                }
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                paint.color = palette.fgHex
                paint.alpha = 230
                paint.textSize = width * 0.14f
                paint.textAlign = Paint.Align.CENTER
                paint.letterSpacing = 0.08f
                canvas.drawText(timeStr, cx, cy + paint.textSize * 0.35f, paint)
            }

            WallpaperStyle.HALFTONE -> {
                val step = dotSpacing.coerceIn(14, 38).toFloat()
                val cx = width / 2f
                val cy = height * 0.48f
                val maxDist = hypot(width.toDouble(), height.toDouble()).toFloat() * 0.65f
                var y = step / 2f
                while (y < height) {
                    var x = step / 2f
                    while (x < width) {
                        val d = hypot((x - cx).toDouble(), (y - cy).toDouble()).toFloat() / maxDist
                        val wave = (sin((x + y) * 0.015f) + 1f) * 0.18f
                        val intensity = (1f - d + wave).coerceIn(0f, 1f) * (0.6f + accentDensity * 0.6f)
                        val r = (step * 0.44f * intensity).coerceIn(0.8f, step * 0.46f)
                        paint.color = if (d in 0.28f..0.33f && accentDensity > 0.35f) {
                            palette.accentHex
                        } else {
                            palette.fgHex
                        }
                        paint.alpha = (intensity * 255).toInt().coerceIn(24, 240)
                        canvas.drawCircle(x, y, r, paint)
                        x += step
                    }
                    y += step
                }
            }

            WallpaperStyle.PHOTO_HALFTONE -> {
                val photo = sourcePhoto
                if (photo == null) {
                    return generate(WallpaperStyle.HALFTONE, palette, width, height, dotSpacing, accentDensity, null)
                }
                val scaled = Bitmap.createScaledBitmap(photo, width, height, true)
                val step = dotSpacing.coerceIn(10, 32)
                val pixels = IntArray(width * height)
                scaled.getPixels(pixels, 0, width, 0, 0, width, height)
                val brightBg = Color.luminance(palette.bgHex) > 0.5f
                paint.color = palette.fgHex
                paint.alpha = 245

                for (y in step / 2 until height step step) {
                    for (x in step / 2 until width step step) {
                        val c = pixels[y * width + x]
                        val lum = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
                        val weight = if (brightBg) (1f - lum) else lum
                        val adjusted = (weight * (0.7f + accentDensity * 0.8f)).coerceIn(0f, 1f)
                        val r = step * 0.48f * adjusted
                        if (r >= 0.9f) {
                            canvas.drawCircle(x.toFloat(), y.toFloat(), r, paint)
                        }
                    }
                }
                if (scaled !== photo) scaled.recycle()
            }
        }
        return out
    }

    suspend fun decodePhotoFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sample = max(1, max(bounds.outWidth, bounds.outHeight) / 1080)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    suspend fun applyWallpaper(context: Context, bitmap: Bitmap): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            WallpaperManager.getInstance(context).setBitmap(bitmap)
            true
        }.getOrDefault(false)
    }
}
