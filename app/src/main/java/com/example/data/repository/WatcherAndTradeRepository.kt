package com.example.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.PriceWatcherDao
import com.example.data.local.PriceWatcherEntity
import com.example.data.local.StrategyOrderDao
import com.example.data.local.StrategyOrderEntity
import com.example.data.local.TradeReceiptDao
import com.example.data.local.TradeReceiptEntity
import com.example.worker.PriceWatcherWorker
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class WatcherAndTradeRepository(
    private val context: Context,
    private val watcherDao: PriceWatcherDao,
    private val strategyDao: StrategyOrderDao,
    private val receiptDao: TradeReceiptDao
) {
    val allWatchers: Flow<List<PriceWatcherEntity>> = watcherDao.observeAllWatchers()
    val allStrategies: Flow<List<StrategyOrderEntity>> = strategyDao.observeAllStrategies()
    val allReceipts: Flow<List<TradeReceiptEntity>> = receiptDao.observeReceipts()

    suspend fun createWatcher(entity: PriceWatcherEntity): Long {
        val id = watcherDao.insertWatcher(entity)
        scheduleBackgroundWatcherSync()
        return id
    }

    suspend fun getActiveWatchersSync(): List<PriceWatcherEntity> = watcherDao.getActiveWatchersSync()

    suspend fun updateWatcherCurrentPrice(id: Long, priceUsd: Double) {
        watcherDao.updateCurrentPrice(id, priceUsd)
    }

    suspend fun markWatcherTriggered(id: Long, priceUsd: Double) {
        watcherDao.markTriggered(id, System.currentTimeMillis(), priceUsd)
    }

    suspend fun toggleWatcher(id: Long, active: Boolean) {
        watcherDao.setWatcherActive(id, active)
    }

    suspend fun deleteWatcher(id: Long) {
        watcherDao.deleteWatcher(id)
    }

    suspend fun createStrategy(entity: StrategyOrderEntity): Long {
        val id = strategyDao.insertStrategy(entity)
        scheduleBackgroundWatcherSync()
        return id
    }

    suspend fun getActiveStrategiesSync(): List<StrategyOrderEntity> = strategyDao.getActiveStrategiesSync()

    suspend fun updateStrategyCurrentPrice(id: Long, priceUsd: Double) {
        strategyDao.updateCurrentPrice(id, priceUsd)
    }

    suspend fun markDcaTriggered(id: Long, nextRunAtMs: Long, priceUsd: Double) {
        strategyDao.markDcaTriggered(id, nextRunAtMs, priceUsd)
    }

    suspend fun markTakeProfitTriggered(id: Long, priceUsd: Double) {
        strategyDao.markTakeProfitTriggered(id, priceUsd)
    }

    suspend fun toggleStrategy(id: Long, active: Boolean) {
        strategyDao.setStrategyActive(id, active)
    }

    suspend fun deleteStrategy(id: Long) {
        strategyDao.deleteStrategy(id)
    }

    suspend fun recordReceipt(receipt: TradeReceiptEntity): Long {
        return receiptDao.insertReceipt(receipt)
    }

    fun scheduleBackgroundWatcherSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<PriceWatcherWorker>(
            15, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "coingecko_price_watchers",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
