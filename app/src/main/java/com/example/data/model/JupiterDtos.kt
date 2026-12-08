package com.example.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class JupiterQuoteResponse(
    @SerializedName("inputMint") val inputMint: String,
    @SerializedName("inAmount") val inAmount: String,
    @SerializedName("outputMint") val outputMint: String,
    @SerializedName("outAmount") val outAmount: String,
    @SerializedName("otherAmountThreshold") val otherAmountThreshold: String? = null,
    @SerializedName("swapMode") val swapMode: String? = null,
    @SerializedName("slippageBps") val slippageBps: Int = 100,
    @SerializedName("priceImpactPct") val priceImpactPct: String? = null,
    @SerializedName("routePlan") val routePlan: List<JupiterRoutePlanStep>? = null,
    @SerializedName("rawQuoteJson") var rawQuoteElement: JsonElement? = null
)

data class JupiterRoutePlanStep(
    @SerializedName("swapInfo") val swapInfo: JupiterSwapInfo? = null,
    @SerializedName("percent") val percent: Int? = null
)

data class JupiterSwapInfo(
    @SerializedName("ammKey") val ammKey: String? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("inputMint") val inputMint: String? = null,
    @SerializedName("outputMint") val outputMint: String? = null,
    @SerializedName("inAmount") val inAmount: String? = null,
    @SerializedName("outAmount") val outAmount: String? = null
)

data class JupiterSwapRequest(
    @SerializedName("quoteResponse") val quoteResponse: JsonElement,
    @SerializedName("userPublicKey") val userPublicKey: String,
    @SerializedName("wrapAndUnwrapSol") val wrapAndUnwrapSol: Boolean = true,
    @SerializedName("dynamicComputeUnitLimit") val dynamicComputeUnitLimit: Boolean = true,
    @SerializedName("prioritizationFeeLamports") val prioritizationFeeLamports: String = "auto"
)

data class JupiterSwapResponse(
    @SerializedName("swapTransaction") val swapTransaction: String,
    @SerializedName("lastValidBlockHeight") val lastValidBlockHeight: Long? = null
)
