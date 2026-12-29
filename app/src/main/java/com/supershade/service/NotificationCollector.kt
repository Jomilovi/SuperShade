package com.supershade.service

import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.supershade.domain.notification.NotificationRepository
import org.koin.android.ext.android.inject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Listens for posted/removed notifications from the system and forwards them
 * to [NotificationRepository], which owns the authoritative in-memory list.
 *
 * The service must be enabled by the user via Settings → Notification Access.
 * Once connected, [onListenerConnected] replays all currently active notifications
 * so the shade starts fully populated.
 */
class NotificationCollector : NotificationListenerService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingCancellationChecks = ConcurrentHashMap.newKeySet<String>()

    // Las notificaciones se procesan fuera del hilo principal (un solo hilo, conserva el orden):
    // hacerlo en el principal congelaba el panel y provocaba "SuperShade no responde".
    private val worker = Executors.newSingleThreadExecutor()
    private val refreshQueued = AtomicBoolean(false)

    private fun inBackground(block: () -> Unit) {
        try {
            worker.execute {
                try {
                    block()
                } catch (error: Exception) {
                    Log.w("NotificationCollector", "Notification processing failed", error)
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {}
    }

    companion object {
        private const val TAG = "SuperShade/NLS"
        @Volatile var instance: NotificationCollector? = null
            private set
    }

    private val repository: NotificationRepository by inject()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        inBackground { repository.onNotificationPosted(sbn) }
    }

    /**
     * The 3-argument form carries why the notification went away (user dismiss, app cancel,
     * snooze, and so on). The Vault needs that to tell "the app withdrew this" apart from
     * "the user cleared it". Overriding this one means the shorter overloads aren't called.
     */
    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: RankingMap?,
        reason: Int,
    ) {
        pendingCancellationChecks.remove(sbn.key)
        inBackground { repository.onNotificationRemoved(sbn.key, reason) }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        repository.canceller = ::requestNotificationCancellation
        repository.snoozer = { key, durationMs ->
            try {
                snoozeNotification(key, durationMs)
            } catch (e: Exception) {
                android.util.Log.w(TAG, "snoozeNotification failed for $key", e)
            }
        }
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        instance = null
        mainHandler.removeCallbacksAndMessages(null)
        pendingCancellationChecks.clear()
        repository.clearPendingDismissals()
        repository.canceller = null
        repository.snoozer = null
    }

    private fun requestNotificationCancellation(key: String): Boolean {
        if (!pendingCancellationChecks.add(key)) return true
        return try {
            cancelNotification(key)
            mainHandler.postDelayed({ verifyNotificationCancellation(key, retry = 0) }, 350L)
            true
        } catch (error: Exception) {
            pendingCancellationChecks.remove(key)
            Log.w(TAG, "Could not dismiss notification", error)
            false
        }
    }

    private fun verifyNotificationCancellation(key: String, retry: Int) {
        if (key !in pendingCancellationChecks) return

        val activeNotificationsSnapshot = try {
            activeNotifications
        } catch (error: Exception) {
            Log.w("NotificationCollector", "Could not verify notification dismissal", error)
            null
        }

        if (activeNotificationsSnapshot == null) {
            if (retry == 0) {
                mainHandler.postDelayed({ verifyNotificationCancellation(key, retry = 1) }, 350L)
            } else {
                pendingCancellationChecks.remove(key)
                repository.releasePendingDismissal(key)
                repository.refresh()
            }
            return
        }

        val active = activeNotificationsSnapshot.firstOrNull { it.key == key }
        if (active == null) {
            pendingCancellationChecks.remove(key)
            repository.onNotificationRemoved(key, REASON_CANCEL)
            return
        }

        if (retry == 0) {
            try {
                cancelNotification(key)
            } catch (error: Exception) {
                Log.w("NotificationCollector", "Retrying notification dismissal failed", error)
            }
            mainHandler.postDelayed({ verifyNotificationCancellation(key, retry = 1) }, 350L)
        } else {
            pendingCancellationChecks.remove(key)
            repository.restoreFailedDismissal(active)
        }
    }

    fun refreshNotifications() {
        // Aperturas seguidas del panel comparten una sola recarga pendiente.
        if (!refreshQueued.compareAndSet(false, true)) return
        inBackground {
            refreshQueued.set(false)
            val current = activeNotifications ?: return@inBackground
            // Una recarga no es una notificación nueva: no debe mostrar avisos emergentes.
            current.forEach { repository.onNotificationPosted(it, showHeadsUp = false) }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
