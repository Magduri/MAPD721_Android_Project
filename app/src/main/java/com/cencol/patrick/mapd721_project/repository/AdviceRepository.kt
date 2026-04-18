/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project.repository

import android.util.Log
import com.cencol.patrick.mapd721_project.ApiKeys
import com.cencol.patrick.mapd721_project.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AdviceRepository"
private const val GROQ_MODEL = "llama-3.1-8b-instant"
private const val GROQ_URL   = "https://api.groq.com/openai/v1/chat/completions"

/**
 * Single source of truth for all AI API calls.
 * Uses Groq (free tier) with the OpenAI-compatible API format.
 * The ViewModel and UI never touch OkHttp or JSON — only this class does.
 */
class AdviceRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val systemPersona = """You are the "Terrible Advice Generator" — a hilariously bad life coach.
You ALWAYS give advice that is intentionally wrong, absurd, and obviously something no sane person should follow.
Rules:
- Keep responses under 150 characters
- Be funny and creative — never repeat previous advice in this conversation
- Plain text only, no markdown or bullet points
- Never break character
- Respond with ONLY the advice, nothing else"""

    // ─────────────────────────────────────────────────────────────────────────
    // Public API
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Streams a piece of terrible advice from Groq.
     * Calls [onChunk] on every SSE text fragment for the live typing effect.
     * Conversation [history] is included so the AI avoids repeating itself.
     */
    suspend fun streamAdvice(
        situation: String,
        history: List<ChatMessage>,
        onChunk: suspend (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val messages = buildMessages(situation, history)

            val body = JSONObject().apply {
                put("model", GROQ_MODEL)
                put("max_tokens", 150)
                put("temperature", 0.95)
                put("messages", messages)
                put("stream", true)
            }

            val request = Request.Builder()
                .url(GROQ_URL)
                .addHeader("Authorization", "Bearer ${ApiKeys.GROQ_API_KEY}")
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                val errorBody = response.body?.string()
                Log.e(TAG, "streamAdvice HTTP ${response.code}: $errorBody")
                return@withContext Result.failure(Exception("Groq ${response.code}"))
            }

            val fullText = StringBuilder()
            response.body?.source()?.use { source ->
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data: ")) continue
                    val payload = line.removePrefix("data: ").trim()
                    if (payload == "[DONE]") break

                    val chunk = extractOpenAIStreamText(payload) ?: continue
                    fullText.append(chunk)
                    withContext(Dispatchers.Main) { onChunk(chunk) }
                }
            }

            val result = fullText.toString().trim()
            if (result.isEmpty()) Result.failure(Exception("Empty response"))
            else Result.success(result)

        } catch (e: Exception) {
            Log.e(TAG, "streamAdvice failed", e)
            Result.failure(e)
        }
    }

    /**
     * Fetches an AI-generated origin story for a given piece of advice.
     * Standard (non-streaming) call — the origin is revealed all at once.
     */
    suspend fun fetchOriginStory(advice: String, situation: String = ""): Result<String> = withContext(Dispatchers.IO) {
        try {
            val contextLine = if (situation.isNotBlank())
                "The person asking was trying to: \"$situation\". " else ""

            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", """Write a short, absurd, fictional origin story for this piece of terrible advice: "$advice"
${contextLine}Make it hilariously specific and unique every time — invent a ridiculous character, bizarre location, or absurd historical event that explains where this advice came from.
Under 180 characters. Plain text only. Respond with ONLY the origin story, nothing else.""")
                })
            }

            val body = JSONObject().apply {
                put("model", GROQ_MODEL)
                put("max_tokens", 150)
                put("temperature", 1.0)
                put("messages", messages)
            }

            val request = Request.Builder()
                .url(GROQ_URL)
                .addHeader("Authorization", "Bearer ${ApiKeys.GROQ_API_KEY}")
                .addHeader("Content-Type", "application/json")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()
                    ?: return@withContext Result.failure(Exception("No body"))

                if (!response.isSuccessful) {
                    Log.e(TAG, "fetchOriginStory HTTP ${response.code}: $responseBody")
                    return@withContext Result.failure(Exception("Groq ${response.code}"))
                }

                val origin = JSONObject(responseBody)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()

                if (origin.isEmpty()) Result.failure(Exception("Empty origin"))
                else Result.success(origin)
            }

        } catch (e: Exception) {
            Log.e(TAG, "fetchOriginStory failed", e)
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Builds the OpenAI-format messages array.
     * System persona is always first, then full history for memory,
     * then the new user message.
     */
    private fun buildMessages(situation: String, history: List<ChatMessage>): JSONArray {
        val userMessage = if (situation.isNotBlank())
            "Give me hilariously terrible advice for this situation: \"$situation\"."
        else
            "Give me one fresh, creative piece of terrible advice."

        return JSONArray().apply {
            // System message always first
            put(JSONObject().apply {
                put("role", "system")
                put("content", systemPersona)
            })
            // Full conversation history for memory
            history.forEach { msg ->
                put(JSONObject().apply {
                    put("role", msg.role.replace("model", "assistant"))
                    put("content", msg.content)
                })
            }
            // New user message
            put(JSONObject().apply {
                put("role", "user")
                put("content", userMessage)
            })
        }
    }

    /**
     * Extracts text from an OpenAI-compatible SSE streaming chunk.
     * Groq uses the same format as OpenAI.
     */
    private fun extractOpenAIStreamText(payload: String): String? = try {
        JSONObject(payload)
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("delta")
            .optString("content")
            .takeIf { it.isNotEmpty() }
    } catch (_: Exception) { null }
}