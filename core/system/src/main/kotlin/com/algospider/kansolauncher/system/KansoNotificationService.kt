package com.algospider.kansolauncher.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.algospider.kansolauncher.domain.NotificationSummary
import com.algospider.kansolauncher.domain.notificationSummaryKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicLong

/** In-memory reactive store holding live profile-scoped notification counts while Listener Service is bound. */
internal object NotificationBadgeStore {
    private const val REBIND_COOLDOWN_MS = 30_000L

    private val _summaries = MutableStateFlow<Map<String, NotificationSummary>>(emptyMap())
    val summaries: StateFlow<Map<String, NotificationSummary>> = _summaries.asStateFlow()

    @Volatile
    private var serviceRef: WeakReference<KansoNotificationService>? = null

    private val lastRebindAttemptMs = AtomicLong(0L)

    fun attach(service: KansoNotificationService) {
        serviceRef = WeakReference(service)
        refreshFromService(service)
        MediaSessionBridge.attach(service.applicationContext)
    }

    fun detach(service: KansoNotificationService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
            _summaries.value = emptyMap()
            MediaSessionBridge.detach()
        }
    }

    fun ensureReboundIfGranted(context: Context) {
        val appCtx = context.applicationContext ?: context
        if (serviceRef?.get() != null) return
        if (!isAccessGranted(appCtx)) return
        val now = SystemClock.elapsedRealtime()
        val prev = lastRebindAttemptMs.get()
        if (now - prev < REBIND_COOLDOWN_MS) return
        if (!lastRebindAttemptMs.compareAndSet(prev, now)) return
        runCatching {
            NotificationListenerService.requestRebind(
                ComponentName(appCtx, KansoNotificationService::class.java)
            )
        }
    }

    fun refreshFromService(service: KansoNotificationService? = serviceRef?.get()) {
        val active = service?.let {
            runCatching { it.activeNotifications }.getOrNull()
        } ?: run {
            _summaries.value = emptyMap()
            return
        }
        val selfPkg = service.packageName
        val userManager = service.getSystemService(Context.USER_SERVICE) as? UserManager
        val myUser = Process.myUserHandle()
        val grouped = HashMap<String, Pair<Int, ArrayList<StatusBarNotification>>>()

        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            if (pkg == selfPkg) continue
            val notif = sbn.notification ?: continue
            val flags = notif.flags
            if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
            if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) continue
            if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            val profileId = resolveProfileId(sbn.user, myUser, userManager)
            val key = notificationSummaryKey(profileId, pkg)
            val bucket = grouped.getOrPut(key) { profileId to ArrayList(2) }
            bucket.second.add(sbn)
        }

        val mapped = HashMap<String, NotificationSummary>(grouped.size)
        for ((key, pair) in grouped) {
            val (profileId, items) = pair
            val latest = items.maxByOrNull { it.postTime } ?: continue
            val pkg = latest.packageName ?: continue
            val extras = latest.notification.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty().take(72)
            val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty().take(96)
            mapped[key] = NotificationSummary(
                packageName = pkg,
                count = items.size,
                latestTitle = title,
                latestText = text,
                postTimeMs = latest.postTime,
                profileId = profileId
            )
        }
        _summaries.value = mapped
    }

    fun clearPackage(packageName: String, profileId: Int = 0): Boolean {
        val service = serviceRef?.get() ?: return false
        val userManager = service.getSystemService(Context.USER_SERVICE) as? UserManager
        val myUser = Process.myUserHandle()
        return runCatching {
            val keys = service.activeNotifications
                ?.filter { sbn ->
                    sbn.packageName == packageName &&
                        resolveProfileId(sbn.user, myUser, userManager) == profileId
                }
                ?.mapNotNull { it.key }
                .orEmpty()
            if (keys.isEmpty()) return false
            keys.forEach { service.cancelNotification(it) }
            true
        }.getOrDefault(false)
    }

    fun isAccessGranted(context: Context): Boolean = runCatching {
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
    }.getOrDefault(false)

    fun createSettingsIntent(context: Context): Intent {
        val componentName = "${context.packageName}/${KansoNotificationService::class.java.name}"
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            putExtra(":settings:fragment_args_key", componentName)
        }
    }

    private fun resolveProfileId(user: UserHandle?, myUser: UserHandle, um: UserManager?): Int {
        if (user == null || user == myUser) return 0
        val serial = runCatching { um?.getSerialNumberForUser(user) }.getOrNull()
        return if (serial != null && serial > 0L) {
            serial.toInt()
        } else {
            val h = user.hashCode()
            if (h == 0) 1 else h
        }
    }
}

/** Optional Android NotificationListenerService powering notification badges and live MediaSession controls. */
class KansoNotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationBadgeStore.attach(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        NotificationBadgeStore.refreshFromService(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        NotificationBadgeStore.refreshFromService(this)
    }

    override fun onListenerDisconnected() {
        NotificationBadgeStore.detach(this)
        NotificationBadgeStore.ensureReboundIfGranted(applicationContext)
    }
}
