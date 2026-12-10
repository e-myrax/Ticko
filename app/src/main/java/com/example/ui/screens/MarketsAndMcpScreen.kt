package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.intelligence.SolanaTradingIntelligence
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.WhaleRadarEntry
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.RugPullShieldBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

@Composable
fun MarketsAndMcpScreen(
    state: VoiceTraderUiState,
    onRefresh: () -> Unit,
    onSelectTokenDetail: (TokenMarketSnapshot) -> Unit,
    onQuickBuyToken: (TokenMarketSnapshot) -> Unit,
    onRunSectorQuery: (String) -> Unit,
    onRunMcpQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var searchFilter by remember { mutableStateOf("") }
    var mcpPrompt by remember { mutableStateOf("What is the top Solana DePIN token?") }
    var showWhaleRadar by remember { mutableStateOf(false) }

    val filteredPools = remember(state.trendingPools, searchFilter) {
        if (searchFilter.isBlank()) state.trendingPools
        else state.trendingPools.filter {
            it.symbol.contains(searchFilter, ignoreCase = true) ||
                it.name.contains(searchFilter, ignoreCase = true) ||
                it.dexName.contains(searchFilter, ignoreCase = true)
        }
    }

    val filteredRadar = remember(state.whaleRadar, searchFilter) {
        if (searchFilter.isBlank()) state.whaleRadar
        else state.whaleRadar.filter {
            it.pool.symbol.contains(searchFilter, ignoreCase = true) ||
                it.signalLabel.contains(searchFilter, ignoreCase = true) ||
                it.pool.dexName.contains(searchFilter, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("markets_lazy_column"),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_coingecko_pulse,
                    contentDescription = "CoinGecko Markets",
                    containerSize = 44.dp,
                    iconSize = 26.dp,
                    glowColor = CoinGeckoGreen
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Solana Markets & MCP",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Live CoinGecko v3 • Tap any token for chart",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                LiquidGlassPill(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_markets_button")
                ) {
                    if (state.isLoadingMarkets) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = EmberOrange
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh CoinGecko data",
                            tint = EmberOrange
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchFilter,
                onValueChange = { searchFilter = it },
                placeholder = { Text("Filter pools by ticker or DEX (e.g. BONK, Raydium)", color = tokens.textSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = tokens.textSecondary) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberOrange,
                    unfocusedBorderColor = tokens.borderHighlight,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
            )
        }

        if (!state.marketError.isNullOrBlank()) {
            item {
                LiquidGlassCard(
                    accentGlow = AlertCrimson,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = state.marketError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlertCrimson,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Core Solana Assets Glass Strip
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "CORE SOLANA ASSETS",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmberOrange
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.corePrices) { token ->
                        CoreAssetGlassCard(
                            token = token,
                            onClick = { onSelectTokenDetail(token) }
                        )
                    }
                }
            }
        }

        // Sector Intelligence Pills
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "SECTOR INTELLIGENCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = CoinGeckoGreen
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("DePIN", "AI Agents", "Solana Meme").forEach { sector ->
                        LiquidGlassPill(
                            onClick = { onRunSectorQuery(sector) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = sector,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                state.sectorSummary?.let { summary ->
                    Spacer(modifier = Modifier.height(10.dp))
                    LiquidGlassCard(
                        elevated = true,
                        accentGlow = CoinGeckoGreen,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = summary.categoryName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CoinGeckoGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format("%+.2f%% 24h", summary.change24hPct),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (summary.change24hPct >= 0) tokens.deltaPositive else tokens.deltaNegative
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            summary.topCoins.forEach { coin ->
                                Text(
                                    text = "• ${coin.symbol} (${coin.name}) — $${String.format("%.4f", coin.priceUsd)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gemini + CoinGecko Remote MCP Server Glass Card
        item {
            LiquidGlassCard(
                elevated = true,
                cornerGlow = OrbViolet,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Apple3DIconBadge(
                            iconRes = R.drawable.ic_3d_ai_spark,
                            contentDescription = "CoinGecko MCP + Gemini",
                            containerSize = 38.dp,
                            iconSize = 24.dp,
                            glowColor = OrbViolet
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Gemini + CoinGecko MCP",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${state.mcpTools.size} tools",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmberOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mcpPrompt,
                        onValueChange = { mcpPrompt = it },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmberOrange,
                            unfocusedBorderColor = tokens.borderShadowEdge,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mcp_query_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onRunMcpQuery(mcpPrompt) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_mcp_button")
                    ) {
                        Text("Invoke CoinGecko MCP", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    if (!state.mcpLastOutput.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.mcpLastOutput,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Segmented Mode Switcher: Live Pools vs Whale Momentum Radar
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        accentColor = if (!showWhaleRadar) EmberOrange else null,
                        filledAccent = !showWhaleRadar,
                        onClick = { showWhaleRadar = false },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("markets_mode_pools")
                    ) {
                        Text(
                            text = "Live Pools (${filteredPools.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (!showWhaleRadar) Color.White else tokens.textPrimary,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    LiquidGlassPill(
                        accentColor = if (showWhaleRadar) OrbViolet else null,
                        filledAccent = showWhaleRadar,
                        onClick = { showWhaleRadar = true },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("markets_mode_radar")
                    ) {
                        Text(
                            text = "Whale Radar (${filteredRadar.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (showWhaleRadar) Color.White else tokens.textPrimary,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (showWhaleRadar) {
                        "WHALE & POOL MOMENTUM RADAR (1H VELOCITY)"
                    } else {
                        "ON-CHAIN SOLANA TRENDING POOLS (1H)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (showWhaleRadar) OrbCyan else EmberOrange
                )
            }
        }

        if (showWhaleRadar) {
            if (filteredRadar.isEmpty()) {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = "Syncing CoinGecko 1h pool transaction velocity & liquidity turnover...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredRadar, key = { "radar_${it.pool.poolAddress}_${it.pool.symbol}" }) { entry ->
                    WhaleRadarGlassRow(
                        entry = entry,
                        guardrails = state.guardrails,
                        onTapDetail = { onSelectTokenDetail(entry.pool) },
                        onTapQuickBuy = { onQuickBuyToken(entry.pool) }
                    )
                }
            }
        } else {
            items(filteredPools, key = { "${it.poolAddress}_${it.mintAddress}" }) { pool ->
                TrendingPoolGlassRow(
                    pool = pool,
                    guardrails = state.guardrails,
                    onTapDetail = { onSelectTokenDetail(pool) },
                    onTapQuickBuy = { onQuickBuyToken(pool) }
                )
            }
        }
    }
}

@Composable
private fun CoreAssetGlassCard(
    token: TokenMarketSnapshot,
    onClick: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val isPos = token.priceChange24h >= 0.0
    val priceFormatted = if (token.priceUsd < 0.01 && token.priceUsd > 0.0) {
        String.format("%.6f", token.priceUsd)
    } else {
        String.format("%.2f", token.priceUsd)
    }
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        modifier = Modifier.width(152.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_solana_badge,
                    contentDescription = token.symbol,
                    containerSize = 32.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(10.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = token.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = glass.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$$priceFormatted",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = glass.textPrimary
            )
            Text(
                text = String.format("%+.2f%%", token.priceChange24h),
                style = MaterialTheme.typography.labelSmall,
                color = if (isPos) glass.deltaPositive else glass.deltaNegative
            )
        }
    }
}

@Composable
private fun TrendingPoolGlassRow(
    pool: TokenMarketSnapshot,
    guardrails: GuardrailConfig,
    onTapDetail: () -> Unit,
    onTapQuickBuy: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val passesLiquidity = pool.reserveInUsd >= guardrails.minPoolLiquidityUsd
    val priceText = if (pool.priceUsd < 0.01) String.format("%.6f", pool.priceUsd) else String.format("%.3f", pool.priceUsd)
    val shield = remember(pool, guardrails) {
        SolanaTradingIntelligence.assessTokenSafety(pool, guardrails)
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        accentGlow = if (passesLiquidity) null else AlertCrimson,
        onClick = onTapDetail,
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Apple3DIconBadge(
                iconRes = if (passesLiquidity) R.drawable.ic_3d_coingecko_pulse else R.drawable.ic_3d_shield_guard,
                contentDescription = pool.symbol,
                containerSize = 42.dp,
                iconSize = 26.dp,
                glowColor = if (passesLiquidity) CoinGeckoGreen else AlertCrimson
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${pool.symbol} • ${pool.dexName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RugPullShieldBadge(assessment = shield, symbol = pool.symbol)
                    Text(
                        text = "Liq $${formatCompact(pool.reserveInUsd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (passesLiquidity) glass.textSecondary else AlertCrimson
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$$priceText",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = glass.textPrimary
                )
                Text(
                    text = String.format("%+.1f%%", pool.priceChange24h),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (pool.priceChange24h >= 0) glass.deltaPositive else glass.deltaNegative
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            LiquidGlassPill(
                accentColor = EmberOrange,
                onClick = onTapQuickBuy
            ) {
                Text(
                    text = "Buy",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmberOrange,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun WhaleRadarGlassRow(
    entry: WhaleRadarEntry,
    guardrails: GuardrailConfig,
    onTapDetail: () -> Unit,
    onTapQuickBuy: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val pool = entry.pool
    val shield = remember(pool, guardrails) {
        SolanaTradingIntelligence.assessTokenSafety(pool, guardrails)
    }
    val signalColor = when (entry.signalLabel) {
        "Whale Surge" -> EmberGlowBright
        "Breakout Flow" -> SolanaMint
        else -> OrbCyan
    }

    LiquidGlassCard(
        elevated = true,
        accentGlow = signalColor,
        cornerGlow = signalColor,
        shape = RoundedCornerShape(22.dp),
        onClick = onTapDetail,
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .testTag("whale_radar_card_${pool.symbol}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = signalColor.copy(alpha = 0.20f),
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${entry.velocityScore}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = signalColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pool.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = glass.textPrimary
                    )
                    Surface(
                        color = signalColor.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = entry.signalLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = signalColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RugPullShieldBadge(assessment = shield, symbol = "radar_${pool.symbol}")
                    Text(
                        text = "${pool.txCount1h} txs/1h • ${String.format("%.1fx", entry.turnoverRatio)} vol/liq",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format("%+.1f%% 1h", pool.priceChange1h),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (pool.priceChange1h >= 0) glass.deltaPositive else glass.deltaNegative
                )
                Spacer(modifier = Modifier.height(4.dp))
                LiquidGlassPill(
                    accentColor = EmberOrange,
                    onClick = onTapQuickBuy
                ) {
                    Text(
                        text = "Swap",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmberOrange,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

private fun formatCompact(value: Double): String = when {
    value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000)
    value >= 1_000 -> String.format("%.1fK", value / 1_000)
    else -> String.format("%.0f", value)
}
