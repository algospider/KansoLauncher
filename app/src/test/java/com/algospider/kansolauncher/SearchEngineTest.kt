package com.algospider.kansolauncher

import com.algospider.kansolauncher.data.AppEntry
import com.algospider.kansolauncher.data.AppSortMode
import com.algospider.kansolauncher.data.AppUsage
import com.algospider.kansolauncher.data.PackageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        val abMatches = PackageCatalog.searchApps(sampleApps, "ab", AppSortMode.SMART)
        assertEquals("AirBridge", abMatches.first().label)

        val waMatches = PackageCatalog.searchApps(sampleApps, "wh", AppSortMode.SMART)
        assertEquals("WhatsApp", waMatches.first().label)
    }

    @Test
    fun sort_modes_order_correctly() {
        val now = 1_000_000_000L
        val usage = mapOf(
            "com.whatsapp/.Main" to AppUsage(count = 12, lastLaunchMs = now - 5_000L),
            "ru.zdevs/.Main" to AppUsage(count = 1, lastLaunchMs = now - 1_000L)
        )

        val alpha = PackageCatalog.searchApps(sampleApps, "", AppSortMode.ALPHA, usage, now)
        assertEquals(listOf("AirBridge", "Calculator", "Camera", "WhatsApp", "Zarchiver"), alpha.map { it.label })

        val recent = PackageCatalog.searchApps(sampleApps, "", AppSortMode.RECENT, usage, now)
        assertEquals("Zarchiver", recent[0].label)
        assertEquals("WhatsApp", recent[1].label)

        val smart = PackageCatalog.searchApps(sampleApps, "", AppSortMode.SMART, usage, now)
        assertEquals("WhatsApp", smart.first().label)
    }

    @Test
    fun math_parser_evaluates_inline_expressions() {
        assertEquals("283.2", PackageCatalog.evaluateMath("240 * 1.18"))
        assertEquals("42", PackageCatalog.evaluateMath("(20+1)*2"))
        assertNull(PackageCatalog.evaluateMath("hello"))
    }
}
