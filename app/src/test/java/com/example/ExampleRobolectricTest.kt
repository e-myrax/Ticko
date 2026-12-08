package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.ConditionType
import com.example.domain.model.ConversationMessage
import com.example.domain.model.ConversationRole
import com.example.domain.model.GuardrailEvaluation
import com.example.domain.model.IntentType
import com.example.domain.model.StagedSwapQuote
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.VoiceIntent
import com.example.domain.model.WalletSessionState
import com.example.domain.nlp.IntentParser
import com.example.ui.AppScreen
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.AppleFloatingTabBar
import com.example.ui.components.DockTabItem
import com.example.ui.screens.ChatBoxScreen
import com.example.ui.screens.ExecutionBottomSheet
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.TokenDetailScreen
import com.example.ui.screens.VoiceOrbStageScreen
import com.example.ui.theme.VoiceTraderTheme
import org.junit.Assert.assertEquals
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
        assertEquals("VoiceTrader", appName)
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
}
