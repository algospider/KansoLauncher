package com.algospider.kansolauncher.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

internal object SpotlightExtras {

    private val radixRegex = Regex(
        """^\s*(0x[0-9a-fA-F]+|0b[01]+|[0-9]+)\s+(?:to|in)\s+(hex|dec|decimal|bin|binary|oct|octal)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val percentOfTotalRegex = Regex(
        """^\s*([+-]?(?:\d+(?:\.\d+)?|\.\d+))\s+(?:as\s*%\s*of|of)\s+([+-]?(?:\d+(?:\.\d+)?|\.\d+))(?:\s+as\s*%)?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val timezoneRegex = Regex(
        """^\s*(?:now|time)\s+in\s+([a-zA-Z0-9_+\- ]+)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val hexColorRegex = Regex("""^\s*#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})\s*$""")
    private val rgbColorRegex = Regex(
        """^\s*rgb\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})\s*\)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val epochDigitsRegex = Regex("""^\s*(\d{10}|\d{13})\s*$""")
    private val dateOffsetRegex = Regex(
        """^\s*(?:now|today)\s*([+-])\s*(\d+)\s*(h|hr|hrs|hour|hours|d|day|days|w|wk|wks|week|weeks)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm · EEE, MMM d (z)", Locale.US)
    private val fullDateTimeFmt = DateTimeFormatter.ofPattern("EEE, MMM d yyyy · HH:mm:ss z", Locale.US)

    private val zoneAliases = mapOf(
        "utc" to "UTC",
        "gmt" to "GMT",
        "ist" to "Asia/Kolkata",
        "india" to "Asia/Kolkata",
        "kolkata" to "Asia/Kolkata",
        "delhi" to "Asia/Kolkata",
        "mumbai" to "Asia/Kolkata",
        "tokyo" to "Asia/Tokyo",
        "jst" to "Asia/Tokyo",
        "japan" to "Asia/Tokyo",
        "london" to "Europe/London",
        "uk" to "Europe/London",
        "bst" to "Europe/London",
        "berlin" to "Europe/Berlin",
        "paris" to "Europe/Paris",
        "cet" to "Europe/Berlin",
        "dubai" to "Asia/Dubai",
        "uae" to "Asia/Dubai",
        "singapore" to "Asia/Singapore",
        "sgt" to "Asia/Singapore",
        "ny" to "America/New_York",
        "nyc" to "America/New_York",
        "est" to "America/New_York",
        "edt" to "America/New_York",
        "sf" to "America/Los_Angeles",
        "la" to "America/Los_Angeles",
        "pst" to "America/Los_Angeles",
        "pdt" to "America/Los_Angeles",
        "sydney" to "Australia/Sydney",
        "aest" to "Australia/Sydney"
    )

    fun evaluateExtras(trimmed: String, nowEpochMs: Long = System.currentTimeMillis()): SpotlightEvalResult? {
        evaluateColor(trimmed)?.let { return it }
        evaluateRadix(trimmed)?.let { return it }
        evaluatePercentRatio(trimmed)?.let { return it }
        evaluateDateOffset(trimmed, nowEpochMs)?.let { return it }
        evaluateEpoch(trimmed, nowEpochMs)?.let { return it }
        evaluateTimezone(trimmed, nowEpochMs)?.let { return it }
        return null
    }

    private fun evaluateColor(trimmed: String): SpotlightEvalResult? {
        val (r, g, b, a) = hexColorRegex.matchEntire(trimmed)?.let { m ->
            val raw = m.groupValues[1]
            val parsed = raw.toLongOrNull(16) ?: return null
            if (raw.length == 8) {
                val alpha = ((parsed shr 24) and 0xFF).toInt()
                val red = ((parsed shr 16) and 0xFF).toInt()
                val green = ((parsed shr 8) and 0xFF).toInt()
                val blue = (parsed and 0xFF).toInt()
                intArrayOf(red, green, blue, alpha)
            } else {
                val red = ((parsed shr 16) and 0xFF).toInt()
                val green = ((parsed shr 8) and 0xFF).toInt()
                val blue = (parsed and 0xFF).toInt()
                intArrayOf(red, green, blue, 255)
            }
        } ?: rgbColorRegex.matchEntire(trimmed)?.let { m ->
            val red = m.groupValues[1].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val green = m.groupValues[2].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val blue = m.groupValues[3].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            intArrayOf(red, green, blue, 255)
        } ?: return null

        val hex = if (a == 255) {
            "#%02X%02X%02X".format(Locale.US, r, g, b)
        } else {
            "#%02X%02X%02X%02X".format(Locale.US, a, r, g, b)
        }
        val (h, s, l) = rgbToHsl(r, g, b)
        val argb = ((a.toLong() and 0xFFL) shl 24) or
            ((r.toLong() and 0xFFL) shl 16) or
            ((g.toLong() and 0xFFL) shl 8) or
            (b.toLong() and 0xFFL)
        return SpotlightEvalResult(
            displayValue = "$hex · rgb($r, $g, $b)",
            expressionLabel = "Color · hsl($h°, $s%, $l%)",
            copyValue = hex,
            swatchArgb = argb
        )
    }

    private fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val d = max - min
        val l = (max + min) / 2f
        val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
        val h = when {
            d == 0f -> 0f
            max == rf -> 60f * (((gf - bf) / d) % 6f)
            max == gf -> 60f * (((bf - rf) / d) + 2f)
            else -> 60f * (((rf - gf) / d) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        return Triple(h.roundToInt(), (s * 100f).roundToInt(), (l * 100f).roundToInt())
    }

    private fun evaluateEpoch(trimmed: String, nowEpochMs: Long): SpotlightEvalResult? {
        if (trimmed.equals("epoch", ignoreCase = true) ||
            trimmed.equals("epoch now", ignoreCase = true) ||
            trimmed.equals("unix now", ignoreCase = true)
        ) {
            val sec = nowEpochMs / 1000L
            return SpotlightEvalResult(
                displayValue = sec.toString(),
                expressionLabel = "Current Unix epoch (seconds)",
                copyValue = sec.toString()
            )
        }
        val m = epochDigitsRegex.matchEntire(trimmed) ?: return null
        val raw = m.groupValues[1]
        val value = raw.toLongOrNull() ?: return null
        val epochMs = if (raw.length == 13) value else value * 1000L
        val formatted = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(fullDateTimeFmt)
        return SpotlightEvalResult(
            displayValue = formatted,
            expressionLabel = if (raw.length == 13) "Unix ms timestamp" else "Unix seconds timestamp",
            copyValue = formatted
        )
    }

    private fun evaluateDateOffset(trimmed: String, nowEpochMs: Long): SpotlightEvalResult? {
        val m = dateOffsetRegex.matchEntire(trimmed) ?: return null
        val sign = if (m.groupValues[1] == "-") -1L else 1L
        val amount = m.groupValues[2].toLongOrNull()?.coerceAtMost(36500L) ?: return null
        val unitToken = m.groupValues[3].lowercase(Locale.US)
        val zoned = Instant.ofEpochMilli(nowEpochMs).atZone(ZoneId.systemDefault())
        val shifted = when {
            unitToken.startsWith("h") -> zoned.plus(sign * amount, ChronoUnit.HOURS)
            unitToken.startsWith("w") -> zoned.plus(sign * amount, ChronoUnit.WEEKS)
            else -> zoned.plus(sign * amount, ChronoUnit.DAYS)
        }
        val formatted = shifted.format(fullDateTimeFmt)
        return SpotlightEvalResult(
            displayValue = formatted,
            expressionLabel = "Date offset (${m.groupValues[1]}$amount$unitToken)",
            copyValue = formatted
        )
    }

    private fun evaluateRadix(trimmed: String): SpotlightEvalResult? {
        val m = radixRegex.matchEntire(trimmed) ?: return null
        val rawNum = m.groupValues[1].lowercase(Locale.US)
        val target = m.groupValues[2].lowercase(Locale.US)
        val parsed = when {
            rawNum.startsWith("0x") -> rawNum.drop(2).toLongOrNull(16)
            rawNum.startsWith("0b") -> rawNum.drop(2).toLongOrNull(2)
            else -> rawNum.toLongOrNull(10)
        } ?: return null

        val (formatted, targetLabel) = when (target) {
            "hex" -> "0x" + parsed.toString(16).uppercase(Locale.US) to "hex"
            "bin", "binary" -> "0b" + parsed.toString(2) to "bin"
            "oct", "octal" -> "0o" + parsed.toString(8) to "oct"
            "dec", "decimal" -> parsed.toString(10) to "dec"
            else -> return null
        }
        return SpotlightEvalResult(
            displayValue = formatted,
            expressionLabel = "${m.groupValues[1]} → $targetLabel",
            copyValue = formatted
        )
    }

    private fun evaluatePercentRatio(trimmed: String): SpotlightEvalResult? {
        // Require explicit '%' keyword so bare "15 of 200" doesn't collide unless written with '%'
        if (!trimmed.contains('%')) return null
        val m = percentOfTotalRegex.matchEntire(trimmed) ?: return null
        val part = m.groupValues[1].toDoubleOrNull() ?: return null
        val whole = m.groupValues[2].toDoubleOrNull() ?: return null
        if (whole == 0.0) return null
        val pct = (part / whole) * 100.0
        val clean = if (kotlin.math.abs(pct - kotlin.math.round(pct)) < 1e-9) {
            kotlin.math.round(pct).toLong().toString()
        } else {
            "%.4f".format(Locale.US, pct).trimEnd('0').trimEnd('.')
        }
        return SpotlightEvalResult(
            displayValue = "$clean%",
            expressionLabel = "${m.groupValues[1]} of ${m.groupValues[2]}",
            copyValue = "$clean%"
        )
    }

    private fun evaluateTimezone(trimmed: String, nowEpochMs: Long): SpotlightEvalResult? {
        val m = timezoneRegex.matchEntire(trimmed) ?: return null
        val key = m.groupValues[1].trim().lowercase(Locale.US)
        val zoneIdStr = zoneAliases[key] ?: runCatching {
            ZoneId.getAvailableZoneIds().firstOrNull { id ->
                id.equals(key, ignoreCase = true) || id.endsWith("/$key", ignoreCase = true)
            }
        }.getOrNull() ?: return null
        val zone = runCatching { ZoneId.of(zoneIdStr) }.getOrNull() ?: return null
        val zoned = Instant.ofEpochMilli(nowEpochMs).atZone(zone)
        val formatted = zoned.format(timeFmt)
        return SpotlightEvalResult(
            displayValue = formatted,
            expressionLabel = zone.id.substringAfterLast('/'),
            copyValue = formatted
        )
    }
}
