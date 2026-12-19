package com.aegis.safety.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aegis.safety.MainActivity

/**
 * Handles both:
 * 1. Discreet confirmation on sender's phone: "Alert sent to <Friend Name>"
 * 2. High-priority incoming SOS alert on friend's phone with "OPEN LINK" button.
 */
object AegisNotificationHelper {
    private const val CHANNEL_ID = "aegis_prototype_alerts"

    private fun ensureChannel(context: Context): NotificationManager? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return null
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AEGIS Emergency Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Discreet confirmation and live incoming friend alerts"
            }
            nm.createNotificationChannel(channel)
        }
        return nm
    }

    fun showPrototypeAlertNotification(
        context: Context,
        recipientName: String,
        isDuress: Boolean
    ) {
        val nm = ensureChannel(context) ?: return
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val appPi = PendingIntent.getActivity(
            context,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val bodyText = if (isDuress) {
            "Alert sent to $recipientName (Silent)"
        } else {
            "Alert sent to $recipientName"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AEGIS")
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setAutoCancel(true)
            .setContentIntent(appPi)
            .build()

        nm.notify((System.currentTimeMillis() % 100000).toInt(), notification)
    }

    fun showIncomingFriendAlertNotification(
        context: Context,
        title: String,
        message: String,
        mapUrl: String
    ) {
        val nm = ensureChannel(context) ?: return
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val appPi = PendingIntent.getActivity(
            context,
            201,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(mapUrl))
        val mapPi = PendingIntent.getActivity(
            context,
            202,
            mapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .addAction(android.R.drawable.ic_menu_mylocation, "OPEN LINK", mapPi)
            .setAutoCancel(true)
            .setContentIntent(appPi)
            .build()

        nm.notify((System.currentTimeMillis() % 100000).toInt() + 500, notification)
    }
}
