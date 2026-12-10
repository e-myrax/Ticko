package com.example.service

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
import com.example.MainActivity
import com.example.R

const val WATCHER_ALERT_CHANNEL_ID = "voicetrader_watcher_alerts"

object WatcherNotificationHelper {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                WATCHER_ALERT_CHANNEL_ID,
                "CoinGecko Price & Strategy Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications when voice price alerts, watchers, or DCA/TP rules trigger"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun firePriceAlertNotification(
        context: Context,
        notificationId: Int,
        symbol: String,
        livePrice: Double,
        amountUsd: Double,
        isAlertOnly: Boolean = false,
        customTitle: String? = null,
        customBody: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val formattedPrice = if (livePrice < 0.01) {
            String.format("%.6f", livePrice)
        } else {
            String.format("%.2f", livePrice)
        }

        val viewIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("voicetrader://trade?symbol=$symbol&amountUsd=$amountUsd&autoStage=${!isAlertOnly}"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val tapAmountUsd = if (amountUsd > 0.0) amountUsd else 10.0
        val stageSwapIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("voicetrader://trade?symbol=$symbol&amountUsd=$tapAmountUsd&autoStage=true"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val stagePendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 50_000,
            stageSwapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = customTitle ?: if (isAlertOnly) {
            "Price Alert: $symbol reached $$formattedPrice"
        } else {
            "CoinGecko Trigger: $symbol reached $$formattedPrice"
        }

        val body = customBody ?: if (isAlertOnly) {
            "Tap to inspect $symbol or use One-Tap Swap via Jupiter."
        } else {
            "Tap to review & authorize $${tapAmountUsd.toInt()} swap via Seed Vault / MWA."
        }

        val builder = NotificationCompat.Builder(context, WATCHER_ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic_tile)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_mic_tile,
                "One-Tap Swap ($${tapAmountUsd.toInt()})",
                stagePendingIntent
            )

        manager.notify(notificationId, builder.build())
    }
}
