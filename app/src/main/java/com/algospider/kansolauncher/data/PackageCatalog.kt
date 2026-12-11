package com.algospider.kansolauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

object PackageCatalog {

    fun loadLaunchableApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val list = ArrayList<AppEntry>(resolved.size)
        for (ri in resolved) {
            val ai = ri.activityInfo ?: continue
            if (ai.packageName == context.packageName) continue
            val key = "${ai.packageName}/${ai.name}"
            if (!seen.add(key)) continue
            val label = ri.loadLabel(pm).toString().trim().ifEmpty { ai.packageName }
            val first = label.firstOrNull()?.uppercaseChar() ?: '#'
            val section = if (first in 'A'..'Z') first else '#'
            list.add(AppEntry(label, ai.packageName, ai.name, section))
        }
        list.sortWith(compareBy({ it.label.lowercase(Locale.US) }, { it.packageName }))
        return list
    }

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
            val scored = ArrayList<Pair<Int, AppEntry>>()
            for (app in apps) {
                val s = matchScore(app.label.lowercase(Locale.US), q)
                if (s > 0) scored.add(s to app)
            }
            scored
        }

        val sorted = when (sortMode) {
            AppSortMode.ALPHA -> filtered.sortedWith(
                compareBy<Pair<Int, AppEntry>> { it.second.label.lowercase(Locale.US) }
                    .thenByDescending { it.first }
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
                    val ageHours = if (u != null && u.lastLaunchMs > 0L) ((nowMs - u.lastLaunchMs) / 3_600_000L) else 9999L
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

    fun matchScore(label: String, q: String): Int {
        if (label == q) return 1000
        if (label.startsWith(q)) return 800 - (label.length - q.length).coerceAtMost(200)

        val words = label.split(' ', '-', '_', '.')
        if (words.any { it.startsWith(q) }) return 600

        if (q.length >= 2) {
            val initials = words.filter { it.isNotEmpty() }.joinToString("") { it[0].toString() }
            if (initials.startsWith(q)) return 520
        }

        val idx = label.indexOf(q)
        if (idx >= 0) return 400 - idx

        if (q.length >= 2) {
            var qi = 0
            for (ch in label) {
                if (ch == q[qi]) {
                    qi++
                    if (qi == q.length) return 200
                }
            }
        }
        return 0
    }

    val quickCommands: List<QuickCommand> = listOf(
        QuickCommand("sync", "> AirBridge Sync", "Open wireless Mac sync & Files bridge", listOf("sync", "airbridge", "mac")) { ctx ->
            openAirBridge(ctx)
        },
        QuickCommand("files", "> Mac Files Drive", "Browse Mac storage via Android Files", listOf("files", "mac", "drive", "browse")) { ctx ->
            try {
                val uri = Uri.parse("content://com.algospider.airbridge.documents/root/mac_root")
                ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.documentsui").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {
                openAirBridge(ctx)
            }
        },
        QuickCommand("wifi", "> Wi-Fi Settings", "Network & hotspot", listOf("wifi", "network", "internet")) { ctx ->
            ctx.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        },
        QuickCommand("bt", "> Bluetooth Settings", "Pair or switch audio", listOf("bluetooth", "bt", "earbuds")) { ctx ->
            ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        },
        QuickCommand("display", "> Display & Brightness", "Screen, dark mode & font", listOf("display", "brightness", "font", "screen")) { ctx ->
            ctx.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        },
        QuickCommand("storage", "> Storage Manager", "Inspect space on Galaxy S25", listOf("storage", "space", "clean")) { ctx ->
            ctx.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        },
        QuickCommand("settings", "> System Settings", "Open Android Settings", listOf("settings", "system")) { ctx ->
            ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    )

    private fun openAirBridge(ctx: Context) {
        try {
            ctx.startActivity(
                Intent().setComponent(ComponentName("com.algospider.airbridge", "com.algospider.airbridge.MainActivity"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {
        }
    }

    fun launchApp(context: Context, app: AppEntry): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            PrefsStore.recordLaunch(context, app.key)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun requestUninstall(context: Context, packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun openWebSearch(context: Context, query: String) {
        try {
            val url = "https://www.google.com/search?q=" + URLEncoder.encode(query, "UTF-8")
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
        }
    }

    fun evaluateMath(raw: String): String? {
        val expr = raw.trim().replace("×", "*").replace("÷", "/")
        if (expr.length < 3 || !expr.any { it in "+-*/%" }) return null
        if (!expr.all { it.isDigit() || it in "+-*/%(). " }) return null
        return try {
            val result = MathParser(expr).parse()
            if (result.isNaN() || result.isInfinite()) null
            else if (result % 1.0 == 0.0 && abs(result) < 1e15) result.toLong().toString()
            else "%.4f".format(Locale.US, result).trimEnd('0').trimEnd('.')
        } catch (_: Throwable) {
            null
        }
    }

    private class MathParser(private val s: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < s.length) s[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code) nextChar()
            if (pos < s.length) throw IllegalArgumentException("Unexpected char")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> x /= parseFactor()
                    eat('%'.code) -> x %= parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            val startPos = pos
            val x: Double
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing )")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = s.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected")
            }
            return x
        }
    }
}
