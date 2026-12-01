package com.example.notifblocker

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Watches every notification and hides the ones in the
 * "Important developer messages" category (the one that holds
 * "Wireless debugging connected").
 *
 * Debug tip: run `adb logcat -s NotifBlocker` to see the package and
 * category of every notification the service sees. No notification text
 * is logged.
 */
class BlockerService : NotificationListenerService() {

    companion object {
        private const val TAG = "NotifBlocker"
        private const val TARGET_CHANNEL_ID = "DEVELOPER_IMPORTANT"
        private const val TARGET_CHANNEL_NAME = "Important developer messages"
        private const val SNOOZE_MS = 24L * 60 * 60 * 1000 // 24 hours
    }

    // Clean up anything already showing when the service starts.
    override fun onListenerConnected() {
        try {
            activeNotifications?.forEach { handle(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read active notifications", e)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        handle(sbn)
    }

    private fun handle(sbn: StatusBarNotification) {
        val channelId: String? = sbn.notification.channelId
        val channelName: String? = channelNameFor(sbn.key)
        Log.d(TAG, "seen pkg=${sbn.packageName} channelId=$channelId channelName=$channelName")

        val isTarget = channelId == TARGET_CHANNEL_ID ||
            channelName.equals(TARGET_CHANNEL_NAME, ignoreCase = true)
        if (!isTarget) return

        Log.d(TAG, "hiding ${sbn.key}")

        // Attempt 1: dismiss it.
        try {
            cancelNotification(sbn.key)
        } catch (e: Exception) {
            Log.w(TAG, "cancel failed", e)
        }

        // Attempt 2: snooze it. This can hide notifications that
        // "dismiss" refuses to remove (ongoing ones). If the notification
        // is already gone, this does nothing.
        try {
            snoozeNotification(sbn.key, SNOOZE_MS)
        } catch (e: Exception) {
            Log.w(TAG, "snooze failed", e)
        }
    }

    private fun channelNameFor(key: String): String? {
        val ranking = Ranking()
        return if (currentRanking?.getRanking(key, ranking) == true) {
            ranking.channel?.name?.toString()
        } else {
            null
        }
    }
}
