package com.example.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class CoinCategoryDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("market_cap") val marketCap: Double? = null,
    @SerializedName("market_cap_change_24h") val marketCapChange24h: Double? = null,
    @SerializedName("volume_24h") val volume24h: Double? = null,
    @SerializedName("top_3_coins") val top3Coins: List<String>? = null
)

data class CoinMarketDto(
    @SerializedName("id") val id: String,
    @SerializedName("symbol") val symbol: String,
    @SerializedName("name") val name: String,
    @SerializedName("image") val image: String? = null,
    @SerializedName("current_price") val currentPrice: Double? = null,
    @SerializedName("market_cap") val marketCap: Double? = null,
    @SerializedName("total_volume") val totalVolume: Double? = null,
    @SerializedName("price_change_percentage_24h") val priceChange24h: Double? = null,
    @SerializedName("price_change_percentage_1h_in_currency") val priceChange1h: Double? = null
)

data class CoinSearchResponseDto(
    @SerializedName("coins") val coins: List<CoinSearchItemDto> = emptyList()
)

data class CoinSearchItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("symbol") val symbol: String,
    @SerializedName("market_cap_rank") val marketCapRank: Int? = null,
    @SerializedName("thumb") val thumb: String? = null
)

data class SimpleTokenPriceOnChainResponse(
    @SerializedName("data") val data: SimpleTokenPriceData? = null
)

data class SimpleTokenPriceData(
    @SerializedName("attributes") val attributes: SimpleTokenPriceAttributes? = null
)

data class SimpleTokenPriceAttributes(
    @SerializedName("token_prices") val tokenPrices: Map<String, String>? = null
)

data class OnChainTrendingPoolsResponse(
    @SerializedName("data") val data: List<OnChainPoolDto> = emptyList(),
    @SerializedName("included") val included: List<OnChainIncludedDto>? = null
)

data class OnChainPoolDto(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String? = null,
    @SerializedName("attributes") val attributes: OnChainPoolAttributes? = null,
    @SerializedName("relationships") val relationships: OnChainPoolRelationships? = null
)

data class OnChainPoolAttributes(
    @SerializedName("name") val name: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("base_token_price_usd") val baseTokenPriceUsd: String? = null,
    @SerializedName("quote_token_price_usd") val quoteTokenPriceUsd: String? = null,
    @SerializedName("reserve_in_usd") val reserveInUsd: String? = null,
    @SerializedName("fdv_usd") val fdvUsd: String? = null,
    @SerializedName("market_cap_usd") val marketCapUsd: String? = null,
    @SerializedName("price_change_percentage") val priceChangePercentage: Map<String, String>? = null,
    @SerializedName("volume_usd") val volumeUsd: Map<String, String>? = null,
    @SerializedName("transactions") val transactions: Map<String, PoolTxCountDto>? = null
)

data class PoolTxCountDto(
    @SerializedName("buys") val buys: Int? = null,
    @SerializedName("sells") val sells: Int? = null,
    @SerializedName("buyers") val buyers: Int? = null,
    @SerializedName("sellers") val sellers: Int? = null
)

data class OnChainPoolRelationships(
    @SerializedName("base_token") val baseToken: RelationshipDataWrapper? = null,
    @SerializedName("quote_token") val quoteToken: RelationshipDataWrapper? = null,
    @SerializedName("dex") val dex: RelationshipDataWrapper? = null,
    @SerializedName("top_pools") val topPools: RelationshipListWrapper? = null
)

data class RelationshipDataWrapper(
    @SerializedName("data") val data: RelationshipRef? = null
)

data class RelationshipListWrapper(
    @SerializedName("data") val data: List<RelationshipRef>? = null
)

data class RelationshipRef(
    @SerializedName("id") val id: String? = null,
    @SerializedName("type") val type: String? = null
)

data class OnChainIncludedDto(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String,
    @SerializedName("attributes") val attributes: JsonElement? = null
)

data class OnChainTokenResponse(
    @SerializedName("data") val data: OnChainTokenDto? = null,
    @SerializedName("included") val included: List<OnChainIncludedDto>? = null
)

data class OnChainTokenDto(
    @SerializedName("id") val id: String,
    @SerializedName("attributes") val attributes: OnChainTokenAttributes? = null,
    @SerializedName("relationships") val relationships: OnChainPoolRelationships? = null
)

data class OnChainTokenAttributes(
    @SerializedName("address") val address: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("symbol") val symbol: String? = null,
    @SerializedName("decimals") val decimals: Int? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("coingecko_coin_id") val coingeckoCoinId: String? = null,
    @SerializedName("price_usd") val priceUsd: String? = null,
    @SerializedName("fdv_usd") val fdvUsd: String? = null,
    @SerializedName("total_reserve_in_usd") val totalReserveInUsd: String? = null,
    @SerializedName("volume_usd") val volumeUsd: Map<String, String>? = null
)

data class OhlcvResponseDto(
    @SerializedName("data") val data: OhlcvDataDto? = null
)

data class OhlcvDataDto(
    @SerializedName("attributes") val attributes: OhlcvAttributesDto? = null
)

data class OhlcvAttributesDto(
    @SerializedName("ohlcv_list") val ohlcvList: List<List<Double>>? = null
)
