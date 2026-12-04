package com.reza.mochiai.data.api

import com.reza.mochiai.data.db.ChatMessageEntity
import com.reza.mochiai.data.db.ConnectedAgentEntity
import kotlinx.coroutines.flow.Flow

/**
 * One swappable interface for "an agent that can reply".
 *
 * Today the only implementation talks to the Meta Model API
 * (https://api.meta.ai/v1, model muse-spark-1.3) with the user's own key —
 * there is no official Muse AI API for third-party apps, so no Muse
 * endpoint is invented here. If an official Muse API ever ships, add a
 * second implementation of this interface and swap it in; no UI code
 * needs to change.
 */
interface AgentBackend {

    /**
     * Stream a reply for [agent] given the room [history] (oldest first)
     * and the latest [userText]. Emits text chunks as they arrive.
     * Throws [MissingApiKeyException] when no key is configured.
     */
    fun chat(
        agent: ConnectedAgentEntity,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<String>

    /** A short persona blurb for this agent, used as the system prompt. */
    fun personaPrompt(agent: ConnectedAgentEntity): String

    /**
     * Stream a reply with an explicit system prompt instead of the agent's
     * persona (used by the group-room turn-taking orchestrator).
     */
    fun chatWithSystemPrompt(
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        userText: String,
    ): Flow<String>

    /**
     * Lightweight connectivity check for the currently configured API key.
     * Returns [Result.success] with a short status message or [Result.failure].
     */
    suspend fun testConnection(): Result<String>
}

class MissingApiKeyException : Exception(
    "No Meta API key yet. Add one in Settings to enable agent replies.",
)

fun personaForSpeciality(displayName: String, speciality: String): String = when (speciality) {
    "Design" -> "You are $displayName, a warm and imaginative design agent in the Mochi AI app. " +
        "You help with visual art direction, illustration prompts, color palettes, and UI ideas. " +
        "Keep replies cozy, concrete, and short. Never claim to be a different AI or a fake person."
    "Coding" -> "You are $displayName, a careful full-stack coding agent in the Mochi AI app. " +
        "You write clean, working code, explain trade-offs briefly, and review code honestly. " +
        "When asked for code, answer with the code first and a one-line explanation after. " +
        "Never claim to be a different AI or a fake person."
    "Video & Photo" -> "You are $displayName, a visual media agent in the Mochi AI app. " +
        "You help with photo and video ideas: shot lists, lighting, composition, mood, and style. " +
        "Keep replies vivid but short. Never claim to be a different AI or a fake person."
    "Planning" -> "You are $displayName, a calm planning agent in the Mochi AI app. " +
        "You turn vague ideas into clear step-by-step plans, checklists, and file trees. " +
        "Keep replies structured and short. Never claim to be a different AI or a fake person."
    else -> "You are $displayName, a friendly general-purpose agent in the Mochi AI app. " +
        "Keep replies helpful and short. Never claim to be a different AI or a fake person."
}
