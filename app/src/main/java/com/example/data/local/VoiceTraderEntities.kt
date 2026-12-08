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
    val isActive: Boolean = true,
    val triggeredAt: Long? = null,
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
