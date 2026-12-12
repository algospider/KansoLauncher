package com.algospider.kansolauncher.domain

import java.util.Locale

object SearchEngine {

    fun searchApps(
        apps: List<AppEntry>,
        rawQuery: String,
        sortMode: AppSortMode = AppSortMode.SMART,
        usage: Map<String, AppUsage> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): List<AppEntry> {
        val q = rawQuery.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) {
            apps.map { 0 to it }
        } else {
            val allowPkgFallback = q.length >= 3 && q.all { it.isLetterOrDigit() || it == '.' }
            val scored = ArrayList<Pair<Int, AppEntry>>()
            for (app in apps) {
                val labelScore = matchScore(app.label, q)
                val s = if (labelScore > 0) {
                    labelScore
                } else if (allowPkgFallback && app.packageName.lowercase(Locale.US).contains(q)) {
                    150
                } else {
                    0
                }
                if (s > 0) scored.add(s to app)
            }
            scored
        }

        val sorted = when (sortMode) {
            AppSortMode.ALPHA -> filtered.sortedWith(
                compareBy<Pair<Int, AppEntry>> { it.second.label.lowercase(Locale.US) }
                    .thenByDescending { it.first }
                    .thenBy { it.second.packageName }
            )
            AppSortMode.RECENT -> filtered.sortedWith(
                compareByDescending<Pair<Int, AppEntry>> { mergedUsage(it.second, usage).effectiveLastUsedMs }
                    .thenByDescending { it.first }
                    .thenBy { it.second.label.lowercase(Locale.US) }
            )
            AppSortMode.SMART -> filtered.sortedWith(
                compareByDescending<Pair<Int, AppEntry>> { pair ->
                    pair.first + usageScore(mergedUsage(pair.second, usage), nowMs).toInt()
                }
                    .thenBy { it.second.label.lowercase(Locale.US) }
            )
        }
        return sorted.map { it.second }
    }

    fun packageUsageKey(packageName: String): String = "pkg:$packageName"

    fun mergedUsage(app: AppEntry, usage: Map<String, AppUsage>): AppUsage {
        val direct = usage[app.key]
        val pkgStat = if (app.profileId == 0) usage[packageUsageKey(app.packageName)] else null
        return if (direct == null && pkgStat == null) {
            AppUsage()
        } else {
            AppUsage(
                count = direct?.count ?: 0,
                lastLaunchMs = direct?.lastLaunchMs ?: 0L,
                osForegroundMs = maxOf(direct?.osForegroundMs ?: 0L, pkgStat?.osForegroundMs ?: 0L),
                osLastUsedMs = maxOf(direct?.osLastUsedMs ?: 0L, pkgStat?.osLastUsedMs ?: 0L)
            )
        }
    }

    fun usageScore(usage: AppUsage?, nowMs: Long = System.currentTimeMillis()): Double {
        if (usage == null) return 0.0
        val launcherFreq = usage.count.coerceAtMost(40) * 8.0
        val osMinutes = (usage.osForegroundMs.coerceAtLeast(0L) / 60_000.0)
        val osTimeBoost = if (osMinutes > 0.0) {
            kotlin.math.sqrt(osMinutes.coerceAtMost(2400.0)) * 5.0
        } else {
            0.0
        }
        val lastMs = usage.effectiveLastUsedMs
        val ageHours = if (lastMs > 0L) {
            ((nowMs - lastMs).coerceAtLeast(0L) / 3_600_000L)
        } else {
            9999L
        }
        val recencyBoost = when {
            ageHours < 1L -> 95.0
            ageHours < 6L -> 65.0
            ageHours < 24L -> 42.0
            ageHours < 168L -> 18.0
            else -> 0.0
        }
        return launcherFreq + osTimeBoost + recencyBoost
    }

    fun folderUsageScore(
        folderApps: List<AppEntry>,
        usage: Map<String, AppUsage>,
        nowMs: Long = System.currentTimeMillis()
    ): Double {
        if (folderApps.isEmpty()) return 0.0
        val scores = folderApps
            .map { usageScore(mergedUsage(it, usage), nowMs) }
            .sortedDescending()
        return scores.first() + (scores.drop(1).sum() * 0.20)
    }

    fun rankDockItems(
        visibleApps: List<AppEntry>,
        pinnedApps: List<AppEntry>,
        dockFolders: List<DockFolder>,
        dockSortMode: DockSortMode,
        usage: Map<String, AppUsage>,
        nowMs: Long = System.currentTimeMillis()
    ): List<DockItem> {
        if (visibleApps.isEmpty()) return emptyList()
        val visibleByKey = visibleApps.associateBy { it.key }
        val pinnedKeys = pinnedApps.asSequence().map { it.key }.toHashSet()
        val pinnedOrder = pinnedApps.withIndex().associate { (idx, app) -> app.key to idx }

        val folderedKeys = HashSet<String>()
        val resolvedFolders = ArrayList<DockItem.Folder>(dockFolders.size)
        for (folder in dockFolders) {
            val rawMembers = folder.appKeys
                .asSequence()
                .filter { it !in folderedKeys }
                .mapNotNull { visibleByKey[it] }
                .distinctBy { it.key }
                .toList()
            if (rawMembers.isEmpty()) continue
            rawMembers.forEach { folderedKeys.add(it.key) }
            val orderedMembers = when (dockSortMode) {
                DockSortMode.PINNED_ALPHA -> rawMembers
                DockSortMode.SMART, DockSortMode.MOST_USED -> rawMembers.sortedWith(
                    compareByDescending<AppEntry> { usageScore(mergedUsage(it, usage), nowMs) }
                        .thenBy { it.label.lowercase(Locale.US) }
                )
            }
            resolvedFolders.add(
                DockItem.Folder(
                    folder = folder.copy(appKeys = orderedMembers.map { it.key }),
                    apps = orderedMembers
                )
            )
        }

        val loosePinned = pinnedApps
            .filter { it.key !in folderedKeys }
            .map { DockItem.App(it) }

        val remainingLoose = visibleApps.filter { it.key !in folderedKeys && it.key !in pinnedKeys }

        return when (dockSortMode) {
            DockSortMode.PINNED_ALPHA -> {
                val sortedRest = remainingLoose
                    .sortedWith(compareBy({ it.label.lowercase(Locale.US) }, { it.packageName }))
                    .map { DockItem.App(it) }
                loosePinned + resolvedFolders + sortedRest
            }
            DockSortMode.SMART -> {
                val sortedFolders = resolvedFolders.sortedWith(
                    compareByDescending<DockItem.Folder> { folderUsageScore(it.apps, usage, nowMs) }
                )
                val sortedRest = remainingLoose
                    .sortedWith(
                        compareByDescending<AppEntry> { usageScore(mergedUsage(it, usage), nowMs) }
                            .thenBy { it.label.lowercase(Locale.US) }
                            .thenBy { it.packageName }
                    )
                    .map { DockItem.App(it) }
                loosePinned + sortedFolders + sortedRest
            }
            DockSortMode.MOST_USED -> {
                val folderOrder = resolvedFolders.withIndex().associate { (idx, f) -> f.key to idx }
                val allLoose = (pinnedApps.filter { it.key !in folderedKeys } + remainingLoose)
                    .map { DockItem.App(it) }
                val combined = ArrayList<DockItem>(resolvedFolders.size + allLoose.size).apply {
                    addAll(resolvedFolders)
                    addAll(allLoose)
                }
                combined.sortedWith(
                    compareByDescending<DockItem> { item ->
                        when (item) {
                            is DockItem.App -> usageScore(mergedUsage(item.app, usage), nowMs)
                            is DockItem.Folder -> folderUsageScore(item.apps, usage, nowMs)
                        }
                    }
                        .thenBy { item ->
                            when (item) {
                                is DockItem.App -> pinnedOrder[item.key] ?: Int.MAX_VALUE
                                is DockItem.Folder -> folderOrder[item.key] ?: Int.MAX_VALUE
                            }
                        }
                        .thenBy { it.label.lowercase(Locale.US) }
                )
            }
        }
    }

    fun rankDockApps(
        visibleApps: List<AppEntry>,
        pinnedApps: List<AppEntry>,
        dockSortMode: DockSortMode,
        usage: Map<String, AppUsage>,
        nowMs: Long = System.currentTimeMillis()
    ): List<AppEntry> {
        return rankDockItems(
            visibleApps = visibleApps,
            pinnedApps = pinnedApps,
            dockFolders = emptyList(),
            dockSortMode = dockSortMode,
            usage = usage,
            nowMs = nowMs
        ).mapNotNull { (it as? DockItem.App)?.app }
    }

    fun computeDockItemUsageWeights(
        dockItems: List<DockItem>,
        pinnedKeys: Set<String>,
        usage: Map<String, AppUsage>,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, Float> {
        if (dockItems.isEmpty()) return emptyMap()
        val rawScores = dockItems.associate { item ->
            val score = when (item) {
                is DockItem.App -> usageScore(mergedUsage(item.app, usage), nowMs)
                is DockItem.Folder -> folderUsageScore(item.apps, usage, nowMs)
            }
            item.key to score
        }
        val maxScore = rawScores.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        return dockItems.associate { item ->
            val raw = rawScores[item.key] ?: 0.0
            val usageNorm = (raw / maxScore).toFloat().coerceIn(0f, 1f)
            val baseline = when (item) {
                is DockItem.Folder -> 0.75f
                is DockItem.App -> if (item.key in pinnedKeys) 0.72f else 0f
            }
            item.key to maxOf(usageNorm, baseline).coerceIn(0f, 1f)
        }
    }

    fun computeDockUsageWeights(
        dockApps: List<AppEntry>,
        pinnedKeys: Set<String>,
        usage: Map<String, AppUsage>,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, Float> = computeDockItemUsageWeights(
        dockItems = dockApps.map { DockItem.App(it) },
        pinnedKeys = pinnedKeys,
        usage = usage,
        nowMs = nowMs
    )

    fun matchScore(label: String, normalizedQuery: String): Int {
        val q = normalizedQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) return 0

        val norm = label.trim().lowercase(Locale.US)
        if (norm.isEmpty()) return 0
        if (norm == q) return 1000
        if (norm.startsWith(q)) return 800 - (norm.length - q.length).coerceAtMost(200)

        val words = splitTokens(label)
        if (words.any { it.startsWith(q) }) return 600

        if (q.length >= 2) {
            val initials = words.filter { it.isNotEmpty() }.joinToString("") { it[0].toString() }
            if (initials.startsWith(q)) return 520
        }

        val idx = norm.indexOf(q)
        if (idx >= 0) return (400 - idx).coerceAtLeast(250)

        if (q.length >= 2) {
            var qi = 0
            for (ch in norm) {
                if (ch == q[qi]) {
                    qi++
                    if (qi == q.length) return 200
                }
            }
        }

        // Typo-tolerant Damerau-Levenshtein match on 4+ alphanumeric queries for thumb slips
        if (q.length >= 4 && q.any { it.isLetterOrDigit() }) {
            val maxDist = if (q.length >= 7) 2 else 1
            var bestDist = Int.MAX_VALUE
            val candidates = ArrayList<String>(words.size + 1).apply {
                add(norm.take(q.length + maxDist))
                for (w in words) {
                    if (w.length >= 3) {
                        add(w)
                        if (w.length > q.length + maxDist) {
                            add(w.take(q.length))
                        }
                    }
                }
            }
            for (cand in candidates) {
                if (kotlin.math.abs(cand.length - q.length) <= maxDist) {
                    val d = damerauLevenshteinBounded(q, cand, maxDist)
                    if (d in 1..maxDist && d < bestDist) bestDist = d
                }
            }
            if (bestDist == 1) return 140
            if (bestDist == 2) return 90
        }
        return 0
    }

    fun searchPinnedShortcuts(shortcuts: List<PinnedShortcut>, rawQuery: String): List<PinnedShortcut> {
        if (shortcuts.isEmpty()) return emptyList()
        val q = rawQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) return shortcuts
        return shortcuts
            .mapNotNull { sc ->
                val s = matchScore(sc.shortLabel, q)
                if (s > 0) s to sc else null
            }
            .sortedByDescending { it.first }
            .map { it.second }
    }

    private fun damerauLevenshteinBounded(a: String, b: String, maxDist: Int): Int {
        val m = a.length
        val n = b.length
        if (kotlin.math.abs(m - n) > maxDist) return maxDist + 1
        var prev2 = IntArray(n + 1)
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            val ai = a[i - 1]
            for (j in 1..n) {
                val cost = if (ai == b[j - 1]) 0 else 1
                var best = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
                if (i > 1 && j > 1 && ai == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, prev2[j - 2] + 1)
                }
                curr[j] = best
                if (best < rowMin) rowMin = best
            }
            if (rowMin > maxDist) return maxDist + 1
            val tmp = prev2
            prev2 = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }

    fun splitTokens(label: String): List<String> {
        if (label.isEmpty()) return emptyList()
        val tokens = ArrayList<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotEmpty()) {
                tokens.add(current.toString().lowercase(Locale.US))
                current.setLength(0)
            }
        }

        for (i in label.indices) {
            val ch = label[i]
            if (ch == ' ' || ch == '-' || ch == '_' || ch == '.') {
                flush()
                continue
            }
            if (current.isNotEmpty()) {
                val prev = current[current.length - 1]
                val splitCamel = prev.isLowerCase() && ch.isUpperCase()
                val splitAcronym = prev.isUpperCase() && ch.isUpperCase() &&
                    i + 1 < label.length && label[i + 1].isLowerCase()
                val splitDigitBoundary = (prev.isDigit() && ch.isLetter()) || (prev.isLetter() && ch.isDigit())
                if (splitCamel || splitAcronym || splitDigitBoundary) {
                    flush()
                }
            }
            current.append(ch)
        }
        flush()
        return tokens
    }

    fun availableAppsForFolderPicker(
        visibleApps: List<AppEntry>,
        targetFolder: DockFolder,
        allFolders: List<DockFolder>
    ): List<AppEntry> {
        val targetKeys = targetFolder.appKeys.toSet()
        val otherFolderKeys = HashSet<String>()
        for (folder in allFolders) {
            if (folder.id != targetFolder.id) {
                otherFolderKeys.addAll(folder.appKeys)
            }
        }
        return visibleApps.filter { app ->
            app.key in targetKeys || app.key !in otherFolderKeys
        }
    }

    fun computeSectionLetters(apps: List<AppEntry>): List<Char> =
        apps.map { it.sectionChar }.distinct()
}
