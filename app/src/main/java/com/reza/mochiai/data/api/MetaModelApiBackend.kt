package com.reza.mochiai.data.api

import com.reza.mochiai.data.db.ChatMessageEntity
import com.reza.mochiai.data.db.ConnectedAgentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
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

    private fun streamChat(
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<String> = flow {
        val apiKey = apiKeyProvider() ?: throw MissingApiKeyException()

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        // Keep the last 20 turns for context.
        for (msg in history.takeLast(20)) {
            val role = if (msg.senderId == "user") "user" else "assistant"
            messages.put(JSONObject().put("role", role).put("content", msg.content))
        }
        messages.put(JSONObject().put("role", "user").put("content", userText))

        val body = JSONObject()
            .put("model", "muse-spark-1.3")
            .put("messages", messages)
            .put("stream", true)
            .put("temperature", 0.7)
            .toString()
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("https://api.meta.ai/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val detail = response.body?.string()?.take(300) ?: ""
                throw Exception("Meta API error ${response.code}: $detail")
            }
            val source = response.body?.source() ?: return@use
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                val content = try {
                    JSONObject(data)
                        .optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("delta")
                        ?.optString("content", "")
                        .orEmpty()
                } catch (e: Exception) {
                    ""
                }
                if (content.isNotEmpty()) emit(content)
            }
        }
    }.flowOn(Dispatchers.IO)
}
