package com.example

import com.example.data.AdminWalletEntity
import com.example.data.AdminWalletTransactionEntity
import com.example.data.CoinTransactionEntity
import com.example.data.RedeemedRewardEntity
import com.example.data.TapCoinCatalog
import com.example.data.TapCoinDao
import com.example.data.TaskStateEntity
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import com.example.data.WithdrawRequestEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun wallet_coin_convert_add_money_and_owner_approve_reject_flow_holds() = runTest {
        val dao = InMemoryTapCoinDao()
        val email = "player@tapcoin.app"
        dao.insertUser(
            UserEntity(
                email = email,
                name = "Player One",
                passwordHash = "hash",
                referCode = "TC2222",
                coins = 1000,
                walletBalanceRupees = 0,
                totalEarnedRupees = 0
            )
        )
        dao.upsertAdminWallet(AdminWalletEntity(id = 1, balanceRupees = 500, totalAddedRupees = 500, totalPaidRupees = 0))

        // 1. Coin to Money: 1000 Coins = ₹10
        val user1 = dao.getUserByEmail(email)!!
        val convertCoins = TapCoinCatalog.COINS_PER_10_RS
        val rupees = (convertCoins / TapCoinCatalog.COINS_PER_10_RS) * TapCoinCatalog.RUPEES_PER_1000_COINS
        dao.updateUser(
            user1.copy(
                coins = user1.coins - convertCoins,
                walletBalanceRupees = user1.walletBalanceRupees + rupees,
                totalEarnedRupees = user1.totalEarnedRupees + rupees
            )
        )
        assertEquals(0, dao.getUserByEmail(email)!!.coins)
        assertEquals(10, dao.getUserByEmail(email)!!.walletBalanceRupees)
        assertEquals(10, dao.getUserByEmail(email)!!.totalEarnedRupees)

        // 2. Add Money via PhonePe -> User Balance & Owner Wallet both increase by ₹100
        val user2 = dao.getUserByEmail(email)!!
        dao.updateUser(user2.copy(walletBalanceRupees = user2.walletBalanceRupees + 100))
        val ownerWallet1 = dao.getAdminWallet()!!
        dao.upsertAdminWallet(
            ownerWallet1.copy(
                balanceRupees = ownerWallet1.balanceRupees + 100,
                totalAddedRupees = ownerWallet1.totalAddedRupees + 100
            )
        )
        assertEquals(110, dao.getUserByEmail(email)!!.walletBalanceRupees)
        assertEquals(600, dao.getAdminWallet()!!.balanceRupees)

        // 3. Withdraw Request -> Pending (no money cut yet)
        val reqId1 = dao.insertWithdrawRequest(
            WithdrawRequestEntity(
                userEmail = email,
                userName = "Player One",
                coinsCost = 5000,
                amountRupees = 50,
                payoutMethod = "UPI",
                payoutHandle = "player@upi",
                status = "PENDING"
            )
        )
        assertEquals(50, dao.getUserPendingWithdrawRupees(email))
        assertEquals(600, dao.getAdminWallet()!!.balanceRupees)
        assertEquals(110, dao.getUserByEmail(email)!!.walletBalanceRupees)

        // 4. Owner Approve -> Owner Wallet & User Balance cut, status APPROVED
        val req1 = dao.getWithdrawRequestById(reqId1)!!
        val ownerWallet2 = dao.getAdminWallet()!!
        dao.upsertAdminWallet(
            ownerWallet2.copy(
                balanceRupees = ownerWallet2.balanceRupees - req1.amountRupees,
                totalPaidRupees = ownerWallet2.totalPaidRupees + req1.amountRupees
            )
        )
        val user3 = dao.getUserByEmail(email)!!
        dao.updateUser(user3.copy(walletBalanceRupees = user3.walletBalanceRupees - req1.amountRupees))
        dao.updateWithdrawRequest(req1.copy(status = "APPROVED"))

        assertEquals("APPROVED", dao.getWithdrawRequestById(reqId1)!!.status)
        assertEquals(550, dao.getAdminWallet()!!.balanceRupees)
        assertEquals(50, dao.getAdminWallet()!!.totalPaidRupees)
        assertEquals(60, dao.getUserByEmail(email)!!.walletBalanceRupees)
        assertEquals(0, dao.getUserPendingWithdrawRupees(email))

        // 5. Reject Bank + IFSC Request -> status REJECTED, no money cut
        val reqId2 = dao.insertWithdrawRequest(
            WithdrawRequestEntity(
                userEmail = email,
                userName = "Player One",
                coinsCost = 2000,
                amountRupees = 20,
                payoutMethod = "BANK",
                payoutHandle = "A/C 1234567890 • IFSC SBIN0001234",
                bankAccount = "1234567890",
                ifscCode = "SBIN0001234",
                status = "PENDING"
            )
        )
        val req2 = dao.getWithdrawRequestById(reqId2)!!
        dao.updateWithdrawRequest(req2.copy(status = "REJECTED"))
        assertEquals("REJECTED", dao.getWithdrawRequestById(reqId2)!!.status)
        assertEquals(550, dao.getAdminWallet()!!.balanceRupees)
        assertEquals(60, dao.getUserByEmail(email)!!.walletBalanceRupees)
    }
}

