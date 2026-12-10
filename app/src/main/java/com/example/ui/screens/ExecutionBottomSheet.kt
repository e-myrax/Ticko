package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.intelligence.SolanaTradingIntelligence
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.StagedSwapQuote
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.CoinGeckoAttributionBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.RugPullShieldBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.ObsidianBackdropMid
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.PearlBackdropMid
import com.example.ui.theme.SeekerPurple
import com.example.ui.theme.SolanaMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionBottomSheet(
    staged: StagedSwapQuote,
    countdownSeconds: Int,
    isCountdownComplete: Boolean,
    isTxSigning: Boolean,
    confirmedSignature: String?,
    onCancel: () -> Unit,
    onConfirmSign: () -> Unit,
    onShareNfc: (StagedSwapQuote) -> Unit,
    walletConnected: Boolean = true,
    hasPostConnectAiConversation: Boolean = true,
    guardrails: GuardrailConfig = GuardrailConfig(),
    biometricThresholdUsd: Double = guardrails.biometricThresholdUsd,
    onOpenAiConversation: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var slideProgress by remember(staged) { mutableFloatStateOf(0f) }
    val shield = remember(staged, guardrails) {
        SolanaTradingIntelligence.assessTokenSafety(
            snapshot = staged.targetToken,
            guardrails = guardrails,
            estimatedImpactPct = staged.estimatedPriceImpactPct
        )
    }
    val requiresBiometrics = biometricThresholdUsd <= 0.0 || staged.intent.amountUsd >= biometricThresholdUsd

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        containerColor = if (tokens.isLightGlass) PearlBackdropMid else ObsidianBackdropMid,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Token Verification Banner with 3D Shield / Bell Pedestal
            Row(verticalAlignment = Alignment.CenterVertically) {
                Apple3DIconBadge(
                    iconRes = if (staged.guardrailEvaluation.passed) R.drawable.ic_3d_shield_guard else R.drawable.ic_3d_watcher_bell,
                    contentDescription = "Guardrail Verification",
                    containerSize = 46.dp,
                    iconSize = 30.dp,
                    glowColor = if (staged.guardrailEvaluation.passed) tokens.accentPrimary else AlertCrimson
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${staged.inputSymbol} -> ${staged.targetToken.symbol}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = CoinGeckoGreen.copy(alpha = 0.18f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = staged.targetToken.categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = CoinGeckoGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Mint: ${staged.targetToken.mintAddress.take(8)}...${staged.targetToken.mintAddress.takeLast(8)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }

                if (staged.guardrailEvaluation.passed && confirmedSignature == null) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                        CircularProgressIndicator(
                            progress = { countdownSeconds / 3f },
                            color = if (isCountdownComplete) tokens.accentPrimary else SeekerPurple,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(46.dp)
                        )
                        Text(
                            text = if (isCountdownComplete) "GO" else "${countdownSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCountdownComplete) tokens.accentPrimary else tokens.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Shield Score + Configurable Biometric Policy Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RugPullShieldBadge(assessment = shield, symbol = staged.targetToken.symbol)
                Surface(
                    color = (if (requiresBiometrics) OrbViolet else SolanaMint).copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier.testTag("biometric_policy_chip")
                ) {
                    Text(
                        text = if (requiresBiometrics) {
                            "BiometricPrompt ≥ $${biometricThresholdUsd.toInt()}"
                        } else {
                            "Fast Swap (< $${biometricThresholdUsd.toInt()})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (requiresBiometrics) EmberGlowBright else SolanaMint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!staged.guardrailEvaluation.passed) {
                LiquidGlassCard(
                    accentGlow = AlertCrimson,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = staged.guardrailEvaluation.violationReason ?: "Blocked by liquidity guardrail.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AlertCrimson,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LiquidGlassCard(
                    elevated = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("PAYING", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(
                                    "${staged.inputAmountFormatted} ${staged.inputSymbol}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                            }
                            Apple3DIconBadge(
                                iconRes = R.drawable.ic_3d_swap_arrows,
                                contentDescription = null,
                                containerSize = 36.dp,
                                iconSize = 22.dp,
                                shape = CircleShape
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text("RECEIVING (~)", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(
                                    "${staged.outputAmountFormatted} ${staged.targetToken.symbol}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.deltaPositive
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricCell("Pool Liquidity", "$${formatCompactUsd(staged.targetToken.reserveInUsd)}")
                            MetricCell("Price Impact", String.format("%.2f%%", staged.estimatedPriceImpactPct))
                            MetricCell("DEX Route", staged.dexRouteLabel)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        CoinGeckoAttributionBadge(compact = true)
                    }
                }

                if (staged.targetToken.ohlcvCloses.size >= 2) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "COINGECKO 60M OHLCV SPARKLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OhlcvSparkline(
                        points = staged.targetToken.ohlcvCloses,
                        modifier = Modifier.fillMaxWidth().height(64.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (confirmedSignature != null) {
                    LiquidGlassCard(
                        elevated = true,
                        accentGlow = tokens.deltaPositive,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Transaction Confirmed on Solana Mainnet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.deltaPositive
                            )
                            Text(
                                text = "Sig: ${confirmedSignature.take(12)}...${confirmedSignature.takeLast(12)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                shape = CircleShape,
                                onClick = {
                                    val url = "https://solscan.io/tx/$confirmedSignature"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            ) {
                                Text("View on Solscan")
                            }
                        }
                    }
                } else {
                    val needsPreSignAiChat = walletConnected && !hasPostConnectAiConversation
                    Text(
                        text = when {
                            needsPreSignAiChat -> "Converse with VoiceTrader AI about your trade before signing"
                            isCountdownComplete -> "Slide or tap below to sign with Seed Vault / MWA"
                            else -> "Shake phone firmly within ${countdownSeconds}s to abort trade"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (needsPreSignAiChat) com.example.ui.theme.EmberGlowBright else tokens.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (!needsPreSignAiChat) {
                        Slider(
                            value = slideProgress,
                            onValueChange = { value ->
                                slideProgress = value
                                if (value >= 0.92f && !isTxSigning) {
                                    slideProgress = 0f
                                    onConfirmSign()
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.accentPrimary,
                                activeTrackColor = tokens.accentPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("slide_to_confirm")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("cancel_swap_button")
                        ) {
                            Text("Cancel")
                        }
                        OutlinedButton(
                            onClick = { onShareNfc(staged) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).testTag("share_nfc_button")
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_3d_nfc_wave),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("NFC Share")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (needsPreSignAiChat) {
                        Button(
                            onClick = onOpenAiConversation,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.EmberOrange),
                            modifier = Modifier.fillMaxWidth().testTag("chat_before_sign_button")
                        ) {
                            Text(
                                text = "Converse with VoiceTrader AI First",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = onConfirmSign,
                            enabled = !isTxSigning,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary),
                            modifier = Modifier.fillMaxWidth().testTag("sign_seed_vault_button")
                        ) {
                            val onAccent = Color.White
                            if (isTxSigning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = onAccent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Signing via Seed Vault...", color = onAccent, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Authorize & Sign Swap", color = onAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String) {
    val tokens = LocalGlassTokens.current
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary
        )
    }
}

@Composable
fun OhlcvSparkline(
    points: List<Double>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: return@Canvas
        val maxVal = points.maxOrNull() ?: return@Canvas
        val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (points.size - 1).toFloat()

        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = ((value - minVal) / range).toFloat()
            val y = size.height - (normalizedY * size.height * 0.85f) - size.height * 0.08f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(SeekerPurple, SolanaMint)),
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )
        val lastY = size.height - (((points.last() - minVal) / range).toFloat() * size.height * 0.85f) - size.height * 0.08f
        drawCircle(
            color = SolanaMint,
            radius = 6f,
            center = Offset(size.width, lastY)
        )
    }
}

private fun formatCompactUsd(value: Double): String = when {
    value >= 1_000_000 -> String.format("%.2fM", value / 1_000_000)
    value >= 1_000 -> String.format("%.1fK", value / 1_000)
    else -> String.format("%.0f", value)
}
