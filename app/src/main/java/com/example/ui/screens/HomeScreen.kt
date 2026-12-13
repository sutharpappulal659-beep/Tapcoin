package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TapCoinCatalog
import com.example.data.UserEntity
import com.example.ui.components.DarkGoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SponsoredAdCard
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultOutline

@Composable
fun HomeScreen(
    user: UserEntity,
    todayKey: String,
    onClaimDailyReward: () -> Unit,
    onTapChest: () -> Unit,
    onNavigateSpin: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateRefer: () -> Unit,
    onNavigateWallet: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    onWatchHomeBannerAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dailyClaimed = user.lastDailyRewardDay == todayKey
    val tapsToday = if (user.lastChestTapDay == todayKey) user.chestTapsToday else 0
    val tapProgress = (tapsToday.toFloat() / TapCoinCatalog.CHEST_DAILY_TAP_LIMIT).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Treasure Chest Hero Card + Daily Reward Claim
        item(key = "home_chest") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.2.dp, GoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clickable(role = Role.Button, onClick = onTapChest)
                            .testTag("treasure_chest_image_tap")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_treasure_chest_1796286300875),
                            contentDescription = "Tap Treasure Chest for +5 Coins",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                        )
                        Surface(
                            color = GoldContainer,
                            border = BorderStroke(1.dp, GoldPrimary),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TouchApp,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "TAP +5 COINS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Royal Treasure Chest",
                                style = MaterialTheme.typography.headlineSmall,
                                color = GoldBright
                            )
                            Text(
                                text = "Tap chest for instant +5 Coins or claim +25 daily drop.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Chest Taps",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "$tapsToday / ${TapCoinCatalog.CHEST_DAILY_TAP_LIMIT}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { tapProgress },
                            color = GoldPrimary,
                            trackColor = VaultOutline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DarkGoldOutlinedButton(
                                text = if (tapsToday >= TapCoinCatalog.CHEST_DAILY_TAP_LIMIT) "Max Taps" else "Tap +5",
                                enabled = tapsToday < TapCoinCatalog.CHEST_DAILY_TAP_LIMIT,
                                onClick = onTapChest,
                                modifier = Modifier.weight(1f),
                                testTag = "home_tap_chest_button"
                            )
                            GoldPrimaryButton(
                                text = if (dailyClaimed) "Daily Claimed" else "Claim +25",
                                enabled = !dailyClaimed,
                                onClick = onClaimDailyReward,
                                modifier = Modifier.weight(1.3f),
                                testTag = "home_daily_reward_claim_button"
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Grid: Spin, Tasks, Refer, Wallet
        item(key = "home_quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Spin",
                        subtitle = "Win 5-100",
                        icon = Icons.Filled.Casino,
                        accent = GoldPrimary,
                        onClick = onNavigateSpin,
                        testTag = "home_quick_spin",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Tasks",
                        subtitle = "Earn Daily",
                        icon = Icons.Filled.TaskAlt,
                        accent = EmeraldWin,
                        onClick = onNavigateTasks,
                        testTag = "home_quick_tasks",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Refer",
                        subtitle = "+20 Each",
                        icon = Icons.Filled.GroupAdd,
                        accent = AmberGlow,
                        onClick = onNavigateRefer,
                        testTag = "home_quick_refer",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Wallet",
                        subtitle = "Withdraw",
                        icon = Icons.Filled.AccountBalanceWallet,
                        accent = RubyAccent,
                        onClick = onNavigateWallet,
                        testTag = "home_quick_wallet",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Ad Place #2: Rewarded Ad — Watch Ad to Earn
        item(key = "home_rewarded_ad") {
            SponsoredAdCard(
                badgeLabel = "REWARDED AD",
                title = "Watch Ad to Earn",
                subtitle = "Tap to watch a short rewarded demo ad (+10 Coins)",
                ctaText = "WATCH",
                testTag = "ad_rewarded_watch_to_earn",
                onWatchClick = onWatchRewardedAd
            )
        }

        // Ad Place #1: Home Banner Ad
        item(key = "home_banner_ad") {
            SponsoredAdCard(
                badgeLabel = "HOME BANNER AD",
                title = "Sponsor Showcase Banner",
                subtitle = "Demo banner slot — click to collect +10 Coins",
                ctaText = "+10",
                testTag = "ad_home_banner",
                onWatchClick = onWatchHomeBannerAd
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VaultCard),
        border = BorderStroke(1.dp, VaultOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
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
}
