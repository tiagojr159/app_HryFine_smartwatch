package com.openwatch.connect.data.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class WatchNotificationListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()

        if (packageName in SUPPORTED_PACKAGES) {
            // Ponto de integração: encaminhar para o Repository quando houver characteristic
            // de escrita configurada para o relógio conectado.
            Log.d("OpenWatchNotification", "$packageName | $title | $text")
        }
    }

    companion object {
        private val SUPPORTED_PACKAGES = setOf(
            "com.whatsapp",
            "org.telegram.messenger",
            "com.google.android.apps.messaging",
            "com.android.dialer"
        )
    }
}
