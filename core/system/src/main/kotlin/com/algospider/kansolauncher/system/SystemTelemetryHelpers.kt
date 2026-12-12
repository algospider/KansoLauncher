package com.algospider.kansolauncher.system

import android.Manifest
import android.app.WallpaperColors
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.NetworkKind
import java.util.Locale
import kotlin.math.roundToInt

/** Pure-query helpers for device telemetry, wallpaper contrast, storage, and permission checks. */
internal fun isPackageInstalled(context: Context, packageName: String): Boolean {
    return try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: Throwable) {
        false
    }
}

internal fun readBatteryFromManager(context: Context): Pair<Int, Boolean> {
    return try {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return 0 to false
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val charging = bm.isCharging
        pct to charging
    } catch (_: Throwable) {
        0 to false
    }
}

internal fun readBatteryFromIntent(context: Context, intent: Intent): Pair<Int, Boolean> {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
    } else {
        readBatteryFromManager(context).first
    }
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0)
    return pct to charging
}

internal fun readCurrentNetworkKind(connectivityManager: ConnectivityManager?): NetworkKind {
    val cm = connectivityManager ?: return NetworkKind.UNKNOWN
    return try {
        val active = cm.activeNetwork ?: return NetworkKind.OFFLINE
        val caps = cm.getNetworkCapabilities(active) ?: return NetworkKind.OFFLINE
        networkKindFromCapabilities(caps)
    } catch (_: SecurityException) {
        NetworkKind.UNKNOWN
    } catch (_: Throwable) {
        NetworkKind.UNKNOWN
    }
}

internal fun networkKindFromCapabilities(caps: NetworkCapabilities): NetworkKind {
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.CELLULAR
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetworkKind.UNKNOWN
        else -> NetworkKind.OFFLINE
    }
}

internal fun extractWallpaperColorInfo(colors: WallpaperColors?): Triple<Boolean, Int?, Int?> {
    if (colors == null) return Triple(false, null, null)
    val supportsDarkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
    } else {
        false
    }
    val primaryArgb = try {
        colors.primaryColor.toArgb()
    } catch (_: Throwable) {
        null
    }
    val secondaryArgb = try {
        colors.secondaryColor?.toArgb()
    } catch (_: Throwable) {
        null
    }
    return Triple(supportsDarkText, primaryArgb, secondaryArgb)
}

internal fun readInternalStorageStats(): Pair<Long, Long> {
    return try {
        val stat = StatFs(Environment.getDataDirectory().path)
        stat.availableBytes to stat.totalBytes
    } catch (_: Throwable) {
        0L to 0L
    }
}

internal fun formatStorageSize(bytes: Long): String {
    val gb = bytes.toDouble() / 1_000_000_000.0
    return when {
        gb >= 10.0 -> "%.0f GB".format(Locale.US, gb)
        gb >= 1.0 -> "%.1f GB".format(Locale.US, gb)
        else -> "%.0f MB".format(Locale.US, bytes.toDouble() / 1_000_000.0)
    }
}

internal fun checkAllFilesAccess(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            Environment.isExternalStorageManager()
        } catch (_: Throwable) {
            false
        }
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

internal fun checkIsDefaultHome(context: Context): Boolean {
    try {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            return rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
    } catch (_: Throwable) {
    }
    return try {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        resolved?.activityInfo?.packageName == context.packageName
    } catch (_: Throwable) {
        false
    }
}

internal fun buildDefaultHomeIntent(context: Context): Intent? {
    runCatching {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
        }
    }
    val settingsIntent = Intent(Settings.ACTION_HOME_SETTINGS)
    return if (settingsIntent.resolveActivity(context.packageManager) != null) settingsIntent else null
}

internal fun buildAllFilesAccessIntent(context: Context): Intent {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val pkgIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
            .setData("package:${context.packageName}".toUri())
        if (pkgIntent.resolveActivity(context.packageManager) != null) return pkgIntent
        val generalIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        if (generalIntent.resolveActivity(context.packageManager) != null) return generalIntent
    }
    return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData("package:${context.packageName}".toUri())
}

internal fun applyActivityWallpaperBlur(activity: android.app.Activity, blurPx: Int, maxBlurPx: Int = 64) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        val wm = activity.getSystemService(WindowManager::class.java)
        val supported = wm?.isCrossWindowBlurEnabled == true
        val density = activity.resources.displayMetrics.density
        val scaledRadius = if (supported && blurPx > 0) {
            (blurPx * density).roundToInt().coerceIn(0, maxBlurPx)
        } else {
            0
        }
        activity.window.setBackgroundBlurRadius(scaledRadius)
    }
}
