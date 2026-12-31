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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ai.RelevanceResult
import com.example.data.local.CampaignEntity
import com.example.data.local.LeadEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SourceEntity
import com.example.data.local.SubscriptionEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AiViolet
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TeleCyan
import com.example.ui.theme.WarmAmber

@Composable
fun GrowthScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    products: List<ProductEntity>,
    campaigns: List<CampaignEntity>,
    sources: List<SourceEntity>,
    leads: List<LeadEntity>,
    subscriptions: List<SubscriptionEntity>,
    relevanceState: Result<RelevanceResult>?,
    isBusy: Boolean,
    hasBotToken: Boolean,
    onSaveCampaign: (CampaignEntity) -> Unit,
    onToggleCampaign: (CampaignEntity) -> Unit,
    onDispatchCampaign: (CampaignEntity) -> Unit,
    onDeleteCampaign: (CampaignEntity) -> Unit,
    onSaveSource: (SourceEntity) -> Unit,
    onToggleSourceAuth: (SourceEntity) -> Unit,
    onDeleteSource: (SourceEntity) -> Unit,
    onClassifySnippet: (SourceEntity, String) -> Unit,
    onRegisterLead: (Long, String, String, String, String, Boolean) -> Unit,
    onToggleLeadConsent: (LeadEntity, Boolean) -> Unit,
    onPollTelegramLeads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCampaignSheet by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showLeadSheet by remember { mutableStateOf(false) }
    var analyzeTarget by remember { mutableStateOf<SourceEntity?>(null) }

    val subByLeadId = remember(subscriptions) { subscriptions.associateBy { it.leadId } }
    val productById = remember(products) { products.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> showCampaignSheet = true
                        1 -> showSourceSheet = true
                        else -> showLeadSheet = true
                    }
                },
                containerColor = TeleCyan,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("growth_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    text = { Text("Campaigns") },
                    modifier = Modifier.testTag("growth_tab_campaigns"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    text = { Text("Discovery") },
                    modifier = Modifier.testTag("growth_tab_discovery"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { onSelectTab(2) },
                    text = { Text("Customers") },
                    modifier = Modifier.testTag("growth_tab_customers"),
                )
            }

            when (selectedTab) {
                0 -> CampaignsList(
                    campaigns = campaigns,
                    productById = productById,
                    isBusy = isBusy,
                    onToggle = onToggleCampaign,
                    onDispatch = onDispatchCampaign,
                    onDelete = onDeleteCampaign,
                    onCreate = { showCampaignSheet = true },
                )
                1 -> DiscoveryList(
                    sources = sources,
                    relevanceState = relevanceState,
                    isBusy = isBusy,
                    onToggleAuth = onToggleSourceAuth,
                    onAnalyze = { analyzeTarget = it },
                    onDelete = onDeleteSource,
                    onCreate = { showSourceSheet = true },
                )
                else -> CustomersList(
                    leads = leads,
                    subByLeadId = subByLeadId,
                    hasBotToken = hasBotToken,
                    isBusy = isBusy,
                    onToggleConsent = onToggleLeadConsent,
                    onPollLeads = onPollTelegramLeads,
                    onCreate = { showLeadSheet = true },
                )
            }
        }
    }

    if (showCampaignSheet) {
        CampaignEditorSheet(
            products = products,
            onDismiss = { showCampaignSheet = false },
            onSave = {
                onSaveCampaign(it)
                showCampaignSheet = false
            },
        )
    }

    if (showSourceSheet) {
        SourceEditorSheet(
            onDismiss = { showSourceSheet = false },
            onSave = {
                onSaveSource(it)
                showSourceSheet = false
            },
        )
    }

    if (showLeadSheet) {
        LeadEditorSheet(
            onDismiss = { showLeadSheet = false },
            onSave = { id, name, user, lang, interests, consent ->
                onRegisterLead(id, name, user, lang, interests, consent)
                showLeadSheet = false
            },
        )
    }

    analyzeTarget?.let { src ->
        AnalyzeSnippetDialog(
            source = src,
            onDismiss = { analyzeTarget = null },
            onAnalyze = { snippet ->
                onClassifySnippet(src, snippet)
                analyzeTarget = null
            },
        )
    }
}

