package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.VoiceTraderDatabase
import com.example.data.repository.MarketRepository
import com.example.service.WatcherNotificationHelper

private const val TAG = "PriceWatcherWorker"
const val WATCHER_CHANNEL_ID = "voicetrader_watcher_alerts"

class PriceWatcherWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val db = VoiceTraderDatabase.getInstance(applicationContext)
            val watcherDao = db.priceWatcherDao()
            val strategyDao = db.strategyOrderDao()

            val activeWatchers = watcherDao.getActiveWatchersSync()
            val activeStrategies = strategyDao.getActiveStrategiesSync()
            if (activeWatchers.isEmpty() && activeStrategies.isEmpty()) {
                return Result.success()
            }

            val marketRepo = MarketRepository()
            val mints = (activeWatchers.map { it.targetMint } + activeStrategies.map { it.targetMint })
                .distinct()
                .filter { it.isNotBlank() }
                .joinToString(",")

            val onChainPrices = if (mints.isNotBlank()) {
                runCatching {
                    marketRepo.coinGeckoApi.getOnChainTokenPrices(mints).data?.attributes?.tokenPrices
                }.getOrNull().orEmpty()
            } else emptyMap()

            val solPrice = runCatching { marketRepo.fetchSimpleSolPriceUsd() }.getOrDefault(0.0)
            val nowMs = System.currentTimeMillis()

            for (watcher in activeWatchers) {
                val livePrice = onChainPrices[watcher.targetMint]?.toDoubleOrNull()
                    ?: if (watcher.targetSymbol.equals("SOL", ignoreCase = true)) solPrice else 0.0

                if (livePrice <= 0.0) continue
                watcherDao.updateCurrentPrice(watcher.id, livePrice)

                val triggered = when (watcher.triggerType) {
                    "ABOVE" -> livePrice >= watcher.targetPriceUsd
                    "BELOW", "DROP_PERCENT" -> livePrice <= watcher.targetPriceUsd
                    else -> false
                }

                if (triggered) {
                    watcherDao.markTriggered(watcher.id, nowMs, livePrice)
                    WatcherNotificationHelper.firePriceAlertNotification(
                        context = applicationContext,
                        notificationId = watcher.id.toInt() + 1000,
                        symbol = watcher.targetSymbol,
                        livePrice = livePrice,
                        amountUsd = watcher.amountUsd,
                        isAlertOnly = watcher.alertOnly
                    )
                }
            }

            for (strategy in activeStrategies) {
                val livePrice = onChainPrices[strategy.targetMint]?.toDoubleOrNull()
                    ?: if (strategy.targetSymbol.equals("SOL", ignoreCase = true)) solPrice else 0.0
                if (livePrice > 0.0) {
                    strategyDao.updateCurrentPrice(strategy.id, livePrice)
                }

                if (strategy.strategyType == "DCA" && nowMs >= strategy.nextRunAtMs) {
                    val nextRun = nowMs + strategy.intervalHours * 3_600_000L
                    strategyDao.markDcaTriggered(strategy.id, nextRun, livePrice.takeIf { it > 0.0 } ?: strategy.currentPriceUsd)
                    WatcherNotificationHelper.firePriceAlertNotification(
                        context = applicationContext,
                        notificationId = strategy.id.toInt() + 20_000,
                        symbol = strategy.targetSymbol,
                        livePrice = livePrice.takeIf { it > 0.0 } ?: strategy.currentPriceUsd,
                        amountUsd = strategy.amountUsd,
                        isAlertOnly = false,
                        customTitle = "Voice DCA Ready: $${strategy.amountUsd.toInt()} -> ${strategy.targetSymbol}",
                        customBody = "Your ${if (strategy.intervalHours <= 24) "daily" else "weekly"} DCA schedule is due. Tap to confirm via Seed Vault."
                    )
                } else if (strategy.strategyType == "TAKE_PROFIT" && livePrice > 0.0 && livePrice >= strategy.targetPriceUsd) {
                    strategyDao.markTakeProfitTriggered(strategy.id, livePrice)
                    WatcherNotificationHelper.firePriceAlertNotification(
                        context = applicationContext,
                        notificationId = strategy.id.toInt() + 30_000,
                        symbol = strategy.targetSymbol,
                        livePrice = livePrice,
                        amountUsd = strategy.amountUsd,
                        isAlertOnly = false,
                        customTitle = "Take-Profit Target Hit: ${strategy.targetSymbol} (+${strategy.targetGainPct.toInt()}%)",
                        customBody = "${strategy.targetSymbol} hit $${String.format("%.4f", livePrice)}. Tap to lock profit into USDC."
                    )
                }
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "PriceWatcherWorker error", e)
            Result.retry()
        }
    }
}
