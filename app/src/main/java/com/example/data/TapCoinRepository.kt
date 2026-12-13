package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

sealed interface ActionResult {
    data class Success(val message: String, val coinsAdded: Int = 0) : ActionResult
    data class Error(val message: String) : ActionResult
}

data class SpinPrepareResult(
    val sliceIndex: Int,
    val coinsWon: Int,
    val error: String? = null
)

class TapCoinRepository(
    private val dao: TapCoinDao,
    private val sessionStore: SessionStore
) {
    val activeUserEmail: Flow<String?> = sessionStore.activeUserEmail

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeUser: Flow<UserEntity?> = sessionStore.activeUserEmail
        .distinctUntilChanged()
        .flatMapLatest { email ->
            if (email.isNullOrBlank()) flowOf(null) else dao.observeUser(email)
        }
        .distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeTransactions: Flow<List<CoinTransactionEntity>> =
        sessionStore.activeUserEmail
            .distinctUntilChanged()
            .flatMapLatest { email ->
                if (email.isNullOrBlank()) flowOf(emptyList()) else dao.observeTransactions(email)
            }
            .distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeWalletTransactions: Flow<List<WalletTransactionEntity>> =
        sessionStore.activeUserEmail
            .distinctUntilChanged()
            .flatMapLatest { email ->
                if (email.isNullOrBlank()) flowOf(emptyList()) else dao.observeWalletTransactions(email)
            }
            .distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeTasks: Flow<List<TaskStateEntity>> =
        sessionStore.activeUserEmail
            .distinctUntilChanged()
            .flatMapLatest { email ->
                if (email.isNullOrBlank()) flowOf(emptyList()) else dao.observeTasks(email)
            }
            .distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeRedeemedRewards: Flow<List<RedeemedRewardEntity>> =
        sessionStore.activeUserEmail
            .distinctUntilChanged()
            .flatMapLatest { email ->
                if (email.isNullOrBlank()) flowOf(emptyList()) else dao.observeRedeemedRewards(email)
            }
            .distinctUntilChanged()

    val top10Leaderboard: Flow<List<UserEntity>> = dao.observeTop10Leaderboard().distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeWithdrawRequests: Flow<List<WithdrawRequestEntity>> =
        sessionStore.activeUserEmail
            .distinctUntilChanged()
            .flatMapLatest { email ->
                if (email.isNullOrBlank()) flowOf(emptyList()) else dao.observeUserWithdrawRequests(email)
            }
            .distinctUntilChanged()

    val allWithdrawRequests: Flow<List<WithdrawRequestEntity>> = dao.observeAllWithdrawRequests().distinctUntilChanged()
    val adminWallet: Flow<AdminWalletEntity?> = dao.observeAdminWallet().distinctUntilChanged()
    val adminWalletTransactions: Flow<List<AdminWalletTransactionEntity>> = dao.observeAdminWalletTransactions().distinctUntilChanged()

    fun todayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    @Volatile
    private var seededOnce = false

    suspend fun ensureSeeded() {
        if (seededOnce) return
        ensureAdminWalletSeeded()
        val count = runCatching { dao.getUserCount() }.getOrDefault(0)
        if (count > 0) {
            seededOnce = true
            return
        }

        val now = System.currentTimeMillis()
        val seedPass = hashPassword("tapcoin123")
        val seededUsers = listOf(
            UserEntity(
                email = "tc1005.master@tapcoin.app",
                name = "Aarav Treasure",
                passwordHash = seedPass,
                referCode = TapCoinCatalog.FEATURED_REFER_CODE,
                coins = 1450,
                totalReferrals = 12,
                referralEarnings = 240,
                createdAt = now - 900_000L
            ),
            UserEntity(
                email = "vikram.gold@tapcoin.app",
                name = "Vikram Gold",
                passwordHash = seedPass,
                referCode = "TC2041",
                coins = 1180,
                totalReferrals = 8,
                referralEarnings = 160,
                createdAt = now - 800_000L
            ),
            UserEntity(
                email = "ananya.crown@tapcoin.app",
                name = "Ananya Crown",
                passwordHash = seedPass,
                referCode = "TC3190",
                coins = 960,
                totalReferrals = 6,
                referralEarnings = 120,
                createdAt = now - 700_000L
            ),
            UserEntity(
                email = "rohan.vault@tapcoin.app",
                name = "Rohan Vault",
                passwordHash = seedPass,
                referCode = "TC4412",
                coins = 820,
                totalReferrals = 5,
                referralEarnings = 100,
                createdAt = now - 600_000L
            ),
            UserEntity(
                email = "priya.gem@tapcoin.app",
                name = "Priya Gem",
                passwordHash = seedPass,
                referCode = "TC5523",
                coins = 690,
                totalReferrals = 4,
                referralEarnings = 80,
                createdAt = now - 500_000L
            ),
            UserEntity(
                email = "kabir.spin@tapcoin.app",
                name = "Kabir Spin",
                passwordHash = seedPass,
                referCode = "TC6108",
                coins = 540,
                totalReferrals = 3,
                referralEarnings = 60,
                createdAt = now - 400_000L
            ),
            UserEntity(
                email = "meera.luck@tapcoin.app",
                name = "Meera Luck",
                passwordHash = seedPass,
                referCode = "TC7284",
                coins = 410,
                totalReferrals = 2,
                referralEarnings = 40,
                createdAt = now - 300_000L
            ),
            UserEntity(
                email = "arjun.quest@tapcoin.app",
                name = "Arjun Quest",
                passwordHash = seedPass,
                referCode = "TC8395",
                coins = 290,
                totalReferrals = 1,
                referralEarnings = 20,
                createdAt = now - 200_000L
            ),
            UserEntity(
                email = "diya.spark@tapcoin.app",
                name = "Diya Spark",
                passwordHash = seedPass,
                referCode = "TC9012",
                coins = 180,
                totalReferrals = 1,
                referralEarnings = 20,
                createdAt = now - 100_000L
            ),
            UserEntity(
                email = "neel.hunter@tapcoin.app",
                name = "Neel Hunter",
                passwordHash = seedPass,
                referCode = "TC9540",
                coins = 95,
                totalReferrals = 0,
                referralEarnings = 0,
                createdAt = now - 50_000L
            )
        )
        dao.insertSeedUsers(seededUsers)
        seededOnce = true
    }

    suspend fun signUp(
        nameInput: String,
        emailInput: String,
        passwordInput: String,
        referCodeInput: String
    ): ActionResult {
        ensureSeeded()
        val name = nameInput.trim()
        val email = emailInput.trim().lowercase(Locale.US)
        val referCodeUsed = referCodeInput.trim().uppercase(Locale.US)

        if (name.length < 2) return ActionResult.Error("Please enter your name (at least 2 characters).")
        if (!email.contains("@") || !email.contains(".")) {
            return ActionResult.Error("Please enter a valid email address.")
        }
        if (passwordInput.length < 4) {
            return ActionResult.Error("Password must be at least 4 characters.")
        }

        if (dao.getUserByEmail(email) != null) {
            return ActionResult.Error("An account with this email already exists. Please log in.")
        }

        var referrer: UserEntity? = null
        if (referCodeUsed.isNotEmpty()) {
            referrer = dao.getUserByReferCode(referCodeUsed)
            if (referrer == null) {
                return ActionResult.Error("Refer code \"$referCodeUsed\" not found. Try TC1005 or leave blank.")
            }
        }

        val myReferCode = generateUniqueReferCode()
        val startingCoins = if (referrer != null) TapCoinCatalog.REFERRAL_BONUS_COINS else 0

        val newUser = UserEntity(
            email = email,
            name = name,
            passwordHash = hashPassword(passwordInput),
            referCode = myReferCode,
            referredByCode = referrer?.referCode,
            coins = startingCoins
        )
        dao.insertUser(newUser)
        ensureTasksForUser(email)

        if (referrer != null) {
            val updatedReferrer = referrer.copy(
                coins = referrer.coins + TapCoinCatalog.REFERRAL_BONUS_COINS,
                totalReferrals = referrer.totalReferrals + 1,
                referralEarnings = referrer.referralEarnings + TapCoinCatalog.REFERRAL_BONUS_COINS
            )
            dao.updateUser(updatedReferrer)
            dao.insertTransaction(
                CoinTransactionEntity(
                    userEmail = referrer.email,
                    title = "Referral Bonus (Invited $name)",
                    category = "REFER",
                    amount = TapCoinCatalog.REFERRAL_BONUS_COINS
                )
            )
            dao.insertTransaction(
                CoinTransactionEntity(
                    userEmail = email,
                    title = "Welcome Referral Bonus (${referrer.referCode})",
                    category = "REFER",
                    amount = TapCoinCatalog.REFERRAL_BONUS_COINS
                )
            )
        }

        sessionStore.setActiveUserEmail(email)
        val msg = if (referrer != null) {
            "Welcome $name! You & ${referrer.name} (${referrer.referCode}) both got +20 Coins!"
        } else {
            "Welcome $name! Your refer code is $myReferCode."
        }
        return ActionResult.Success(msg, startingCoins)
    }

    suspend fun login(emailInput: String, passwordInput: String): ActionResult {
        ensureSeeded()
        val email = emailInput.trim().lowercase(Locale.US)
        if (email.isEmpty() || passwordInput.isEmpty()) {
            return ActionResult.Error("Please enter both email and password.")
        }
        val user = dao.getUserByEmail(email)
            ?: return ActionResult.Error("Account not found. Please sign up first.")
        if (user.passwordHash != hashPassword(passwordInput)) {
            return ActionResult.Error("Incorrect password. Please try again.")
        }
        ensureTasksForUser(email)
        sessionStore.setActiveUserEmail(email)
        return ActionResult.Success("Welcome back, ${user.name}!")
    }

    suspend fun logout() {
        sessionStore.setActiveUserEmail(null)
    }

    suspend fun ensureTasksForUser(email: String) {
        val initial = TapCoinCatalog.taskDefinitions.map { def ->
            TaskStateEntity(
                id = "${email}_${def.id}",
                userEmail = email,
                taskId = def.id,
                progress = 0,
                target = def.target,
                completedCount = 0,
                lastCompletedDay = null
            )
        }
        dao.insertInitialTasks(initial)
    }

    suspend fun claimDailyReward(email: String): ActionResult {
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        val today = todayKey()
        if (user.lastDailyRewardDay == today) {
            return ActionResult.Error("Daily treasure reward already claimed today! Come back tomorrow.")
        }
        val reward = TapCoinCatalog.DAILY_REWARD_COINS
        dao.updateUser(
            user.copy(
                coins = user.coins + reward,
                lastDailyRewardDay = today
            )
        )
        dao.insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = "Daily Treasure Reward",
                category = "REWARD",
                amount = reward
            )
        )
        return ActionResult.Success("Daily Treasure claimed! +$reward Coins", reward)
    }

    suspend fun tapTreasureChest(email: String): ActionResult {
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        val today = todayKey()
        val tapsToday = if (user.lastChestTapDay == today) user.chestTapsToday else 0
        if (tapsToday >= TapCoinCatalog.CHEST_DAILY_TAP_LIMIT) {
            return ActionResult.Error("Chest tap limit (${TapCoinCatalog.CHEST_DAILY_TAP_LIMIT}/day) reached! Watch an ad or spin to earn more.")
        }
        val reward = TapCoinCatalog.CHEST_TAP_COINS
        dao.applyTreasureTap(
            email = email,
            reward = reward,
            today = today,
            newTapsToday = tapsToday + 1,
            txTitle = "Treasure Chest Tap (${tapsToday + 1}/${TapCoinCatalog.CHEST_DAILY_TAP_LIMIT})"
        )
        return ActionResult.Success("+$reward Coins from Treasure Chest!", reward)
    }

    suspend fun watchAdReward(
        email: String,
        adTitle: String,
        grantBonusSpin: Boolean = false
    ): ActionResult {
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        val reward = TapCoinCatalog.AD_PLACE_COINS
        dao.updateUser(
            user.copy(
                coins = user.coins + reward,
                bonusSpins = if (grantBonusSpin) user.bonusSpins + 1 else user.bonusSpins
            )
        )
        dao.insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = adTitle,
                category = "AD",
                amount = reward
            )
        )
        val msg = if (grantBonusSpin) {
            "+$reward Coins & +1 Extra Spin unlocked!"
        } else {
            "+$reward Coins from $adTitle!"
        }
        return ActionResult.Success(msg, reward)
    }

    suspend fun prepareSpin(email: String): SpinPrepareResult {
        val user = dao.getUserByEmail(email)
            ?: return SpinPrepareResult(0, 0, "User not found.")
        val today = todayKey()
        val hasDailyFreeSpin = user.lastDailySpinDay != today

        if (!hasDailyFreeSpin && user.bonusSpins <= 0) {
            return SpinPrepareResult(
                0,
                0,
                "Daily free spin used! Watch the Spin Ad below for +10 Coins & an extra spin."
            )
        }

        val updatedUser = if (hasDailyFreeSpin) {
            user.copy(lastDailySpinDay = today)
        } else {
            user.copy(bonusSpins = (user.bonusSpins - 1).coerceAtLeast(0))
        }
        dao.updateUser(updatedUser)

        val totalWeight = TapCoinCatalog.spinSlices.sumOf { it.weight }
        var roll = Random.nextInt(totalWeight)
        var chosenIndex = 0
        for ((index, slice) in TapCoinCatalog.spinSlices.withIndex()) {
            roll -= slice.weight
            if (roll < 0) {
                chosenIndex = index
                break
            }
        }
        val coinsWon = TapCoinCatalog.spinSlices[chosenIndex].coins
        return SpinPrepareResult(sliceIndex = chosenIndex, coinsWon = coinsWon)
    }

    suspend fun commitSpinWin(email: String, coinsWon: Int): ActionResult {
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        dao.updateUser(user.copy(coins = user.coins + coinsWon))
        dao.insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = "Spin Wheel Jackpot",
                category = "SPIN",
                amount = coinsWon
            )
        )
        return ActionResult.Success("Spin Win! +$coinsWon Coins added!", coinsWon)
    }

    suspend fun progressOrCompleteTask(email: String, taskId: String, stepDelta: Int = 1): ActionResult {
        ensureTasksForUser(email)
        val def = TapCoinCatalog.taskDefinitions.find { it.id == taskId }
            ?: return ActionResult.Error("Task not found.")
        val stateId = "${email}_${taskId}"
        val current = dao.getTask(stateId) ?: TaskStateEntity(
            id = stateId,
            userEmail = email,
            taskId = taskId,
            progress = 0,
            target = def.target
        )
        val today = todayKey()

        if (def.isDailyOnly && current.lastCompletedDay == today) {
            return ActionResult.Error("${def.title} already completed today! Try again tomorrow.")
        }

        val nextProgress = (current.progress + stepDelta).coerceAtMost(def.target)
        if (nextProgress < def.target) {
            dao.upsertTask(current.copy(progress = nextProgress))
            return ActionResult.Success("Progress updated ($nextProgress/${def.target})")
        }

        // Complete task & award coins!
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        dao.updateUser(user.copy(coins = user.coins + def.rewardCoins))
        dao.insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = "Task: ${def.title}",
                category = "TASK",
                amount = def.rewardCoins
            )
        )

        val resetProgress = if (def.isDailyOnly) def.target else 0
        dao.upsertTask(
            current.copy(
                progress = resetProgress,
                completedCount = current.completedCount + 1,
                lastCompletedDay = today
            )
        )
        return ActionResult.Success(
            "${def.title} completed! +${def.rewardCoins} Coins",
            def.rewardCoins
        )
    }

    suspend fun redeemFreeReward(email: String, item: FreeRewardItem): ActionResult {
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        if (user.coins < item.costCoins) {
            val needed = item.costCoins - user.coins
            return ActionResult.Error("Need $needed more Coins to redeem ${item.title}.")
        }
        val voucherCode = "TC-${item.badgeTag.take(4)}-${Random.nextInt(1000, 9999)}"
        dao.updateUser(user.copy(coins = user.coins - item.costCoins))
        dao.insertRedeemedReward(
            RedeemedRewardEntity(
                userEmail = email,
                rewardId = item.id,
                title = item.title,
                costCoins = item.costCoins,
                voucherCode = voucherCode
            )
        )
        dao.insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = "Free Redeem: ${item.title}",
                category = "REDEEM",
                amount = -item.costCoins
            )
        )
        return ActionResult.Success("Redeemed ${item.title}! Code: $voucherCode")
    }

    suspend fun ensureAdminWalletSeeded(): AdminWalletEntity {
        val existing = dao.getAdminWallet()
        if (existing != null) return existing
        val initial = AdminWalletEntity(
            id = 1,
            balanceRupees = 500,
            totalAddedRupees = 500,
            totalPaidRupees = 0
        )
        dao.upsertAdminWallet(initial)
        dao.insertAdminWalletTransaction(
            AdminWalletTransactionEntity(
                type = "ADDED",
                title = "Initial Owner Wallet Balance",
                amountRupees = 500
            )
        )
        return initial
    }

    // Coin to Money: 1000 Coins = ₹10
    suspend fun convertCoinsToMoney(email: String, coinsToConvert: Int): ActionResult {
        if (coinsToConvert < TapCoinCatalog.COINS_PER_10_RS ||
            coinsToConvert % TapCoinCatalog.COINS_PER_10_RS != 0
        ) {
            return ActionResult.Error("Convert coins in multiples of 1000 Coins (1000 Coins = ₹10).")
        }
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        if (user.coins < coinsToConvert) {
            val needed = coinsToConvert - user.coins
            return ActionResult.Error("Need $needed more Coins to convert (1000 Coins = ₹10).")
        }
        val rupees = (coinsToConvert / TapCoinCatalog.COINS_PER_10_RS) * TapCoinCatalog.RUPEES_PER_1000_COINS
        dao.updateUser(
            user.copy(
                coins = user.coins - coinsToConvert,
                walletBalanceRupees = user.walletBalanceRupees + rupees,
                totalEarnedRupees = user.totalEarnedRupees + rupees
            )
        )
        dao.insertTransaction(
            CoinTransactionEntity(
                userEmail = email,
                title = "Converted to ₹$rupees Wallet Balance",
                category = "REDEEM",
                amount = -coinsToConvert
            )
        )
        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userEmail = email,
                title = "Converted $coinsToConvert Coins → ₹$rupees",
                method = "COIN_CONVERT",
                amountRupees = rupees
            )
        )
        return ActionResult.Success("Converted $coinsToConvert Coins → +₹$rupees added to Wallet!")
    }

    // User Add Money (UPI / PhonePe / Google Pay / Paytm) -> Credits User Balance & Owner Wallet
    suspend fun addUserMoney(
        email: String,
        amountRupees: Int,
        paymentMethod: String
    ): ActionResult {
        if (amountRupees <= 0) {
            return ActionResult.Error("Enter an amount greater than ₹0.")
        }
        val method = paymentMethod.trim().ifEmpty { "UPI" }
        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")

        dao.updateUser(
            user.copy(
                walletBalanceRupees = user.walletBalanceRupees + amountRupees
            )
        )
        dao.insertWalletTransaction(
            WalletTransactionEntity(
                userEmail = email,
                title = "Added Money via $method",
                method = method,
                amountRupees = amountRupees
            )
        )

        val ownerWallet = ensureAdminWalletSeeded()
        dao.upsertAdminWallet(
            ownerWallet.copy(
                balanceRupees = ownerWallet.balanceRupees + amountRupees,
                totalAddedRupees = ownerWallet.totalAddedRupees + amountRupees
            )
        )
        dao.insertAdminWalletTransaction(
            AdminWalletTransactionEntity(
                type = "ADDED",
                title = "Received from ${user.name} via $method",
                amountRupees = amountRupees
            )
        )
        return ActionResult.Success("+₹$amountRupees added via $method! Sent to Owner Wallet.")
    }

    suspend fun requestWithdraw(
        email: String,
        amountRupees: Int,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        ifscCode: String
    ): ActionResult {
        ensureAdminWalletSeeded()
        if (amountRupees < TapCoinCatalog.MIN_WITHDRAW_RUPEES) {
            return ActionResult.Error("Minimum withdraw is ₹${TapCoinCatalog.MIN_WITHDRAW_RUPEES}.")
        }

        val normalizedMethod = if (payoutMethod.equals("BANK", ignoreCase = true)) "BANK" else "UPI"
        val cleanUpi = upiId.trim()
        val cleanAcc = bankAccount.trim()
        val cleanIfsc = ifscCode.trim().uppercase(Locale.US)

        val payoutSummary = if (normalizedMethod == "UPI") {
            if (cleanUpi.isEmpty() || !cleanUpi.contains("@")) {
                return ActionResult.Error("Please enter a valid UPI ID (e.g., player@upi).")
            }
            cleanUpi
        } else {
            if (cleanAcc.length < 6) {
                return ActionResult.Error("Please enter a valid Bank Account number.")
            }
            if (cleanIfsc.length < 4) {
                return ActionResult.Error("Please enter a valid Bank IFSC code.")
            }
            "A/C $cleanAcc • IFSC $cleanIfsc"
        }

        val user = dao.getUserByEmail(email) ?: return ActionResult.Error("User not found.")
        val pendingAlready = dao.getUserPendingWithdrawRupees(email)
        val availableRupees = (user.walletBalanceRupees - pendingAlready).coerceAtLeast(0)
        if (availableRupees < amountRupees) {
            return ActionResult.Error(
                "Available balance is ₹$availableRupees (₹$pendingAlready pending). Add money or convert 1000 Coins = ₹10."
            )
        }

        dao.insertWithdrawRequest(
            WithdrawRequestEntity(
                userEmail = email,
                userName = user.name,
                coinsCost = amountRupees * TapCoinCatalog.COINS_PER_RUPEE,
                amountRupees = amountRupees,
                payoutMethod = normalizedMethod,
                payoutHandle = payoutSummary,
                bankAccount = cleanAcc,
                ifscCode = cleanIfsc,
                status = "PENDING"
            )
        )
        return ActionResult.Success(
            "Withdraw ₹$amountRupees sent to Owner Admin Panel (Pending). No money cut yet!"
        )
    }

    suspend fun addAdminMoney(amountRupees: Int, note: String = ""): ActionResult {
        if (amountRupees <= 0) {
            return ActionResult.Error("Enter an amount greater than ₹0.")
        }
        val wallet = ensureAdminWalletSeeded()
        val updated = wallet.copy(
            balanceRupees = wallet.balanceRupees + amountRupees,
            totalAddedRupees = wallet.totalAddedRupees + amountRupees
        )
        dao.upsertAdminWallet(updated)
        dao.insertAdminWalletTransaction(
            AdminWalletTransactionEntity(
                type = "ADDED",
                title = note.trim().ifEmpty { "Owner Added Funds" },
                amountRupees = amountRupees
            )
        )
        return ActionResult.Success("+₹$amountRupees added to My Wallet (Owner Wallet)!")
    }

    suspend fun approveWithdrawRequest(requestId: Long): ActionResult {
        val req = dao.getWithdrawRequestById(requestId)
            ?: return ActionResult.Error("Withdraw request not found.")
        if (req.status != "PENDING") {
            return ActionResult.Error("Request already processed (${req.status}).")
        }
        val wallet = ensureAdminWalletSeeded()
        if (wallet.balanceRupees < req.amountRupees) {
            return ActionResult.Error(
                "Insufficient Owner Wallet Balance (₹${wallet.balanceRupees}). Add Money to Owner Wallet first!"
            )
        }
        val user = dao.getUserByEmail(req.userEmail)
        if (user != null && user.walletBalanceRupees < req.amountRupees) {
            return ActionResult.Error(
                "User wallet balance (₹${user.walletBalanceRupees}) is lower than ₹${req.amountRupees}."
            )
        }

        // Deduct from Owner Wallet and mark Sent to User's UPI / Bank
        val updatedWallet = wallet.copy(
            balanceRupees = wallet.balanceRupees - req.amountRupees,
            totalPaidRupees = wallet.totalPaidRupees + req.amountRupees
        )
        dao.upsertAdminWallet(updatedWallet)
        dao.insertAdminWalletTransaction(
            AdminWalletTransactionEntity(
                type = "PAID",
                title = "Sent to ${req.userName} (${req.payoutHandle})",
                amountRupees = -req.amountRupees
            )
        )

        // Update Withdraw status to APPROVED
        dao.updateWithdrawRequest(
            req.copy(
                status = "APPROVED",
                processedAt = System.currentTimeMillis()
            )
        )

        // Deduct from User's Total Balance & log Wallet Transaction
        if (user != null) {
            dao.updateUser(
                user.copy(
                    walletBalanceRupees = (user.walletBalanceRupees - req.amountRupees).coerceAtLeast(0)
                )
            )
            dao.insertWalletTransaction(
                WalletTransactionEntity(
                    userEmail = user.email,
                    title = "Withdraw Approved • Sent to ${req.payoutHandle}",
                    method = req.payoutMethod,
                    amountRupees = -req.amountRupees
                )
            )
        }

        return ActionResult.Success(
            "Approved! ₹${req.amountRupees} sent from Owner Wallet to ${req.payoutHandle}."
        )
    }

    suspend fun rejectWithdrawRequest(requestId: Long): ActionResult {
        val req = dao.getWithdrawRequestById(requestId)
            ?: return ActionResult.Error("Withdraw request not found.")
        if (req.status != "PENDING") {
            return ActionResult.Error("Request already processed (${req.status}).")
        }

        dao.updateWithdrawRequest(
            req.copy(
                status = "REJECTED",
                processedAt = System.currentTimeMillis()
            )
        )
        return ActionResult.Success("Withdraw rejected. No money cut from Owner Wallet or User.")
    }

    suspend fun validateSessionUser(email: String?) {
        if (email.isNullOrBlank()) return
        val user = runCatching { dao.getUserByEmail(email) }.getOrNull()
        if (user == null) {
            sessionStore.setActiveUserEmail(null)
        }
    }

    private suspend fun generateUniqueReferCode(): String {
        repeat(20) {
            val code = "TC" + Random.nextInt(1000, 9999)
            if (dao.getUserByReferCode(code) == null) return code
        }
        return "TC" + (System.currentTimeMillis() % 9000 + 1000)
    }

    private fun hashPassword(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
