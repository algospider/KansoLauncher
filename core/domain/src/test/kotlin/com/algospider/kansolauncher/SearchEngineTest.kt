package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.domain.DockSortMode
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun merged_usage_blends_os_stats_and_isolates_work_profiles() {
        val personalCam = AppEntry("Camera", "com.sec.camera", ".Camera", 'C', profileId = 0, profileType = ProfileType.PERSONAL)
        val workCam = AppEntry("Camera", "com.sec.camera", ".Camera", 'C', profileId = 10, profileType = ProfileType.WORK)

        val now = 2_000_000_000L
        val usage = mapOf(
            personalCam.key to AppUsage(count = 3, lastLaunchMs = now - 5_000L),
            SearchEngine.packageUsageKey("com.sec.camera") to AppUsage(
                osForegroundMs = 45 * 60_000L,
                osLastUsedMs = now - 500L
            )
        )

        val mergedPersonal = SearchEngine.mergedUsage(personalCam, usage)
        assertEquals(3, mergedPersonal.count)
        assertEquals(45 * 60_000L, mergedPersonal.osForegroundMs)
        assertEquals(now - 500L, mergedPersonal.effectiveLastUsedMs)

        val mergedWork = SearchEngine.mergedUsage(workCam, usage)
        assertEquals(0, mergedWork.count)
        assertEquals(0L, mergedWork.osForegroundMs)
    }

    @Test
    fun rank_dock_apps_respects_modes_and_computes_usage_weights() {
        val now = 2_000_000_000L
        val pinned = listOf(sampleApps[0], sampleApps[1]) // AirBridge, Calculator
        val usage = mapOf(
            SearchEngine.packageUsageKey("com.whatsapp") to AppUsage(
                osForegroundMs = 120 * 60_000L,
                osLastUsedMs = now - 10_000L
            ),
            SearchEngine.packageUsageKey("com.sec.camera") to AppUsage(
                osForegroundMs = 20 * 60_000L,
                osLastUsedMs = now - 500_000L
            )
        )

        val smart = SearchEngine.rankDockApps(sampleApps, pinned, DockSortMode.SMART, usage, now)
        assertEquals(
            listOf("AirBridge", "Calculator", "WhatsApp", "Camera", "Zarchiver"),
            smart.map { it.label }
        )

        val mostUsed = SearchEngine.rankDockApps(sampleApps, pinned, DockSortMode.MOST_USED, usage, now)
        assertEquals("WhatsApp", mostUsed.first().label)
        assertEquals("Camera", mostUsed[1].label)

        val pinnedAlpha = SearchEngine.rankDockApps(sampleApps, pinned, DockSortMode.PINNED_ALPHA, usage, now)
        assertEquals(
            listOf("AirBridge", "Calculator", "Camera", "WhatsApp", "Zarchiver"),
            pinnedAlpha.map { it.label }
        )

        val weights = SearchEngine.computeDockUsageWeights(
            dockApps = smart,
            pinnedKeys = pinned.map { it.key }.toSet(),
            usage = usage,
            nowMs = now
        )
        assertTrue((weights[pinned[0].key] ?: 0f) >= 0.72f)
        assertTrue((weights[sampleApps[3].key] ?: 0f) > (weights[sampleApps[4].key] ?: 0f))
        assertEquals(0f, weights[sampleApps[4].key] ?: -1f, 0.001f)
    }

    @Test
    fun rank_dock_items_collapses_foldered_apps_and_orders_members_and_weights() {
        val now = 2_000_000_000L
        val airBridge = sampleApps[0]
        val calc = sampleApps[1]
        val camera = sampleApps[2]
        val whatsapp = sampleApps[3]
        val zarchiver = sampleApps[4]

        val socialFolder = DockFolder(
            id = "f_social",
            name = "Social",
            appKeys = listOf(camera.key, whatsapp.key, "missing.pkg/.None")
        )
        val usage = mapOf(
            SearchEngine.packageUsageKey(whatsapp.packageName) to AppUsage(
                osForegroundMs = 90 * 60_000L,
                osLastUsedMs = now - 5_000L
            ),
            SearchEngine.packageUsageKey(camera.packageName) to AppUsage(
                osForegroundMs = 15 * 60_000L,
                osLastUsedMs = now - 300_000L
            )
        )

        val smart = SearchEngine.rankDockItems(
            visibleApps = sampleApps,
            pinnedApps = listOf(airBridge),
            dockFolders = listOf(socialFolder),
            dockSortMode = DockSortMode.SMART,
            usage = usage,
            nowMs = now
        )
        // Foldered apps (Camera, WhatsApp) are collapsed inside Social folder, leaving AirBridge, Social folder, Calculator, Zarchiver
        assertEquals(listOf(airBridge.key, "folder:f_social", calc.key, zarchiver.key), smart.map { it.key })
        val resolvedFolder = smart[1] as DockItem.Folder
        // Smart mode orders members inside the folder by usage (WhatsApp before Camera) and drops missing/hidden keys
        assertEquals(listOf(whatsapp.key, camera.key), resolvedFolder.apps.map { it.key })

        // Most-used mode puts highest-scoring item (folder with WhatsApp) ahead of unlaunched items
        val mostUsed = SearchEngine.rankDockItems(
            visibleApps = sampleApps,
            pinnedApps = listOf(airBridge),
            dockFolders = listOf(socialFolder),
            dockSortMode = DockSortMode.MOST_USED,
            usage = usage,
            nowMs = now
        )
        assertEquals("folder:f_social", mostUsed.first().key)

        // Duplicate app keys across multiple folders only belong to the first folder
        val duplicateFolder = DockFolder(id = "f_dup", name = "Dup", appKeys = listOf(whatsapp.key))
        val deduped = SearchEngine.rankDockItems(
            visibleApps = sampleApps,
            pinnedApps = emptyList(),
            dockFolders = listOf(socialFolder, duplicateFolder),
            dockSortMode = DockSortMode.PINNED_ALPHA,
            usage = usage,
            nowMs = now
        )
        assertTrue(deduped.none { it.key == "folder:f_dup" })

        val weights = SearchEngine.computeDockItemUsageWeights(
            dockItems = smart,
            pinnedKeys = setOf(airBridge.key),
            usage = usage,
            nowMs = now
        )
        assertTrue((weights["folder:f_social"] ?: 0f) >= 0.75f)
        assertEquals(0f, weights[zarchiver.key] ?: -1f, 0.001f)
    }

    @Test
    fun folder_picker_excludes_apps_already_assigned_to_other_folders() {
        val airBridge = sampleApps[0]
        val calc = sampleApps[1]
        val camera = sampleApps[2]
        val whatsapp = sampleApps[3]
        val zarchiver = sampleApps[4]
        val f1 = DockFolder(id = "f1", name = "Social", appKeys = listOf(whatsapp.key, camera.key))
        val f2 = DockFolder(id = "f2", name = "Tools", appKeys = listOf(calc.key))

        val forF2 = SearchEngine.availableAppsForFolderPicker(
            visibleApps = sampleApps,
            targetFolder = f2,
            allFolders = listOf(f1, f2)
        ).map { it.key }

        assertTrue(calc.key in forF2)
        assertTrue(airBridge.key in forF2)
        assertTrue(zarchiver.key in forF2)
        assertFalse(whatsapp.key in forF2)
        assertFalse(camera.key in forF2)
    }

    @Test
    fun typo_tolerant_fuzzy_match_and_pinned_shortcuts() {
        assertTrue(SearchEngine.matchScore("WhatsApp", "whatapp") > 0)
        assertTrue(SearchEngine.matchScore("Calculator", "claculator") > 0)
        assertTrue(SearchEngine.matchScore("WhatsApp", "whatsapp") > SearchEngine.matchScore("WhatsApp", "whatapp"))
        assertEquals(0, SearchEngine.matchScore("WhatsApp", "zzzz"))

        val shortcuts = listOf(
            PinnedShortcut(id = "s1", packageName = "com.whatsapp", shortLabel = "Team Group"),
            PinnedShortcut(id = "s2", packageName = "com.android.chrome", shortLabel = "Hacker News")
        )
        assertEquals(listOf("s2"), SearchEngine.searchPinnedShortcuts(shortcuts, "hacker").map { it.id })
        assertEquals(listOf("s1", "s2"), SearchEngine.searchPinnedShortcuts(shortcuts, "").map { it.id })
    }
}
