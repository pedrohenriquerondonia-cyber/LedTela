package com.example.ledtela

import android.graphics.Color
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotifService : NotificationListenerService() {

    // Cor do LED por app. Edite à vontade.
    private val cores = mapOf(
        "com.whatsapp" to Color.rgb(37, 211, 102),
        "org.telegram.messenger" to Color.rgb(42, 171, 238),
        "com.google.android.gm" to Color.rgb(234, 67, 53),
        "com.instagram.android" to Color.rgb(225, 48, 108),
        "com.samsung.android.messaging" to Color.rgb(255, 193, 7),
        "com.google.android.apps.messaging" to Color.rgb(255, 193, 7),
        "com.samsung.android.incallui" to Color.rgb(255, 82, 82)
    )

    override fun onListenerConnected() = refresh()
    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        val ativas = try { activeNotifications ?: emptyArray() } catch (e: Exception) { emptyArray() }
        val lista = ativas
            .filter { it.isClearable && it.packageName != packageName }
            .map { cores[it.packageName] ?: Color.WHITE }
            .distinct()
        LedState.set(lista)
    }
}
