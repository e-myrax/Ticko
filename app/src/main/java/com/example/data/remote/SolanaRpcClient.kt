package com.example.data.remote

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val TAG = "SolanaRpcClient"
private const val SOLANA_MAINNET_RPC = "https://api.mainnet-beta.solana.com"

// Official Solana Seeker Genesis Token Collection / Program identifiers
private const val SEEKER_GENESIS_AUTHORITY = "GT2zuHVaZQYZSyQMgJPLzvkmyztfyXg2NJunqFp4p3A4"

class SolanaRpcClient(
    private val okHttpClient: OkHttpClient,
    private val gson: Gson = Gson()
) {
    suspend fun getSolBalance(publicKeyBase58: String): Double = withContext(Dispatchers.IO) {
        try {
            val params = JsonArray().apply { add(publicKeyBase58) }
            val result = rpcCall("getBalance", params) ?: return@withContext 0.0
            val lamports = result.getAsJsonObject("result")?.get("value")?.asLong ?: 0L
            lamports / 1_000_000_000.0
        } catch (e: Exception) {
            Log.w(TAG, "getBalance failed: ${e.message}")
            0.0
        }
    }

    /**
     * Checks connected wallet token accounts to detect the Solana Seeker Genesis Token
     * (Token-2022 or SPL non-transferable NFT/SGT associated with Seeker Genesis mints).
     */
    suspend fun checkGenesisTokenPresence(publicKeyBase58: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val filter = JsonObject().apply {
                addProperty("programId", "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb")
            }
            val config = JsonObject().apply {
                addProperty("encoding", "jsonParsed")
            }
            val params = JsonArray().apply {
                add(publicKeyBase58)
                add(filter)
                add(config)
            }
            val result = rpcCall("getTokenAccountsByOwner", params) ?: return@withContext false
            val accounts = result.getAsJsonObject("result")?.getAsJsonArray("value")
                ?: return@withContext false

            for (entry in accounts) {
                val info = entry.asJsonObject
                    .getAsJsonObject("account")
                    ?.getAsJsonObject("data")
                    ?.getAsJsonObject("parsed")
                    ?.getAsJsonObject("info") ?: continue
                val amount = info.getAsJsonObject("tokenAmount")?.get("uiAmount")?.asDouble ?: 0.0
                val mint = info.get("mint")?.asString.orEmpty()
                if (amount >= 1.0 && (mint == SEEKER_GENESIS_AUTHORITY || mint.startsWith("GT2"))) {
                    return@withContext true
                }
            }
            false
        } catch (e: Exception) {
            Log.w(TAG, "checkGenesisTokenPresence failed: ${e.message}")
            false
        }
    }

    /**
     * Queries all standard SPL Token accounts for the connected wallet to compute real holdings.
     */
    suspend fun getSplTokenBalances(publicKeyBase58: String): Map<String, Double> = withContext(Dispatchers.IO) {
        try {
            val filter = JsonObject().apply {
                addProperty("programId", "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA")
            }
            val config = JsonObject().apply {
                addProperty("encoding", "jsonParsed")
            }
            val params = JsonArray().apply {
                add(publicKeyBase58)
                add(filter)
                add(config)
            }
            val result = rpcCall("getTokenAccountsByOwner", params) ?: return@withContext emptyMap()
            val accounts = result.getAsJsonObject("result")?.getAsJsonArray("value")
                ?: return@withContext emptyMap()

            val balances = mutableMapOf<String, Double>()
            for (entry in accounts) {
                val info = entry.asJsonObject
                    .getAsJsonObject("account")
                    ?.getAsJsonObject("data")
                    ?.getAsJsonObject("parsed")
                    ?.getAsJsonObject("info") ?: continue
                val mint = info.get("mint")?.asString ?: continue
                val uiAmount = info.getAsJsonObject("tokenAmount")?.get("uiAmount")?.asDouble ?: 0.0
                if (uiAmount > 0.0) {
                    balances[mint] = (balances[mint] ?: 0.0) + uiAmount
                }
            }
            balances
        } catch (e: Exception) {
            Log.w(TAG, "getSplTokenBalances failed: ${e.message}")
            emptyMap()
        }
    }

    suspend fun getSignatureConfirmationStatus(signatureBase58: String): String = withContext(Dispatchers.IO) {
        try {
            val signatures = JsonArray().apply { add(signatureBase58) }
            val config = JsonObject().apply { addProperty("searchTransactionHistory", true) }
            val params = JsonArray().apply {
                add(signatures)
                add(config)
            }
            val result = rpcCall("getSignatureStatuses", params) ?: return@withContext "unknown"
            val value = result.getAsJsonObject("result")?.getAsJsonArray("value")
            if (value == null || value.size() == 0 || value[0].isJsonNull) {
                return@withContext "pending"
            }
            val statusObj = value[0].asJsonObject
            if (statusObj.has("err") && !statusObj.get("err").isJsonNull) {
                "failed"
            } else {
                statusObj.get("confirmationStatus")?.asString ?: "confirmed"
            }
        } catch (e: Exception) {
            Log.w(TAG, "getSignatureStatuses failed: ${e.message}")
            "pending"
        }
    }

    suspend fun getLatestBlockhash(): String? = withContext(Dispatchers.IO) {
        try {
            val config = JsonObject().apply { addProperty("commitment", "finalized") }
            val params = JsonArray().apply { add(config) }
            val result = rpcCall("getLatestBlockhash", params) ?: return@withContext null
            result.getAsJsonObject("result")
                ?.getAsJsonObject("value")
                ?.get("blockhash")
                ?.asString
        } catch (e: Exception) {
            Log.w(TAG, "getLatestBlockhash failed: ${e.message}")
            null
        }
    }

    private fun rpcCall(method: String, params: JsonArray): JsonObject? {
        val bodyObj = JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            addProperty("id", 1)
            addProperty("method", method)
            add("params", params)
        }
        val request = Request.Builder()
            .url(SOLANA_MAINNET_RPC)
            .header("Content-Type", "application/json")
            .post(gson.toJson(bodyObj).toRequestBody("application/json".toMediaType()))
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful || raw.isBlank()) return null
            return gson.fromJson(raw, JsonObject::class.java)
        }
    }
}
