package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.local.StrategyOrderEntity
import com.example.domain.model.InAppAlertEvent
import com.example.domain.model.RebalanceSuggestion
import com.example.domain.model.StrategyConfigMode
import com.example.hardware.NfcTradeManager
import com.example.hardware.NfcTradePayload
import com.example.ui.AppScreen
import com.example.ui.VoiceTraderUiState
import com.example.ui.VoiceTraderViewModel
import com.example.ui.components.AppleFloatingTabBar
import com.example.ui.components.DepositQrBottomSheet
import com.example.ui.components.DockTabItem
import com.example.ui.components.FloatingInAppAlertBanner
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.StrategyConfigBottomSheet
import com.example.ui.components.WithdrawSolBottomSheet
import com.example.ui.screens.ActivityDrawerScreen
import com.example.ui.screens.ChatBoxScreen
import com.example.ui.screens.ExecutionBottomSheet
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.MarketsAndMcpScreen
import com.example.ui.screens.OhlcvSparkline
import com.example.ui.screens.ScannerOverlay
import com.example.ui.screens.TokenDetailScreen
import com.example.ui.screens.VoiceOrbStageScreen
import com.example.ui.screens.WalletConnectGateScreen
import com.example.ui.screens.WalletSettingsScreen
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SolanaMint
import com.example.ui.theme.VoiceTraderTheme
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender

class MainActivity : FragmentActivity() {

    private val viewModel: VoiceTraderViewModel by viewModels()
    private lateinit var activityResultSender: ActivityResultSender
    private lateinit var nfcTradeManager: NfcTradeManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        activityResultSender = ActivityResultSender(this)
        nfcTradeManager = NfcTradeManager(this)

