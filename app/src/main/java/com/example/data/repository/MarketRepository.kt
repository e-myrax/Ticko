package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.JupiterQuoteResponse
import com.example.data.model.JupiterSwapRequest
import com.example.data.model.OnChainIncludedDto
import com.example.data.model.OnChainPoolDto
import com.example.data.remote.CoinGeckoApiService
import com.example.data.remote.CoinGeckoMcpClient
import com.example.data.remote.JupiterApiService
import com.example.domain.model.GuardrailConfig
import com.example.domain.model.GuardrailEvaluation
import com.example.domain.model.KnownSolanaToken
import com.example.domain.model.McpToolInfo
import com.example.domain.model.SectorSummary
import com.example.domain.model.StagedSwapQuote
import com.example.domain.model.TokenMarketSnapshot
import com.example.domain.model.VoiceIntent
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.roundToLong

private const val TAG = "MarketRepository"

object SolanaTokenRegistry {
    const val SOL_MINT = "So11111111111111111111111111111111111111112"
    const val USDC_MINT = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    const val BONK_MINT = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
    const val JUP_MINT = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN"
    const val JTO_MINT = "jtojtomepa8beP8AuQc6eXt5FriJwfFMwQx2v2f9mCL"
    const val WIF_MINT = "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm"
    const val PYTH_MINT = "HZ1JovNiVvGrGNiiYvEozEVgZ58xaU3RKwX8eACQBCt3"
    const val RENDER_MINT = "rndrizKT3MK1iimdxRdWabcF7Zg7AR5T4nud4EkHBof"
    const val HNT_MINT = "hntyVP6YFm1Hg25TN9WGLqM12b8TQmcknKrdu1oxWux"
    const val RAY_MINT = "4k3Dyjzvzp8eMZWUXbBCjEvwSkkk59S5iCNLY3QrkX6R"
    const val POPCAT_MINT = "7GCihgDB8fe6KNjn2MYtkzZcRjQy3t9GHdC8uHYmW2hr"

    val knownTokens = listOf(
        KnownSolanaToken("SOL", "Solana", SOL_MINT, "solana", 9, "Layer 1"),
        KnownSolanaToken("USDC", "USD Coin", USDC_MINT, "usd-coin", 6, "Stablecoin"),
        KnownSolanaToken("BONK", "Bonk", BONK_MINT, "bonk", 5, "Solana Meme"),
        KnownSolanaToken("JUP", "Jupiter", JUP_MINT, "jupiter-exchange-solana", 6, "DeFi"),
        KnownSolanaToken("JTO", "Jito", JTO_MINT, "jito-governance-token", 9, "Liquid Staking"),
        KnownSolanaToken("WIF", "dogwifhat", WIF_MINT, "dogwifcoin", 6, "Solana Meme"),
        KnownSolanaToken("PYTH", "Pyth Network", PYTH_MINT, "pyth-network", 6, "Oracle"),
        KnownSolanaToken("RENDER", "Render", RENDER_MINT, "render-token", 8, "DePIN & AI"),
        KnownSolanaToken("HNT", "Helium", HNT_MINT, "helium", 8, "DePIN"),
        KnownSolanaToken("RAY", "Raydium", RAY_MINT, "raydium", 6, "DEX"),
        KnownSolanaToken("POPCAT", "Popcat", POPCAT_MINT, "popcat", 9, "Solana Meme")
    )

    private val base58Regex = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")

    fun findBySymbolOrName(query: String): KnownSolanaToken? {
        val cleaned = query.trim().lowercase()
        return knownTokens.firstOrNull {
            it.symbol.lowercase() == cleaned || it.name.lowercase() == cleaned
        }
    }

    fun isValidSolanaMint(value: String): Boolean = base58Regex.matches(value.trim())
}

class MarketRepository {

    val gson: Gson = Gson()

