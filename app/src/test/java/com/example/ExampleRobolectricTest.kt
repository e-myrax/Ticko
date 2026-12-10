package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StrategyOrderEntity
import com.example.data.repository.MarketRepository
import com.example.data.security.SecurityEnclaveManager
import com.example.domain.intelligence.SolanaTradingIntelligence
import com.example.domain.model.ConditionType
import com.example.domain.model.ConversationMessage
import com.example.domain.model.ConversationRole
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.GuardrailEvaluation
import com.example.domain.model.InAppAlertEvent
import com.example.domain.model.IntentType
import com.example.domain.model.RiskTier
import com.example.domain.model.StagedSwapQuote
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.VoiceIntent
import com.example.domain.model.WalletSessionState
import com.example.domain.nlp.IntentParser
import com.example.domain.nlp.WakeWordMatcher
import com.example.ui.AppScreen
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.AppleFloatingTabBar
import com.example.ui.components.DockTabItem
import com.example.ui.components.FloatingInAppAlertBanner
import com.example.ui.screens.ActivityDrawerScreen
import com.example.ui.screens.ChatBoxScreen
import com.example.ui.screens.ExecutionBottomSheet
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.MarketsAndMcpScreen
import com.example.ui.screens.TokenDetailScreen
import com.example.ui.screens.VoiceOrbStageScreen
import com.example.ui.screens.WalletConnectGateScreen
import com.example.ui.screens.WalletSettingsScreen
import com.example.ui.theme.VoiceTraderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ticko", appName)
    }

    @Test
    fun `fast path parses direct swap command and delegates conversational prompt to Gemini`() {
        val swapIntent = IntentParser.parseFastPath("Buy $25 of BONK", null)
        assertEquals(IntentType.EXECUTE_SWAP, swapIntent?.intentType)
        assertEquals("BONK", swapIntent?.targetQuery)
        assertEquals(25.0, swapIntent?.amountUsd ?: 0.0, 0.001)

        val followUpPronoun = IntentParser.parseFastPath("Buy $15 of that", null)
        assertNull(followUpPronoun)

        val naturalChat = IntentParser.parseFastPath("What's trending on Solana today?", null)
        assertNull(naturalChat)
    }

    @Test
    fun `home hub renders obsidian headline composer and opens voice orb`() {
        var voiceOpened = false
        composeRule.setContent {
            VoiceTraderTheme {
                HomeHubScreen(
                    state = VoiceTraderUiState(),
                    onOpenVoiceOrb = { voiceOpened = true },
                    onOpenChatBox = {},
                    onNavigate = {},
                    onOpenTokenDetail = {},
                    onSubmitPrompt = {},
                    onOpenScanner = {}
                )
            }
        }
        composeRule.onNodeWithText("What are we\ntrading today?").assertIsDisplayed()
        composeRule.onNodeWithTag("command_input_field").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_orb_button").performClick()
        assertTrue(voiceOpened)
    }

    @Test
    fun `voice orb stage renders close pill orb and simulator inline fallback`() {
        var openedChat = false
        composeRule.setContent {
            VoiceTraderTheme {
                VoiceOrbStageScreen(
                    state = VoiceTraderUiState(showVoiceInlineInput = true),
                    onClose = {},
                    onToggleVoice = {},
                    onStopSpeaking = {},
                    onOpenChatBox = { openedChat = true },
                    onToggleInlineInput = {},
                    onSubmitTextFallback = {}
                )
            }
        }
        composeRule.onNodeWithTag("close_voice_stage_button").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_orb_button").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_inline_input").assertIsDisplayed()
        composeRule.onNodeWithTag("open_chat_box_from_voice").performClick()
        assertTrue(openedChat)
    }

    @Test
    fun `chat box renders framed conversation thread and token detail renders chart action`() {
        val sampleMessages = listOf(
            ConversationMessage(id = "1", role = ConversationRole.USER, text = "Check SOL"),
            ConversationMessage(
                id = "2",
                role = ConversationRole.ASSISTANT,
                text = "SOL is strong right now.",
                suggestedToken = "SOL"
            )
        )
        composeRule.setContent {
            VoiceTraderTheme {
                ChatBoxScreen(
                    state = VoiceTraderUiState(conversation = sampleMessages),
                    onClose = {},
                    onClearChat = {},
                    onSubmitMessage = {},
                    onOpenVoiceOrb = {},
                    onOpenScanner = {},
                    onQuickSwapToken = {},
                    onInspectToken = {}
                )
            }
        }
        composeRule.onNodeWithTag("conversation_thread").assertIsDisplayed()
        composeRule.onNodeWithText("Check SOL").assertIsDisplayed()
        composeRule.onNodeWithTag("suggested_swap_SOL").assertIsDisplayed()
    }

    @Test
    fun `token detail displays live price and watcher swap controls`() {
        var watcherArmed = false
        val sol = TokenMarketSnapshot(
            symbol = "SOL",
            name = "Solana",
            mintAddress = "So11111111111111111111111111111111111111112",
            priceUsd = 188.42,
            priceChange24h = 4.5,
            reserveInUsd = 25_000_000.0,
            volume24hUsd = 4_200_000.0,
            ohlcvCloses = listOf(180.0, 183.0, 185.5, 188.42)
        )
        composeRule.setContent {
            VoiceTraderTheme {
                TokenDetailScreen(
                    token = sol,
                    isLoading = false,
                    onBack = {},
                    onStageSwap = { _, _ -> },
                    onArmWatcher = { _, _, _ -> watcherArmed = true },
                    onAskGeminiAboutToken = {}
                )
            }
        }
        composeRule.onNodeWithText("Solana (SOL)").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_stage_swap_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_arm_watcher_button").performScrollTo().performClick()
        assertTrue(watcherArmed)
    }

    @Test
    fun `bottom navigation dock renders expanded ember active tab and switches tabs`() {
        var selectedScreen = AppScreen.HOME
        val tabs = listOf(
            DockTabItem(AppScreen.HOME, "Home", Icons.Rounded.Home),
            DockTabItem(AppScreen.MARKETS, "Markets", Icons.Rounded.Search),
            DockTabItem(AppScreen.WATCHERS_ACTIVITY, "Activity", Icons.Rounded.BarChart),
            DockTabItem(AppScreen.WALLET_SETTINGS, "Wallet", Icons.Rounded.Settings)
        )
        composeRule.setContent {
            VoiceTraderTheme {
                AppleFloatingTabBar(
                    activeScreen = AppScreen.HOME,
                    tabs = tabs,
                    onSelectScreen = { selectedScreen = it }
                )
            }
        }
        composeRule.onNodeWithTag("bottom_nav_dock").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_markets").performClick()
        assertEquals(AppScreen.MARKETS, selectedScreen)
    }

    @Test
    fun `home hub displays app overview and tradeable analysis carousel with live items`() {
        var connectClicked = false
        var analyzedPrompt = ""
        var quickTradedSymbol = ""
        val bonk = TokenMarketSnapshot(
            symbol = "BONK",
            name = "Bonk",
            mintAddress = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
            priceUsd = 0.000028,
            priceChange24h = 8.4,
            reserveInUsd = 4_500_000.0,
            volume24hUsd = 1_900_000.0,
            ohlcvCloses = listOf(0.000024, 0.000026, 0.000028)
        )
        composeRule.setContent {
            VoiceTraderTheme {
                HomeHubScreen(
                    state = VoiceTraderUiState(trendingPools = listOf(bonk)),
                    onOpenVoiceOrb = {},
                    onOpenChatBox = {},
                    onNavigate = {},
                    onOpenTokenDetail = {},
                    onSubmitPrompt = { analyzedPrompt = it },
                    onOpenScanner = {},
                    onConnectAndBrief = { connectClicked = true },
                    onQuickTradeToken = { quickTradedSymbol = it.symbol }
                )
            }
        }
        composeRule.onNodeWithTag("app_overview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("VoiceTrader AI Terminal").assertIsDisplayed()
        composeRule.onNodeWithTag("connect_and_converse_button").performScrollTo().performClick()
        assertTrue(connectClicked)

        composeRule.onNodeWithTag("tradeable_analysis_carousel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("carousel_analyze_BONK").performScrollTo().performClick()
        assertTrue(analyzedPrompt.contains("BONK"))
        composeRule.onNodeWithTag("carousel_swap_BONK").performScrollTo().performClick()
        assertEquals("BONK", quickTradedSymbol)
    }

    private fun sampleStagedQuote(): StagedSwapQuote {
        val sol = TokenMarketSnapshot(
            symbol = "SOL",
            name = "Solana",
            mintAddress = "So11111111111111111111111111111111111111112",
            priceUsd = 188.42,
            priceChange24h = 4.5,
            reserveInUsd = 25_000_000.0,
            volume24hUsd = 4_200_000.0
        )
        return StagedSwapQuote(
            intent = VoiceIntent(
                intentType = IntentType.EXECUTE_SWAP,
                targetQuery = "SOL",
                amountUsd = 10.0,
                conditionType = ConditionType.NONE
            ),
            inputSymbol = "USDC",
            inputMint = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
            inputAmountRaw = 10_000_000L,
            inputAmountFormatted = "10.00",
            targetToken = sol,
            outputAmountFormatted = "0.053",
            dexRouteLabel = "Jupiter",
            estimatedPriceImpactPct = 0.05,
            guardrailEvaluation = GuardrailEvaluation(
                passed = true,
                liquidityUsd = 25_000_000.0,
                estimatedPriceImpactPct = 0.05,
                requestedAmountUsd = 10.0
            ),
            quoteJsonPayload = "{}",
            serializedTransactionBase64 = "AAAA"
        )
    }

    @Test
    fun `chat box shows verified badge and execution sheet gates signing until post-connect AI conversation`() {
        var chatRequestedFromSheet = false
        val staged = sampleStagedQuote()

        composeRule.setContent {
            VoiceTraderTheme {
                ExecutionBottomSheet(
                    staged = staged,
                    countdownSeconds = 0,
                    isCountdownComplete = true,
                    isTxSigning = false,
                    confirmedSignature = null,
                    onCancel = {},
                    onConfirmSign = {},
                    onShareNfc = {},
                    walletConnected = true,
                    hasPostConnectAiConversation = false,
                    onOpenAiConversation = { chatRequestedFromSheet = true }
                )
            }
        }
        composeRule.onNodeWithTag("chat_before_sign_button").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(chatRequestedFromSheet)
    }

    @Test
    fun `chat box displays verified AI trade check-in banner and review swap pill`() {
        var resumeClicked = false
        val staged = sampleStagedQuote()

        composeRule.setContent {
            VoiceTraderTheme {
                ChatBoxScreen(
                    state = VoiceTraderUiState(
                        walletSession = WalletSessionState(isConnected = true, shortAddress = "Seeker...1234"),
                        hasPostConnectAiConversation = true,
                        stagedSwap = staged,
                        isExecutionSheetOpen = false,
                        conversation = listOf(
                            ConversationMessage(id = "u1", role = ConversationRole.USER, text = "Check SOL"),
                            ConversationMessage(id = "a1", role = ConversationRole.ASSISTANT, text = "SOL momentum looks solid.")
                        )
                    ),
                    onClose = {},
                    onClearChat = {},
                    onSubmitMessage = {},
                    onOpenVoiceOrb = {},
                    onOpenScanner = {},
                    onQuickSwapToken = {},
                    onInspectToken = {},
                    onResumeStagedSwap = { resumeClicked = true }
                )
            }
        }
        composeRule.onNodeWithText("Seeker...1234 • AI Trade Check-In Verified ✓").assertIsDisplayed()
        composeRule.onNodeWithTag("resume_staged_swap_pill").assertIsDisplayed().performClick()
        assertTrue(resumeClicked)
    }

    @Test
    fun `fast path parses price alert, dca strategy, and portfolio health commands`() {
        val alertIntent = IntentParser.parseFastPath("Alert me if SOL hits 200", null)
        assertEquals(IntentType.CREATE_WATCHER, alertIntent?.intentType)
        assertEquals("SOL", alertIntent?.targetQuery)
        assertEquals(true, alertIntent?.alertOnly)
        assertEquals(ConditionType.PRICE_TARGET_ABOVE, alertIntent?.conditionType)
        assertEquals(200.0, alertIntent?.conditionThreshold ?: 0.0, 0.001)

        val dcaIntent = IntentParser.parseFastPath("Set weekly $25 DCA into SOL", null)
        assertEquals(IntentType.CREATE_STRATEGY, dcaIntent?.intentType)
        assertEquals("SOL", dcaIntent?.targetQuery)
        assertEquals(25.0, dcaIntent?.amountUsd ?: 0.0, 0.001)
        assertEquals(168, dcaIntent?.strategyCadenceHours)

        val healthIntent = IntentParser.parseFastPath("Check my portfolio health", null)
        assertEquals(IntentType.PORTFOLIO_HEALTH, healthIntent?.intentType)
    }

    @Test
    fun `trading intelligence evaluates rug pull shield whale radar and portfolio health`() {
        val safeSol = TokenMarketSnapshot(
            symbol = "SOL",
            name = "Solana",
            mintAddress = "So11111111111111111111111111111111111111112",
            priceUsd = 190.0,
            priceChange24h = 4.0,
            priceChange1h = 1.5,
            reserveInUsd = 20_000_000.0,
            volume24hUsd = 15_000_000.0,
            txCount1h = 1200
        )
        val thinUnverified = TokenMarketSnapshot(
            symbol = "SHADY",
            name = "ShadyCoin",
            mintAddress = "9xQeWvG816bUx9EPjHmaT23yvVM2ZWbrrpZb9PusVFin",
            priceUsd = 0.001,
            priceChange24h = 85.0,
            priceChange1h = 12.0,
            reserveInUsd = 4_000.0,
            volume24hUsd = 120_000.0,
            txCount1h = 120
        )

        val guardrails = GuardrailConfig(minPoolLiquidityUsd = 25_000.0)
        val safeShield = SolanaTradingIntelligence.assessTokenSafety(safeSol, guardrails)
        val riskyShield = SolanaTradingIntelligence.assessTokenSafety(thinUnverified, guardrails, estimatedImpactPct = 4.5)
        assertEquals(RiskTier.SAFE, safeShield.tier)
        assertEquals(RiskTier.HIGH_RISK, riskyShield.tier)

        val radar = SolanaTradingIntelligence.buildWhaleMomentumRadar(listOf(thinUnverified, safeSol), guardrails)
        assertEquals("SOL", radar.first().pool.symbol)
        assertEquals("Whale Surge", radar.first().signalLabel)

        val report = SolanaTradingIntelligence.evaluatePortfolioHealth(
            solBalance = 2.0,
            splBalances = emptyMap(),
            snapshotsByMintOrSymbol = mapOf("SOL" to safeSol)
        )
        assertTrue(report.totalValueUsd > 350.0)
        assertTrue(report.suggestions.isNotEmpty())
    }

    @Test
    fun `security enclave evaluates configurable biometric threshold accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val enclave = SecurityEnclaveManager(context)
        val config = GuardrailConfig(biometricThresholdUsd = 100.0)

        assertFalse(enclave.requiresBiometricForAmount(25.0, config))
        assertTrue(enclave.requiresBiometricForAmount(100.0, config))
        assertTrue(enclave.requiresBiometricForAmount(250.0, config))
        assertTrue(enclave.requiresBiometricForAmount(5.0, GuardrailConfig(biometricThresholdUsd = 0.0)))
    }

    @Test
    fun `in app alert banner triggers action and dismiss`() {
        var acted = false
        var dismissed = false
        val alert = InAppAlertEvent(
            id = "a1",
            title = "Price Alert: SOL hit $200.00",
            subtitle = "Target reached — tap to stage swap.",
            symbol = "SOL",
            amountUsd = 25.0,
            livePriceUsd = 200.0
        )

        composeRule.setContent {
            VoiceTraderTheme {
                FloatingInAppAlertBanner(
                    alert = alert,
                    onAction = { acted = true },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.onNodeWithTag("in_app_alert_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("act_alert_banner_button").performClick()
        assertTrue(acted)
        composeRule.onNodeWithTag("dismiss_alert_banner_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `markets screen toggles to whale radar cards`() {
        val sol = TokenMarketSnapshot(
            symbol = "SOL",
            name = "Solana",
            mintAddress = "So11111111111111111111111111111111111111112",
            priceUsd = 190.0,
            priceChange24h = 5.0,
            priceChange1h = 2.5,
            reserveInUsd = 20_000_000.0,
            volume24hUsd = 10_000_000.0,
            txCount1h = 850
        )
        val radar = SolanaTradingIntelligence.buildWhaleMomentumRadar(listOf(sol), GuardrailConfig())

        composeRule.setContent {
            VoiceTraderTheme {
                MarketsAndMcpScreen(
                    state = VoiceTraderUiState(
                        trendingPools = listOf(sol),
                        whaleRadar = radar
                    ),
                    onRefresh = {},
                    onSelectTokenDetail = {},
                    onQuickBuyToken = {},
                    onRunSectorQuery = {},
                    onRunMcpQuery = {}
                )
            }
        }
        composeRule.onNodeWithTag("markets_lazy_column").performScrollToNode(hasTestTag("markets_mode_radar"))
        composeRule.onNodeWithTag("markets_mode_radar").performClick()
        composeRule.onNodeWithTag("markets_lazy_column").performScrollToNode(hasTestTag("whale_radar_card_SOL"))
        composeRule.onNodeWithTag("whale_radar_card_SOL").assertIsDisplayed()
    }

    @Test
    fun `activity drawer switches to strategies tab and creates dca`() {
        var quickDcaCreated = false
        val solMint = "So11111111111111111111111111111111111111112"

        composeRule.setContent {
            VoiceTraderTheme {
                ActivityDrawerScreen(
                    state = VoiceTraderUiState(
                        strategies = listOf(
                            StrategyOrderEntity(
                                id = 1L,
                                strategyType = "DCA",
                                sourceSymbol = "USDC",
                                sourceMint = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
                                targetSymbol = "SOL",
                                targetMint = solMint,
                                amountUsd = 25.0,
                                intervalHours = 168,
                                baselinePriceUsd = 190.0,
                                targetPriceUsd = 190.0,
                                currentPriceUsd = 190.0
                            )
                        )
                    ),
                    onToggleWatcher = { _, _ -> },
                    onDeleteWatcher = {},
                    onCreateQuickDca = { _, _, _ -> quickDcaCreated = true }
                )
            }
        }
        composeRule.onNodeWithTag("activity_tab_strategies").performClick()
        composeRule.onNodeWithTag("quick_dca_sol_button").performClick()
        assertTrue(quickDcaCreated)
        composeRule.onNodeWithTag("strategy_card_1").assertIsDisplayed()
    }

    @Test
    fun `wallet settings renders biometric slider and sound cue controls`() {
        var testedChime = false

        composeRule.setContent {
            VoiceTraderTheme {
                WalletSettingsScreen(
                    state = VoiceTraderUiState(),
                    onBack = {},
                    onConnectWallet = {},
                    onDisconnectWallet = {},
                    onSaveGuardrails = {},
                    onToggleGlassMode = {},
                    onOpenScanner = {},
                    onToggleSoundCues = {},
                    onTestAudioCue = { testedChime = true }
                )
            }
        }
        composeRule.onNodeWithTag("biometric_threshold_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_sound_cues_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("test_audio_cue_button").performScrollTo().performClick()
        assertTrue(testedChime)
    }

    @Test
    fun `execution sheet renders fast swap chip below biometric threshold`() {
        val stagedSmall = sampleStagedQuote()

        composeRule.setContent {
            VoiceTraderTheme {
                ExecutionBottomSheet(
                    staged = stagedSmall,
                    countdownSeconds = 0,
                    isCountdownComplete = true,
                    isTxSigning = false,
                    confirmedSignature = null,
                    onCancel = {},
                    onConfirmSign = {},
                    onShareNfc = {},
                    walletConnected = true,
                    hasPostConnectAiConversation = true,
                    biometricThresholdUsd = 100.0
                )
            }
        }
        composeRule.onNodeWithTag("biometric_policy_chip").assertIsDisplayed()
        composeRule.onNodeWithText("Fast Swap (< $100)").assertIsDisplayed()
    }

    @Test
    fun `wake word matcher recognizes hello and ticko standalone or inline commands`() {
        val helloOnly = WakeWordMatcher.match("Hello")
        assertTrue(helloOnly.matched)
        assertEquals("Hello", helloOnly.wakeWord)
        assertEquals("", helloOnly.trailingCommand)

        val tickoCommand = WakeWordMatcher.match("Ticko, buy $25 of SOL")
        assertTrue(tickoCommand.matched)
        assertEquals("Ticko", tickoCommand.wakeWord)
        assertEquals("buy $25 of SOL", tickoCommand.trailingCommand)

        val heyTico = WakeWordMatcher.match("Hey Tico what is trending on Solana?")
        assertTrue(heyTico.matched)
        assertEquals("Ticko", heyTico.wakeWord)
        assertEquals("what is trending on Solana?", heyTico.trailingCommand)

        val unrelated = WakeWordMatcher.match("Buy $10 of BONK")
        assertFalse(unrelated.matched)
    }

    @Test
    fun `build config ships zero coingecko api keys and routes via public or proxy url`() {
        val fieldNames = BuildConfig::class.java.declaredFields.map { it.name }.toSet()
        assertFalse(fieldNames.contains("COINGECKO_PRO_API_KEY"))
        assertFalse(fieldNames.contains("COINGECKO_DEMO_API_KEY"))
        val repo = MarketRepository()
        assertTrue(repo.coinGeckoBaseUrl.startsWith("https://"))
    }

    @Test
    fun `wallet connect gate renders bento grid, wallets grid, skip button and coingecko attribution`() {
        var connectClicked = false
        var skipClicked = false
        composeRule.setContent {
            VoiceTraderTheme {
                WalletConnectGateScreen(
                    state = VoiceTraderUiState(),
                    onConnectWallet = { connectClicked = true },
                    onSkipWallet = { skipClicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("wallet_connect_gate_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("gate_bento_grid").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gate_wallets_grid").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("coingecko_attribution_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gate_skip_wallet_button").performScrollTo().performClick()
        assertTrue(skipClicked)
        composeRule.onNodeWithTag("gate_connect_wallet_button").performScrollTo().performClick()
        assertTrue(connectClicked)
    }

    @Test
    fun `voice orb and wallet settings expose wake word toggles`() {
        var toggledWake = false
        composeRule.setContent {
            VoiceTraderTheme {
                VoiceOrbStageScreen(
                    state = VoiceTraderUiState(
                        isWakeWordArmed = true,
                        guardrails = GuardrailConfig(wakeWordEnabled = true)
                    ),
                    onClose = {},
                    onToggleVoice = {},
                    onStopSpeaking = {},
                    onOpenChatBox = {},
                    onToggleInlineInput = {},
                    onSubmitTextFallback = {},
                    onToggleWakeWord = { toggledWake = true }
                )
            }
        }
        composeRule.onNodeWithTag("wake_word_toggle_pill").assertIsDisplayed().performClick()
        assertTrue(toggledWake)
    }
}
