package com.algospider.kansolauncher.data

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Extracts clean, transparent-background monochrome glyph silhouettes for Liquid Glass icons (`Clear` & `Tinted`).
 * Uses canonical 108dp adaptive icon coordinate spaces so dp-inset vectors (such as Google Drive's 26dp inset)
 * rasterize unclipped, and isolates foreground shapes for apps lacking a native `<monochrome>` layer.
 */
internal object MonochromeIconExtractor {

    fun extractGlyphBitmap(
        resources: Resources,
        drawable: Drawable,
        targetSizePx: Int,
        tintArgb: Int
    ): Bitmap {
        val safeTarget = targetSizePx.coerceAtLeast(24)
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val adaptiveSizePx = (108f * density).roundToInt().coerceIn(safeTarget * 2, 432)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                renderMonochromeDrawable(mono, adaptiveSizePx, safeTarget, tintArgb)?.let { return it }
            }
            val fg = drawable.foreground
            if (fg != null) {
                renderForegroundSilhouette(fg, adaptiveSizePx, safeTarget, tintArgb, cropAdaptiveBleed = true)
                    ?.let { return it }
            }
        }

        renderForegroundSilhouette(drawable, adaptiveSizePx, safeTarget, tintArgb, cropAdaptiveBleed = false)
            ?.let { return it }

        return renderFallbackDesaturated(drawable, safeTarget, tintArgb)
    }

    private fun renderMonochromeDrawable(
        mono: Drawable,
        adaptiveSizePx: Int,
        targetSizePx: Int,
        tintArgb: Int
    ): Bitmap? {
        val raw = Bitmap.createBitmap(adaptiveSizePx, adaptiveSizePx, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(raw)
            val clone = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
            clone.clearColorFilter()
            clone.setBounds(0, 0, adaptiveSizePx, adaptiveSizePx)
            clone.draw(canvas)

            val bbox = findAlphaBoundingBox(raw, alphaThreshold = 20) ?: return null
            val minDimension = (adaptiveSizePx * 0.24f).roundToInt()
            stampNormalizedGlyph(
                source = raw,
                bbox = bbox,
                minSquareSide = minDimension,
                targetSizePx = targetSizePx,
                targetFillFraction = 0.62f,
                tintArgb = tintArgb
            )
        } finally {
            raw.recycle()
        }
    }

    private fun renderForegroundSilhouette(
        drawable: Drawable,
        adaptiveSizePx: Int,
        targetSizePx: Int,
        tintArgb: Int,
        cropAdaptiveBleed: Boolean
    ): Bitmap? {
        val workSize = if (cropAdaptiveBleed) adaptiveSizePx else adaptiveSizePx.coerceAtMost(256)
        val raw = Bitmap.createBitmap(workSize, workSize, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(raw)
            val clone = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
            clone.setBounds(0, 0, workSize, workSize)
            clone.draw(canvas)

            val inset = if (cropAdaptiveBleed) (workSize * 0.167f).roundToInt() else 0
            val cropW = (workSize - inset * 2).coerceAtLeast(16)
            val cropped = Bitmap.createBitmap(raw, inset, inset, cropW, cropW)
            try {
                val mask = isolateForegroundMask(cropped) ?: return null
                try {
                    val bbox = findAlphaBoundingBox(mask, alphaThreshold = 28) ?: return null
                    val minSquare = (cropW * 0.30f).roundToInt()
                    stampNormalizedGlyph(
                        source = mask,
                        bbox = bbox,
                        minSquareSide = minSquare,
                        targetSizePx = targetSizePx,
                        targetFillFraction = 0.62f,
                        tintArgb = tintArgb
                    )
                } finally {
                    mask.recycle()
                }
            } finally {
                cropped.recycle()
            }
        } catch (_: Throwable) {
            null
        } finally {
            raw.recycle()
        }
    }

    private fun isolateForegroundMask(src: Bitmap): Bitmap? {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val ring = max(2, (minOf(w, h) * 0.05f).roundToInt())
        var borderTotal = 0
        var borderOpaque = 0
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var opaqueTotal = 0

        for (y in 0 until h) {
            for (x in 0 until w) {
                val px = pixels[y * w + x]
                val a = Color.alpha(px)
                if (a >= 32) opaqueTotal++
                if (x < ring || x >= w - ring || y < ring || y >= h - ring) {
                    borderTotal++
                    if (a >= 190) {
                        borderOpaque++
                        rSum += Color.red(px)
                        gSum += Color.green(px)
                        bSum += Color.blue(px)
                    }
                }
            }
        }
        if (opaqueTotal < (w * h) / 60) return null

        val outPixels = IntArray(w * h)
        val hasOpaqueBackground = borderTotal > 0 && (borderOpaque.toFloat() / borderTotal) >= 0.42f
        if (hasOpaqueBackground && borderOpaque > 0) {
            val bgR = (rSum / borderOpaque).toInt()
            val bgG = (gSum / borderOpaque).toInt()
            val bgB = (bSum / borderOpaque).toInt()
            val bgLum = relativeLuminance(bgR, bgG, bgB)
            var extracted = 0

            for (i in pixels.indices) {
                val px = pixels[i]
                val a = Color.alpha(px)
                if (a < 24) continue
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val dr = abs(r - bgR) / 255f
                val dg = abs(g - bgG) / 255f
                val db = abs(b - bgB) / 255f
                val lumDiff = abs(relativeLuminance(r, g, b) - bgLum)
                val dist = maxOf(dr, dg, db) * 0.68f + lumDiff * 0.32f
                val mappedAlpha = (((dist - 0.13f) / 0.16f).coerceIn(0f, 1f) * a).roundToInt()
                if (mappedAlpha >= 28) extracted++
                outPixels[i] = Color.argb(mappedAlpha, 255, 255, 255)
            }
            if (extracted < (w * h) / 50) return null
        } else {
            // Transparent-perimeter foreground (e.g. Snapchat, Play Store): trim subtle translucent halo
            for (i in pixels.indices) {
                val px = pixels[i]
                val a = Color.alpha(px)
                val normalized = when {
                    a >= 96 -> a
                    a >= 48 -> ((a - 48) * 96 / 48).coerceIn(0, 96)
                    else -> 0
                }
                outPixels[i] = Color.argb(normalized, 255, 255, 255)
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, w, 0, 0, w, h)
        }
    }

    private fun findAlphaBoundingBox(bitmap: Bitmap, alphaThreshold: Int): Rect? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        var count = 0
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                if (Color.alpha(pixels[rowOffset + x]) >= alphaThreshold) {
                    count++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (count < 12 || maxX < minX || maxY < minY) return null
        return Rect(minX, minY, maxX + 1, maxY + 1)
    }

    private fun stampNormalizedGlyph(
        source: Bitmap,
        bbox: Rect,
        minSquareSide: Int,
        targetSizePx: Int,
        targetFillFraction: Float,
        tintArgb: Int
    ): Bitmap {
        val bw = bbox.width().coerceAtLeast(1)
        val bh = bbox.height().coerceAtLeast(1)
        val side = maxOf(bw, bh, minSquareSide).toFloat()
        val destSpan = targetSizePx * targetFillFraction
        val scale = destSpan / side
        val drawW = bw * scale
        val drawH = bh * scale
        val left = (targetSizePx - drawW) / 2f
        val top = (targetSizePx - drawH) / 2f

        val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(source, bbox, RectF(left, top, left + drawW, top + drawH), paint)
        return out
    }

    private fun renderFallbackDesaturated(drawable: Drawable, sizePx: Int, tintArgb: Int): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val inset = (sizePx * 0.16f).roundToInt()
        val iconSize = (sizePx - inset * 2).coerceAtLeast(1)
        val raw = runCatching { drawable.toBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888) }.getOrNull()
            ?: return out
        val matrix = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
            alpha = 230
        }
        canvas.drawBitmap(raw, inset.toFloat(), inset.toFloat(), paint)
        canvas.drawColor(tintArgb and 0x26FFFFFF, PorterDuff.Mode.SRC_ATOP)
        return out
    }

    private fun relativeLuminance(r: Int, g: Int, b: Int): Float =
        (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
}
