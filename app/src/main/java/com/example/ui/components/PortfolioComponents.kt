package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.StrategyConfigMode
import com.example.solana.SolanaTransferBuilder
import com.example.ui.VoiceTraderUiState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.EmberDeep
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

@Composable
fun PortfolioHeroCard(
    state: VoiceTraderUiState,
    onConnectWallet: () -> Unit,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onRefreshBalance: () -> Unit,
    onManageWallet: () -> Unit,
    onOpenStrategyConfig: (StrategyConfigMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val isConnected = state.walletSession.isConnected
    val usdcBalance = state.portfolioUsdcEquivalent
    val solBalance = if (isConnected) state.walletSession.solBalance else 0.0
    val solPrice = state.effectiveSolPriceUsd
    val deltaPct = state.sol24hChangePct
    val deltaColor = if (deltaPct >= 0.0) SolanaMint else AlertCrimson

    LiquidGlassCard(
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        accentGlow = if (isConnected) SolanaMint.copy(alpha = 0.5f) else EmberOrange.copy(alpha = 0.55f),
        cornerGlow = if (isConnected) SolanaMint else EmberOrange,
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_hero_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Top Status Strip: Portfolio Label + CoinGecko Attribution + Wallet Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "MAINNET PORTFOLIO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textSecondary,
                        letterSpacing = 0.8.sp
                    )
                    CoinGeckoAttributionBadge(compact = true)
                }

                LiquidGlassPill(
                    accentColor = if (isConnected) SolanaMint else EmberOrange,
                    onClick = if (isConnected) onManageWallet else onConnectWallet,
                    modifier = Modifier.testTag("portfolio_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) SolanaMint else EmberGlowBright)
                        )
                        Text(
                            text = if (isConnected) state.walletSession.shortAddress else "Disconnected",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Balance Display: $0.00 USDC (disconnected) -> Live Mainnet SOL valued in USDC
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedContent(
                            targetState = formatUsdcAmount(usdcBalance),
                            label = "portfolioUsdcAnimated"
                        ) { formattedUsdc ->
                            Text(
                                text = "$$formattedUsdc",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 36.sp,
                                    lineHeight = 40.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("portfolio_usdc_balance")
                            )
                        }

                        Surface(
                            color = if (isConnected) SolanaMint.copy(alpha = 0.16f) else tokens.pillFill,
                            border = BorderStroke(
                                1.dp,
                                if (isConnected) SolanaMint.copy(alpha = 0.45f) else tokens.borderHighlight
                            ),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "USDC",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isConnected) SolanaMint else tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isConnected) {
                                "${String.format("%.4f", solBalance)} SOL Mainnet"
                            } else {
                                "0.0000 SOL • Connect wallet to sync Mainnet balance"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("portfolio_sol_subtext")
                        )

                        if (isConnected && solPrice > 0.0) {
                            Surface(
                                color = deltaColor.copy(alpha = 0.14f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = String.format("%+.1f%%", deltaPct),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (isConnected) {
                    IconButton(
                        onClick = onRefreshBalance,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("portfolio_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Solana Mainnet balance",
                            tint = tokens.textSecondary
                        )
                    }
                }
            }

            if (isConnected && solPrice > 0.0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Live Rate: 1 SOL = $${String.format("%.2f", solPrice)} USDC",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary.copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary CTA when disconnected: Connect Wallet
            if (!isConnected) {
                Button(
                    onClick = onConnectWallet,
                    enabled = !state.walletSession.isConnecting,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("portfolio_connect_wallet_button")
                ) {
                    if (state.walletSession.isConnecting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connecting Wallet...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_wallet_vault),
                            contentDescription = "Connect Solana Wallet",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Connect Wallet",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Deposit & Withdraw Stock-Manager Action Grid (3D SVG Icons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPill(
                    accentColor = SolanaMint,
                    onClick = onDeposit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("portfolio_deposit_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_deposit_vault),
                            contentDescription = "Deposit SOL or USDC",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Deposit",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }

                LiquidGlassPill(
                    accentColor = EmberOrange,
                    onClick = onWithdraw,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("portfolio_withdraw_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_withdraw_send),
                            contentDescription = "Withdraw SOL via MWA",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Withdraw",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Direct Smart Voice DCA & Auto-Take-Profit Strategy Row inside Portfolio
            val activeStrategyCount = state.strategies.count { it.isActive }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPill(
                    accentColor = OrbViolet,
                    onClick = { onOpenStrategyConfig(StrategyConfigMode.DCA) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("portfolio_strategy_dca_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_strategy_auto),
                            contentDescription = "Configure Smart Voice DCA",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeStrategyCount > 0) "Smart DCA ($activeStrategyCount)" else "Smart DCA",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                LiquidGlassPill(
                    accentColor = EmberGlowBright,
                    onClick = { onOpenStrategyConfig(StrategyConfigMode.TAKE_PROFIT) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("portfolio_strategy_tp_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_shield_guard),
                            contentDescription = "Configure Auto Take-Profit",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Auto Take-Profit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepositQrBottomSheet(
    publicKeyBase58: String,
    shortAddress: String,
    walletLabel: String?,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val qrBitmap = remember(publicKeyBase58) {
        generateQrImageBitmap("solana:$publicKeyBase58", sizePx = 560)
    }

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
                .testTag("deposit_qr_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_deposit_vault,
                    contentDescription = "Deposit to Solana Mainnet",
                    containerSize = 42.dp,
                    iconSize = 24.dp,
                    glowColor = SolanaMint
                )
                Column {
                    Text(
                        text = "Deposit to Solana Mainnet",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "${walletLabel ?: "MWA Wallet"} ($shortAddress)",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (qrBitmap != null) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 10.dp,
                    border = BorderStroke(2.dp, SolanaMint.copy(alpha = 0.55f))
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "Solana deposit address QR code",
                        modifier = Modifier
                            .size(210.dp)
                            .padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LiquidGlassCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "SOLANA MAINNET ADDRESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = publicKeyBase58,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = tokens.textPrimary,
                        modifier = Modifier.testTag("deposit_address_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(publicKeyBase58))
                    copied = true
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (copied) SolanaMint else EmberOrange
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("deposit_copy_address_button")
            ) {
                Icon(
                    imageVector = if (copied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                    contentDescription = "Copy Solana Address",
                    tint = if (copied) Color(0xFF062116) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (copied) "Address Copied" else "Copy Mainnet Address",
                    color = if (copied) Color(0xFF062116) else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Send only Solana (SOL) or SPL tokens on Solana Mainnet to this address. Balances sync automatically to USDC value.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawSolBottomSheet(
    state: VoiceTraderUiState,
    onOpenScanner: () -> Unit,
    onSubmitWithdraw: (recipientAddress: String, solAmount: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val availableSol = state.walletSession.solBalance
    val maxSendableSol = (availableSol - 0.00001).coerceAtLeast(0.0)
    val solPrice = state.effectiveSolPriceUsd

    var recipientInput by remember(state.scannedMintAddress) {
        mutableStateOf(state.scannedMintAddress.orEmpty())
    }
    var amountInput by remember { mutableStateOf("") }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val estimatedUsdc = parsedAmount * solPrice
    val isRecipientValid = recipientInput.isNotBlank() && SolanaTransferBuilder.isValidSolanaPublicKey(recipientInput)
    val isAmountValid = parsedAmount > 0.0 && parsedAmount <= maxSendableSol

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
                .testTag("withdraw_sol_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_withdraw_send,
                    contentDescription = "Withdraw SOL",
                    containerSize = 42.dp,
                    iconSize = 24.dp,
                    glowColor = EmberOrange
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Withdraw Mainnet SOL",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Available: ${String.format("%.4f", availableSol)} SOL (~$${formatUsdcAmount(state.portfolioUsdcEquivalent)} USDC)",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = recipientInput,
                onValueChange = { recipientInput = it },
                label = { Text("Recipient Solana Address") },
                placeholder = { Text("Base58 Mainnet public key") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = onOpenScanner) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan recipient QR",
                            tint = EmberGlowBright
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isRecipientValid) SolanaMint else EmberOrange,
                    unfocusedBorderColor = tokens.borderHighlight,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_recipient_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = amountInput,
                onValueChange = { next ->
                    if (next.isEmpty() || next.matches(Regex("^\\d*\\.?\\d{0,6}$"))) {
                        amountInput = next
                    }
                },
                label = { Text("Amount (SOL)") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = {
                    Text(
                        text = if (solPrice > 0.0) {
                            "≈ $${formatUsdcAmount(estimatedUsdc)} USDC (reserves 0.00001 SOL network fee)"
                        } else {
                            "Reserves 0.00001 SOL for Solana Mainnet fee"
                        },
                        color = tokens.textSecondary
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberOrange,
                    unfocusedBorderColor = tokens.borderHighlight,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_amount_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Percentage Preset Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("25%" to 0.25, "50%" to 0.50, "MAX" to 1.0).forEach { (label, factor) ->
                    LiquidGlassPill(
                        accentColor = OrbCyan,
                        onClick = {
                            val target = (maxSendableSol * factor).coerceAtLeast(0.0)
                            amountInput = String.format("%.4f", target)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            if (!state.withdrawStatusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                val isConfirmed = !state.withdrawTxSignature.isNullOrBlank()
                Surface(
                    color = if (isConfirmed) SolanaMint.copy(alpha = 0.14f) else AlertCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (isConfirmed) SolanaMint.copy(alpha = 0.45f) else AlertCrimson.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = state.withdrawStatusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isConfirmed) SolanaMint else tokens.textPrimary
                        )
                        if (isConfirmed) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        val url = "https://solscan.io/tx/${state.withdrawTxSignature}"
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = "View on Solscan",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SolanaMint
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open Solscan",
                                    tint = SolanaMint,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onSubmitWithdraw(recipientInput, parsedAmount) },
                enabled = !state.isWithdrawing && isRecipientValid && isAmountValid,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmberOrange,
                    disabledContainerColor = EmberDeep.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("withdraw_confirm_send_button")
            ) {
                if (state.isWithdrawing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Authorizing MWA Transfer...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = "Sign & Send via MWA",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun formatUsdcAmount(amount: Double): String {
    if (amount <= 0.0) return "0.00"
    return String.format("%,.2f", amount)
}

private fun generateQrImageBitmap(payload: String, sizePx: Int): ImageBitmap? {
    return runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bitmap.asImageBitmap()
    }.getOrNull()
}
