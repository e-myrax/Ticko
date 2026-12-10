package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "price_watchers")
data class PriceWatcherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceSymbol: String,
    val sourceMint: String,
    val targetSymbol: String,
    val targetMint: String,
    val amountUsd: Double,
    val triggerType: String, // "ABOVE", "BELOW", "DROP_PERCENT"
    val targetPriceUsd: Double,
    val baselinePriceUsd: Double,
    val currentPriceUsd: Double,
    val alertOnly: Boolean = false,
    val isActive: Boolean = true,
    val triggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "strategy_orders")
data class StrategyOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val strategyType: String, // "DCA" or "TAKE_PROFIT"
    val sourceSymbol: String,
    val sourceMint: String,
    val targetSymbol: String,
    val targetMint: String,
    val amountUsd: Double,
    val intervalHours: Int = 168, // DCA cadence (24=Daily, 168=Weekly)
    val targetGainPct: Double = 0.0, // Auto-Take-Profit gain target %
    val baselinePriceUsd: Double = 0.0,
    val targetPriceUsd: Double = 0.0,
    val currentPriceUsd: Double = 0.0,
    val nextRunAtMs: Long = System.currentTimeMillis(),
    val executedCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trade_receipts")
data class TradeReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val signature: String,
    val inputSymbol: String,
    val outputSymbol: String,
    val outputMint: String,
    val amountUsd: Double,
    val inputAmountFormatted: String,
    val outputAmountFormatted: String,
    val dexRoute: String,
    val status: String, // "CONFIRMED", "CANCELED", "FAILED"
    val timestamp: Long = System.currentTimeMillis()
)
