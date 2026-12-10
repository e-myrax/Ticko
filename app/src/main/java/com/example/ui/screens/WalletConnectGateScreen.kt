package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.VoiceTraderUiState
import com.example.ui.components.Apple3DIconBadge
import com.example.ui.components.CoinGeckoAttributionBadge
import com.example.ui.components.Iridescent3DEqualizerOrb
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.CoinGeckoGreen
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.SolanaMint

/**
 * Structured 2x2 Bento Glassmorphism Launch Screen for Solana Mobile Wallet Adapter
 * authorization, paired with custom 3D SVG icons and a clean Skip for Dev bypass.
 */
@Composable
fun WalletConnectGateScreen(
    state: VoiceTraderUiState,
    onConnectWallet: () -> Unit,
    onSkipWallet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .verticalScroll(scrollState)
            .testTag("wallet_connect_gate_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Utility Header Bar: Brand Chip + Skip (Dev) Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(accentColor = SolanaMint) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_3d_wallet_vault),
                            contentDescription = "Ticko MWA",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ticko • MWA 2.2",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }

                LiquidGlassPill(
                    accentColor = tokens.borderHighlight,
                    onClick = onSkipWallet,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("gate_skip_wallet_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Skip (Dev)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Skip wallet setup for development",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Layered 3D Hero Crest (Equalizer Orb + Overlapping 3D Wallet Vault Pedestal)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(width = 160.dp, height = 136.dp)
            ) {
                Iridescent3DEqualizerOrb(
                    isListening = state.walletSession.isConnecting,
                    isSpeaking = false,
                    isThinking = false,
                    amplitude = if (state.walletSession.isConnecting) 0.65f else 0.18f,
                    onClick = onConnectWallet,
                    orbSize = 128.dp
                )
                Apple3DIconBadge(
                    iconRes = R.drawable.ic_3d_wallet_vault,
                    contentDescription = "Solana Seeker Vault",
                    containerSize = 50.dp,
                    iconSize = 30.dp,
                    shape = RoundedCornerShape(16.dp),
                    glowColor = EmberOrange,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = (-2).dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Connect Solana Wallet",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Authorize MWA to unlock \"Hello\" / \"Ticko\" voice swaps & Seed Vault signing",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Structured 2x2 Bento Glassmorphism Capability Grid (Uniform Fixed Box Sizing)
            Text(
                text = "INCLUDED IN TICKO TERMINAL",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gate_bento_grid"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoFeatureTile(
                        iconRes = R.drawable.ic_3d_mic_orb,
                        title = "Wake Word Voice",
                        subtitle = "Say \"Hello\" or \"Ticko\" hands-free",
                        glowColor = OrbViolet,
                        modifier = Modifier.weight(1f)
                    )
                    BentoFeatureTile(
                        iconRes = R.drawable.ic_3d_coingecko_pulse,
                        title = "CoinGecko Radar",
                        subtitle = "Live Solana pools & 60m OHLCV",
                        glowColor = CoinGeckoGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoFeatureTile(
                        iconRes = R.drawable.ic_3d_biometric_lock,
                        title = "Biometric Vault",
                        subtitle = "StrongBox & Rug-Pull Shield",
                        glowColor = SolanaMint,
                        modifier = Modifier.weight(1f)
                    )
                    BentoFeatureTile(
                        iconRes = R.drawable.ic_3d_swap_arrows,
                        title = "Jupiter v6 Swaps",
                        subtitle = "Instant voice & alert routing",
                        glowColor = EmberOrange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Structured 2x2 Supported MWA Wallets Grid
            LiquidGlassCard(
                elevated = false,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gate_wallets_grid")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "COMPATIBLE SOLANA WALLETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrbCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WalletSupportGridCell(
                            iconRes = R.drawable.ic_3d_genesis_crown,
                            name = "Seeker Seed Vault",
                            tag = "Hardware",
                            accent = SolanaMint,
                            modifier = Modifier.weight(1f)
                        )
                        WalletSupportGridCell(
                            iconRes = R.drawable.ic_3d_solana_badge,
                            name = "Phantom",
                            tag = "MWA App",
                            accent = OrbViolet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WalletSupportGridCell(
                            iconRes = R.drawable.ic_3d_shield_guard,
                            name = "Solflare",
                            tag = "MWA App",
                            accent = EmberOrange,
                            modifier = Modifier.weight(1f)
                        )
                        WalletSupportGridCell(
                            iconRes = R.drawable.ic_3d_wallet_vault,
                            name = "Fake Wallet",
                            tag = "Dev / Emu",
                            accent = OrbCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Elevated Action Dock (Primary Connect CTA + Secondary Dev Skip)
            LiquidGlassCard(
                elevated = true,
                cornerGlow = EmberOrange,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (state.statusHeadline.isNotBlank() &&
                        !state.statusHeadline.startsWith("Ask me")
                    ) {
                        Text(
                            text = state.statusHeadline,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberGlowBright,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = onConnectWallet,
                        enabled = !state.walletSession.isConnecting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("gate_connect_wallet_button")
                    ) {
                        if (state.walletSession.isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Authorizing MWA Wallet...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.ic_3d_wallet_vault),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Connect Wallet & Start Voice",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSkipWallet,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, tokens.borderHighlight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("gate_skip_wallet_cta")
                    ) {
                        Text(
                            text = "Skip Wallet Setup (Preview App in Dev Mode)",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            CoinGeckoAttributionBadge()

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BentoFeatureTile(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    glowColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    LiquidGlassCard(
        elevated = true,
        cornerGlow = glowColor,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.height(126.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Apple3DIconBadge(
                iconRes = iconRes,
                contentDescription = title,
                containerSize = 42.dp,
                iconSize = 25.dp,
                shape = RoundedCornerShape(13.dp),
                glowColor = glowColor
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WalletSupportGridCell(
    @DrawableRes iconRes: Int,
    name: String,
    tag: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Surface(
        color = tokens.pillFill,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(accent.copy(alpha = 0.45f), tokens.borderShadowEdge)
            )
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(58.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = name,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}
