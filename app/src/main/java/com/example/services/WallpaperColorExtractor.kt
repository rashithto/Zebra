package com.example.services

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.core.graphics.drawable.toBitmap

data class WallpaperColorsResult(
    val accentHex: Long,
    val tintHex: Long,
    val isDark: Boolean
)

/** Extracts accent & tint colors from the live wallpaper (or Android 12+ system Monet colors when restricted). */
object WallpaperColorExtractor {

    fun extract(context: Context): WallpaperColorsResult? {
        // Preferred: Android 8.1+ WallpaperColors API (doesn't require storage permission!)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
            val wc = runCatching { wm?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
            if (wc != null) {
                val primary = wc.primaryColor.toArgb()
                val secondary = (wc.secondaryColor ?: wc.primaryColor).toArgb()
                val lum = luminance(primary)
                val accent = boostAccent(primary)
                val tint = boostTint(secondary)
                return WallpaperColorsResult(
                    accentHex = (accent.toLong() and 0xFFFFFFFFL),
                    tintHex = (tint.toLong() and 0xFFFFFFFFL),
                    isDark = lum < 0.45f
                )
            }
        }

        // Fallback: Android 12+ system dynamic accent resource
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sysAccent = runCatching { context.getColor(android.R.color.system_accent1_500) }.getOrNull()
            val sysTint = runCatching { context.getColor(android.R.color.system_accent1_200) }.getOrNull()
            if (sysAccent != null && sysTint != null) {
                return WallpaperColorsResult(
                    accentHex = (sysAccent.toLong() and 0xFFFFFFFFL),
                    tintHex = (sysTint.toLong() and 0xFFFFFFFFL),
                    isDark = true
                )
            }
        }

        // Last fallback: sample drawable if permitted
        return runCatching {
            val drawable = WallpaperManager.getInstance(context).drawable ?: return null
            val bmp: Bitmap = drawable.toBitmap(32, 32)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0
            for (y in 0 until 32 step 2) {
                for (x in 0 until 32 step 2) {
                    val c = bmp.getPixel(x, y)
                    rSum += Color.red(c)
                    gSum += Color.green(c)
                    bSum += Color.blue(c)
                    count++
                }
            }
            if (count == 0) return null
            val avg = Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
            val accent = boostAccent(avg)
            WallpaperColorsResult(
                accentHex = (accent.toLong() and 0xFFFFFFFFL),
                tintHex = (boostTint(avg).toLong() and 0xFFFFFFFFL),
                isDark = luminance(avg) < 0.45f
            )
        }.getOrNull()
    }

    private fun luminance(color: Int): Float {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    private fun boostAccent(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        if (hsv[1] < 0.12f) {
            return 0xFFD71921.toInt() // Keep signature red when wallpaper is pure grayscale
        }
        hsv[1] = hsv[1].coerceIn(0.45f, 0.92f)
        hsv[2] = hsv[2].coerceIn(0.62f, 0.96f)
        return Color.HSVToColor(hsv)
    }

    private fun boostTint(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = hsv[1].coerceIn(0.08f, 0.45f)
        hsv[2] = hsv[2].coerceIn(0.78f, 1.0f)
        return Color.HSVToColor(hsv)
    }
}
