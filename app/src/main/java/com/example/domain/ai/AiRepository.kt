package com.example.domain.ai

import android.util.Log
import com.example.data.repository.MarketRepository
import com.example.domain.model.ConditionType
import com.example.domain.model.IntentType
import com.example.domain.model.TradeAction
import com.example.domain.model.VoiceIntent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_ENTRIES = 16

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)
private val NON_TRANSIENT_DIAGNOSTIC_PHRASES = listOf(
    "app check",
    "api key",
    "invalid argument",
    "permission denied",
    "unauthenticated"
)

data class AiParseResult(
    val intent: VoiceIntent?,
    val summaryResponse: String,
    val suggestedToken: String? = null,
    val errorMessage: String? = null,
    val modelUsed: String? = null
)

/**
 * Abstraction layer for multi-turn conversational Gemini intelligence + CoinGecko MCP reasoning.
 */
interface AiRepository {
    suspend fun interpretNaturalLanguage(
        transcript: String,
        scannedMint: String?
    ): AiParseResult

    suspend fun initiatePostConnectMarketConversation(
        walletShortAddress: String,
        hasGenesisToken: Boolean
    ): AiParseResult

    fun recordExternalTurn(userPrompt: String, assistantReply: String)

    fun clearConversation()
}

/**
 * Multi-turn conversational Firebase AI Logic repository (Gemini 4 Hydrogen primary +
 * Gemini 3.5 Flash-Lite failover) grounded in live CoinGecko REST, On-Chain Pools, and MCP tools.
 */
