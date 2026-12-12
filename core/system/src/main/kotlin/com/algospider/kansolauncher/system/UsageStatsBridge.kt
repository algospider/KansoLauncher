package com.algospider.kansolauncher.system

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.UsageStatsGateway

/** Reads OS app usage access state and recent foreground usage aggregates. */
internal class UsageStatsBridge(context: Context) : UsageStatsGateway {

    private val appContext: Context = context.applicationContext ?: context

    override fun hasUsageAccess(): Boolean {
        return try {
            val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
            if (mode == AppOpsManager.MODE_DEFAULT) {
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.PACKAGE_USAGE_STATS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                mode == AppOpsManager.MODE_ALLOWED
            }
        } catch (_: Throwable) {
            false
        }
    }

    override fun queryRecentPackageUsage(windowMs: Long): Map<String, AppUsage> {
        if (!hasUsageAccess()) return emptyMap()
        val usm = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()
        val endMs = System.currentTimeMillis()
        val startMs = (endMs - windowMs.coerceAtLeast(0L)).coerceAtLeast(0L)

        val fgByPkg = HashMap<String, Long>()
        val lastUsedByPkg = HashMap<String, Long>()

        try {
            val daily = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs)
            if (!daily.isNullOrEmpty()) {
                for (stat in daily) {
                    val pkg = stat.packageName ?: continue
                    val fg = stat.totalTimeInForeground.coerceAtLeast(0L)
                    val lu = stat.lastTimeUsed.coerceAtLeast(0L)
                    if (fg <= 0L && lu <= startMs) continue
                    fgByPkg[pkg] = (fgByPkg[pkg] ?: 0L) + fg
                    val prevLu = lastUsedByPkg[pkg] ?: 0L
                    if (lu > prevLu) lastUsedByPkg[pkg] = lu
                }
            }
        } catch (_: Throwable) {
        }

        if (fgByPkg.isEmpty() && lastUsedByPkg.isEmpty()) {
            try {
                val aggregated = usm.queryAndAggregateUsageStats(startMs, endMs)
                for ((pkg, stat) in aggregated) {
                    val fg = stat.totalTimeInForeground.coerceAtLeast(0L)
                    val lu = stat.lastTimeUsed.coerceAtLeast(0L)
                    if (fg <= 0L && lu <= startMs) continue
                    fgByPkg[pkg] = fg
                    lastUsedByPkg[pkg] = lu
                }
            } catch (_: Throwable) {
            }
        }

        if (fgByPkg.isEmpty() && lastUsedByPkg.isEmpty()) return emptyMap()
        val out = HashMap<String, AppUsage>(lastUsedByPkg.size + fgByPkg.size)
        for (pkg in lastUsedByPkg.keys + fgByPkg.keys) {
            out[SearchEngine.packageUsageKey(pkg)] = AppUsage(
                osForegroundMs = fgByPkg[pkg] ?: 0L,
                osLastUsedMs = lastUsedByPkg[pkg] ?: 0L
            )
        }
        return out
    }

    fun createUsageAccessIntent(): Intent {
        val pkgIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .setData("package:${appContext.packageName}".toUri())
        if (pkgIntent.resolveActivity(appContext.packageManager) != null) {
            return pkgIntent
        }
        val generalIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        if (generalIntent.resolveActivity(appContext.packageManager) != null) {
            return generalIntent
        }
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData("package:${appContext.packageName}".toUri())
    }
}
