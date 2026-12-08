package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.domain.model.McpToolInfo
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "CoinGeckoMcpClient"

/**
 * Streamable HTTP JSON-RPC 2.0 client for the remote CoinGecko MCP Server
 * (https://mcp.api.coingecko.com/mcp or https://mcp.pro-api.coingecko.com/mcp).
 */
class CoinGeckoMcpClient(
    private val okHttpClient: OkHttpClient,
    private val gson: Gson = Gson()
) {
    private val requestId = AtomicInteger(1)
    private var sessionId: String? = null
    private var initialized = false

    private fun isConfiguredKey(key: String): Boolean =
        key.isNotBlank() && !key.startsWith("PLACEHOLDER") && !key.startsWith("YOUR_") && !key.startsWith("MY_")

    private val mcpUrl: String
        get() = if (isConfiguredKey(BuildConfig.COINGECKO_PRO_API_KEY)) {
            "https://mcp.pro-api.coingecko.com/mcp"
        } else {
            "https://mcp.api.coingecko.com/mcp"
        }

    suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.IO) {
        if (initialized) return@withContext true
        try {
            val params = JsonObject().apply {
                addProperty("protocolVersion", "2024-11-05")
                add("capabilities", JsonObject())
                add("clientInfo", JsonObject().apply {
                    addProperty("name", "CoinGeckoVoiceTraderAndroid")
                    addProperty("version", "1.0.0")
                })
            }
            val result = sendRpc("initialize", params)
            if (result != null) {
                // Send initialized notification
                sendNotification("notifications/initialized")
                initialized = true
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "MCP initialize failed: ${e.message}")
            false
        }
    }

    suspend fun listTools(): List<McpToolInfo> = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext emptyList()
        try {
            val response = sendRpc("tools/list", JsonObject()) ?: return@withContext emptyList()
            val toolsArray = response.getAsJsonObject("result")?.getAsJsonArray("tools")
                ?: return@withContext emptyList()
            toolsArray.mapNotNull { elem ->
                val obj = elem.asJsonObject
                val name = obj.get("name")?.asString ?: return@mapNotNull null
                val desc = obj.get("description")?.asString ?: ""
                McpToolInfo(name = name, description = desc)
            }
        } catch (e: Exception) {
            Log.w(TAG, "MCP listTools failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun callTool(toolName: String, arguments: JsonObject): String? = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext null
        try {
            val params = JsonObject().apply {
                addProperty("name", toolName)
                add("arguments", arguments)
            }
            val response = sendRpc("tools/call", params) ?: return@withContext null
            val contentArray = response.getAsJsonObject("result")?.getAsJsonArray("content")
            if (contentArray != null && contentArray.size() > 0) {
                contentArray.joinToString("\n") { item ->
                    item.asJsonObject.get("text")?.asString ?: item.toString()
                }
            } else {
                response.get("result")?.toString()
            }
        } catch (e: Exception) {
            Log.w(TAG, "MCP callTool($toolName) failed: ${e.message}")
            null
        }
    }

    /**
     * Convenience helper to query CoinGecko MCP tools (`search_docs` or `execute`)
     * or direct tool calls when supported by the remote CoinGecko MCP server.
     */
    suspend fun queryMarketViaMcp(naturalQuery: String): String? {
        val tools = listTools()
        if (tools.isEmpty()) return null
        val toolNames = tools.map { it.name }.toSet()
        return when {
            "search_docs" in toolNames -> {
                val args = JsonObject().apply { addProperty("query", naturalQuery) }
                callTool("search_docs", args)
            }
            "get_simple_price" in toolNames -> {
                val args = JsonObject().apply {
                    addProperty("ids", "solana")
                    addProperty("vs_currencies", "usd")
                }
                callTool("get_simple_price", args)
            }
            else -> {
                val firstTool = tools.first().name
                callTool(firstTool, JsonObject())
            }
        }
    }

    private fun sendRpc(method: String, params: JsonObject): JsonObject? {
        val payload = JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            addProperty("id", requestId.getAndIncrement())
            addProperty("method", method)
            add("params", params)
        }
        val builder = Request.Builder()
            .url(mcpUrl)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .post(gson.toJson(payload).toRequestBody("application/json".toMediaType()))

        sessionId?.let { builder.header("Mcp-Session-Id", it) }
        if (isConfiguredKey(BuildConfig.COINGECKO_PRO_API_KEY)) {
            builder.header("x-cg-pro-api-key", BuildConfig.COINGECKO_PRO_API_KEY)
        } else if (isConfiguredKey(BuildConfig.COINGECKO_DEMO_API_KEY)) {
            builder.header("x-cg-demo-api-key", BuildConfig.COINGECKO_DEMO_API_KEY)
        }

        okHttpClient.newCall(builder.build()).execute().use { response ->
            response.header("Mcp-Session-Id")?.let { sessionId = it }
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful || body.isBlank()) {
                Log.w(TAG, "MCP HTTP ${response.code} for $method")
                return null
            }
            // Handle either direct JSON or SSE `data: {...}` payload
            val jsonLine = if (body.trimStart().startsWith("event:") || body.contains("\ndata:")) {
                body.lines()
                    .lastOrNull { it.startsWith("data:") }
                    ?.removePrefix("data:")
                    ?.trim()
                    ?: return null
            } else {
                body.trim()
            }
            return gson.fromJson(jsonLine, JsonObject::class.java)
        }
    }

    private fun sendNotification(method: String) {
        val payload = JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            addProperty("method", method)
        }
        val builder = Request.Builder()
            .url(mcpUrl)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .post(gson.toJson(payload).toRequestBody("application/json".toMediaType()))
        sessionId?.let { builder.header("Mcp-Session-Id", it) }
        runCatching {
            okHttpClient.newCall(builder.build()).execute().close()
        }
    }
}
