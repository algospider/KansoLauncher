package com.algospider.kansolauncher.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicReference

class KansoAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef.set(WeakReference(this))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        clearInstanceIfMatches()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        clearInstanceIfMatches()
        super.onDestroy()
    }

    private fun clearInstanceIfMatches() {
        val current = instanceRef.get()
        if (current?.get() === this) {
            instanceRef.compareAndSet(current, null)
        }
    }

    companion object {
        private val instanceRef = AtomicReference<WeakReference<KansoAccessibilityService>?>(null)

        fun isConnected(): Boolean = instanceRef.get()?.get() != null

        fun expandNotifications(): Boolean {
            val service = instanceRef.get()?.get() ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            } catch (_: Throwable) {
                false
            }
        }

        fun lockScreen(): Boolean {
            val service = instanceRef.get()?.get() ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } catch (_: Throwable) {
                false
            }
        }
    }
}
