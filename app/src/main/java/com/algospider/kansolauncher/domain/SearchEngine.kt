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
                compareByDescending<Pair<Int, AppEntry>> { usage[it.second.key]?.lastLaunchMs ?: 0L }
                    .thenByDescending { it.first }
                    .thenBy { it.second.label.lowercase(Locale.US) }
            )
            AppSortMode.SMART -> filtered.sortedWith(
                compareByDescending<Pair<Int, AppEntry>> { pair ->
                    val u = usage[pair.second.key]
                    val freq = (u?.count ?: 0).coerceAtMost(25) * 6
                    val ageHours = if (u != null && u.lastLaunchMs > 0L) {
                        ((nowMs - u.lastLaunchMs).coerceAtLeast(0L) / 3_600_000L)
                    } else {
                        9999L
                    }
                    val recencyBoost = when {
                        ageHours < 1L -> 90
                        ageHours < 24L -> 45
                        ageHours < 168L -> 15
                        else -> 0
                    }
                    pair.first + freq + recencyBoost
                }
                    .thenBy { it.second.label.lowercase(Locale.US) }
            )
        }
        return sorted.map { it.second }
    }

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
        return 0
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

    fun computeSectionLetters(apps: List<AppEntry>): List<Char> =
        apps.map { it.sectionChar }.distinct()
}
