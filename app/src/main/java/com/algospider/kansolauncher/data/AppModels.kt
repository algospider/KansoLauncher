package com.algospider.kansolauncher.data

import android.content.Context

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val sectionChar: Char
) {
    val key: String get() = "$packageName/$activityName"
}

enum class AppSortMode(val id: String, val label: String) {
    SMART("smart", "Smart"),
    ALPHA("alpha", "A-Z"),
    RECENT("recent", "Recent");

    companion object {
        fun fromId(id: String?): AppSortMode =
            entries.firstOrNull { it.id == id } ?: SMART
    }
}

data class AppUsage(
    val count: Int = 0,
    val lastLaunchMs: Long = 0L
)

data class QuickCommand(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val action: (Context) -> Unit
)

data class LauncherPrefs(
    val pinnedKeys: List<String> = emptyList(),
    val hiddenKeys: Set<String> = emptySet(),
    val amoledPureBlack: Boolean = false,
    val glassBlurEnabled: Boolean = true,
    val scrimStrength: Float = 0.62f,
    val autoLaunchSingleMatch: Boolean = false,
    val autoOpenKeyboard: Boolean = true,
    val showAirBridgePill: Boolean = true,
    val sortMode: AppSortMode = AppSortMode.SMART
)
