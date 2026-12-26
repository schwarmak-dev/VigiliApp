package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AppNotificationItem
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.NotificationType

object VigiliaNotifier {
    const val EXTRA_NAV_ROUTE = "vigilia_extra_nav_route"

    const val CHANNEL_DM = "vigilia_direct_messages"
    const val CHANNEL_GROUPS = "vigilia_group_messages"
    const val CHANNEL_RITUALS = "vigilia_ritual_requests"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_DM,
                "Mensajes privados",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas cuando recibes un mensaje directo."
            },
            NotificationChannel(
                CHANNEL_GROUPS,
                "Mensajes de grupos",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Actividad nueva en tus grupos de Vigilia."
            },
            NotificationChannel(
                CHANNEL_RITUALS,
                "Solicitudes de rituales",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Nuevas solicitudes y cambios de estado en rituales."
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun shouldNotifyForType(type: NotificationType, prefs: NotificationPreferences): Boolean =
        when (type) {
            NotificationType.DM -> prefs.dmEnabled
            NotificationType.GROUP_MESSAGE -> prefs.groupsEnabled
            NotificationType.RITUAL_REQUEST, NotificationType.RITUAL_STATUS -> prefs.ritualsEnabled
            NotificationType.MODERATION -> true
        }

    fun channelForType(type: NotificationType): String =
        when (type) {
            NotificationType.DM -> CHANNEL_DM
            NotificationType.GROUP_MESSAGE -> CHANNEL_GROUPS
            NotificationType.RITUAL_REQUEST, NotificationType.RITUAL_STATUS -> CHANNEL_RITUALS
            NotificationType.MODERATION -> CHANNEL_RITUALS
        }

    fun showForAppNotification(
        context: Context,
        item: AppNotificationItem,
        prefs: NotificationPreferences
    ): Boolean {
        if (!shouldNotifyForType(item.type, prefs)) return false
        return showNotification(
            context = context,
            notificationId = item.id.hashCode(),
            channelId = channelForType(item.type),
            title = item.title,
            body = item.body,
            targetRoute = item.targetRoute
        )
    }

    fun sendTestNotification(context: Context): Boolean = showNotification(
        context = context,
        notificationId = 900_001,
        channelId = CHANNEL_DM,
        title = "Notificaciones activas en Vigilia",
        body = "Recibirás avisos cuando lleguen mensajes privados, actividad de grupos o solicitudes de rituales.",
        targetRoute = "notifications"
    )

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        targetRoute: String
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_ROUTE, targetRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_vigilia)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }
}
