package com.example.domain.nlp

import com.example.data.repository.SolanaTokenRegistry
import com.example.domain.model.ConditionType
import com.example.domain.model.IntentType
import com.example.domain.model.TradeAction
import com.example.domain.model.VoiceIntent

/**
 * Sub-5ms Fast-Path Regex Intent Parser for unambiguous direct execution & hardware reflexes.
 * Open-ended questions, greetings, sector analysis, comparisons, and multi-turn follow-ups
 * intentionally return null so Gemini 4 Hydrogen + CoinGecko MCP converse naturally.
 */
object IntentParser {

    private val numberWords = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "fifteen" to 15, "twenty" to 20, "twenty five" to 25, "thirty" to 30,
        "forty" to 40, "fifty" to 50, "seventy five" to 75, "hundred" to 100,
        "two hundred" to 200, "five hundred" to 500
    )

    private val buySwapRegex = Regex(
        """^(?:buy|swap|ape|get|purchase)\s+\$?(\d+(?:\.\d+)?)\s*(?:dollars?|bucks?|usd)?\s*(?:worth\s+)?(?:of\s+)?([a-zA-Z0-9]+|this(?:\s+token)?)(?:\s+(?:with|using)\s+([a-zA-Z0-9]+))?$""",
        RegexOption.IGNORE_CASE
    )

    private val solAmountBuyRegex = Regex(
        """^(?:buy|swap)\s+(\d+(?:\.\d+)?)\s+(sol|usdc)\s+(?:of|for|into|to)\s+([a-zA-Z0-9]+)$""",
        RegexOption.IGNORE_CASE
    )

    private val sellRegex = Regex(
        """^sell\s+\$?(\d+(?:\.\d+)?)\s*(?:dollars?|bucks?|usd)?\s*(?:of\s+)?([a-zA-Z0-9]+)$""",
        RegexOption.IGNORE_CASE
    )

    private val conditionalSwapRegex = Regex(
        """^(?:swap|buy)\s+\$?(\d+(?:\.\d+)?)\s*(?:dollars?|bucks?|usd)?\s*(?:of\s+)?([a-zA-Z0-9]+)?\s*(?:to|into|for)\s+([a-zA-Z0-9]+)\s+(?:if|when)\s+([a-zA-Z0-9]+)?\s*(?:hits|reaches|above|below|drops)\s+\$?(\d+(?:\.\d+)?)\s*(%|percent)?$""",
        RegexOption.IGNORE_CASE
    )

    private val simpleDropWatcherRegex = Regex(
        """^(?:swap|buy)\s+\$?(\d+(?:\.\d+)?)\s*(?:dollars?|bucks?|usd)?\s*(?:worth\s+)?(?:of\s+)?([a-zA-Z0-9]+)\s+(?:if|when)\s+(?:it\s+)?drops?\s+(\d+(?:\.\d+)?)\s*(%|percent)?$""",
        RegexOption.IGNORE_CASE
    )

    private val alertPriceRegex = Regex(
        """^(?:alert|notify)(?:\s+me)?\s+(?:if|when)\s+([a-zA-Z0-9]+)\s+(hits|reaches|goes\s+above|above|crosses|drops\s+below|below|falls\s+below|drops)\s+\$?(\d+(?:\.\d+)?)\s*(%|percent)?$""",
        RegexOption.IGNORE_CASE
    )

    private val dcaStrategyRegex = Regex(
        """^(?:set|create|start)?\s*(?:a\s+)?(daily|weekly|hourly)?\s*\$?(\d+(?:\.\d+)?)\s*(?:dollars?|bucks?|usd)?\s*dca\s+(?:into|to|on|for)\s+([a-zA-Z0-9]+)(?:\s+(daily|weekly|hourly))?$""",
        RegexOption.IGNORE_CASE
    )

    private val dcaAltRegex = Regex(
        """^dca\s+\$?(\d+(?:\.\d+)?)\s*(?:dollars?|bucks?|usd)?\s+(?:into|to|on|for)\s+([a-zA-Z0-9]+)(?:\s+(daily|weekly|hourly))?$""",
        RegexOption.IGNORE_CASE
    )

    private val takeProfitRegex = Regex(
        """^(?:take\s+profit|tp|auto\s+take\s+profit)\s+(?:on\s+)?([a-zA-Z0-9]+)\s+(?:at|when)\s*\+?(\d+(?:\.\d+)?)\s*(%|percent)?$""",
        RegexOption.IGNORE_CASE
    )

    private val shortPriceRegex = Regex(
        """^price\s+(?:of\s+)?([a-zA-Z0-9]{2,10})$""",
        RegexOption.IGNORE_CASE
    )

    fun parseFastPath(rawInput: String, scannedMint: String?): VoiceIntent? {
        val normalized = normalizeSpokenNumbers(rawInput.trim())
        val lower = normalized.lowercase()

        if (lower in setOf("cancel", "abort", "stop", "cancel trade", "never mind")) {
            return VoiceIntent(
                intentType = IntentType.CANCEL_TRADE,
                action = TradeAction.INFO,
                rawTranscript = rawInput
            )
        }

        if (lower in setOf("scan", "scan qr", "open scanner", "open camera")) {
            return VoiceIntent(
                intentType = IntentType.OPEN_SCANNER,
                action = TradeAction.INFO,
                rawTranscript = rawInput
            )
        }

        if (lower in setOf(
                "configure dca",
                "setup dca",
                "set up dca",
                "open dca",
                "smart dca",
                "smart voice dca",
                "configure take profit",
                "setup take profit",
                "set up take profit",
                "auto take profit",
                "configure strategy",
                "open strategy",
                "dca and take profit"
            )
        ) {
            val isTp = lower.contains("take profit") || lower.contains("tp")
            return VoiceIntent(
                intentType = IntentType.OPEN_STRATEGY_CONFIG,
                action = if (isTp) TradeAction.SELL else TradeAction.BUY,
                targetQuery = if (isTp) "TAKE_PROFIT" else "DCA",
                rawTranscript = rawInput
            )
        }

        if (lower.contains("portfolio health") || lower == "rebalance" || lower == "rebalance portfolio" || lower == "check my portfolio") {
            return VoiceIntent(
                intentType = IntentType.PORTFOLIO_HEALTH,
                action = TradeAction.INFO,
                targetQuery = "PORTFOLIO",
                rawTranscript = rawInput
            )
        }

        // Direct Base58 mint paste
        if (SolanaTokenRegistry.isValidSolanaMint(rawInput.trim())) {
            return VoiceIntent(
                intentType = IntentType.PRICE_CHECK,
                action = TradeAction.INFO,
                targetQuery = rawInput.trim(),
                resolvedMint = rawInput.trim(),
                rawTranscript = rawInput
            )
        }

        // Alert-only threshold voice command ("Alert me if SOL hits 200", "Notify me when BONK drops below 0.00002")
        alertPriceRegex.find(normalized)?.let { match ->
            val target = match.groupValues[1].uppercase()
            val verb = match.groupValues[2].lowercase()
            val threshold = match.groupValues[3].toDoubleOrNull() ?: 0.0
            val isPct = match.groupValues[4].isNotBlank()
            val condType = when {
                isPct && verb.contains("drop") -> ConditionType.PRICE_DROP_PERCENT
                verb.contains("below") || verb.contains("drop") || verb.contains("fall") -> ConditionType.PRICE_TARGET_BELOW
                else -> ConditionType.PRICE_TARGET_ABOVE
            }
            return VoiceIntent(
                intentType = IntentType.CREATE_WATCHER,
                action = TradeAction.INFO,
                sourceToken = "SOL",
                targetQuery = target,
                amountUsd = 10.0,
                conditionType = condType,
                conditionThreshold = threshold,
                alertOnly = true,
                rawTranscript = rawInput
            )
        }

        // DCA strategy command ("Set weekly $25 DCA into SOL", "DCA $10 into JUP daily")
        dcaStrategyRegex.find(normalized)?.let { match ->
            val cadenceWord = match.groupValues[1].ifBlank { match.groupValues[4] }.lowercase()
            val amountUsd = match.groupValues[2].toDoubleOrNull() ?: 10.0
            val target = match.groupValues[3].uppercase()
            val hours = when (cadenceWord) {
                "hourly" -> 1
                "daily" -> 24
                else -> 168
            }
            return VoiceIntent(
                intentType = IntentType.CREATE_STRATEGY,
                action = TradeAction.BUY,
                sourceToken = "SOL",
                targetQuery = target,
                amountUsd = amountUsd,
                strategyCadenceHours = hours,
                rawTranscript = rawInput
            )
        }

        dcaAltRegex.find(normalized)?.let { match ->
            val amountUsd = match.groupValues[1].toDoubleOrNull() ?: 10.0
            val target = match.groupValues[2].uppercase()
            val cadenceWord = match.groupValues[3].lowercase()
            val hours = when (cadenceWord) {
                "hourly" -> 1
                "daily" -> 24
                else -> 168
            }
            return VoiceIntent(
                intentType = IntentType.CREATE_STRATEGY,
                action = TradeAction.BUY,
                sourceToken = "SOL",
                targetQuery = target,
                amountUsd = amountUsd,
                strategyCadenceHours = hours,
                rawTranscript = rawInput
            )
        }

        // Take-Profit strategy command ("Take profit on BONK at +25%")
        takeProfitRegex.find(normalized)?.let { match ->
            val target = match.groupValues[1].uppercase()
            val gainPct = match.groupValues[2].toDoubleOrNull() ?: 25.0
            return VoiceIntent(
                intentType = IntentType.CREATE_STRATEGY,
                action = TradeAction.SELL,
                sourceToken = target,
                targetQuery = target,
                amountUsd = 25.0,
                takeProfitPercent = gainPct,
                rawTranscript = rawInput
            )
        }

        // Exact conditional order command
        conditionalSwapRegex.find(normalized)?.let { match ->
            val usd = match.groupValues[1].toDoubleOrNull() ?: 10.0
            val source = match.groupValues[2].ifBlank { "SOL" }.uppercase()
            val target = match.groupValues[3].uppercase()
            val threshold = match.groupValues[5].toDoubleOrNull() ?: 0.0
            val isPercent = match.groupValues[6].isNotBlank() || lower.contains("drops")
            val condType = when {
                isPercent -> ConditionType.PRICE_DROP_PERCENT
                lower.contains("below") -> ConditionType.PRICE_TARGET_BELOW
                else -> ConditionType.PRICE_TARGET_ABOVE
            }
            return VoiceIntent(
                intentType = IntentType.CREATE_WATCHER,
                action = TradeAction.SWAP,
                sourceToken = source,
                targetQuery = target,
                amountUsd = usd,
                conditionType = condType,
                conditionThreshold = threshold,
                alertOnly = false,
                rawTranscript = rawInput
            )
        }

        simpleDropWatcherRegex.find(normalized)?.let { match ->
            val usd = match.groupValues[1].toDoubleOrNull() ?: 10.0
            val target = match.groupValues[2].uppercase()
            val pct = match.groupValues[3].toDoubleOrNull() ?: 2.0
            return VoiceIntent(
                intentType = IntentType.CREATE_WATCHER,
                action = TradeAction.BUY,
                sourceToken = "SOL",
                targetQuery = target,
                amountUsd = usd,
                conditionType = ConditionType.PRICE_DROP_PERCENT,
                conditionThreshold = pct,
                alertOnly = false,
                rawTranscript = rawInput
            )
        }

        // "Buy 20 of trending token"
        if ((lower.startsWith("buy ") || lower.startsWith("swap ")) && lower.contains("trending") && !lower.contains("?")) {
            val amount = Regex("""\$?(\d+(?:\.\d+)?)""").find(normalized)?.groupValues?.get(1)?.toDoubleOrNull() ?: 20.0
            return VoiceIntent(
                intentType = IntentType.EXECUTE_SWAP,
                action = TradeAction.BUY,
                sourceToken = "SOL",
                targetQuery = "__TOP_TRENDING__",
                amountUsd = amount,
                rawTranscript = rawInput
            )
        }

        // "Buy 2 SOL of BONK"
        solAmountBuyRegex.find(normalized)?.let { match ->
            val tokenAmt = match.groupValues[1].toDoubleOrNull() ?: 0.1
            val source = match.groupValues[2].uppercase()
            val target = match.groupValues[3].uppercase()
            return VoiceIntent(
                intentType = IntentType.EXECUTE_SWAP,
                action = TradeAction.BUY,
                sourceToken = source,
                targetQuery = target,
                amountUsd = if (source == "USDC") tokenAmt else tokenAmt * 180.0,
                sourceAmountTokens = tokenAmt,
                rawTranscript = rawInput
            )
        }

        // Exact "Buy $15 of BONK" or "Buy $10 of this" (not pronouns like "it" / "that" which route to Gemini chat context)
        buySwapRegex.find(normalized)?.let { match ->
            val usd = match.groupValues[1].toDoubleOrNull() ?: 10.0
            val rawTarget = match.groupValues[2].trim()
            val targetLower = rawTarget.lowercase()
            if (targetLower in setOf("it", "that", "one", "them", "something")) {
                return null
            }
            val source = match.groupValues[3].ifBlank { "SOL" }.uppercase()
            val useScanned = targetLower.startsWith("this") && !scannedMint.isNullOrBlank()
            if (targetLower.startsWith("this") && scannedMint.isNullOrBlank()) {
                return null
            }
            return VoiceIntent(
                intentType = IntentType.EXECUTE_SWAP,
                action = TradeAction.BUY,
                sourceToken = source,
                targetQuery = if (useScanned) scannedMint!! else rawTarget.uppercase(),
                resolvedMint = if (useScanned) scannedMint else null,
                amountUsd = usd,
                rawTranscript = rawInput
            )
        }

        sellRegex.find(normalized)?.let { match ->
            val usd = match.groupValues[1].toDoubleOrNull() ?: 10.0
            val token = match.groupValues[2].uppercase()
            if (token.lowercase() in setOf("it", "that", "this")) return null
            return VoiceIntent(
                intentType = IntentType.EXECUTE_SWAP,
                action = TradeAction.SELL,
                sourceToken = token,
                targetQuery = "USDC",
                amountUsd = usd,
                rawTranscript = rawInput
            )
        }

        // Ultra-short ticker price check like "price sol"
        shortPriceRegex.find(normalized)?.let { match ->
            val token = match.groupValues[1].uppercase()
            return VoiceIntent(
                intentType = IntentType.PRICE_CHECK,
                action = TradeAction.INFO,
                targetQuery = token,
                rawTranscript = rawInput
            )
        }

        // Route all natural language questions, greetings, trending/sector queries, and follow-ups to Gemini!
        return null
    }

    private fun normalizeSpokenNumbers(input: String): String {
        var result = input
        result = result.replace(Regex("\\bone hundred(?: and)? ninety\\b", RegexOption.IGNORE_CASE), "190")
        result = result.replace(Regex("\\bone hundred(?: and)? eighty\\b", RegexOption.IGNORE_CASE), "180")
        result = result.replace(Regex("\\bone hundred(?: and)? fifty\\b", RegexOption.IGNORE_CASE), "150")
        numberWords.entries.sortedByDescending { it.key.length }.forEach { (word, num) ->
            result = result.replace(Regex("\\b$word\\b", RegexOption.IGNORE_CASE), num.toString())
        }
        return result
    }
}
