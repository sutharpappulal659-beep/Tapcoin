package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SpinPrepareResult
import com.example.data.TapCoinCatalog
import com.example.data.UserEntity
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SponsoredAdCard
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.RubyAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultCardElevated
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SpinWheelScreen(
    user: UserEntity,
    todayKey: String,
    onPrepareSpin: suspend () -> SpinPrepareResult,
    onCommitSpinWin: (Int) -> Unit,
    onWatchSpinAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWinCoins by remember { mutableStateOf<Int?>(null) }
    var confettiTrigger by remember { mutableIntStateOf(0) }

    val hasDailyFreeSpin = user.lastDailySpinDay != todayKey
    val totalSpinsAvailable = (if (hasDailyFreeSpin) 1 else 0) + user.bonusSpins
    val slices = TapCoinCatalog.spinSlices

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Golden Spin Wheel",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldBright
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Daily free spin — win 5 to 100 Coins!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasDailyFreeSpin) EmeraldContainer else GoldContainer,
                            border = BorderStroke(1.dp, if (hasDailyFreeSpin) EmeraldWin else GoldBorder)
                        ) {
                            Text(
                                text = if (hasDailyFreeSpin) "DAILY FREE SPIN READY" else "DAILY FREE SPIN USED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasDailyFreeSpin) EmeraldWin else GoldBright,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        if (user.bonusSpins > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldContainer,
                                border = BorderStroke(1.dp, GoldPrimary)
                            ) {
                                Text(
                                    text = "+${user.bonusSpins} BONUS SPIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Wheel Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = VaultCard),
                    border = BorderStroke(1.2.dp, GoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(292.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WheelCanvas(
                                rotationDegrees = rotation.value,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Top Pointer Triangle
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .size(34.dp)
                            ) {
                                val path = Path().apply {
                                    moveTo(size.width * 0.2f, 0f)
                                    lineTo(size.width * 0.8f, 0f)
                                    lineTo(size.width * 0.5f, size.height * 0.85f)
                                    close()
                                }
                                drawPath(path = path, color = GoldBright)
                                drawPath(
                                    path = path,
                                    color = ObsidianBg,
                                    style = Stroke(width = 3f)
                                )
                            }

                            // Center Hub
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(listOf(GoldBright, GoldDeep))
                                    )
                                    .border(3.dp, ObsidianBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = "Spin Hub",
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (lastWinCoins != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = EmeraldContainer,
                                border = BorderStroke(1.dp, EmeraldWin),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stars,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "JACKPOT! You won +${lastWinCoins ?: 0} Coins!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        GoldPrimaryButton(
                            text = when {
                                isSpinning -> "Spinning..."
                                totalSpinsAvailable > 0 -> "SPIN WHEEL ($totalSpinsAvailable Available)"
                                else -> "No Spins Left — Watch Ad Below"
                            },
                            enabled = !isSpinning && totalSpinsAvailable > 0,
                            onClick = {
                                if (isSpinning) return@GoldPrimaryButton
                                scope.launch {
                                    val prep = onPrepareSpin()
                                    if (prep.error != null) return@launch
                                    isSpinning = true
                                    lastWinCoins = null

                                    val sliceAngle = 360f / slices.size.toFloat()
                                    val targetMod = (360f - (prep.sliceIndex * sliceAngle) % 360f) % 360f
                                    val currentMod = ((rotation.value % 360f) + 360f) % 360f
                                    val delta = (targetMod - currentMod + 360f) % 360f
                                    val jitter = (Random.nextFloat() - 0.5f) * 18f
                                    val targetRotation = rotation.value + (4 * 360f) + delta + jitter

                                    rotation.animateTo(
                                        targetValue = targetRotation,
                                        animationSpec = tween(
                                            durationMillis = 1500,
                                            easing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1.0f)
                                        )
                                    )
                                    isSpinning = false
                                    lastWinCoins = prep.coinsWon
                                    confettiTrigger++
                                    onCommitSpinWin(prep.coinsWon)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "spin_wheel_button"
                        )
                    }
                }
            }

            // Ad Place #3: Spin Ad
            item {
                SponsoredAdCard(
                    badgeLabel = "SPIN AD",
                    title = "Watch Spin Ad for Bonus Spin",
                    subtitle = "Click demo ad for +10 Coins & +1 Extra Spin immediately",
                    ctaText = "+10 & SPIN",
                    testTag = "ad_spin_bonus",
                    onWatchClick = onWatchSpinAd
                )
            }
        }

        ConfettiOverlay(
            triggerKey = confettiTrigger,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun WheelCanvas(
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    val slices = TapCoinCatalog.spinSlices
    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val sliceColors = remember {
        listOf(
            Color(0xFF1E2336),
            Color(0xFFD68900),
            Color(0xFF143A2F),
            Color(0xFF9E2A43),
            Color(0xFF252B42),
            Color(0xFFF5A623),
            Color(0xFF164A3B),
            Color(0xFFB83350)
        )
    }
    val measuredLabels = remember(textMeasurer, slices) {
        slices.mapIndexed { index, slice ->
            val bgColor = sliceColors[index % sliceColors.size]
            val labelColor = if (bgColor == Color(0xFFF5A623) || bgColor == Color(0xFFD68900)) {
                ObsidianBg
            } else {
                GoldBright
            }
            textMeasurer.measure(
                text = slice.label,
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = labelColor
                )
            )
        }
    }

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val radius = diameter / 2f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val sliceAngle = 360f / slices.size.toFloat()

        // Outer gold rim
        drawCircle(
            color = GoldPrimary,
            radius = radius,
            center = center,
            style = Stroke(width = 10f)
        )

        rotate(degrees = rotationDegrees, pivot = center) {
            slices.forEachIndexed { index, _ ->
                val startAngle = -90f - (sliceAngle / 2f) + index * sliceAngle
                val bgColor = sliceColors[index % sliceColors.size]

                drawArc(
                    color = bgColor,
                    startAngle = startAngle,
                    sweepAngle = sliceAngle,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )

                drawArc(
                    color = GoldBright.copy(alpha = 0.45f),
                    startAngle = startAngle,
                    sweepAngle = sliceAngle,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.5f)
                )

                val midAngleDeg = startAngle + sliceAngle / 2f
                val midAngleRad = Math.toRadians(midAngleDeg.toDouble())
                val textRadius = radius * 0.64f
                val tx = center.x + (textRadius * cos(midAngleRad)).toFloat()
                val ty = center.y + (textRadius * sin(midAngleRad)).toFloat()

                val measured = measuredLabels[index]
                rotate(degrees = midAngleDeg + 90f, pivot = Offset(tx, ty)) {
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            tx - measured.size.width / 2f,
                            ty - measured.size.height / 2f
                        )
                    )
                }
            }
        }
    }
}