    private fun isConfiguredKey(key: String): Boolean =
        key.isNotBlank() && !key.startsWith("PLACEHOLDER") && !key.startsWith("YOUR_") && !key.startsWith("MY_")

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val reqBuilder = chain.request().newBuilder()
                .header("Accept", "application/json")
            val url = chain.request().url.toString()
            if (url.contains("coingecko.com")) {
                if (isConfiguredKey(BuildConfig.COINGECKO_PRO_API_KEY)) {
                    reqBuilder.header("x-cg-pro-api-key", BuildConfig.COINGECKO_PRO_API_KEY)
                } else if (isConfiguredKey(BuildConfig.COINGECKO_DEMO_API_KEY)) {
                    reqBuilder.header("x-cg-demo-api-key", BuildConfig.COINGECKO_DEMO_API_KEY)
                }
            }
            chain.proceed(reqBuilder.build())
        }
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    private val coinGeckoBaseUrl: String
        get() = if (isConfiguredKey(BuildConfig.COINGECKO_PRO_API_KEY)) {
            "https://pro-api.coingecko.com/api/v3/"
        } else {
            "https://api.coingecko.com/api/v3/"
        }

    val coinGeckoApi: CoinGeckoApiService = Retrofit.Builder()
        .baseUrl(coinGeckoBaseUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(CoinGeckoApiService::class.java)

    private val jupiterPrimaryApi: JupiterApiService = Retrofit.Builder()
        .baseUrl("https://quote-api.jup.ag/v6/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(JupiterApiService::class.java)

    private val jupiterLiteApi: JupiterApiService = Retrofit.Builder()
        .baseUrl("https://lite-api.jup.ag/swap/v1/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(JupiterApiService::class.java)

    val mcpClient = CoinGeckoMcpClient(okHttpClient, gson)

    suspend fun fetchCoreSolanaPrices(): List<TokenMarketSnapshot> = withContext(Dispatchers.IO) {
        val coreTokens = SolanaTokenRegistry.knownTokens.take(7)
        val ids = coreTokens.joinToString(",") { it.coingeckoId }
        val simpleMap = runCatching {
            coinGeckoApi.getSimplePrices(ids = ids)
        }.getOrElse { emptyMap() }

        val onChainPrices = runCatching {
            val mints = coreTokens.joinToString(",") { it.mintAddress }
            coinGeckoApi.getOnChainTokenPrices(mints).data?.attributes?.tokenPrices ?: emptyMap()
        }.getOrElse { emptyMap() }

        coreTokens.map { token ->
            val simpleEntry = simpleMap[token.coingeckoId]
            val price = simpleEntry?.get("usd")
                ?: onChainPrices[token.mintAddress]?.toDoubleOrNull()
                ?: 0.0
            val change24h = simpleEntry?.get("usd_24h_change") ?: 0.0
            val vol24h = simpleEntry?.get("usd_24h_vol") ?: 0.0
            TokenMarketSnapshot(
                symbol = token.symbol,
                name = token.name,
                mintAddress = token.mintAddress,
                coingeckoId = token.coingeckoId,
                priceUsd = price,
                priceChange24h = change24h,
                volume24hUsd = vol24h,
                decimals = token.decimals,
                categoryLabel = token.category,
                reserveInUsd = if (price > 0.0) 10_000_000.0 else 0.0
            )
        }
    }

    suspend fun fetchTrendingSolanaPools(): List<TokenMarketSnapshot> = withContext(Dispatchers.IO) {
        try {
            val response = coinGeckoApi.getSolanaTrendingPools()
            val includedMap = response.included.orEmpty().associateBy { it.id }
            response.data.mapNotNull { pool ->
                mapPoolToSnapshot(pool, includedMap)
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchTrendingSolanaPools failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun fetchTopSafeTrendingToken(minLiquidityUsd: Double): TokenMarketSnapshot? {
        val pools = fetchTrendingSolanaPools()
        return pools.firstOrNull { it.reserveInUsd >= minLiquidityUsd && it.priceUsd > 0.0 }
            ?: pools.firstOrNull { it.priceUsd > 0.0 }
    }

    suspend fun fetchSimpleSolPriceUsd(): Double = withContext(Dispatchers.IO) {
        runCatching {
            coinGeckoApi.getSimplePrices("solana")["solana"]?.get("usd")
        }.getOrNull()
            ?: runCatching {
                coinGeckoApi.getOnChainTokenPrices(SolanaTokenRegistry.SOL_MINT)
                    .data?.attributes?.tokenPrices?.get(SolanaTokenRegistry.SOL_MINT)?.toDoubleOrNull()
            }.getOrNull()
            ?: 0.0
    }

    suspend fun fetchSectorIntelligence(sectorKeyword: String): SectorSummary? = withContext(Dispatchers.IO) {
        try {
            val categories = coinGeckoApi.getCoinCategories()
            val kw = sectorKeyword.trim().lowercase()
            val matched = categories.firstOrNull { cat ->
                cat.id.lowercase().contains(kw) || cat.name.lowercase().contains(kw)
            } ?: categories.firstOrNull { cat ->
                when {
                    kw.contains("depin") -> cat.id.contains("depin")
                    kw.contains("ai") -> cat.id.contains("artificial-intelligence") || cat.id.contains("ai-agents")
                    kw.contains("meme") -> cat.id.contains("meme")
                    kw.contains("solana") -> cat.id.contains("solana")
                    else -> false
                }
            } ?: return@withContext null

            val markets = coinGeckoApi.getCoinMarkets(
                category = matched.id,
                perPage = 5
            )
            val snapshots = markets.take(3).map { m ->
                val known = SolanaTokenRegistry.findBySymbolOrName(m.symbol)
                TokenMarketSnapshot(
                    symbol = m.symbol.uppercase(),
                    name = m.name,
                    mintAddress = known?.mintAddress ?: "",
                    coingeckoId = m.id,
                    imageUrl = m.image,
                    priceUsd = m.currentPrice ?: 0.0,
                    priceChange24h = m.priceChange24h ?: 0.0,
                    priceChange1h = m.priceChange1h ?: 0.0,
                    volume24hUsd = m.totalVolume ?: 0.0,
                    categoryLabel = matched.name
                )
            }
            SectorSummary(
                categoryId = matched.id,
                categoryName = matched.name,
                marketCapUsd = matched.marketCap ?: 0.0,
                volume24hUsd = matched.volume24h ?: 0.0,
                change24hPct = matched.marketCapChange24h ?: 0.0,
                topCoins = snapshots
            )
        } catch (e: Exception) {
            Log.w(TAG, "fetchSectorIntelligence failed: ${e.message}")
            null
        }
    }

    suspend fun resolveAndVerifyToken(queryOrMint: String): TokenMarketSnapshot? = withContext(Dispatchers.IO) {
        val trimmed = queryOrMint.trim()
        val resolvedMint = if (SolanaTokenRegistry.isValidSolanaMint(trimmed)) {
            trimmed
        } else {
            SolanaTokenRegistry.findBySymbolOrName(trimmed)?.mintAddress
        }

        // 1. Try direct OnChain Solana token endpoint if we have a mint
        if (!resolvedMint.isNullOrBlank()) {
            val details = runCatching { coinGeckoApi.getOnChainTokenDetails(resolvedMint) }.getOrNull()
            val pools = runCatching { coinGeckoApi.getOnChainTokenPools(resolvedMint) }.getOrNull()
            val topPool = pools?.data?.firstOrNull()
            val includedMap = (pools?.included.orEmpty() + details?.included.orEmpty()).associateBy { it.id }

            val tokenAttrs = details?.data?.attributes
            if (tokenAttrs != null) {
                val poolAttrs = topPool?.attributes
                val poolAddr = poolAttrs?.address.orEmpty()
                val ohlcv = if (poolAddr.isNotBlank()) fetchPoolOhlcv(poolAddr) else emptyList()
                val reserveUsd = poolAttrs?.reserveInUsd?.toDoubleOrNull()
                    ?: tokenAttrs.totalReserveInUsd?.toDoubleOrNull()
                    ?: 0.0
                val dexId = topPool?.relationships?.dex?.data?.id
                val dexName = extractDexName(dexId, includedMap)
                val priceUsd = tokenAttrs.priceUsd?.toDoubleOrNull()
                    ?: poolAttrs?.baseTokenPriceUsd?.toDoubleOrNull()
                    ?: 0.0
                val h1Tx = poolAttrs?.transactions?.get("h1")
                val txCount1h = (h1Tx?.buys ?: 0) + (h1Tx?.sells ?: 0)

                return@withContext TokenMarketSnapshot(
                    symbol = (tokenAttrs.symbol ?: SolanaTokenRegistry.findBySymbolOrName(trimmed)?.symbol ?: "TOKEN").uppercase(),
                    name = tokenAttrs.name ?: trimmed,
                    mintAddress = tokenAttrs.address ?: resolvedMint,
                    coingeckoId = tokenAttrs.coingeckoCoinId,
                    imageUrl = tokenAttrs.imageUrl,
                    priceUsd = priceUsd,
                    priceChange24h = poolAttrs?.priceChangePercentage?.get("h24")?.toDoubleOrNull() ?: 0.0,
                    priceChange1h = poolAttrs?.priceChangePercentage?.get("h1")?.toDoubleOrNull() ?: 0.0,
                    reserveInUsd = reserveUsd,
                    volume24hUsd = tokenAttrs.volumeUsd?.get("h24")?.toDoubleOrNull()
                        ?: poolAttrs?.volumeUsd?.get("h24")?.toDoubleOrNull() ?: 0.0,
                    volume1hUsd = poolAttrs?.volumeUsd?.get("h1")?.toDoubleOrNull() ?: 0.0,
                    txCount1h = txCount1h,
                    decimals = tokenAttrs.decimals ?: SolanaTokenRegistry.findBySymbolOrName(trimmed)?.decimals ?: 6,
                    dexName = dexName,
                    poolAddress = poolAddr,
                    categoryLabel = SolanaTokenRegistry.findBySymbolOrName(trimmed)?.category ?: "Solana On-Chain",
                    ohlcvCloses = ohlcv
                )
            }
        }

        // 2. Fallback: Search On-Chain Solana pools by keyword
        val searchPools = runCatching {
            coinGeckoApi.searchOnChainPools(query = trimmed, network = "solana")
        }.getOrNull()

        val includedMap = searchPools?.included.orEmpty().associateBy { it.id }
        val firstPool = searchPools?.data?.firstOrNull()
        if (firstPool != null) {
            val snap = mapPoolToSnapshot(firstPool, includedMap)
            if (snap != null) {
                val ohlcv = if (snap.poolAddress.isNotBlank()) fetchPoolOhlcv(snap.poolAddress) else emptyList()
                return@withContext snap.copy(ohlcvCloses = ohlcv)
            }
        }

        // 3. Fallback: Simple price if known token
        val known = SolanaTokenRegistry.findBySymbolOrName(trimmed)
        if (known != null) {
            val prices = runCatching { coinGeckoApi.getSimplePrices(known.coingeckoId) }.getOrNull()
            val entry = prices?.get(known.coingeckoId)
            val price = entry?.get("usd") ?: 0.0
            if (price > 0.0) {
                return@withContext TokenMarketSnapshot(
                    symbol = known.symbol,
                    name = known.name,
                    mintAddress = known.mintAddress,
                    coingeckoId = known.coingeckoId,
                    priceUsd = price,
                    priceChange24h = entry?.get("usd_24h_change") ?: 0.0,
                    volume24hUsd = entry?.get("usd_24h_vol") ?: 0.0,
                    reserveInUsd = 10_000_000.0,
                    decimals = known.decimals,
                    categoryLabel = known.category
                )
            }
        }

        null
    }

    suspend fun fetchPoolOhlcv(poolAddress: String): List<Double> = withContext(Dispatchers.IO) {
        try {
            val res = coinGeckoApi.getPoolOhlcvMinute(poolAddress, limit = 60)
            res.data?.attributes?.ohlcvList.orEmpty()
                .mapNotNull { candle -> candle.getOrNull(4) }
                .reversed()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun evaluateAndStageSwap(
        intent: VoiceIntent,
        guardrails: GuardrailConfig,
        userPublicKey: String?
    ): Result<StagedSwapQuote> = withContext(Dispatchers.IO) {
        try {
            val targetToken = resolveAndVerifyToken(intent.resolvedMint ?: intent.targetQuery)
                ?: return@withContext Result.failure(
                    IllegalStateException("Could not resolve '${intent.targetQuery}' on CoinGecko Solana index.")
                )

            if (intent.amountUsd > guardrails.maxTradeUsd) {
                val eval = GuardrailEvaluation(
                    passed = false,
                    liquidityUsd = targetToken.reserveInUsd,
                    estimatedPriceImpactPct = 0.0,
                    requestedAmountUsd = intent.amountUsd,
                    violationReason = "Trade amount $${intent.amountUsd} exceeds guardrail limit $${guardrails.maxTradeUsd}."
                )
                return@withContext Result.success(
                    StagedSwapQuote(
                        intent = intent,
                        inputSymbol = intent.sourceToken,
                        inputMint = SolanaTokenRegistry.SOL_MINT,
                        inputAmountRaw = 0L,
                        inputAmountFormatted = "0",
                        targetToken = targetToken,
                        outputAmountFormatted = "0",
                        dexRouteLabel = targetToken.dexName,
                        estimatedPriceImpactPct = 0.0,
                        guardrailEvaluation = eval,
                        quoteJsonPayload = ""
                    )
                )
            }

            // Guardrail Check #1: Minimum Pool Liquidity Floor ($25,000 default)
            if (targetToken.reserveInUsd < guardrails.minPoolLiquidityUsd) {
                val eval = GuardrailEvaluation(
                    passed = false,
                    liquidityUsd = targetToken.reserveInUsd,
                    estimatedPriceImpactPct = 0.0,
                    requestedAmountUsd = intent.amountUsd,
                    violationReason = "Warning: Liquidity for ${targetToken.symbol} is $${targetToken.reserveInUsd.toLong()}, below your $${guardrails.minPoolLiquidityUsd.toLong()} safety floor."
                )
                return@withContext Result.success(
                    StagedSwapQuote(
                        intent = intent,
                        inputSymbol = intent.sourceToken,
                        inputMint = SolanaTokenRegistry.SOL_MINT,
                        inputAmountRaw = 0L,
                        inputAmountFormatted = "0",
                        targetToken = targetToken,
                        outputAmountFormatted = "0",
                        dexRouteLabel = targetToken.dexName,
                        estimatedPriceImpactPct = 0.0,
                        guardrailEvaluation = eval,
                        quoteJsonPayload = ""
                    )
                )
            }

            // Compute input mint and raw lamports/units
            val sourceKnown = SolanaTokenRegistry.findBySymbolOrName(intent.sourceToken)
                ?: SolanaTokenRegistry.knownTokens.first()
            val inputMint = sourceKnown.mintAddress
            val sourcePriceUsd = if (sourceKnown.symbol == "USDC") 1.0 else fetchSimpleSolPriceUsd().takeIf { it > 0.0 } ?: 180.0
            val sourceAmountTokens = intent.sourceAmountTokens ?: (intent.amountUsd / sourcePriceUsd)
            val inputAmountRaw = (sourceAmountTokens * 10.0.pow(sourceKnown.decimals)).roundToLong().coerceAtLeast(1L)
            val effectiveSlippageBps = minOf(intent.maxSlippageBps, guardrails.maxSlippageBps)

            // Request Jupiter Aggregator Quote
            val quoteElement = runCatching {
                jupiterPrimaryApi.getQuoteRaw(inputMint, targetToken.mintAddress, inputAmountRaw, effectiveSlippageBps)
            }.getOrElse {
                jupiterLiteApi.getQuoteRaw(inputMint, targetToken.mintAddress, inputAmountRaw, effectiveSlippageBps)
            }

            val quoteDto = gson.fromJson(quoteElement, JupiterQuoteResponse::class.java)
            val priceImpactPct = (quoteDto.priceImpactPct?.toDoubleOrNull() ?: 0.0) * 100.0
            val maxSlippagePct = guardrails.maxSlippageBps / 100.0

            val routeLabel = quoteDto.routePlan
                ?.mapNotNull { it.swapInfo?.label }
                ?.distinct()
                ?.joinToString(" -> ")
                ?.ifBlank { targetToken.dexName }
                ?: targetToken.dexName

            val outAmountHuman = (quoteDto.outAmount.toDoubleOrNull() ?: 0.0) / 10.0.pow(targetToken.decimals)
            val outFormatted = formatTokenAmount(outAmountHuman)
            val inFormatted = formatTokenAmount(sourceAmountTokens)

            if (priceImpactPct > maxSlippagePct) {
                val eval = GuardrailEvaluation(
                    passed = false,
                    liquidityUsd = targetToken.reserveInUsd,
                    estimatedPriceImpactPct = priceImpactPct,
                    requestedAmountUsd = intent.amountUsd,
                    violationReason = "Estimated price impact (${String.format("%.2f", priceImpactPct)}%) exceeds slippage cap (${String.format("%.2f", maxSlippagePct)}%)."
                )
                return@withContext Result.success(
                    StagedSwapQuote(
                        intent = intent,
                        inputSymbol = sourceKnown.symbol,
                        inputMint = inputMint,
                        inputAmountRaw = inputAmountRaw,
                        inputAmountFormatted = inFormatted,
                        targetToken = targetToken,
                        outputAmountFormatted = outFormatted,
                        dexRouteLabel = routeLabel,
                        estimatedPriceImpactPct = priceImpactPct,
                        guardrailEvaluation = eval,
                        quoteJsonPayload = quoteElement.toString()
                    )
                )
            }

            // Serialize swap transaction via Jupiter if wallet public key is connected
            var serializedTxBase64: String? = null
            if (!userPublicKey.isNullOrBlank()) {
                val swapRequest = JupiterSwapRequest(
                    quoteResponse = quoteElement,
                    userPublicKey = userPublicKey
                )
                serializedTxBase64 = runCatching {
                    jupiterPrimaryApi.buildSwapTransaction(swapRequest).swapTransaction
                }.getOrElse {
                    runCatching {
                        jupiterLiteApi.buildSwapTransaction(swapRequest).swapTransaction
                    }.getOrNull()
                }
            }

            Result.success(
                StagedSwapQuote(
                    intent = intent,
                    inputSymbol = sourceKnown.symbol,
                    inputMint = inputMint,
                    inputAmountRaw = inputAmountRaw,
                    inputAmountFormatted = inFormatted,
                    targetToken = targetToken,
                    outputAmountFormatted = outFormatted,
                    dexRouteLabel = routeLabel,
                    estimatedPriceImpactPct = priceImpactPct,
                    guardrailEvaluation = GuardrailEvaluation(
                        passed = true,
                        liquidityUsd = targetToken.reserveInUsd,
                        estimatedPriceImpactPct = priceImpactPct,
                        requestedAmountUsd = intent.amountUsd
                    ),
                    quoteJsonPayload = quoteElement.toString(),
                    serializedTransactionBase64 = serializedTxBase64
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "evaluateAndStageSwap failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchMcpTools(): List<McpToolInfo> = mcpClient.listTools()

    suspend fun runMcpQuery(query: String): String? = mcpClient.queryMarketViaMcp(query)

    private fun mapPoolToSnapshot(
        pool: OnChainPoolDto,
        includedMap: Map<String, OnChainIncludedDto>
    ): TokenMarketSnapshot? {
        val attrs = pool.attributes ?: return null
        val baseTokenId = pool.relationships?.baseToken?.data?.id
        val baseIncluded = baseTokenId?.let { includedMap[it] }?.attributes?.asJsonObject
        val baseSymbol = baseIncluded?.get("symbol")?.asString
            ?: attrs.name?.substringBefore("/")?.trim()
            ?: return null
        val baseName = baseIncluded?.get("name")?.asString ?: baseSymbol
        val mintAddress = baseIncluded?.get("address")?.asString
            ?: baseTokenId?.removePrefix("solana_")
            ?: ""
        val imageUrl = baseIncluded?.get("image_url")?.asString
        val decimals = baseIncluded?.get("decimals")?.asInt ?: 6
        val coingeckoId = baseIncluded?.get("coingecko_coin_id")?.asString

        val dexId = pool.relationships?.dex?.data?.id
        val dexName = extractDexName(dexId, includedMap)
        val h1Tx = attrs.transactions?.get("h1")
        val txCount1h = (h1Tx?.buys ?: 0) + (h1Tx?.sells ?: 0)

        return TokenMarketSnapshot(
            symbol = baseSymbol.uppercase(),
            name = baseName,
            mintAddress = mintAddress,
            coingeckoId = coingeckoId,
            imageUrl = imageUrl,
            priceUsd = attrs.baseTokenPriceUsd?.toDoubleOrNull() ?: 0.0,
            priceChange24h = attrs.priceChangePercentage?.get("h24")?.toDoubleOrNull() ?: 0.0,
            priceChange1h = attrs.priceChangePercentage?.get("h1")?.toDoubleOrNull() ?: 0.0,
            reserveInUsd = attrs.reserveInUsd?.toDoubleOrNull() ?: 0.0,
            volume24hUsd = attrs.volumeUsd?.get("h24")?.toDoubleOrNull() ?: 0.0,
            volume1hUsd = attrs.volumeUsd?.get("h1")?.toDoubleOrNull() ?: 0.0,
            txCount1h = txCount1h,
            decimals = decimals,
            dexName = dexName,
            poolAddress = attrs.address.orEmpty()
        )
    }

    private fun extractDexName(
        dexId: String?,
        includedMap: Map<String, OnChainIncludedDto>
    ): String {
        val obj: JsonObject? = dexId?.let { includedMap[it] }?.attributes?.asJsonObject
        return obj?.get("name")?.asString
            ?: dexId?.replace("solana_", "")?.replaceFirstChar { it.uppercase() }
            ?: "Raydium"
    }

    private fun formatTokenAmount(amount: Double): String = when {
        amount >= 1000.0 -> String.format("%,.0f", amount)
        amount >= 1.0 -> String.format("%.3f", amount)
        else -> String.format("%.6f", amount)
    }
}
