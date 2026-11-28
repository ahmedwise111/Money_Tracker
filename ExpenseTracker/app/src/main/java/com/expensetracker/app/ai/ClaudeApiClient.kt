package com.expensetracker.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ClaudeApiClient {
    private val client = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
    private const val MODEL = "claude-sonnet-5-5"

    suspend fun sendMessage(apiKey: String, system: String, user: String): String = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().put("model", MODEL).put("max_tokens", 1024).put("system", system)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
            val req = Request.Builder().url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey).addHeader("anthropic-version", "2023-06-01")
                .post(body.toString().toRequestBody("application/json".toMediaType())).build()
            client.newCall(req).execute().use { r ->
                val text = r.body?.string() ?: ""
                if (!r.isSuccessful) return@withContext "AI error (${r.code}): $text"
                val arr = JSONObject(text).optJSONArray("content") ?: return@withContext "No response."
                (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.optString("type") == "text" }
                    .joinToString("") { it.optString("text") }.ifBlank { "No response." }
            }
        } catch (e: Exception) { "Could not reach the AI: ${e.message}" }
    }
}
