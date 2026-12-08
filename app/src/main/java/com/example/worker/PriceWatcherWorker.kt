package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.VoiceTraderDatabase
import com.example.data.repository.MarketRepository

private const val TAG = "PriceWatcherWorker"
const val WATCHER_CHANNEL_ID = "voicetrader_watcher_alerts"

class PriceWatcherWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = VoiceTraderDatabase.getInstance(applicationContext)
            val dao = db.priceWatcherDao()
            val activeWatchers = dao.getActiveWatchersSync()
            if (activeWatchers.isEmpty()) return Result.success()

            val marketRepo = MarketRepository()
            val mints = activeWatchers.map { it.targetMint }.distinct().joinToString(",")
            val onChainPrices = runCatching {
                marketRepo.coinGeckoApi.getOnChainTokenPrices(mints).data?.attributes?.tokenPrices
            }.getOrNull().orEmpty()

            for (watcher in activeWatchers) {
                val livePrice = onChainPrices[watcher.targetMint]?.toDoubleOrNull()
                    ?: if (watcher.targetSymbol.equals("SOL", ignoreCase = true)) {
                        marketRepo.fetchSimpleSolPriceUsd()
                    } else {
                        0.0
                    }

                if (livePrice <= 0.0) continue
                dao.updateCurrentPrice(watcher.id, livePrice)

                val triggered = when (watcher.triggerType) {
                    "ABOVE" -> livePrice >= watcher.targetPriceUsd
                    "BELOW", "DROP_PERCENT" -> livePrice <= watcher.targetPriceUsd
                    else -> false
                }

                if (triggered) {
                    dao.markTriggered(watcher.id, System.currentTimeMillis(), livePrice)
                    fireTriggeredNotification(
                        watcherId = watcher.id,
                        symbol = watcher.targetSymbol,
                        livePrice = livePrice,
                        amountUsd = watcher.amountUsd
                    )
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "PriceWatcherWorker error", e)
            Result.retry()
        }
    }

    private fun fireTriggeredNotification(
        watcherId: Long,
        symbol: String,
        livePrice: Double,
        amountUsd: Double
    ) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                WATCHER_CHANNEL_ID,
                "CoinGecko Price Watchers",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when conditional voice watchers hit target CoinGecko prices"
            }
            manager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("voicetrader://trade?symbol=$symbol&amountUsd=$amountUsd&watcherId=$watcherId"),
            applicationContext,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            watcherId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedPrice = if (livePrice < 0.01) String.format("%.6f", livePrice) else String.format("%.2f", livePrice)
        val notification = NotificationCompat.Builder(applicationContext, WATCHER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mic_tile)
            .setContentTitle("CoinGecko Alert: $symbol reached $$formattedPrice")
            .setContentText("Tap to authorize $${amountUsd.toInt()} swap via Seed Vault / MWA.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(watcherId.toInt() + 1000, notification)
    }
}
