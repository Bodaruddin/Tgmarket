package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AutomationLogEntity
import com.example.data.prefs.BotConfig
import com.example.ui.DashboardMetrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AiViolet
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TeleCyan
import com.example.ui.theme.WarmAmber

private data class AdminModuleTile(
    val number: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val targetRoute: String,
    val growthTab: Int = 0,
)

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    config: BotConfig,
    logs: List<AutomationLogEntity>,
    onNavigate: (String, Int) -> Unit,
    onOpenBotPreview: () -> Unit,
    onPollLeads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modules = listOf(
        AdminModuleTile("1", "Dashboard", "Live overview", Icons.Default.Analytics, TeleCyan, "dashboard"),
        AdminModuleTile("2", "Products", "INR catalog", Icons.Default.Inventory2, LiveEmerald, "catalog"),
        AdminModuleTile("3", "Customers", "Consent CRM", Icons.Default.Group, TeleCyan, "growth", 2),
        AdminModuleTile("4", "AI Assistant", "Gemini EN/HI", Icons.Default.AutoAwesome, AiViolet, "ai"),
        AdminModuleTile("5", "Discovery", "Auth channels", Icons.Default.Public, WarmAmber, "growth", 1),
        AdminModuleTile("6", "Campaigns", "Auto engine", Icons.Default.Campaign, LiveEmerald, "growth", 0),
        AdminModuleTile("7", "Automation", "Limits & retry", Icons.Default.Tune, WarmAmber, "settings"),
        AdminModuleTile("8", "Analytics", "Clicks & sales", Icons.Default.ShoppingBag, TeleCyan, "settings"),
        AdminModuleTile("9", "Bot Settings", "Token & SQL", Icons.Default.Settings, AiViolet, "settings"),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Command Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.8f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_telemarket_hero_1798720125490)
                } else null

                AsyncImage(
                    model = R.drawable.img_telemarket_hero_1798720125490,
                    contentDescription = "TeleMarket automation hero banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE60B1219),
                                    Color(0xB30B1219),
                                    Color(0x330B1219),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            label = if (config.hasBotToken) {
                                if (config.botUsername.isNotBlank()) "LIVE • @${config.botUsername}" else "TOKEN SET"
                            } else "SETUP REQUIRED",
                            accent = if (config.hasBotToken) LiveEmerald else WarmAmber,
                        )
                        StatusPill(
                            label = if (config.hasSupabase) "SUPABASE ON" else "LOCAL SQL",
                            accent = if (config.hasSupabase) TeleCyan else AiViolet,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "TeleMarket AI",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "Consent-first Telegram digital product marketing & Gemini assistant.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenBotPreview,
                                colors = ButtonDefaults.buttonColors(containerColor = TeleCyan, contentColor = Color(0xFF001E2E)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_bot_preview_button"),
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bot Preview")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (config.hasBotToken) onPollLeads() else onNavigate("settings", 0)
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_sync_button"),
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (config.hasBotToken) "Sync Leads" else "Connect Bot", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid (2 columns x 3 rows)
        item {
            SectionHeader(
                title = "Live Metrics",
                subtitle = "Tracked across Room & Supabase tables",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Customers",
                        value = metrics.totalCustomers.toString(),
                        subtitle = "${metrics.optedInCustomers} opted-in",
                        icon = Icons.Default.Group,
                        accent = TeleCyan,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        title = "Opted-in",
                        value = metrics.optedInCustomers.toString(),
                        subtitle = "Verified consent",
                        icon = Icons.Default.VerifiedUser,
                        accent = LiveEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Products",
                        value = metrics.totalProducts.toString(),
                        subtitle = "Digital INR items",
                        icon = Icons.Default.Inventory2,
                        accent = AiViolet,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        title = "Active Campaigns",
                        value = metrics.activeCampaigns.toString(),
                        subtitle = "${metrics.sentMessages} sent",
                        icon = Icons.AutoMirrored.Filled.Send,
                        accent = WarmAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Clicks",
                        value = metrics.totalClicks.toString(),
                        subtitle = "Offer link taps",
                        icon = Icons.Default.TouchApp,
                        accent = TeleCyan,
                        modifier = Modifier.weight(1f),
                    )
                    KpiMetricCard(
                        title = "Sales",
                        value = "${metrics.totalSales}",
                        subtitle = formatInr(metrics.totalRevenueInr),
                        icon = Icons.Default.ShoppingBag,
                        accent = LiveEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Ethical Guardrails Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = LiveEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Strict Compliance: No private member scraping, no unsolicited DMs, unsubscribe checked before every send.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // 9-Item Telegram Admin Menu Mirror
        item {
            SectionHeader(
                title = "Admin Control Menu",
                subtitle = "Mirrors your 9 Telegram inline-button modules",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modules.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { tile ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onNavigate(tile.targetRoute, tile.growthTab) }
                                    .testTag("admin_tile_${tile.number}"),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.label,
                                            tint = tile.accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        MonoBadge(text = "0${tile.number}", color = tile.accent)
                                    }
                                    Text(
                                        text = tile.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            SectionHeader(
                title = "Recent Activity",
                subtitle = "Automation audit log (${logs.size} events)",
            )
        }

        if (logs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Analytics,
                    title = "No automation events yet",
                    description = "Add your first digital product, connect your Telegram bot token, or test Gemini AI to populate live audit logs.",
                    action = {
                        Button(onClick = { onNavigate("catalog", 0) }) {
                            Text("Add First Product")
                        }
                    },
                )
            }
        } else {
            items(logs.take(12), key = { it.id }) { log ->
                val accent = when (log.severity) {
                    "success" -> LiveEmerald
                    "warning" -> WarmAmber
                    "error" -> SignalCrimson
                    else -> TeleCyan
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${log.sourceModule} • ${formatTimestamp(log.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}
