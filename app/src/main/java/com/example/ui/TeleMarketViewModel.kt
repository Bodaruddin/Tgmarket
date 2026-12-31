package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TeleMarketRepository
import com.example.data.ai.GeminiMarketingRepository
import com.example.data.ai.RelevanceResult
import com.example.data.local.AdminEntity
import com.example.data.local.AutomationLogEntity
import com.example.data.local.CampaignEntity
import com.example.data.local.LeadEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SourceEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.TeleMarketDatabase
import com.example.data.prefs.BotConfig
import com.example.data.prefs.BotSettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TeleMarketVM"

sealed interface AiGenState {
    data object Idle : AiGenState
    data object Loading : AiGenState
    data class Streaming(val text: String) : AiGenState
    data class Success(val text: String) : AiGenState
    data class Error(val message: String) : AiGenState
}

enum class AiToolMode(val label: String) {
    PROMO("Promo Copy"),
    PRODUCT("Description"),
    TRANSLATE("EN ↔ HI"),
    SUPPORT("Q&A Support"),
    CAMPAIGN("Campaign"),
}

data class DashboardMetrics(
    val totalCustomers: Int = 0,
    val optedInCustomers: Int = 0,
    val totalProducts: Int = 0,
    val activeCampaigns: Int = 0,
    val totalClicks: Int = 0,
    val totalSales: Int = 0,
    val totalRevenueInr: Double = 0.0,
    val sentMessages: Int = 0,
)

class TeleMarketViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TeleMarketDatabase.getInstance(application)
    private val settingsStore = BotSettingsStore(application)
    private val repository = TeleMarketRepository(db.dao(), settingsStore)
    private val aiRepo = GeminiMarketingRepository()

    val config: StateFlow<BotConfig> = settingsStore.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BotConfig())

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sources: StateFlow<List<SourceEntity>> = repository.sources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leads: StateFlow<List<LeadEntity>> = repository.leads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = repository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val admins: StateFlow<List<AdminEntity>> = repository.admins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val campaigns: StateFlow<List<CampaignEntity>> = repository.campaigns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sales: StateFlow<List<SaleEntity>> = repository.sales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<AutomationLogEntity>> = repository.logs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val metrics: StateFlow<DashboardMetrics> = combine(
        combine(repository.leadCount, repository.optedInCount, repository.productCount) { l, o, p ->
            Triple(l, o, p)
        },
        combine(repository.activeCampaignCount, repository.clickCount, repository.salesCount) { ac, c, s ->
            Triple(ac, c, s)
        },
        combine(repository.totalRevenueInr, repository.sentMessagesCount) { rev, sent ->
            rev to sent
        },
    ) { (l, o, p), (ac, c, s), (rev, sent) ->
        DashboardMetrics(
            totalCustomers = l,
            optedInCustomers = o,
            totalProducts = p,
            activeCampaigns = ac,
            totalClicks = c,
            totalSales = s,
            totalRevenueInr = rev,
            sentMessages = sent,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val _aiState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val aiState: StateFlow<AiGenState> = _aiState.asStateFlow()

    private val _relevanceState = MutableStateFlow<Result<RelevanceResult>?>(null)
    val relevanceState: StateFlow<Result<RelevanceResult>?> = _relevanceState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent = _toastEvent.asSharedFlow()

    private fun emitMessage(msg: String) {
        viewModelScope.launch { _toastEvent.emit(msg) }
    }

    // --- Products ---
    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            val res = repository.saveProduct(product)
            if (res.isSuccess) emitMessage("Saved ${product.title}")
            else emitMessage("Saved locally; Supabase sync error: ${res.exceptionOrNull()?.message}")
        }
    }

    fun toggleProductActive(product: ProductEntity) {
        viewModelScope.launch { repository.toggleProductActive(product) }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            emitMessage("Deleted ${product.title}")
        }
    }

    // --- Sources (Ethical Public Discovery) ---
    fun saveSource(source: SourceEntity) {
        viewModelScope.launch {
            repository.saveSource(source)
            emitMessage("Saved source ${source.username}")
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch {
            repository.deleteSource(source)
            emitMessage("Removed source")
        }
    }

    fun toggleSourceAuthorized(source: SourceEntity) {
        viewModelScope.launch {
            val nextAuth = !source.isAuthorized
            repository.saveSource(
                source.copy(
                    isAuthorized = nextAuth,
                    monitoringEnabled = if (!nextAuth) false else source.monitoringEnabled,
                )
            )
        }
    }

    fun classifyDiscussionSnippet(source: SourceEntity, snippet: String) {
        if (!source.isAuthorized) {
            emitMessage("Authorize this source before running relevance analysis.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            _relevanceState.value = null
            try {
                val res = aiRepo.classifyPublicDiscussion(snippet, source.keywordsList)
                repository.saveSource(
                    source.copy(
                        relevanceScore = res.score,
                        lastAiSuggestion = res.suggestion,
                        lastScannedAt = System.currentTimeMillis(),
                    )
                )
                repository.log(
                    "discovery_classified",
                    "success",
                    "GeminiDiscovery",
                    "${source.username} scored ${res.score.toInt()}% relevance"
                )
                _relevanceState.value = Result.success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Classification timed out", e)
                _relevanceState.value = Result.failure(Exception("AI classification timed out. Please retry."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Classification failed", e)
                _relevanceState.value = Result.failure(e)
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Leads & Consent ---
    fun registerLead(
        telegramId: Long,
        firstName: String,
        username: String,
        languagePref: String,
        interestsCsv: String,
        consentGranted: Boolean,
    ) {
        viewModelScope.launch {
            repository.registerLead(
                telegramId = telegramId,
                firstName = firstName,
                username = username,
                languagePref = languagePref,
                interestsCsv = interestsCsv,
                consentGranted = consentGranted,
                consentSource = "admin_bot_entry",
            )
            emitMessage("Customer saved (${if (consentGranted) "Opted-in" else "Unsubscribed"})")
        }
    }

    fun toggleLeadConsent(lead: LeadEntity, grant: Boolean) {
        viewModelScope.launch {
            repository.setLeadConsent(lead, grant)
            emitMessage(if (grant) "Subscribed ${lead.firstName}" else "Unsubscribed ${lead.firstName}")
        }
    }

    // --- Campaigns ---
    fun saveCampaign(campaign: CampaignEntity) {
        viewModelScope.launch {
            repository.saveCampaign(campaign)
            emitMessage("Saved campaign ${campaign.name}")
        }
    }

    fun deleteCampaign(campaign: CampaignEntity) {
        viewModelScope.launch {
            repository.deleteCampaign(campaign)
            emitMessage("Deleted campaign")
        }
    }

    fun toggleCampaignStatus(campaign: CampaignEntity) {
        viewModelScope.launch {
            val next = if (campaign.status == "active") "paused" else "active"
            repository.saveCampaign(campaign.copy(status = next))
        }
    }

    fun dispatchCampaignNow(campaign: CampaignEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.dispatchCampaign(campaign)
                res.onSuccess { r ->
                    emitMessage("Dispatched: ${r.sent} sent, ${r.skippedUnsubscribed} unsub skipped, ${r.failed} failed")
                }.onFailure { err ->
                    emitMessage(err.message ?: "Campaign dispatch failed")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Analytics Quick Tracking ---
    fun recordProductClick(product: ProductEntity) {
        viewModelScope.launch {
            repository.recordClick(product.id, product.purchaseUrl)
            emitMessage("Click tracked for ${product.title}")
        }
    }

    fun recordSale(product: ProductEntity, paymentRef: String) {
        viewModelScope.launch {
            repository.recordSale(product.id, product.priceInr, paymentRef.ifBlank { "UPI-${System.currentTimeMillis()}" })
            emitMessage("Sale recorded: ₹${product.priceInr.toInt()}")
        }
    }

    // --- Bot Connection & Settings ---
    fun saveConnectionSettings(
        token: String,
        adminIds: String,
        webhookUrl: String,
        supabaseUrl: String,
        supabaseKey: String,
    ) {
        viewModelScope.launch {
            settingsStore.saveBotConnection(token, adminIds, webhookUrl, supabaseUrl, supabaseKey)
            emitMessage("Connection settings saved")
        }
    }

    fun saveAutomationSettings(rateLimitMs: Int, maxRetries: Int, defaultLang: String, autoAi: Boolean) {
        viewModelScope.launch {
            settingsStore.saveAutomationSettings(rateLimitMs, maxRetries, defaultLang, autoAi)
            emitMessage("Automation settings updated")
        }
    }

    fun verifyTelegramBot() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.verifyTelegramBot(config.value)
                res.onSuccess { emitMessage("Connected to $it") }
                    .onFailure { emitMessage(it.message ?: "Verification failed") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun registerWebhook() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.syncWebhook(config.value)
                res.onSuccess { emitMessage("Webhook updated on Telegram") }
                    .onFailure { emitMessage(it.message ?: "Webhook setup failed") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun pollTelegramLeads() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.pollTelegramLeads(config.value)
                res.onSuccess { count -> emitMessage("Synced $count new voluntary Telegram leads") }
                    .onFailure { emitMessage(it.message ?: "Failed to poll Telegram updates") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun syncSupabaseProducts() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.syncWithSupabase(config.value)
                res.onSuccess { count -> emitMessage("Pulled $count products from Supabase") }
                    .onFailure { emitMessage(it.message ?: "Supabase sync failed") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun sendBotPreviewToAdmin(chatId: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.sendAdminTestMessage(
                    chatId = chatId,
                    text = "Welcome! Discover useful digital products and exclusive offers."
                )
                res.onSuccess { emitMessage("Sent inline preview to chat $chatId") }
                    .onFailure { emitMessage(it.message ?: "Failed to send preview") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun addAdmin(telegramId: Long, fullName: String, username: String, role: String) {
        viewModelScope.launch {
            repository.saveAdmin(telegramId, fullName, username, role)
            emitMessage("Authorized admin $telegramId")
        }
    }

    fun removeAdmin(admin: AdminEntity) {
        viewModelScope.launch { repository.deleteAdmin(admin) }
    }

    fun clearLogs() {
        viewModelScope.launch { repository.clearLogs() }
    }

    // --- Gemini AI Studio ---
    fun runAiTool(
        mode: AiToolMode,
        input: String,
        targetLanguage: String,
        selectedProduct: ProductEntity?,
    ) {
        if (input.isBlank() && selectedProduct == null) {
            emitMessage("Enter a prompt or pick a product first.")
            return
        }
        val langLabel = if (targetLanguage == "hi") "natural Hindi (Devanagari script)" else "clear persuasive English"
        val catalogContext = products.value.take(10).joinToString("\n") { p ->
            "- ${p.title} (₹${p.priceInr.toInt()}): ${p.description}"
        }.ifBlank { "No products added to catalog yet." }

        val prompt = when (mode) {
            AiToolMode.PROMO -> buildString {
                appendLine("Write an engaging Telegram promotional post in $langLabel.")
                appendLine("Rules: Honest ethical tone, no spam or fake countdowns, under 120 words, strong CTA.")
                selectedProduct?.let {
                    appendLine("Product: ${it.title} | Price: ₹${it.priceInr.toInt()} | Benefits: ${it.benefitsList.joinToString(", ")}")
                    if (it.offerTag.isNotBlank()) appendLine("Offer: ${it.offerTag}")
                }
                if (input.isNotBlank()) appendLine("Additional notes: $input")
            }
            AiToolMode.PRODUCT -> buildString {
                appendLine("Write a polished digital product description with 3 bullet benefits in $langLabel for Telegram inline cards.")
                appendLine("Input: ${input.ifBlank { selectedProduct?.title.orEmpty() }}")
            }
            AiToolMode.TRANSLATE -> buildString {
                appendLine("Translate accurately into $langLabel. If input is Hindi, translate to English; if English, translate to Hindi. Preserve emojis and line breaks.")
                appendLine("Text:\n$input")
            }
            AiToolMode.SUPPORT -> buildString {
                appendLine("You are a helpful Telegram customer support bot assistant. Answer in $langLabel.")
                appendLine("Only recommend products from the catalog below:")
                appendLine(catalogContext)
                appendLine("Customer question: $input")
            }
            AiToolMode.CAMPAIGN -> buildString {
                appendLine("Create a 2-part marketing campaign message (Headline + Body + CTA) in BOTH English and Hindi.")
                selectedProduct?.let {
                    appendLine("Product: ${it.title} (₹${it.priceInr.toInt()}) — ${it.description}")
                }
                if (input.isNotBlank()) appendLine("Campaign goal: $input")
            }
        }

        viewModelScope.launch {
            _aiState.value = AiGenState.Loading
            try {
                val result = aiRepo.streamText(prompt) { partial ->
                    _aiState.value = AiGenState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _aiState.value = AiGenState.Success(result)
                    repository.log("ai_generated", "success", "GeminiAI", "Generated ${mode.label} ($targetLanguage)")
                } else {
                    _aiState.value = AiGenState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _aiState.value = AiGenState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiState.value = AiGenState.Error(e.localizedMessage ?: "Gemini generation failed.")
            }
        }
    }

    fun clearAiOutput() {
        _aiState.value = AiGenState.Idle
    }
}
