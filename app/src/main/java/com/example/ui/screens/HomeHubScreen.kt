package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.intelligence.SolanaTradingIntelligence
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.WhaleRadarEntry
import com.example.ui.AppScreen
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.CoinGeckoAttributionBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.RugPullShieldBadge
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberDeep
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

private data class HomeQuickCard(
    val title: String,
    @DrawableRes val iconRes: Int,
    val glowColor: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeHubScreen(
    state: VoiceTraderUiState,
    onOpenVoiceOrb: () -> Unit,
    onOpenChatBox: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onOpenTokenDetail: (TokenMarketSnapshot) -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onConnectAndBrief: () -> Unit = {},
    onQuickTradeToken: (TokenMarketSnapshot) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var draftPrompt by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val tradeableCarouselState = rememberLazyListState()
    val analysisCarouselState = rememberLazyListState()

    val quickCards = listOf(
        HomeQuickCard(
            title = "Discover trending Solana pools",
            iconRes = R.drawable.ic_3d_coingecko_pulse,
            glowColor = EmberOrange,
            onClick = { onSubmitPrompt("What is the top trending token on Solana right now?") }
        ),
        HomeQuickCard(
            title = "Analyze DePIN & AI crypto sectors",
            iconRes = R.drawable.ic_3d_ai_spark,
            glowColor = OrbViolet,
            onClick = { onSubmitPrompt("How are AI and DePIN tokens performing today?") }
        ),
        HomeQuickCard(
            title = "Arm conditional price watcher",
            iconRes = R.drawable.ic_3d_watcher_bell,
            glowColor = EmberGlowBright,
            onClick = { onNavigate(AppScreen.WATCHERS_ACTIVITY) }
        ),
        HomeQuickCard(
            title = "Scan token mint via QR or NFC",
            iconRes = R.drawable.ic_3d_scanner_lens,
            glowColor = OrbCyan,
            onClick = onOpenScanner
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // 1. Top Header Bar (Avatar + Welcome + Circular Bell & Settings/Wallet Buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onNavigate(AppScreen.WALLET_SETTINGS) }
                        .padding(vertical = 4.dp)
                        .testTag("open_wallet_settings_pill")
                ) {
                    Apple3DIconBadge(
                        iconRes = if (state.walletSession.hasGenesisToken) {
                            R.drawable.ic_3d_genesis_crown
                        } else {
                            R.drawable.ic_3d_solana_badge
                        },
                        contentDescription = "VoiceTrader Wallet",
                        containerSize = 44.dp,
                        iconSize = 26.dp,
                        shape = CircleShape,
                        glowColor = EmberOrange
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (state.walletSession.isConnected) {
                                state.walletSession.shortAddress
                            } else {
                                "CoinGecko VoiceTrader"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.walletSession.isConnected) {
                                "${String.format("%.2f", state.walletSession.solBalance)} SOL Ready"
                            } else {
                                "Welcome back"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassPill(
                        onClick = { onNavigate(AppScreen.WATCHERS_ACTIVITY) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_watchers_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Watchers & Alerts",
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            if (state.watchers.any { it.isActive }) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(EmberOrange)
                                )
                            }
                        }
                    }

                    LiquidGlassPill(
                        onClick = { onNavigate(AppScreen.WALLET_SETTINGS) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_wallet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Wallet & Security",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 2. Editorial Display Headline (Mirrors Mockup #2 / #3 Left Screen)
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = tokens.textPrimary, fontWeight = FontWeight.Bold)) {
                        append("What are we\n")
                    }
                    withStyle(SpanStyle(color = tokens.textPrimary.copy(alpha = 0.88f), fontWeight = FontWeight.SemiBold)) {
                        append("trading today?")
                    }
                },
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 33.sp,
                    lineHeight = 39.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle live CoinGecko pulse badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(
                    accentColor = EmberOrange,
                    onClick = onOpenVoiceOrb
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_ai_spark),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Voice Stage",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmberGlowBright
                        )
                    }
                }

                if (state.isWakeWordArmed || state.guardrails.wakeWordEnabled) {
                    LiquidGlassPill(
                        accentColor = SolanaMint,
                        onClick = onOpenVoiceOrb,
                        modifier = Modifier.testTag("home_wake_word_pill")
                    ) {
                        Text(
                            text = if (state.isWakeWordArmed) "Hello / Ticko Armed" else "Hello / Ticko Ready",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SolanaMint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (state.conversation.isNotEmpty()) {
                    LiquidGlassPill(
                        accentColor = OrbViolet,
                        onClick = onOpenChatBox
                    ) {
                        Text(
                            text = "Open Chat (${state.conversation.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // VoiceTrader App Purpose & Connect -> Conversational Check-In Card
            val overviewCta = when {
                !state.walletSession.isConnected -> "Connect Wallet & Start AI Chat"
                !state.hasPostConnectAiConversation -> "Chat with AI Before Trading"
                else -> "Open Live AI Trade Desk"
            }
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                elevated = true,
                cornerGlow = if (state.walletSession.isConnected) SolanaMint else EmberOrange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_overview_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Apple3DIconBadge(
                            iconRes = R.drawable.ic_3d_shield_guard,
                            contentDescription = "VoiceTrader Solana AI",
                            containerSize = 40.dp,
                            iconSize = 24.dp,
                            glowColor = if (state.walletSession.isConnected) SolanaMint else EmberOrange
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VoiceTrader AI Terminal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Analyze live CoinGecko Solana markets, converse with Gemini AI, and sign Jupiter swaps with Seed Vault protection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onConnectAndBrief,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.walletSession.isConnected && state.hasPostConnectAiConversation) {
                                SolanaMint.copy(alpha = 0.20f)
                            } else {
                                EmberOrange
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("connect_and_converse_button")
                    ) {
                        Text(
                            text = overviewCta,
                            color = if (state.walletSession.isConnected && state.hasPostConnectAiConversation) {
                                SolanaMint
                            } else {
                                Color.White
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Carousel 1: Tradeable Solana Assets with Live Analysis & Quick Swap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ANALYZE & TRADE ON SOLANA",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    CoinGeckoAttributionBadge(compact = true)
                }
                Text(
                    text = "All Markets",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberGlowBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onNavigate(AppScreen.MARKETS) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val liveTokens = (state.corePrices + state.trendingPools).distinctBy { it.symbol }
            if (liveTokens.isEmpty()) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tradeable_analysis_carousel")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Apple3DIconBadge(
                            iconRes = R.drawable.ic_3d_coingecko_pulse,
                            contentDescription = "CoinGecko Sync",
                            containerSize = 38.dp,
                            iconSize = 22.dp,
                            glowColor = CoinGeckoGreen
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Syncing tradeable Solana pools & live CoinGecko analysis...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            } else {
                LazyRow(
                    state = tradeableCarouselState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = tradeableCarouselState),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tradeable_analysis_carousel")
                ) {
                    items(liveTokens, key = { "${it.symbol}_${it.mintAddress}" }) { snap ->
                        val radarMatch = state.whaleRadar.firstOrNull {
                            it.pool.symbol.equals(snap.symbol, ignoreCase = true)
                        }
                        TradeableAnalysisCarouselCard(
                            snap = snap,
                            guardrails = state.guardrails,
                            radarEntry = radarMatch,
                            onInspect = { onOpenTokenDetail(snap) },
                            onAnalyze = {
                                onSubmitPrompt(
                                    "Analyze ${snap.symbol} (${snap.name}) pool liquidity, 24h momentum, and trade risk."
                                )
                            },
                            onQuickTrade = { onQuickTradeToken(snap) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Carousel 2: AI Market Analysis Shortcuts
            Text(
                text = "AI ANALYSIS SHORTCUTS",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                state = analysisCarouselState,
                flingBehavior = rememberSnapFlingBehavior(lazyListState = analysisCarouselState),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickCards) { card ->
                    LiquidGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        elevated = true,
                        cornerGlow = card.glowColor,
                        onClick = card.onClick,
                        modifier = Modifier
                            .width(146.dp)
                            .height(120.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Image(
                                painter = painterResource(card.iconRes),
                                contentDescription = card.title,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scanned Mint Quick Banner when CameraX / NFC detects an address
            AnimatedVisibility(visible = !state.scannedMintAddress.isNullOrBlank()) {
                val mint = state.scannedMintAddress.orEmpty()
                LiquidGlassCard(
                    accentGlow = SolanaMint,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Apple3DIconBadge(
                            iconRes = R.drawable.ic_3d_scanner_lens,
                            contentDescription = "Scanned token",
                            containerSize = 38.dp,
                            iconSize = 22.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Contract Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolanaMint,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${mint.take(8)}...${mint.takeLast(8)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                        }
                        Button(
                            onClick = { onSubmitPrompt("Buy $10 of this") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                            shape = CircleShape,
                            modifier = Modifier.testTag("buy_scanned_button")
                        ) {
                            Text("Buy $10", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // 5. Large Docked Glass Prompt Composer Box (Always pinned at bottom like Mockup #2)
        LiquidGlassCard(
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            accentGlow = EmberOrange.copy(alpha = 0.45f),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
        ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (draftPrompt.isEmpty()) {
                            Text(
                                text = "Ask AI a question or describe a trade...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textSecondary
                            )
                        }
                        BasicTextField(
                            value = draftPrompt,
                            onValueChange = { draftPrompt = it },
                            maxLines = 3,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                            cursorBrush = SolidColor(EmberOrange),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (draftPrompt.isNotBlank()) {
                                        onSubmitPrompt(draftPrompt)
                                        draftPrompt = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("command_input_field")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassPill(
                                onClick = onOpenScanner,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("open_scanner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = "Scan QR or NFC",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            LiquidGlassPill(
                                onClick = onOpenChatBox,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.activeAiModel?.replace("gemini-", "Gemini ") ?: "Gemini 4 • Chat",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val hasDraft = draftPrompt.isNotBlank()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(12.dp, CircleShape, ambientColor = EmberOrange, spotColor = EmberOrange)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(colors = listOf(EmberGlowBright, EmberOrange, EmberDeep))
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    if (hasDraft) {
                                        onSubmitPrompt(draftPrompt)
                                        draftPrompt = ""
                                    } else {
                                        onOpenVoiceOrb()
                                    }
                                }
                                .testTag(if (hasDraft) "send_command_button" else "voice_orb_button")
                        ) {
                            if (hasDraft) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send prompt",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.ic_3d_mic_orb),
                                    contentDescription = "Launch Voice Orb",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TradeableAnalysisCarouselCard(
    snap: TokenMarketSnapshot,
    guardrails: GuardrailConfig,
    radarEntry: WhaleRadarEntry?,
    onInspect: () -> Unit,
    onAnalyze: () -> Unit,
    onQuickTrade: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val isPositive = snap.priceChange24h >= 0.0
    val deltaColor = if (isPositive) SolanaMint else com.example.ui.theme.AlertCrimson
    val shield = remember(snap, guardrails) {
        SolanaTradingIntelligence.assessTokenSafety(snap, guardrails)
    }
    val analysisVerdict = when {
        radarEntry != null && radarEntry.velocityScore >= 70 -> "${radarEntry.signalLabel} • Vel ${radarEntry.velocityScore}"
        snap.priceChange24h >= 5.0 -> "Upward momentum • active pool"
        snap.priceChange24h <= -5.0 -> "Pullback zone • check support"
        else -> "Steady flow • tradable on Jupiter"
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        elevated = true,
        cornerGlow = if (isPositive) EmberOrange else OrbViolet,
        onClick = onInspect,
        modifier = Modifier
            .width(256.dp)
            .testTag("tradeable_card_${snap.symbol}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = snap.symbol,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = tokens.pillFill,
                            shape = CircleShape
                        ) {
                            Text(
                                text = snap.categoryLabel.ifBlank { "Solana" },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = snap.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = deltaColor.copy(alpha = 0.16f),
                    shape = CircleShape
                ) {
                    Text(
                        text = String.format("%+.1f%%", snap.priceChange24h),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = deltaColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$${formatCarouselPrice(snap.priceUsd)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                if (snap.ohlcvCloses.size >= 2) {
                    OhlcvSparkline(
                        points = snap.ohlcvCloses,
                        modifier = Modifier
                            .width(90.dp)
                            .height(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RugPullShieldBadge(assessment = shield, symbol = snap.symbol)
                Text(
                    text = "Liq $${formatCarouselUsd(snap.reserveInUsd)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = analysisVerdict,
                style = MaterialTheme.typography.labelSmall,
                color = EmberGlowBright,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(
                    onClick = onAnalyze,
                    accentColor = OrbViolet,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("carousel_analyze_${snap.symbol}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = "Analyze ${snap.symbol}",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Analyze",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(EmberOrange)
                        .clickable(onClick = onQuickTrade)
                        .testTag("carousel_swap_${snap.symbol}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Quick Swap ${snap.symbol}",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Swap $10",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun formatCarouselPrice(price: Double): String = when {
    price <= 0.0 -> "0.00"
    price < 0.0001 -> String.format("%.6f", price)
    price < 1.0 -> String.format("%.4f", price)
    else -> String.format("%.2f", price)
}

private fun formatCarouselUsd(value: Double): String = when {
    value >= 1_000_000_000 -> String.format("%.1fB", value / 1_000_000_000)
    value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000)
    value >= 1_000 -> String.format("%.1fK", value / 1_000)
    else -> String.format("%.0f", value)
}

