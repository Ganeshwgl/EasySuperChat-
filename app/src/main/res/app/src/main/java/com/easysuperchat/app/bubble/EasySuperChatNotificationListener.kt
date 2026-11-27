package com.easysuperchat.app.bubble

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class EasySuperChatNotificationListener : NotificationListenerService() {

    private var lastProcessedKey: String = ""

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val uniqueKey = "${sbn.key}_${sbn.postTime}"
        if (uniqueKey == lastProcessedKey) return
        lastProcessedKey = uniqueKey

        val packageName = sbn.packageName
        val extras = sbn.notification.extras
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        if (isSupportedMessagingApp(packageName) && text.isNotBlank()) {
            Log.d("EasySuperChat", "Incoming message from $packageName: $text")
        }
    }

    private fun isSupportedMessagingApp(pkg: String): Boolean {
        return pkg.contains("whatsapp") ||
               pkg.contains("telegram") ||
               pkg.contains("mms") ||
               pkg.contains("telecom")
    }
}
