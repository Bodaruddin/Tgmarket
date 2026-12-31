package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "admins", indices = [Index(value = ["telegramId"], unique = true)])
data class AdminEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val telegramId: Long,
    val username: String = "",
    val fullName: String,
    val role: String = "owner",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "products", indices = [Index(value = ["slug"], unique = true)])
data class ProductEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val slug: String,
    val title: String,
    val titleHi: String = "",
    val category: String = "Digital Product",
    val priceInr: Double,
    val description: String,
    val descriptionHi: String = "",
    val benefitsCsv: String = "",
    val imageUrl: String = "",
    val purchaseUrl: String,
    val offerTag: String = "",
    val isActive: Boolean = true,
    val isFeatured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val benefitsList: List<String>
        get() = benefitsCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "sources", indices = [Index(value = ["username"], unique = true)])
data class SourceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val username: String,
    val title: String,
    val sourceType: String = "group",
    val isAuthorized: Boolean = false,
    val monitoringEnabled: Boolean = false,
    val authorizationNote: String = "",
    val keywordsCsv: String = "",
    val relevanceScore: Double = 0.0,
    val lastAiSuggestion: String = "",
    val lastScannedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val keywordsList: List<String>
        get() = keywordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "leads", indices = [Index(value = ["telegramId"], unique = true)])
data class LeadEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val telegramId: Long,
    val username: String = "",
    val firstName: String,
    val lastName: String = "",
    val languagePref: String = "en",
    val interestsCsv: String = "",
    val consentSource: String = "bot_start",
    val lastActiveAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(
            entity = LeadEntity::class,
            parentColumns = ["id"],
            childColumns = ["leadId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["leadId"], unique = true)],
)
data class SubscriptionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val leadId: String,
    val status: String = "pending", // pending, subscribed, unsubscribed
    val consentGiven: Boolean = false,
    val consentDate: Long? = null,
    val consentSource: String = "bot_inline_prompt",
    val unsubscribedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "campaigns",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["productId"])],
)
data class CampaignEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val productId: String,
    val targetSourceId: String? = null,
    val audienceFilter: String = "all_opted_in",
    val messageEn: String,
    val messageHi: String = "",
    val status: String = "draft", // draft, scheduled, active, paused, completed
    val scheduledAt: Long? = null,
    val sentCount: Int = 0,
    val failedCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["campaignId", "leadId"], unique = true),
        Index(value = ["leadId"]),
    ],
)
data class MessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val campaignId: String?,
    val leadId: String,
    val telegramMessageId: Long? = null,
    val direction: String = "outbound",
    val language: String = "en",
    val body: String,
    val status: String = "queued", // queued, sent, failed, skipped_unsubscribed
    val retryCount: Int = 0,
    val errorMessage: String = "",
    val sentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "clicks")
data class ClickEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val leadId: String?,
    val productId: String,
    val campaignId: String?,
    val targetUrl: String,
    val clickSource: String = "bot_inline_button",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val leadId: String?,
    val productId: String,
    val campaignId: String?,
    val amountInr: Double,
    val paymentRef: String = "",
    val status: String = "completed",
    val purchasedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val eventType: String,
    val severity: String = "info", // info, success, warning, error
    val sourceModule: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis(),
)
