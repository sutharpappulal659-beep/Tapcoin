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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TapCoinCatalog
import com.example.data.TaskDefinition
import com.example.data.TaskStateEntity
import com.example.data.UserEntity
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SponsoredAdCard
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
import com.example.ui.utils.ShareUtils

@Composable
fun TasksScreen(
    user: UserEntity,
    tasks: List<TaskStateEntity>,
    todayKey: String,
    showMiniGameDialog: Boolean,
    onOpenMiniGame: () -> Unit,
    onCloseMiniGame: () -> Unit,
    onCompleteTask: (taskId: String, stepDelta: Int) -> Unit,
    onWatchTaskAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val taskMap = remember(tasks) { tasks.associateBy { it.taskId } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Treasure Tasks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Complete daily missions and mini-games to grow your coin vault.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Ad Place #4: Task Ad
        item {
            SponsoredAdCard(
                badgeLabel = "TASK AD",
                title = "Task Boost Sponsored Ad",
                subtitle = "Click demo Task Ad to claim +10 Coins immediately",
                ctaText = "+10 COINS",
                testTag = "ad_task_boost",
                onWatchClick = onWatchTaskAd
            )
        }

        items(TapCoinCatalog.taskDefinitions, key = { it.id }) { def ->
            val state = taskMap[def.id]
            val progress = state?.progress ?: 0
            val completedCount = state?.completedCount ?: 0
            val doneToday = def.isDailyOnly && state?.lastCompletedDay == todayKey

            TaskCard(
                def = def,
                progress = progress,
                completedCount = completedCount,
                doneToday = doneToday,
                onActionClick = {
                    when (def.id) {
                        "share_app" -> {
                            ShareUtils.shareGeneric(
                                context = context,
                                message = ShareUtils.buildReferralMessage(user.referCode)
                            )
                            onCompleteTask(def.id, 1)
                        }
                        "invite_friend" -> {
                            ShareUtils.shareOnWhatsApp(
                                context = context,
                                message = ShareUtils.buildReferralMessage(user.referCode)
                            )
                            onCompleteTask(def.id, 1)
                        }
                        "play_game" -> {
                            onOpenMiniGame()
                        }
                        else -> {
                            onCompleteTask(def.id, 1)
                        }
                    }
                }
            )
        }
    }

    if (showMiniGameDialog) {
        val playState = taskMap["play_game"]
        val startProgress = playState?.progress ?: 0
        TreasureTapMiniGameDialog(
            initialTaps = startProgress,
            targetTaps = 5,
            onTapStep = {
                onCompleteTask("play_game", 1)
            },
            onDismiss = onCloseMiniGame
        )
    }
}

@Composable
private fun TaskCard(
    def: TaskDefinition,
    progress: Int,
    completedCount: Int,
    doneToday: Boolean,
    onActionClick: () -> Unit
) {
    val icon: ImageVector = when (def.id) {
        "watch_ad" -> Icons.Filled.PlayCircleFilled
        "daily_checkin" -> Icons.Filled.CalendarToday
        "share_app" -> Icons.Filled.Share
        "invite_friend" -> Icons.Filled.GroupAdd
        else -> Icons.Filled.SportsEsports
    }
    val accent: Color = when (def.id) {
        "watch_ad" -> GoldPrimary
        "daily_checkin" -> EmeraldWin
        "share_app" -> AmberGlow
        "invite_friend" -> GoldBright
        else -> RubyAccent
    }
    val fraction = if (doneToday) 1f else (progress.toFloat() / def.target.toFloat()).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VaultCard),
        border = BorderStroke(1.dp, if (doneToday) EmeraldWin.copy(alpha = 0.5f) else VaultOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${def.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = def.title,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = def.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (completedCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = VaultCardElevated,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Done ${completedCount}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = def.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = GoldContainer,
                    border = BorderStroke(1.dp, GoldBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "+${def.rewardCoins}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Text(
                            text = if (doneToday) "${def.target}/${def.target}" else "$progress/${def.target}",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (doneToday) EmeraldWin else GoldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = if (doneToday) EmeraldWin else GoldPrimary,
                        trackColor = VaultOutline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                GoldPrimaryButton(
                    text = when {
                        doneToday -> "Claimed"
                        def.id == "play_game" -> "Play"
                        else -> "Complete"
                    },
                    enabled = !doneToday,
                    onClick = onActionClick,
                    testTag = "task_complete_button_${def.id}"
                )
            }
        }
    }
}

@Composable
private fun TreasureTapMiniGameDialog(
    initialTaps: Int,
    targetTaps: Int,
    onTapStep: () -> Unit,
    onDismiss: () -> Unit
) {
    var localTaps by remember { mutableIntStateOf(initialTaps) }
    val finished = localTaps >= targetTaps

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VaultCard,
        titleContentColor = GoldBright,
        textContentColor = TextPrimary,
        title = {
            Text(
                text = "Tap the Golden Gem",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (finished) {
                        "Treasure unlocked! +30 Coins added to your vault."
                    } else {
                        "Tap the gem ${targetTaps - localTaps} more times to claim +30 Coins!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Surface(
                    onClick = {
                        if (!finished) {
                            localTaps++
                            onTapStep()
                        }
                    },
                    enabled = !finished,
                    shape = CircleShape,
                    color = if (finished) EmeraldContainer else GoldContainer,
                    border = BorderStroke(2.dp, if (finished) EmeraldWin else GoldPrimary),
                    modifier = Modifier
                        .size(110.dp)
                        .testTag("mini_game_gem_tap")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Diamond,
                            contentDescription = "Tap Golden Gem",
                            tint = if (finished) EmeraldWin else GoldBright,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (localTaps.toFloat() / targetTaps).coerceIn(0f, 1f) },
                    color = if (finished) EmeraldWin else GoldPrimary,
                    trackColor = VaultOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = "$localTaps / $targetTaps Gems",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("mini_game_close_button")
            ) {
                Text(
                    text = if (finished) "Collect & Close" else "Close",
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
