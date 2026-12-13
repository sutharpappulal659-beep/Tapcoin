package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        CoinTransactionEntity::class,
        WalletTransactionEntity::class,
        TaskStateEntity::class,
        RedeemedRewardEntity::class,
        WithdrawRequestEntity::class,
        AdminWalletEntity::class,
        AdminWalletTransactionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TapCoinDatabase : RoomDatabase() {
    abstract fun tapCoinDao(): TapCoinDao

    companion object {
        @Volatile
        private var INSTANCE: TapCoinDatabase? = null

        fun getInstance(context: Context): TapCoinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TapCoinDatabase::class.java,
                    "tapcoin_treasure_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
