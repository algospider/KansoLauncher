package com.algospider.kansolauncher.system

import android.annotation.SuppressLint
import android.content.Context
import android.os.BatteryManager
import java.net.InetSocketAddress
import java.net.Socket

object SystemBridge {

    fun readBatteryPercent(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }

    fun probeAirBridgeAsync(onResult: (Boolean) -> Unit) {
        Thread {
            val live = try {
                Socket().use { s ->
                    s.connect(InetSocketAddress("127.0.0.1", 8787), 80)
                    true
                }
            } catch (_: Throwable) {
                false
            }
            onResult(live)
        }.start()
    }

    @SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context) {
        try {
            val sb = context.getSystemService("statusbar")
            val cls = Class.forName("android.app.StatusBarManager")
            cls.getMethod("expandNotificationsPanel").invoke(sb)
        } catch (_: Throwable) {
        }
    }
}
