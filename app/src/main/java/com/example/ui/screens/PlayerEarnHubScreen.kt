package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.UnityAdsController
import com.example.ads.UnityBannerAdSlot
import com.example.data.model.AdRewardState
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.BooyahPassClaim
import com.example.data.model.DailyBonusState
import com.example.data.model.DepositRequest
import com.example.data.model.MatchRegistration
import com.example.data.model.ReferralMilestoneClaim
import com.example.data.model.SQUAD_MILESTONE_TIERS
import com.example.data.model.ServerClock
import com.example.data.model.TaskClaim
import com.example.data.model.UserProfile
import com.example.data.model.buildReferralInviteLink
import com.example.data.model.computeArenaCareerRank
import com.example.ui.components.BooyahVipPassCard
import com.example.ui.components.DailyCheckInStreakCard
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.InstallEarnTasksCard
import com.example.ui.components.LuckySpinWheelDialog
import com.example.ui.components.MysteryScratchDialog
import com.example.ui.components.MysteryScratchPromoCard
import com.example.ui.components.Refer2xPassCard
import com.example.ui.components.SpinWheelPromoCard
import com.example.ui.theme.ArenaHeaderNavy
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaInkMuted
import com.example.ui.theme.ArenaLightSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeOrangeContainer
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.EmeraldWinContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EarnBonusSlotBannerCard(
    settings: AppSettings,
    adRewardState: AdRewardState?,
    dailyBonusState: DailyBonusState?,
    activeTasks: List<AppTask>,
    darkTheme: Boolean,
    onOpenEarnHub: () -> Unit,
    isVip: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hasWatchAds = settings.hasWatchAndEarnEnabled
    val hasStreak = settings.hasDailyStreakEnabled
    val hasSpin = settings.hasSpinEnabled
    val hasTasks = settings.tasksEnabled && (activeTasks.isNotEmpty() || settings.hasOfferwallConfigured)
    val hasVipPass = settings.hasVipPassEnabled || isVip
    if (!hasWatchAds && !hasStreak && !hasSpin && !hasTasks && !hasVipPass) return

    val nowMs = System.currentTimeMillis()
    val adsLeft = if (hasWatchAds) {
        (settings.dailyAdLimit - (adRewardState?.effectiveAdsWatchedToday(nowMs) ?: 0L)).coerceAtLeast(0L)
    } else {
        0L
    }
    val canCheckIn = hasStreak && (dailyBonusState?.canCheckInNow(nowMs) ?: true)
    val streakDay = if (canCheckIn) {
        dailyBonusState?.nextStreakDay(nowMs) ?: 1L
    } else {
        (dailyBonusState?.displayedCompletedDays(nowMs) ?: 1L).coerceAtLeast(1L)
    }
    val freeSpinsLeft = if (hasSpin) {
        (settings.dailyFreeSpins - (dailyBonusState?.effectiveFreeSpinsToday(nowMs) ?: 0L)).coerceAtLeast(0L)
    } else {
        0L
    }
    val adSpinsAvailable = settings.adsEnabled && settings.unityGameId.isNotBlank() && settings.dailyAdSpins > 0L
    val adSpinsLeft = if (hasSpin && adSpinsAvailable) {
        (settings.dailyAdSpins - (dailyBonusState?.effectiveAdSpinsToday(nowMs) ?: 0L)).coerceAtLeast(0L)
    } else {
        0L
    }
    val totalSpinsLeft = freeSpinsLeft + adSpinsLeft
    val scratchesLeft = dailyBonusState?.scratchesRemaining(isVip, nowMs) ?: if (isVip) 2L else 1L
    val canScratch = scratchesLeft > 0L

    val readyCount = (if (hasWatchAds && adsLeft > 0L) 1 else 0) +
        (if (canCheckIn) 1 else 0) +
        (if (hasSpin && totalSpinsLeft > 0L) 1 else 0) +
        (if (canScratch) 1 else 0) +
        (if (hasTasks) 1 else 0)

    val cardBg = if (darkTheme) ArenaSlateDark else ArenaLightSurface
    val chipBg = if (darkTheme) ArenaObsidian else ArenaWhiteCard
    val borderColor = if (darkTheme) {
        EmeraldWin.copy(alpha = 0.72f)
    } else {
        ContestPurple.copy(alpha = 0.45f)
    }
    val titleColor = if (darkTheme) TextPrimary else ArenaInkDark
    val subtitleColor = if (darkTheme) TextSecondary else ArenaInkMuted
    val badgeBg = if (readyCount > 0) EmeraldWinContainer else CoinGold.copy(alpha = 0.18f)
    val badgeTextColor = if (readyCount > 0) EmeraldWin else if (darkTheme) CoinGold else ArenaInkDark

    val cardTestTag = if (darkTheme) "home_earn_slots_card" else "wallet_earn_slots_card"
    val ctaTestTag = if (darkTheme) "home_open_earn_slots_button" else "wallet_open_earn_slots_button"

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenEarnHub)
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(EmeraldWin.copy(alpha = 0.28f), ContestPurple.copy(alpha = 0.28f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = stringResource(R.string.earn_slot_title),
                        tint = if (darkTheme) CoinGold else ContestPurple,
                        modifier = Modifier.size(26.dp)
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
                            text = stringResource(R.string.earn_slot_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (readyCount > 0) "$readyCount READY" else "BONUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeTextColor,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.earn_slot_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = EmeraldWin,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenEarnHub)
                        .testTag(ctaTestTag)
                ) {
                    Text(
                        text = stringResource(R.string.earn_slot_open),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaObsidian,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hasWatchAds) {
                    EarnSlotMiniChip(
                        icon = Icons.Filled.PlayCircleFilled,
                        label = "Ads $adsLeft/${settings.dailyAdLimit}",
                        accent = EmeraldWin,
                        bgColor = chipBg,
                        borderColor = EmeraldWin.copy(alpha = 0.45f),
                        textColor = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (hasStreak) {
                    EarnSlotMiniChip(
                        icon = Icons.Filled.LocalFireDepartment,
                        label = if (canCheckIn) "Day $streakDay!" else "Day $streakDay ✓",
                        accent = BlazeOrange,
                        bgColor = chipBg,
                        borderColor = BlazeOrange.copy(alpha = 0.45f),
                        textColor = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (hasSpin) {
                    EarnSlotMiniChip(
                        icon = Icons.Filled.Casino,
                        label = "Spin $totalSpinsLeft",
                        accent = if (darkTheme) CoinGold else ContestPurple,
                        bgColor = chipBg,
                        borderColor = ContestPurple.copy(alpha = 0.5f),
                        textColor = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                EarnSlotMiniChip(
                    icon = Icons.Filled.ConfirmationNumber,
                    label = if (canScratch) "Scratch $scratchesLeft" else "Scratch ✓",
                    accent = CoinGold,
                    bgColor = chipBg,
                    borderColor = CoinGold.copy(alpha = 0.5f),
                    textColor = titleColor,
                    modifier = Modifier.weight(1f)
                )
                val activeFeatureChips = (if (hasWatchAds) 1 else 0) +
                    (if (hasStreak) 1 else 0) +
                    (if (hasSpin) 1 else 0) +
                    (if (hasTasks) 1 else 0)
                if (hasVipPass && activeFeatureChips < 4) {
                    EarnSlotMiniChip(
                        icon = Icons.Filled.Star,
                        label = if (isVip) "VIP Active" else "VIP Pass",
                        accent = CoinGold,
                        bgColor = chipBg,
                        borderColor = CoinGold.copy(alpha = 0.55f),
                        textColor = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (hasTasks) {
                    val offerLabel = if (activeTasks.isNotEmpty()) "Apps ${activeTasks.size}" else "Offers"
                    EarnSlotMiniChip(
                        icon = Icons.Filled.TaskAlt,
                        label = offerLabel,
                        accent = EmeraldWin,
                        bgColor = chipBg,
                        borderColor = EmeraldWin.copy(alpha = 0.45f),
                        textColor = titleColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EarnSlotMiniChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlayerEarnHubScreen(
    profile: UserProfile,
    settings: AppSettings,
    adRewardState: AdRewardState?,
    dailyBonusState: DailyBonusState?,
    activeTasks: List<AppTask>,
    myTaskClaims: List<TaskClaim>,
    myPassClaims: List<BooyahPassClaim> = emptyList(),
    myRegistrations: List<MatchRegistration> = emptyList(),
    milestoneClaims: List<ReferralMilestoneClaim> = emptyList(),
    pendingVipDeposit: DepositRequest? = null,
    pendingReferDeposit: DepositRequest? = null,
    isBusy: Boolean,
    onClaimWatchedAdReward: () -> Unit,
    onClaimDailyCheckIn: () -> Unit,
    onClaimSpinReward: (Long, Boolean) -> Unit,
    onClaimScratchReward: (Long) -> Unit = {},
    onSubmitPassUpi: (purpose: String, utr: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onClaimPassTier: (Long, String) -> Unit = { _, _ -> },
    onClaimMilestone: (Long) -> Unit = {},
    onSubmitTaskClaim: (AppTask, String, () -> Unit) -> Unit,
    onBackToHome: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenRefer: () -> Unit = {},
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSpinWheelDialog by rememberSaveable { mutableStateOf(false) }
    var showScratchDialog by rememberSaveable { mutableStateOf(false) }

    val inviteLink = remember(settings.appDownloadUrl, profile.referralCode) {
        buildReferralInviteLink(settings.appDownloadUrl, profile.referralCode)
    }

    BackHandler { onBackToHome() }

    val nowMs = ServerClock.nowMillis()
    val isVip = profile.isVipActive(nowMs)
    val adsWatchedToday = (adRewardState?.effectiveAdsWatchedToday(nowMs) ?: 0L)
        .coerceIn(0L, settings.dailyAdLimit.coerceAtLeast(1L))
    val adsRemaining = if (settings.hasWatchAndEarnEnabled) {
        (settings.dailyAdLimit - adsWatchedToday).coerceAtLeast(0L)
    } else {
        0L
    }
    val canCheckIn = settings.hasDailyStreakEnabled && (dailyBonusState?.canCheckInNow(nowMs) ?: true)
    val streakDay = if (canCheckIn) {
        dailyBonusState?.nextStreakDay(nowMs) ?: 1L
    } else {
        (dailyBonusState?.displayedCompletedDays(nowMs) ?: 0L)
    }
    val freeSpinsLeft = if (settings.hasSpinEnabled) {
        (settings.dailyFreeSpins - (dailyBonusState?.effectiveFreeSpinsToday(nowMs) ?: 0L)).coerceAtLeast(0L)
    } else {
        0L
    }
    val adSpinsAvailable = settings.adsEnabled && settings.unityGameId.isNotBlank() && settings.dailyAdSpins > 0L
    val adSpinsLeft = if (settings.hasSpinEnabled && adSpinsAvailable) {
        (settings.dailyAdSpins - (dailyBonusState?.effectiveAdSpinsToday(nowMs) ?: 0L)).coerceAtLeast(0L)
    } else {
        0L
    }
    val totalSpinsLeft = freeSpinsLeft + adSpinsLeft
    val hasTasksSection = settings.tasksEnabled && (activeTasks.isNotEmpty() || settings.hasOfferwallConfigured)
    val totalBonusEarnedHere = remember(adRewardState, dailyBonusState, myTaskClaims, myPassClaims) {
        (adRewardState?.totalAdEarnings ?: 0L) +
            (dailyBonusState?.totalStreakEarnings ?: 0L) +
            (dailyBonusState?.totalSpinEarnings ?: 0L) +
            (dailyBonusState?.totalScratchEarnings ?: 0L) +
            myTaskClaims.filter { it.status == "Approved" }.sumOf { it.rewardBonus } +
            myPassClaims.sumOf { it.bonusAmount }
    }
    val hasAnyFeature = true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenaObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArenaHeaderNavy)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("back_from_earn_hub_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.earn_hub_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = EmeraldWinContainer,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenWallet)
                        .testTag("earn_hub_wallet_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Open Wallet",
                            tint = EmeraldWin,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "₹${profile.wallet}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        },
        bottomBar = {
            UnityBannerAdSlot(settings = settings)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = ArenaSlateDark,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("earn_hub_summary_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ArenaHeaderNavy,
                                        EmeraldWin.copy(alpha = 0.14f)
                                    )
                                )
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(CoinGold.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CardGiftcard,
                                        contentDescription = null,
                                        tint = CoinGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "VIP, Pass & Bonus Slot",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "All VIP Pass, Booyah Pass, Rewards, Rank & Squad Perks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Surface(
                                color = CoinGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "₹$totalBonusEarnedHere Earned",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoinGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EarnHubStatBox(
                                label = "Ads Left",
                                value = if (settings.hasWatchAndEarnEnabled) "$adsRemaining" else "Off",
                                accent = EmeraldWin,
                                modifier = Modifier.weight(1f)
                            )
                            EarnHubStatBox(
                                label = "Streak",
                                value = if (settings.hasDailyStreakEnabled) "D$streakDay/7" else "Off",
                                accent = BlazeOrange,
                                modifier = Modifier.weight(1f)
                            )
                            EarnHubStatBox(
                                label = "Spins",
                                value = if (settings.hasSpinEnabled) "$totalSpinsLeft" else "Off",
                                accent = CoinGold,
                                modifier = Modifier.weight(1f)
                            )
                            EarnHubStatBox(
                                label = "Apps",
                                value = if (hasTasksSection) "${activeTasks.size}" else "0",
                                accent = EmeraldWin,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val videoEarned = adRewardState?.totalAdEarnings ?: 0L
                        val spinEarned = dailyBonusState?.totalSpinEarnings ?: 0L
                        val streakEarned = dailyBonusState?.totalStreakEarnings ?: 0L
                        val appTaskEarned = remember(myTaskClaims) {
                            myTaskClaims.filter { it.status == "Approved" }.sumOf { it.rewardBonus }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EarnHubStatBox(
                                label = "Video Earn",
                                value = "₹$videoEarned",
                                accent = EmeraldWin,
                                modifier = Modifier.weight(1f)
                            )
                            EarnHubStatBox(
                                label = "Spin Earn",
                                value = "₹$spinEarned",
                                accent = CoinGold,
                                modifier = Modifier.weight(1f)
                            )
                            EarnHubStatBox(
                                label = "App Earn",
                                value = "₹$appTaskEarned",
                                accent = EmeraldWin,
                                modifier = Modifier.weight(1f)
                            )
                            EarnHubStatBox(
                                label = "Streak Earn",
                                value = "₹$streakEarned",
                                accent = BlazeOrange,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (settings.hasVipPassEnabled || isVip || myPassClaims.isNotEmpty()) {
                item {
                    BooyahVipPassCard(
                        profile = profile,
                        settings = settings,
                        dailyBonusState = dailyBonusState,
                        adRewardState = adRewardState,
                        myPassClaims = myPassClaims,
                        pendingVipDeposit = pendingVipDeposit,
                        isBusy = isBusy,
                        onSubmitPassUpi = onSubmitPassUpi,
                        onClaimPassTier = onClaimPassTier,
                        onFeedback = onCopyFeedback
                    )
                }
            }

            if (settings.hasWatchAndEarnEnabled) {
                item {
                    WatchAdEarnCard(
                        settings = settings,
                        adRewardState = adRewardState,
                        isBusy = isBusy,
                        darkTheme = true,
                        onClaimReward = onClaimWatchedAdReward,
                        onFeedback = onCopyFeedback
                    )
                }
            }

            if (settings.hasDailyStreakEnabled) {
                item {
                    DailyCheckInStreakCard(
                        settings = settings,
                        dailyBonusState = dailyBonusState,
                        isBusy = isBusy,
                        darkTheme = true,
                        onClaimCheckIn = {
                            onClaimDailyCheckIn()
                            UnityAdsController.maybeShowInterstitial(context, settings)
                        }
                    )
                }
            }

            if (settings.hasSpinEnabled) {
                item {
                    SpinWheelPromoCard(
                        settings = settings,
                        dailyBonusState = dailyBonusState,
                        isBusy = isBusy,
                        darkTheme = true,
                        onOpenWheel = { showSpinWheelDialog = true }
                    )
                }
            }

            item {
                MysteryScratchPromoCard(
                    dailyBonusState = dailyBonusState,
                    isBusy = isBusy,
                    darkTheme = true,
                    onOpenScratch = { showScratchDialog = true },
                    isVip = isVip
                )
            }

            if (hasTasksSection) {
                item {
                    InstallEarnTasksCard(
                        profile = profile,
                        settings = settings,
                        activeTasks = activeTasks,
                        myClaims = myTaskClaims,
                        isBusy = isBusy,
                        darkTheme = true,
                        onSubmitClaim = onSubmitTaskClaim,
                        onFeedback = onCopyFeedback
                    )
                }
            }

            item {
                GamerCareerRankCard(
                    profile = profile,
                    myRegistrations = myRegistrations,
                    referralBonus = settings.referralBonus,
                    inviteLink = inviteLink,
                    onShareCard = { shareText ->
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Gamer Card"))
                    }
                )
            }

            if (settings.hasReferPassEnabled || profile.hasReferPassActive(nowMs)) {
                item {
                    Refer2xPassCard(
                        profile = profile,
                        settings = settings,
                        pendingReferDeposit = pendingReferDeposit,
                        isBusy = isBusy,
                        onSubmitPassUpi = onSubmitPassUpi,
                        onFeedback = onCopyFeedback
                    )
                }
            }

            item {
                SquadInvitePassCard(
                    profile = profile,
                    referralBonus = settings.referralBonus,
                    inviteLink = inviteLink,
                    milestoneClaims = milestoneClaims,
                    isBusy = isBusy,
                    onClaimMilestone = onClaimMilestone,
                    onOpenMilestones = onOpenRefer,
                    onShareInvite = { shareText ->
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Invite Squad to Firebattle"))
                    }
                )
            }

            if (!hasAnyFeature) {
                item {
                    EmptyArenaState(
                        title = "No Daily Tasks Active",
                        subtitle = "Admin has temporarily paused Watch Ads, Daily Check-in, Spin Wheel, and App Offers."
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showSpinWheelDialog) {
        LuckySpinWheelDialog(
            settings = settings,
            dailyBonusState = dailyBonusState,
            isBusy = isBusy,
            onClaimSpinReward = onClaimSpinReward,
            onFeedback = onCopyFeedback,
            onDismiss = {
                showSpinWheelDialog = false
                UnityAdsController.maybeShowInterstitial(context, settings)
            }
        )
    }

    if (showScratchDialog) {
        MysteryScratchDialog(
            dailyBonusState = dailyBonusState,
            isBusy = isBusy,
            onClaimScratch = onClaimScratchReward,
            onFeedback = onCopyFeedback,
            onDismiss = {
                showScratchDialog = false
                UnityAdsController.maybeShowInterstitial(context, settings)
            },
            isVip = isVip
        )
    }
}

@Composable
private fun EarnHubStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArenaSlateSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GamerCareerRankCard(
    profile: UserProfile,
    myRegistrations: List<MatchRegistration>,
    referralBonus: Long,
    inviteLink: String,
    onShareCard: (String) -> Unit
) {
    val totalKills = remember(myRegistrations) { myRegistrations.sumOf { it.kills } }
    val totalWon = remember(myRegistrations) { myRegistrations.sumOf { it.prizeWon } }
    val rank = remember(myRegistrations.size, totalKills, totalWon, profile.referralCount) {
        computeArenaCareerRank(
            matchesPlayed = myRegistrations.size,
            totalKills = totalKills,
            totalPrizeWon = totalWon,
            referralCount = profile.referralCount
        )
    }
    val progressFraction = if (rank.nextTierPoints > 0L) {
        (rank.points.toFloat() / rank.nextTierPoints.toFloat()).coerceIn(0f, 1f)
    } else 1f

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ContestPurple.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_gamer_rank_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = ContestPurple.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ContestPurple)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Career Rank",
                            tint = CoinGold,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    val isVip = profile.isVipActive()
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${profile.ign.ifBlank { "Player" }} • ${rank.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isVip) {
                                Surface(
                                    color = CoinGold,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "PRO VIP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaObsidian,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (rank.nextTierTitle == "Max Rank") {
                                "${rank.points} Arena XP • Max Tier Reached"
                            } else {
                                "${rank.points} / ${rank.nextTierPoints} XP to ${rank.nextTierTitle}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CoinGold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val vipTag = if (profile.isVipActive()) " [PRO VIP]" else ""
                        val cardText = buildString {
                            append("🏆 My Firebattle Esports Gamer Card$vipTag\n")
                            append("🎮 IGN: ${profile.ign.ifBlank { "Player" }} | Rank: ${rank.title} (${rank.points} XP)\n")
                            append("🔫 Kills: $totalKills | Matches: ${myRegistrations.size} | Won: ₹$totalWon\n\n")
                            append("Download Firebattle & challenge me!\n")
                            append(inviteLink)
                            if (profile.referralCode.isNotBlank()) {
                                append("\n🎁 Use Code: ${profile.referralCode}")
                                if (referralBonus > 0L) append(" (₹$referralBonus Bonus)")
                            }
                        }
                        onShareCard(cardText)
                    },
                    border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoinGold),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("share_gamer_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.gamer_rank_share),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = CoinGold,
                trackColor = ArenaObsidian,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CareerMiniStatPill(label = "Matches", value = "${myRegistrations.size}", modifier = Modifier.weight(1f))
                CareerMiniStatPill(label = "Kills", value = "$totalKills", modifier = Modifier.weight(1f))
                CareerMiniStatPill(label = "Won", value = "₹$totalWon", modifier = Modifier.weight(1f))
                CareerMiniStatPill(label = "Invites", value = "${profile.referralCount}", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CareerMiniStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArenaObsidian,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SquadInvitePassCard(
    profile: UserProfile,
    referralBonus: Long,
    inviteLink: String,
    milestoneClaims: List<ReferralMilestoneClaim>,
    isBusy: Boolean,
    onClaimMilestone: (Long) -> Unit,
    onOpenMilestones: () -> Unit,
    onShareInvite: (String) -> Unit
) {
    val claimedTiers = remember(milestoneClaims) { milestoneClaims.map { it.tier }.toSet() }
    val claimableTier = remember(profile.referralCount, claimedTiers) {
        SQUAD_MILESTONE_TIERS.firstOrNull {
            profile.referralCount >= it.requiredReferrals && it.requiredReferrals !in claimedTiers
        }
    }
    val nextLockedTier = remember(profile.referralCount, claimedTiers) {
        SQUAD_MILESTONE_TIERS.firstOrNull { it.requiredReferrals !in claimedTiers }
    }
    val targetTierCount = nextLockedTier?.requiredReferrals ?: 10L
    val progress = (profile.referralCount.toFloat() / targetTierCount.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, BlazeOrange.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_squad_invite_pass_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(BlazeOrangeContainer, ArenaSlateDark, EmeraldWinContainer)
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GroupAdd,
                            contentDescription = stringResource(R.string.squad_pass_title),
                            tint = BlazeOrange,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.squad_pass_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val effectiveInviteReward = profile.effectiveReferrerReward(referralBonus)
                            Text(
                                text = when {
                                    claimableTier != null ->
                                        "${claimableTier.badgeTitle} unlocked! Claim ₹${claimableTier.bonusAmount} extra bonus now!"
                                    nextLockedTier != null ->
                                        "Invite ${(nextLockedTier.requiredReferrals - profile.referralCount).coerceAtLeast(1)} more friend(s) -> +₹${nextLockedTier.bonusAmount} bonus!"
                                    else ->
                                        "All Squad Milestones Unlocked! Keep inviting for ₹$effectiveInviteReward each."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (claimableTier != null) CoinGold else EmeraldWin
                            )
                        }
                    }

                    Surface(
                        color = ArenaObsidian.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${profile.referralCount}/${targetTierCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = if (claimableTier != null) CoinGold else EmeraldWin,
                    trackColor = ArenaObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val code = profile.referralCode
                            val text = buildString {
                                append("🔥 Download Firebattle Esports & play Free Fire MAX / BGMI custom rooms with me!\n\n")
                                append("📲 Download Link:\n")
                                append(inviteLink)
                                if (code.isNotBlank()) {
                                    append("\n\n🎁 Referral Code: $code")
                                    if (referralBonus > 0L) {
                                        append("\nGet ₹$referralBonus instant welcome bonus!")
                                    }
                                }
                            }
                            onShareInvite(text)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlazeOrange,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_squad_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Invite & Earn", fontWeight = FontWeight.Bold)
                    }

                    if (claimableTier != null) {
                        Button(
                            onClick = { onClaimMilestone(claimableTier.requiredReferrals) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoinGold,
                                contentColor = ArenaObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_claim_milestone_button")
                        ) {
                            Text("Claim ₹${claimableTier.bonusAmount}", fontWeight = FontWeight.ExtraBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenMilestones,
                            border = BorderStroke(1.dp, EmeraldWin),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldWin),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_open_milestones_button")
                        ) {
                            Text("Milestones", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