class GeminiAiRepository(
    private val marketRepository: MarketRepository
) : AiRepository {

    private val conversationHistory = mutableListOf<Content>()

    private val intentSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "intentType" to Schema.enumeration(
                    values = listOf(
                        "CONVERSE",
                        "EXECUTE_SWAP",
                        "PRICE_CHECK",
                        "TRENDING_DISCOVERY",
                        "SECTOR_INTELLIGENCE",
                        "CREATE_WATCHER",
                        "CREATE_STRATEGY",
                        "PORTFOLIO_HEALTH",
                        "OPEN_SCANNER",
                        "CANCEL_TRADE",
                        "MCP_QUERY"
                    ),
                    description = "Use CONVERSE for natural dialogue. Use CREATE_WATCHER for price alerts/conditional orders, CREATE_STRATEGY for recurring DCA or Take-Profit automation, PORTFOLIO_HEALTH for allocation analysis/rebalancing, and EXECUTE_SWAP only for immediate buys/sells."
                ),
                "action" to Schema.enumeration(
                    values = listOf("BUY", "SELL", "SWAP", "INFO"),
                    description = "Direction of the trade or info query"
                ),
                "sourceToken" to Schema.string(
                    description = "Input asset symbol such as SOL or USDC"
                ),
                "targetQuery" to Schema.string(
                    description = "Target token symbol, Solana mint address, or sector name resolved from user prompt and prior conversation turns"
                ),
                "suggestedToken" to Schema.string(
                    description = "Optional Solana token symbol relevant to this answer so the UI can show a 1-tap swap shortcut",
                    nullable = true
                ),
                "amountUsd" to Schema.double(
                    description = "Trade size in USD if executing a swap, strategy, or watcher"
                ),
                "conditionType" to Schema.enumeration(
                    values = listOf("NONE", "PRICE_TARGET_ABOVE", "PRICE_TARGET_BELOW", "PRICE_DROP_PERCENT"),
                    description = "Optional price trigger condition"
                ),
                "conditionThreshold" to Schema.double(
                    description = "Numeric USD price target or percentage drop threshold",
                    nullable = true
                ),
                "alertOnly" to Schema.boolean(
                    description = "True if user wants a notification/alert only without auto-staging a swap",
                    nullable = true
                ),
                "strategyCadenceHours" to Schema.integer(
                    description = "DCA schedule cadence in hours (24 for daily, 168 for weekly)",
                    nullable = true
                ),
                "takeProfitPercent" to Schema.double(
                    description = "Take-profit target percentage gain (e.g. 25.0 for +25%)",
                    nullable = true
                ),
                "maxSlippageBps" to Schema.integer(
                    description = "Max slippage in basis points (default 100)"
                ),
                "spokenSynthesis" to Schema.string(
                    description = "Warm, natural, human-sounding conversational response (1-3 crisp sentences) grounded in live CoinGecko data, written for spoken voice delivery."
                )
            ),
            optionalProperties = listOf(
                "conditionThreshold",
                "suggestedToken",
                "alertOnly",
                "strategyCadenceHours",
                "takeProfitPercent"
            )
        )
    }

    private val systemPrompt by lazy {
        content {
            text(
                "You are CoinGecko VoiceTrader, a sharp, warm, conversational Solana & crypto trading companion. " +
                    "Hold genuine multi-turn conversations: remember what token or market topic we discussed in earlier turns, answer follow-ups naturally ('what about its liquidity?', 'okay buy $10 of that one'), " +
                    "explain market moves warmly, and never sound robotic. " +
                    "When a user connects their wallet, warmly greet them, share a crisp live Solana market snapshot using CoinGecko data, and ask what tradeable assets or sectors they'd like to analyze or trade before signing any transaction. " +
                    "Use the live CoinGecko prices, On-Chain Solana trending pools, and CoinGecko MCP data injected with each message to give accurate real-time figures. " +
                    "Choose intentType = CONVERSE whenever the user is chatting, asking for analysis, comparing coins, or exploring markets without ordering an immediate swap. " +
                    "Choose intentType = CREATE_WATCHER (alertOnly=true) when the user asks to be alerted/notified at a price threshold. " +
                    "Choose intentType = CREATE_STRATEGY when the user asks for recurring DCA or Take-Profit automation. " +
                    "Choose intentType = PORTFOLIO_HEALTH when the user asks to inspect or rebalance their wallet holdings. " +
                    "Only choose EXECUTE_SWAP when the user explicitly wants to stage a buy/sell/swap right now (e.g. 'yeah grab $15 of that', 'swap $10 to BONK'). " +
                    "Write spokenSynthesis in natural spoken English—avoid robotic labels, markdown asterisks, or raw mint strings unless asked."
            )
        }
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = intentSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun collectDiagnosticText(throwable: Throwable?): String {
        val parts = mutableListOf<String>()
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 6) {
            parts.add(current.javaClass.simpleName)
            current.message?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
            current = current.cause
            depth++
        }
        return parts.joinToString(" | ").lowercase()
    }

    private fun isNonTransientCause(throwable: Throwable?): Boolean {
        val diag = collectDiagnosticText(throwable)
        return NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(diag) ||
            NON_TRANSIENT_DIAGNOSTIC_PHRASES.any { phrase -> phrase in diag }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is UnknownException) {
            // Stream transport errors, SSE framing errors, and OkHttp socket interruptions
            // are wrapped into UnknownException by Firebase AI SDK; fail over unless auth/4xx.
            return !isNonTransientCause(e)
        }
        if (e is ServerException) {
            if (isNonTransientCause(e)) {
                return false
            }
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String, Boolean) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL, false) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure (${collectDiagnosticText(e)}); failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL, true) }
    }

    override fun recordExternalTurn(userPrompt: String, assistantReply: String) {
        val serializedTurn = JSONObject().apply {
            put("intentType", "EXECUTE_SWAP")
            put("spokenSynthesis", assistantReply)
        }.toString()
        synchronized(conversationHistory) {
            conversationHistory.add(content("user") { text(userPrompt) })
            conversationHistory.add(content("model") { text(serializedTurn) })
            trimHistoryLocked()
        }
    }

    override fun clearConversation() {
        synchronized(conversationHistory) {
            conversationHistory.clear()
        }
    }

    private fun trimHistoryLocked() {
        while (conversationHistory.size > MAX_HISTORY_ENTRIES) {
            conversationHistory.removeAt(0)
        }
        while (conversationHistory.isNotEmpty() && conversationHistory.first().role != "user") {
            conversationHistory.removeAt(0)
        }
    }

    override suspend fun initiatePostConnectMarketConversation(
        walletShortAddress: String,
        hasGenesisToken: Boolean
    ): AiParseResult {
        val coreSnapshots = runCatching { marketRepository.fetchCoreSolanaPrices() }.getOrElse { emptyList() }
        val trendingPools = runCatching { marketRepository.fetchTrendingSolanaPools().take(3) }.getOrElse { emptyList() }
        val seederBadge = if (hasGenesisToken) "with a verified Seeker Genesis Token " else ""
        val marketSnapshot = buildString {
            if (coreSnapshots.isNotEmpty()) {
                append("Core prices: ")
                append(coreSnapshots.joinToString(", ") { "${it.symbol}=$${String.format("%.2f", it.priceUsd)} (${String.format("%+.1f%%", it.priceChange24h)})" })
                append(". ")
            }
            if (trendingPools.isNotEmpty()) {
                append("Trending Solana pools: ")
                append(trendingPools.joinToString(", ") { "${it.symbol} (${String.format("%+.1f%%", it.priceChange24h)})" })
                append(".")
            }
        }
        val kickoffPrompt = buildString {
            append("[SYSTEM EVENT: User just connected their Solana wallet ($walletShortAddress) $seederBadge")
            append("to VoiceTrader. Before they sign any trade or contract, start a warm, natural conversation right now! ")
            append("Briefly welcome them, highlight one interesting Solana market move from live CoinGecko data below, ")
            append("and ask what tradeable token or sector they want to analyze or trade first. Set intentType=CONVERSE.]\n\n")
            if (marketSnapshot.isNotBlank()) {
                append("[Live Market Snapshot]\n$marketSnapshot")
            }
        }

        val historySnapshot = synchronized(conversationHistory) { conversationHistory.toList() }
        return try {
            val (rawJson, modelName) = runWithFallback { model, activeModelName, isFallbackAttempt ->
                val chat = model.startChat(history = historySnapshot)
                val buffer = StringBuilder()
                try {
                    chat.sendMessageStream(kickoffPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buffer.append(delta)
                    }
                    buffer.toString() to activeModelName
                } catch (streamErr: UnknownException) {
                    currentCoroutineContext().ensureActive()
                    if (!isFallbackAttempt || isNonTransientCause(streamErr) || buffer.isNotEmpty()) {
                        throw streamErr
                    }
                    val unaryResponse = model.startChat(history = historySnapshot).sendMessage(kickoffPrompt)
                    unaryResponse.text.orEmpty() to activeModelName
                }
            }
            if (rawJson.isBlank()) {
                return AiParseResult(intent = null, summaryResponse = "", errorMessage = "Gemini returned an empty greeting.")
            }
            val json = JSONObject(rawJson)
            val suggestedToken = if (json.has("suggestedToken") && !json.isNull("suggestedToken")) {
                json.optString("suggestedToken").takeIf { it.isNotBlank() }
            } else {
                trendingPools.firstOrNull()?.symbol ?: coreSnapshots.firstOrNull()?.symbol
            }
            val spokenSynthesis = json.optString("spokenSynthesis", "")
                .ifBlank { "Wallet $walletShortAddress is connected! What Solana token or trending pool would you like to analyze before making a trade?" }

            synchronized(conversationHistory) {
                conversationHistory.add(content("user") { text("Wallet $walletShortAddress connected to VoiceTrader.") })
                conversationHistory.add(content("model") { text(rawJson) })
                trimHistoryLocked()
            }

            AiParseResult(
                intent = VoiceIntent(
                    intentType = IntentType.CONVERSE,
                    action = TradeAction.INFO,
                    targetQuery = suggestedToken ?: "SOL",
                    rawTranscript = "Wallet connected",
                    usedAiFallback = true
                ),
                summaryResponse = spokenSynthesis,
                suggestedToken = suggestedToken,
                modelUsed = modelName
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val diag = collectDiagnosticText(e)
            Log.e(TAG, "Post-connect market conversation start failed ($diag)", e)
            AiParseResult(
                intent = null,
                summaryResponse = "",
                errorMessage = e.localizedMessage ?: "Couldn't start Gemini conversation."
            )
        }
    }

    override suspend fun interpretNaturalLanguage(
        transcript: String,
        scannedMint: String?
    ): AiParseResult {
        val coreSnapshots = runCatching { marketRepository.fetchCoreSolanaPrices() }.getOrElse { emptyList() }
        val trendingPools = runCatching { marketRepository.fetchTrendingSolanaPools().take(6) }.getOrElse { emptyList() }

        val lower = transcript.lowercase()
        val sectorKeyword = when {
            lower.contains("depin") -> "depin"
            lower.contains("ai") -> "ai"
            lower.contains("meme") -> "meme"
            else -> null
        }
        val sectorSummary = sectorKeyword?.let {
            runCatching { marketRepository.fetchSectorIntelligence(it) }.getOrNull()
        }
        val mcpContext = runCatching { marketRepository.runMcpQuery(transcript) }.getOrNull()

        val liveContext = buildString {
            if (coreSnapshots.isNotEmpty()) {
                append("Live Core Solana Prices: ")
                append(coreSnapshots.joinToString(", ") { "${it.symbol}=$${String.format("%.4f", it.priceUsd)} (${String.format("%+.1f%%", it.priceChange24h)} 24h)" })
                append("\n")
            }
            if (trendingPools.isNotEmpty()) {
                append("Live Trending Solana Pools (1h): ")
                append(trendingPools.joinToString("; ") { "${it.symbol} price=$${String.format("%.6f", it.priceUsd)} 24h=${String.format("%+.1f%%", it.priceChange24h)} liq=$${it.reserveInUsd.toLong()} vol24h=$${it.volume24hUsd.toLong()} dex=${it.dexName} mint=${it.mintAddress}" })
                append("\n")
            }
            if (sectorSummary != null) {
                append("Sector '${sectorSummary.categoryName}' (${String.format("%+.2f%%", sectorSummary.change24hPct)} 24h): Top tokens = ")
                append(sectorSummary.topCoins.joinToString(", ") { "${it.symbol} ($${String.format("%.4f", it.priceUsd)})" })
                append("\n")
            }
            if (!mcpContext.isNullOrBlank()) {
                append("CoinGecko MCP Tool Result: ")
                append(mcpContext.take(1200))
                append("\n")
            }
            if (!scannedMint.isNullOrBlank()) {
                append("Scanned CameraX Mint in Context: $scannedMint\n")
            }
        }

        val turnMessage = buildString {
            append(transcript)
            if (liveContext.isNotBlank()) {
                append("\n\n[Live Market Data Context]\n")
                append(liveContext)
            }
        }

        val historySnapshot = synchronized(conversationHistory) { conversationHistory.toList() }

        return try {
            val (rawJson, modelName) = runWithFallback { model, activeModelName, isFallbackAttempt ->
                val chat = model.startChat(history = historySnapshot)
                val buffer = StringBuilder()
                try {
                    chat.sendMessageStream(turnMessage).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString() to activeModelName
                } catch (streamErr: UnknownException) {
                    currentCoroutineContext().ensureActive()
                    if (!isFallbackAttempt || isNonTransientCause(streamErr) || buffer.isNotEmpty()) {
                        throw streamErr
                    }
                    Log.w(
                        TAG,
                        "Fallback model stream failed (${collectDiagnosticText(streamErr)}); retrying unary request",
                        streamErr
                    )
                    val unaryResponse = model.startChat(history = historySnapshot).sendMessage(turnMessage)
                    unaryResponse.text.orEmpty() to activeModelName
                }
            }

            if (rawJson.isBlank()) {
                return AiParseResult(
                    intent = null,
                    summaryResponse = "",
                    errorMessage = "Gemini returned an empty response."
                )
            }

            val json = JSONObject(rawJson)
            val intentType = runCatching {
                IntentType.valueOf(json.optString("intentType", "CONVERSE"))
            }.getOrDefault(IntentType.CONVERSE)

            val action = runCatching {
                TradeAction.valueOf(json.optString("action", "INFO"))
            }.getOrDefault(TradeAction.INFO)

            val sourceToken = json.optString("sourceToken", "SOL").ifBlank { "SOL" }.uppercase()
            val targetQuery = json.optString("targetQuery", "").ifBlank { transcript }
            val suggestedToken = if (json.has("suggestedToken") && !json.isNull("suggestedToken")) {
                json.optString("suggestedToken").takeIf { it.isNotBlank() }
            } else {
                null
            }
            val amountUsd = json.optDouble("amountUsd", 10.0).takeIf { !it.isNaN() && it > 0.0 } ?: 10.0
            val conditionType = runCatching {
                ConditionType.valueOf(json.optString("conditionType", "NONE"))
            }.getOrDefault(ConditionType.NONE)
            val conditionThreshold = if (json.has("conditionThreshold") && !json.isNull("conditionThreshold")) {
                json.optDouble("conditionThreshold").takeIf { !it.isNaN() }
            } else {
                null
            }
            val maxSlippageBps = json.optInt("maxSlippageBps", 100).coerceIn(10, 1000)
            val alertOnly = json.optBoolean("alertOnly", false)
            val strategyCadenceHours = if (json.has("strategyCadenceHours") && !json.isNull("strategyCadenceHours")) {
                json.optInt("strategyCadenceHours").takeIf { it > 0 }
            } else {
                null
            }
            val takeProfitPercent = if (json.has("takeProfitPercent") && !json.isNull("takeProfitPercent")) {
                json.optDouble("takeProfitPercent").takeIf { !it.isNaN() && it > 0.0 }
            } else {
                null
            }
            val spokenSynthesis = json.optString("spokenSynthesis", "")
                .ifBlank { mcpContext?.take(220) ?: "I'm ready whenever you want to check a token or make a move." }

            val resolvedMint = if (
                !scannedMint.isNullOrBlank() &&
                (targetQuery.equals(scannedMint, ignoreCase = true) || transcript.contains("this", ignoreCase = true))
            ) {
                scannedMint
            } else {
                null
            }

            // Persist clean turn in multi-turn history so follow-ups ("buy $10 of it") have full context
            synchronized(conversationHistory) {
                conversationHistory.add(content("user") { text(transcript) })
                conversationHistory.add(content("model") { text(rawJson) })
                trimHistoryLocked()
            }

            val voiceIntent = VoiceIntent(
                intentType = intentType,
                action = action,
                sourceToken = sourceToken,
                targetQuery = resolvedMint ?: targetQuery,
                resolvedMint = resolvedMint,
                amountUsd = amountUsd,
                conditionType = conditionType,
                conditionThreshold = conditionThreshold,
                maxSlippageBps = maxSlippageBps,
                rawTranscript = transcript,
                usedAiFallback = true,
                alertOnly = alertOnly,
                strategyCadenceHours = strategyCadenceHours,
                takeProfitPercent = takeProfitPercent
            )

            AiParseResult(
                intent = voiceIntent,
                summaryResponse = spokenSynthesis,
                suggestedToken = suggestedToken,
                modelUsed = modelName
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini synthesis timed out after failover", e)
            AiParseResult(
                intent = null,
                summaryResponse = "",
                errorMessage = "Gemini query timed out. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val diag = collectDiagnosticText(e)
            Log.e(TAG, "Firebase AI Logic synthesis failed ($diag)", e)
            val userDetail = if (e is UnknownException && e.cause != null) {
                val root = generateSequence<Throwable>(e.cause) { it.cause }.lastOrNull() ?: e.cause!!
                "${root.javaClass.simpleName}: ${root.localizedMessage ?: root.message ?: "unexpected error"}"
            } else {
                e.localizedMessage ?: "Gemini AI query failed."
            }
            AiParseResult(
                intent = null,
                summaryResponse = "",
                errorMessage = userDetail
            )
        }
    }
}
