package com.example.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.PriceWatcherDao
import com.example.data.local.PriceWatcherEntity
import com.example.data.local.TradeReceiptDao
import com.example.data.local.TradeReceiptEntity
import com.example.worker.PriceWatcherWorker
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class WatcherAndTradeRepository(
    private val context: Context,
    private val watcherDao: PriceWatcherDao,
    private val receiptDao: TradeReceiptDao
) {
    val allWatchers: Flow<List<PriceWatcherEntity>> = watcherDao.observeAllWatchers()
    val allReceipts: Flow<List<TradeReceiptEntity>> = receiptDao.observeReceipts()

    suspend fun createWatcher(entity: PriceWatcherEntity): Long {
        val id = watcherDao.insertWatcher(entity)
        scheduleBackgroundWatcherSync()
        return id
    }

    suspend fun toggleWatcher(id: Long, active: Boolean) {
        watcherDao.setWatcherActive(id, active)
    }

    suspend fun deleteWatcher(id: Long) {
        watcherDao.deleteWatcher(id)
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
