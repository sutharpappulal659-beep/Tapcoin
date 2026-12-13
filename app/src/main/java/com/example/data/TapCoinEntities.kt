package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val email: String,
    val name: String,
    val passwordHash: String,
    val referCode: String,
    val referredByCode: String? = null,
    val coins: Int = 0,
    val walletBalanceRupees: Int = 0,
    val totalEarnedRupees: Int = 0,
    val totalReferrals: Int = 0,
    val referralEarnings: Int = 0,
    val lastDailyRewardDay: String? = null,
    val lastDailySpinDay: String? = null,
    val bonusSpins: Int = 0,
    val lastChestTapDay: String? = null,
    val chestTapsToday: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userEmail: String,
    val title: String,
    val category: String,
    val amount: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userEmail: String,
    val title: String,
    val method: String, // UPI, PhonePe, Google Pay, Paytm, COIN_CONVERT, WITHDRAW
    val amountRupees: Int, // positive for credit, negative for withdraw sent
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "task_states")
data class TaskStateEntity(
    @PrimaryKey val id: String,
    val userEmail: String,
    val taskId: String,
    val progress: Int,
    val target: Int,
    val completedCount: Int = 0,
    val lastCompletedDay: String? = null
)

@Entity(tableName = "redeemed_rewards")
data class RedeemedRewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userEmail: String,
    val rewardId: String,
    val title: String,
    val costCoins: Int,
    val voucherCode: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "withdraw_requests")
data class WithdrawRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userEmail: String,
    val userName: String,
    val coinsCost: Int,
    val amountRupees: Int,
    val payoutMethod: String = "UPI", // UPI or BANK
    val payoutHandle: String,
    val bankAccount: String = "",
    val ifscCode: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val requestedAt: Long = System.currentTimeMillis(),
    val processedAt: Long? = null
)

@Entity(tableName = "admin_wallet")
data class AdminWalletEntity(
    @PrimaryKey val id: Int = 1,
    val balanceRupees: Int = 500,
    val totalAddedRupees: Int = 500,
    val totalPaidRupees: Int = 0
)

@Entity(tableName = "admin_wallet_transactions")
data class AdminWalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // ADDED, PAID
    val title: String,
    val amountRupees: Int, // positive for ADDED, negative for PAID
    val timestamp: Long = System.currentTimeMillis()
)
