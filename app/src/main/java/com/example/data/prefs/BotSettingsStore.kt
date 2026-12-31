package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.botPrefsDataStore by preferencesDataStore(name = "telemarket_settings")

data class BotConfig(
    val botToken: String = "",
    val botUsername: String = "",
    val adminNumericIds: String = "",
    val webhookUrl: String = "",
    val supabaseUrl: String = "",
    val supabaseKey: String = "",
    val rateLimitMs: Int = 1100,
    val maxRetries: Int = 3,
    val defaultLanguage: String = "en",
    val autoAiReply: Boolean = true,
    val botVerifiedName: String = "",
    val lastSyncEpochMs: Long = 0L,
    val lastUpdateOffset: Long = 0L,
) {
    val hasBotToken: Boolean get() = botToken.trim().contains(":")
    val hasSupabase: Boolean get() = supabaseUrl.trim().startsWith("https://") && supabaseKey.trim().length > 15
    val adminIdList: List<Long>
        get() = adminNumericIds.split(",").mapNotNull { it.trim().toLongOrNull() }.filter { it > 0L }
}

class BotSettingsStore(private val context: Context) {
    private object Keys {
        val BOT_TOKEN = stringPreferencesKey("bot_token")
        val BOT_USERNAME = stringPreferencesKey("bot_username")
        val ADMIN_IDS = stringPreferencesKey("admin_ids")
        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_KEY = stringPreferencesKey("supabase_key")
        val RATE_LIMIT_MS = intPreferencesKey("rate_limit_ms")
        val MAX_RETRIES = intPreferencesKey("max_retries")
        val DEFAULT_LANG = stringPreferencesKey("default_lang")
        val AUTO_AI_REPLY = booleanPreferencesKey("auto_ai_reply")
        val BOT_VERIFIED_NAME = stringPreferencesKey("bot_verified_name")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val LAST_OFFSET = longPreferencesKey("last_offset")
    }

    val configFlow: Flow<BotConfig> = context.botPrefsDataStore.data.map { prefs ->
        BotConfig(
            botToken = prefs[Keys.BOT_TOKEN].orEmpty(),
            botUsername = prefs[Keys.BOT_USERNAME].orEmpty(),
            adminNumericIds = prefs[Keys.ADMIN_IDS].orEmpty(),
            webhookUrl = prefs[Keys.WEBHOOK_URL].orEmpty(),
            supabaseUrl = prefs[Keys.SUPABASE_URL].orEmpty(),
            supabaseKey = prefs[Keys.SUPABASE_KEY].orEmpty(),
            rateLimitMs = prefs[Keys.RATE_LIMIT_MS] ?: 1100,
            maxRetries = prefs[Keys.MAX_RETRIES] ?: 3,
            defaultLanguage = prefs[Keys.DEFAULT_LANG] ?: "en",
            autoAiReply = prefs[Keys.AUTO_AI_REPLY] ?: true,
            botVerifiedName = prefs[Keys.BOT_VERIFIED_NAME].orEmpty(),
            lastSyncEpochMs = prefs[Keys.LAST_SYNC] ?: 0L,
            lastUpdateOffset = prefs[Keys.LAST_OFFSET] ?: 0L,
        )
    }

    suspend fun saveBotConnection(
        token: String,
        adminIds: String,
        webhookUrl: String,
        supabaseUrl: String,
        supabaseKey: String,
    ) {
        context.botPrefsDataStore.edit { prefs ->
            prefs[Keys.BOT_TOKEN] = token.trim()
            prefs[Keys.ADMIN_IDS] = adminIds.trim()
            prefs[Keys.WEBHOOK_URL] = webhookUrl.trim()
            prefs[Keys.SUPABASE_URL] = supabaseUrl.trim().trimEnd('/')
            prefs[Keys.SUPABASE_KEY] = supabaseKey.trim()
        }
    }

    suspend fun saveVerifiedBot(username: String, firstName: String) {
        context.botPrefsDataStore.edit { prefs ->
            prefs[Keys.BOT_USERNAME] = username
            prefs[Keys.BOT_VERIFIED_NAME] = firstName
        }
    }

    suspend fun saveAutomationSettings(
        rateLimitMs: Int,
        maxRetries: Int,
        defaultLanguage: String,
        autoAiReply: Boolean,
    ) {
        context.botPrefsDataStore.edit { prefs ->
            prefs[Keys.RATE_LIMIT_MS] = rateLimitMs.coerceIn(250, 10_000)
            prefs[Keys.MAX_RETRIES] = maxRetries.coerceIn(1, 5)
            prefs[Keys.DEFAULT_LANG] = if (defaultLanguage == "hi") "hi" else "en"
            prefs[Keys.AUTO_AI_REPLY] = autoAiReply
        }
    }

    suspend fun updateSyncTimestamp(epochMs: Long) {
        context.botPrefsDataStore.edit { it[Keys.LAST_SYNC] = epochMs }
    }

    suspend fun updateLastOffset(offset: Long) {
        context.botPrefsDataStore.edit { it[Keys.LAST_OFFSET] = offset }
    }
}