private class InMemoryTapCoinDao : TapCoinDao {
    private val users = MutableStateFlow<Map<String, UserEntity>>(emptyMap())
    private val txs = MutableStateFlow<List<CoinTransactionEntity>>(emptyList())
    private val walletTxs = MutableStateFlow<List<WalletTransactionEntity>>(emptyList())
    private val tasks = MutableStateFlow<Map<String, TaskStateEntity>>(emptyMap())
    private val rewards = MutableStateFlow<List<RedeemedRewardEntity>>(emptyList())
    private val withdraws = MutableStateFlow<List<WithdrawRequestEntity>>(emptyList())
    private val adminWallet = MutableStateFlow<AdminWalletEntity?>(null)
    private val adminTxs = MutableStateFlow<List<AdminWalletTransactionEntity>>(emptyList())
    private var nextId = 1L

    override fun observeUser(email: String): Flow<UserEntity?> = users.map { it[email] }
    override suspend fun getUserByEmail(email: String): UserEntity? = users.value[email]
    override suspend fun getUserByReferCode(code: String): UserEntity? =
        users.value.values.firstOrNull { it.referCode.equals(code, ignoreCase = true) }

    override fun observeTop10Leaderboard(): Flow<List<UserEntity>> =
        users.map { it.values.sortedByDescending { u -> u.coins }.take(10) }

    override suspend fun getUserCount(): Int = users.value.size
    override suspend fun insertUser(user: UserEntity) {
        users.value = users.value + (user.email to user)
    }

    override suspend fun insertSeedUsers(users: List<UserEntity>) {
        val map = this.users.value.toMutableMap()
        users.forEach { map.putIfAbsent(it.email, it) }
        this.users.value = map
    }

    override suspend fun updateUser(user: UserEntity) {
        users.value = users.value + (user.email to user)
    }

    override suspend fun updateChestTap(email: String, reward: Int, today: String, newTapsToday: Int) {
        val current = users.value[email] ?: return
        users.value = users.value + (
            email to current.copy(
                coins = current.coins + reward,
                lastChestTapDay = today,
                chestTapsToday = newTapsToday
            )
        )
    }

    override fun observeTransactions(email: String): Flow<List<CoinTransactionEntity>> =
        txs.map { list -> list.filter { it.userEmail == email } }

    override suspend fun insertTransaction(tx: CoinTransactionEntity) {
        txs.value = listOf(tx.copy(id = nextId++)) + txs.value
    }

    override fun observeWalletTransactions(email: String): Flow<List<WalletTransactionEntity>> =
        walletTxs.map { list -> list.filter { it.userEmail == email } }

    override suspend fun insertWalletTransaction(tx: WalletTransactionEntity) {
        walletTxs.value = listOf(tx.copy(id = nextId++)) + walletTxs.value
    }

    override fun observeTasks(email: String): Flow<List<TaskStateEntity>> =
        tasks.map { map -> map.values.filter { it.userEmail == email } }

    override suspend fun getTask(id: String): TaskStateEntity? = tasks.value[id]
    override suspend fun upsertTask(task: TaskStateEntity) {
        tasks.value = tasks.value + (task.id to task)
    }

    override suspend fun insertInitialTasks(tasks: List<TaskStateEntity>) {
        val map = this.tasks.value.toMutableMap()
        tasks.forEach { map.putIfAbsent(it.id, it) }
        this.tasks.value = map
    }

    override fun observeRedeemedRewards(email: String): Flow<List<RedeemedRewardEntity>> =
        rewards.map { list -> list.filter { it.userEmail == email } }

    override suspend fun insertRedeemedReward(reward: RedeemedRewardEntity) {
        rewards.value = listOf(reward.copy(id = nextId++)) + rewards.value
    }

    override fun observeUserWithdrawRequests(email: String): Flow<List<WithdrawRequestEntity>> =
        withdraws.map { list -> list.filter { it.userEmail == email } }

    override suspend fun getUserPendingWithdrawRupees(email: String): Int =
        withdraws.value.filter { it.userEmail == email && it.status == "PENDING" }.sumOf { it.amountRupees }

    override fun observeAllWithdrawRequests(): Flow<List<WithdrawRequestEntity>> = withdraws
    override suspend fun getWithdrawRequestById(id: Long): WithdrawRequestEntity? =
        withdraws.value.firstOrNull { it.id == id }

    override suspend fun insertWithdrawRequest(request: WithdrawRequestEntity): Long {
        val assigned = nextId++
        withdraws.value = listOf(request.copy(id = assigned)) + withdraws.value
        return assigned
    }

    override suspend fun updateWithdrawRequest(request: WithdrawRequestEntity) {
        withdraws.value = withdraws.value.map { if (it.id == request.id) request else it }
    }

    override fun observeAdminWallet(): Flow<AdminWalletEntity?> = adminWallet
    override suspend fun getAdminWallet(): AdminWalletEntity? = adminWallet.value
    override suspend fun upsertAdminWallet(wallet: AdminWalletEntity) {
        adminWallet.value = wallet
    }

    override fun observeAdminWalletTransactions(): Flow<List<AdminWalletTransactionEntity>> = adminTxs
    override suspend fun insertAdminWalletTransaction(tx: AdminWalletTransactionEntity) {
        adminTxs.value = listOf(tx.copy(id = nextId++)) + adminTxs.value
    }
}
