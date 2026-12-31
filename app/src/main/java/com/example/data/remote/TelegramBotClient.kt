package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class TelegramBotInfo(
    val id: Long,
    val firstName: String,
    val username: String,
    val canJoinGroups: Boolean,
)

data class TelegramInlineButton(
    val text: String,
    val url: String? = null,
    val callbackData: String? = null,
)

data class TelegramLeadUpdate(
    val updateId: Long,
    val telegramUserId: Long,
    val firstName: String,
    val lastName: String,
    val username: String,
    val languageCode: String,
    val text: String,
)

class TelegramBotClient(
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun baseUrl(token: String) = "https://api.telegram.org/bot${token.trim()}"

    suspend fun getMe(token: String): Result<TelegramBotInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${baseUrl(token)}/getMe").get().build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("description", "Telegram HTTP ${resp.code}"))
                }
                val result = json.getJSONObject("result")
                TelegramBotInfo(
                    id = result.getLong("id"),
                    firstName = result.optString("first_name", "Bot"),
                    username = result.optString("username", ""),
                    canJoinGroups = result.optBoolean("can_join_groups", false),
                )
            }
        }
    }

    suspend fun sendMessage(
        token: String,
        chatId: Long,
        text: String,
        buttons: List<List<TelegramInlineButton>> = emptyList(),
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("chat_id", chatId)
                put("text", text)
                if (buttons.isNotEmpty()) {
                    val rows = JSONArray()
                    buttons.forEach { row ->
                        val rowArr = JSONArray()
                        row.forEach { btn ->
                            rowArr.put(JSONObject().apply {
                                put("text", btn.text)
                                if (!btn.url.isNullOrBlank()) put("url", btn.url)
                                else put("callback_data", btn.callbackData ?: "noop")
                            })
                        }
                        rows.put(rowArr)
                    }
                    put("reply_markup", JSONObject().put("inline_keyboard", rows))
                }
            }
            val req = Request.Builder()
                .url("${baseUrl(token)}/sendMessage")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("description", "Telegram send failed (${resp.code})"))
                }
                json.getJSONObject("result").getLong("message_id")
            }
        }
    }

    suspend fun setWebhook(token: String, webhookUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().put("url", webhookUrl.trim())
            val req = Request.Builder()
                .url("${baseUrl(token)}/setWebhook")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("description", "Webhook error (${resp.code})"))
                }
                json.optString("description", "Webhook configured")
            }
        }
    }

    suspend fun getUpdates(token: String, offset: Long): Result<List<TelegramLeadUpdate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${baseUrl(token)}/getUpdates?timeout=0&limit=50&offset=$offset"
                val req = Request.Builder().url(url).get().build()
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = JSONObject(raw)
                    if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                        throw IllegalStateException(json.optString("description", "getUpdates error (${resp.code})"))
                    }
                    val arr = json.optJSONArray("result") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val updateId = item.getLong("update_id")
                            val msg = item.optJSONObject("message") ?: item.optJSONObject("callback_query")?.optJSONObject("message")
                            val from = item.optJSONObject("message")?.optJSONObject("from")
                                ?: item.optJSONObject("callback_query")?.optJSONObject("from")
                            if (from != null && !from.optBoolean("is_bot", false)) {
                                add(
                                    TelegramLeadUpdate(
                                        updateId = updateId,
                                        telegramUserId = from.getLong("id"),
                                        firstName = from.optString("first_name", "Customer"),
                                        lastName = from.optString("last_name", ""),
                                        username = from.optString("username", ""),
                                        languageCode = from.optString("language_code", "en"),
                                        text = msg?.optString("text", "")
                                            ?: item.optJSONObject("callback_query")?.optString("data", "").orEmpty(),
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
}
