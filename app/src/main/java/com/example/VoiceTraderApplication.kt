package com.example

import android.app.Application
import com.example.data.local.VoiceTraderDatabase
import com.example.data.remote.SolanaRpcClient
import com.example.data.repository.MarketRepository
import com.example.data.repository.WatcherAndTradeRepository
import com.example.data.security.SecurityEnclaveManager
import com.example.domain.ai.AiRepository
import com.example.domain.ai.GeminiAiRepository
import com.example.solana.SolanaWalletManager

class VoiceTraderApplication : Application() {

    lateinit var marketRepository: MarketRepository
        private set

    lateinit var securityEnclave: SecurityEnclaveManager
        private set

    lateinit var solanaRpcClient: SolanaRpcClient
        private set

    lateinit var walletManager: SolanaWalletManager
        private set

    lateinit var watcherAndTradeRepository: WatcherAndTradeRepository
        private set

    lateinit var aiRepository: AiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        marketRepository = MarketRepository()
        securityEnclave = SecurityEnclaveManager(this)
        solanaRpcClient = SolanaRpcClient(marketRepository.okHttpClient, marketRepository.gson)
        walletManager = SolanaWalletManager(this, securityEnclave, solanaRpcClient)
        val db = VoiceTraderDatabase.getInstance(this)
        watcherAndTradeRepository = WatcherAndTradeRepository(
            context = this,
            watcherDao = db.priceWatcherDao(),
            strategyDao = db.strategyOrderDao(),
            receiptDao = db.tradeReceiptDao()
        )
        aiRepository = GeminiAiRepository(marketRepository)
    }
}
