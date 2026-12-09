package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.UnityAdsController
import com.example.data.model.AppSettings
import com.example.data.model.DailyBonusState
import com.example.ui.theme.AmberPending
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaInkMuted
import com.example.ui.theme.ArenaLightBorder
import com.example.ui.theme.ArenaLightSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaPurpleDeep
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.LudoEntryGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WalletTealDark
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DailyCheckInStreakCard(
    settings: AppSettings,
    dailyBonusState: DailyBonusState?,
    isBusy: Boolean,
    darkTheme: Boolean,
    onClaimCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!settings.hasDailyStreakEnabled) return

    val nowMs = System.currentTimeMillis()
    val canCheckIn = dailyBonusState?.canCheckInNow(nowMs) ?: true
    val nextDay = dailyBonusState?.nextStreakDay(nowMs) ?: 1L
    val rawCompletedDays = dailyBonusState?.displayedCompletedDays(nowMs) ?: 0L
    val completedDays = if (canCheckIn && nextDay == 1L) 0L else rawCompletedDays
    val nextReward = settings.streakRewardForDay(nextDay)
    val totalWeeklyPool = (1L..7L).sumOf { settings.streakRewardForDay(it) }
    val totalEarned = dailyBonusState?.totalStreakEarnings ?: 0L

    val cardColor = if (darkTheme) ArenaSlateDark else ArenaLightSurface
    val borderColor = if (canCheckIn) {
        CoinGold.copy(alpha = if (darkTheme) 0.75f else 0.8f)
    } else if (darkTheme) {
        ArenaSlateBorder
    } else {
        ArenaLightBorder
    }
    val titleColor = if (darkTheme) TextPrimary else ArenaInkDark
    val subtitleColor = if (darkTheme) TextSecondary else ArenaInkMuted
    val pillDefaultBg = if (darkTheme) ArenaObsidian else ArenaWhiteCard

    Surface(
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_streak_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(BlazeOrange.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "Daily Check-in Streak",
                        tint = BlazeOrange,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "7-Day Check-in Streak",
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            color = CoinGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "₹$totalWeeklyPool/WK",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (darkTheme) CoinGold else ArenaInkDark,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (totalEarned > 0L) {
                            "Day $completedDays / 7 active • Total Streak Earned: ₹$totalEarned Bonus"
                        } else {
                            "Check in daily for Ludo & Match Bonus • Day 7 Mega ₹${settings.dailyStreakDay7Reward}!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                (1L..7L).forEach { day ->
                    val reward = settings.streakRewardForDay(day)
                    val isDone = day <= completedDays
                    val isTodayTarget = canCheckIn && day == nextDay
                    val isDay7 = day == 7L

                    val pillBg = when {
                        isDone -> EmeraldWin.copy(alpha = if (darkTheme) 0.2f else 0.14f)
                        isTodayTarget -> BlazeOrange.copy(alpha = if (darkTheme) 0.24f else 0.14f)
                        isDay7 -> CoinGold.copy(alpha = if (darkTheme) 0.14f else 0.18f)
                        else -> pillDefaultBg
                    }
                    val pillBorder = when {
                        isDone -> EmeraldWin
                        isTodayTarget -> BlazeOrange
                        isDay7 -> CoinGold.copy(alpha = 0.75f)
                        else -> if (darkTheme) ArenaSlateBorder else ArenaLightBorder
                    }

                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (isTodayTarget || isDone) 1.4.dp else 1.dp, pillBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (isDay7) "D7" else "D$day",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isDone -> EmeraldWin
                                    isTodayTarget -> BlazeOrange
                                    isDay7 -> if (darkTheme) CoinGold else ArenaInkDark
                                    else -> subtitleColor
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Day $day Claimed",
                                    tint = EmeraldWin,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else if (isDay7) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Day 7 Mega Bonus",
                                    tint = CoinGold,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Text(
                                    text = "🪙",
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = "₹$reward",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isDone -> EmeraldWin
                                    isTodayTarget -> titleColor
                                    isDay7 -> if (darkTheme) CoinGold else ArenaInkDark
                                    else -> subtitleColor
                                },
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (canCheckIn) {
                Button(
                    onClick = onClaimCheckIn,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (nextDay == 7L) CoinGold else BlazeOrange,
                        contentColor = if (nextDay == 7L) ArenaInkDark else ArenaWhiteCard
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("claim_daily_streak_button")
                ) {
                    Text(
                        text = when {
                            isBusy -> "CLAIMING DAY $nextDay BONUS..."
                            nextDay == 7L -> "⭐ CLAIM DAY 7 MEGA BONUS • +₹$nextReward"
                            else -> "🔥 CLAIM DAY $nextDay • +₹$nextReward BONUS"
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
                val countdown = formatDurationShort(dailyBonusState?.millisUntilNextCheckIn(nowMs) ?: 0L)
                Surface(
                    color = EmeraldWin.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_streak_claimed_banner")
                ) {
                    Text(
                        text = "✓ Day $completedDays Claimed! Next check-in unlocks in $countdown",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldWin,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SpinWheelPromoCard(
    settings: AppSettings,
    dailyBonusState: DailyBonusState?,
    isBusy: Boolean,
    darkTheme: Boolean,
    onOpenWheel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!settings.hasSpinEnabled) return

    val nowMs = System.currentTimeMillis()
    val freeUsed = dailyBonusState?.effectiveFreeSpinsToday(nowMs) ?: 0L
    val freeLeft = (settings.dailyFreeSpins - freeUsed).coerceAtLeast(0L)
    val adsAvailable = settings.adsEnabled && settings.unityGameId.isNotBlank() && settings.dailyAdSpins > 0L
    val adUsed = dailyBonusState?.effectiveAdSpinsToday(nowMs) ?: 0L
    val adLeft = if (adsAvailable) (settings.dailyAdSpins - adUsed).coerceAtLeast(0L) else 0L
    val totalSpinsLeft = freeLeft + adLeft

    val cardColor = if (darkTheme) ArenaSlateDark else ArenaLightSurface
    val borderColor = if (totalSpinsLeft > 0L) {
        ContestPurple.copy(alpha = if (darkTheme) 0.85f else 0.55f)
    } else if (darkTheme) {
        ArenaSlateBorder
    } else {
        ArenaLightBorder
    }
    val titleColor = if (darkTheme) TextPrimary else ArenaInkDark
    val subtitleColor = if (darkTheme) TextSecondary else ArenaInkMuted

    Surface(
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("spin_wheel_promo_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ContestPurple.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Casino,
                    contentDescription = "Lucky Spin Wheel",
                    tint = if (darkTheme) CoinGold else ContestPurple,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Lucky Spin & Win",
                        style = MaterialTheme.typography.titleSmall,
                        color = titleColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = CoinGold.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "UP TO ₹${settings.spinMaxReward}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (darkTheme) CoinGold else ArenaInkDark,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val detailText = when {
                    totalSpinsLeft > 0L && adsAvailable ->
                        "$freeLeft Free + $adLeft Ad Spins left today • Instant Bonus"
                    totalSpinsLeft > 0L ->
                        "$freeLeft Free Spin left today • Instant Wallet Bonus"
                    else -> {
                        val resetIn = formatDurationShort(dailyBonusState?.millisUntilSpinReset(nowMs) ?: 0L)
                        "All spins used today • Next reset in $resetIn"
                    }
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onOpenWheel,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (totalSpinsLeft > 0L) ContestPurple else ArenaSlateSurface,
                    contentColor = ArenaWhiteCard
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_spin_wheel_button")
            ) {
                Text(
                    text = if (totalSpinsLeft > 0L) "SPIN ($totalSpinsLeft)" else "WHEEL",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun LuckySpinWheelDialog(
    settings: AppSettings,
    dailyBonusState: DailyBonusState?,
    isBusy: Boolean,
    onClaimSpinReward: (prizeAmount: Long, isAdSpin: Boolean) -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prizes = remember(settings.spinMaxReward) { settings.spinWheelPrizes() }
    val wedgeColors = remember {
        listOf(
            BlazeOrange,
            ContestPurple,
            EmeraldWin,
            CoinGold,
            WalletTealDark,
            AmberPending,
            ArenaPurpleDeep,
            LudoEntryGreen
        )
    }

    val isRewardedReady by UnityAdsController.isRewardedReady.collectAsStateWithLifecycle()
    val rotationAnim = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWonPrize by remember { mutableLongStateOf(0L) }

    val nowMs = System.currentTimeMillis()
    val freeUsed = dailyBonusState?.effectiveFreeSpinsToday(nowMs) ?: 0L
    val freeLeft = (settings.dailyFreeSpins - freeUsed).coerceAtLeast(0L)
    val adsAvailable = settings.adsEnabled && settings.unityGameId.isNotBlank() && settings.dailyAdSpins > 0L
    val adUsed = dailyBonusState?.effectiveAdSpinsToday(nowMs) ?: 0L
    val adLeft = if (adsAvailable) (settings.dailyAdSpins - adUsed).coerceAtLeast(0L) else 0L
    val totalSpinsEarned = dailyBonusState?.totalSpinEarnings ?: 0L

    fun launchWheelSpin(isAdSpin: Boolean) {
        if (isSpinning || isBusy) return
        val chosenIdx = pickWeightedSpinIndex(prizes.size)
        val wonPrize = prizes[chosenIdx]
        isSpinning = true
        lastWonPrize = 0L
        scope.launch {
            try {
                val sweep = 360f / prizes.size.toFloat()
                val wedgeCenterAngle = chosenIdx * sweep + sweep / 2f
                val targetMod = ((270f - wedgeCenterAngle) % 360f + 360f) % 360f
                val currentRot = rotationAnim.value
                val currentMod = ((currentRot % 360f) + 360f) % 360f
                val deltaMod = ((targetMod - currentMod) + 360f) % 360f
                val jitter = (Random.nextFloat() - 0.5f) * 14f
                val destination = currentRot + 360f * 6f + deltaMod + jitter
                rotationAnim.animateTo(
                    targetValue = destination,
                    animationSpec = tween(durationMillis = 3200, easing = FastOutSlowInEasing)
                )
                lastWonPrize = wonPrize
                onClaimSpinReward(wonPrize, isAdSpin)
            } finally {
                isSpinning = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSpinning) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ArenaSlateDark,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, CoinGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 420.dp)
                .testTag("lucky_spin_wheel_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎡 Lucky Spin & Win",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (totalSpinsEarned > 0L) {
                                "Win ₹1 to ₹${settings.spinMaxReward} Bonus • Spin Total: ₹$totalSpinsEarned"
                            } else {
                                "Win ₹1 to ₹${settings.spinMaxReward} Bonus for Ludo & Matches"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { if (!isSpinning) onDismiss() },
                        enabled = !isSpinning,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_spin_wheel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Spin Wheel",
                            tint = TextSecondary
                        )
                    }
                }

                // Spin Wheel Canvas with Top Pointer
                Box(
                    modifier = Modifier
                        .size(264.dp)
                        .testTag("spin_wheel_canvas"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerRadius = (minOf(size.width, size.height) / 2f) - 10.dp.toPx()
                        val wheelTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                        val wheelSize = Size(outerRadius * 2f, outerRadius * 2f)
                        val sweep = 360f / prizes.size.toFloat()

                        // Outer Gold Rim
                        drawCircle(
                            color = CoinGold,
                            radius = outerRadius + 6.dp.toPx(),
                            center = center
                        )

                        // Rotating Wedges + Prize Labels
                        rotate(degrees = rotationAnim.value, pivot = center) {
                            prizes.forEachIndexed { idx, prize ->
                                val startAngle = idx * sweep
                                val sliceColor = wedgeColors[idx % wedgeColors.size]
                                drawArc(
                                    color = sliceColor,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = wheelTopLeft,
                                    size = wheelSize
                                )
                                drawArc(
                                    color = ArenaObsidian.copy(alpha = 0.55f),
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = wheelTopLeft,
                                    size = wheelSize,
                                    style = Stroke(width = 2.dp.toPx())
                                )

                                val midAngleDeg = startAngle + sweep / 2f
                                val midAngleRad = Math.toRadians(midAngleDeg.toDouble())
                                val labelRadius = outerRadius * 0.64f
                                val lx = center.x + (labelRadius * cos(midAngleRad)).toFloat()
                                val ly = center.y + (labelRadius * sin(midAngleRad)).toFloat()
                                val textColor = if (sliceColor == CoinGold) ArenaInkDark else Color.White

                                val paint = Paint().apply {
                                    color = textColor.toArgb()
                                    textSize = 16.sp.toPx()
                                    textAlign = Paint.Align.CENTER
                                    typeface = Typeface.DEFAULT_BOLD
                                    isAntiAlias = true
                                }
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.translate(lx, ly)
                                drawContext.canvas.nativeCanvas.rotate(midAngleDeg + 90f)
                                val yOffset = -(paint.descent() + paint.ascent()) / 2f
                                drawContext.canvas.nativeCanvas.drawText("₹$prize", 0f, yOffset, paint)
                                drawContext.canvas.nativeCanvas.restore()
                            }
                        }

                        // Decorative Pegs Around Rim
                        val pegCount = 16
                        val pegRingRadius = outerRadius + 2.5.dp.toPx()
                        for (p in 0 until pegCount) {
                            val angleRad = Math.toRadians((p * (360.0 / pegCount)))
                            val px = center.x + (pegRingRadius * cos(angleRad)).toFloat()
                            val py = center.y + (pegRingRadius * sin(angleRad)).toFloat()
                            drawCircle(
                                color = if (p % 2 == 0) ArenaWhiteCard else BlazeOrange,
                                radius = 2.6.dp.toPx(),
                                center = Offset(px, py)
                            )
                        }

                        // Center Hub
                        drawCircle(
                            color = ArenaObsidian,
                            radius = 28.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = CoinGold,
                            radius = 28.dp.toPx(),
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        val hubPaint = Paint().apply {
                            color = CoinGold.toArgb()
                            textSize = 13.sp.toPx()
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.DEFAULT_BOLD
                            isAntiAlias = true
                        }
                        val hubOffset = -(hubPaint.descent() + hubPaint.ascent()) / 2f
                        drawContext.canvas.nativeCanvas.drawText("WIN", center.x, center.y + hubOffset, hubPaint)

                        // Top Pointer Arrow (pointing down at 270 deg)
                        val pointerPath = Path().apply {
                            moveTo(center.x - 13.dp.toPx(), center.y - outerRadius - 12.dp.toPx())
                            lineTo(center.x + 13.dp.toPx(), center.y - outerRadius - 12.dp.toPx())
                            lineTo(center.x, center.y - outerRadius + 10.dp.toPx())
                            close()
                        }
                        drawPath(path = pointerPath, color = BlazeOrange)
                        drawPath(
                            path = pointerPath,
                            color = ArenaWhiteCard,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                if (lastWonPrize > 0L) {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, EmeraldWin),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spin_win_result_banner")
                    ) {
                        Text(
                            text = "🎉 Congratulations! +₹$lastWonPrize Bonus credited to your wallet!",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Spin Action Buttons
                if (settings.dailyFreeSpins > 0L) {
                    Button(
                        onClick = {
                            if (!hasInternetConnection(context)) {
                                onFeedback("Turn on internet to spin the wheel.")
                            } else {
                                launchWheelSpin(isAdSpin = false)
                            }
                        },
                        enabled = freeLeft > 0L && !isSpinning && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldWin,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("spin_free_button")
                    ) {
                        Text(
                            text = when {
                                isSpinning -> "SPINNING THE WHEEL..."
                                isBusy -> "CREDITING BONUS..."
                                freeLeft > 0L -> "🎁 FREE SPIN ($freeLeft LEFT TODAY)"
                                else -> "✓ DAILY FREE SPIN USED"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (adsAvailable) {
                    Button(
                        onClick = {
                            if (!hasInternetConnection(context)) {
                                onFeedback("Turn on internet to watch a rewarded ad for an extra spin.")
                            } else {
                                UnityAdsController.showRewardedForEarn(
                                    context = context,
                                    settings = settings,
                                    onCompleted = { launchWheelSpin(isAdSpin = true) },
                                    onMessage = onFeedback
                                )
                            }
                        },
                        enabled = adLeft > 0L && !isSpinning && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlazeOrange,
                            contentColor = ArenaWhiteCard
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("spin_ad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                adLeft <= 0L -> "✓ ALL EXTRA AD SPINS USED TODAY"
                                isRewardedReady -> "WATCH AD & SPIN ($adLeft LEFT)"
                                else -> "LOAD AD & SPIN ($adLeft LEFT)"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (freeLeft == 0L && adLeft == 0L) {
                    val resetText = formatDurationShort(dailyBonusState?.millisUntilSpinReset(nowMs) ?: 0L)
                    Text(
                        text = "Next spins unlock in $resetText",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoinGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = { if (!isSpinning) onDismiss() },
                    enabled = !isSpinning,
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                ) {
                    Text("Close", color = TextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun pickWeightedSpinIndex(wedgeCount: Int): Int {
    val defaultWeights = listOf(30, 22, 20, 12, 8, 5, 2, 1)
    val weights = List(wedgeCount) { idx -> defaultWeights.getOrElse(idx) { 10 } }
    val total = weights.sum().coerceAtLeast(1)
    var roll = Random.nextInt(total)
    weights.forEachIndexed { idx, w ->
        if (roll < w) return idx
        roll -= w
    }
    return 0
}

private fun formatDurationShort(millis: Long): String {
    val totalMins = ((millis + 59_999L) / 60_000L).coerceAtLeast(1L)
    val hours = totalMins / 60L
    val mins = totalMins % 60L
    return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
}
