package com.algospider.kansolauncher.domain

import java.util.Locale

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long = 0L,
    val sha256DownloadUrl: String? = null
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckState
    data class Downloading(val progressPct: Int, val release: AppReleaseInfo) : UpdateCheckState
    data class ReadyToInstall(val apkPath: String, val release: AppReleaseInfo) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object UpdateChecker {

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')

    fun isNewerVersion(currentVersion: String, candidateVersion: String): Boolean {
        val currentParts = parseNumericParts(normalizeVersion(currentVersion))
        val candidateParts = parseNumericParts(normalizeVersion(candidateVersion))
        if (currentParts.isEmpty() || candidateParts.isEmpty()) return false

        val count = maxOf(currentParts.size, candidateParts.size)
        for (i in 0 until count) {
            val cur = currentParts.getOrElse(i) { 0 }
            val cand = candidateParts.getOrElse(i) { 0 }
            if (cand != cur) return cand > cur
        }
        return false
    }

    fun parseSha256Digest(raw: String): String? {
        val token = raw.trim().lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.lowercase(Locale.US)
            ?: return null
        return if (token.length == 64 && token.all { it in '0'..'9' || it in 'a'..'f' }) {
            token
        } else {
            null
        }
    }

    fun formatApkSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun parseNumericParts(normalized: String): List<Int> {
        if (normalized.isBlank()) return emptyList()
        return normalized.split('.').mapNotNull { part ->
            val digits = part.takeWhile { it.isDigit() }
            digits.toIntOrNull()
        }
    }
}
