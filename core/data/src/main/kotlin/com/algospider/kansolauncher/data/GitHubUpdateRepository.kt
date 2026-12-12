package com.algospider.kansolauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.AppReleaseInfo
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.domain.UpdateChecker
import com.algospider.kansolauncher.domain.UpdateGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class GitHubUpdateRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : UpdateGateway {

    private val appContext: Context = context.applicationContext ?: context
    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    override val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    override val currentVersionName: String = readInstalledVersionName(appContext)

    private var activeJob: Job? = null
    private var cachedRelease: AppReleaseInfo? = null

    override fun checkForUpdates() {
        if (_updateState.value is UpdateCheckState.Checking) {
            return
        }
        activeJob?.cancel()
        _updateState.value = UpdateCheckState.Checking
        activeJob = scope.launch {
            try {
                val release = fetchLatestRelease()
                cachedRelease = release
                if (UpdateChecker.isNewerVersion(currentVersionName, release.versionName)) {
                    _updateState.value = UpdateCheckState.UpdateAvailable(release)
                } else {
                    _updateState.value = UpdateCheckState.UpToDate(currentVersionName)
                }
            } catch (t: Throwable) {
                val msg = t.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach GitHub releases"
                _updateState.value = UpdateCheckState.Error(msg)
            }
        }
    }

    override fun downloadAndInstallUpdate() {
        val current = _updateState.value
        val release = when (current) {
            is UpdateCheckState.UpdateAvailable -> current.release
            is UpdateCheckState.ReadyToInstall -> current.release
            else -> cachedRelease
        }
        val targetUrl = release?.apkDownloadUrl?.takeIf { it.startsWith("https://") }
            ?: release?.htmlUrl?.takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_URL
        openHttpsUrl(targetUrl)
    }

    override fun installReadyUpdate() {
        downloadAndInstallUpdate()
    }

    override fun openLatestReleasePage() {
        val url = cachedRelease?.htmlUrl?.takeIf { it.startsWith("https://") } ?: RELEASES_PAGE_URL
        openHttpsUrl(url)
    }

    override fun dismissUpdateState() {
        if (_updateState.value !is UpdateCheckState.Checking) {
            _updateState.value = UpdateCheckState.Idle
        }
    }

    private fun fetchLatestRelease(): AppReleaseInfo {
        val raw = fetchText(LATEST_RELEASE_API_URL, isGitHubApi = true)
            ?: throw IllegalStateException("GitHub returned an empty response")
        val json = JSONObject(raw)
        val tagName = json.optString("tag_name").trim()
        val versionName = UpdateChecker.normalizeVersion(tagName)
        if (versionName.isEmpty()) {
            throw IllegalStateException("Release version tag missing on GitHub")
        }
        val title = json.optString("name").trim().ifEmpty { tagName.ifEmpty { "v$versionName" } }
        val notes = json.optString("body").trim()
        val htmlUrl = json.optString("html_url").trim().ifEmpty { RELEASES_PAGE_URL }

        val assets = json.optJSONArray("assets")
        var preferredApkUrl: String? = null
        var fallbackApkUrl: String? = null
        var preferredApkSize = 0L
        var fallbackApkSize = 0L
        var sha256Url: String? = null

        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (!downloadUrl.startsWith("https://")) continue
                val lowerName = name.lowercase(Locale.US)
                when {
                    lowerName.endsWith(".apk") -> {
                        val size = asset.optLong("size", 0L).coerceAtLeast(0L)
                        if (lowerName.contains("release") || !lowerName.contains("debug")) {
                            if (preferredApkUrl == null) {
                                preferredApkUrl = downloadUrl
                                preferredApkSize = size
                            }
                        } else if (fallbackApkUrl == null) {
                            fallbackApkUrl = downloadUrl
                            fallbackApkSize = size
                        }
                    }
                    lowerName.endsWith(".sha256") -> {
                        if (sha256Url == null || lowerName.contains("apk")) {
                            sha256Url = downloadUrl
                        }
                    }
                }
            }
        }

        val resolvedApkUrl = preferredApkUrl ?: fallbackApkUrl
        val resolvedSize = if (preferredApkUrl != null) preferredApkSize else fallbackApkSize

        return AppReleaseInfo(
            tagName = tagName.ifEmpty { "v$versionName" },
            versionName = versionName,
            title = title,
            notes = notes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = resolvedApkUrl,
            apkSizeBytes = resolvedSize,
            sha256DownloadUrl = sha256Url
        )
    }

    private fun fetchText(urlString: String, isGitHubApi: Boolean = false): String? {
        require(urlString.startsWith("https://")) { "Only HTTPS update URLs are allowed" }
        val conn = URL(urlString).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 12_000
        conn.readTimeout = 20_000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "KansoLauncher/$currentVersionName (Android)")
        if (isGitHubApi) {
            conn.setRequestProperty("Accept", "application/vnd.github+json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                val hint = when (code) {
                    403 -> "GitHub API rate limit reached — open Releases page or retry shortly"
                    404 -> "No published GitHub release found yet"
                    else -> "GitHub check failed (HTTP $code)"
                }
                if (isGitHubApi) throw IllegalStateException(hint) else return null
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openHttpsUrl(urlString: String) {
        if (!urlString.startsWith("https://")) return
        try {
            appContext.startActivity(
                Intent(Intent.ACTION_VIEW, urlString.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {
        }
    }

    private companion object {
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/algospider/KansoLauncher/releases/latest"
        const val RELEASES_PAGE_URL =
            "https://github.com/algospider/KansoLauncher/releases/latest"

        fun readInstalledVersionName(context: Context): String {
            return try {
                val pm = context.packageManager
                val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, 0)
                }
                info.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "2.3.0"
            } catch (_: Throwable) {
                "2.3.0"
            }
        }
    }
}
