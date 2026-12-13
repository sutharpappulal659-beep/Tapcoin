package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoinTransactionEntity
import com.example.data.FreeRewardItem
import com.example.data.RedeemedRewardEntity
import com.example.data.TapCoinCatalog
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import com.example.data.WithdrawRequestEntity
import com.example.ui.components.DarkGoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultCardElevated
import com.example.ui.theme.VaultOutline
import com.example.ui.theme.VaultSurface
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    user: UserEntity,
    transactions: List<CoinTransactionEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    redeemedRewards: List<RedeemedRewardEntity>,
    withdrawRequests: List<WithdrawRequestEntity>,
    onConvertCoinsToMoney: (coinsToConvert: Int) -> Unit,
    onAddUserMoney: (amountRupees: Int, paymentMethod: String) -> Unit,
    onRedeemReward: (FreeRewardItem) -> Unit,
    onRequestWithdraw: (
        amountRupees: Int,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        ifscCode: String
    ) -> Unit,
    onOpenAdminPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showAddMoneyDialog by rememberSaveable { mutableStateOf(false) }
    var payoutMethod by rememberSaveable { mutableStateOf("UPI") } // UPI or BANK
    var withdrawAmountInput by rememberSaveable { mutableStateOf("10") }
    var upiIdInput by rememberSaveable { mutableStateOf("") }
    var bankAccountInput by rememberSaveable { mutableStateOf("") }
    var ifscInput by rememberSaveable { mutableStateOf("") }

    val pendingBalanceRupees = remember(withdrawRequests) {
        withdrawRequests.filter { it.status == "PENDING" }.sumOf { it.amountRupees }
    }
    val availableBalanceRupees = (user.walletBalanceRupees - pendingBalanceRupees).coerceAtLeast(0)
    val convertibleBundles = user.coins / TapCoinCatalog.COINS_PER_10_RS
    val maxConvertibleCoins = convertibleBundles * TapCoinCatalog.COINS_PER_10_RS
    val maxConvertibleRupees = convertibleBundles * TapCoinCatalog.RUPEES_PER_1000_COINS

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Wallet Overview: Total Balance, Pending Balance, Total Earned, Add Money & Withdraw buttons
        item(key = "wallet_overview_card") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.3.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GoldContainer.copy(alpha = 0.45f))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = "User Wallet",
                                tint = GoldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "MY WALLET",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                        Surface(
                            onClick = onOpenAdminPanel,
                            shape = RoundedCornerShape(50),
                            color = VaultCardElevated,
                            border = BorderStroke(1.dp, GoldBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_open_admin_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Owner Wallet",
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Owner Wallet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "Total Balance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "₹${user.walletBalanceRupees}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 36.sp,
                            color = GoldBright,
                            modifier = Modifier.testTag("wallet_total_balance")
                        )
                        Text(
                            text = "Available to withdraw: ₹$availableBalanceRupees • ${user.coins} Coins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    // Pending Balance & Total Earned Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletStatBox(
                            label = "Pending Balance",
                            value = "₹$pendingBalanceRupees",
                            accent = AmberGlow,
                            testTag = "wallet_pending_balance",
                            modifier = Modifier.weight(1f)
                        )
                        WalletStatBox(
                            label = "Total Earned",
                            value = "₹${user.totalEarnedRupees}",
                            accent = EmeraldWin,
                            testTag = "wallet_total_earned",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Primary Buttons: Add Money & Withdraw
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAddMoneyDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldWin,
                                contentColor = ObsidianBg
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_add_money_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = "Add Money",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Money", fontWeight = FontWeight.ExtraBold)
                        }
                        GoldPrimaryButton(
                            text = "Withdraw",
                            onClick = {
                                scope.launch {
                                    listState.animateScrollToItem(2)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "wallet_scroll_withdraw_button"
                        )
                    }
                }
            }
        }

        // 2. Coin to Money Converter Card (1000 Coins = ₹10)
        item(key = "wallet_coin_convert_card") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_coin_convert_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CurrencyExchange,
                                contentDescription = "Coin to Money",
                                tint = GoldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Coin to Money",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        Surface(
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldWin),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "1000 COINS = ₹10",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Coins",
                                tint = GoldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${user.coins} Coins",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = GoldBright,
                                modifier = Modifier.testTag("wallet_total_coins")
                            )
                        }
                        Text(
                            text = if (maxConvertibleRupees > 0) {
                                "Ready: ₹$maxConvertibleRupees"
                            } else {
                                "Need ${TapCoinCatalog.COINS_PER_10_RS - user.coins} more"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (maxConvertibleRupees > 0) EmeraldWin else TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoldPrimaryButton(
                            text = "Convert 1000 → ₹10",
                            enabled = user.coins >= TapCoinCatalog.COINS_PER_10_RS,
                            onClick = { onConvertCoinsToMoney(TapCoinCatalog.COINS_PER_10_RS) },
                            modifier = Modifier.weight(1.2f),
                            testTag = "wallet_convert_1000_button"
                        )
                        if (convertibleBundles > 1) {
                            DarkGoldOutlinedButton(
                                text = "All ₹$maxConvertibleRupees",
                                onClick = { onConvertCoinsToMoney(maxConvertibleCoins) },
                                modifier = Modifier.weight(0.8f),
                                testTag = "wallet_convert_all_button"
                            )
                        }
                    }
                }
            }
        }

        // 3. Withdraw Request Card (UPI ID or Bank Account + IFSC + Amount -> Owner Admin Panel)
        item(key = "wallet_withdraw_card") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.dp, GoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_withdraw_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = "Withdraw",
                            tint = GoldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Withdraw to UPI / Bank",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Text(
                        text = "Requests go to Owner Admin Panel. Money is sent from Owner Wallet once Approved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    // Payout Method Switch: UPI ID vs Bank Account + IFSC
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(VaultSurface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PayoutMethodTab(
                            title = "UPI ID",
                            selected = payoutMethod == "UPI",
                            onClick = { payoutMethod = "UPI" },
                            testTag = "withdraw_tab_upi",
                            modifier = Modifier.weight(1f)
                        )
                        PayoutMethodTab(
                            title = "Bank + IFSC",
                            selected = payoutMethod == "BANK",
                            onClick = { payoutMethod = "BANK" },
                            testTag = "withdraw_tab_bank",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Quick Rupee Amount Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TapCoinCatalog.withdrawRupeePresets.forEach { preset ->
                            val selected = withdrawAmountInput == preset.toString()
                            Surface(
                                onClick = { withdrawAmountInput = preset.toString() },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) GoldPrimary else VaultSurface,
                                border = BorderStroke(1.dp, if (selected) GoldPrimary else VaultOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("withdraw_preset_$preset")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "₹$preset",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) ObsidianBg else GoldBright
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = withdrawAmountInput,
                        onValueChange = { input ->
                            withdrawAmountInput = input.filter { it.isDigit() }
                        },
                        label = { Text("Withdraw Amount (₹ Min 10)") },
                        placeholder = { Text("10, 50, 100...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = walletFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_withdraw_amount_input")
                    )

                    if (payoutMethod == "UPI") {
                        OutlinedTextField(
                            value = upiIdInput,
                            onValueChange = { upiIdInput = it },
                            label = { Text("Your UPI ID") },
                            placeholder = { Text("e.g., name@okaxis / phone@ybl") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = walletFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_payout_handle_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = bankAccountInput,
                            onValueChange = { input ->
                                bankAccountInput = input.filter { it.isDigit() }
                            },
                            label = { Text("Bank Account Number") },
                            placeholder = { Text("Enter account number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = walletFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_bank_account_input")
                        )
                        OutlinedTextField(
                            value = ifscInput,
                            onValueChange = { ifscInput = it.uppercase() },
                            label = { Text("Bank IFSC Code") },
                            placeholder = { Text("e.g., SBIN0001234") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = walletFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_bank_ifsc_input")
                        )
                    }

                    val parsedRupees = withdrawAmountInput.toIntOrNull() ?: 0
                    GoldPrimaryButton(
                        text = if (parsedRupees > 0) "Withdraw ₹$parsedRupees" else "Submit Withdraw Request",
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onRequestWithdraw(
                                parsedRupees,
                                payoutMethod,
                                upiIdInput,
                                bankAccountInput,
                                ifscInput
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "wallet_withdraw_button"
                    )
                }
            }
        }

        // 4. Withdraw History (Pending / Approved / Rejected)
        item(key = "wallet_withdraw_history_header") {
            Text(
                text = "Withdraw History",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (withdrawRequests.isEmpty()) {
            item(key = "wallet_withdraw_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VaultCard,
                    border = BorderStroke(1.dp, VaultOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No withdraw requests yet. Submit a UPI or Bank request above!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(withdrawRequests, key = { "wr_${it.id}" }) { req ->
                val statusLabel = when (req.status) {
                    "APPROVED", "SUCCESS" -> "Approved"
                    "REJECTED" -> "Rejected"
                    else -> "Pending"
                }
                val statusColor = when (req.status) {
                    "APPROVED", "SUCCESS" -> EmeraldWin
                    "REJECTED" -> RubyAccent
                    else -> AmberGlow
                }
                val statusBg = when (req.status) {
                    "APPROVED", "SUCCESS" -> EmeraldContainer
                    "REJECTED" -> RubyAccent.copy(alpha = 0.16f)
                    else -> GoldContainer
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VaultCard,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_withdraw_row_${req.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (req.payoutMethod == "BANK") {
                                    Icons.Filled.AccountBalance
                                } else {
                                    Icons.Filled.Payments
                                },
                                contentDescription = req.payoutMethod,
                                tint = statusColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "₹${req.amountRupees} (${req.payoutMethod})",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = GoldBright
                            )
                            Text(
                                text = if (req.status == "APPROVED" || req.status == "SUCCESS") {
                                    "Sent to ${req.payoutHandle}"
                                } else {
                                    "To: ${req.payoutHandle}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = dateFormatter.format(Date(req.requestedAt)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Surface(
                            color = statusBg,
                            border = BorderStroke(1.dp, statusColor),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Wallet Money History
        if (walletTransactions.isNotEmpty()) {
            item(key = "wallet_money_history_header") {
                Text(
                    text = "Wallet Money History",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
            items(walletTransactions, key = { "wt_${it.id}" }) { tx ->
                val isCredit = tx.amountRupees >= 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VaultCard,
                    border = BorderStroke(1.dp, VaultOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isCredit) EmeraldContainer else RubyAccent.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                contentDescription = tx.method,
                                tint = if (isCredit) EmeraldWin else RubyAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = dateFormatter.format(Date(tx.timestamp)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = if (isCredit) "+₹${tx.amountRupees}" else "-₹${-tx.amountRupees}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (isCredit) EmeraldWin else RubyAccent
                        )
                    }
                }
            }
        }

        // 6. Free Rewards Redeem Section
        item(key = "free_rewards_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Redeem,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Free Rewards Redeem (No Payment)",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        items(TapCoinCatalog.freeRewards, key = { it.id }) { reward ->
            val canAfford = user.coins >= reward.costCoins
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.dp, if (canAfford) GoldBorder else VaultOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reward_card_${reward.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GoldContainer)
                            .border(1.dp, GoldBorder, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = reward.title,
                            tint = GoldBright,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reward.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = reward.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${reward.costCoins} Coins • Free",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    GoldPrimaryButton(
                        text = "Redeem",
                        enabled = canAfford,
                        onClick = { onRedeemReward(reward) },
                        testTag = "redeem_button_${reward.id}"
                    )
                }
            }
        }

        if (redeemedRewards.isNotEmpty()) {
            item(key = "unlocked_rewards_header") {
                Text(
                    text = "My Unlocked Free Rewards",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
            items(redeemedRewards, key = { "rw_${it.id}" }) { redeemed ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = EmeraldWin,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = redeemed.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Code: ${redeemed.voucherCode}",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = GoldBright
                            )
                        }
                    }
                }
            }
        }

        // 7. Coin History
        item(key = "coin_history_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Coin History",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        if (transactions.isEmpty()) {
            item(key = "coin_history_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VaultCard,
                    border = BorderStroke(1.dp, VaultOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No coin activity yet. Tap the Treasure Chest, Spin the Wheel, or complete Tasks!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(transactions, key = { "tx_${it.id}" }) { tx ->
                val isPositive = tx.amount >= 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VaultCard,
                    border = BorderStroke(1.dp, VaultOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${tx.category} • ${dateFormatter.format(Date(tx.timestamp))}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = if (isPositive) "+${tx.amount}" else "${tx.amount}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (isPositive) EmeraldWin else RubyAccent
                        )
                    }
                }
            }
        }
    }

    if (showAddMoneyDialog) {
        AddUserMoneyDialog(
            onConfirm = { amount, method ->
                onAddUserMoney(amount, method)
                showAddMoneyDialog = false
            },
            onDismiss = { showAddMoneyDialog = false }
        )
    }
}

@Composable
private fun WalletStatBox(
    label: String,
    value: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VaultSurface,
        border = BorderStroke(1.dp, VaultOutline),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun PayoutMethodTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) GoldPrimary else Color.Transparent,
        modifier = modifier
            .height(44.dp)
            .minimumInteractiveComponentSize()
            .semantics { role = Role.Tab }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsidianBg else TextSecondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AddUserMoneyDialog(
    onConfirm: (amountRupees: Int, paymentMethod: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMethod by rememberSaveable { mutableStateOf("UPI") }
    var amountText by rememberSaveable { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VaultCard,
        title = {
            Text(
                text = "Add Money to Wallet",
                style = MaterialTheme.typography.headlineSmall,
                color = GoldBright
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Select payment method (money goes to Owner Wallet and credits your Total Balance):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                // Payment Methods: UPI, PhonePe, Google Pay, Paytm (2x2 clean grid)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TapCoinCatalog.paymentMethods.take(2).forEach { method ->
                            PaymentMethodChip(
                                method = method,
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TapCoinCatalog.paymentMethods.drop(2).forEach { method ->
                            PaymentMethodChip(
                                method = method,
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Amount Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TapCoinCatalog.addMoneyPresets.forEach { preset ->
                        val selected = amountText == preset.toString()
                        Surface(
                            onClick = { amountText = preset.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GoldPrimary else VaultSurface,
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else VaultOutline),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "₹$preset",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ObsidianBg else GoldBright
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = walletFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_add_money_amount_input")
                )
            }
        },
        confirmButton = {
            val amount = amountText.toIntOrNull() ?: 0
            GoldPrimaryButton(
                text = if (amount > 0) "Pay ₹$amount ($selectedMethod)" else "Add Money",
                enabled = amount > 0,
                onClick = { onConfirm(amount, selectedMethod) },
                testTag = "user_add_money_confirm_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun PaymentMethodChip(
    method: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldContainer else VaultSurface,
        border = BorderStroke(1.2.dp, if (selected) EmeraldWin else VaultOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("payment_method_${method.lowercase().replace(" ", "_")}")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = method,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) EmeraldWin else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun walletFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldPrimary,
    unfocusedBorderColor = VaultOutline,
    focusedLabelColor = GoldBright,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = VaultCardElevated.copy(alpha = 0.5f),
    unfocusedContainerColor = VaultSurface,
    cursorColor = GoldPrimary
)
