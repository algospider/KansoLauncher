package com.algospider.kansolauncher.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.AirBridgeStatus
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/** Discovers, probes, and opens the optional AirBridge companion app over loopback. */
internal class AirBridgeProbe(private val appContext: Context) {

    fun isInstalled(): Boolean = isPackageInstalled(appContext, SystemBridge.AIRBRIDGE_PACKAGE)

    fun hasLocalNetworkPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 37) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            SystemBridge.PERMISSION_ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun probeSocketStatus(): AirBridgeStatus {
        return try {
            Socket().use { socket ->
                socket.connect(
                    InetSocketAddress(AIRBRIDGE_HOST, AIRBRIDGE_PORT),
                    AIRBRIDGE_PROBE_TIMEOUT_MS
                )
                AirBridgeStatus.LIVE
            }
        } catch (_: SecurityException) {
            AirBridgeStatus.PERMISSION_REQUIRED
        } catch (_: IOException) {
            AirBridgeStatus.OFF
        } catch (_: Exception) {
            AirBridgeStatus.OFF
        }
    }

    fun openApp(): Boolean {
        if (!isInstalled()) return false
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(SystemBridge.AIRBRIDGE_PACKAGE)
        if (launchIntent != null && HardwareActionsBridge.startActivitySafely(appContext, launchIntent)) {
            return true
        }
        val explicit = Intent().setComponent(
            ComponentName(SystemBridge.AIRBRIDGE_PACKAGE, "${SystemBridge.AIRBRIDGE_PACKAGE}.MainActivity")
        )
        return HardwareActionsBridge.startActivitySafely(appContext, explicit)
    }

    fun openFiles(): Boolean {
        val filesUri = AIRBRIDGE_FILES_URI.toUri()
        return HardwareActionsBridge.startFirstResolvableActivity(
            appContext,
            Intent(Intent.ACTION_VIEW, filesUri).setPackage(DOCUMENTS_UI_GOOGLE),
            Intent(Intent.ACTION_VIEW, filesUri).setPackage(DOCUMENTS_UI_AOSP),
            Intent(Intent.ACTION_VIEW, filesUri)
        ) || openApp()
    }

    companion object {
        private const val AIRBRIDGE_HOST = "127.0.0.1"
        private const val AIRBRIDGE_PORT = 8787
        private const val AIRBRIDGE_PROBE_TIMEOUT_MS = 120
        private const val AIRBRIDGE_FILES_URI = "content://com.algospider.airbridge.documents/root/mac_root"
        private const val DOCUMENTS_UI_GOOGLE = "com.google.android.documentsui"
        private const val DOCUMENTS_UI_AOSP = "com.android.documentsui"
    }
}
