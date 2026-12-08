package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.TokenMarketSnapshot
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

/**
 * Companion Screen 5: Dedicated Token Detail, Live OHLCV Price Chart, Pool Liquidity,
 * Quick Swap Sizing, and 1-Tap Automated Watcher Arming.
 */
@Composable
fun TokenDetailScreen(
    token: TokenMarketSnapshot?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onStageSwap: (TokenMarketSnapshot, Double) -> Unit,
    onArmWatcher: (TokenMarketSnapshot, Double, Double) -> Unit,
    onAskGeminiAboutToken: (TokenMarketSnapshot) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var selectedUsdAmount by remember(token?.mintAddress) { mutableDoubleStateOf(10.0) }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassPill(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("token_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tokens.textPrimary
                    )
                }

                Text(
                    text = token?.symbol ?: "Token Detail",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )

                LiquidGlassPill(
                    accentColor = OrbViolet,
                    onClick = { if (token != null) onAskGeminiAboutToken(token) }
                ) {
                    Text(
                        text = "Ask AI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (token == null) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = EmberOrange)
                        } else {
                            Text(
                                text = "Token telemetry unavailable on CoinGecko.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
                return@Column
            }

            // Hero Token Price & Category Card
            LiquidGlassCard(
                elevated = true,
                cornerGlow = EmberOrange,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Apple3DIconBadge(
                            iconRes = R.drawable.ic_3d_solana_badge,
                            contentDescription = token.symbol,
                            containerSize = 48.dp,
                            iconSize = 28.dp,
                            glowColor = EmberOrange
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${token.name} (${token.symbol})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${token.categoryLabel} • ${token.dexName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        Surface(
                            color = (if (token.priceChange24h >= 0) tokens.deltaPositive else tokens.deltaNegative).copy(alpha = 0.16f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = String.format("%+.2f%% 24h", token.priceChange24h),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (token.priceChange24h >= 0) tokens.deltaPositive else tokens.deltaNegative,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val formattedPrice = when {
                        token.priceUsd <= 0.0 -> "0.00"
                        token.priceUsd < 0.0001 -> String.format("%.8f", token.priceUsd)
                        token.priceUsd < 1.0 -> String.format("%.4f", token.priceUsd)
                        else -> String.format("%.2f", token.priceUsd)
                    }
                    Text(
                        text = "$$formattedPrice",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Expanded Gradient OHLCV Chart
                    if (token.ohlcvCloses.size >= 2) {
                        Text(
                            text = "COINGECKO 60M ON-CHAIN CURVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpandedOhlcvAreaChart(
                            points = token.ohlcvCloses,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        )
                    } else if (isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmberOrange)
                            Text(
                                text = "Loading 60m CoinGecko OHLCV chart...",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // On-Chain Pool Telemetry Grid
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ON-CHAIN TELEMETRY",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGeckoGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DetailStatCell("Pool Liquidity", "$${formatDetailUsd(token.reserveInUsd)}")
                        DetailStatCell("24h Volume", "$${formatDetailUsd(token.volume24hUsd)}")
                        DetailStatCell("1h Txs", if (token.txCount1h > 0) "${token.txCount1h}" else "Live")
                    }
                    if (token.mintAddress.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "VERIFIED SOLANA MINT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = "${token.mintAddress.take(12)}...${token.mintAddress.takeLast(10)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textPrimary
                                )
                            }
                            LiquidGlassPill(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Mint", token.mintAddress))
                                    Toast.makeText(context, "Mint copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy mint address",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Swap Amount Selector + Primary Trade / Watcher Actions
            LiquidGlassCard(
                elevated = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "QUICK ORDER SIZE",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10.0, 25.0, 50.0, 100.0).forEach { amt ->
                            val selected = selectedUsdAmount == amt
                            LiquidGlassPill(
                                accentColor = if (selected) EmberOrange else null,
                                filledAccent = selected,
                                onClick = { selectedUsdAmount = amt },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$${amt.toInt()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else tokens.textPrimary,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { onStageSwap(token, selectedUsdAmount) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("detail_stage_swap_button")
                    ) {
                        Text(
                            text = "Stage $${selectedUsdAmount.toInt()} Swap via Jupiter",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { onArmWatcher(token, selectedUsdAmount, 5.0) },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_arm_watcher_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = EmberGlowBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Arm Watcher (-5% Dip Auto-Buy)",
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ExpandedOhlcvAreaChart(
    points: List<Double>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: return@Canvas
        val maxVal = points.maxOrNull() ?: return@Canvas
        val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (points.size - 1).toFloat()

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = ((value - minVal) / range).toFloat()
            val y = size.height - (normalizedY * size.height * 0.82f) - size.height * 0.09f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(EmberOrange.copy(alpha = 0.28f), OrbViolet.copy(alpha = 0.06f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(OrbViolet, EmberOrange, SolanaMint)),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        val lastY = size.height - (((points.last() - minVal) / range).toFloat() * size.height * 0.82f) - size.height * 0.09f
        drawCircle(color = SolanaMint, radius = 7f, center = Offset(size.width, lastY))
    }
}

@Composable
private fun DetailStatCell(label: String, value: String) {
    val tokens = LocalGlassTokens.current
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
    }
}

private fun formatDetailUsd(value: Double): String = when {
    value >= 1_000_000_000 -> String.format("%.2fB", value / 1_000_000_000)
    value >= 1_000_000 -> String.format("%.2fM", value / 1_000_000)
    value >= 1_000 -> String.format("%.1fK", value / 1_000)
    else -> String.format("%.0f", value)
}
