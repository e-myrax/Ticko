package com.example.data.remote

import com.example.data.model.JupiterSwapRequest
import com.example.data.model.JupiterSwapResponse
import com.google.gson.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface JupiterApiService {

    @GET("quote")
    suspend fun getQuoteRaw(
        @Query("inputMint") inputMint: String,
        @Query("outputMint") outputMint: String,
        @Query("amount") amount: Long,
        @Query("slippageBps") slippageBps: Int
    ): JsonElement

    @POST("swap")
    suspend fun buildSwapTransaction(
        @Body request: JupiterSwapRequest
    ): JupiterSwapResponse
}
