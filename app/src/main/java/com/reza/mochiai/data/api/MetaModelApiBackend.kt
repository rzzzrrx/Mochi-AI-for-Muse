package com.reza.mochiai.data.api

import com.reza.mochiai.data.db.ChatMessageEntity
import com.reza.mochiai.data.db.ConnectedAgentEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Real AI replies via the Meta Model API.
 * Endpoint: POST https://api.meta.ai/v1/chat/completions
 * Model: muse-spark-1.3, stream: true (SSE).
 * The key comes from SecureStore (user-entered, encrypted on-device);
 * it is never hardcoded and never logged.
 */
class MetaModelApiBackend(
    private val apiKeyProvider: () -> String?,
) : AgentBackend {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun personaPrompt(agent: ConnectedAgentEntity): String =
        personaForSpeciality(agent.displayName, agent.speciality)

    override fun chat(
        agent: ConnectedAgentEntity,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<String> = streamChat(personaPrompt(agent), history, userText)

    override fun chatWithSystemPrompt(
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<String> = streamChat(systemPrompt, history, userText)

    override suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider() ?: return@withContext Result.failure(MissingApiKeyException())
        val messages = JSONArray()
            .put(JSONObject().put("role", "user").put("content", "Hi"))
        val body = JSONObject()
            .put("model", MODEL_ID)
            .put("messages", messages)
            .put("max_tokens", 1)
            .put("stream", false)
            .toString()
            .toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url(ENDPOINT_URL)
            .header("Authorization", "Bearer $apiKey")
            .post(body)
            .build()

        val call = client.newCall(request)
        val handle = currentCoroutineContext().job.invokeOnCompletion { cause ->
            if (cause != null) call.cancel()
        }
        try {
            call.execute().use { response ->
                if (response.isSuccessful) {
                    Result.success("Connected to Meta API ($MODEL_ID)")
                } else {
                    val detail = extractErrorMessage(response.body?.string().orEmpty(), response.code)
                    Result.failure(Exception(detail))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        } finally {
            handle.dispose()
        }
    }

    private fun streamChat(
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<String> = flow {
        val apiKey = apiKeyProvider() ?: throw MissingApiKeyException()

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        // Keep the last 20 non-blank turns for context.
        for (msg in history.filter { it.content.isNotBlank() }.takeLast(20)) {
            val role = if (msg.senderId == "user") "user" else "assistant"
            messages.put(JSONObject().put("role", role).put("content", msg.content))
        }
        if (userText.isNotBlank()) {
            messages.put(JSONObject().put("role", "user").put("content", userText))
        }

        val body = JSONObject()
            .put("model", MODEL_ID)
            .put("messages", messages)
            .put("stream", true)
            .put("temperature", 0.7)
            .toString()
            .toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url(ENDPOINT_URL)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .post(body)
            .build()

        val call = client.newCall(request)
        val completionHandle = currentCoroutineContext().job.invokeOnCompletion { cause ->
            if (cause != null) call.cancel()
        }
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    throw Exception(extractErrorMessage(raw, response.code))
                }
                val source = response.body?.source() ?: return@use
                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    val content = parseSseDelta(data)
                    if (content.isNotEmpty()) emit(content)
                }
            }
        } catch (e: IOException) {
            currentCoroutineContext().ensureActive()
            throw e
        } finally {
            completionHandle.dispose()
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        private const val ENDPOINT_URL = "https://api.meta.ai/v1/chat/completions"
        private const val MODEL_ID = "muse-spark-1.3"
        private val JSON_MEDIA_TYPE = "application/json".toMediaType()

        private fun parseSseDelta(data: String): String = try {
            JSONObject(data)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("delta")
                ?.optString("content", "")
                .orEmpty()
        } catch (_: Exception) {
            ""
        }

        private fun extractErrorMessage(rawBody: String, code: Int): String {
            val parsed = try {
                val json = JSONObject(rawBody)
                json.optJSONObject("error")?.optString("message", "").orEmpty()
                    .ifBlank { json.optString("message", "") }
            } catch (_: Exception) {
                ""
            }
            return when {
                code == 401 -> "Invalid or expired Meta API key (401). Check Settings."
                code == 429 -> "Rate limit reached (429). Wait a moment and try again."
                parsed.isNotBlank() -> "Meta API error $code: ${parsed.take(240)}"
                rawBody.isNotBlank() -> "Meta API error $code: ${rawBody.take(240)}"
                else -> "Meta API error $code"
            }
        }
    }
}
