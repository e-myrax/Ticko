package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.model.ConversationMessage
import com.example.domain.model.ConversationRole
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.Mini3DOrbAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

/**
 * Core Screen 3: Conversational Chat Box Screen.
 * Intentionally minimalist: a single framed frosted-obsidian Chat Box holding ONLY the conversation
 * stream (user ember bubbles right, assistant dark glass bubbles + mini 3D orb left) and bottom composer pill.
 */
@Composable
fun ChatBoxScreen(
    state: VoiceTraderUiState,
    onClose: () -> Unit,
    onClearChat: () -> Unit,
    onSubmitMessage: (String) -> Unit,
    onOpenVoiceOrb: () -> Unit,
    onOpenScanner: () -> Unit,
    onQuickSwapToken: (String) -> Unit,
    onInspectToken: (String) -> Unit,
    onResumeStagedSwap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var composerText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.conversation.size, state.isAiThinking) {
        val total = state.conversation.size + if (state.isAiThinking) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Minimal Top Bar ("× Close chat" centered, "New Chat" reset on right)
        Box(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
        ) {
            LiquidGlassPill(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.Center)
                    .minimumInteractiveComponentSize()
                    .testTag("close_chat_box_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close chat",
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

            if (state.conversation.isNotEmpty()) {
                LiquidGlassPill(
                    onClick = onClearChat,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(44.dp)
                        .testTag("clear_conversation_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "New Chat",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Framed Chat Box Container ("The UI for the chat should just be a box")
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(tokens.chatBoxFill)
                .border(1.dp, tokens.borderHighlight, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (state.walletSession.isConnected) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.hasPostConnectAiConversation) {
                                "${state.walletSession.shortAddress} • AI Trade Check-In Verified ✓"
                            } else {
                                "${state.walletSession.shortAddress} • Converse with AI before signing"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.hasPostConnectAiConversation) SolanaMint else EmberGlowBright,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_wallet_status_banner")
                        )

                        if (state.stagedSwap != null && !state.isExecutionSheetOpen && state.hasPostConnectAiConversation) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(EmberOrange)
                                    .clickable(onClick = onResumeStagedSwap)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("resume_staged_swap_pill")
                            ) {
                                Text(
                                    text = "Review Swap",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (state.conversation.isEmpty() && !state.isAiThinking) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                    Mini3DOrbAvatar(size = 42.dp, isActive = true)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Ask anything about Solana tokens",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Try \"What's trending on Solana?\" or \"Buy $15 of BONK\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("conversation_thread")
                ) {
                    items(state.conversation, key = { it.id }) { msg ->
                        ChatBoxBubbleRow(
                            message = msg,
                            onQuickSwapToken = onQuickSwapToken,
                            onInspectToken = onInspectToken
                        )
                    }

                    if (state.isAiThinking) {
                        item(key = "thinking_indicator") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Mini3DOrbAvatar(size = 26.dp, isActive = true)
                                Text(
                                    text = "VoiceTrader is working...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Pinned Bottom Pill Composer ("Ask AI a question" + QR attach + Mic/Send)
        LiquidGlassCard(
            shape = CircleShape,
            elevated = true,
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenScanner,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AttachFile,
                        contentDescription = "Scan token QR",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (composerText.isEmpty()) {
                        Text(
                            text = "Ask AI a question",
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textSecondary
                        )
                    }
                    BasicTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                        cursorBrush = SolidColor(EmberOrange),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (composerText.isNotBlank()) {
                                    onSubmitMessage(composerText)
                                    composerText = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_box_input")
                    )
                }

                if (composerText.isNotBlank()) {
                    IconButton(
                        onClick = {
                            onSubmitMessage(composerText)
                            composerText = ""
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(EmberOrange)
                            .testTag("chat_box_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send chat message",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenVoiceOrb,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("chat_box_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Switch to Voice Orb",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBoxBubbleRow(
    message: ConversationMessage,
    onQuickSwapToken: (String) -> Unit,
    onInspectToken: (String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val isUser = message.role == ConversationRole.USER

    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(tokens.userBubbleTop, tokens.userBubbleBottom)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = EmberGlowBright.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Mini3DOrbAvatar(
                size = 26.dp,
                isActive = !message.isError,
                modifier = Modifier.padding(top = 4.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (message.isError) AlertCrimson.copy(alpha = 0.12f)
                            else tokens.cardFillTop
                        )
                        .border(
                            width = 1.dp,
                            color = if (message.isError) AlertCrimson.copy(alpha = 0.5f) else tokens.borderShadowEdge,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isError) AlertCrimson else tokens.textPrimary
                    )
                }

                if (!message.suggestedToken.isNullOrBlank() && !message.isError) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(EmberOrange.copy(alpha = 0.16f))
                                .border(1.dp, EmberOrange.copy(alpha = 0.5f), CircleShape)
                                .clickable { onQuickSwapToken(message.suggestedToken) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("suggested_swap_${message.suggestedToken}")
                        ) {
                            Text(
                                text = "Swap $10 ${message.suggestedToken}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmberGlowBright
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(OrbViolet.copy(alpha = 0.14f))
                                .border(1.dp, OrbViolet.copy(alpha = 0.45f), CircleShape)
                                .clickable { onInspectToken(message.suggestedToken) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "View ${message.suggestedToken}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
