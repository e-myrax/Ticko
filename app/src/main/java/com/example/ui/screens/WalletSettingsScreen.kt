package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.GuardrailConfig
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

/**
 * Companion Screen 8: Dedicated Solana Wallet, StrongBox Biometric Risk Guardrails,
 * and Seeker Hardware Telemetry Settings Screen.
 */
@Composable
fun WalletSettingsScreen(
    state: VoiceTraderUiState,
    onBack: () -> Unit,
    onConnectWallet: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSaveGuardrails: (GuardrailConfig) -> Unit,
    onToggleGlassMode: () -> Unit,
    onOpenScanner: () -> Unit,
    onToggleSoundCues: (Boolean) -> Unit = {},
    onTestAudioCue: () -> Unit = {},
    onToggleWakeWord: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val scrollState = rememberScrollState()

    var maxTradeUsd by remember(state.guardrails) { mutableFloatStateOf(state.guardrails.maxTradeUsd.toFloat()) }
    var maxSlippageBps by remember(state.guardrails) { mutableFloatStateOf(state.guardrails.maxSlippageBps.toFloat()) }
    var minLiquidityUsd by remember(state.guardrails) { mutableFloatStateOf(state.guardrails.minPoolLiquidityUsd.toFloat()) }
    var biometricThresholdUsd by remember(state.guardrails) { mutableFloatStateOf(state.guardrails.biometricThresholdUsd.toFloat()) }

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
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassPill(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("wallet_settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tokens.textPrimary
                    )
                }

                Text(
                    text = "Wallet & Security",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )

                LiquidGlassPill(
                    onClick = onOpenScanner,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "QR & NFC Scanner",
                        tint = tokens.textPrimary
                    )
                }
            }

            // 1. Solana Mobile Wallet Adapter Session Card
            LiquidGlassCard(
                elevated = true,
                cornerGlow = if (state.walletSession.isConnected) SolanaMint else EmberOrange,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Apple3DIconBadge(
                            iconRes = if (state.walletSession.hasGenesisToken) {
                                R.drawable.ic_3d_genesis_crown
                            } else {
                                R.drawable.ic_3d_solana_badge
                            },
                            contentDescription = "Solana MWA",
                            containerSize = 46.dp,
                            iconSize = 28.dp,
                            glowColor = if (state.walletSession.isConnected) SolanaMint else EmberOrange
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.walletSession.isConnected) {
                                    state.walletSession.walletLabel ?: "Solana Mobile Wallet"
                                } else {
                                    "Mobile Wallet Adapter"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = when {
                                    state.walletSession.isConnecting -> "Awaiting wallet authorization..."
                                    state.walletSession.isConnected ->
                                        "${state.walletSession.shortAddress} • ${String.format("%.3f", state.walletSession.solBalance)} SOL"
                                    else -> "Connect Seed Vault, Phantom, or Solflare"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }

                    if (state.walletSession.hasGenesisToken) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Seeker Genesis Token Verified",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SolanaMint
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (state.walletSession.isConnected) {
                        OutlinedButton(
                            onClick = onDisconnectWallet,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("disconnect_wallet_button")
                        ) {
                            Text("Disconnect Wallet", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = onConnectWallet,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("connect_seeker_button")
                        ) {
                            Text("Connect MWA Wallet", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. StrongBox Biometric Risk Guardrails
            LiquidGlassCard(
                elevated = true,
                cornerGlow = OrbViolet,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Apple3DIconBadge(
                            iconRes = R.drawable.ic_3d_shield_guard,
                            contentDescription = "StrongBox Guardrails",
                            containerSize = 42.dp,
                            iconSize = 24.dp,
                            glowColor = OrbViolet
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "StrongBox Risk Guardrails",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Biometric-encrypted trade execution caps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Maximum Trade Size: $${maxTradeUsd.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = maxTradeUsd,
                        onValueChange = { maxTradeUsd = it },
                        valueRange = 10f..2500f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                    )

                    Text(
                        text = "Max Slippage: ${maxSlippageBps.toInt()} bps (${String.format("%.2f", maxSlippageBps / 100f)}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = maxSlippageBps,
                        onValueChange = { maxSlippageBps = it },
                        valueRange = 25f..500f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                    )

                    Text(
                        text = "Min Pool Liquidity Floor: $${minLiquidityUsd.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = minLiquidityUsd,
                        onValueChange = { minLiquidityUsd = it },
                        valueRange = 5000f..250000f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange)
                    )

                    Text(
                        text = if (biometricThresholdUsd <= 0f) {
                            "BiometricPrompt Threshold: Every Swap ($0+)"
                        } else {
                            "BiometricPrompt Required For Swaps ≥ $${biometricThresholdUsd.toInt()}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = biometricThresholdUsd,
                        onValueChange = { biometricThresholdUsd = it },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(thumbColor = OrbViolet, activeTrackColor = OrbViolet),
                        modifier = Modifier.testTag("biometric_threshold_slider")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            onSaveGuardrails(
                                state.guardrails.copy(
                                    maxTradeUsd = maxTradeUsd.toDouble(),
                                    maxSlippageBps = maxSlippageBps.toInt(),
                                    minPoolLiquidityUsd = minLiquidityUsd.toDouble(),
                                    biometricThresholdUsd = biometricThresholdUsd.toDouble()
                                )
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_guardrails_button")
                    ) {
                        Text("Encrypt & Save via Biometrics", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. Seeker Hardware & Visual Surface Preferences
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SEEKER HARDWARE & DISPLAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrbCyan,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Light Pearl Glass Mode",
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Switch between Obsidian Ember & Pearl Glass",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.lightGlassMode,
                            onCheckedChange = { onToggleGlassMode() },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmberOrange),
                            modifier = Modifier.testTag("toggle_glass_mode_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Apple Glass Audio Cues",
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Minimal glass taps & chimes paired with haptics",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.guardrails.soundCuesEnabled,
                            onCheckedChange = onToggleSoundCues,
                            colors = SwitchDefaults.colors(checkedThumbColor = SolanaMint),
                            modifier = Modifier.testTag("toggle_sound_cues_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hands-Free Wake Word (\"Hello\" / \"Ticko\")",
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Listen continuously for \"Hello\" or \"Ticko\" to trigger voice swaps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                        Switch(
                            checked = state.guardrails.wakeWordEnabled,
                            onCheckedChange = onToggleWakeWord,
                            colors = SwitchDefaults.colors(checkedThumbColor = SolanaMint),
                            modifier = Modifier.testTag("toggle_wake_word_switch")
                        )
                    }

                    LiquidGlassPill(
                        accentColor = EmberOrange,
                        onClick = onTestAudioCue,
                        modifier = Modifier.testTag("test_audio_cue_button")
                    ) {
                        Text(
                            text = "Test Apple Glass Chime",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmberOrange,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    Text(
                        text = "Speech Engine: ${if (state.usingOnDeviceStt) "On-Device NPU STT" else "Cloud / Typed Fallback Ready"} • Voice: Gemini Flash TTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "Sensors: Shake-to-Cancel Armed • Flip-to-Mute ${if (state.isPrivacyFlipped) "ACTIVE" else "Standby"} • Sunlight ${if (state.sunlightHighContrast) "HIGH" else "Auto"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "NFC Tap-to-Trade: ${state.nfcStatusMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
