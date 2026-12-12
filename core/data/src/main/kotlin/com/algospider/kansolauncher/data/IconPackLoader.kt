package com.algospider.kansolauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.core.graphics.drawable.toBitmap
import com.algospider.kansolauncher.domain.IconPackInfo
import org.xmlpull.v1.XmlPullParser
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Parses standard Android Icon Packs (`appfilter.xml`) and renders optional monochrome adaptive badges. */
internal class IconPackLoader(
    private val context: Context,
    val packageName: String
) {
    private val packageManager: PackageManager = context.packageManager
    private var packResources: Resources? = null
    private val componentDrawables = HashMap<String, String>()
    private val packageDrawables = HashMap<String, String>()
    private val backDrawables = ArrayList<String>()
    private var maskDrawableName: String? = null
    private var uponDrawableName: String? = null
    private var scaleFactor: Float = 1f

    @Volatile
    private var loaded = false

    fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val res = try {
                packageManager.getResourcesForApplication(packageName)
            } catch (_: Throwable) {
                null
            }
            packResources = res
            if (res != null) {
                parseAppFilter(res)
            }
            loaded = true
        }
    }

    fun resolveIconBitmap(
        pkg: String,
        activity: String,
        fallbackDrawable: Drawable?,
        sizePx: Int
    ): Bitmap? {
        ensureLoaded()
        val res = packResources ?: return null
        val componentKey = "ComponentInfo{$pkg/$activity}"
        val drawableName = componentDrawables[componentKey] ?: packageDrawables[pkg]
        if (drawableName != null) {
            loadDrawableFromPack(res, drawableName)?.let { packDrawable ->
                return runCatching { packDrawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888) }.getOrNull()
            }
        }
        if (fallbackDrawable == null || (backDrawables.isEmpty() && maskDrawableName == null && uponDrawableName == null)) {
            return null
        }
        return composeMaskedFallback(res, fallbackDrawable, pkg.hashCode(), sizePx)
    }

    private fun composeMaskedFallback(
        res: Resources,
        fallback: Drawable,
        seed: Int,
        sizePx: Int
    ): Bitmap? {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (backDrawables.isNotEmpty()) {
            val backName = backDrawables[abs(seed) % backDrawables.size]
            loadDrawableFromPack(res, backName)?.let { d ->
                d.setBounds(0, 0, sizePx, sizePx)
                d.draw(canvas)
            }
        }

        val scaled = (sizePx * scaleFactor.coerceIn(0.65f, 1.15f)).roundToInt().coerceAtLeast(1)
        val inset = (sizePx - scaled) / 2f
        val appBitmap = runCatching { fallback.toBitmap(scaled, scaled, Bitmap.Config.ARGB_8888) }.getOrNull()
        val maskBitmap = maskDrawableName?.let { loadDrawableFromPack(res, it) }
            ?.let { runCatching { it.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888) }.getOrNull() }

        if (appBitmap != null) {
            if (maskBitmap != null) {
                val layer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val layerCanvas = Canvas(layer)
                layerCanvas.drawBitmap(appBitmap, inset, inset, paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                layerCanvas.drawBitmap(maskBitmap, 0f, 0f, paint)
                paint.xfermode = null
                canvas.drawBitmap(layer, 0f, 0f, paint)
            } else {
                canvas.drawBitmap(appBitmap, inset, inset, paint)
            }
        }

        uponDrawableName?.let { loadDrawableFromPack(res, it) }?.let { d ->
            d.setBounds(0, 0, sizePx, sizePx)
            d.draw(canvas)
        }
        return output
    }

    private fun parseAppFilter(res: Resources) {
        val xmlResId = res.getIdentifier("appfilter", "xml", packageName)
        var parser: XmlPullParser? = null
        var streamToClose: java.io.InputStream? = null
        try {
            if (xmlResId != 0) {
                parser = res.getXml(xmlResId)
            } else {
                val stream = res.assets.open("appfilter.xml")
                streamToClose = stream
                parser = Xml.newPullParser().apply {
                    setInput(stream, "UTF-8")
                }
            }
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "scale" -> {
                            scaleFactor = parser.getAttributeValue(null, "factor")?.toFloatOrNull() ?: 1f
                        }
                        "iconback" -> collectImageAttributes(parser, backDrawables)
                        "iconmask" -> maskDrawableName = parser.getAttributeValue(null, "img1")
                        "iconupon" -> uponDrawableName = parser.getAttributeValue(null, "img1")
                        "item" -> {
                            val component = parser.getAttributeValue(null, "component")
                            val drawable = parser.getAttributeValue(null, "drawable")
                            if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                componentDrawables[component] = drawable
                                val inner = component.removePrefix("ComponentInfo{").removeSuffix("}")
                                val pkg = inner.substringBefore('/')
                                if (pkg.isNotEmpty() && pkg !in packageDrawables) {
                                    packageDrawables[pkg] = drawable
                                }
                            }
                        }
                    }
                }
                event = parser.next()
            }
        } catch (_: Throwable) {
        } finally {
            runCatching { streamToClose?.close() }
        }
    }

    private fun collectImageAttributes(parser: XmlPullParser, out: MutableList<String>) {
        for (i in 0 until parser.attributeCount) {
            if (parser.getAttributeName(i).startsWith("img")) {
                val value = parser.getAttributeValue(i)
                if (!value.isNullOrBlank()) out.add(value)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadDrawableFromPack(res: Resources, name: String): Drawable? {
        val id = res.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return runCatching { res.getDrawable(id, null) }.getOrNull()
    }

    companion object {
        private val iconPackActions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "app.lawnchair.icons.THEMED_ICON"
        )

        fun discoverInstalledIconPacks(pm: PackageManager): List<IconPackInfo> {
            val found = LinkedHashMap<String, IconPackInfo>()
            for (action in iconPackActions) {
                val resolved = try {
                    pm.queryIntentActivities(Intent(action), PackageManager.MATCH_ALL)
                } catch (_: Throwable) {
                    emptyList()
                }
                for (ri in resolved) {
                    val pkg = ri.activityInfo?.packageName ?: continue
                    if (pkg in found) continue
                    val label = ri.loadLabel(pm).toString().trim().ifEmpty { pkg }
                    found[pkg] = IconPackInfo(packageName = pkg, label = label)
                }
            }
            return found.values.sortedBy { it.label.lowercase(Locale.US) }
        }

        fun rasterizeMonochrome(context: Context, drawable: Drawable, sizePx: Int, tintArgb: Int): Bitmap =
            MonochromeIconExtractor.extractGlyphBitmap(
                resources = context.resources,
                drawable = drawable,
                targetSizePx = sizePx,
                tintArgb = tintArgb
            )
    }
}
