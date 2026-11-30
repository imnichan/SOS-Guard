package com.example.sosguard.util

import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.example.sosguard.MainActivity
import com.example.sosguard.domain.model.EmergencyAlert
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val channelId = "sos_emergency_channel_v2"

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val name = "Emergencias SOS Críticas"
        val descriptionText = "Notificaciones de alta prioridad para contactos de respuesta"
        val importance = NotificationManager.IMPORTANCE_HIGH
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val channel = NotificationChannel(channelId, name, importance).apply {
            description = descriptionText
            enableVibration(true)
            setSound(sound, null)
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun showEmergencyNotification(alert: EmergencyAlert) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val title = "🚨 ALERTA SOS DE ${alert.senderName.uppercase()}"
        val latStr = String.format(Locale.getDefault(), "%.4f", alert.latitude)
        val lngStr = String.format(Locale.getDefault(), "%.4f", alert.longitude)
        val message = "${alert.message} • Ubicación: $latStr, $lngStr"

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(sound)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(alert.id.hashCode(), builder.build())
    }

    fun showEmergencyNotification(title: String, message: String, alertId: String) {
        val alert = EmergencyAlert(
            id = alertId,
            timestamp = System.currentTimeMillis(),
            latitude = 0.0,
            longitude = 0.0,
            mapsUrl = "",
            status = "ACTIVE",
            message = message,
            senderName = title,
            senderEmail = "",
            authorizedContactEmails = ""
        )
        showEmergencyNotification(alert)
    }

    fun showEmergencyNotification(title: String, message: String, notificationId: Int) {
        showEmergencyNotification(title, message, notificationId.toString())
    }
}
