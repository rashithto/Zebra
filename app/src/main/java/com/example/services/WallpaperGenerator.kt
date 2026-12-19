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
            WallpaperStyle.PASTEL_GRAIN -> {
                val baseTop = if (Color.luminance(palette.bgHex) > 0.5f) Color.rgb(232, 237, 230) else Color.rgb(34, 42, 38)
                val baseMid = if (Color.luminance(palette.bgHex) > 0.5f) Color.rgb(241, 241, 236) else Color.rgb(26, 26, 26)
                val baseBot = if (Color.luminance(palette.bgHex) > 0.5f) Color.rgb(218, 226, 212) else Color.rgb(20, 24, 22)
                val grad = android.graphics.LinearGradient(
                    0f, 0f, width.toFloat() * 0.6f, height.toFloat(),
                    intArrayOf(baseTop, baseMid, baseBot),
                    floatArrayOf(0f, 0.48f, 1f),
                    android.graphics.Shader.TileMode.CLAMP
                )
                paint.shader = grad
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = null
                // Soft pastel glow orb using accent hue subtly
                val orbColor = Color.argb(
                    if (Color.luminance(palette.bgHex) > 0.5f) 56 else 44,
                    Color.red(palette.accentHex),
                    Color.green(palette.accentHex),
                    Color.blue(palette.accentHex)
                )
                paint.shader = android.graphics.RadialGradient(
                    width * 0.68f, height * 0.28f, width * 0.9f,
                    orbColor, Color.TRANSPARENT,
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = null
                // Tactile film grain dots
                val rng = java.util.Random(42L)
                val grainCount = (width * height * (0.04f + accentDensity * 0.05f)).toInt().coerceAtMost(42000)
                paint.color = if (Color.luminance(palette.bgHex) > 0.5f) Color.BLACK else Color.WHITE
                for (i in 0 until grainCount) {
                    paint.alpha = 8 + rng.nextInt(18)
                    val gx = rng.nextInt(width).toFloat()
                    val gy = rng.nextInt(height).toFloat()
                    canvas.drawPoint(gx, gy, paint)
                }
            }

            WallpaperStyle.GLOSSY_SWIRL -> {
                val isLight = Color.luminance(palette.bgHex) > 0.5f
                paint.shader = android.graphics.LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    if (isLight) Color.rgb(236, 236, 230) else Color.rgb(22, 22, 24),
                    if (isLight) Color.rgb(214, 218, 210) else Color.rgb(34, 34, 36),
                    android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = null
                // Layered translucent swirl arcs
                val layers = 4
                for (i in 0 until layers) {
                    val cx = width * (0.25f + i * 0.2f)
                    val cy = height * (0.22f + i * 0.16f)
                    val r = width * (0.72f - i * 0.09f)
                    paint.shader = android.graphics.RadialGradient(
                        cx, cy, r,
                        Color.argb(
                            if (isLight) 70 else 58,
                            if (i % 2 == 0) Color.red(palette.accentHex) else if (isLight) 255 else 180,
                            if (i % 2 == 0) Color.green(palette.accentHex) else if (isLight) 255 else 185,
                            if (i % 2 == 0) Color.blue(palette.accentHex) else if (isLight) 250 else 190
                        ),
                        Color.TRANSPARENT,
                        android.graphics.Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(cx, cy, r, paint)
                }
                paint.shader = null
                val rng = java.util.Random(7L)
                paint.color = if (isLight) Color.BLACK else Color.WHITE
                for (i in 0 until 24000) {
                    paint.alpha = 6 + rng.nextInt(14)
                    canvas.drawPoint(rng.nextInt(width).toFloat(), rng.nextInt(height).toFloat(), paint)
                }
            }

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
                if (photo == null || photo.width <= 0 || photo.height <= 0) {
                    return generate(WallpaperStyle.HALFTONE, palette, width, height, dotSpacing, accentDensity, null)
                }
                val scaled = Bitmap.createScaledBitmap(photo, width.coerceAtLeast(1), height.coerceAtLeast(1), true)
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
