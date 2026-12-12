package com.algospider.kansolauncher.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

object SpotlightEvaluator {

    private val percentOfRegex = Regex("""^\s*([+-]?(?:\d+(?:\.\d+)?|\.\d+))\s*%\s+of\s+(.+?)\s*$""", RegexOption.IGNORE_CASE)
    private val unitConversionRegex = Regex("""^\s*([+-]?(?:\d+(?:\.\d+)?|\.\d+))\s*([a-zA-Z0-9/]+)\s+(?:to|in)\s+([a-zA-Z0-9/]+)\s*$""", RegexOption.IGNORE_CASE)

    fun evaluate(rawQuery: String, nowEpochMs: Long = System.currentTimeMillis()): SpotlightEvalResult? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return null
        SpotlightExtras.evaluateExtras(trimmed, nowEpochMs)?.let { return it }
        evaluateUnitConversion(trimmed)?.let { return it }
        val math = evaluateMath(trimmed) ?: return null
        return SpotlightEvalResult(
            displayValue = math,
            expressionLabel = trimmed,
            copyValue = math
        )
    }

    fun evaluateMath(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        percentOfRegex.matchEntire(trimmed)?.let { match ->
            val pct = match.groupValues[1].toDoubleOrNull() ?: return null
            val targetExpr = normalizeOperators(match.groupValues[2].trim())
            if (targetExpr.isEmpty() || !targetExpr.all { it.isDigit() || it in "+-*/%^(). " }) return null
            val targetVal = runCatching { MathParser(targetExpr).parse() }.getOrNull() ?: return null
            return formatNumber((pct / 100.0) * targetVal)
        }

        val expr = normalizeOperators(trimmed)
        if (expr.length < 3 || !expr.any { it in "+-*/%^" }) return null
        if (!expr.all { it.isDigit() || it in "+-*/%^(). " }) return null
        // Avoid treating a bare signed number like "-123" or "+456" as a math expression.
        if (expr.matches(Regex("""^[+-]\s*(?:\d+(?:\.\d+)?|\.\d+)$"""))) return null

        return try {
            val result = MathParser(expr).parse()
            formatNumber(result)
        } catch (_: Throwable) {
            null
        }
    }

    fun evaluateUnitConversion(raw: String): SpotlightEvalResult? {
        val match = unitConversionRegex.matchEntire(raw.trim()) ?: return null
        val inputValue = match.groupValues[1].toDoubleOrNull() ?: return null
        val fromUnit = canonicalUnit(match.groupValues[2]) ?: return null
        val toUnit = canonicalUnit(match.groupValues[3]) ?: return null
        if (fromUnit.category != toUnit.category) return null

        val converted = when (fromUnit.category) {
            UnitCategory.TEMPERATURE -> convertTemperature(inputValue, fromUnit.canonicalKey, toUnit.canonicalKey)
            else -> inputValue * fromUnit.toBaseFactor / toUnit.toBaseFactor
        }
        val formattedResult = formatNumber(converted) ?: return null
        val formattedInput = formatNumber(inputValue) ?: match.groupValues[1]

        return SpotlightEvalResult(
            displayValue = "$formattedResult ${toUnit.displaySymbol}",
            expressionLabel = "$formattedInput ${fromUnit.displaySymbol} → ${toUnit.displaySymbol}",
            copyValue = formattedResult
        )
    }

    private fun normalizeOperators(raw: String): String = raw
        .replace('×', '*')
        .replace('÷', '/')
        .replace('\u2212', '-')

    private fun formatNumber(value: Double): String? {
        if (value.isNaN() || value.isInfinite() || abs(value) >= 1e15) return null
        val clean = if (abs(value) < 1e-12) 0.0 else value
        val rounded = round(clean)
        if (abs(clean - rounded) < 1e-11 && abs(rounded) < 1e15) {
            return rounded.toLong().toString()
        }
        val formatted = if (abs(clean) < 1e-4) {
            "%.8f".format(Locale.US, clean)
        } else {
            "%.6f".format(Locale.US, clean)
        }
        val trimmed = formatted.trimEnd('0').trimEnd('.')
        return if (trimmed == "-0" || trimmed.isEmpty()) "0" else trimmed
    }

    private enum class UnitCategory { LENGTH, MASS, TEMPERATURE, DATA, TIME, SPEED, AREA, VOLUME, PRESSURE }

    private data class UnitDef(
        val canonicalKey: String,
        val displaySymbol: String,
        val category: UnitCategory,
        val toBaseFactor: Double = 1.0
    )

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        if (from == to) return value
        val celsius = when (from) {
            "c" -> value
            "f" -> (value - 32.0) * 5.0 / 9.0
            "k" -> value - 273.15
            else -> return Double.NaN
        }
        return when (to) {
            "c" -> celsius
            "f" -> celsius * 9.0 / 5.0 + 32.0
            "k" -> celsius + 273.15
            else -> Double.NaN
        }
    }

    private fun canonicalUnit(token: String): UnitDef? = when (token.lowercase(Locale.US)) {
        // Length (base: meter)
        "km", "kilometer", "kilometers", "kilometre", "kilometres" -> UnitDef("km", "km", UnitCategory.LENGTH, 1000.0)
        "m", "meter", "meters", "metre", "metres" -> UnitDef("m", "m", UnitCategory.LENGTH, 1.0)
        "cm", "centimeter", "centimeters", "centimetre", "centimetres" -> UnitDef("cm", "cm", UnitCategory.LENGTH, 0.01)
        "mm", "millimeter", "millimeters", "millimetre", "millimetres" -> UnitDef("mm", "mm", UnitCategory.LENGTH, 0.001)
        "mi", "mile", "miles" -> UnitDef("mi", "mi", UnitCategory.LENGTH, 1609.344)
        "yd", "yard", "yards" -> UnitDef("yd", "yd", UnitCategory.LENGTH, 0.9144)
        "ft", "foot", "feet" -> UnitDef("ft", "ft", UnitCategory.LENGTH, 0.3048)
        "in", "inch", "inches" -> UnitDef("in", "in", UnitCategory.LENGTH, 0.0254)

        // Mass (base: gram)
        "kg", "kilogram", "kilograms" -> UnitDef("kg", "kg", UnitCategory.MASS, 1000.0)
        "g", "gram", "grams" -> UnitDef("g", "g", UnitCategory.MASS, 1.0)
        "lb", "lbs", "pound", "pounds" -> UnitDef("lb", "lb", UnitCategory.MASS, 453.59237)
        "oz", "ounce", "ounces" -> UnitDef("oz", "oz", UnitCategory.MASS, 28.349523125)

        // Temperature
        "c", "celsius", "degc" -> UnitDef("c", "°C", UnitCategory.TEMPERATURE)
        "f", "fahrenheit", "degf" -> UnitDef("f", "°F", UnitCategory.TEMPERATURE)
        "k", "kelvin" -> UnitDef("k", "K", UnitCategory.TEMPERATURE)

        // Data (base: byte)
        "tb", "terabyte", "terabytes" -> UnitDef("tb", "TB", UnitCategory.DATA, 1_000_000_000_000.0)
        "gb", "gigabyte", "gigabytes" -> UnitDef("gb", "GB", UnitCategory.DATA, 1_000_000_000.0)
        "mb", "megabyte", "megabytes" -> UnitDef("mb", "MB", UnitCategory.DATA, 1_000_000.0)
        "kb", "kilobyte", "kilobytes" -> UnitDef("kb", "KB", UnitCategory.DATA, 1_000.0)
        "gib", "gibibyte", "gibibytes" -> UnitDef("gib", "GiB", UnitCategory.DATA, 1_073_741_824.0)
        "mib", "mebibyte", "mebibytes" -> UnitDef("mib", "MiB", UnitCategory.DATA, 1_048_576.0)

        // Time (base: second)
        "hr", "hrs", "hour", "hours", "h" -> UnitDef("hr", "hr", UnitCategory.TIME, 3600.0)
        "min", "mins", "minute", "minutes" -> UnitDef("min", "min", UnitCategory.TIME, 60.0)
        "s", "sec", "secs", "second", "seconds" -> UnitDef("s", "s", UnitCategory.TIME, 1.0)
        "day", "days", "d" -> UnitDef("day", "days", UnitCategory.TIME, 86_400.0)

        // Speed (base: m/s)
        "mps", "m/s" -> UnitDef("mps", "m/s", UnitCategory.SPEED, 1.0)
        "kmh", "kph", "km/h" -> UnitDef("kmh", "km/h", UnitCategory.SPEED, 1000.0 / 3600.0)
        "mph" -> UnitDef("mph", "mph", UnitCategory.SPEED, 1609.344 / 3600.0)
        "kn", "kt", "kts", "knot", "knots" -> UnitDef("kn", "knots", UnitCategory.SPEED, 1852.0 / 3600.0)

        // Area (base: m²)
        "sqm", "m2" -> UnitDef("sqm", "m²", UnitCategory.AREA, 1.0)
        "sqft", "ft2" -> UnitDef("sqft", "ft²", UnitCategory.AREA, 0.09290304)
        "acre", "acres" -> UnitDef("acre", "acres", UnitCategory.AREA, 4046.8564224)
        "ha", "hectare", "hectares" -> UnitDef("ha", "ha", UnitCategory.AREA, 10_000.0)
        "sqkm", "km2" -> UnitDef("sqkm", "km²", UnitCategory.AREA, 1_000_000.0)
        "sqmi", "mi2" -> UnitDef("sqmi", "mi²", UnitCategory.AREA, 2_589_988.110336)

        // Volume (base: liter)
        "l", "liter", "liters", "litre", "litres" -> UnitDef("l", "L", UnitCategory.VOLUME, 1.0)
        "ml", "milliliter", "milliliters" -> UnitDef("ml", "mL", UnitCategory.VOLUME, 0.001)
        "gal", "gallon", "gallons" -> UnitDef("gal", "gal", UnitCategory.VOLUME, 3.785411784)
        "cup", "cups" -> UnitDef("cup", "cups", UnitCategory.VOLUME, 0.2365882365)
        "floz" -> UnitDef("floz", "fl oz", UnitCategory.VOLUME, 0.0295735295625)

        // Pressure (base: kPa)
        "kpa" -> UnitDef("kpa", "kPa", UnitCategory.PRESSURE, 1.0)
        "hpa" -> UnitDef("hpa", "hPa", UnitCategory.PRESSURE, 0.1)
        "bar" -> UnitDef("bar", "bar", UnitCategory.PRESSURE, 100.0)
        "psi" -> UnitDef("psi", "psi", UnitCategory.PRESSURE, 6.894757293)
        "atm" -> UnitDef("atm", "atm", UnitCategory.PRESSURE, 101.325)

        else -> null
    }

    private class MathParser(private val s: String) {
        private data class EvalNode(val value: Double, val isStandalonePercent: Boolean = false)

        private var pos = -1
        private var ch = -1

        private fun nextChar() {
            pos++
            ch = if (pos < s.length) s[pos].code else -1
        }

        private fun skipSpaces() {
            while (ch == ' '.code) nextChar()
        }

        private fun eat(charToEat: Int): Boolean {
            skipSpaces()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            skipSpaces()
            if (pos < s.length) throw IllegalArgumentException("Unexpected char at $pos")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm().value
            while (true) {
                when {
                    eat('+'.code) -> {
                        val rhs = parseTerm()
                        x = if (rhs.isStandalonePercent) x + (x * rhs.value) else x + rhs.value
                    }
                    eat('-'.code) -> {
                        val rhs = parseTerm()
                        x = if (rhs.isStandalonePercent) x - (x * rhs.value) else x - rhs.value
                    }
                    else -> return x
                }
            }
        }

        private fun parseTerm(): EvalNode {
            var node = parseSignedFactor()
            var x = node.value
            var standalonePercent = node.isStandalonePercent

            while (true) {
                when {
                    eat('*'.code) -> {
                        x *= parseSignedFactor().value
                        standalonePercent = false
                    }
                    eat('/'.code) -> {
                        val denom = parseSignedFactor().value
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x /= denom
                        standalonePercent = false
                    }
                    isBinaryModuloNext() -> {
                        eat('%'.code)
                        val denom = parseSignedFactor().value
                        if (denom == 0.0) throw ArithmeticException("Modulo by zero")
                        x %= denom
                        standalonePercent = false
                    }
                    else -> return EvalNode(x, standalonePercent)
                }
            }
        }

        private fun isBinaryModuloNext(): Boolean {
            skipSpaces()
            if (ch != '%'.code) return false
            var look = pos + 1
            while (look < s.length && s[look] == ' ') look++
            if (look >= s.length) return false
            val next = s[look]
            return next in '0'..'9' || next == '.' || next == '('
        }

        private fun parseSignedFactor(): EvalNode {
            if (eat('+'.code)) return parseSignedFactor()
            if (eat('-'.code)) {
                val inner = parseSignedFactor()
                return EvalNode(-inner.value, inner.isStandalonePercent)
            }
            return parsePower()
        }

        private fun parsePower(): EvalNode {
            val base = parsePostfix()
            if (eat('^'.code)) {
                val exp = parseSignedFactor().value
                return EvalNode(base.value.pow(exp), isStandalonePercent = false)
            }
            return base
        }

        private fun parsePostfix(): EvalNode {
            var node = parsePrimary()
            while (true) {
                skipSpaces()
                if (ch == '%'.code && !isBinaryModuloNext()) {
                    nextChar()
                    node = EvalNode(node.value / 100.0, isStandalonePercent = true)
                } else {
                    break
                }
            }
            return node
        }

        private fun parsePrimary(): EvalNode {
            skipSpaces()
            if (eat('('.code)) {
                val inner = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing )")
                return EvalNode(inner, isStandalonePercent = false)
            }

            val startPos = pos
            var hasDigit = false
            var hasDot = false
            while ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                if (ch == '.'.code) {
                    if (hasDot) throw IllegalArgumentException("Multiple decimal points")
                    hasDot = true
                } else {
                    hasDigit = true
                }
                nextChar()
            }
            if (!hasDigit) throw IllegalArgumentException("Unexpected char")
            val num = s.substring(startPos, pos).toDouble()
            return EvalNode(num, isStandalonePercent = false)
        }
    }
}
