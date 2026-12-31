package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TeleMarketDao {

    // Products
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    fun observeProductCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    // Sources
    @Query("SELECT * FROM sources ORDER BY createdAt DESC")
    fun observeSources(): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSource(source: SourceEntity)

    @Delete
    suspend fun deleteSource(source: SourceEntity)

    // Leads & Subscriptions
    @Query("SELECT * FROM leads ORDER BY lastActiveAt DESC")
    fun observeLeads(): Flow<List<LeadEntity>>

    @Query("SELECT COUNT(*) FROM leads")
    fun observeLeadCount(): Flow<Int>

    @Query("SELECT * FROM subscriptions")
    fun observeSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT COUNT(*) FROM subscriptions WHERE status = 'subscribed' AND consentGiven = 1")
    fun observeOptedInCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLead(lead: LeadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(subscription: SubscriptionEntity)

    @Query("SELECT * FROM subscriptions WHERE leadId = :leadId LIMIT 1")
    suspend fun getSubscriptionByLeadId(leadId: String): SubscriptionEntity?

    @Query("SELECT * FROM leads WHERE telegramId = :telegramId LIMIT 1")
    suspend fun getLeadByTelegramId(telegramId: Long): LeadEntity?

    @Delete
    suspend fun deleteLead(lead: LeadEntity)

    // Admins
    @Query("SELECT * FROM admins ORDER BY createdAt DESC")
    fun observeAdmins(): Flow<List<AdminEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdmin(admin: AdminEntity)

    @Delete
    suspend fun deleteAdmin(admin: AdminEntity)

    // Campaigns
    @Query("SELECT * FROM campaigns ORDER BY updatedAt DESC")
    fun observeCampaigns(): Flow<List<CampaignEntity>>

    @Query("SELECT COUNT(*) FROM campaigns WHERE status = 'active'")
    fun observeActiveCampaignCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaign(campaign: CampaignEntity)

    @Delete
    suspend fun deleteCampaign(campaign: CampaignEntity)

    // Messages (duplicate prevention)
    @Query("SELECT * FROM messages WHERE campaignId = :campaignId AND leadId = :leadId LIMIT 1")
    suspend fun findCampaignMessage(campaignId: String, leadId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("SELECT COUNT(*) FROM messages WHERE status = 'sent'")
    fun observeSentMessagesCount(): Flow<Int>

    // Clicks & Sales
    @Query("SELECT COUNT(*) FROM clicks")
    fun observeClickCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClick(click: ClickEntity)

    @Query("SELECT * FROM sales ORDER BY purchasedAt DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT COUNT(*) FROM sales WHERE status = 'completed'")
    fun observeSalesCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(amountInr), 0.0) FROM sales WHERE status = 'completed'")
    fun observeTotalRevenueInr(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity)

    // Logs
    @Query("SELECT * FROM automation_logs ORDER BY createdAt DESC LIMIT 80")
    fun observeLogs(): Flow<List<AutomationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AutomationLogEntity)

    @Query("DELETE FROM automation_logs")
    suspend fun clearLogs()
}
