package com.parentguard.parent.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.parentguard.shared.network.ApiClient
import com.parentguard.shared.network.FcmRequest
import com.parentguard.shared.network.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ParentFcmService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val session = SessionManager(applicationContext)
        if (session.token != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    ApiClient.create(session).updateFcm(FcmRequest(token))
                } catch (_: Exception) {
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "PARENT GUARD"
        val body = message.notification?.body ?: message.data["body"] ?: "Новое событие безопасности"
        val isUrgent = message.data["eventType"] == "SOS"

        showNotification(title, body, isUrgent)
    }

    private fun showNotification(title: String, body: String, urgent: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        val channelId = if (urgent) "parent_sos_channel" else "parent_alerts_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                if (urgent) "SOS и экстренные сигналы" else "Уведомления PARENT",
                if (urgent) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
