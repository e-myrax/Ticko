package com.example.domain.intelligence

import com.example.data.repository.SolanaTokenRegistry
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.PortfolioHealthReport
import com.example.domain.model.PortfolioHolding
import com.example.domain.model.RebalanceSuggestion
import com.example.domain.model.RiskTier
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.TokenRiskAssessment
import com.example.domain.model.WhaleRadarEntry
import kotlin.math.abs
import kotlin.math.min

/**
 * Pure domain intelligence engine powering CoinGecko VoiceTrader's four standout features:
 * 1) Pre-Trade Rug-Pull & Liquidity Risk Shield
 * 2) Whale & Trending Pool Momentum Radar
 * 3) Voice-Guided Portfolio Health Rebalancer
 */
object SolanaTradingIntelligence {

    fun assessTokenSafety(
        snapshot: TokenMarketSnapshot,
        guardrails: GuardrailConfig,
        estimatedImpactPct: Double? = null
    ): TokenRiskAssessment {
        var score = 100
        val flags = mutableListOf<String>()

        val isKnownVerified = SolanaTokenRegistry.knownTokens.any {
            it.mintAddress.equals(snapshot.mintAddress, ignoreCase = true) ||
                it.symbol.equals(snapshot.symbol, ignoreCase = true)
        }
        if (isKnownVerified) {
            flags.add("Verified Registry Mint")
        } else {
            score -= 14
            flags.add("Unverified Mint — Inspect Pool")
        }

        val liq = snapshot.reserveInUsd
        when {
            liq <= 0.0 && !isKnownVerified -> {
                score -= 35
                flags.add("Unknown Pool Depth")
            }
            liq in 1.0..guardrails.minPoolLiquidityUsd -> {
                score -= 40
                flags.add("Low Liquidity (<$${formatShortUsd(guardrails.minPoolLiquidityUsd)})")
            }
            liq in guardrails.minPoolLiquidityUsd..(guardrails.minPoolLiquidityUsd * 3.0) -> {
                score -= 12
                flags.add("Moderate Pool Depth")
            }
            liq > 0.0 -> {
                flags.add("Deep Pool ($${formatShortUsd(liq)})")
            }
        }

        val turnover = if (liq > 0.0) snapshot.volume24hUsd / liq else 0.0
        if (turnover > 12.0) {
            score -= 15
            flags.add("Wash/Spike Turnover (${String.format("%.1fx", turnover)})")
        } else if (turnover in 0.4..6.0) {
            flags.add("Healthy Organic Volume")
        }

        val abs24h = abs(snapshot.priceChange24h)
        when {
            abs24h >= 65.0 -> {
                score -= 22
                flags.add("Extreme 24h Volatility (${String.format("%+.0f%%", snapshot.priceChange24h)})")
            }
            abs24h >= 30.0 -> {
                score -= 10
                flags.add("High 24h Swing (${String.format("%+.0f%%", snapshot.priceChange24h)})")
            }
        }

        if (estimatedImpactPct != null && estimatedImpactPct > 2.0) {
            score -= 24
            flags.add("High Price Impact (${String.format("%.2f%%", estimatedImpactPct)})")
        }

        val clamped = score.coerceIn(10, 99)
        val tier = when {
            clamped >= 75 -> RiskTier.SAFE
            clamped >= 48 -> RiskTier.CAUTION
            else -> RiskTier.HIGH_RISK
        }
        val summary = when (tier) {
            RiskTier.SAFE -> "Shield Verified — healthy Solana pool liquidity & depth"
            RiskTier.CAUTION -> "Moderate Risk — verify slippage & position size"
            RiskTier.HIGH_RISK -> "High Rug/Slippage Risk — thin pool or extreme volatility"
        }

        return TokenRiskAssessment(
            score = clamped,
            tier = tier,
            summary = summary,
            flags = flags.take(3)
        )
    }

    fun buildWhaleMomentumRadar(
        pools: List<TokenMarketSnapshot>,
        guardrails: GuardrailConfig
    ): List<WhaleRadarEntry> {
        return pools.map { pool ->
            val liq = pool.reserveInUsd.coerceAtLeast(1.0)
            val turnover = pool.volume24hUsd / liq
            val txBoost = min(pool.txCount1h / 25.0, 45.0)
            val momentumBoost = min(abs(pool.priceChange1h) * 2.2 + abs(pool.priceChange24h) * 0.4, 30.0)
            val turnoverBoost = min(turnover * 8.0, 25.0)
            val liqPenalty = if (pool.reserveInUsd < guardrails.minPoolLiquidityUsd) -18.0 else 0.0

            val velocityScore = (txBoost + momentumBoost + turnoverBoost + liqPenalty)
                .toInt()
                .coerceIn(12, 99)

            val signalLabel = when {
                pool.txCount1h >= 600 || turnover >= 4.0 -> "Whale Surge"
                pool.priceChange1h >= 4.0 || velocityScore >= 72 -> "Breakout Flow"
                pool.reserveInUsd >= guardrails.minPoolLiquidityUsd * 4 -> "Accumulation"
                else -> "Active Pool"
            }
            WhaleRadarEntry(
                pool = pool,
                velocityScore = velocityScore,
                turnoverRatio = turnover,
                signalLabel = signalLabel
            )
        }.sortedByDescending { it.velocityScore }
    }

