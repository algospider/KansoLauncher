package com.algospider.kansolauncher.data

import android.content.Context

object PrefsStore {
    private const val PREFS_NAME = "kanso_prefs"
    private const val USAGE_PREFS = "kanso_usage"
    private const val KEY_PINNED = "pinned_keys"
    private const val KEY_HIDDEN = "hidden_keys"
    private const val KEY_SEEDED = "seeded_v1"
    private const val KEY_AMOLED = "amoled_black"
    private const val KEY_BLUR = "glass_blur"
    private const val KEY_SCRIM = "scrim_strength"
    private const val KEY_AUTO_LAUNCH = "auto_launch_single"
    private const val KEY_AUTO_KB = "auto_open_kb"
    private const val KEY_AIRBRIDGE = "show_airbridge"
    private const val KEY_SORT_MODE = "sort_mode"

    private val defaultSeedPackages = listOf(
        "com.samsung.android.dialer",
        "com.whatsapp",
        "com.sec.android.app.camera",
        "com.samsung.android.app.notes",
        "com.metrolist.music"
    )

    fun loadPrefs(context: Context, availableApps: List<AppEntry>): LauncherPrefs {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!sp.getBoolean(KEY_SEEDED, false) && availableApps.isNotEmpty()) {
            val picked = ArrayList<String>()
            for (pkg in defaultSeedPackages) {
                val match = availableApps.firstOrNull { it.packageName == pkg }
                if (match != null) picked.add(match.key)
            }
            if (picked.isEmpty()) {
                picked.addAll(availableApps.take(5).map { it.key })
            }
            sp.edit()
                .putString(KEY_PINNED, picked.joinToString("\n"))
                .putBoolean(KEY_SEEDED, true)
                .apply()
        }

        val pinnedRaw = sp.getString(KEY_PINNED, "").orEmpty()
        val pinned = pinnedRaw.split('\n').filter { it.isNotBlank() }
        val hidden = sp.getStringSet(KEY_HIDDEN, emptySet()) ?: emptySet()
        return LauncherPrefs(
            pinnedKeys = pinned,
            hiddenKeys = hidden,
            amoledPureBlack = sp.getBoolean(KEY_AMOLED, false),
            glassBlurEnabled = sp.getBoolean(KEY_BLUR, true),
            scrimStrength = sp.getFloat(KEY_SCRIM, 0.62f),
            autoLaunchSingleMatch = sp.getBoolean(KEY_AUTO_LAUNCH, false),
            autoOpenKeyboard = sp.getBoolean(KEY_AUTO_KB, true),
            showAirBridgePill = sp.getBoolean(KEY_AIRBRIDGE, true),
            sortMode = AppSortMode.fromId(sp.getString(KEY_SORT_MODE, AppSortMode.SMART.id))
        )
    }

    fun savePrefs(context: Context, prefs: LauncherPrefs) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_PINNED, prefs.pinnedKeys.joinToString("\n"))
            .putStringSet(KEY_HIDDEN, prefs.hiddenKeys)
            .putBoolean(KEY_AMOLED, prefs.amoledPureBlack)
            .putBoolean(KEY_BLUR, prefs.glassBlurEnabled)
            .putFloat(KEY_SCRIM, prefs.scrimStrength)
            .putBoolean(KEY_AUTO_LAUNCH, prefs.autoLaunchSingleMatch)
            .putBoolean(KEY_AUTO_KB, prefs.autoOpenKeyboard)
            .putBoolean(KEY_AIRBRIDGE, prefs.showAirBridgePill)
            .putString(KEY_SORT_MODE, prefs.sortMode.id)
            .apply()
    }

    fun loadUsage(context: Context): Map<String, AppUsage> {
        val sp = context.getSharedPreferences(USAGE_PREFS, Context.MODE_PRIVATE)
        val out = HashMap<String, AppUsage>()
        for ((k, v) in sp.all) {
            val raw = v as? String ?: continue
            val parts = raw.split('|')
            if (parts.size == 2) {
                val c = parts[0].toIntOrNull() ?: 0
                val ts = parts[1].toLongOrNull() ?: 0L
                out[k] = AppUsage(c, ts)
            }
        }
        return out
    }

    fun recordLaunch(context: Context, key: String) {
        val sp = context.getSharedPreferences(USAGE_PREFS, Context.MODE_PRIVATE)
        val prevCount = sp.getString(key, null)?.substringBefore('|')?.toIntOrNull() ?: 0
        sp.edit().putString(key, "${prevCount + 1}|${System.currentTimeMillis()}").apply()
    }
}
