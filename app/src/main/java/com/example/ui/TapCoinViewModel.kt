package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ActionResult
import com.example.data.AdminWalletEntity
import com.example.data.AdminWalletTransactionEntity
import com.example.data.CoinTransactionEntity
import com.example.data.FreeRewardItem
import com.example.data.RedeemedRewardEntity
import com.example.data.SessionStore
import com.example.data.SpinPrepareResult
import com.example.data.TapCoinDatabase
import com.example.data.TapCoinRepository
import com.example.data.TaskStateEntity
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import com.example.data.WithdrawRequestEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class TapCoinUiState(
    val isReady: Boolean = false,
    val currentUser: UserEntity? = null,
    val transactions: List<CoinTransactionEntity> = emptyList(),
    val walletTransactions: List<WalletTransactionEntity> = emptyList(),
    val tasks: List<TaskStateEntity> = emptyList(),
    val redeemedRewards: List<RedeemedRewardEntity> = emptyList(),
    val leaderboard: List<UserEntity> = emptyList(),
    val userWithdrawRequests: List<WithdrawRequestEntity> = emptyList(),
    val allWithdrawRequests: List<WithdrawRequestEntity> = emptyList(),
    val adminWallet: AdminWalletEntity = AdminWalletEntity(),
    val adminWalletTransactions: List<AdminWalletTransactionEntity> = emptyList(),
    val todayKey: String = ""
)

data class FeedbackBanner(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val isError: Boolean = false,
    val coinsDelta: Int = 0
)

class TapCoinViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TapCoinDatabase.getInstance(application)
    private val sessionStore = SessionStore(application)
    private val repository = TapCoinRepository(db.tapCoinDao(), sessionStore)

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private val _showMiniGameDialog = MutableStateFlow(false)
    val showMiniGameDialog: StateFlow<Boolean> = _showMiniGameDialog.asStateFlow()

    private val _isBootstrapped = MutableStateFlow(false)

    private val userFlowBundle = combine(
        repository.activeUser.catch { emit(null) },
        repository.activeTransactions.catch { emit(emptyList()) },
        repository.activeWalletTransactions.catch { emit(emptyList()) },
        repository.activeTasks.catch { emit(emptyList()) },
        repository.activeRedeemedRewards.catch { emit(emptyList()) }
    ) { user, txs, walletTxs, tasks, rewards ->
        UserFlowBundle(user, txs, walletTxs, tasks, rewards)
    }

    private val adminFlowBundle = combine(
        repository.top10Leaderboard.catch { emit(emptyList()) },
        repository.activeWithdrawRequests.catch { emit(emptyList()) },
        repository.allWithdrawRequests.catch { emit(emptyList()) },
        repository.adminWallet.catch { emit(null) },
        repository.adminWalletTransactions.catch { emit(emptyList()) }
    ) { leaderboard, userWithdraws, allWithdraws, adminWallet, adminTxs ->
        AdminFlowBundle(
            leaderboard = leaderboard,
            userWithdraws = userWithdraws,
            allWithdraws = allWithdraws,
            adminWallet = adminWallet ?: AdminWalletEntity(),
            adminTxs = adminTxs
        )
    }

    val uiState: StateFlow<TapCoinUiState> = combine(
        userFlowBundle,
        adminFlowBundle,
        _isBootstrapped
    ) { u, a, bootstrapped ->
        TapCoinUiState(
            isReady = bootstrapped,
            currentUser = u.user,
            transactions = u.txs,
            walletTransactions = u.walletTxs,
            tasks = u.tasks,
            redeemedRewards = u.rewards,
            leaderboard = a.leaderboard,
            userWithdrawRequests = a.userWithdraws,
            allWithdrawRequests = a.allWithdraws,
            adminWallet = a.adminWallet,
            adminWalletTransactions = a.adminTxs,
            todayKey = repository.todayKey()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TapCoinUiState(isReady = false)
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                withTimeoutOrNull(1200L) {
                    repository.ensureSeeded()
                    val savedEmail = repository.activeUserEmail.firstOrNull()
                    repository.validateSessionUser(savedEmail)
                }
            } catch (_: Exception) {
                // Never crash or hang startup on local storage errors
            } finally {
                _isBootstrapped.value = true
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun signUp(name: String, email: String, password: String, referCode: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            try {
                val res = withContext(Dispatchers.IO) {
                    repository.signUp(name, email, password, referCode)
                }
                when (res) {
                    is ActionResult.Success -> {
                        _feedback.value = FeedbackBanner(
                            message = res.message,
                            coinsDelta = res.coinsAdded
                        )
                    }
                    is ActionResult.Error -> {
                        _authError.value = res.message
                    }
                }
            } catch (e: Exception) {
                _authError.value = e.message ?: "Unable to create account right now. Please try again."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun login(email: String, password: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _authError.value = null
            try {
                val res = withContext(Dispatchers.IO) {
                    repository.login(email, password)
                }
                when (res) {
                    is ActionResult.Success -> {
                        _feedback.value = FeedbackBanner(message = res.message)
                    }
                    is ActionResult.Error -> {
                        _authError.value = res.message
                    }
                }
            } catch (e: Exception) {
                _authError.value = e.message ?: "Unable to login right now. Please try again."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.logout() }
            _feedback.value = null
        }
    }

    fun claimDailyReward() {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.claimDailyReward(email) }
    }

    fun tapTreasureChest() {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.tapTreasureChest(email) }
    }

    fun watchAd(adTitle: String, grantBonusSpin: Boolean = false) {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.watchAdReward(email, adTitle, grantBonusSpin) }
    }

    suspend fun prepareSpin(): SpinPrepareResult {
        val email = uiState.value.currentUser?.email
            ?: return SpinPrepareResult(0, 0, "Please log in first.")
        val result = withContext(Dispatchers.IO) {
            repository.prepareSpin(email)
        }
        if (result.error != null) {
            _feedback.value = FeedbackBanner(message = result.error, isError = true)
        }
        return result
    }

    fun commitSpinWin(coinsWon: Int) {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.commitSpinWin(email, coinsWon) }
    }

    fun completeTask(taskId: String, stepDelta: Int = 1) {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.progressOrCompleteTask(email, taskId, stepDelta) }
    }

    fun setMiniGameOpen(open: Boolean) {
        _showMiniGameDialog.value = open
    }

    fun redeemFreeReward(item: FreeRewardItem) {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.redeemFreeReward(email, item) }
    }

    fun convertCoinsToMoney(coinsToConvert: Int) {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.convertCoinsToMoney(email, coinsToConvert) }
    }

    fun addUserMoney(amountRupees: Int, paymentMethod: String) {
        val email = uiState.value.currentUser?.email ?: return
        runAction { repository.addUserMoney(email, amountRupees, paymentMethod) }
    }

    fun requestWithdraw(
        amountRupees: Int,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        ifscCode: String
    ) {
        val email = uiState.value.currentUser?.email ?: return
        runAction {
            repository.requestWithdraw(
                email = email,
                amountRupees = amountRupees,
                payoutMethod = payoutMethod,
                upiId = upiId,
                bankAccount = bankAccount,
                ifscCode = ifscCode
            )
        }
    }

    fun addAdminMoney(amountRupees: Int, note: String = "") {
        runAction { repository.addAdminMoney(amountRupees, note) }
    }

    fun approveWithdraw(requestId: Long) {
        runAction { repository.approveWithdrawRequest(requestId) }
    }

    fun rejectWithdraw(requestId: Long) {
        runAction { repository.rejectWithdrawRequest(requestId) }
    }

    fun showInfoBanner(message: String) {
        _feedback.value = FeedbackBanner(message = message)
    }

    private fun runAction(block: suspend () -> ActionResult) {
        viewModelScope.launch {
            val res = runCatching {
                withContext(Dispatchers.IO) { block() }
            }.getOrElse { e ->
                ActionResult.Error(e.message ?: "Action failed. Please try again.")
            }
            handleResult(res)
        }
    }

    private fun handleResult(res: ActionResult) {
        _feedback.value = when (res) {
            is ActionResult.Success -> FeedbackBanner(
                message = res.message,
                isError = false,
                coinsDelta = res.coinsAdded
            )
            is ActionResult.Error -> FeedbackBanner(
                message = res.message,
                isError = true
            )
        }
    }

    private data class UserFlowBundle(
        val user: UserEntity?,
        val txs: List<CoinTransactionEntity>,
        val walletTxs: List<WalletTransactionEntity>,
        val tasks: List<TaskStateEntity>,
        val rewards: List<RedeemedRewardEntity>
    )

    private data class AdminFlowBundle(
        val leaderboard: List<UserEntity>,
        val userWithdraws: List<WithdrawRequestEntity>,
        val allWithdraws: List<WithdrawRequestEntity>,
        val adminWallet: AdminWalletEntity,
        val adminTxs: List<AdminWalletTransactionEntity>
    )

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TapCoinViewModel(application) as T
                }
            }
    }
}
