package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.StrategyOrderEntity
import com.example.domain.model.StrategyConfigMode
import com.example.ui.VoiceTraderUiState
import com.example.ui.theme.EmberDeep
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategyConfigBottomSheet(
    state: VoiceTraderUiState,
    onCreateDca: (symbol: String, amountUsd: Double, intervalHours: Int) -> Unit,
    onCreateTakeProfit: (symbol: String, gainPercent: Double, amountUsd: Double) -> Unit,
    onToggleStrategy: (Long, Boolean) -> Unit,
    onDeleteStrategy: (Long) -> Unit,
    onExecuteStrategyNow: (StrategyOrderEntity) -> Unit,
    onTriggerVoiceCommand: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var selectedMode by remember(state.strategySheetMode) { mutableStateOf(state.strategySheetMode) }
    var symbolInput by remember { mutableStateOf("SOL") }
    var amountInput by remember { mutableStateOf("25") }
    var cadenceHours by remember { mutableIntStateOf(168) }
    var gainPercentInput by remember { mutableStateOf("25") }

    val availableSymbols = remember(state.corePrices, state.trendingPools) {
        val live = (state.corePrices + state.trendingPools)
            .map { it.symbol.uppercase() }
            .filter { it.isNotBlank() && it != "USDC" }
        (listOf("SOL", "JUP", "BONK", "WIF", "RAY") + live).distinct().take(8)
    }

    val liveSnapshot = remember(symbolInput, state.corePrices, state.trendingPools) {
        (state.corePrices + state.trendingPools).firstOrNull {
            it.symbol.equals(symbolInput.trim(), ignoreCase = true)
        }
    }
    val liveSpotPrice = liveSnapshot?.priceUsd?.takeIf { it > 0.0 }
        ?: if (symbolInput.equals("SOL", ignoreCase = true) && state.effectiveSolPriceUsd > 0.0) {
            state.effectiveSolPriceUsd
        } else 0.0

    val parsedAmountUsd = (amountInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val parsedGainPct = (gainPercentInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val cleanSymbol = symbolInput.trim().uppercase().ifBlank { "SOL" }

    val cadenceLabel = when (cadenceHours) {
        1 -> "hourly"
        24 -> "daily"
        else -> "weekly"
    }
    val spokenExampleCommand = if (selectedMode == StrategyConfigMode.DCA) {
        "Set $cadenceLabel $${parsedAmountUsd.toInt().coerceAtLeast(1)} DCA into $cleanSymbol"
    } else {
        "Take profit on $cleanSymbol at +${parsedGainPct.toInt().coerceAtLeast(1)}%"
    }

    val isFormValid = cleanSymbol.isNotBlank() &&
        parsedAmountUsd >= 1.0 &&
        (selectedMode == StrategyConfigMode.DCA || parsedGainPct >= 1.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (tokens.isLightGlass) Color(0xFFF6F8FC) else Color(0xFF100C15),
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("strategy_config_sheet")
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_strategy_auto,
                    contentDescription = "Smart Voice Strategy Configurator",
                    containerSize = 44.dp,
                    iconSize = 26.dp,
                    glowColor = OrbViolet
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart DCA & Auto-Take-Profit",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Portfolio & Voice Automation",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                        CoinGeckoAttributionBadge(compact = true)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Toggle: Smart DCA vs Auto Take-Profit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isDca = selectedMode == StrategyConfigMode.DCA
                LiquidGlassPill(
                    accentColor = if (isDca) SolanaMint else null,
                    filledAccent = isDca,
                    onClick = { selectedMode = StrategyConfigMode.DCA },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("strategy_mode_dca_pill")
                ) {
                    Text(
                        text = "Smart DCA",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDca) Color(0xFF062116) else tokens.textPrimary
                    )
                }

                LiquidGlassPill(
                    accentColor = if (!isDca) EmberOrange else null,
                    filledAccent = !isDca,
                    onClick = { selectedMode = StrategyConfigMode.TAKE_PROFIT },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("strategy_mode_tp_pill")
                ) {
                    Text(
                        text = "Auto Take-Profit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (!isDca) Color.White else tokens.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Token Quick Selector Strip + Custom Input
            Text(
                text = "TARGET SOLANA TOKEN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableSymbols.forEach { sym ->
                    val selected = cleanSymbol == sym
                    LiquidGlassPill(
                        accentColor = if (selected) SolanaMint else OrbViolet,
                        filledAccent = selected,
                        onClick = { symbolInput = sym },
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("strategy_token_pill_$sym")
                    ) {
                        Text(
                            text = sym,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color(0xFF062116) else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = symbolInput,
                onValueChange = { next -> symbolInput = next.uppercase().take(12) },
                label = { Text("Token Symbol") },
                placeholder = { Text("SOL, JUP, BONK...") },
                singleLine = true,
                supportingText = {
                    if (liveSpotPrice > 0.0) {
                        Text(
                            text = "Live CoinGecko spot: $${formatStrategyPrice(liveSpotPrice)}",
                            color = SolanaMint
                        )
                    } else {
                        Text(
                            text = "Resolves live Solana Mainnet price via CoinGecko",
                            color = tokens.textSecondary
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SolanaMint,
                    unfocusedBorderColor = tokens.borderHighlight,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strategy_symbol_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // USD Order Size Presets + Field
            Text(
                text = if (selectedMode == StrategyConfigMode.DCA) {
                    "RECURRING BUY AMOUNT (USDC)"
                } else {
                    "SELL ORDER SIZE ON TRIGGER (USD)"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = if (selectedMode == StrategyConfigMode.DCA) {
                    listOf("10", "25", "50", "100")
                } else {
                    listOf("25", "50", "100", "250")
                }
                presets.forEach { preset ->
                    val active = amountInput == preset
                    LiquidGlassPill(
                        accentColor = if (active) EmberOrange else OrbCyan,
                        filledAccent = active,
                        onClick = { amountInput = preset },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("strategy_amount_preset_$preset")
                    ) {
                        Text(
                            text = "$$preset",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else tokens.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = amountInput,
                onValueChange = { next ->
                    if (next.isEmpty() || next.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountInput = next
                    }
                },
                label = { Text("Order Amount (USD)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberOrange,
                    unfocusedBorderColor = tokens.borderHighlight,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strategy_amount_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedMode == StrategyConfigMode.DCA) {
                // DCA Cadence Selector
                Text(
                    text = "EXECUTION CADENCE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(1, "Hourly", "strategy_cadence_hourly"),
                        Triple(24, "Daily", "strategy_cadence_daily"),
                        Triple(168, "Weekly", "strategy_cadence_weekly")
                    ).forEach { (hours, label, tag) ->
                        val active = cadenceHours == hours
                        LiquidGlassPill(
                            accentColor = if (active) SolanaMint else OrbViolet,
                            filledAccent = active,
                            onClick = { cadenceHours = hours },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag(tag)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color(0xFF062116) else tokens.textPrimary
                            )
                        }
                    }
                }
            } else {
                // Take-Profit Gain % Selector
                Text(
                    text = "TARGET GAIN PERCENTAGE (+%)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("10", "25", "50", "100").forEach { pct ->
                        val active = gainPercentInput == pct
                        LiquidGlassPill(
                            accentColor = if (active) EmberOrange else SolanaMint,
                            filledAccent = active,
                            onClick = { gainPercentInput = pct },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("strategy_gain_preset_$pct")
                        ) {
                            Text(
                                text = "+$pct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else tokens.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = gainPercentInput,
                    onValueChange = { next ->
                        if (next.isEmpty() || next.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            gainPercentInput = next
                        }
                    },
                    label = { Text("Custom Take-Profit Gain (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmberOrange,
                        unfocusedBorderColor = tokens.borderHighlight,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strategy_gain_input")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Rule Summary & Voice Command Preview Card
            LiquidGlassCard(
                shape = RoundedCornerShape(18.dp),
                accentGlow = if (selectedMode == StrategyConfigMode.DCA) SolanaMint.copy(alpha = 0.4f) else EmberOrange.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (selectedMode == StrategyConfigMode.DCA) SolanaMint else EmberGlowBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (selectedMode == StrategyConfigMode.DCA) {
                                "SMART DCA EXECUTION PLAN"
                            } else {
                                "AUTO TAKE-PROFIT TRIGGER PLAN"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedMode == StrategyConfigMode.DCA) SolanaMint else EmberGlowBright
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (selectedMode == StrategyConfigMode.DCA) {
                            val estUnits = if (liveSpotPrice > 0.0) {
                                " (~${String.format("%.4f", parsedAmountUsd / liveSpotPrice)} $cleanSymbol)"
                            } else ""
                            "Swap $${parsedAmountUsd.toInt().coerceAtLeast(1)} USDC -> $cleanSymbol$estUnits on a $cadenceLabel schedule."
                        } else {
                            val triggerPrice = if (liveSpotPrice > 0.0) {
                                " ($${formatStrategyPrice(liveSpotPrice * (1.0 + parsedGainPct / 100.0))})"
                            } else ""
                            "Sell $${parsedAmountUsd.toInt().coerceAtLeast(1)} of $cleanSymbol into USDC automatically when price reaches +${parsedGainPct.toInt().coerceAtLeast(1)}%$triggerPrice."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = tokens.pillFill,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, tokens.borderHighlight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice Equivalent",
                                tint = EmberGlowBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Voice phrase: \"$spokenExampleCommand\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!state.strategyConfigFeedback.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = SolanaMint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SolanaMint.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strategy_feedback_banner")
                ) {
                    Text(
                        text = state.strategyConfigFeedback,
                        style = MaterialTheme.typography.labelMedium,
                        color = SolanaMint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Arm Button + Secondary Voice Command Trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPill(
                    accentColor = OrbViolet,
                    onClick = { onTriggerVoiceCommand(spokenExampleCommand) },
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("strategy_voice_trigger_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_mic_orb),
                            contentDescription = "Run via Voice Command Hub",
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Voice",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }

                Button(
                    onClick = {
                        if (selectedMode == StrategyConfigMode.DCA) {
                            onCreateDca(cleanSymbol, parsedAmountUsd, cadenceHours)
                        } else {
                            onCreateTakeProfit(cleanSymbol, parsedGainPct, parsedAmountUsd)
                        }
                    },
                    enabled = !state.isSavingStrategy && isFormValid,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedMode == StrategyConfigMode.DCA) SolanaMint else EmberOrange,
                        disabledContainerColor = EmberDeep.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("strategy_arm_button")
                ) {
                    if (state.isSavingStrategy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Arming...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = if (selectedMode == StrategyConfigMode.DCA) {
                                "Arm Smart DCA"
                            } else {
                                "Arm Take-Profit"
                            },
                            color = if (selectedMode == StrategyConfigMode.DCA) Color(0xFF062116) else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Armed Strategies Quick Manager right inside the sheet
            if (state.strategies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "ARMED PORTFOLIO STRATEGIES (${state.strategies.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                state.strategies.forEach { strategy ->
                    val isTp = strategy.strategyType == "TAKE_PROFIT"
                    val accent = if (isTp) EmberGlowBright else SolanaMint
                    val cadenceText = when {
                        strategy.intervalHours <= 1 -> "Hourly"
                        strategy.intervalHours <= 24 -> "Daily"
                        else -> "Weekly"
                    }
                    LiquidGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        accentGlow = if (strategy.isActive) accent.copy(alpha = 0.3f) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("strategy_sheet_item_${strategy.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTp) {
                                        "Auto-TP: ${strategy.sourceSymbol} +${strategy.targetGainPct.toInt()}%"
                                    } else {
                                        "$cadenceText $${strategy.amountUsd.toInt()} DCA -> ${strategy.targetSymbol}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (isTp) {
                                        "Target $${formatStrategyPrice(strategy.targetPriceUsd)} -> USDC"
                                    } else {
                                        "Runs: ${strategy.executedCount} • Spot $${formatStrategyPrice(strategy.currentPriceUsd)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }

                            LiquidGlassPill(
                                accentColor = EmberOrange,
                                onClick = { onExecuteStrategyNow(strategy) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Stage",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmberGlowBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Switch(
                                checked = strategy.isActive,
                                onCheckedChange = { onToggleStrategy(strategy.id, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = accent)
                            )

                            IconButton(
                                onClick = { onDeleteStrategy(strategy.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete strategy",
                                    tint = tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatStrategyPrice(price: Double): String = when {
    price <= 0.0 -> "0.00"
    price < 0.0001 -> String.format("%.6f", price)
    price < 1.0 -> String.format("%.4f", price)
    else -> String.format("%.2f", price)
}
