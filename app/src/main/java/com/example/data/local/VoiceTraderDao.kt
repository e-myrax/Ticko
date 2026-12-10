package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceWatcherDao {
    @Query("SELECT * FROM price_watchers ORDER BY createdAt DESC")
    fun observeAllWatchers(): Flow<List<PriceWatcherEntity>>

    @Query("SELECT * FROM price_watchers WHERE isActive = 1")
    suspend fun getActiveWatchersSync(): List<PriceWatcherEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatcher(watcher: PriceWatcherEntity): Long

    @Query("UPDATE price_watchers SET currentPriceUsd = :priceUsd WHERE id = :id")
    suspend fun updateCurrentPrice(id: Long, priceUsd: Double)

    @Query("UPDATE price_watchers SET isActive = 0, triggeredAt = :triggeredAt, currentPriceUsd = :priceUsd WHERE id = :id")
    suspend fun markTriggered(id: Long, triggeredAt: Long, priceUsd: Double)

    @Query("UPDATE price_watchers SET isActive = :active WHERE id = :id")
    suspend fun setWatcherActive(id: Long, active: Boolean)

    @Query("DELETE FROM price_watchers WHERE id = :id")
    suspend fun deleteWatcher(id: Long)
}

@Dao
interface StrategyOrderDao {
    @Query("SELECT * FROM strategy_orders ORDER BY createdAt DESC")
    fun observeAllStrategies(): Flow<List<StrategyOrderEntity>>

    @Query("SELECT * FROM strategy_orders WHERE isActive = 1")
    suspend fun getActiveStrategiesSync(): List<StrategyOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrategy(strategy: StrategyOrderEntity): Long

    @Query("UPDATE strategy_orders SET currentPriceUsd = :priceUsd WHERE id = :id")
    suspend fun updateCurrentPrice(id: Long, priceUsd: Double)

    @Query("UPDATE strategy_orders SET executedCount = executedCount + 1, nextRunAtMs = :nextRunAtMs, currentPriceUsd = :priceUsd WHERE id = :id")
    suspend fun markDcaTriggered(id: Long, nextRunAtMs: Long, priceUsd: Double)

    @Query("UPDATE strategy_orders SET isActive = 0, executedCount = executedCount + 1, currentPriceUsd = :priceUsd WHERE id = :id")
    suspend fun markTakeProfitTriggered(id: Long, priceUsd: Double)

    @Query("UPDATE strategy_orders SET isActive = :active WHERE id = :id")
    suspend fun setStrategyActive(id: Long, active: Boolean)

    @Query("DELETE FROM strategy_orders WHERE id = :id")
    suspend fun deleteStrategy(id: Long)
}

@Dao
interface TradeReceiptDao {
    @Query("SELECT * FROM trade_receipts ORDER BY timestamp DESC")
    fun observeReceipts(): Flow<List<TradeReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: TradeReceiptEntity): Long

    @Query("DELETE FROM trade_receipts")
    suspend fun clearHistory()
}
