package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PriceWatcherEntity
import com.example.data.local.TradeReceiptEntity
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun ActivityDrawerScreen(
    state: VoiceTraderUiState,
    onToggleWatcher: (Long, Boolean) -> Unit,
    onDeleteWatcher: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current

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
                    contentDescription = "Watchers and Activity",
                    containerSize = 44.dp,
                    iconSize = 26.dp,
                    glowColor = EmberOrange
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Watchers & Activity",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "WorkManager triggers & Solana receipts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        item {
            Text(
                text = "CONDITIONAL PRICE WATCHERS (${state.watchers.size})",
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
                        text = "No active watchers yet. Ask VoiceTrader \"Swap $5 of SOL to JUP if SOL hits 190\" or arm one inside any Token Detail view.",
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

        item {
            Spacer(modifier = Modifier.height(6.dp))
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
                    Text(
                        text = "$${watcher.amountUsd.toInt()} ${watcher.sourceSymbol} -> ${watcher.targetSymbol}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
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
                text = "Current: $${String.format("%.4f", watcher.currentPriceUsd)} • ${if (watcher.isActive) "Armed" else "Paused / Triggered"}",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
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
