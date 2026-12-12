package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    private val sampleApps = listOf(
        AppEntry("AirBridge", "com.algospider.airbridge", ".MainActivity", 'A'),
        AppEntry("Calculator", "com.sec.calc", ".Calc", 'C'),
        AppEntry("Camera", "com.sec.camera", ".Camera", 'C'),
        AppEntry("WhatsApp", "com.whatsapp", ".Main", 'W'),
        AppEntry("Zarchiver", "ru.zdevs", ".Main", 'Z')
    )

    @Test
    fun acronym_and_prefix_matching() {
        val abMatches = SearchEngine.searchApps(sampleApps, "ab", AppSortMode.SMART)
        assertEquals("AirBridge", abMatches.first().label)

        val waMatches = SearchEngine.searchApps(sampleApps, "wh", AppSortMode.SMART)
        assertEquals("WhatsApp", waMatches.first().label)
    }

    @Test
    fun sort_modes_order_correctly() {
        val now = 1_000_000_000L
        val usage = mapOf(
            "com.whatsapp/.Main" to AppUsage(count = 12, lastLaunchMs = now - 5_000L),
            "ru.zdevs/.Main" to AppUsage(count = 1, lastLaunchMs = now - 1_000L)
        )

        val alpha = SearchEngine.searchApps(sampleApps, "", AppSortMode.ALPHA, usage, now)
        assertEquals(listOf("AirBridge", "Calculator", "Camera", "WhatsApp", "Zarchiver"), alpha.map { it.label })

        val recent = SearchEngine.searchApps(sampleApps, "", AppSortMode.RECENT, usage, now)
        assertEquals("Zarchiver", recent[0].label)
        assertEquals("WhatsApp", recent[1].label)

        val smart = SearchEngine.searchApps(sampleApps, "", AppSortMode.SMART, usage, now)
        assertEquals("WhatsApp", smart.first().label)
    }

    @Test
    fun math_parser_evaluates_inline_expressions() {
        assertEquals("283.2", SpotlightEvaluator.evaluateMath("240 * 1.18"))
        assertEquals("42", SpotlightEvaluator.evaluateMath("(20+1)*2"))
        assertNull(SpotlightEvaluator.evaluateMath("hello"))
    }

    @Test
    fun camel_case_splitting_and_acronym_matching() {
        assertEquals(listOf("whats", "app"), SearchEngine.splitTokens("WhatsApp"))
        assertEquals(listOf("google", "maps"), SearchEngine.splitTokens("GoogleMaps"))
        assertEquals(listOf("usb", "debug"), SearchEngine.splitTokens("USBDebug"))
        assertEquals(listOf("app", "2", "go"), SearchEngine.splitTokens("App2Go"))
        assertEquals(emptyList<String>(), SearchEngine.splitTokens(""))

        val apps = sampleApps + AppEntry("GoogleMaps", "com.google.maps", ".Maps", 'G')
        val waMatches = SearchEngine.searchApps(apps, "wa", AppSortMode.SMART)
        assertEquals("WhatsApp", waMatches.first().label)
        assertEquals(520, SearchEngine.matchScore("WhatsApp", "wa"))

        val gmMatches = SearchEngine.searchApps(apps, "gm", AppSortMode.SMART)
        assertEquals("GoogleMaps", gmMatches.first().label)
        assertEquals(520, SearchEngine.matchScore("GoogleMaps", "gm"))
    }

    @Test
    fun non_personal_profile_keys_and_independent_usage() {
        val personal = AppEntry("Slack", "com.slack", ".Main", 'S', profileId = 0, profileType = ProfileType.PERSONAL)
        val work = AppEntry("Slack", "com.slack", ".Main", 'S', profileId = 10, profileType = ProfileType.WORK)
        val priv = AppEntry("Vault", "com.vault", ".Main", 'V', profileId = 15, profileType = ProfileType.PRIVATE)

        assertEquals("com.slack/.Main", personal.key)
        assertEquals("10:com.slack/.Main", work.key)
        assertEquals("15:com.vault/.Main", priv.key)

        val now = 1_000_000_000L
        val usage = mapOf(
            work.key to AppUsage(count = 10, lastLaunchMs = now - 1_000L)
        )
        val results = SearchEngine.searchApps(listOf(personal, work, priv), "slack", AppSortMode.SMART, usage, now)
        assertEquals(listOf(work.key, personal.key), results.map { it.key })
    }

    @Test
    fun compute_section_letters_preserves_distinct_order() {
        val alpha = SearchEngine.searchApps(sampleApps, "", AppSortMode.ALPHA)
        assertEquals(listOf('A', 'C', 'W', 'Z'), SearchEngine.computeSectionLetters(alpha))
        assertEquals(emptyList<Char>(), SearchEngine.computeSectionLetters(emptyList()))
    }

    @Test
    fun edge_case_queries_and_empty_inputs() {
        val whitespaceMatches = SearchEngine.searchApps(sampleApps, "   \t  ", AppSortMode.ALPHA)
        assertEquals(listOf("AirBridge", "Calculator", "Camera", "WhatsApp", "Zarchiver"), whitespaceMatches.map { it.label })

        assertTrue(SearchEngine.searchApps(emptyList(), "", AppSortMode.SMART).isEmpty())
        assertTrue(SearchEngine.searchApps(emptyList(), "cam", AppSortMode.SMART).isEmpty())
        assertTrue(SearchEngine.searchApps(sampleApps, "!@#$%", AppSortMode.SMART).isEmpty())
        assertTrue(SearchEngine.searchApps(sampleApps, ">>>", AppSortMode.SMART).isEmpty())
        assertTrue(SearchEngine.searchApps(sampleApps, "...", AppSortMode.SMART).isEmpty())

        assertEquals(0, SearchEngine.matchScore("", "a"))
        assertEquals(0, SearchEngine.matchScore("Camera", ""))
        assertEquals(0, SearchEngine.matchScore("Camera", "   "))
    }

    @Test
    fun package_token_fallback_matches_when_label_does_not() {
        val pkgMatches = SearchEngine.searchApps(sampleApps, "zdevs", AppSortMode.SMART)
        assertEquals(listOf("Zarchiver"), pkgMatches.map { it.label })

        // Short (<3 chars) or symbol queries must not match package noise
        assertTrue(SearchEngine.searchApps(sampleApps, "zd", AppSortMode.SMART).isEmpty())
        assertTrue(SearchEngine.searchApps(sampleApps, "com/", AppSortMode.SMART).isEmpty())
    }
}