        viewModel.voicePipeline.setupMediaSessionPtt {
            runOnUiThread { toggleOrStartVoiceWithPermissionCheck() }
        }
        viewModel.updateNfcStatus(nfcTradeManager.nfcStatus.value)
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                viewModel.onAudioPermissionUpdated()
                if (results[Manifest.permission.RECORD_AUDIO] == true && state.activeScreen == AppScreen.VOICE_ORB) {
                    viewModel.openVoiceStage(autoListen = true)
                }
            }

            LaunchedEffect(Unit) {
                val missing = mutableListOf<String>()
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    missing.add(Manifest.permission.RECORD_AUDIO)
                } else {
                    viewModel.onAudioPermissionUpdated()
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    missing.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (missing.isNotEmpty()) {
                    permissionLauncher.launch(missing.toTypedArray())
                }
            }

            VoiceTraderTheme(
                sunlightHighContrast = state.sunlightHighContrast,
                lightGlassMode = state.lightGlassMode
            ) {
                if (state.isPipMode) {
                    PipMiniTickerSurface(state = state)
                } else {
                    VoiceTraderAppShell(
                        state = state,
                        onNavigate = viewModel::navigateTo,
                        onNavigateBack = viewModel::navigateBack,
                        onOpenVoiceOrb = {
                            if (ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                viewModel.openVoiceStage(autoListen = true)
                            } else {
                                viewModel.openVoiceStage(autoListen = false)
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        },
                        onCloseVoiceOrChat = viewModel::closeVoiceOrChat,
                        onOpenChatBox = viewModel::openChatBox,
                        onToggleVoice = {
                            if (state.isListening) {
                                viewModel.stopVoiceCapture()
                            } else if (ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                viewModel.startVoiceCapture()
                            } else {
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            }
                        },
                        onStopSpeaking = viewModel::stopSpeaking,
                        onClearConversation = viewModel::clearConversation,
                        onToggleVoiceInlineInput = viewModel::toggleVoiceInlineInput,
                        onSubmitCommand = viewModel::submitCommand,
                        onOpenTokenDetail = viewModel::openTokenDetail,
                        onOpenTokenDetailByQuery = viewModel::openTokenDetailByQuery,
                        onStageSwapDirect = viewModel::stageSwapDirect,
                        onArmWatcherForToken = viewModel::armWatcherForToken,
                        onConnectWallet = { viewModel.connectWallet(activityResultSender) },
                        onDisconnectWallet = { viewModel.disconnectWallet(activityResultSender) },
                        onOpenScanner = { viewModel.setScannerOpen(true) },
                        onCloseScanner = { viewModel.setScannerOpen(false) },
                        onSaveGuardrails = { updated ->
                            viewModel.updateGuardrailsWithBiometrics(this@MainActivity, updated)
                        },
                        onToggleGlassMode = viewModel::toggleGlassMode,
                        onRefreshMarkets = viewModel::refreshMarketsAndMcp,
                        onRunMcpQuery = viewModel::queryCoinGeckoMcp,
                        onBarcodeDetected = viewModel::onBarcodeMintScanned,
                        onCancelSwap = { viewModel.cancelActiveSwap(fromShake = false) },
                        onConfirmSwap = { viewModel.confirmAndSignSwap(this@MainActivity, activityResultSender) },
                        onShareNfc = { staged ->
                            nfcTradeManager.setOutboundTradeIntent(
                                NfcTradePayload(
                                    action = staged.intent.action.name,
                                    targetMint = staged.targetToken.mintAddress,
                                    symbol = staged.targetToken.symbol,
                                    amountUsd = staged.intent.amountUsd,
                                    senderWallet = state.walletSession.publicKeyBase58
                                )
                            )
                            viewModel.updateNfcStatus(nfcTradeManager.nfcStatus.value)
                        },
                        onToggleWatcher = viewModel::toggleWatcher,
                        onDeleteWatcher = viewModel::deleteWatcher,
                        onArmAlertOnly = { token -> viewModel.armPriceAlert(token, 5.0, true) },
                        onCreateQuickDca = viewModel::createQuickDcaStrategy,
                        onCreateQuickTakeProfit = viewModel::createQuickTakeProfit,
                        onToggleStrategy = viewModel::toggleStrategy,
                        onDeleteStrategy = viewModel::deleteStrategy,
                        onExecuteStrategyNow = viewModel::executeStrategyNow,
                        onRefreshPortfolio = { viewModel.refreshPortfolioHealth() },
                        onExecuteRebalance = { sug ->
                            viewModel.submitCommand(
                                "Swap $${sug.amountUsd.toInt()} of ${sug.fromSymbol} to ${sug.toSymbol}",
                                routeToChatIfFromHome = false
                            )
                        },
                        onToggleSoundCues = viewModel::setSoundCuesEnabled,
                        onTestAudioCue = viewModel::testAudioCue,
                        onToggleWakeWord = viewModel::setWakeWordEnabled,
                        onSkipWallet = viewModel::skipWalletGateForDev,
                        onActAlertBanner = viewModel::actOnAlertBanner,
                        onDismissAlertBanner = viewModel::dismissAlertBanner,
                        onConnectAndBrief = { viewModel.openPostConnectBriefingOrConnect(activityResultSender) },
                        onOpenAiConversationFromSheet = viewModel::pauseExecutionSheetForAiChat,
                        onResumeStagedSwap = viewModel::resumeExecutionSheet,
                        onOpenDeposit = { viewModel.openDepositSheet(activityResultSender) },
                        onCloseDeposit = viewModel::closeDepositSheet,
                        onOpenWithdraw = { viewModel.openWithdrawSheet(activityResultSender) },
                        onCloseWithdraw = viewModel::closeWithdrawSheet,
                        onRefreshPortfolioBalance = viewModel::refreshPortfolioBalance,
                        onSubmitWithdraw = { recipient, solAmt ->
                            viewModel.submitWithdrawSol(this@MainActivity, activityResultSender, recipient, solAmt)
                        },
                        onOpenStrategyConfig = viewModel::openStrategyConfigSheet,
                        onCloseStrategyConfig = viewModel::closeStrategyConfigSheet
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.sensorMonitor.start()
        nfcTradeManager.enableReader { payload ->
            runOnUiThread { viewModel.onNfcIntentReceived(payload) }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.sensorMonitor.stop()
        nfcTradeManager.disableReader()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.uiState.value
        if ((state.stagedSwap != null || state.corePrices.isNotEmpty()) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        ) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setPipMode(isInPictureInPictureMode)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && event?.repeatCount == 0) {
            event.startTracking()
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            toggleOrStartVoiceWithPermissionCheck()
            return true
        }
        return super.onKeyLongPress(keyCode, event)
    }

    private fun toggleOrStartVoiceWithPermissionCheck() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.openVoiceStage(autoListen = true)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data
        if (data?.scheme == "voicetrader" && data.host == "trade") {
            val autoListen = data.getBooleanQueryParameter("autoListen", false)
            val autoStage = data.getBooleanQueryParameter("autoStage", true)
            val symbol = data.getQueryParameter("symbol")
            val amount = data.getQueryParameter("amountUsd")
            if (autoListen) {
                toggleOrStartVoiceWithPermissionCheck()
            } else if (!symbol.isNullOrBlank() && autoStage && !amount.isNullOrBlank()) {
                viewModel.queueOrExecuteDeepLinkSwap("Buy $$amount of $symbol")
            } else if (!symbol.isNullOrBlank()) {
                if (viewModel.uiState.value.walletSession.isConnected) {
                    viewModel.openTokenDetailByQuery(symbol)
                } else {
                    viewModel.queueOrExecuteDeepLinkSwap("Analyze $symbol on Solana")
                }
            }
        }
        nfcTradeManager.handleNfcLaunchIntent(intent) { payload ->
            viewModel.onNfcIntentReceived(payload)
        }
    }
}

@Composable
private fun VoiceTraderAppShell(
    state: VoiceTraderUiState,
    onNavigate: (AppScreen) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenVoiceOrb: () -> Unit,
    onCloseVoiceOrChat: () -> Unit,
    onOpenChatBox: () -> Unit,
    onToggleVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onClearConversation: () -> Unit,
    onToggleVoiceInlineInput: () -> Unit,
    onSubmitCommand: (String, Boolean) -> Unit,
    onOpenTokenDetail: (com.example.domain.model.TokenMarketSnapshot) -> Unit,
    onOpenTokenDetailByQuery: (String) -> Unit,
    onStageSwapDirect: (com.example.domain.model.TokenMarketSnapshot, Double) -> Unit,
    onArmWatcherForToken: (com.example.domain.model.TokenMarketSnapshot, Double, Double) -> Unit,
    onConnectWallet: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onOpenScanner: () -> Unit,
    onCloseScanner: () -> Unit,
    onSaveGuardrails: (com.example.domain.model.GuardrailConfig) -> Unit,
    onToggleGlassMode: () -> Unit,
    onRefreshMarkets: () -> Unit,
    onRunMcpQuery: (String) -> Unit,
    onBarcodeDetected: (String) -> Unit,
    onCancelSwap: () -> Unit,
    onConfirmSwap: () -> Unit,
    onShareNfc: (com.example.domain.model.StagedSwapQuote) -> Unit,
    onToggleWatcher: (Long, Boolean) -> Unit,
    onDeleteWatcher: (Long) -> Unit,
    onArmAlertOnly: (com.example.domain.model.TokenMarketSnapshot) -> Unit,
    onCreateQuickDca: (String, Double, Int) -> Unit,
    onCreateQuickTakeProfit: (String, Double, Double) -> Unit,
    onToggleStrategy: (Long, Boolean) -> Unit,
    onDeleteStrategy: (Long) -> Unit,
    onExecuteStrategyNow: (StrategyOrderEntity) -> Unit,
    onRefreshPortfolio: () -> Unit,
    onExecuteRebalance: (RebalanceSuggestion) -> Unit,
    onToggleSoundCues: (Boolean) -> Unit,
    onTestAudioCue: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onSkipWallet: () -> Unit,
    onActAlertBanner: (InAppAlertEvent) -> Unit,
    onDismissAlertBanner: () -> Unit,
    onConnectAndBrief: () -> Unit,
    onOpenAiConversationFromSheet: () -> Unit,
    onResumeStagedSwap: () -> Unit,
    onOpenDeposit: () -> Unit,
    onCloseDeposit: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onCloseWithdraw: () -> Unit,
    onRefreshPortfolioBalance: () -> Unit,
    onSubmitWithdraw: (String, Double) -> Unit,
    onOpenStrategyConfig: (StrategyConfigMode) -> Unit,
    onCloseStrategyConfig: () -> Unit
) {
    if (state.isScannerOpen) {
        BackHandler { onCloseScanner() }
        ScannerOverlay(
            scannedMintAddress = state.scannedMintAddress,
            nfcStatusMessage = state.nfcStatusMessage,
            onBarcodeDetected = onBarcodeDetected,
            onQuickBuyScanned = {
                onCloseScanner()
                onSubmitCommand("Buy $10 of this", false)
            },
            onClose = onCloseScanner
        )
        return
    }

    val isWalletGateActive = state.activeScreen == AppScreen.WALLET_CONNECT_GATE
    val effectiveScreen = state.activeScreen

    if (!isWalletGateActive && effectiveScreen != AppScreen.HOME) {
        BackHandler {
            if (effectiveScreen == AppScreen.VOICE_ORB) {
                onCloseVoiceOrChat()
            } else {
                onNavigateBack()
            }
        }
    }

    val glass = LocalGlassTokens.current
    val primaryTabs = listOf(
        DockTabItem(AppScreen.HOME, "Home", Icons.Rounded.Home),
        DockTabItem(AppScreen.MARKETS, "Markets", Icons.Rounded.Search),
        DockTabItem(AppScreen.WATCHERS_ACTIVITY, "Activity", Icons.Rounded.BarChart),
        DockTabItem(AppScreen.WALLET_SETTINGS, "Wallet", Icons.Rounded.Settings)
    )
    val showPrimaryNav = !isWalletGateActive && effectiveScreen in setOf(
        AppScreen.HOME,
        AppScreen.MARKETS,
        AppScreen.WATCHERS_ACTIVITY,
        AppScreen.WALLET_SETTINGS
    )

    LiquidGlassBackground(
        focusOrbGlow = effectiveScreen == AppScreen.VOICE_ORB || effectiveScreen == AppScreen.WALLET_CONNECT_GATE,
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp && showPrimaryNav

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showPrimaryNav && !useNavRail) {
                        AppleFloatingTabBar(
                            activeScreen = state.activeScreen,
                            tabs = primaryTabs,
                            onSelectScreen = onNavigate,
                            modifier = Modifier.navigationBarsPadding()
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(containerColor = glass.cardFillTop) {
                            primaryTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = state.activeScreen == tab.screen,
                                    onClick = { onNavigate(tab.screen) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(
                            targetState = effectiveScreen,
                            transitionSpec = {
                                (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                                    fadeOut(tween(150))
                            },
                            label = "screenTransition"
                        ) { targetScreen ->
                            when (targetScreen) {
                                AppScreen.WALLET_CONNECT_GATE -> WalletConnectGateScreen(
                                    state = state,
                                    onConnectWallet = onConnectWallet,
                                    onSkipWallet = onSkipWallet
                                )
                                AppScreen.HOME -> HomeHubScreen(
                                    state = state,
                                    onOpenVoiceOrb = onOpenVoiceOrb,
                                    onOpenChatBox = onOpenChatBox,
                                    onNavigate = onNavigate,
                                    onOpenTokenDetail = onOpenTokenDetail,
                                    onSubmitPrompt = { prompt -> onSubmitCommand(prompt, true) },
                                    onOpenScanner = onOpenScanner,
                                    onConnectAndBrief = onConnectAndBrief,
                                    onQuickTradeToken = { token -> onStageSwapDirect(token, 10.0) },
                                    onConnectWallet = onConnectWallet,
                                    onDeposit = onOpenDeposit,
                                    onWithdraw = onOpenWithdraw,
                                    onRefreshBalance = onRefreshPortfolioBalance,
                                    onOpenStrategyConfig = onOpenStrategyConfig
                                )
                                AppScreen.VOICE_ORB -> VoiceOrbStageScreen(
                                    state = state,
                                    onClose = onCloseVoiceOrChat,
                                    onToggleVoice = onToggleVoice,
                                    onStopSpeaking = onStopSpeaking,
                                    onOpenChatBox = onOpenChatBox,
                                    onToggleInlineInput = onToggleVoiceInlineInput,
                                    onSubmitTextFallback = { prompt -> onSubmitCommand(prompt, false) },
                                    onToggleWakeWord = onToggleWakeWord,
                                    onOpenStrategyConfig = onOpenStrategyConfig
                                )
                                AppScreen.CHAT_BOX -> ChatBoxScreen(
                                    state = state,
                                    onClose = onCloseVoiceOrChat,
                                    onClearChat = onClearConversation,
                                    onSubmitMessage = { prompt -> onSubmitCommand(prompt, false) },
                                    onOpenVoiceOrb = onOpenVoiceOrb,
                                    onOpenScanner = onOpenScanner,
                                    onQuickSwapToken = { sym -> onSubmitCommand("Buy $10 of $sym", false) },
                                    onInspectToken = onOpenTokenDetailByQuery,
                                    onResumeStagedSwap = onResumeStagedSwap
                                )
                                AppScreen.MARKETS -> MarketsAndMcpScreen(
                                    state = state,
                                    onRefresh = onRefreshMarkets,
                                    onSelectTokenDetail = onOpenTokenDetail,
                                    onQuickBuyToken = { token -> onStageSwapDirect(token, 10.0) },
                                    onRunSectorQuery = { sector -> onSubmitCommand("How is the $sector sector doing?", true) },
                                    onRunMcpQuery = onRunMcpQuery
                                )
                                AppScreen.TOKEN_DETAIL -> TokenDetailScreen(
                                    token = state.selectedTokenDetail,
                                    isLoading = state.isLoadingTokenDetail,
                                    guardrails = state.guardrails,
                                    onBack = onNavigateBack,
                                    onStageSwap = onStageSwapDirect,
                                    onArmWatcher = onArmWatcherForToken,
                                    onArmAlertOnly = onArmAlertOnly,
                                    onAskGeminiAboutToken = { snap ->
                                        onNavigate(AppScreen.CHAT_BOX)
                                        onSubmitCommand("Tell me about ${snap.symbol} (${snap.name}) liquidity and recent momentum", false)
                                    }
                                )
                                AppScreen.WATCHERS_ACTIVITY -> ActivityDrawerScreen(
                                    state = state,
                                    onToggleWatcher = onToggleWatcher,
                                    onDeleteWatcher = onDeleteWatcher,
                                    onCreateQuickDca = onCreateQuickDca,
                                    onCreateQuickTakeProfit = onCreateQuickTakeProfit,
                                    onToggleStrategy = onToggleStrategy,
                                    onDeleteStrategy = onDeleteStrategy,
                                    onExecuteStrategyNow = onExecuteStrategyNow,
                                    onRefreshPortfolio = onRefreshPortfolio,
                                    onExecuteRebalance = onExecuteRebalance
                                )
                                AppScreen.WALLET_SETTINGS -> WalletSettingsScreen(
                                    state = state,
                                    onBack = onNavigateBack,
                                    onConnectWallet = onConnectWallet,
                                    onDisconnectWallet = onDisconnectWallet,
                                    onSaveGuardrails = onSaveGuardrails,
                                    onToggleGlassMode = onToggleGlassMode,
                                    onOpenScanner = onOpenScanner,
                                    onToggleSoundCues = onToggleSoundCues,
                                    onTestAudioCue = onTestAudioCue,
                                    onToggleWakeWord = onToggleWakeWord
                                )
                            }
                        }

                        // Real-time Floating Liquid Glass In-App Alert Banner
                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.activeAlertBanner != null,
                            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                        ) {
                            state.activeAlertBanner?.let { banner ->
                                FloatingInAppAlertBanner(
                                    alert = banner,
                                    onAction = { onActAlertBanner(banner) },
                                    onDismiss = onDismissAlertBanner
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isExecutionSheetOpen && state.stagedSwap != null) {
        ExecutionBottomSheet(
            staged = state.stagedSwap,
            countdownSeconds = state.countdownSeconds,
            isCountdownComplete = state.isCountdownComplete,
            isTxSigning = state.isTxSigning,
            confirmedSignature = state.lastConfirmedSignature,
            onCancel = onCancelSwap,
            onConfirmSign = onConfirmSwap,
            onShareNfc = onShareNfc,
            walletConnected = state.walletSession.isConnected,
            hasPostConnectAiConversation = state.hasPostConnectAiConversation,
            guardrails = state.guardrails,
            biometricThresholdUsd = state.guardrails.biometricThresholdUsd,
            onOpenAiConversation = onOpenAiConversationFromSheet
        )
    }

    if (state.isDepositSheetOpen && state.walletSession.publicKeyBase58 != null) {
        DepositQrBottomSheet(
            publicKeyBase58 = state.walletSession.publicKeyBase58,
            shortAddress = state.walletSession.shortAddress,
            walletLabel = state.walletSession.walletLabel,
            onDismiss = onCloseDeposit
        )
    }

    if (state.isWithdrawSheetOpen && state.walletSession.isConnected) {
        WithdrawSolBottomSheet(
            state = state,
            onOpenScanner = onOpenScanner,
            onSubmitWithdraw = onSubmitWithdraw,
            onDismiss = onCloseWithdraw
        )
    }

    if (state.isStrategySheetOpen) {
        StrategyConfigBottomSheet(
            state = state,
            onCreateDca = onCreateQuickDca,
            onCreateTakeProfit = onCreateQuickTakeProfit,
            onToggleStrategy = onToggleStrategy,
            onDeleteStrategy = onDeleteStrategy,
            onExecuteStrategyNow = { strategy ->
                onCloseStrategyConfig()
                onExecuteStrategyNow(strategy)
            },
            onTriggerVoiceCommand = { spokenCmd ->
                onCloseStrategyConfig()
                onSubmitCommand(spokenCmd, false)
            },
            onDismiss = onCloseStrategyConfig
        )
    }
}

@Composable
private fun PipMiniTickerSurface(state: VoiceTraderUiState) {
    val active = state.stagedSwap?.targetToken ?: state.corePrices.firstOrNull()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_3d_coingecko_pulse),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = active?.symbol ?: "SOL",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = active?.let { "$${String.format("%.4f", it.priceUsd)}" } ?: "--",
                style = MaterialTheme.typography.labelMedium,
                color = SolanaMint
            )
        }
        if (active != null && active.ohlcvCloses.size >= 2) {
            Spacer(modifier = Modifier.height(8.dp))
            OhlcvSparkline(
                points = active.ohlcvCloses,
                modifier = Modifier.fillMaxWidth().height(42.dp)
            )
        }
    }
}
