package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.SpotlightEvalResult
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SpotlightEvaluatorTest {

    @Test
    fun math_evaluates_arithmetic_precedence_and_parens() {
        assertEquals("283.2", SpotlightEvaluator.evaluateMath("240 * 1.18"))
        assertEquals("42", SpotlightEvaluator.evaluateMath("(20+1)*2"))
        assertEquals("-2", SpotlightEvaluator.evaluateMath("-5 + 3"))
        assertEquals("1024", SpotlightEvaluator.evaluateMath("2^10"))
        assertEquals("512", SpotlightEvaluator.evaluateMath("2^3^2"))
        assertEquals("1", SpotlightEvaluator.evaluateMath("10 % 3"))
    }

    @Test
    fun math_evaluates_unicode_operators() {
        assertEquals("283.2", SpotlightEvaluator.evaluateMath("240 × 1.18"))
        assertEquals("25", SpotlightEvaluator.evaluateMath("100 ÷ 4"))
        assertEquals("7", SpotlightEvaluator.evaluateMath("10 \u2212 3"))
    }

    @Test
    fun math_evaluates_percentages() {
        assertEquals("30", SpotlightEvaluator.evaluateMath("15% of 200"))
        assertEquals("115", SpotlightEvaluator.evaluateMath("100 + 15%"))
        assertEquals("85", SpotlightEvaluator.evaluateMath("100 - 15%"))
        assertEquals("43.2", SpotlightEvaluator.evaluateMath("240 * 18%"))
        assertEquals("30", SpotlightEvaluator.evaluateMath("20% of (100 + 50)"))
    }

    @Test
    fun math_rejects_invalid_bare_signed_div_zero_and_overflow() {
        assertNull(SpotlightEvaluator.evaluateMath("hello"))
        assertNull(SpotlightEvaluator.evaluateMath(""))
        assertNull(SpotlightEvaluator.evaluateMath("   "))
        assertNull(SpotlightEvaluator.evaluateMath("-123"))
        assertNull(SpotlightEvaluator.evaluateMath("+456"))
        assertNull(SpotlightEvaluator.evaluateMath("1 / 0"))
        assertNull(SpotlightEvaluator.evaluateMath("10 % 0"))
        assertNull(SpotlightEvaluator.evaluateMath("9e20 * 9e20"))
        assertNull(SpotlightEvaluator.evaluateMath("10^20"))
        assertNull(SpotlightEvaluator.evaluateMath("1000000000 * 1000000000"))
    }

    @Test
    fun unit_conversion_length() {
        val kmToMi = SpotlightEvaluator.evaluateUnitConversion("10 km to mi")
        assertEquals(
            SpotlightEvalResult(
                displayValue = "6.213712 mi",
                expressionLabel = "10 km → mi",
                copyValue = "6.213712"
            ),
            kmToMi
        )

        val ftInCm = SpotlightEvaluator.evaluateUnitConversion("5 ft in cm")
        assertEquals(
            SpotlightEvalResult(
                displayValue = "152.4 cm",
                expressionLabel = "5 ft → cm",
                copyValue = "152.4"
            ),
            ftInCm
        )

        assertEquals("2500 mm", SpotlightEvaluator.evaluateUnitConversion("2.5 m to mm")?.displayValue)
        assertEquals("1 ft", SpotlightEvaluator.evaluateUnitConversion("12 in to ft")?.displayValue)
    }

    @Test
    fun unit_conversion_mass() {
        val kgToLb = SpotlightEvaluator.evaluateUnitConversion("100 kg to lb")
        assertEquals(
            SpotlightEvalResult(
                displayValue = "220.462262 lb",
                expressionLabel = "100 kg → lb",
                copyValue = "220.462262"
            ),
            kgToLb
        )

        assertEquals("1 lb", SpotlightEvaluator.evaluateUnitConversion("16 oz in lb")?.displayValue)
    }

    @Test
    fun unit_conversion_temperature() {
        assertEquals(
            SpotlightEvalResult("212 °F", "100 °C → °F", "212"),
            SpotlightEvaluator.evaluateUnitConversion("100 c to f")
        )
        assertEquals(
            SpotlightEvalResult("0 °C", "32 °F → °C", "0"),
            SpotlightEvaluator.evaluateUnitConversion("32 f to c")
        )
        assertEquals(
            SpotlightEvalResult("273.15 K", "0 °C → K", "273.15"),
            SpotlightEvaluator.evaluateUnitConversion("0 c to k")
        )
        assertEquals("-40 °F", SpotlightEvaluator.evaluateUnitConversion("-40 c to f")?.displayValue)
        assertEquals("25 °C", SpotlightEvaluator.evaluateUnitConversion("25 c to c")?.displayValue)
    }

    @Test
    fun unit_conversion_data_and_time() {
        assertEquals(
            SpotlightEvalResult("2000 MB", "2 GB → MB", "2000"),
            SpotlightEvaluator.evaluateUnitConversion("2 gb to mb")
        )
        assertEquals("1024 MiB", SpotlightEvaluator.evaluateUnitConversion("1 gib to mib")?.displayValue)

        assertEquals(
            SpotlightEvalResult("90 min", "1.5 hr → min", "90"),
            SpotlightEvaluator.evaluateUnitConversion("1.5 hr to min")
        )
        assertEquals("2 min", SpotlightEvaluator.evaluateUnitConversion("120 s in min")?.displayValue)
    }

    @Test
    fun unit_conversion_rejects_incompatible_and_invalid_inputs() {
        assertNull(SpotlightEvaluator.evaluateUnitConversion("10 km to kg"))
        assertNull(SpotlightEvaluator.evaluateUnitConversion("100 c to min"))
        assertNull(SpotlightEvaluator.evaluateUnitConversion("2 gb to m"))
        assertNull(SpotlightEvaluator.evaluateUnitConversion("abc to mi"))
        assertNull(SpotlightEvaluator.evaluateUnitConversion("10 xyz to mi"))
        assertNull(SpotlightEvaluator.evaluateUnitConversion("10 km to xyz"))
        assertNull(SpotlightEvaluator.evaluateUnitConversion(""))
    }

    @Test
    fun evaluate_combines_unit_conversion_and_math() {
        val unitResult = SpotlightEvaluator.evaluate("100 c to f")
        assertNotNull(unitResult)
        assertEquals("212 °F", unitResult?.displayValue)

        val mathResult = SpotlightEvaluator.evaluate("240 * 1.18")
        assertEquals(
            SpotlightEvalResult(
                displayValue = "283.2",
                expressionLabel = "240 * 1.18",
                copyValue = "283.2"
            ),
            mathResult
        )

        assertNull(SpotlightEvaluator.evaluate("hello"))
        assertNull(SpotlightEvaluator.evaluate("1 / 0"))
        assertNull(SpotlightEvaluator.evaluate("10 km to kg"))
    }
}
