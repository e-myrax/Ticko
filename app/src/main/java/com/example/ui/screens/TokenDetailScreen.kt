package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.NotificationsNone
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.intelligence.SolanaTradingIntelligence
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.RiskTier
import com.example.domain.model.TokenMarketSnapshot
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.CoinGeckoAttributionBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.RugPullShieldBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint
import kotlin.math.roundToInt

/**
 * Companion Screen 5: Dedicated Token Detail with interactive scrubbable OHLCV chart,
 * Pre-Trade Rug-Pull & Liquidity Risk Shield, Quick Swap Sizing, and Alert/Watcher Arming.
 */
@Composable
fun TokenDetailScreen(
    token: TokenMarketSnapshot?,
    isLoading: Boolean,
    guardrails: GuardrailConfig = GuardrailConfig(),
    onBack: () -> Unit,
    onStageSwap: (TokenMarketSnapshot, Double) -> Unit,
    onArmWatcher: (TokenMarketSnapshot, Double, Double) -> Unit,
    onArmAlertOnly: (TokenMarketSnapshot) -> Unit = {},
    onAskGeminiAboutToken: (TokenMarketSnapshot) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    var selectedUsdAmount by remember(token?.mintAddress) { mutableDoubleStateOf(10.0) }
    var scrubbedIndex by remember(token?.mintAddress) { mutableStateOf<Int?>(null) }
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

            val shield = remember(token, guardrails) {
                SolanaTradingIntelligence.assessTokenSafety(token, guardrails)
            }

            // Hero Token Price & Interactive Chart Card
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

                    val displayedPrice = scrubbedIndex?.let { idx ->
                        token.ohlcvCloses.getOrNull(idx)
                    } ?: token.priceUsd
                    val formattedPrice = formatDetailPrice(displayedPrice)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$$formattedPrice",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        if (scrubbedIndex != null && token.ohlcvCloses.size >= 2) {
                            val base = token.ohlcvCloses.first().takeIf { it > 0.0 } ?: displayedPrice
                            val pctDelta = if (base > 0.0) ((displayedPrice - base) / base) * 100.0 else 0.0
                            Text(
                                text = String.format("Candle #%d (%+.2f%%)", scrubbedIndex!! + 1, pctDelta),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = EmberGlowBright
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (token.ohlcvCloses.size >= 2) {
                        Text(
                            text = "COINGECKO 60M CURVE • DRAG TO INSPECT",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpandedOhlcvAreaChart(
                            points = token.ohlcvCloses,
                            scrubIndex = scrubbedIndex,
                            onScrubChange = { scrubbedIndex = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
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

            // Pre-Trade Rug-Pull & Liquidity Risk Shield Card
            val shieldAccent = when (shield.tier) {
                RiskTier.SAFE -> SolanaMint
                RiskTier.CAUTION -> EmberGlowBright
                RiskTier.HIGH_RISK -> AlertCrimson
            }
            LiquidGlassCard(
                elevated = true,
                accentGlow = shieldAccent,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("token_shield_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Apple3DIconBadge(
                                iconRes = R.drawable.ic_3d_shield_guard,
                                contentDescription = "Liquidity Shield",
                                containerSize = 38.dp,
                                iconSize = 22.dp,
                                glowColor = shieldAccent
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Liquidity & Rug-Pull Shield",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = shield.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                        RugPullShieldBadge(assessment = shield, symbol = token.symbol)
                    }
                    if (shield.flags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            shield.flags.forEach { flag ->
                                Surface(
                                    color = tokens.pillFill,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = flag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ON-CHAIN TELEMETRY",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoinGeckoGreen,
                            fontWeight = FontWeight.Bold
                        )
                        CoinGeckoAttributionBadge(compact = true)
                    }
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
                                modifier = Modifier.size(48.dp)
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

            // Swap Amount Selector + Primary Trade / Watcher / Alert Actions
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

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { onArmAlertOnly(token) },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_arm_alert_only_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = SolanaMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Price Alert Only (+5% Target)",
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
    scrubIndex: Int?,
    onScrubChange: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .pointerInput(points) {
                detectTapGestures(
                    onTap = { offset ->
                        if (points.size >= 2 && size.width > 0) {
                            val idx = ((offset.x / size.width.toFloat()) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            onScrubChange(if (scrubIndex == idx) null else idx)
                        }
                    }
                )
            }
            .pointerInput(points) {
                detectHorizontalDragGestures(
                    onDragEnd = { onScrubChange(null) },
                    onDragCancel = { onScrubChange(null) }
                ) { change, _ ->
                    if (points.size >= 2 && size.width > 0) {
                        val idx = ((change.position.x / size.width.toFloat()) * (points.size - 1))
                            .roundToInt()
                            .coerceIn(0, points.lastIndex)
                        onScrubChange(idx)
                    }
                }
            }
    ) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: return@Canvas
        val maxVal = points.maxOrNull() ?: return@Canvas
        val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (points.size - 1).toFloat()

        val linePath = Path()
        val fillPath = Path()
        val coords = points.mapIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = ((value - minVal) / range).toFloat()
            val y = size.height - (normalizedY * size.height * 0.82f) - size.height * 0.09f
            Offset(x, y)
        }
        coords.forEachIndexed { idx, pt ->
            if (idx == 0) {
                linePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, size.height)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                linePath.lineTo(pt.x, pt.y)
                fillPath.lineTo(pt.x, pt.y)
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

        val focusIdx = scrubIndex?.coerceIn(0, coords.lastIndex)
        if (focusIdx != null) {
            val focus = coords[focusIdx]
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(focus.x, 0f),
                end = Offset(focus.x, size.height),
                strokeWidth = 2.5f
            )
            drawCircle(color = EmberOrange.copy(alpha = 0.32f), radius = 16f, center = focus)
            drawCircle(color = Color.White, radius = 7f, center = focus)
        } else {
            val last = coords.last()
            drawCircle(color = SolanaMint, radius = 7f, center = last)
        }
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

private fun formatDetailPrice(price: Double): String = when {
    price <= 0.0 -> "0.00"
    price < 0.0001 -> String.format("%.8f", price)
    price < 1.0 -> String.format("%.4f", price)
    else -> String.format("%.2f", price)
}

private fun formatDetailUsd(value: Double): String = when {
    value >= 1_000_000_000 -> String.format("%.2fB", value / 1_000_000_000)
    value >= 1_000_000 -> String.format("%.2fM", value / 1_000_000)
    value >= 1_000 -> String.format("%.1fK", value / 1_000)
    else -> String.format("%.0f", value)
}
