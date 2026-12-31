package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AdminEntity
import com.example.data.local.SaleEntity
import com.example.data.prefs.BotConfig
import com.example.ui.DashboardMetrics
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AiViolet
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TeleCyan
import com.example.ui.theme.WarmAmber

@Composable
fun SettingsScreen(
    config: BotConfig,
    metrics: DashboardMetrics,
    admins: List<AdminEntity>,
    sales: List<SaleEntity>,
    isBusy: Boolean,
    onSaveConnection: (String, String, String, String, String) -> Unit,
    onSaveAutomation: (Int, Int, String, Boolean) -> Unit,
    onVerifyBot: () -> Unit,
    onRegisterWebhook: () -> Unit,
    onSyncSupabase: () -> Unit,
    onAddAdmin: (Long, String, String, String) -> Unit,
    onDeleteAdmin: (AdminEntity) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var botToken by remember(config.botToken) { mutableStateOf(config.botToken) }
    var adminIds by remember(config.adminNumericIds) { mutableStateOf(config.adminNumericIds) }
    var webhookUrl by remember(config.webhookUrl) { mutableStateOf(config.webhookUrl) }
    var supabaseUrl by remember(config.supabaseUrl) { mutableStateOf(config.supabaseUrl) }
    var supabaseKey by remember(config.supabaseKey) { mutableStateOf(config.supabaseKey) }

    var rateLimit by remember(config.rateLimitMs) { mutableStateOf(config.rateLimitMs.toString()) }
    var retries by remember(config.maxRetries) { mutableStateOf(config.maxRetries.toString()) }
    var defaultLang by remember(config.defaultLanguage) { mutableStateOf(config.defaultLanguage) }
    var autoAi by remember(config.autoAiReply) { mutableStateOf(config.autoAiReply) }

    var newAdminId by remember { mutableStateOf("") }
    var newAdminName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Bot Connection
        item {
            SettingsCard(
                title = "Bot Settings & Telegram API",
                subtitle = "Real BotFather token verification & Render webhook",
                icon = Icons.Default.Key,
                accent = TeleCyan,
                badge = if (config.botUsername.isNotBlank()) "@${config.botUsername}" else "DISCONNECTED",
            ) {
                OutlinedTextField(
                    value = botToken,
                    onValueChange = { botToken = it },
                    label = { Text("Telegram Bot Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_bot_token"),
                )
                OutlinedTextField(
                    value = adminIds,
                    onValueChange = { adminIds = it },
                    label = { Text("Admin Numeric Telegram IDs") },
                    placeholder = { Text("123456789,987654321") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = webhookUrl,
                    onValueChange = { webhookUrl = it },
                    label = { Text("Render Webhook URL") },
                    placeholder = { Text("https://telemarket-bot.onrender.com/telegram-webhook") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = supabaseUrl,
                    onValueChange = { supabaseUrl = it },
                    label = { Text("Supabase Project URL") },
                    placeholder = { Text("https://xxxx.supabase.co") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = supabaseKey,
                    onValueChange = { supabaseKey = it },
                    label = { Text("Supabase Anon Key (Public Catalog)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSaveConnection(botToken, adminIds, webhookUrl, supabaseUrl, supabaseKey) },
                        modifier = Modifier.weight(1f).testTag("save_connection_button"),
                    ) { Text("Save") }
                    OutlinedButton(
                        onClick = onVerifyBot,
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).testTag("verify_bot_button"),
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Verify Bot")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onRegisterWebhook, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                        Text("Set Webhook")
                    }
                    OutlinedButton(onClick = onSyncSupabase, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync Supabase")
                    }
                }
            }
        }

        // 2. Authorized Admins
        item {
            SettingsCard(
                title = "Numeric ID Admin Auth",
                subtitle = "Restricts /admin and sensitive callbacks",
                icon = Icons.Default.AdminPanelSettings,
                accent = LiveEmerald,
            ) {
                admins.forEach { adm ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(adm.fullName, style = MaterialTheme.typography.titleSmall)
                            Text("ID ${adm.telegramId} • ${adm.role}", style = MaterialTheme.typography.labelSmall, color = TeleCyan)
                        }
                        IconButton(onClick = { onDeleteAdmin(adm) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove admin", tint = SignalCrimson)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newAdminId,
                        onValueChange = { newAdminId = it },
                        label = { Text("Telegram ID") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newAdminName,
                        onValueChange = { newAdminName = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedButton(
                    onClick = {
                        newAdminId.toLongOrNull()?.let { id ->
                            onAddAdmin(id, newAdminName, "", "admin")
                            newAdminId = ""
                            newAdminName = ""
                        }
                    },
                    enabled = newAdminId.toLongOrNull() != null && newAdminName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add Authorized Admin") }
            }
        }

        // 3. Automation Settings
        item {
            SettingsCard(
                title = "Automation Settings",
                subtitle = "Rate limiting, retries & language defaults",
                icon = Icons.Default.Tune,
                accent = WarmAmber,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = rateLimit,
                        onValueChange = { rateLimit = it },
                        label = { Text("Delay (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = retries,
                        onValueChange = { retries = it },
                        label = { Text("Max Retries") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Default Language:", style = MaterialTheme.typography.bodyMedium)
                    FilterChip(selected = defaultLang == "en", onClick = { defaultLang = "en" }, label = { Text("English") })
                    FilterChip(selected = defaultLang == "hi", onClick = { defaultLang = "hi" }, label = { Text("Hindi") })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Auto AI Q&A reply enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoAi, onCheckedChange = { autoAi = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveAutomation(
                                rateLimit.toIntOrNull() ?: 1100,
                                retries.toIntOrNull() ?: 3,
                                defaultLang,
                                autoAi,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Save Automation") }
                    OutlinedButton(onClick = onClearLogs) { Text("Clear Logs") }
                }
            }
        }

        // 4. Analytics & Reports
        item {
            SettingsCard(
                title = "Analytics & Reports",
                subtitle = "Revenue & conversion breakdown",
                icon = Icons.Default.Storage,
                accent = TeleCyan,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Revenue (INR)", style = MaterialTheme.typography.bodyMedium)
                    Text(formatInr(metrics.totalRevenueInr), style = MaterialTheme.typography.titleMedium, color = LiveEmerald)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Consent Rate", style = MaterialTheme.typography.bodyMedium)
                    val rate = if (metrics.totalCustomers > 0) (metrics.optedInCustomers * 100 / metrics.totalCustomers) else 0
                    Text("$rate%", style = MaterialTheme.typography.titleMedium, color = TeleCyan)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Click → Sale Ratio", style = MaterialTheme.typography.bodyMedium)
                    val conv = if (metrics.totalClicks > 0) (metrics.totalSales * 100 / metrics.totalClicks) else 0
                    Text("$conv%", style = MaterialTheme.typography.titleMedium, color = AiViolet)
                }
                Text("Last sync: ${formatTimestamp(config.lastSyncEpochMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (sales.isNotEmpty()) {
                    Text("Recent Sales:", style = MaterialTheme.typography.labelMedium)
                    sales.take(3).forEach { s ->
                        Text(
                            text = "• ${formatInr(s.amountInr)} (${s.paymentRef}) — ${formatTimestamp(s.purchasedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 5. Render & Supabase Deployment Package Reference
        item {
            SettingsCard(
                title = "Render & Supabase Backend",
                subtitle = "Included in /telegram-bot/ project directory",
                icon = Icons.Default.RocketLaunch,
                accent = AiViolet,
                badge = "10 SQL TABLES",
            ) {
                Text(
                    text = "This repository ships with the complete production Node.js + TypeScript + Telegraf + Gemini + Supabase server ready for Render deployment:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = buildString {
                            appendLine("telegram-bot/supabase/schema.sql")
                            appendLine("telegram-bot/render.yaml")
                            appendLine("telegram-bot/src/server.ts")
                            appendLine("telegram-bot/src/services/gemini.ts")
                            appendLine("telegram-bot/src/services/campaignService.ts")
                            appendLine("telegram-bot/src/services/discoveryService.ts")
                        }.trim(),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = TeleCyan,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoBadge("admins")
                    MonoBadge("products")
                    MonoBadge("sources")
                    MonoBadge("leads")
                    MonoBadge("campaigns")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoBadge("subscriptions")
                    MonoBadge("messages")
                    MonoBadge("clicks")
                    MonoBadge("sales")
                    MonoBadge("logs")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    badge: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (badge != null) {
                    StatusPill(badge, accent)
                }
            }
            content()
        }
    }
}
