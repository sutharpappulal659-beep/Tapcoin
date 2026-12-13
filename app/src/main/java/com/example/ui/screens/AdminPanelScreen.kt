package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminWalletEntity
import com.example.data.AdminWalletTransactionEntity
import com.example.data.WithdrawRequestEntity
import com.example.ui.components.GoldPrimaryButton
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminPanelScreen(
    adminWallet: AdminWalletEntity,
    allWithdrawRequests: List<WithdrawRequestEntity>,
    adminTransactions: List<AdminWalletTransactionEntity>,
    onAddMoney: (amountRupees: Int, note: String) -> Unit,
    onApproveRequest: (Long) -> Unit,
    onRejectRequest: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddMoneyDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Pending, 1 = Processed, 2 = Owner History
    val dateFormatter = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.US) }

    val pendingRequests = remember(allWithdrawRequests) {
        allWithdrawRequests.filter { it.status == "PENDING" }
    }
    val processedRequests = remember(allWithdrawRequests) {
        allWithdrawRequests.filter { it.status != "PENDING" }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // My Wallet (Owner Wallet) Hero Card
        item(key = "owner_wallet_hero") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.4.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GoldContainer.copy(alpha = 0.5f))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = "My Wallet (Owner Wallet)",
                                tint = GoldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "MY WALLET (OWNER WALLET)",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                        Surface(
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldWin),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${pendingRequests.size} PENDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pendingRequests.isEmpty()) EmeraldWin else GoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Owner Wallet Balance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "₹${adminWallet.balanceRupees}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 36.sp,
                            color = GoldBright,
                            modifier = Modifier.testTag("admin_wallet_balance")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminSummaryChip(
                            label = "Total Received / Added",
                            value = "+₹${adminWallet.totalAddedRupees}",
                            accent = EmeraldWin,
                            testTag = "admin_total_added",
                            modifier = Modifier.weight(1f)
                        )
                        AdminSummaryChip(
                            label = "Sent to Users",
                            value = "-₹${adminWallet.totalPaidRupees}",
                            accent = RubyAccent,
                            testTag = "admin_total_paid",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    GoldPrimaryButton(
                        text = "Add Money to Owner Wallet",
                        onClick = { showAddMoneyDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "admin_add_money_button"
                    )
                }
            }
        }

        // Section Tabs: Pending / Processed / Owner History
        item(key = "owner_wallet_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VaultSurface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AdminTabPill(
                    title = "Pending (${pendingRequests.size})",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    testTag = "admin_tab_pending",
                    modifier = Modifier.weight(1f)
                )
                AdminTabPill(
                    title = "Processed (${processedRequests.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    testTag = "admin_tab_processed",
                    modifier = Modifier.weight(1f)
                )
                AdminTabPill(
                    title = "History (${adminTransactions.size})",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    testTag = "admin_tab_history",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (pendingRequests.isEmpty()) {
                    item(key = "admin_pending_empty") {
                        EmptyAdminCard(
                            title = "No Pending Withdraw Requests",
                            subtitle = "User UPI & Bank withdraw requests appear here for Owner approval."
                        )
                    }
                } else {
                    items(pendingRequests, key = { "pending_${it.id}" }) { req ->
                        PendingWithdrawCard(
                            req = req,
                            dateLabel = dateFormatter.format(Date(req.requestedAt)),
                            onApprove = { onApproveRequest(req.id) },
                            onReject = { onRejectRequest(req.id) }
                        )
                    }
                }
            }

            1 -> {
                if (processedRequests.isEmpty()) {
                    item(key = "admin_processed_empty") {
                        EmptyAdminCard(
                            title = "No Processed Requests Yet",
                            subtitle = "Approved payouts (sent from Owner Wallet) and Rejected requests show here."
                        )
                    }
                } else {
                    items(processedRequests, key = { "proc_${it.id}" }) { req ->
                        ProcessedWithdrawCard(
                            req = req,
                            dateLabel = dateFormatter.format(Date(req.processedAt ?: req.requestedAt))
                        )
                    }
                }
            }

            else -> {
                if (adminTransactions.isEmpty()) {
                    item(key = "admin_history_empty") {
                        EmptyAdminCard(
                            title = "No Owner Wallet History",
                            subtitle = "Incoming user deposits and payouts sent to users appear here."
                        )
                    }
                } else {
                    items(adminTransactions, key = { "atx_${it.id}" }) { tx ->
                        val isAdded = tx.amountRupees >= 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VaultCard,
                            border = BorderStroke(1.dp, VaultOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_tx_row_${tx.id}")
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
                                        .background(
                                            if (isAdded) EmeraldContainer else RubyAccent.copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isAdded) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                        contentDescription = tx.type,
                                        tint = if (isAdded) EmeraldWin else RubyAccent,
                                        modifier = Modifier.size(20.dp)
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
                                        text = "${if (isAdded) "Received / Added" else "Sent to User"} • ${dateFormatter.format(Date(tx.timestamp))}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted
                                    )
                                }
                                Text(
                                    text = if (isAdded) "+₹${tx.amountRupees}" else "-₹${-tx.amountRupees}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (isAdded) EmeraldWin else RubyAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMoneyDialog) {
        AddAdminMoneyDialog(
            onConfirm = { amount, note ->
                onAddMoney(amount, note)
                showAddMoneyDialog = false
            },
            onDismiss = { showAddMoneyDialog = false }
        )
    }
}

@Composable
private fun AdminSummaryChip(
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
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun AdminTabPill(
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
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ObsidianBg else TextSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PendingWithdrawCard(
    req: WithdrawRequestEntity,
    dateLabel: String,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VaultCard),
        border = BorderStroke(1.dp, GoldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_pending_card_${req.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = req.userName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = req.userEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Surface(
                    color = GoldContainer,
                    border = BorderStroke(1.dp, GoldPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "₹${req.amountRupees}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${req.payoutMethod}: ${req.payoutHandle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Requested: $dateLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, RubyAccent),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RubyAccent.copy(alpha = 0.12f),
                        contentColor = Color(0xFFFF8FA3)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_reject_button_${req.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Reject",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reject", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onApprove,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldWin,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_approve_button_${req.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Approve",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve & Send", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ProcessedWithdrawCard(
    req: WithdrawRequestEntity,
    dateLabel: String
) {
    val isApproved = req.status == "APPROVED" || req.status == "SUCCESS"
    val color = if (isApproved) EmeraldWin else RubyAccent
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VaultCard,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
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
                    text = "${req.userName} • ₹${req.amountRupees}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (isApproved) {
                        "Sent from Owner Wallet to ${req.payoutHandle}"
                    } else {
                        "${req.payoutHandle} • $dateLabel"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (isApproved) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
            Surface(
                color = if (isApproved) EmeraldContainer else RubyAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, color),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isApproved) "Approved" else "Rejected",
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyAdminCard(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VaultCard,
        border = BorderStroke(1.dp, VaultOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun AddAdminMoneyDialog(
    onConfirm: (amountRupees: Int, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by rememberSaveable { mutableStateOf("500") }
    var noteText by rememberSaveable { mutableStateOf("") }
    val presets = listOf(100, 500, 1000, 2000)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VaultCard,
        title = {
            Text(
                text = "Add Money to Owner Wallet",
                style = MaterialTheme.typography.headlineSmall,
                color = GoldBright
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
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
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = VaultOutline,
                        focusedLabelColor = GoldBright,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = VaultCardElevated.copy(alpha = 0.5f),
                        unfocusedContainerColor = VaultSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_add_money_amount_input")
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (Optional)") },
                    placeholder = { Text("e.g., UPI Top-up") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = VaultOutline,
                        focusedLabelColor = GoldBright,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = VaultCardElevated.copy(alpha = 0.5f),
                        unfocusedContainerColor = VaultSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_add_money_note_input")
                )
            }
        },
        confirmButton = {
            val amount = amountText.toIntOrNull() ?: 0
            GoldPrimaryButton(
                text = if (amount > 0) "Add ₹$amount" else "Add Money",
                enabled = amount > 0,
                onClick = { onConfirm(amount, noteText) },
                testTag = "admin_add_money_confirm_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
