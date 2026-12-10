package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.StrategyConfigMode
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Iridescent3DEqualizerOrb
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.EmberDeep
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

/**
 * Core Screen 2: Full-Screen 3D Voice Orb Stage matching the center mockup screens
 * and the user's Iridescent Equalizer Orb visual. Includes non-blocking typed recovery
 * for Android emulator/simulator environments without live mic audio.
 */
@Composable
fun VoiceOrbStageScreen(
    state: VoiceTraderUiState,
    onClose: () -> Unit,
    onToggleVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenChatBox: () -> Unit,
    onToggleInlineInput: () -> Unit,
    onSubmitTextFallback: (String) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit = {},
    onOpenStrategyConfig: (StrategyConfigMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var fallbackInput by remember { mutableStateOf("") }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 580.dp
        val adaptiveOrbSize = when {
            maxHeight < 500.dp -> 140.dp
            compactHeight -> 176.dp
            else -> 236.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = if (compactHeight) 6.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top "× Close chat" Pill + Hands-Free Wake Word Pill
            Row(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_voice_stage_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close voice stage",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Close chat",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val wakeOn = state.guardrails.wakeWordEnabled
                LiquidGlassPill(
                    accentColor = if (wakeOn) SolanaMint else null,
                    onClick = { onToggleWakeWord(!wakeOn) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wake_word_toggle_pill")
                ) {
                    Text(
                        text = if (wakeOn) {
                            if (state.isWakeWordArmed) "Wake: \"Hello\" / \"Ticko\" ON" else "Wake: \"Hello\" / \"Ticko\""
                        } else {
                            "Wake Word OFF"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (wakeOn) SolanaMint else tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(if (compactHeight) 0.25f else 0.6f))

            // 2. Hero 3D Iridescent Blue-Violet-Magenta Equalizer Orb
            Iridescent3DEqualizerOrb(
                isListening = state.isListening,
                isSpeaking = state.isSpeaking,
                isThinking = state.isAiThinking,
                amplitude = state.audioAmplitude,
                onClick = {
                    if (state.isSpeaking) onStopSpeaking() else onToggleVoice()
                },
                orbSize = adaptiveOrbSize
            )

            Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 14.dp))

            // 3. Calm Status Line ("Ticko is listening...")
            val statusCaption = when {
                state.isListening && state.usingOnDeviceStt -> "Ticko is listening on NPU..."
                state.isListening -> "Ticko is listening..."
                state.isAiThinking -> "Thinking with CoinGecko MCP..."
                state.isSpeaking -> "Ticko Voice is speaking..."
                !state.voiceHintMessage.isNullOrBlank() -> "Mic unavailable here — type or tap a suggestion below"
                state.isWakeWordArmed || state.guardrails.wakeWordEnabled -> "Say \"Hello\" or \"Ticko\" hands-free, or tap the orb"
                else -> "Tap the orb to speak or type below"
            }
            Text(
                text = statusCaption,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isListening) EmberGlowBright else tokens.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 14.dp))

            // 4. Large Centered Transcript / Gemini Spoken Reply Display
            val headlineText = when {
                state.isListening && state.partialTranscript.isNotBlank() -> state.partialTranscript
                state.spokenResponse.isNotBlank() -> state.spokenResponse
                state.partialTranscript.isNotBlank() -> state.partialTranscript
                else -> "Ask me what's trending on Solana, check liquidity, or stage a swap."
            }
            Text(
                text = headlineText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = if (compactHeight) 16.sp else 21.sp,
                    lineHeight = if (compactHeight) 22.sp else 28.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = if (compactHeight) 2 else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.weight(if (compactHeight) 0.3f else 0.8f))

            // Smart Voice DCA & Auto-Take-Profit Direct Hub Strip
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(bottom = if (compactHeight) 4.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    accentColor = OrbViolet,
                    onClick = { onOpenStrategyConfig(StrategyConfigMode.DCA) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_stage_strategy_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_strategy_auto),
                            contentDescription = "Configure Smart DCA & Auto Take-Profit",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "DCA / TP Setup",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                LiquidGlassPill(
                    accentColor = SolanaMint,
                    onClick = { onSubmitTextFallback("Set weekly $25 DCA into SOL") },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_quick_dca_pill")
                ) {
                    Text(
                        text = "DCA $25 SOL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SolanaMint,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                LiquidGlassPill(
                    accentColor = EmberOrange,
                    onClick = { onSubmitTextFallback("Take profit on SOL at +25%") },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_quick_tp_pill")
                ) {
                    Text(
                        text = "TP +25% SOL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmberGlowBright,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

        // Optional inline typed fallback bar (auto-shown if simulator lacks mic hardware)
        AnimatedVisibility(visible = state.showVoiceInlineInput) {
            LiquidGlassCard(
                shape = CircleShape,
                elevated = true,
                accentGlow = OrbViolet.copy(alpha = 0.5f),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .height(50.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (fallbackInput.isEmpty()) {
                            Text(
                                text = "Type message to Gemini Voice...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                        BasicTextField(
                            value = fallbackInput,
                            onValueChange = { fallbackInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                            cursorBrush = SolidColor(EmberOrange),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (fallbackInput.isNotBlank()) {
                                        onSubmitTextFallback(fallbackInput)
                                        fallbackInput = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_inline_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            if (fallbackInput.isNotBlank()) {
                                onSubmitTextFallback(fallbackInput)
                                fallbackInput = ""
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send voice fallback prompt",
                            tint = EmberOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 5. Bottom 3-Button Voice Transport Row ([Speaker/Mute]  [Big Ember Mic]  [Chat Box / Keyboard])
        Row(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Mute Voice / Keyboard toggle
            LiquidGlassPill(
                onClick = if (state.isSpeaking) onStopSpeaking else onToggleInlineInput,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("voice_stage_left_button")
            ) {
                Icon(
                    imageVector = when {
                        state.isSpeaking -> Icons.AutoMirrored.Filled.VolumeOff
                        state.showVoiceInlineInput -> Icons.AutoMirrored.Filled.VolumeUp
                        else -> Icons.Default.Keyboard
                    },
                    contentDescription = if (state.isSpeaking) "Mute voice" else "Toggle typed prompt",
                    tint = if (state.isSpeaking) EmberGlowBright else tokens.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Center: Oversized Radiant Ember-Orange Mic Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                (if (state.isListening) SolanaMint else EmberOrange).copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
                    .clickable(onClick = onToggleVoice)
                    .testTag("voice_stage_mic_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(62.dp)
                        .shadow(16.dp, CircleShape, ambientColor = EmberOrange, spotColor = EmberOrange)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(colors = listOf(EmberGlowBright, EmberOrange, EmberDeep))
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_3d_mic_orb),
                        contentDescription = if (state.isListening) "Stop listening" else "Start listening",
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Right: Switch cleanly to Framed Chat Box Screen
            LiquidGlassPill(
                onClick = onOpenChatBox,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("open_chat_box_from_voice")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = "Open Chat Box",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        }
    }
}
