package com.example.domain.model

enum class StrategyConfigMode {
    DCA,
    TAKE_PROFIT
}

enum class IntentType {
    CONVERSE,
    EXECUTE_SWAP,
    PRICE_CHECK,
    TRENDING_DISCOVERY,
    SECTOR_INTELLIGENCE,
    CREATE_WATCHER,
    CREATE_STRATEGY,
    OPEN_STRATEGY_CONFIG,
    PORTFOLIO_HEALTH,
    OPEN_SCANNER,
    CANCEL_TRADE,
    MCP_QUERY
}

enum class ConversationRole {
    USER,
    ASSISTANT
}

data class ConversationMessage(
    val id: String,
    val role: ConversationRole,
    val text: String,
    val suggestedToken: String? = null,
    val modelTag: String? = null,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class TradeAction {
    BUY,
    SELL,
    SWAP,
    INFO
}

enum class ConditionType {
    NONE,
    PRICE_DROP_PERCENT,
    PRICE_TARGET_ABOVE,
    PRICE_TARGET_BELOW
}

data class VoiceIntent(
    val intentType: IntentType,
    val action: TradeAction = TradeAction.BUY,
    val sourceToken: String = "SOL",
    val targetQuery: String = "",
    val resolvedMint: String? = null,
    val amountUsd: Double = 10.0,
    val sourceAmountTokens: Double? = null,
    val conditionType: ConditionType = ConditionType.NONE,
    val conditionThreshold: Double? = null,
    val maxSlippageBps: Int = 100,
    val rawTranscript: String = "",
    val usedAiFallback: Boolean = false,
    val alertOnly: Boolean = false,
    val strategyCadenceHours: Int? = null,
    val takeProfitPercent: Double? = null
)

data class TokenMarketSnapshot(
    val symbol: String,
    val name: String,
    val mintAddress: String,
    val coingeckoId: String? = null,
    val imageUrl: String? = null,
    val priceUsd: Double,
    val priceChange24h: Double = 0.0,
    val priceChange1h: Double = 0.0,
    val reserveInUsd: Double = 0.0,
    val volume24hUsd: Double = 0.0,
    val volume1hUsd: Double = 0.0,
    val txCount1h: Int = 0,
    val decimals: Int = 6,
    val dexName: String = "Raydium",
    val poolAddress: String = "",
    val categoryLabel: String = "Solana Ecosystem",
    val ohlcvCloses: List<Double> = emptyList()
)

data class GuardrailConfig(
    val maxTradeUsd: Double = 250.0,
    val maxSlippageBps: Int = 100,
    val minPoolLiquidityUsd: Double = 25_000.0,
    val genesisVerified: Boolean = false,
    val biometricThresholdUsd: Double = 100.0,
    val soundCuesEnabled: Boolean = true,
    val wakeWordEnabled: Boolean = true
)

data class GuardrailEvaluation(
    val passed: Boolean,
    val liquidityUsd: Double,
    val estimatedPriceImpactPct: Double,
    val requestedAmountUsd: Double,
    val violationReason: String? = null
)

data class StagedSwapQuote(
    val intent: VoiceIntent,
    val inputSymbol: String,
    val inputMint: String,
    val inputAmountRaw: Long,
    val inputAmountFormatted: String,
    val targetToken: TokenMarketSnapshot,
    val outputAmountFormatted: String,
    val dexRouteLabel: String,
    val estimatedPriceImpactPct: Double,
    val guardrailEvaluation: GuardrailEvaluation,
    val quoteJsonPayload: String,
    val serializedTransactionBase64: String? = null
)

data class SectorSummary(
    val categoryId: String,
    val categoryName: String,
    val marketCapUsd: Double,
    val volume24hUsd: Double,
    val change24hPct: Double,
    val topCoins: List<TokenMarketSnapshot>
)

data class WalletSessionState(
    val isConnected: Boolean = false,
    val publicKeyBase58: String? = null,
    val shortAddress: String = "Not Connected",
    val walletLabel: String? = null,
    val solBalance: Double = 0.0,
    val hasGenesisToken: Boolean = false,
    val isConnecting: Boolean = false,
    val authTokenPresent: Boolean = false
)

data class McpToolInfo(
    val name: String,
    val description: String
)

data class KnownSolanaToken(
    val symbol: String,
    val name: String,
    val mintAddress: String,
    val coingeckoId: String,
    val decimals: Int,
    val category: String
)

enum class RiskTier {
    SAFE,
    CAUTION,
    HIGH_RISK
}

data class TokenRiskAssessment(
    val score: Int,
    val tier: RiskTier,
    val summary: String,
    val flags: List<String>
)

data class WhaleRadarEntry(
    val pool: TokenMarketSnapshot,
    val velocityScore: Int,
    val turnoverRatio: Double,
    val signalLabel: String
)

data class PortfolioHolding(
    val symbol: String,
    val name: String,
    val mintAddress: String,
    val uiAmount: Double,
    val priceUsd: Double,
    val valueUsd: Double,
    val allocationPct: Double,
    val category: String
)

data class RebalanceSuggestion(
    val title: String,
    val fromSymbol: String,
    val toSymbol: String,
    val amountUsd: Double,
    val reason: String
)

data class PortfolioHealthReport(
    val totalValueUsd: Double,
    val healthScore: Int,
    val riskSummary: String,
    val holdings: List<PortfolioHolding>,
    val suggestions: List<RebalanceSuggestion>
)

data class InAppAlertEvent(
    val id: String,
    val title: String,
    val subtitle: String,
    val symbol: String,
    val amountUsd: Double,
    val livePriceUsd: Double,
    val isAlertOnly: Boolean = false,
    val isStrategyExecution: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)
