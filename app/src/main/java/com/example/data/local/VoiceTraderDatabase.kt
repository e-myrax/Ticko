package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PriceWatcherEntity::class, TradeReceiptEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VoiceTraderDatabase : RoomDatabase() {
    abstract fun priceWatcherDao(): PriceWatcherDao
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
                ).build().also { INSTANCE = it }
            }
        }
    }
}
