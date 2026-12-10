package com.example.ui

import android.app.Application
import androidx.fragment.app.FragmentActivity
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VoiceTraderApplication
import com.example.data.local.PriceWatcherEntity
import com.example.data.local.StrategyOrderEntity
import com.example.data.local.TradeReceiptEntity
import com.example.data.repository.SolanaTokenRegistry
import com.example.domain.intelligence.SolanaTradingIntelligence
import com.example.domain.model.ConditionType
import com.example.domain.model.ConversationMessage
import com.example.domain.model.ConversationRole
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.InAppAlertEvent
import com.example.domain.model.IntentType
import com.example.domain.model.McpToolInfo
import com.example.domain.model.PortfolioHealthReport
import com.example.domain.model.SectorSummary
import com.example.domain.model.StagedSwapQuote
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.VoiceIntent
import com.example.domain.model.WalletSessionState
import com.example.domain.model.WhaleRadarEntry
import com.example.domain.nlp.IntentParser
import com.example.hardware.AudioVoicePipeline
import com.example.hardware.HapticFeedbackEngine
import com.example.hardware.NfcTradePayload
import com.example.hardware.SeekerSensorMonitor
import com.example.service.WatcherNotificationHelper
import com.example.solana.WalletTxOutcome
import com.example.widget.VoiceTraderGlanceWidget
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppScreen {
    WALLET_CONNECT_GATE,
    HOME,
    VOICE_ORB,
    CHAT_BOX,
    MARKETS,
    TOKEN_DETAIL,
    WATCHERS_ACTIVITY,
    WALLET_SETTINGS
}

data class VoiceTraderUiState(
    val activeScreen: AppScreen = AppScreen.HOME,
    val backStack: List<AppScreen> = emptyList(),
    val hasCheckedSavedSession: Boolean = false,
    val hasSkippedWalletGate: Boolean = false,
    val corePrices: List<TokenMarketSnapshot> = emptyList(),
    val trendingPools: List<TokenMarketSnapshot> = emptyList(),
    val selectedTokenDetail: TokenMarketSnapshot? = null,
    val isLoadingTokenDetail: Boolean = false,
    val sectorSummary: SectorSummary? = null,
    val mcpTools: List<McpToolInfo> = emptyList(),
    val mcpLastOutput: String? = null,
    val isLoadingMarkets: Boolean = false,
    val marketError: String? = null,
    val stagedSwap: StagedSwapQuote? = null,
    val isExecutionSheetOpen: Boolean = false,
    val countdownSeconds: Int = 3,
    val isCountdownComplete: Boolean = false,
    val isTxSigning: Boolean = false,
    val lastConfirmedSignature: String? = null,
    val scannedMintAddress: String? = null,
    val isScannerOpen: Boolean = false,
    val walletSession: WalletSessionState = WalletSessionState(),
    val guardrails: GuardrailConfig = GuardrailConfig(),
    val watchers: List<PriceWatcherEntity> = emptyList(),
    val strategies: List<StrategyOrderEntity> = emptyList(),
    val receipts: List<TradeReceiptEntity> = emptyList(),
    val whaleRadar: List<WhaleRadarEntry> = emptyList(),
    val portfolioHealth: PortfolioHealthReport? = null,
    val isLoadingPortfolio: Boolean = false,
    val activeAlertBanner: InAppAlertEvent? = null,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isWakeWordArmed: Boolean = false,
    val lastWakeWordHeard: String? = null,
    val isAiThinking: Boolean = false,
    val usingOnDeviceStt: Boolean = false,
    val audioAmplitude: Float = 0f,
    val partialTranscript: String = "",
    val voiceHintMessage: String? = null,
    val showVoiceInlineInput: Boolean = false,
    val statusHeadline: String = "Ask me anything or say a Solana trade",
    val spokenResponse: String = "",
    val activeAiModel: String? = null,
    val aiErrorMessage: String? = null,
    val conversation: List<ConversationMessage> = emptyList(),
    val lightGlassMode: Boolean = false,
    val isPrivacyFlipped: Boolean = false,
    val sunlightHighContrast: Boolean = false,
    val isPipMode: Boolean = false,
    val nfcStatusMessage: String = "Ready to tap phones to exchange trade intent.",
    val hasPostConnectAiConversation: Boolean = false
)

class VoiceTraderViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VoiceTraderApplication
    private val marketRepo = app.marketRepository
    private val rpcClient = app.solanaRpcClient
    private val walletManager = app.walletManager
    private val enclave = app.securityEnclave
    private val watcherRepo = app.watcherAndTradeRepository
    private val aiRepo = app.aiRepository

    val haptics = HapticFeedbackEngine(application)
    val voicePipeline = AudioVoicePipeline(application, haptics)
    val sensorMonitor = SeekerSensorMonitor(
        context = application,
        onShakeDetected = { cancelActiveSwap(fromShake = true) },
        onFlipMuteChanged = { flipped ->
            voicePipeline.isMutedByPrivacyShield = flipped
            if (flipped) voicePipeline.stopSpeaking()
            _mutableState.update { it.copy(isPrivacyFlipped = flipped) }
        }
    )

    private val _mutableState = MutableStateFlow(VoiceTraderUiState())
    private var countdownJob: Job? = null
    private var realtimeAlertJob: Job? = null
    private var pendingDeepLinkCommand: String? = null

    private val persistedDbFlow = combine(
        watcherRepo.allWatchers,
        watcherRepo.allStrategies,
        watcherRepo.allReceipts
    ) { watchers, strategies, receipts ->
        Triple(watchers, strategies, receipts)
    }

    val uiState: StateFlow<VoiceTraderUiState> = combine(
        _mutableState,
        walletManager.sessionState,
        enclave.guardrailsFlow,
        persistedDbFlow
    ) { base, wallet, guardrails, dbTuple ->
        haptics.soundCuesEnabled = guardrails.soundCuesEnabled
        base.copy(
            walletSession = wallet,
            guardrails = guardrails,
            watchers = dbTuple.first,
            strategies = dbTuple.second,
            receipts = dbTuple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VoiceTraderUiState()
    )

    init {
        viewModelScope.launch {
            walletManager.restoreSavedSession()
            val connected = walletManager.sessionState.value.isConnected
            _mutableState.update { state ->
                state.copy(
                    hasCheckedSavedSession = true,
                    activeScreen = if (connected) {
                        if (state.activeScreen == AppScreen.WALLET_CONNECT_GATE) AppScreen.HOME else state.activeScreen
                    } else {
                        AppScreen.WALLET_CONNECT_GATE
                    }
                )
            }
            if (connected) {
                syncWakeWordPipeline()
            }
        }
        viewModelScope.launch {
            voicePipeline.isListening.collect { listening ->
                _mutableState.update { it.copy(isListening = listening) }
            }
        }
        viewModelScope.launch {
            voicePipeline.isWakeWordArmed.collect { armed ->
                _mutableState.update { it.copy(isWakeWordArmed = armed) }
            }
        }
        viewModelScope.launch {
            voicePipeline.wakeWordDetectedFlow.collect { word ->
                if (!walletManager.sessionState.value.isConnected && !_mutableState.value.hasSkippedWalletGate) {
                    return@collect
                }
                _mutableState.update {
                    it.copy(
                        lastWakeWordHeard = word,
                        activeScreen = AppScreen.VOICE_ORB,
                        statusHeadline = "Wake word \"$word\" heard — listening..."
                    )
                }
            }
        }
        viewModelScope.launch {
            voicePipeline.isSpeaking.collect { speaking ->
                _mutableState.update { it.copy(isSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            voicePipeline.usingOnDeviceRecognizer.collect { onDevice ->
                _mutableState.update { it.copy(usingOnDeviceStt = onDevice) }
            }
        }
        viewModelScope.launch {
            voicePipeline.audioAmplitude.collect { amp ->
                _mutableState.update { it.copy(audioAmplitude = amp) }
            }
        }
        viewModelScope.launch {
            voicePipeline.partialTranscript.collect { text ->
                _mutableState.update { it.copy(partialTranscript = text) }
            }
        }
        viewModelScope.launch {
            voicePipeline.transcriptFlow.collect { finalTranscript ->
                if (walletManager.sessionState.value.isConnected || _mutableState.value.hasSkippedWalletGate) {
                    submitCommand(finalTranscript)
                } else {
                    _mutableState.update {
                        it.copy(
                            activeScreen = AppScreen.WALLET_CONNECT_GATE,
                            statusHeadline = "Connect your Solana wallet first to trade."
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            voicePipeline.speechErrors.collect { err ->
                // On simulator/emulator without live mic audio, automatically reveal typed fallback bar
                _mutableState.update {
                    it.copy(
                        statusHeadline = err,
                        voiceHintMessage = err,
                        showVoiceInlineInput = true
                    )
                }
            }
        }
        viewModelScope.launch {
            sensorMonitor.sunlightHighContrast.collect { sunlight ->
                _mutableState.update { it.copy(sunlightHighContrast = sunlight) }
            }
        }
        refreshMarketsAndMcp()
        startRealtimeWatcherLoop()
    }

    fun navigateTo(screen: AppScreen) {
        _mutableState.update { state ->
            if (state.activeScreen == screen) {
                state
            } else {
                val updatedStack = if (screen == AppScreen.HOME) {
                    emptyList()
                } else {
                    (state.backStack + state.activeScreen).takeLast(8)
                }
                state.copy(
                    activeScreen = screen,
                    backStack = updatedStack,
                    voiceHintMessage = if (screen != AppScreen.VOICE_ORB) null else state.voiceHintMessage
                )
            }
        }
    }

    fun navigateBack() {
        _mutableState.update { state ->
            if (state.backStack.isEmpty()) {
                state.copy(activeScreen = AppScreen.HOME)
            } else {
                val previous = state.backStack.last()
                state.copy(
                    activeScreen = previous,
                    backStack = state.backStack.dropLast(1)
                )
            }
        }
    }

    fun openVoiceStage(autoListen: Boolean = true) {
        if (!uiState.value.walletSession.isConnected && !uiState.value.hasSkippedWalletGate) {
            _mutableState.update {
                it.copy(
                    activeScreen = AppScreen.WALLET_CONNECT_GATE,
                    statusHeadline = "Connect your Solana wallet first to enter the Voice Agent."
                )
            }
            return
        }
        navigateTo(AppScreen.VOICE_ORB)
        if (autoListen) {
            startVoiceCapture()
        }
    }

    fun skipWalletGateForDev() {
        haptics.playListeningTick()
        _mutableState.update {
            it.copy(
                hasSkippedWalletGate = true,
                activeScreen = AppScreen.HOME,
                backStack = emptyList(),
                statusHeadline = "Dev Mode • Wallet gate skipped (connect anytime in Wallet tab)"
            )
        }
        syncWakeWordPipeline()
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            enclave.saveGuardrails(uiState.value.guardrails.copy(wakeWordEnabled = enabled))
            if (uiState.value.walletSession.isConnected || uiState.value.hasSkippedWalletGate) {
                voicePipeline.setContinuousWakeWordEnabled(enabled)
            } else {
                voicePipeline.setContinuousWakeWordEnabled(false)
            }
            if (enabled) haptics.playListeningTick()
        }
    }

    fun onAudioPermissionUpdated() {
        syncWakeWordPipeline()
    }

    private fun syncWakeWordPipeline() {
        val current = uiState.value
        val shouldArm = (current.walletSession.isConnected || current.hasSkippedWalletGate) &&
            current.guardrails.wakeWordEnabled
        voicePipeline.setContinuousWakeWordEnabled(shouldArm)
    }

    fun queueOrExecuteDeepLinkSwap(command: String) {
        if (uiState.value.walletSession.isConnected) {
            submitCommand(command, routeToChatIfFromHome = false)
        } else {
            pendingDeepLinkCommand = command
            _mutableState.update {
                it.copy(
                    activeScreen = AppScreen.WALLET_CONNECT_GATE,
                    statusHeadline = "Connect your Solana wallet to complete alert swap."
                )
            }
        }
    }

    fun closeVoiceOrChat() {
        voicePipeline.stopListening()
        voicePipeline.stopSpeaking()
        _mutableState.update {
            it.copy(
                activeScreen = AppScreen.HOME,
                backStack = emptyList(),
                voiceHintMessage = null
            )
        }
    }

    fun openChatBox() {
        voicePipeline.stopListening()
        navigateTo(AppScreen.CHAT_BOX)
    }

    fun pauseExecutionSheetForAiChat() {
        _mutableState.update { it.copy(isExecutionSheetOpen = false) }
        openChatBox()
        val current = uiState.value
        if (current.walletSession.isConnected && !current.hasPostConnectAiConversation && current.conversation.isEmpty()) {
            kickoffPostConnectConversation(current.walletSession)
        }
    }

    fun resumeExecutionSheet() {
        if (_mutableState.value.stagedSwap != null) {
            _mutableState.update { it.copy(isExecutionSheetOpen = true) }
        }
    }

    fun toggleVoiceInlineInput() {
        _mutableState.update { it.copy(showVoiceInlineInput = !it.showVoiceInlineInput) }
    }

    fun openTokenDetail(snapshot: TokenMarketSnapshot) {
        _mutableState.update {
            it.copy(
                selectedTokenDetail = snapshot,
                isLoadingTokenDetail = true
            )
        }
        navigateTo(AppScreen.TOKEN_DETAIL)
        viewModelScope.launch {
            val query = snapshot.mintAddress.ifBlank { snapshot.symbol }
            val enriched = runCatching { marketRepo.resolveAndVerifyToken(query) }.getOrNull()
            _mutableState.update { state ->
                val current = state.selectedTokenDetail
                val merged = if (enriched != null) {
                    enriched.copy(
                        imageUrl = enriched.imageUrl ?: current?.imageUrl,
                        priceUsd = if (enriched.priceUsd > 0.0) enriched.priceUsd else (current?.priceUsd ?: 0.0)
                    )
                } else {
                    current
                }
                state.copy(
                    selectedTokenDetail = merged,
                    isLoadingTokenDetail = false
                )
            }
        }
    }

    fun openTokenDetailByQuery(symbolOrMint: String) {
        val existing = (_mutableState.value.corePrices + _mutableState.value.trendingPools)
            .firstOrNull {
                it.symbol.equals(symbolOrMint, ignoreCase = true) ||
                    it.mintAddress.equals(symbolOrMint, ignoreCase = true)
            }
        if (existing != null) {
            openTokenDetail(existing)
            return
        }
        _mutableState.update { it.copy(isLoadingTokenDetail = true) }
        navigateTo(AppScreen.TOKEN_DETAIL)
        viewModelScope.launch {
            val resolved = runCatching { marketRepo.resolveAndVerifyToken(symbolOrMint) }.getOrNull()
            _mutableState.update {
                it.copy(
                    selectedTokenDetail = resolved,
                    isLoadingTokenDetail = false
                )
            }
        }
    }

    fun setScannerOpen(open: Boolean) {
        _mutableState.update { it.copy(isScannerOpen = open) }
    }

    fun setPipMode(inPip: Boolean) {
        _mutableState.update { it.copy(isPipMode = inPip) }
    }

    fun toggleGlassMode() {
        haptics.playListeningTick()
        _mutableState.update { it.copy(lightGlassMode = !it.lightGlassMode) }
    }

    fun clearConversation() {
        aiRepo.clearConversation()
        voicePipeline.stopSpeaking()
        _mutableState.update {
            it.copy(
                conversation = emptyList(),
                aiErrorMessage = null,
                statusHeadline = "Ask me anything or say a Solana trade",
                spokenResponse = "",
                partialTranscript = ""
            )
        }
    }

    fun stopSpeaking() {
        voicePipeline.stopSpeaking()
    }

    fun updateNfcStatus(msg: String) {
        _mutableState.update { it.copy(nfcStatusMessage = msg) }
    }

    fun startVoiceCapture() {
        _mutableState.update {
            it.copy(
                voiceHintMessage = null,
                statusHeadline = "VoiceTrader is listening..."
            )
        }
        voicePipeline.startListening()
    }

    fun stopVoiceCapture() {
        voicePipeline.stopListening()
    }

    fun refreshMarketsAndMcp() {
        viewModelScope.launch {
            _mutableState.update { it.copy(isLoadingMarkets = true, marketError = null) }
            val prices = runCatching { marketRepo.fetchCoreSolanaPrices() }.getOrElse { emptyList() }
            val pools = runCatching { marketRepo.fetchTrendingSolanaPools() }.getOrElse { emptyList() }
            val tools = runCatching { marketRepo.fetchMcpTools() }.getOrElse { emptyList() }
            val radar = SolanaTradingIntelligence.buildWhaleMomentumRadar(
                pools = pools,
                guardrails = uiState.value.guardrails
            )
            val error = if (prices.isEmpty() && pools.isEmpty()) {
                "Unable to reach CoinGecko API. Check network connectivity."
            } else null

            _mutableState.update {
                it.copy(
                    corePrices = prices,
                    trendingPools = pools,
                    whaleRadar = radar,
                    mcpTools = tools,
                    isLoadingMarkets = false,
                    marketError = error
                )
            }
            if (uiState.value.walletSession.isConnected) {
                refreshPortfolioHealth()
            }
        }
    }

    private fun startRealtimeWatcherLoop() {
        realtimeAlertJob?.cancel()
        realtimeAlertJob = viewModelScope.launch {
            while (true) {
                delay(15_000L)
                runCatching { evaluateLiveWatchersAndStrategies() }
            }
        }
    }

    private suspend fun evaluateLiveWatchersAndStrategies() {
        val activeWatchers = watcherRepo.getActiveWatchersSync()
        val activeStrategies = watcherRepo.getActiveStrategiesSync()
        if (activeWatchers.isEmpty() && activeStrategies.isEmpty()) return

        val mints = (activeWatchers.map { it.targetMint } + activeStrategies.map { it.targetMint })
            .distinct()
            .filter { it.isNotBlank() }
            .joinToString(",")

        val onChainPrices = if (mints.isNotBlank()) {
            runCatching {
                marketRepo.coinGeckoApi.getOnChainTokenPrices(mints).data?.attributes?.tokenPrices
            }.getOrNull().orEmpty()
        } else emptyMap()

        val coreSolPrice = runCatching { marketRepo.fetchSimpleSolPriceUsd() }.getOrDefault(0.0)
        val nowMs = System.currentTimeMillis()

        for (watcher in activeWatchers) {
            val livePrice = onChainPrices[watcher.targetMint]?.toDoubleOrNull()
                ?: _mutableState.value.corePrices.firstOrNull {
                    it.symbol.equals(watcher.targetSymbol, ignoreCase = true)
                }?.priceUsd?.takeIf { it > 0.0 }
                ?: if (watcher.targetSymbol.equals("SOL", ignoreCase = true)) coreSolPrice else 0.0

            if (livePrice <= 0.0) continue
            watcherRepo.updateWatcherCurrentPrice(watcher.id, livePrice)

            val triggered = when (watcher.triggerType) {
                "ABOVE" -> livePrice >= watcher.targetPriceUsd
                "BELOW", "DROP_PERCENT" -> livePrice <= watcher.targetPriceUsd
                else -> false
            }

            if (triggered) {
                watcherRepo.markWatcherTriggered(watcher.id, livePrice)
                haptics.playAlertTriggered()
                val title = if (watcher.alertOnly) {
                    "Price Alert: ${watcher.targetSymbol} hit $${formatPrice(livePrice)}"
                } else {
                    "Watcher Triggered: ${watcher.targetSymbol} at $${formatPrice(livePrice)}"
                }
                val subtitle = if (watcher.alertOnly) {
                    "Target $${formatPrice(watcher.targetPriceUsd)} reached — tap to inspect or trade."
                } else {
                    "Tap to stage $${watcher.amountUsd.toInt()} Jupiter swap into ${watcher.targetSymbol}."
                }
                _mutableState.update {
                    it.copy(
                        activeAlertBanner = InAppAlertEvent(
                            id = "watcher_${watcher.id}_$nowMs",
                            title = title,
                            subtitle = subtitle,
                            symbol = watcher.targetSymbol,
                            amountUsd = watcher.amountUsd,
                            livePriceUsd = livePrice,
                            isAlertOnly = watcher.alertOnly
                        )
                    )
                }
                WatcherNotificationHelper.firePriceAlertNotification(
                    context = app,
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
                ?: _mutableState.value.corePrices.firstOrNull {
                    it.symbol.equals(strategy.targetSymbol, ignoreCase = true)
                }?.priceUsd?.takeIf { it > 0.0 }
                ?: if (strategy.targetSymbol.equals("SOL", ignoreCase = true)) coreSolPrice else 0.0
            if (livePrice > 0.0) {
                watcherRepo.updateStrategyCurrentPrice(strategy.id, livePrice)
            }

            if (strategy.strategyType == "DCA" && nowMs >= strategy.nextRunAtMs) {
                val nextRun = nowMs + strategy.intervalHours * 3_600_000L
                val refPrice = livePrice.takeIf { it > 0.0 } ?: strategy.currentPriceUsd
                watcherRepo.markDcaTriggered(strategy.id, nextRun, refPrice)
                haptics.playAlertTriggered()
                _mutableState.update {
                    it.copy(
                        activeAlertBanner = InAppAlertEvent(
                            id = "dca_${strategy.id}_$nowMs",
                            title = "DCA Ready: $${strategy.amountUsd.toInt()} -> ${strategy.targetSymbol}",
                            subtitle = "Scheduled recurring buy is ready to stage on Jupiter.",
                            symbol = strategy.targetSymbol,
                            amountUsd = strategy.amountUsd,
                            livePriceUsd = refPrice,
                            isStrategyExecution = true
                        )
                    )
                }
                WatcherNotificationHelper.firePriceAlertNotification(
                    context = app,
                    notificationId = strategy.id.toInt() + 20_000,
                    symbol = strategy.targetSymbol,
                    livePrice = refPrice,
                    amountUsd = strategy.amountUsd,
                    customTitle = "DCA Ready: $${strategy.amountUsd.toInt()} -> ${strategy.targetSymbol}",
                    customBody = "Tap to review & confirm your recurring Jupiter swap."
                )
            } else if (strategy.strategyType == "TAKE_PROFIT" && livePrice > 0.0 && livePrice >= strategy.targetPriceUsd) {
                watcherRepo.markTakeProfitTriggered(strategy.id, livePrice)
                haptics.playAlertTriggered()
                _mutableState.update {
                    it.copy(
                        activeAlertBanner = InAppAlertEvent(
                            id = "tp_${strategy.id}_$nowMs",
                            title = "Take-Profit Hit: ${strategy.targetSymbol} (+${strategy.targetGainPct.toInt()}%)",
                            subtitle = "Reached $${formatPrice(livePrice)}. Tap to stage swap to USDC.",
                            symbol = strategy.targetSymbol,
                            amountUsd = strategy.amountUsd,
                            livePriceUsd = livePrice,
                            isStrategyExecution = true
                        )
                    )
                }
                WatcherNotificationHelper.firePriceAlertNotification(
                    context = app,
                    notificationId = strategy.id.toInt() + 30_000,
                    symbol = strategy.targetSymbol,
                    livePrice = livePrice,
                    amountUsd = strategy.amountUsd,
                    customTitle = "Take-Profit Triggered: ${strategy.targetSymbol}",
                    customBody = "Price hit $${formatPrice(livePrice)}. Tap to secure profits into USDC."
                )
            }
        }
    }

    fun dismissAlertBanner() {
        haptics.playListeningTick()
        _mutableState.update { it.copy(activeAlertBanner = null) }
    }

    fun actOnAlertBanner(alert: InAppAlertEvent) {
        haptics.playQuoteLocked()
        _mutableState.update { it.copy(activeAlertBanner = null) }
        if (alert.isAlertOnly) {
            openTokenDetailByQuery(alert.symbol)
        } else {
            submitCommand("Buy $${alert.amountUsd.toInt()} of ${alert.symbol}", routeToChatIfFromHome = false)
        }
    }

    fun testAudioCue() {
        haptics.soundCuesEnabled = true
        haptics.playTransactionConfirmed()
        _mutableState.update { it.copy(statusHeadline = "Played Apple Glass confirmation chime.") }
    }

    fun setSoundCuesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            haptics.soundCuesEnabled = enabled
            enclave.saveGuardrails(uiState.value.guardrails.copy(soundCuesEnabled = enabled))
            if (enabled) haptics.playListeningTick()
        }
    }

    fun openPostConnectBriefingOrConnect(sender: ActivityResultSender) {
        val current = uiState.value
        if (!current.walletSession.isConnected) {
            connectWallet(sender)
            return
        }
        navigateTo(AppScreen.CHAT_BOX)
        if (!current.hasPostConnectAiConversation && current.conversation.isEmpty()) {
            kickoffPostConnectConversation(current.walletSession)
        }
    }

    fun connectWallet(sender: ActivityResultSender) {
        viewModelScope.launch {
            _mutableState.update {
                it.copy(statusHeadline = "Handshaking with Seeker / MWA wallet...")
            }
            val res = walletManager.connectWallet(sender)
            res.onSuccess { session ->
                haptics.playQuoteLocked()
                val wasOnGate = _mutableState.value.activeScreen == AppScreen.WALLET_CONNECT_GATE
                val stayInVoice = _mutableState.value.activeScreen == AppScreen.VOICE_ORB
                val pendingCmd = pendingDeepLinkCommand
                pendingDeepLinkCommand = null

                _mutableState.update {
                    it.copy(
                        hasPostConnectAiConversation = false,
                        hasCheckedSavedSession = true,
                        hasSkippedWalletGate = false,
                        activeScreen = when {
                            pendingCmd != null -> AppScreen.HOME
                            wasOnGate -> AppScreen.VOICE_ORB
                            stayInVoice -> AppScreen.VOICE_ORB
                            else -> AppScreen.CHAT_BOX
                        },
                        backStack = if (wasOnGate || pendingCmd != null) listOf(AppScreen.HOME) else it.backStack,
                        statusHeadline = "Connected to ${session.shortAddress} — say \"Hello\" or \"Ticko\" to trade!"
                    )
                }
                refreshPortfolioHealth(session.publicKeyBase58)
                voicePipeline.setContinuousWakeWordEnabled(uiState.value.guardrails.wakeWordEnabled)

                if (pendingCmd != null) {
                    submitCommand(pendingCmd, routeToChatIfFromHome = false)
                } else {
                    kickoffPostConnectConversation(session)
                }
            }.onFailure { err ->
                haptics.playGuardrailWarning()
                _mutableState.update {
                    it.copy(statusHeadline = err.localizedMessage ?: "Wallet connection failed.")
                }
            }
        }
    }

    private fun kickoffPostConnectConversation(session: WalletSessionState) {
        viewModelScope.launch {
            _mutableState.update {
                it.copy(
                    isAiThinking = true,
                    statusHeadline = "Ticko AI is preparing your Solana briefing..."
                )
            }
            val aiRes = aiRepo.initiatePostConnectMarketConversation(
                walletShortAddress = session.shortAddress,
                hasGenesisToken = session.hasGenesisToken
            )
            _mutableState.update {
                it.copy(
                    isAiThinking = false,
                    activeAiModel = aiRes.modelUsed ?: it.activeAiModel,
                    aiErrorMessage = aiRes.errorMessage
                )
            }
            if (aiRes.errorMessage == null && aiRes.summaryResponse.isNotBlank()) {
                appendConversation(
                    role = ConversationRole.ASSISTANT,
                    text = aiRes.summaryResponse,
                    suggestedToken = aiRes.suggestedToken,
                    modelTag = aiRes.modelUsed
                )
                _mutableState.update {
                    it.copy(
                        statusHeadline = aiRes.summaryResponse,
                        spokenResponse = aiRes.summaryResponse
                    )
                }
                voicePipeline.speak(aiRes.summaryResponse)
            } else {
                val errText = aiRes.errorMessage ?: "Say \"Hello\" or \"Ticko\" or type below to start trading."
                appendConversation(
                    role = ConversationRole.ASSISTANT,
                    text = errText,
                    isError = true
                )
                _mutableState.update { it.copy(statusHeadline = errText) }
            }
        }
    }

    fun disconnectWallet(sender: ActivityResultSender) {
        viewModelScope.launch {
            voicePipeline.setContinuousWakeWordEnabled(false)
            voicePipeline.stopListening()
            voicePipeline.stopSpeaking()
            walletManager.disconnect(sender)
            _mutableState.update {
                it.copy(
                    activeScreen = AppScreen.WALLET_CONNECT_GATE,
                    backStack = emptyList(),
                    hasPostConnectAiConversation = false,
                    hasSkippedWalletGate = false,
                    isWakeWordArmed = false,
                    statusHeadline = "Wallet disconnected. Connect to continue."
                )
            }
        }
    }

    private fun appendConversation(
        role: ConversationRole,
        text: String,
        suggestedToken: String? = null,
        modelTag: String? = null,
        isError: Boolean = false
    ) {
        if (text.isBlank()) return
        val entry = ConversationMessage(
            id = UUID.randomUUID().toString(),
            role = role,
            text = text,
            suggestedToken = suggestedToken,
            modelTag = modelTag,
            isError = isError
        )
        _mutableState.update { state ->
            state.copy(conversation = (state.conversation + entry).takeLast(30))
        }
    }

    fun submitCommand(rawText: String, routeToChatIfFromHome: Boolean = true) {
        val cleaned = rawText.trim()
        if (cleaned.isBlank()) return

        appendConversation(ConversationRole.USER, cleaned)
        val startedFromHome = _mutableState.value.activeScreen == AppScreen.HOME

        viewModelScope.launch {
            _mutableState.update {
                it.copy(
                    partialTranscript = cleaned,
                    statusHeadline = "Checking live CoinGecko data...",
                    aiErrorMessage = null,
                    voiceHintMessage = null
                )
            }

            val currentScanned = _mutableState.value.scannedMintAddress
            val fastIntent = IntentParser.parseFastPath(cleaned, currentScanned)
            var geminiSummary: String? = null
            var suggestedToken: String? = null
            var activeModelTag: String? = null

            val resolvedIntent = if (fastIntent != null) {
                fastIntent
            } else {
                if (startedFromHome && routeToChatIfFromHome) {
                    navigateTo(AppScreen.CHAT_BOX)
                }
                _mutableState.update {
                    it.copy(
                        isAiThinking = true,
                        statusHeadline = "Thinking with CoinGecko MCP..."
                    )
                }
                val aiRes = aiRepo.interpretNaturalLanguage(cleaned, currentScanned)
                geminiSummary = aiRes.summaryResponse.takeIf { it.isNotBlank() }
                suggestedToken = aiRes.suggestedToken
                activeModelTag = aiRes.modelUsed
                _mutableState.update { state ->
                    val connected = uiState.value.walletSession.isConnected
                    state.copy(
                        isAiThinking = false,
                        activeAiModel = aiRes.modelUsed ?: state.activeAiModel,
                        aiErrorMessage = aiRes.errorMessage,
                        mcpLastOutput = geminiSummary ?: state.mcpLastOutput,
                        hasPostConnectAiConversation = state.hasPostConnectAiConversation || (connected && aiRes.errorMessage == null)
                    )
                }
                if (aiRes.errorMessage != null && aiRes.intent == null) {
                    appendConversation(
                        role = ConversationRole.ASSISTANT,
                        text = aiRes.errorMessage,
                        isError = true
                    )
                    _mutableState.update {
                        it.copy(
                            statusHeadline = aiRes.errorMessage,
                            spokenResponse = aiRes.errorMessage
                        )
                    }
                    return@launch
                }
                aiRes.intent
            }

            if (resolvedIntent == null) {
                val msg = "Tell me what you're looking for or a token you'd like to swap."
                appendConversation(ConversationRole.ASSISTANT, msg)
                _mutableState.update { it.copy(statusHeadline = msg) }
                return@launch
            }

            val fromFastPath = fastIntent != null
            when (resolvedIntent.intentType) {
                IntentType.CONVERSE -> {
                    if (startedFromHome && routeToChatIfFromHome) navigateTo(AppScreen.CHAT_BOX)
                    val reply = geminiSummary
                        ?: "I'm ready to talk markets, analyze Solana pools, or stage a swap whenever you are."
                    appendConversation(
                        role = ConversationRole.ASSISTANT,
                        text = reply,
                        suggestedToken = suggestedToken,
                        modelTag = activeModelTag
                    )
                    _mutableState.update {
                        it.copy(statusHeadline = reply, spokenResponse = reply)
                    }
                    voicePipeline.speak(reply)
                }
                IntentType.CANCEL_TRADE -> cancelActiveSwap(fromShake = false)
                IntentType.OPEN_SCANNER -> {
                    val reply = "Opening the Solana QR & NFC scanner."
                    if (fromFastPath) aiRepo.recordExternalTurn(cleaned, reply)
                    appendConversation(ConversationRole.ASSISTANT, reply)
                    setScannerOpen(true)
                }
                IntentType.TRENDING_DISCOVERY -> {
                    if (startedFromHome && routeToChatIfFromHome) navigateTo(AppScreen.CHAT_BOX)
                    handleTrendingQuery(
                        userPrompt = cleaned,
                        preSynthesizedSummary = geminiSummary,
                        suggestedToken = suggestedToken,
                        modelTag = activeModelTag,
                        recordInHistory = fromFastPath
                    )
                }
                IntentType.SECTOR_INTELLIGENCE -> {
                    if (startedFromHome && routeToChatIfFromHome) navigateTo(AppScreen.CHAT_BOX)
                    handleSectorQuery(
                        userPrompt = cleaned,
                        sector = resolvedIntent.targetQuery,
                        preSynthesizedSummary = geminiSummary,
                        suggestedToken = suggestedToken,
                        modelTag = activeModelTag,
                        recordInHistory = fromFastPath
                    )
                }
                IntentType.PRICE_CHECK -> {
                    if (startedFromHome && routeToChatIfFromHome) navigateTo(AppScreen.CHAT_BOX)
                    handlePriceCheck(
                        userPrompt = cleaned,
                        queryOrMint = resolvedIntent.resolvedMint ?: resolvedIntent.targetQuery,
                        preSynthesizedSummary = geminiSummary,
                        suggestedToken = suggestedToken,
                        modelTag = activeModelTag,
                        recordInHistory = fromFastPath
                    )
                }
                IntentType.CREATE_WATCHER -> handleCreateWatcher(
                    userPrompt = cleaned,
                    intent = resolvedIntent,
                    preSynthesizedSummary = geminiSummary,
                    modelTag = activeModelTag,
                    recordInHistory = fromFastPath
                )
                IntentType.CREATE_STRATEGY -> handleCreateStrategy(
                    userPrompt = cleaned,
                    intent = resolvedIntent,
                    preSynthesizedSummary = geminiSummary,
                    modelTag = activeModelTag,
                    recordInHistory = fromFastPath
                )
                IntentType.PORTFOLIO_HEALTH -> handlePortfolioHealthVoice(
                    userPrompt = cleaned,
                    preSynthesizedSummary = geminiSummary,
                    modelTag = activeModelTag,
                    recordInHistory = fromFastPath
                )
                IntentType.MCP_QUERY -> {
                    if (startedFromHome && routeToChatIfFromHome) navigateTo(AppScreen.CHAT_BOX)
                    handleMcpQuery(
                        userPrompt = cleaned,
                        query = resolvedIntent.targetQuery.ifBlank { cleaned },
                        preSynthesizedSummary = geminiSummary,
                        suggestedToken = suggestedToken,
                        modelTag = activeModelTag,
                        recordInHistory = fromFastPath
                    )
                }
                IntentType.EXECUTE_SWAP -> handleStageSwap(
                    userPrompt = cleaned,
                    intent = resolvedIntent,
                    preSynthesizedSummary = geminiSummary,
                    modelTag = activeModelTag,
                    recordInHistory = fromFastPath
                )
            }
        }
    }

    private suspend fun handleTrendingQuery(
        userPrompt: String,
        preSynthesizedSummary: String? = null,
        suggestedToken: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val pools = marketRepo.fetchTrendingSolanaPools()
        _mutableState.update { it.copy(trendingPools = pools) }
        val top = pools.firstOrNull()
        val reply = preSynthesizedSummary ?: if (top != null) {
            "Right now ${top.symbol} is leading Solana trending pools with $${formatUsdCompact(top.volume24hUsd)} in 24h volume and $${formatUsdCompact(top.reserveInUsd)} liquidity."
        } else {
            "I didn't see any trending Solana pools returned right now."
        }
        val tokenHint = suggestedToken ?: top?.symbol
        if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
        appendConversation(ConversationRole.ASSISTANT, reply, suggestedToken = tokenHint, modelTag = modelTag)
        _mutableState.update { it.copy(statusHeadline = reply, spokenResponse = reply) }
        voicePipeline.speak(reply)
    }

    private suspend fun handleSectorQuery(
        userPrompt: String,
        sector: String,
        preSynthesizedSummary: String? = null,
        suggestedToken: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val summary = marketRepo.fetchSectorIntelligence(sector)
        if (summary != null) {
            val leaders = summary.topCoins.joinToString(", ") { it.symbol }
            val reply = preSynthesizedSummary
                ?: "${summary.categoryName} is ${String.format("%+.2f", summary.change24hPct)}% over 24h, led by $leaders."
            val tokenHint = suggestedToken ?: summary.topCoins.firstOrNull()?.symbol
            if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
            appendConversation(ConversationRole.ASSISTANT, reply, suggestedToken = tokenHint, modelTag = modelTag)
            _mutableState.update {
                it.copy(
                    sectorSummary = summary,
                    statusHeadline = reply,
                    spokenResponse = reply
                )
            }
            voicePipeline.speak(reply)
        } else {
            val reply = preSynthesizedSummary ?: "I couldn't load CoinGecko sector metrics for $sector right now."
            appendConversation(ConversationRole.ASSISTANT, reply, modelTag = modelTag)
            _mutableState.update { it.copy(statusHeadline = reply) }
            voicePipeline.speak(reply)
        }
    }

    private suspend fun handlePriceCheck(
        userPrompt: String,
        queryOrMint: String,
        preSynthesizedSummary: String? = null,
        suggestedToken: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val snap = marketRepo.resolveAndVerifyToken(queryOrMint)
        if (snap != null) {
            val priceStr = formatPrice(snap.priceUsd)
            val reply = preSynthesizedSummary
                ?: "${snap.symbol} is trading at $$priceStr, ${String.format("%+.2f", snap.priceChange24h)}% over the last 24 hours, with $${formatUsdCompact(snap.reserveInUsd)} in pool liquidity."
            if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
            appendConversation(
                ConversationRole.ASSISTANT,
                reply,
                suggestedToken = suggestedToken ?: snap.symbol,
                modelTag = modelTag
            )
            _mutableState.update { it.copy(statusHeadline = reply, spokenResponse = reply) }
            voicePipeline.speak(reply)
        } else {
            val reply = preSynthesizedSummary ?: "I couldn't find $queryOrMint on CoinGecko's Solana index."
            appendConversation(ConversationRole.ASSISTANT, reply, modelTag = modelTag)
            _mutableState.update { it.copy(statusHeadline = reply) }
            voicePipeline.speak(reply)
        }
    }

    fun armWatcherForToken(
        token: TokenMarketSnapshot,
        amountUsd: Double = 10.0,
        dropPercent: Double = 5.0
    ) {
        viewModelScope.launch {
            val targetPrice = token.priceUsd * (1.0 - dropPercent / 100.0)
            watcherRepo.createWatcher(
                PriceWatcherEntity(
                    sourceSymbol = "SOL",
                    sourceMint = SolanaTokenRegistry.SOL_MINT,
                    targetSymbol = token.symbol,
                    targetMint = token.mintAddress,
                    amountUsd = amountUsd,
                    triggerType = "DROP_PERCENT",
                    targetPriceUsd = targetPrice,
                    baselinePriceUsd = token.priceUsd,
                    currentPriceUsd = token.priceUsd,
                    alertOnly = false
                )
            )
            val reply = "Watcher armed: buy $${amountUsd.toInt()} ${token.symbol} if it drops ${dropPercent.toInt()}% to $${formatPrice(targetPrice)}."
            haptics.playQuoteLocked()
            appendConversation(ConversationRole.ASSISTANT, reply, suggestedToken = token.symbol)
            _mutableState.update {
                it.copy(
                    statusHeadline = reply,
                    spokenResponse = reply
                )
            }
            navigateTo(AppScreen.WATCHERS_ACTIVITY)
            voicePipeline.speak(reply)
        }
    }

    fun armPriceAlert(
        token: TokenMarketSnapshot,
        percentDelta: Double = 5.0,
        isAbove: Boolean = true
    ) {
        viewModelScope.launch {
            val targetPrice = if (isAbove) {
                token.priceUsd * (1.0 + percentDelta / 100.0)
            } else {
                token.priceUsd * (1.0 - percentDelta / 100.0)
            }
            watcherRepo.createWatcher(
                PriceWatcherEntity(
                    sourceSymbol = "SOL",
                    sourceMint = SolanaTokenRegistry.SOL_MINT,
                    targetSymbol = token.symbol,
                    targetMint = token.mintAddress,
                    amountUsd = 10.0,
                    triggerType = if (isAbove) "ABOVE" else "BELOW",
                    targetPriceUsd = targetPrice,
                    baselinePriceUsd = token.priceUsd,
                    currentPriceUsd = token.priceUsd,
                    alertOnly = true
                )
            )
            val dir = if (isAbove) "rises" else "drops"
            val reply = "Alert armed: I'll chime and notify you when ${token.symbol} $dir to $${formatPrice(targetPrice)}."
            haptics.playQuoteLocked()
            appendConversation(ConversationRole.ASSISTANT, reply, suggestedToken = token.symbol)
            _mutableState.update { it.copy(statusHeadline = reply, spokenResponse = reply) }
            voicePipeline.speak(reply)
        }
    }

    private suspend fun handleCreateWatcher(
        userPrompt: String,
        intent: VoiceIntent,
        preSynthesizedSummary: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val snap = marketRepo.resolveAndVerifyToken(intent.targetQuery)
        if (snap == null) {
            val err = "I couldn't resolve ${intent.targetQuery} for a price alert."
            appendConversation(ConversationRole.ASSISTANT, err, isError = true)
            _mutableState.update { it.copy(statusHeadline = err) }
            voicePipeline.speak(err)
            return
        }
        val threshold = intent.conditionThreshold ?: snap.priceUsd
        val targetPrice = when (intent.conditionType) {
            ConditionType.PRICE_DROP_PERCENT -> snap.priceUsd * (1.0 - threshold / 100.0)
            else -> threshold
        }
        val triggerCode = when (intent.conditionType) {
            ConditionType.PRICE_DROP_PERCENT -> "DROP_PERCENT"
            ConditionType.PRICE_TARGET_BELOW -> "BELOW"
            else -> "ABOVE"
        }

        watcherRepo.createWatcher(
            PriceWatcherEntity(
                sourceSymbol = intent.sourceToken,
                sourceMint = SolanaTokenRegistry.findBySymbolOrName(intent.sourceToken)?.mintAddress
                    ?: SolanaTokenRegistry.SOL_MINT,
                targetSymbol = snap.symbol,
                targetMint = snap.mintAddress,
                amountUsd = intent.amountUsd,
                triggerType = triggerCode,
                targetPriceUsd = targetPrice,
                baselinePriceUsd = snap.priceUsd,
                currentPriceUsd = snap.priceUsd,
                alertOnly = intent.alertOnly
            )
        )
        val defaultReply = if (intent.alertOnly) {
            "Alert armed: I'll send a real-time alert and banner if ${snap.symbol} reaches $${formatPrice(targetPrice)}."
        } else {
            "Got it — watcher armed to swap $${intent.amountUsd.toInt()} into ${snap.symbol} when the price hits $${formatPrice(targetPrice)}."
        }
        val reply = preSynthesizedSummary ?: defaultReply
        if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
        appendConversation(ConversationRole.ASSISTANT, reply, suggestedToken = snap.symbol, modelTag = modelTag)
        haptics.playQuoteLocked()
        _mutableState.update {
            it.copy(
                statusHeadline = reply,
                spokenResponse = reply
            )
        }
        navigateTo(AppScreen.WATCHERS_ACTIVITY)
        voicePipeline.speak(reply)
    }

    private suspend fun handleCreateStrategy(
        userPrompt: String,
        intent: VoiceIntent,
        preSynthesizedSummary: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val snap = marketRepo.resolveAndVerifyToken(intent.targetQuery)
        if (snap == null) {
            val err = "I couldn't resolve ${intent.targetQuery} for that strategy."
            appendConversation(ConversationRole.ASSISTANT, err, isError = true)
            _mutableState.update { it.copy(statusHeadline = err) }
            voicePipeline.speak(err)
            return
        }
        val isTakeProfit = intent.takeProfitPercent != null
        val strategyType = if (isTakeProfit) "TAKE_PROFIT" else "DCA"
        val gainPct = intent.takeProfitPercent ?: 0.0
        val cadenceHours = intent.strategyCadenceHours ?: 168
        val targetPrice = if (isTakeProfit) {
            snap.priceUsd * (1.0 + gainPct / 100.0)
        } else {
            snap.priceUsd
        }

        watcherRepo.createStrategy(
            StrategyOrderEntity(
                strategyType = strategyType,
                sourceSymbol = if (isTakeProfit) snap.symbol else intent.sourceToken,
                sourceMint = if (isTakeProfit) snap.mintAddress else (SolanaTokenRegistry.findBySymbolOrName(intent.sourceToken)?.mintAddress ?: SolanaTokenRegistry.SOL_MINT),
                targetSymbol = if (isTakeProfit) "USDC" else snap.symbol,
                targetMint = if (isTakeProfit) SolanaTokenRegistry.USDC_MINT else snap.mintAddress,
                amountUsd = intent.amountUsd,
                intervalHours = cadenceHours,
                targetGainPct = gainPct,
                baselinePriceUsd = snap.priceUsd,
                targetPriceUsd = targetPrice,
                currentPriceUsd = snap.priceUsd,
                nextRunAtMs = System.currentTimeMillis() + cadenceHours * 3_600_000L
            )
        )
        val cadenceLabel = when {
            cadenceHours <= 1 -> "hourly"
            cadenceHours <= 24 -> "daily"
            else -> "weekly"
        }
        val defaultReply = if (isTakeProfit) {
            "Auto Take-Profit armed on ${snap.symbol} at +${gainPct.toInt()}% ($${formatPrice(targetPrice)})."
        } else {
            "Smart Voice DCA armed: $cadenceLabel $${intent.amountUsd.toInt()} swaps into ${snap.symbol}."
        }
        val reply = preSynthesizedSummary ?: defaultReply
        if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
        appendConversation(ConversationRole.ASSISTANT, reply, suggestedToken = snap.symbol, modelTag = modelTag)
        haptics.playQuoteLocked()
        _mutableState.update { it.copy(statusHeadline = reply, spokenResponse = reply) }
        navigateTo(AppScreen.WATCHERS_ACTIVITY)
        voicePipeline.speak(reply)
    }

    fun createQuickDcaStrategy(symbol: String = "SOL", amountUsd: Double = 25.0, intervalHours: Int = 168) {
        viewModelScope.launch {
            val snap = marketRepo.resolveAndVerifyToken(symbol) ?: return@launch
            watcherRepo.createStrategy(
                StrategyOrderEntity(
                    strategyType = "DCA",
                    sourceSymbol = "USDC",
                    sourceMint = SolanaTokenRegistry.USDC_MINT,
                    targetSymbol = snap.symbol,
                    targetMint = snap.mintAddress,
                    amountUsd = amountUsd,
                    intervalHours = intervalHours,
                    baselinePriceUsd = snap.priceUsd,
                    targetPriceUsd = snap.priceUsd,
                    currentPriceUsd = snap.priceUsd,
                    nextRunAtMs = System.currentTimeMillis() + intervalHours * 3_600_000L
                )
            )
            haptics.playQuoteLocked()
            _mutableState.update {
                it.copy(statusHeadline = "Armed ${if (intervalHours <= 24) "daily" else "weekly"} $${amountUsd.toInt()} DCA into ${snap.symbol}.")
            }
        }
    }

    fun createQuickTakeProfit(symbol: String, gainPercent: Double = 25.0, amountUsd: Double = 25.0) {
        viewModelScope.launch {
            val snap = marketRepo.resolveAndVerifyToken(symbol) ?: return@launch
            val targetPrice = snap.priceUsd * (1.0 + gainPercent / 100.0)
            watcherRepo.createStrategy(
                StrategyOrderEntity(
                    strategyType = "TAKE_PROFIT",
                    sourceSymbol = snap.symbol,
                    sourceMint = snap.mintAddress,
                    targetSymbol = "USDC",
                    targetMint = SolanaTokenRegistry.USDC_MINT,
                    amountUsd = amountUsd,
                    targetGainPct = gainPercent,
                    baselinePriceUsd = snap.priceUsd,
                    targetPriceUsd = targetPrice,
                    currentPriceUsd = snap.priceUsd
                )
            )
            haptics.playQuoteLocked()
            _mutableState.update {
                it.copy(statusHeadline = "Take-Profit set for ${snap.symbol} at +${gainPercent.toInt()}% ($${formatPrice(targetPrice)}).")
            }
        }
    }

    fun toggleStrategy(id: Long, active: Boolean) {
        viewModelScope.launch { watcherRepo.toggleStrategy(id, active) }
    }

    fun deleteStrategy(id: Long) {
        viewModelScope.launch { watcherRepo.deleteStrategy(id) }
    }

    fun executeStrategyNow(strategy: StrategyOrderEntity) {
        haptics.playQuoteLocked()
        if (strategy.strategyType == "TAKE_PROFIT") {
            submitCommand("Sell $${strategy.amountUsd.toInt()} of ${strategy.sourceSymbol}", routeToChatIfFromHome = false)
        } else {
            submitCommand("Buy $${strategy.amountUsd.toInt()} of ${strategy.targetSymbol}", routeToChatIfFromHome = false)
        }
    }

    fun refreshPortfolioHealth(explicitPubkey: String? = null) {
        val pubkey = explicitPubkey ?: uiState.value.walletSession.publicKeyBase58
        if (pubkey.isNullOrBlank()) {
            _mutableState.update {
                it.copy(
                    portfolioHealth = SolanaTradingIntelligence.evaluatePortfolioHealth(
                        solBalance = 0.0,
                        splBalances = emptyMap(),
                        snapshotsByMintOrSymbol = emptyMap()
                    ),
                    isLoadingPortfolio = false
                )
            }
            return
        }
        viewModelScope.launch {
            _mutableState.update { it.copy(isLoadingPortfolio = true) }
            val solBalance = runCatching { rpcClient.getSolBalance(pubkey) }.getOrDefault(uiState.value.walletSession.solBalance)
            val splBalances = runCatching { rpcClient.getSplTokenBalances(pubkey) }.getOrDefault(emptyMap())
            val combinedSnaps = (_mutableState.value.corePrices + _mutableState.value.trendingPools)
            val snapMap = buildMap<String, TokenMarketSnapshot> {
                combinedSnaps.forEach { snap ->
                    if (snap.mintAddress.isNotBlank()) put(snap.mintAddress, snap)
                    put(snap.symbol.uppercase(), snap)
                }
            }.toMutableMap()

            if (splBalances.isNotEmpty()) {
                val missingMints = splBalances.keys.filter { !snapMap.containsKey(it) }
                if (missingMints.isNotEmpty()) {
                    val onChainPrices = runCatching {
                        marketRepo.coinGeckoApi.getOnChainTokenPrices(missingMints.joinToString(","))
                            .data?.attributes?.tokenPrices.orEmpty()
                    }.getOrDefault(emptyMap())
                    onChainPrices.forEach { (mint, priceStr) ->
                        val p = priceStr.toDoubleOrNull() ?: 0.0
                        if (p > 0.0) {
                            val known = SolanaTokenRegistry.knownTokens.firstOrNull { it.mintAddress == mint }
                            snapMap[mint] = TokenMarketSnapshot(
                                symbol = known?.symbol ?: mint.take(4),
                                name = known?.name ?: "Solana SPL",
                                mintAddress = mint,
                                priceUsd = p,
                                categoryLabel = known?.category ?: "Solana"
                            )
                        }
                    }
                }
            }

            val report = SolanaTradingIntelligence.evaluatePortfolioHealth(
                solBalance = solBalance,
                splBalances = splBalances,
                snapshotsByMintOrSymbol = snapMap
            )
            _mutableState.update { it.copy(portfolioHealth = report, isLoadingPortfolio = false) }
        }
    }

    private suspend fun handlePortfolioHealthVoice(
        userPrompt: String,
        preSynthesizedSummary: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val pubkey = uiState.value.walletSession.publicKeyBase58
        if (pubkey.isNullOrBlank()) {
            val reply = "Connect your Solana MWA wallet first so I can scan live on-chain SPL holdings and calculate your portfolio health score."
            if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
            appendConversation(ConversationRole.ASSISTANT, reply, modelTag = modelTag)
            _mutableState.update { it.copy(statusHeadline = reply, spokenResponse = reply) }
            navigateTo(AppScreen.WATCHERS_ACTIVITY)
            voicePipeline.speak(reply)
            return
        }
        refreshPortfolioHealth(pubkey)
        delay(600L)
        val report = _mutableState.value.portfolioHealth
        val reply = preSynthesizedSummary ?: if (report != null) {
            val topSuggestion = report.suggestions.firstOrNull()?.reason
            "Your Solana portfolio health score is ${report.healthScore}/100 ($${String.format("%.2f", report.totalValueUsd)} total). ${topSuggestion ?: report.riskSummary}"
        } else {
            "Opening your live Solana Portfolio Health & Rebalancer view."
        }
        if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
        appendConversation(ConversationRole.ASSISTANT, reply, modelTag = modelTag)
        haptics.playQuoteLocked()
        _mutableState.update { it.copy(statusHeadline = reply, spokenResponse = reply) }
        navigateTo(AppScreen.WATCHERS_ACTIVITY)
        voicePipeline.speak(reply)
    }

    fun queryCoinGeckoMcp(query: String) {
        viewModelScope.launch {
            handleMcpQuery(userPrompt = query, query = query)
        }
    }

    private suspend fun handleMcpQuery(
        userPrompt: String,
        query: String,
        preSynthesizedSummary: String? = null,
        suggestedToken: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        _mutableState.update { it.copy(statusHeadline = "Querying CoinGecko MCP server...") }
        val tools = marketRepo.fetchMcpTools()
        val mcpRaw = marketRepo.runMcpQuery(query)
        val reply = preSynthesizedSummary
            ?: mcpRaw
            ?: "CoinGecko MCP initialized (${tools.size} tools available). Live Solana market metrics synced."
        if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, reply)
        appendConversation(
            ConversationRole.ASSISTANT,
            reply,
            suggestedToken = suggestedToken,
            modelTag = modelTag
        )
        _mutableState.update {
            it.copy(
                mcpTools = tools,
                mcpLastOutput = reply,
                statusHeadline = reply,
                spokenResponse = reply
            )
        }
        voicePipeline.speak(reply)
    }

    fun stageSwapDirect(token: TokenMarketSnapshot, amountUsd: Double = 10.0) {
        val query = token.mintAddress.ifBlank { token.symbol }
        submitCommand("Buy $${amountUsd.toInt()} of $query", routeToChatIfFromHome = false)
    }

    private suspend fun handleStageSwap(
        userPrompt: String,
        intent: VoiceIntent,
        preSynthesizedSummary: String? = null,
        modelTag: String? = null,
        recordInHistory: Boolean = false
    ) {
        val resolvedIntent = if (intent.targetQuery == "__TOP_TRENDING__") {
            val top = marketRepo.fetchTopSafeTrendingToken(uiState.value.guardrails.minPoolLiquidityUsd)
                ?: return
            intent.copy(targetQuery = top.symbol, resolvedMint = top.mintAddress)
        } else {
            intent
        }

        val quoteResult = marketRepo.evaluateAndStageSwap(
            intent = resolvedIntent,
            guardrails = uiState.value.guardrails,
            userPublicKey = uiState.value.walletSession.publicKeyBase58
        )

        quoteResult.onSuccess { staged ->
            if (!staged.guardrailEvaluation.passed) {
                haptics.playGuardrailWarning()
                val warnMsg = staged.guardrailEvaluation.violationReason
                    ?: "Swap aborted by safety guardrails."
                if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, warnMsg)
                appendConversation(ConversationRole.ASSISTANT, warnMsg, isError = true, modelTag = modelTag)
                _mutableState.update {
                    it.copy(
                        stagedSwap = staged,
                        isExecutionSheetOpen = true,
                        isCountdownComplete = false,
                        statusHeadline = warnMsg,
                        spokenResponse = warnMsg
                    )
                }
                voicePipeline.speak(warnMsg)
            } else {
                haptics.playQuoteLocked()
                val priceStr = formatPrice(staged.targetToken.priceUsd)
                val spoken = preSynthesizedSummary
                    ?: "Staging $${staged.intent.amountUsd.toInt()} into ${staged.targetToken.symbol} at $$priceStr via ${staged.dexRouteLabel}. You can shake your phone within 3 seconds to cancel."
                if (recordInHistory) aiRepo.recordExternalTurn(userPrompt, spoken)
                appendConversation(
                    ConversationRole.ASSISTANT,
                    spoken,
                    suggestedToken = staged.targetToken.symbol,
                    modelTag = modelTag
                )
                _mutableState.update {
                    it.copy(
                        stagedSwap = staged,
                        isExecutionSheetOpen = true,
                        countdownSeconds = 3,
                        isCountdownComplete = false,
                        lastConfirmedSignature = null,
                        statusHeadline = spoken,
                        spokenResponse = spoken
                    )
                }
                voicePipeline.speak(spoken)
                startThreeSecondSafetyCountdown()
            }
        }.onFailure { err ->
            haptics.playGuardrailWarning()
            val msg = err.localizedMessage ?: "Failed to route swap on Jupiter."
            appendConversation(ConversationRole.ASSISTANT, msg, isError = true, modelTag = modelTag)
            _mutableState.update { it.copy(statusHeadline = msg) }
            voicePipeline.speak(msg)
        }
    }

    private fun startThreeSecondSafetyCountdown() {
        countdownJob?.cancel()
        sensorMonitor.shakeWindowActive = true
        countdownJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _mutableState.update { it.copy(countdownSeconds = sec, isCountdownComplete = false) }
                haptics.playListeningTick()
                delay(1_000L)
            }
            sensorMonitor.shakeWindowActive = false
            _mutableState.update { it.copy(countdownSeconds = 0, isCountdownComplete = true) }
        }
    }

    fun cancelActiveSwap(fromShake: Boolean) {
        countdownJob?.cancel()
        sensorMonitor.shakeWindowActive = false
        if (!_mutableState.value.isExecutionSheetOpen && _mutableState.value.stagedSwap == null) return

        haptics.playTradeCanceled()
        val msg = if (fromShake) "Shake detected. Trade canceled." else "Trade canceled."
        _mutableState.update {
            it.copy(
                isExecutionSheetOpen = false,
                stagedSwap = null,
                isTxSigning = false,
                statusHeadline = msg,
                spokenResponse = msg
            )
        }
        voicePipeline.speak(msg)
    }

    fun confirmAndSignSwap(activity: FragmentActivity, sender: ActivityResultSender) {
        val staged = _mutableState.value.stagedSwap ?: return
        if (!staged.guardrailEvaluation.passed) {
            haptics.playGuardrailWarning()
            return
        }
        val current = uiState.value
        if (!current.walletSession.isConnected) {
            _mutableState.update { it.copy(statusHeadline = "Connect a Solana MWA wallet first to sign.") }
            connectWallet(sender)
            return
        }

        if (enclave.requiresBiometricForAmount(staged.intent.amountUsd, current.guardrails)) {
            enclave.authenticateWithBiometric(
                activity = activity,
                title = "Authorize High-Value Solana Swap",
                subtitle = "Swap ${staged.inputAmountFormatted} ${staged.inputSymbol} ($${staged.intent.amountUsd.toInt()}) -> ~${staged.outputAmountFormatted} ${staged.targetToken.symbol}",
                onAuthorized = {
                    haptics.playQuoteLocked()
                    executeMwaSignAndSend(staged, sender)
                },
                onDenied = { reason ->
                    haptics.playGuardrailWarning()
                    _mutableState.update { it.copy(statusHeadline = "Biometric denied: $reason") }
                }
            )
        } else {
            haptics.playListeningTick()
            executeMwaSignAndSend(staged, sender)
        }
    }

    private fun executeMwaSignAndSend(staged: StagedSwapQuote, sender: ActivityResultSender) {
        val txBase64 = staged.serializedTransactionBase64
        if (txBase64.isNullOrBlank()) {
            haptics.playGuardrailWarning()
            _mutableState.update {
                it.copy(statusHeadline = "Serialized Jupiter transaction unavailable for this wallet.")
            }
            return
        }

        viewModelScope.launch {
            _mutableState.update { it.copy(isTxSigning = true, statusHeadline = "Awaiting Seed Vault / MWA signature...") }
            when (val outcome = walletManager.signAndSendSerializedTransaction(sender, txBase64)) {
                is WalletTxOutcome.Confirmed -> {
                    haptics.playTransactionConfirmed()
                    watcherRepo.recordReceipt(
                        TradeReceiptEntity(
                            signature = outcome.signatureBase58,
                            inputSymbol = staged.inputSymbol,
                            outputSymbol = staged.targetToken.symbol,
                            outputMint = staged.targetToken.mintAddress,
                            amountUsd = staged.intent.amountUsd,
                            inputAmountFormatted = staged.inputAmountFormatted,
                            outputAmountFormatted = staged.outputAmountFormatted,
                            dexRoute = staged.dexRouteLabel,
                            status = "CONFIRMED"
                        )
                    )
                    runCatching { VoiceTraderGlanceWidget().updateAll(app) }
                    val confirmText = "Order filled. Swapped ${staged.inputAmountFormatted} ${staged.inputSymbol} for ${staged.outputAmountFormatted} ${staged.targetToken.symbol}. Transaction confirmed."
                    _mutableState.update {
                        it.copy(
                            isTxSigning = false,
                            lastConfirmedSignature = outcome.signatureBase58,
                            statusHeadline = confirmText,
                            spokenResponse = confirmText
                        )
                    }
                    voicePipeline.speak(confirmText)
                }

                is WalletTxOutcome.NoWalletInstalled -> {
                    haptics.playGuardrailWarning()
                    _mutableState.update { it.copy(isTxSigning = false, statusHeadline = outcome.message) }
                }

                is WalletTxOutcome.Rejected -> {
                    haptics.playGuardrailWarning()
                    _mutableState.update { it.copy(isTxSigning = false, statusHeadline = outcome.message) }
                }
            }
        }
    }

    fun onBarcodeMintScanned(rawValue: String) {
        val extracted = extractSolanaAddress(rawValue) ?: return
        if (extracted == _mutableState.value.scannedMintAddress) return
        haptics.playListeningTick()
        _mutableState.update {
            it.copy(
                scannedMintAddress = extracted,
                statusHeadline = "Scanned mint ${extracted.take(6)}... Speak \"Buy $10 of this\" or tap Stage."
            )
        }
    }

    fun onNfcIntentReceived(payload: NfcTradePayload) {
        haptics.playQuoteLocked()
        _mutableState.update {
            it.copy(
                isScannerOpen = false,
                scannedMintAddress = payload.targetMint,
                nfcStatusMessage = "NFC intent received: ${payload.action} $${payload.amountUsd} ${payload.symbol}"
            )
        }
        submitCommand("Buy $${payload.amountUsd} of ${payload.targetMint}", routeToChatIfFromHome = false)
    }

    fun updateGuardrailsWithBiometrics(activity: FragmentActivity, newConfig: GuardrailConfig) {
        enclave.authenticateWithBiometric(
            activity = activity,
            title = "Modify StrongBox Risk Guardrails",
            subtitle = "Confirm hardware security policy update",
            onAuthorized = {
                viewModelScope.launch {
                    enclave.saveGuardrails(newConfig)
                    haptics.playQuoteLocked()
                    _mutableState.update {
                        it.copy(
                            statusHeadline = "Risk guardrails encrypted in StrongBox."
                        )
                    }
                }
            },
            onDenied = { reason ->
                _mutableState.update { it.copy(statusHeadline = "Biometric required: $reason") }
            }
        )
    }

    fun toggleWatcher(id: Long, active: Boolean) {
        viewModelScope.launch { watcherRepo.toggleWatcher(id, active) }
    }

    fun deleteWatcher(id: Long) {
        viewModelScope.launch { watcherRepo.deleteWatcher(id) }
    }

    private fun extractSolanaAddress(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("solana:")
            .substringBefore("?")
            .trim()
        return if (SolanaTokenRegistry.isValidSolanaMint(cleaned)) cleaned else null
    }

    private fun formatPrice(price: Double): String = when {
        price <= 0.0 -> "0.00"
        price < 0.0001 -> String.format("%.8f", price)
        price < 1.0 -> String.format("%.4f", price)
        else -> String.format("%.2f", price)
    }

    private fun formatUsdCompact(value: Double): String = when {
        value >= 1_000_000_000 -> String.format("%.1fB", value / 1_000_000_000)
        value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000)
        value >= 1_000 -> String.format("%.1fK", value / 1_000)
        else -> String.format("%.0f", value)
    }

    override fun onCleared() {
        super.onCleared()
        realtimeAlertJob?.cancel()
        voicePipeline.release()
        haptics.release()
        sensorMonitor.stop()
    }
}
