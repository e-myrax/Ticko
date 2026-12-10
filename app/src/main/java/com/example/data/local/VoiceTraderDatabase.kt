package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE price_watchers ADD COLUMN alertOnly INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS strategy_orders (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                strategyType TEXT NOT NULL,
                sourceSymbol TEXT NOT NULL,
                sourceMint TEXT NOT NULL,
                targetSymbol TEXT NOT NULL,
                targetMint TEXT NOT NULL,
                amountUsd REAL NOT NULL,
                intervalHours INTEGER NOT NULL,
                targetGainPct REAL NOT NULL,
                baselinePriceUsd REAL NOT NULL,
                targetPriceUsd REAL NOT NULL,
                currentPriceUsd REAL NOT NULL,
                nextRunAtMs INTEGER NOT NULL,
                executedCount INTEGER NOT NULL,
                isActive INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [PriceWatcherEntity::class, StrategyOrderEntity::class, TradeReceiptEntity::class],
    version = 2,
    exportSchema = false
)
abstract class VoiceTraderDatabase : RoomDatabase() {
    abstract fun priceWatcherDao(): PriceWatcherDao
    abstract fun strategyOrderDao(): StrategyOrderDao
    abstract fun tradeReceiptDao(): TradeReceiptDao

    companion object {
        @Volatile
        private var INSTANCE: VoiceTraderDatabase? = null

        fun getInstance(context: Context): VoiceTraderDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoiceTraderDatabase::class.java,
                    "voicetrader_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
