package com.example.data

import com.example.data.local.AdminEntity
import com.example.data.local.AutomationLogEntity
import com.example.data.local.CampaignEntity
import com.example.data.local.ClickEntity
import com.example.data.local.LeadEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SourceEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.TeleMarketDao
import com.example.data.prefs.BotConfig
import com.example.data.prefs.BotSettingsStore
import com.example.data.remote.SupabaseRestClient
import com.example.data.remote.TelegramBotClient
import com.example.data.remote.TelegramInlineButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Locale

data class CampaignDispatchReport(
    val sent: Int,
    val skippedUnsubscribed: Int,
    val skippedDuplicate: Int,
    val failed: Int,
)

class TeleMarketRepository(
    private val dao: TeleMarketDao,
    val settingsStore: BotSettingsStore,
    private val telegramClient: TelegramBotClient = TelegramBotClient(),
    private val supabaseClient: SupabaseRestClient = SupabaseRestClient(),
) {
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val sources: Flow<List<SourceEntity>> = dao.observeSources()
    val leads: Flow<List<LeadEntity>> = dao.observeLeads()
    val subscriptions: Flow<List<SubscriptionEntity>> = dao.observeSubscriptions()
    val admins: Flow<List<AdminEntity>> = dao.observeAdmins()
    val campaigns: Flow<List<CampaignEntity>> = dao.observeCampaigns()
    val sales: Flow<List<SaleEntity>> = dao.observeSales()
    val logs: Flow<List<AutomationLogEntity>> = dao.observeLogs()

    val leadCount: Flow<Int> = dao.observeLeadCount()
    val optedInCount: Flow<Int> = dao.observeOptedInCount()
    val productCount: Flow<Int> = dao.observeProductCount()
    val activeCampaignCount: Flow<Int> = dao.observeActiveCampaignCount()
    val clickCount: Flow<Int> = dao.observeClickCount()
    val salesCount: Flow<Int> = dao.observeSalesCount()
    val totalRevenueInr: Flow<Double> = dao.observeTotalRevenueInr()
    val sentMessagesCount: Flow<Int> = dao.observeSentMessagesCount()

    suspend fun log(eventType: String, severity: String, module: String, message: String) {
        dao.insertLog(
            AutomationLogEntity(
                eventType = eventType,
                severity = severity,
                sourceModule = module,
                message = message,
            )
        )
    }

    suspend fun clearLogs() = dao.clearLogs()

    suspend fun saveProduct(product: ProductEntity): Result<Unit> {
        val cleanSlug = product.slug.ifBlank {
            product.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-").trim('-')
        }.ifBlank { "product-${System.currentTimeMillis()}" }
        val normalized = product.copy(slug = cleanSlug, updatedAt = System.currentTimeMillis())
        dao.upsertProduct(normalized)
        log("product_saved", "success", "ProductService", "Saved product: ${normalized.title} (₹${normalized.priceInr.toInt()})")

        val cfg = settingsStore.configFlow.first()
        if (cfg.hasSupabase) {
            val res = supabaseClient.pushProduct(cfg.supabaseUrl, cfg.supabaseKey, normalized)
            if (res.isFailure) {
                log("supabase_sync_failed", "warning", "Supabase", res.exceptionOrNull()?.message ?: "Push failed")
                return res
            }
        }
        return Result.success(Unit)
    }

    suspend fun toggleProductActive(product: ProductEntity) {
        val updated = product.copy(isActive = !product.isActive, updatedAt = System.currentTimeMillis())
        dao.updateProduct(updated)
        log("product_toggled", "info", "ProductService", "${updated.title} set ${if (updated.isActive) "ACTIVE" else "INACTIVE"}")
    }

    suspend fun deleteProduct(product: ProductEntity) {
        dao.deleteProduct(product)
        log("product_deleted", "warning", "ProductService", "Deleted product: ${product.title}")
    }

    suspend fun saveSource(source: SourceEntity) {
        val handle = source.username.trim().let { if (it.startsWith("@")) it else "@$it" }
        val clean = source.copy(username = handle)
        dao.upsertSource(clean)
        log("source_saved", "info", "Discovery", "Saved source $handle (authorized=${clean.isAuthorized})")
    }

    suspend fun deleteSource(source: SourceEntity) {
        dao.deleteSource(source)
        log("source_deleted", "warning", "Discovery", "Removed source ${source.username}")
    }

    suspend fun registerLead(
        telegramId: Long,
        firstName: String,
        username: String,
        languagePref: String,
        interestsCsv: String,
        consentGranted: Boolean,
        consentSource: String,
    ) {
        val existing = dao.getLeadByTelegramId(telegramId)
        val lead = LeadEntity(
            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
            telegramId = telegramId,
            username = username.trim().removePrefix("@"),
            firstName = firstName.trim().ifBlank { "Customer" },
            languagePref = if (languagePref == "hi") "hi" else "en",
            interestsCsv = interestsCsv.trim(),
            consentSource = consentSource,
            lastActiveAt = System.currentTimeMillis(),
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
        dao.upsertLead(lead)
        val existingSub = dao.getSubscriptionByLeadId(lead.id)
        val now = System.currentTimeMillis()
        dao.upsertSubscription(
            SubscriptionEntity(
                id = existingSub?.id ?: java.util.UUID.randomUUID().toString(),
                leadId = lead.id,
                status = if (consentGranted) "subscribed" else "unsubscribed",
                consentGiven = consentGranted,
                consentDate = if (consentGranted) now else null,
                consentSource = consentSource,
                unsubscribedAt = if (!consentGranted) now else null,
                updatedAt = now,
            )
        )
        log(
            if (consentGranted) "consent_granted" else "consent_revoked",
            "info",
            "CustomerService",
            "${lead.firstName} ($telegramId) -> ${if (consentGranted) "SUBSCRIBED" else "UNSUBSCRIBED"} via $consentSource"
        )
    }

    suspend fun setLeadConsent(lead: LeadEntity, granted: Boolean) {
        val existingSub = dao.getSubscriptionByLeadId(lead.id)
        val now = System.currentTimeMillis()
        dao.upsertSubscription(
            SubscriptionEntity(
                id = existingSub?.id ?: java.util.UUID.randomUUID().toString(),
                leadId = lead.id,
                status = if (granted) "subscribed" else "unsubscribed",
                consentGiven = granted,
                consentDate = if (granted) now else existingSub?.consentDate,
                consentSource = existingSub?.consentSource ?: "admin_update",
                unsubscribedAt = if (!granted) now else null,
                updatedAt = now,
            )
        )
        log(
            "consent_updated",
            "info",
            "CustomerService",
            "Updated consent for ${lead.firstName} -> ${if (granted) "subscribed" else "unsubscribed"}"
        )
    }

    suspend fun recordClick(productId: String, targetUrl: String, campaignId: String? = null) {
        dao.insertClick(
            ClickEntity(
                leadId = null,
                productId = productId,
                campaignId = campaignId,
                targetUrl = targetUrl,
            )
        )
        log("click_tracked", "info", "Analytics", "Tracked click on $targetUrl")
    }

    suspend fun recordSale(productId: String, amountInr: Double, paymentRef: String) {
        dao.insertSale(
            SaleEntity(
                leadId = null,
                productId = productId,
                campaignId = null,
                amountInr = amountInr,
                paymentRef = paymentRef,
            )
        )
        log("sale_recorded", "success", "Analytics", "Recorded sale ₹${amountInr.toInt()} (ref: $paymentRef)")
    }

    suspend fun saveCampaign(campaign: CampaignEntity) {
        dao.upsertCampaign(campaign.copy(updatedAt = System.currentTimeMillis()))
        log("campaign_saved", "info", "CampaignEngine", "Saved campaign: ${campaign.name} [${campaign.status}]")
    }

    suspend fun deleteCampaign(campaign: CampaignEntity) {
        dao.deleteCampaign(campaign)
        log("campaign_deleted", "warning", "CampaignEngine", "Deleted campaign: ${campaign.name}")
    }

    suspend fun verifyTelegramBot(cfg: BotConfig): Result<String> {
        if (!cfg.hasBotToken) return Result.failure(IllegalArgumentException("Enter a valid Telegram Bot Token first."))
        return telegramClient.getMe(cfg.botToken).map { info ->
            settingsStore.saveVerifiedBot(info.username, info.firstName)
            log("bot_verified", "success", "TelegramAPI", "Verified bot @${info.username} (${info.firstName})")
            "@${info.username}"
        }.onFailure { err ->
            log("bot_verify_failed", "error", "TelegramAPI", err.message ?: "Verification failed")
        }
    }

    suspend fun syncWebhook(cfg: BotConfig): Result<String> {
        if (!cfg.hasBotToken || cfg.webhookUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Bot Token and Render Webhook URL are required."))
        }
        return telegramClient.setWebhook(cfg.botToken, cfg.webhookUrl).onSuccess {
            log("webhook_set", "success", "TelegramAPI", "Webhook registered: ${cfg.webhookUrl}")
        }.onFailure { err ->
            log("webhook_failed", "error", "TelegramAPI", err.message ?: "Webhook failed")
        }
    }

    suspend fun pollTelegramLeads(cfg: BotConfig): Result<Int> {
        if (!cfg.hasBotToken) return Result.failure(IllegalArgumentException("Bot Token required to poll updates."))
        return telegramClient.getUpdates(cfg.botToken, cfg.lastUpdateOffset).map { updates ->
            var maxOffset = cfg.lastUpdateOffset
            var imported = 0
            updates.forEach { upd ->
                if (upd.updateId >= maxOffset) maxOffset = upd.updateId + 1
                val existing = dao.getLeadByTelegramId(upd.telegramUserId)
                if (existing == null) {
                    val lang = if (upd.languageCode.startsWith("hi")) "hi" else "en"
                    val newLead = LeadEntity(
                        telegramId = upd.telegramUserId,
                        username = upd.username,
                        firstName = upd.firstName,
                        lastName = upd.lastName,
                        languagePref = lang,
                        consentSource = "telegram_bot_update",
                    )
                    dao.upsertLead(newLead)
                    dao.upsertSubscription(
                        SubscriptionEntity(
                            leadId = newLead.id,
                            status = "pending",
                            consentGiven = false,
                            consentSource = "telegram_bot_update",
                        )
                    )
                    imported++
                }
            }
            if (maxOffset > cfg.lastUpdateOffset) settingsStore.updateLastOffset(maxOffset)
            settingsStore.updateSyncTimestamp(System.currentTimeMillis())
            log("leads_polled", "info", "TelegramAPI", "Polled ${updates.size} updates ($imported new voluntary leads)")
            imported
        }
    }

    suspend fun syncWithSupabase(cfg: BotConfig): Result<Int> {
        if (!cfg.hasSupabase) {
            return Result.failure(IllegalArgumentException("Configure Supabase HTTPS URL and Key first."))
        }
        return supabaseClient.pullActiveProducts(cfg.supabaseUrl, cfg.supabaseKey).map { remoteProducts ->
            remoteProducts.forEach { dao.upsertProduct(it) }
            settingsStore.updateSyncTimestamp(System.currentTimeMillis())
            log("supabase_pull", "success", "Supabase", "Synced ${remoteProducts.size} products from Supabase")
            remoteProducts.size
        }.onFailure { err ->
            log("supabase_error", "error", "Supabase", err.message ?: "Supabase connection error")
        }
    }

    suspend fun dispatchCampaign(campaign: CampaignEntity): Result<CampaignDispatchReport> {
        val cfg = settingsStore.configFlow.first()
        if (!cfg.hasBotToken) {
            return Result.failure(IllegalStateException("Connect a real Telegram Bot Token in Settings before dispatching."))
        }
        val product = dao.getProductById(campaign.productId)
            ?: return Result.failure(IllegalStateException("Linked product not found."))

        val allLeads = leads.first()
        var sent = 0
        var skippedUnsub = 0
        var skippedDup = 0
        var failed = 0

        for (lead in allLeads) {
            // Audience language filter
            if (campaign.audienceFilter == "en_only" && lead.languagePref != "en") continue
            if (campaign.audienceFilter == "hi_only" && lead.languagePref != "hi") continue

            // Unsubscribe check immediately before every send
            val sub = dao.getSubscriptionByLeadId(lead.id)
            if (sub == null || sub.status != "subscribed" || !sub.consentGiven) {
                skippedUnsub++
                continue
            }

            // Duplicate prevention
            val existingMsg = dao.findCampaignMessage(campaign.id, lead.id)
            if (existingMsg != null && existingMsg.status == "sent") {
                skippedDup++
                continue
            }

            val bodyText = if (lead.languagePref == "hi" && campaign.messageHi.isNotBlank()) {
                campaign.messageHi
            } else {
                campaign.messageEn
            }

            var attempt = 0
            var sentMsgId: Long? = null
            var lastErr = ""
            while (attempt < cfg.maxRetries) {
                attempt++
                val res = telegramClient.sendMessage(
                    token = cfg.botToken,
                    chatId = lead.telegramId,
                    text = bodyText,
                    buttons = listOf(
                        listOf(TelegramInlineButton(text = "View Offer — ₹${product.priceInr.toInt()}", url = product.purchaseUrl)),
                        listOf(TelegramInlineButton(text = "Unsubscribe", callbackData = "consent_opt_out")),
                    ),
                )
                if (res.isSuccess) {
                    sentMsgId = res.getOrNull()
                    break
                } else {
                    lastErr = res.exceptionOrNull()?.message.orEmpty()
                    delay(800L * attempt)
                }
            }

            if (sentMsgId != null) {
                sent++
                dao.upsertMessage(
                    MessageEntity(
                        id = existingMsg?.id ?: java.util.UUID.randomUUID().toString(),
                        campaignId = campaign.id,
                        leadId = lead.id,
                        telegramMessageId = sentMsgId,
                        language = lead.languagePref,
                        body = bodyText,
                        status = "sent",
                        retryCount = attempt - 1,
                        sentAt = System.currentTimeMillis(),
                    )
                )
            } else {
                failed++
                dao.upsertMessage(
                    MessageEntity(
                        id = existingMsg?.id ?: java.util.UUID.randomUUID().toString(),
                        campaignId = campaign.id,
                        leadId = lead.id,
                        language = lead.languagePref,
                        body = bodyText,
                        status = "failed",
                        retryCount = attempt,
                        errorMessage = lastErr,
                    )
                )
            }
            delay(cfg.rateLimitMs.toLong())
        }

        dao.upsertCampaign(
            campaign.copy(
                status = if (sent > 0 || failed > 0) "completed" else campaign.status,
                sentCount = campaign.sentCount + sent,
                failedCount = campaign.failedCount + failed,
                updatedAt = System.currentTimeMillis(),
            )
        )
        log(
            "campaign_dispatch",
            if (failed > 0) "warning" else "success",
            "CampaignEngine",
            "${campaign.name}: $sent sent, $skippedUnsub skipped (no consent), $skippedDup dup, $failed failed"
        )
        return Result.success(CampaignDispatchReport(sent, skippedUnsub, skippedDup, failed))
    }

    suspend fun sendAdminTestMessage(chatId: Long, text: String): Result<Long> {
        val cfg = settingsStore.configFlow.first()
        if (!cfg.hasBotToken) {
            return Result.failure(IllegalArgumentException("Enter your Telegram Bot Token in Settings first."))
        }
        return telegramClient.sendMessage(
            token = cfg.botToken,
            chatId = chatId,
            text = text,
            buttons = listOf(
                listOf(TelegramInlineButton("Explore Products", callbackData = "cust_products_0")),
                listOf(TelegramInlineButton("Special Offers", callbackData = "cust_offers")),
                listOf(TelegramInlineButton("Ask AI Assistant", callbackData = "cust_ai_help")),
                listOf(TelegramInlineButton("Marketing Preferences", callbackData = "cust_preferences")),
            ),
        ).onSuccess {
            log("test_send", "success", "TelegramAPI", "Sent inline-menu preview to chat $chatId")
        }.onFailure { err ->
            log("test_send_failed", "error", "TelegramAPI", err.message ?: "Send failed")
        }
    }

    suspend fun saveAdmin(telegramId: Long, name: String, username: String, role: String) {
        dao.upsertAdmin(
            AdminEntity(
                telegramId = telegramId,
                fullName = name.trim().ifBlank { "Admin" },
                username = username.trim().removePrefix("@"),
                role = role,
            )
        )
        log("admin_saved", "info", "Security", "Added authorized admin ID $telegramId ($role)")
    }

    suspend fun deleteAdmin(admin: AdminEntity) = dao.deleteAdmin(admin)
}
