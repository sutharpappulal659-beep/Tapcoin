package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TapCoinDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    fun observeUser(email: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE UPPER(referCode) = UPPER(:code) LIMIT 1")
    suspend fun getUserByReferCode(code: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY coins DESC, createdAt ASC LIMIT 10")
    fun observeTop10Leaderboard(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeedUsers(users: List<UserEntity>)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET coins = coins + :reward, lastChestTapDay = :today, chestTapsToday = :newTapsToday WHERE email = :email")
    suspend fun updateChestTap(email: String, reward: Int, today: String, newTapsToday: Int)

    @Transaction
    suspend fun applyTreasureTap(
        email: String,
        reward: Int,
        today: String,
        newTapsToday: Int,
        txTitle: String
    ) {
        updateChestTap(email, reward, today, newTapsToday)
        insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = txTitle,
                category = "REWARD",
                amount = reward
            )
        )
    }

    @Query("SELECT * FROM coin_transactions WHERE userEmail = :email ORDER BY timestamp DESC, id DESC")
    fun observeTransactions(email: String): Flow<List<CoinTransactionEntity>>

    @Insert
    suspend fun insertTransaction(tx: CoinTransactionEntity)

    // User Money Wallet Transactions
    @Query("SELECT * FROM wallet_transactions WHERE userEmail = :email ORDER BY timestamp DESC, id DESC")
    fun observeWalletTransactions(email: String): Flow<List<WalletTransactionEntity>>

    @Insert
    suspend fun insertWalletTransaction(tx: WalletTransactionEntity)

    @Query("SELECT * FROM task_states WHERE userEmail = :email")
    fun observeTasks(email: String): Flow<List<TaskStateEntity>>

    @Query("SELECT * FROM task_states WHERE id = :id LIMIT 1")
    suspend fun getTask(id: String): TaskStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskStateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialTasks(tasks: List<TaskStateEntity>)

    @Query("SELECT * FROM redeemed_rewards WHERE userEmail = :email ORDER BY timestamp DESC, id DESC")
    fun observeRedeemedRewards(email: String): Flow<List<RedeemedRewardEntity>>

    @Insert
    suspend fun insertRedeemedReward(reward: RedeemedRewardEntity)

    // Withdraw requests
    @Query("SELECT * FROM withdraw_requests WHERE userEmail = :email ORDER BY requestedAt DESC, id DESC")
    fun observeUserWithdrawRequests(email: String): Flow<List<WithdrawRequestEntity>>

    @Query("SELECT COALESCE(SUM(amountRupees), 0) FROM withdraw_requests WHERE userEmail = :email AND status = 'PENDING'")
    suspend fun getUserPendingWithdrawRupees(email: String): Int

    @Query("SELECT * FROM withdraw_requests ORDER BY requestedAt DESC, id DESC")
    fun observeAllWithdrawRequests(): Flow<List<WithdrawRequestEntity>>

    @Query("SELECT * FROM withdraw_requests WHERE id = :id LIMIT 1")
    suspend fun getWithdrawRequestById(id: Long): WithdrawRequestEntity?

    @Insert
    suspend fun insertWithdrawRequest(request: WithdrawRequestEntity): Long

    @Update
    suspend fun updateWithdrawRequest(request: WithdrawRequestEntity)

    // Owner Wallet (Admin Wallet)
    @Query("SELECT * FROM admin_wallet WHERE id = 1 LIMIT 1")
    fun observeAdminWallet(): Flow<AdminWalletEntity?>

    @Query("SELECT * FROM admin_wallet WHERE id = 1 LIMIT 1")
    suspend fun getAdminWallet(): AdminWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminWallet(wallet: AdminWalletEntity)

    @Query("SELECT * FROM admin_wallet_transactions ORDER BY timestamp DESC, id DESC")
    fun observeAdminWalletTransactions(): Flow<List<AdminWalletTransactionEntity>>

    @Insert
    suspend fun insertAdminWalletTransaction(tx: AdminWalletTransactionEntity)
}
