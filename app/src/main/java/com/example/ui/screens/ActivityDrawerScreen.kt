package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PriceWatcherEntity
import com.example.data.local.StrategyOrderEntity
import com.example.data.local.TradeReceiptEntity
import com.example.domain.model.PortfolioHealthReport
import com.example.domain.model.RebalanceSuggestion
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.CoinGeckoAttributionBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class ActivitySectionTab(val label: String) {
    ALERTS("Alerts"),
    STRATEGIES("Strategies"),
    PORTFOLIO("Portfolio"),
    RECEIPTS("Receipts")
}

@Composable
fun ActivityDrawerScreen(
    state: VoiceTraderUiState,
    onToggleWatcher: (Long, Boolean) -> Unit,
    onDeleteWatcher: (Long) -> Unit,
    onCreateQuickDca: (String, Double, Int) -> Unit = { _, _, _ -> },
    onCreateQuickTakeProfit: (String, Double, Double) -> Unit = { _, _, _ -> },
    onToggleStrategy: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteStrategy: (Long) -> Unit = {},
    onExecuteStrategyNow: (StrategyOrderEntity) -> Unit = {},
    onRefreshPortfolio: () -> Unit = {},
    onExecuteRebalance: (RebalanceSuggestion) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var selectedTab by remember { mutableStateOf(ActivitySectionTab.ALERTS) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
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
                    iconRes = R.drawable.ic_3d_watcher_bell,
                    contentDescription = "Activity & Automation",
                    containerSize = 44.dp,
                    iconSize = 26.dp,
                    glowColor = EmberOrange
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Activity & Automation",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Real-time alerts, DCA/TP, & portfolio health",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        // 4-Tab Liquid Glass Segmented Bar
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ActivitySectionTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val countSuffix = when (tab) {
                        ActivitySectionTab.ALERTS -> if (state.watchers.isNotEmpty()) " (${state.watchers.size})" else ""
                        ActivitySectionTab.STRATEGIES -> if (state.strategies.isNotEmpty()) " (${state.strategies.size})" else ""
                        ActivitySectionTab.PORTFOLIO -> ""
                        ActivitySectionTab.RECEIPTS -> if (state.receipts.isNotEmpty()) " (${state.receipts.size})" else ""
                    }
                    LiquidGlassPill(
                        accentColor = if (isSelected) EmberOrange else null,
                        filledAccent = isSelected,
                        onClick = {
                            selectedTab = tab
                            if (tab == ActivitySectionTab.PORTFOLIO && state.portfolioHealth == null) {
                                onRefreshPortfolio()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("activity_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = "${tab.label}$countSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            ActivitySectionTab.ALERTS -> {
                item {
                    Text(
                        text = "PRICE ALERTS & CONDITIONAL WATCHERS (${state.watchers.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberOrange,
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                    )
                }

                if (state.watchers.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = "No active alerts or watchers yet. Try speaking \"Alert me if SOL hits 200\" or arm a dip watcher inside any Token Detail page.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.watchers, key = { it.id }) { watcher ->
                        WatcherGlassCard(
                            watcher = watcher,
                            onToggle = { active -> onToggleWatcher(watcher.id, active) },
                            onDelete = { onDeleteWatcher(watcher.id) }
                        )
                    }
                }
            }

            ActivitySectionTab.STRATEGIES -> {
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
                            Text(
                                text = "SMART VOICE DCA & AUTO-TAKE-PROFIT",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmberGlowBright,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Say \"Set weekly $25 DCA into SOL\" or \"Take profit on BONK at +25%\" — or arm a preset below:",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPill(
                                    accentColor = SolanaMint,
                                    onClick = { onCreateQuickDca("SOL", 25.0, 168) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_dca_sol_button")
                                ) {
                                    Text(
                                        text = "Weekly $25 SOL",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SolanaMint,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    )
                                }
                                LiquidGlassPill(
                                    accentColor = OrbCyan,
                                    onClick = { onCreateQuickDca("JUP", 10.0, 24) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_dca_jup_button")
                                ) {
                                    Text(
                                        text = "Daily $10 JUP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = OrbCyan,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    )
                                }
                                LiquidGlassPill(
                                    accentColor = EmberOrange,
                                    onClick = { onCreateQuickTakeProfit("SOL", 25.0, 25.0) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_tp_sol_button")
                                ) {
                                    Text(
                                        text = "TP +25% SOL",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmberOrange,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.strategies.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = "No recurring DCA or Take-Profit rules armed yet. Tap a preset above or command one with VoiceTrader.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.strategies, key = { "strat_${it.id}" }) { strategy ->
                        StrategyGlassCard(
                            strategy = strategy,
                            onToggle = { active -> onToggleStrategy(strategy.id, active) },
                            onDelete = { onDeleteStrategy(strategy.id) },
                            onExecuteNow = { onExecuteStrategyNow(strategy) }
                        )
                    }
                }
            }

            ActivitySectionTab.PORTFOLIO -> {
                item {
                    PortfolioHealthSection(
                        report = state.portfolioHealth,
                        isLoading = state.isLoadingPortfolio,
                        walletConnected = state.walletSession.isConnected,
                        onRefresh = onRefreshPortfolio,
                        onExecuteRebalance = onExecuteRebalance
                    )
                }
            }

            ActivitySectionTab.RECEIPTS -> {
                item {
                    Text(
                        text = "TRANSACTION LEDGER (${state.receipts.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoinGeckoGreen,
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                    )
                }

                if (state.receipts.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = "Completed Seed Vault / MWA swaps will appear here with Solscan and SolanaFM verification links.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.receipts, key = { it.id }) { receipt ->
                        ReceiptGlassCard(
                            receipt = receipt,
                            onOpenSolscan = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://solscan.io/tx/${receipt.signature}"))
                                )
                            },
                            onOpenSolanaFm = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://solana.fm/tx/${receipt.signature}"))
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WatcherGlassCard(
    watcher: PriceWatcherEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val totalSpan = abs(watcher.targetPriceUsd - watcher.baselinePriceUsd).takeIf { it > 0.0 } ?: 1.0
    val covered = abs(watcher.currentPriceUsd - watcher.baselinePriceUsd)
    val progress = (covered / totalSpan).toFloat().coerceIn(0.05f, 1f)

    LiquidGlassCard(
        elevated = watcher.isActive,
        accentGlow = if (watcher.isActive) EmberOrange else null,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_watcher_bell,
                    contentDescription = null,
                    containerSize = 38.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (watcher.alertOnly) {
                                "Alert: ${watcher.targetSymbol}"
                            } else {
                                "$${watcher.amountUsd.toInt()} ${watcher.sourceSymbol} -> ${watcher.targetSymbol}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Surface(
                            color = (if (watcher.alertOnly) SolanaMint else EmberOrange).copy(alpha = 0.16f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (watcher.alertOnly) "Price Alert" else "Auto-Swap",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (watcher.alertOnly) SolanaMint else EmberGlowBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Trigger ${watcher.triggerType} $${String.format("%.4f", watcher.targetPriceUsd)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = watcher.isActive,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = EmberOrange)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete watcher",
                        tint = tokens.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = if (watcher.isActive) EmberOrange else OrbViolet,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Current: $${String.format("%.4f", watcher.currentPriceUsd)} • ${if (watcher.isActive) "Armed" else "Triggered / Paused"}",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
private fun StrategyGlassCard(
    strategy: StrategyOrderEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onExecuteNow: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val isTakeProfit = strategy.strategyType == "TAKE_PROFIT"
    val accent = if (isTakeProfit) EmberGlowBright else SolanaMint
    val cadenceText = when {
        strategy.intervalHours <= 1 -> "Hourly"
        strategy.intervalHours <= 24 -> "Daily"
        else -> "Weekly"
    }

    LiquidGlassCard(
        elevated = strategy.isActive,
        accentGlow = if (strategy.isActive) accent else null,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .testTag("strategy_card_${strategy.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Apple3DIconBadge(
                    iconRes = if (isTakeProfit) R.drawable.ic_3d_shield_guard else R.drawable.ic_3d_swap_arrows,
                    contentDescription = null,
                    containerSize = 38.dp,
                    iconSize = 22.dp,
                    glowColor = accent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTakeProfit) {
                            "Take-Profit: ${strategy.sourceSymbol} +${strategy.targetGainPct.toInt()}%"
                        } else {
                            "$cadenceText $${strategy.amountUsd.toInt()} DCA -> ${strategy.targetSymbol}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (isTakeProfit) {
                            "Target $${String.format("%.4f", strategy.targetPriceUsd)} -> USDC • Now $${String.format("%.4f", strategy.currentPriceUsd)}"
                        } else {
                            "Runs: ${strategy.executedCount} • Current $${String.format("%.4f", strategy.currentPriceUsd)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = strategy.isActive,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = accent)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete strategy",
                        tint = tokens.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (strategy.isActive) "Active Schedule" else "Paused / Completed",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                LiquidGlassPill(
                    accentColor = EmberOrange,
                    onClick = onExecuteNow,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("execute_strategy_${strategy.id}")
                ) {
                    Text(
                        text = "Stage Now",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmberGlowBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PortfolioHealthSection(
    report: PortfolioHealthReport?,
    isLoading: Boolean,
    walletConnected: Boolean,
    onRefresh: () -> Unit,
    onExecuteRebalance: (RebalanceSuggestion) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val palette = listOf(EmberOrange, SolanaMint, OrbViolet, OrbCyan, CoinGeckoGreen)

    Column(
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(
            elevated = true,
            cornerGlow = SolanaMint,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("portfolio_health_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PORTFOLIO HEALTH REBALANCER",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolanaMint,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (report != null) {
                                "$${String.format("%,.2f", report.totalValueUsd)} On-Chain"
                            } else if (walletConnected) {
                                "Tap refresh to scan Solana SPLs"
                            } else {
                                "Connect Wallet to Scan Holdings"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CoinGeckoAttributionBadge(compact = true)
                    }
                    LiquidGlassPill(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("refresh_portfolio_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmberOrange
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh On-Chain Portfolio",
                                tint = EmberOrange
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (report != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Donut Allocation Ring
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(96.dp)
                        ) {
                            Canvas(modifier = Modifier.size(88.dp)) {
                                if (report.holdings.isEmpty()) {
                                    drawArc(
                                        color = EmberOrange.copy(alpha = 0.35f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                                    )
                                } else {
                                    var start = -90f
                                    report.holdings.forEachIndexed { idx, holding ->
                                        val sweep = ((holding.allocationPct / 100.0) * 360.0).toFloat().coerceAtLeast(6f)
                                        drawArc(
                                            color = palette[idx % palette.size],
                                            startAngle = start,
                                            sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                                            useCenter = false,
                                            style = Stroke(width = 16f, cap = StrokeCap.Round)
                                        )
                                        start += sweep
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${report.healthScore}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (report.healthScore >= 75) SolanaMint else EmberGlowBright
                                )
                                Text(
                                    text = "HEALTH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = report.riskSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            report.holdings.take(4).forEachIndexed { idx, h ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• ${h.symbol} (${String.format("%.1f", h.allocationPct)}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette[idx % palette.size],
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$${String.format("%.2f", h.valueUsd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (report.suggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "RECOMMENDED REBALANCE MOVES",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmberOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        report.suggestions.forEach { sug ->
                            LiquidGlassCard(
                                accentGlow = EmberOrange,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = sug.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = sug.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { onExecuteRebalance(sug) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Stage $${sug.amountUsd.toInt()} ${sug.fromSymbol} -> ${sug.toSymbol}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptGlassCard(
    receipt: TradeReceiptEntity,
    onOpenSolscan: () -> Unit,
    onOpenSolanaFm: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val dateStr = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(receipt.timestamp))
    LiquidGlassCard(
        accentGlow = tokens.deltaPositive,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Apple3DIconBadge(
                        iconRes = R.drawable.ic_3d_swap_arrows,
                        contentDescription = null,
                        containerSize = 34.dp,
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${receipt.inputAmountFormatted} ${receipt.inputSymbol} -> ${receipt.outputAmountFormatted} ${receipt.outputSymbol}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.deltaPositive
                    )
                }
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Via ${receipt.dexRoute} • ${receipt.signature.take(10)}...${receipt.signature.takeLast(8)}",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassPill(onClick = onOpenSolscan) {
                    Text(
                        text = "Solscan",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberOrange,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                LiquidGlassPill(onClick = onOpenSolanaFm) {
                    Text(
                        text = "SolanaFM",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrbViolet,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
