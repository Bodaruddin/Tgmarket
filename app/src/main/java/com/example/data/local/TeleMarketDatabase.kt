package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AdminEntity::class,
        ProductEntity::class,
        SourceEntity::class,
        LeadEntity::class,
        SubscriptionEntity::class,
        CampaignEntity::class,
        MessageEntity::class,
        ClickEntity::class,
        SaleEntity::class,
        AutomationLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TeleMarketDatabase : RoomDatabase() {
    abstract fun dao(): TeleMarketDao

    companion object {
        @Volatile
        private var INSTANCE: TeleMarketDatabase? = null

        fun getInstance(context: Context): TeleMarketDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    TeleMarketDatabase::class.java,
                    "telemarket_studio.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
