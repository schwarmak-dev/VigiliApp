package com.example.notifications

import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class VigiliaMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = Firebase.auth.currentUser?.uid ?: return
        val dbId = applicationContext.getString(R.string.firestore_database_id)
        serviceScope.launch {
            runCatching {
                FirebaseFirestore.getInstance(dbId)
                    .collection("users")
                    .document(uid)
                    .collection("fcmTokens")
                    .document(sanitizeTokenId(token))
                    .set(
                        mapOf(
                            "token" to token,
                            "platform" to "android",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }.onFailure { error ->
                Log.w(TAG, "No se pudo guardar token FCM: ${error.message}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title
            ?: data["title"]
            ?: "Vigilia"
        val body = message.notification?.body
            ?: data["body"]
            ?: "Tienes nueva actividad en Vigilia."
        val targetRoute = data["targetRoute"] ?: "notifications"
        val channelId = when (data["channelId"]) {
            VigiliaNotifier.CHANNEL_GROUPS -> VigiliaNotifier.CHANNEL_GROUPS
            VigiliaNotifier.CHANNEL_RITUALS -> VigiliaNotifier.CHANNEL_RITUALS
            else -> VigiliaNotifier.CHANNEL_DM
        }

        VigiliaNotifier.showNotification(
            context = applicationContext,
            notificationId = (message.messageId ?: "${title}_${System.currentTimeMillis()}").hashCode(),
            channelId = channelId,
            title = title,
            body = body,
            targetRoute = targetRoute
        )
    }

    companion object {
        private const val TAG = "VigiliaFCM"

        fun sanitizeTokenId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(256)
    }
}
