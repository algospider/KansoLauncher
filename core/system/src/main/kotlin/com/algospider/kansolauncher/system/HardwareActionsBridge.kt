package com.algospider.kansolauncher.system

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.QuickCommandId
import java.net.URLEncoder

/** Executes hardware toggles, quick commands, and standard Android system intents. */
internal class HardwareActionsBridge(
    private val appContext: Context,
    private val cameraManager: CameraManager?,
    private val airBridgeProbe: AirBridgeProbe
) {

    @Volatile
    var flashCameraId: String? = null

    fun resolveFlashCameraId(): String? {
        val cm = cameraManager ?: return null
        return try {
            var fallbackId: String? = null
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) != true) continue
                if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallbackId == null) fallbackId = id
            }
            fallbackId
        } catch (_: Throwable) {
            null
        }
    }

    fun hasFlashUnit(cameraId: String): Boolean {
        val cm = cameraManager ?: return false
        return try {
            cm.getCameraCharacteristics(cameraId)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun setTorch(enabled: Boolean): Boolean {
        val cm = cameraManager ?: return false
        val camId = flashCameraId ?: resolveFlashCameraId()?.also { flashCameraId = it } ?: return false
        return try {
            cm.setTorchMode(camId, enabled)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openNotificationAccessSettings(): Boolean = startFirstResolvableActivity(
        appContext,
        NotificationBadgeStore.createSettingsIntent(appContext),
        Intent(Settings.ACTION_SETTINGS)
    )

    fun openWebSearch(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val url = "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
            startActivitySafely(appContext, Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: Throwable) {
            false
        }
    }

    fun openClockAlarms(): Boolean = startFirstResolvableActivity(
        appContext,
        Intent(AlarmClock.ACTION_SHOW_ALARMS),
        Intent(AlarmClock.ACTION_SHOW_TIMERS)
    )

    fun openCalendar(): Boolean {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, System.currentTimeMillis())
        val timeIntent = Intent(Intent.ACTION_VIEW, builder.build())
        val fallbackSelector = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR
        )
        return startFirstResolvableActivity(appContext, timeIntent, fallbackSelector)
    }

    fun executeCommand(
        id: QuickCommandId,
        currentTorchOn: Boolean,
        currentPrivateLocked: Boolean,
        onToggleTorch: () -> Boolean,
        onTorchUnavailable: () -> Unit,
        onTogglePrivateSpace: () -> Boolean,
        onToggleMediaPlayPause: () -> Boolean,
        onSkipMediaNext: () -> Boolean
    ): CommandExecResult {
        return when (id) {
            QuickCommandId.KANSO_SETTINGS -> CommandExecResult.OpenKansoSettings
            QuickCommandId.KANSO_GUIDE -> CommandExecResult.OpenKansoGuide
            QuickCommandId.DOCK_MANAGER -> CommandExecResult.OpenDockManager
            QuickCommandId.CHECK_UPDATES -> CommandExecResult.CheckForUpdates
            QuickCommandId.FINDER -> CommandExecResult.OpenFinder
            QuickCommandId.DEFAULT_HOME -> CommandExecResult.RequestDefaultHomeRole
            QuickCommandId.TORCH_TOGGLE -> {
                val camId = flashCameraId ?: resolveFlashCameraId()?.also { flashCameraId = it }
                if (camId == null) {
                    onTorchUnavailable()
                    CommandExecResult.Failed("Flashlight unavailable on this device")
                } else if (onToggleTorch()) {
                    CommandExecResult.ToggledTorch(!currentTorchOn)
                } else {
                    CommandExecResult.Failed("Flashlight is in use or unavailable")
                }
            }
            QuickCommandId.PRIVATE_SPACE_TOGGLE -> {
                if (onTogglePrivateSpace()) {
                    CommandExecResult.ToggledPrivateSpace(!currentPrivateLocked)
                } else {
                    CommandExecResult.Failed("Private Space requires Kanso as default Home on Android 15+")
                }
            }
            QuickCommandId.NOTIFICATION_ACCESS -> {
                if (openNotificationAccessSettings()) {
                    CommandExecResult.OpenedNotificationAccess
                } else {
                    CommandExecResult.Failed("Unable to open Notification Access settings")
                }
            }
            QuickCommandId.MEDIA_PLAY_PAUSE -> {
                if (onToggleMediaPlayPause()) CommandExecResult.Executed
                else CommandExecResult.Failed("No active media player")
            }
            QuickCommandId.MEDIA_NEXT -> {
                if (onSkipMediaNext()) CommandExecResult.Executed
                else CommandExecResult.Failed("Unable to skip track")
            }
            QuickCommandId.TIMER -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_SKIP_UI, false),
                    Intent(AlarmClock.ACTION_SHOW_TIMERS),
                    Intent(AlarmClock.ACTION_SHOW_ALARMS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("No clock app available")
            }
            QuickCommandId.WIFI -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
                    Intent(Settings.Panel.ACTION_WIFI),
                    Intent(Settings.ACTION_WIFI_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Wi-Fi settings")
            }
            QuickCommandId.BLUETOOTH -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Bluetooth settings")
            }
            QuickCommandId.VOLUME_PANEL -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Settings.Panel.ACTION_VOLUME),
                    Intent(Settings.ACTION_SOUND_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open sound controls")
            }
            QuickCommandId.DISPLAY -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Settings.ACTION_DISPLAY_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Display settings")
            }
            QuickCommandId.WALLPAPER -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Intent.ACTION_SET_WALLPAPER),
                    Intent(Settings.ACTION_DISPLAY_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("No wallpaper picker available")
            }
            QuickCommandId.BATTERY -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Battery settings")
            }
            QuickCommandId.STORAGE -> {
                val launched = startFirstResolvableActivity(
                    appContext,
                    Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
                    Intent(Settings.ACTION_MEMORY_CARD_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Storage settings")
            }
            QuickCommandId.ALARMS -> {
                if (openClockAlarms()) CommandExecResult.Executed else CommandExecResult.Failed("No clock app available")
            }
            QuickCommandId.SYSTEM_SETTINGS -> {
                if (startActivitySafely(appContext, Intent(Settings.ACTION_SETTINGS))) {
                    CommandExecResult.Executed
                } else {
                    CommandExecResult.Failed("Unable to open System Settings")
                }
            }
            QuickCommandId.AIRBRIDGE_SYNC -> {
                if (airBridgeProbe.openApp()) CommandExecResult.Executed else CommandExecResult.Failed("AirBridge is not installed")
            }
            QuickCommandId.AIRBRIDGE_FILES -> {
                if (airBridgeProbe.openFiles()) CommandExecResult.Executed else CommandExecResult.Failed("No compatible Files app available")
            }
        }
    }

    companion object {
        fun startFirstResolvableActivity(context: Context, vararg intents: Intent): Boolean {
            val pm = context.packageManager
            for (intent in intents) {
                val resolved = try {
                    intent.resolveActivity(pm) != null
                } catch (_: Throwable) {
                    false
                }
                if (resolved && startActivitySafely(context, intent)) {
                    return true
                }
            }
            return false
        }

        fun startActivitySafely(context: Context, intent: Intent): Boolean {
            return try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
