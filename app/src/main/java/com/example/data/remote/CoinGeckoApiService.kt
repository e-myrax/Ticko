package com.example.data.remote

import com.example.data.model.CoinCategoryDto
import com.example.data.model.CoinMarketDto
import com.example.data.model.CoinSearchResponseDto
import com.example.data.model.OhlcvResponseDto
import com.example.data.model.OnChainTokenResponse
import com.example.data.model.OnChainTrendingPoolsResponse
import com.example.data.model.SimpleTokenPriceOnChainResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface CoinGeckoApiService {

    @GET("coins/categories")
    suspend fun getCoinCategories(
        @Query("order") order: String = "market_cap_desc"
    ): List<CoinCategoryDto>

    @GET("coins/markets")
    suspend fun getCoinMarkets(
        @Query("vs_currency") vsCurrency: String = "usd",
        @Query("category") category: String? = null,
        @Query("ids") ids: String? = null,
        @Query("order") order: String = "market_cap_desc",
        @Query("per_page") perPage: Int = 15,
        @Query("page") page: Int = 1,
        @Query("price_change_percentage") priceChangePercentage: String = "1h,24h"
    ): List<CoinMarketDto>

    @GET("search")
    suspend fun searchCoins(
        @Query("query") query: String
    ): CoinSearchResponseDto

    @GET("simple/price")
    suspend fun getSimplePrices(
        @Query("ids") ids: String,
        @Query("vs_currencies") vsCurrencies: String = "usd",
        @Query("include_24hr_change") include24hrChange: Boolean = true,
        @Query("include_24hr_vol") include24hrVol: Boolean = true
    ): Map<String, Map<String, Double>>

    @GET("onchain/networks/solana/trending_pools")
    suspend fun getSolanaTrendingPools(
        @Query("include") include: String = "base_token,quote_token,dex",
        @Query("duration") duration: String = "1h"
    ): OnChainTrendingPoolsResponse

    @GET("onchain/simple/networks/solana/token_price/{addresses}")
    suspend fun getOnChainTokenPrices(
        @Path("addresses") addresses: String
    ): SimpleTokenPriceOnChainResponse

    @GET("onchain/networks/solana/tokens/{token_address}")
    suspend fun getOnChainTokenDetails(
        @Path("token_address") tokenAddress: String,
        @Query("include") include: String = "top_pools"
    ): OnChainTokenResponse

    @GET("onchain/networks/solana/tokens/{token_address}/pools")
    suspend fun getOnChainTokenPools(
        @Path("token_address") tokenAddress: String,
        @Query("include") include: String = "base_token,quote_token,dex"
    ): OnChainTrendingPoolsResponse

    @GET("onchain/search/pools")
    suspend fun searchOnChainPools(
        @Query("query") query: String,
        @Query("network") network: String = "solana",
        @Query("include") include: String = "base_token,quote_token,dex"
    ): OnChainTrendingPoolsResponse

    @GET("onchain/networks/solana/pools/{pool_address}/ohlcv/minute")
    suspend fun getPoolOhlcvMinute(
        @Path("pool_address") poolAddress: String,
        @Query("limit") limit: Int = 60
    ): OhlcvResponseDto
}
