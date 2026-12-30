package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AdminSettingsEntity
import com.example.data.ChatMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAssistantEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiStreamResult(
    val text: String,
    val modelUsed: String
)

class GeminiAssistantEngine {

    private fun buildSystemInstruction(settings: AdminSettingsEntity): Content {
        val instruction = buildString {
            appendLine("You are ${settings.assistantName}, a private personal AI assistant.")
            appendLine("Your sole Admin and owner is ${settings.ownerName}.")
            appendLine("Preferred response language: ${settings.language}. Keep replies clear, helpful, and concise so they also sound natural when spoken aloud.")
            if (settings.customSystemPrompt.isNotBlank()) {
                appendLine(settings.customSystemPrompt.trim())
            }
            appendLine("Do not use heavy markdown tables or long code walls unless explicitly asked.")
        }
        return content { text(instruction) }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        settings: AdminSettingsEntity
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(settings)
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun streamReply(
        prompt: String,
        bitmap: Bitmap?,
        history: List<ChatMessageEntity>,
        settings: AdminSettingsEntity,
        onPartialText: (accumulated: String, modelUsed: String) -> Unit
    ): AiStreamResult {
        val primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, settings)
        val fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, settings)

        val chatHistory = history
            .filter { !it.isError && it.content.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.content) }
            }

        suspend fun execute(model: GenerativeModel, modelName: String): AiStreamResult {
            val accumulated = StringBuilder()
            val stream = if (bitmap != null) {
                val multiContent = content("user") {
                    image(bitmap)
                    text(prompt.ifBlank { "Analyze this image clearly and summarize what matters." })
                }
                model.generateContentStream(multiContent)
            } else {
                val chat = model.startChat(history = chatHistory)
                chat.sendMessageStream(prompt)
            }
            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString(), modelName)
                }
            }
            return AiStreamResult(accumulated.toString().trim(), modelName)
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { execute(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $PRIMARY_MODEL hit transient error; falling back to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { execute(fallback, FALLBACK_MODEL) }
    }
}
