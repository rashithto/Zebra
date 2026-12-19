package com.example.services

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable
import org.xmlpull.v1.XmlPullParser

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String
)

/** Discovers installed third-party icon packs (ADW / Nova / Go / Lawnchair conventions) and maps app icons via appfilter.xml. */
object IconPackHelper {
    private val THEME_INTENTS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
        "ch.deletescape.lawnchair.ICONPACK"
    )

    fun discoverIconPacks(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        val found = mutableMapOf<String, IconPackInfo>()
        THEME_INTENTS.forEach { action ->
            runCatching {
                val resolves = pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
                resolves.forEach { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@forEach
                    if (pkg != context.packageName && pkg !in found) {
                        val label = ri.loadLabel(pm).toString()
                        found[pkg] = IconPackInfo(pkg, label)
                    }
                }
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    fun loadIconMap(context: Context, packPackage: String): Map<String, String> {
        val res = runCatching { context.packageManager.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return emptyMap()
        val map = mutableMapOf<String, String>()
        runCatching {
            val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
            if (xmlId != 0) {
                res.getXml(xmlId).use { parser ->
                    parseAppFilter(parser, map)
                }
            } else {
                res.assets.open("appfilter.xml").use { stream ->
                    val parser = android.util.Xml.newPullParser().apply { setInput(stream, "UTF-8") }
                    parseAppFilter(parser, map)
                }
            }
        }
        return map
    }

    private fun parseAppFilter(parser: XmlPullParser, map: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    // ComponentInfo{pkg/activity} -> pkg
                    val pkg = component.removePrefix("ComponentInfo{").substringBefore("/").trim()
                    if (pkg.isNotEmpty()) {
                        map[component] = drawable
                        map.putIfAbsent(pkg, drawable)
                    }
                }
            }
            event = parser.next()
        }
    }

    fun loadPackIconBitmap(
        context: Context,
        packPackage: String,
        iconMap: Map<String, String>,
        appPackage: String,
        appActivity: String,
        sizePx: Int = 192
    ): Bitmap? {
        val res = runCatching { context.packageManager.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return null
        val componentKey = "ComponentInfo{$appPackage/$appActivity}"
        val drawableName = iconMap[componentKey] ?: iconMap[appPackage] ?: return null
        val resId = res.getIdentifier(drawableName, "drawable", packPackage)
        if (resId == 0) return null
        val drawable: Drawable = runCatching { res.getDrawable(resId, null) }.getOrNull() ?: return null
        return runCatching {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }
}