    fun evaluatePortfolioHealth(
        solBalance: Double,
        splBalances: Map<String, Double>,
        snapshotsByMintOrSymbol: Map<String, TokenMarketSnapshot>
    ): PortfolioHealthReport {
        val rawHoldings = mutableListOf<PortfolioHolding>()

        val solSnap = snapshotsByMintOrSymbol[SolanaTokenRegistry.SOL_MINT]
            ?: snapshotsByMintOrSymbol["SOL"]
        val solPrice = solSnap?.priceUsd?.takeIf { it > 0.0 } ?: 0.0
        if (solBalance > 0.0) {
            rawHoldings.add(
                PortfolioHolding(
                    symbol = "SOL",
                    name = "Solana",
                    mintAddress = SolanaTokenRegistry.SOL_MINT,
                    uiAmount = solBalance,
                    priceUsd = solPrice,
                    valueUsd = solBalance * solPrice,
                    allocationPct = 0.0,
                    category = "Layer 1"
                )
            )
        }

        splBalances.forEach { (mint, uiAmt) ->
            if (uiAmt <= 0.0) return@forEach
            val known = SolanaTokenRegistry.knownTokens.firstOrNull {
                it.mintAddress.equals(mint, ignoreCase = true)
            }
            val snap = snapshotsByMintOrSymbol[mint]
                ?: known?.let { snapshotsByMintOrSymbol[it.symbol] }
            val symbol = snap?.symbol ?: known?.symbol ?: "${mint.take(4)}..."
            val name = snap?.name ?: known?.name ?: "Solana SPL"
            val price = when {
                mint == SolanaTokenRegistry.USDC_MINT -> 1.0
                snap != null && snap.priceUsd > 0.0 -> snap.priceUsd
                else -> 0.0
            }
            val usd = uiAmt * price
            if (usd >= 0.01 || known != null) {
                rawHoldings.add(
                    PortfolioHolding(
                        symbol = symbol,
                        name = name,
                        mintAddress = mint,
                        uiAmount = uiAmt,
                        priceUsd = price,
                        valueUsd = usd,
                        allocationPct = 0.0,
                        category = known?.category ?: snap?.categoryLabel ?: "Solana"
                    )
                )
            }
        }

        val totalUsd = rawHoldings.sumOf { it.valueUsd }
        val normalized = rawHoldings.map { h ->
            val pct = if (totalUsd > 0.0) (h.valueUsd / totalUsd) * 100.0 else 0.0
            h.copy(allocationPct = pct)
        }.sortedByDescending { it.valueUsd }

        if (normalized.isEmpty() || totalUsd <= 0.01) {
            return PortfolioHealthReport(
                totalValueUsd = totalUsd,
                healthScore = 70,
                riskSummary = "Fund SOL or USDC in your connected wallet to unlock live rebalancing.",
                holdings = normalized,
                suggestions = emptyList()
            )
        }

        var healthScore = 92
        val suggestions = mutableListOf<RebalanceSuggestion>()

        val stablePct = normalized.filter { it.symbol == "USDC" }.sumOf { it.allocationPct }
        val memePct = normalized.filter { it.category.contains("Meme", ignoreCase = true) }.sumOf { it.allocationPct }
        val topHolding = normalized.firstOrNull()

        if (topHolding != null && topHolding.allocationPct > 75.0 && topHolding.symbol != "USDC") {
            healthScore -= 20
            val trimUsd = (topHolding.valueUsd * 0.20).coerceIn(5.0, 250.0)
            val targetSym = if (stablePct < 15.0) "USDC" else "JUP"
            suggestions.add(
                RebalanceSuggestion(
                    title = "Trim ${topHolding.symbol} Concentration",
                    fromSymbol = topHolding.symbol,
                    toSymbol = targetSym,
                    amountUsd = trimUsd,
                    reason = "${topHolding.symbol} is ${topHolding.allocationPct.toInt()}% of portfolio; rotating $${trimUsd.toInt()} into $targetSym improves diversification."
                )
            )
        }

        if (memePct > 35.0) {
            healthScore -= 18
            val memeTop = normalized.firstOrNull { it.category.contains("Meme", ignoreCase = true) }
            if (memeTop != null) {
                val trimUsd = (memeTop.valueUsd * 0.25).coerceIn(5.0, 150.0)
                suggestions.add(
                    RebalanceSuggestion(
                        title = "Lock Meme Volatility into SOL",
                        fromSymbol = memeTop.symbol,
                        toSymbol = "SOL",
                        amountUsd = trimUsd,
                        reason = "Meme exposure is ${memePct.toInt()}%; securing $${trimUsd.toInt()} into SOL lowers drawdown risk."
                    )
                )
            }
        }

        if (stablePct < 10.0 && totalUsd >= 25.0) {
            healthScore -= 8
            if (suggestions.none { it.toSymbol == "USDC" }) {
                val reserveUsd = (totalUsd * 0.12).coerceIn(5.0, 100.0)
                suggestions.add(
                    RebalanceSuggestion(
                        title = "Build USDC Dip Reserve",
                        fromSymbol = topHolding?.symbol ?: "SOL",
                        toSymbol = "USDC",
                        amountUsd = reserveUsd,
                        reason = "Stablecoin reserve is under 10%; keeping $${reserveUsd.toInt()} USDC gives dry powder for dip watchers."
                    )
                )
            }
        }

        val clampedHealth = healthScore.coerceIn(25, 98)
        val riskSummary = when {
            clampedHealth >= 80 -> "Balanced Solana allocation with healthy liquidity reserve."
            clampedHealth >= 60 -> "Moderate concentration — consider rebalancing into core SOL or USDC."
            else -> "High single-asset or meme concentration detected."
        }

        return PortfolioHealthReport(
            totalValueUsd = totalUsd,
            healthScore = clampedHealth,
            riskSummary = riskSummary,
            holdings = normalized,
            suggestions = suggestions.distinctBy { "${it.fromSymbol}_${it.toSymbol}" }.take(2)
        )
    }

    private fun formatShortUsd(value: Double): String = when {
        value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000)
        value >= 1_000 -> String.format("%.0fK", value / 1_000)
        else -> String.format("%.0f", value)
    }
}
