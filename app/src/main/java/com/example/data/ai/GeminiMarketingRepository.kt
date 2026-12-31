package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiMarketingRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

data class RelevanceResult(
    val relevant: Boolean,
    val score: Double,
    val interests: List<String>,
    val suggestion: String,
)

class GeminiMarketingRepository {

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val relevanceSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "relevant" to Schema.boolean(description = "Whether the topic matches the product keywords"),
                "score" to Schema.double(description = "Relevance score from 0 to 100"),
                "interests" to Schema.array(
                    items = Schema.string(),
                    description = "Detected topic interests (never usernames or PII)"
                ),
                "suggestion" to Schema.string(
                    description = "Ethical promotional angle or bot deep-link invitation copy"
                ),
            )
        )
    }

    private fun createJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = relevanceSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryJsonModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackJsonModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamText(
        prompt: String,
        onDelta: (String) -> Unit,
    ): String = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                onDelta(sb.toString())
            }
        }
        sb.toString()
    }

    suspend fun classifyPublicDiscussion(
        snippet: String,
        keywords: List<String>,
    ): RelevanceResult {
        val prompt = buildString {
            appendLine("Analyze this authorized public Telegram discussion topic for digital product marketing relevance.")
            appendLine("Rules: Never extract usernames or personal info. Never suggest unsolicited private DMs. Suggest only ethical public bot deep-link invitations.")
            appendLine("Target keywords: ${keywords.joinToString(", ").ifBlank { "digital products, templates, courses, ebooks" }}")
            appendLine("Discussion snippet:")
            appendLine(snippet)
        }
        val jsonText = runWithFallback(primaryJsonModel, fallbackJsonModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val obj = JSONObject(jsonText)
        val arr = obj.optJSONArray("interests")
        val interests = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    add(arr.optString(i))
                }
            }
        }
        return RelevanceResult(
            relevant = obj.optBoolean("relevant", false),
            score = obj.optDouble("score", 0.0).coerceIn(0.0, 100.0),
            interests = interests,
            suggestion = obj.optString("suggestion", ""),
        )
    }
}