@Composable
private fun CampaignsList(
    campaigns: List<CampaignEntity>,
    productById: Map<String, ProductEntity>,
    isBusy: Boolean,
    onToggle: (CampaignEntity) -> Unit,
    onDispatch: (CampaignEntity) -> Unit,
    onDelete: (CampaignEntity) -> Unit,
    onCreate: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Marketing Campaigns",
                subtitle = "Opt-in verified • Unsubscribe checked before every send",
            )
        }
        if (campaigns.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Campaign,
                    title = "No campaigns scheduled",
                    description = "Create a bilingual English/Hindi campaign linked to a digital product. Dispatches enforce consent and duplicate protection.",
                    action = { Button(onClick = onCreate) { Text("Create Campaign") } },
                )
            }
        } else {
            items(campaigns, key = { it.id }) { camp ->
                val accent = when (camp.status) {
                    "active" -> LiveEmerald
                    "completed" -> TeleCyan
                    "paused" -> WarmAmber
                    else -> AiViolet
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(camp.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    productById[camp.productId]?.title ?: "Product removed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TeleCyan,
                                )
                            }
                            StatusPill(camp.status.uppercase(), accent)
                        }
                        Text(
                            text = camp.messageEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (camp.messageHi.isNotBlank()) {
                            MonoBadge(text = "HI ready", color = AiViolet)
                        }
                        Text(
                            text = "Sent: ${camp.sentCount}  •  Failed: ${camp.failedCount}  •  Audience: ${camp.audienceFilter}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { onDispatch(camp) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).testTag("dispatch_campaign_${camp.id}"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Opted-in")
                            }
                            IconButton(onClick = { onToggle(camp) }) {
                                Icon(
                                    if (camp.status == "active") Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Toggle active state",
                                )
                            }
                            IconButton(onClick = { onDelete(camp) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete campaign", tint = SignalCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryList(
    sources: List<SourceEntity>,
    relevanceState: Result<RelevanceResult>?,
    isBusy: Boolean,
    onToggleAuth: (SourceEntity) -> Unit,
    onAnalyze: (SourceEntity) -> Unit,
    onDelete: (SourceEntity) -> Unit,
    onCreate: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, AiViolet.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = AiViolet)
                    Text(
                        text = "Authorized public groups & channels only. No member scraping, no username harvesting, no unsolicited DMs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        relevanceState?.let { result ->
            item {
                result.onSuccess { rel ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.4f)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Gemini Topic Analysis — ${rel.score.toInt()}% Relevant",
                                style = MaterialTheme.typography.titleSmall,
                                color = LiveEmerald,
                            )
                            if (rel.interests.isNotEmpty()) {
                                Text("Interests: ${rel.interests.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(rel.suggestion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }.onFailure { err ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = "Analysis failed: ${err.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
        if (isBusy) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Classifying topic relevance with Gemini...", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (sources.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Public,
                    title = "No discovery sources added",
                    description = "Add public Telegram group or channel usernames where monitoring & deep-link promotion are authorized.",
                    action = { Button(onClick = onCreate) { Text("Add Authorized Source") } },
                )
            }
        } else {
            items(sources, key = { it.id }) { src ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src.title, style = MaterialTheme.typography.titleMedium)
                                Text("${src.username} • ${src.sourceType}", style = MaterialTheme.typography.bodySmall, color = TeleCyan)
                            }
                            StatusPill(
                                label = if (src.isAuthorized) "AUTH • ${src.relevanceScore.toInt()}%" else "PENDING",
                                accent = if (src.isAuthorized) LiveEmerald else WarmAmber,
                            )
                        }
                        if (src.keywordsList.isNotEmpty()) {
                            Text("Keywords: ${src.keywordsList.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (src.lastAiSuggestion.isNotBlank()) {
                            Text("Latest AI angle: ${src.lastAiSuggestion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Authorized", style = MaterialTheme.typography.labelMedium)
                                Switch(checked = src.isAuthorized, onCheckedChange = { onToggleAuth(src) })
                            }
                            Row {
                                OutlinedButton(
                                    onClick = { onAnalyze(src) },
                                    enabled = src.isAuthorized && !isBusy,
                                    modifier = Modifier.testTag("classify_source_${src.id}"),
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Classify")
                                }
                                IconButton(onClick = { onDelete(src) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove source", tint = SignalCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomersList(
    leads: List<LeadEntity>,
    subByLeadId: Map<String, SubscriptionEntity>,
    hasBotToken: Boolean,
    isBusy: Boolean,
    onToggleConsent: (LeadEntity, Boolean) -> Unit,
    onPollLeads: () -> Unit,
    onCreate: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Customers & Consent",
                subtitle = "${leads.size} voluntary leads • ${subByLeadId.values.count { it.consentGiven }} opted-in",
                trailing = {
                    if (hasBotToken) {
                        OutlinedButton(onClick = onPollLeads, enabled = !isBusy) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Poll Bot")
                        }
                    }
                },
            )
        }
        if (leads.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Group,
                    title = "No voluntary customers yet",
                    description = "Connect your Telegram bot token to pull real /start leads, or record a consenting customer manually.",
                    action = { Button(onClick = onCreate) { Text("Add Customer") } },
                )
            }
        } else {
            items(leads, key = { it.id }) { lead ->
                val sub = subByLeadId[lead.id]
                val isOptedIn = sub?.status == "subscribed" && sub.consentGiven
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${lead.firstName} ${lead.lastName}".trim(),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${if (lead.username.isNotBlank()) "@${lead.username} • " else ""}ID ${lead.telegramId} • ${lead.languagePref.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TeleCyan,
                            )
                            if (lead.interestsCsv.isNotBlank()) {
                                Text("Interests: ${lead.interestsCsv}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "Consent: ${sub?.status ?: "pending"} • ${formatTimestamp(sub?.consentDate ?: lead.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOptedIn) LiveEmerald else WarmAmber,
                            )
                        }
                        Switch(
                            checked = isOptedIn,
                            onCheckedChange = { onToggleConsent(lead, it) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampaignEditorSheet(
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onSave: (CampaignEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var selectedProductId by remember { mutableStateOf(products.firstOrNull()?.id.orEmpty()) }
    var messageEn by remember { mutableStateOf("") }
    var messageHi by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("all_opted_in") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Create Marketing Campaign", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Campaign Name *") }, modifier = Modifier.fillMaxWidth())
            if (products.isEmpty()) {
                Text("Add at least one product in Catalog first.", color = WarmAmber, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("Select Product:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    products.take(3).forEach { p ->
                        FilterChip(
                            selected = selectedProductId == p.id,
                            onClick = { selectedProductId = p.id },
                            label = { Text(p.title.take(16)) },
                        )
                    }
                }
            }
            Text("Audience Filter (Consent Verified):", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all_opted_in" to "All Opt-in", "en_only" to "EN", "hi_only" to "HI").forEach { (code, lbl) ->
                    FilterChip(selected = audience == code, onClick = { audience = code }, label = { Text(lbl) })
                }
            }
            OutlinedTextField(value = messageEn, onValueChange = { messageEn = it }, label = { Text("Message (English) *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = messageHi, onValueChange = { messageHi = it }, label = { Text("Message (Hindi - optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            CampaignEntity(
                                name = name.trim(),
                                productId = selectedProductId,
                                audienceFilter = audience,
                                messageEn = messageEn.trim(),
                                messageHi = messageHi.trim(),
                                status = "active",
                            )
                        )
                    },
                    enabled = name.isNotBlank() && selectedProductId.isNotBlank() && messageEn.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Save Campaign") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceEditorSheet(onDismiss: () -> Unit, onSave: (SourceEntity) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var username by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var sourceType by remember { mutableStateOf("group") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add Authorized Source", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Public @username *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Group / Channel Title *") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("group", "supergroup", "channel").forEach { t ->
                    FilterChip(selected = sourceType == t, onClick = { sourceType = t }, label = { Text(t.replaceFirstChar { it.uppercase() }) })
                }
            }
            OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords (comma-separated)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Authorization Note") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            SourceEntity(
                                username = username.trim(),
                                title = title.trim(),
                                sourceType = sourceType,
                                keywordsCsv = keywords.trim(),
                                authorizationNote = note.trim(),
                                isAuthorized = false,
                            )
                        )
                    },
                    enabled = username.isNotBlank() && title.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Save Source") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeadEditorSheet(
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tgId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("en") }
    var interests by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add Voluntary Customer", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = tgId,
                onValueChange = { tgId = it },
                label = { Text("Numeric Telegram ID *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("@username") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = interests, onValueChange = { interests = it }, label = { Text("Interests") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = lang == "en", onClick = { lang = "en" }, label = { Text("English") })
                FilterChip(selected = lang == "hi", onClick = { lang = "hi" }, label = { Text("Hindi") })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Switch(checked = consent, onCheckedChange = { consent = it })
                Text("Explicit marketing consent verified", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        tgId.toLongOrNull()?.let { id ->
                            onSave(id, name, username, lang, interests, consent)
                        }
                    },
                    enabled = tgId.toLongOrNull() != null && name.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Save Customer") }
            }
        }
    }
}

@Composable
private fun AnalyzeSnippetDialog(
    source: SourceEntity,
    onDismiss: () -> Unit,
    onAnalyze: (String) -> Unit,
) {
    var snippet by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Classify Public Topic") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paste a permitted public discussion topic from ${source.username} (no usernames/PII).", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = snippet,
                    onValueChange = { snippet = it },
                    label = { Text("Discussion snippet") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAnalyze(snippet) }, enabled = snippet.isNotBlank()) { Text("Analyze") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
