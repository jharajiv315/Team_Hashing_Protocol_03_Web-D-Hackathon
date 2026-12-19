package com.aegis.safety.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aegis.safety.MainActivity

/**
 * Posts a local Android notification simulating the outgoing/incoming emergency message
 * ("<Name> is not safe! Location: ...") for single-phone or 2-phone prototype demos.
 */
object AegisNotificationHelper {
    private const val CHANNEL_ID = "aegis_prototype_alerts"

    fun showPrototypeAlertNotification(
        context: Context,
        userName: String,
        recipientName: String,
        locationUrl: String,
        isDuress: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AEGIS Prototype Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Simulated emergency message preview notifications"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isDuress) {
            "AEGIS ALERT • $userName is NOT SAFE (Duress)"
        } else {
            "AEGIS ALERT • $userName is NOT SAFE"
        }
        val body = "To $recipientName: \"$userName is not safe. Location: $locationUrl\""

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        nm.notify(1001, notification)
    }
}
