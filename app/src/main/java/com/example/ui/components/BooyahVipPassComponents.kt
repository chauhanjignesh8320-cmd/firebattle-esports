package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdRewardState
import com.example.data.model.AppSettings
import com.example.data.model.BOOYAH_PASS_TIERS
import com.example.data.model.BooyahPassClaim
import com.example.data.model.BooyahPassTier
import com.example.data.model.DEPOSIT_PURPOSE_REFER_PASS
import com.example.data.model.DEPOSIT_PURPOSE_VIP_PASS
import com.example.data.model.DailyBonusState
import com.example.data.model.DepositRequest
import com.example.data.model.UserProfile
import com.example.data.model.computeBooyahPassXp
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeOrangeContainer
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.EmeraldWinContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BooyahVipPassHomeBanner(
    profile: UserProfile,
    settings: AppSettings,
    dailyBonusState: DailyBonusState?,
    adRewardState: AdRewardState?,
    myPassClaims: List<BooyahPassClaim>,
    pendingVipDeposit: DepositRequest? = null,
    isBusy: Boolean,
    onSubmitPassUpi: (purpose: String, utr: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onOpenEarnHub: () -> Unit,
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val isVip = profile.isVipActive(nowMs)
    val vipDaysLeft = profile.vipDaysRemaining(nowMs)
    var showVipUpiDialog by rememberSaveable { mutableStateOf(false) }
    val booyahXp = remember(profile.referralCount, dailyBonusState?.totalClaimCount, adRewardState?.totalAdsWatched) {
        computeBooyahPassXp(
            referralCount = profile.referralCount,
            totalBonusClaims = dailyBonusState?.totalClaimCount ?: 0L,
            totalAdsWatched = adRewardState?.totalAdsWatched ?: 0L
        )
    }
    val claimedKeys = remember(myPassClaims) {
        myPassClaims.map { "${it.track.uppercase()}_${it.tier}" }.toSet()
    }
    val claimableCount = remember(booyahXp, isVip, claimedKeys) {
        BOOYAH_PASS_TIERS.sumOf { tier ->
            val freeReady = if (booyahXp >= tier.requiredXp && "FREE_${tier.tier}" !in claimedKeys) 1 else 0
            val proReady = if (isVip && booyahXp >= tier.requiredXp && "PRO_${tier.tier}" !in claimedKeys) 1 else 0
            freeReady + proReady
        }
    }
    val unlockedLevel = BOOYAH_PASS_TIERS.count { booyahXp >= it.requiredXp }
    val maxXp = BOOYAH_PASS_TIERS.last().requiredXp.coerceAtLeast(1L)
    val progress = (booyahXp.toFloat() / maxXp.toFloat()).coerceIn(0f, 1f)

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isVip) EmeraldWin.copy(alpha = 0.8f) else CoinGold.copy(alpha = 0.82f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenEarnHub)
            .testTag("home_vip_booyah_pass_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        if (isVip) {
                            listOf(EmeraldWinContainer, ArenaSlateDark)
                        } else {
                            listOf(BlazeOrangeContainer, ArenaSlateDark)
                        }
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CoinGold.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = stringResource(R.string.vip_pass_title),
                            tint = CoinGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.vip_pass_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isVip) {
                                "50% Fee Off • 2X Scratch • PRO Booyah Track Active"
                            } else {
                                "50% Withdraw Fee Off • 2X Scratch • +₹43 PRO Track"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVip) EmeraldWin else CoinGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = if (isVip) EmeraldWin else CoinGold,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isVip) "${vipDaysLeft}d VIP" else "₹${settings.vipPassPrice}/${settings.vipPassDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaObsidian,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Booyah Pass Lv $unlockedLevel/5 • $booyahXp XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (claimableCount > 0) {
                        Text(
                            text = "$claimableCount Reward(s) Ready!",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Text(
                            text = "Max ₹${BOOYAH_PASS_TIERS.sumOf { it.freeBonus + it.proBonus }} Bonus",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoinGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (isVip) EmeraldWin else CoinGold,
                    trackColor = ArenaObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isVip && settings.hasVipPassEnabled) {
                    if (pendingVipDeposit != null) {
                        Surface(
                            color = BlazeOrangeContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = "Pending UPI verification",
                                    tint = CoinGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "VIP Pending",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoinGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { showVipUpiDialog = true },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoinGold,
                                contentColor = ArenaObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_unlock_vip_button")
                        ) {
                            Text(
                                text = "Pay ₹${settings.vipPassPrice} UPI",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenEarnHub,
                    border = BorderStroke(1.dp, if (isVip) EmeraldWin else BlazeOrange),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isVip) EmeraldWin else BlazeOrange
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("home_open_booyah_pass_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (claimableCount > 0) "Claim Pass ($claimableCount)" else "Booyah Pass",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showVipUpiDialog) {
        PassUpiPaymentDialog(
            passTitle = "Unlock PRO VIP Battle Pass (${settings.vipPassDays} Days)",
            passBenefits = "50% Off Withdrawal Fee • 2X Daily Scratch • PRO Booyah Track (+₹43)",
            amount = settings.vipPassPrice,
            settings = settings,
            prefsKeyPrefix = "vip_pass",
            transactionNotePrefix = "Firebattle VIP Pass",
            isBusy = isBusy,
            onSubmitUpiOrder = { utr, onSuccess ->
                onSubmitPassUpi(DEPOSIT_PURPOSE_VIP_PASS, utr, onSuccess)
            },
            onFeedback = onFeedback,
            onDismiss = { showVipUpiDialog = false }
        )
    }
}

@Composable
fun BooyahVipPassCard(
    profile: UserProfile,
    settings: AppSettings,
    dailyBonusState: DailyBonusState?,
    adRewardState: AdRewardState?,
    myPassClaims: List<BooyahPassClaim>,
    pendingVipDeposit: DepositRequest? = null,
    isBusy: Boolean,
    onSubmitPassUpi: (purpose: String, utr: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onClaimPassTier: (Long, String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val isVip = profile.isVipActive(nowMs)
    val vipDaysLeft = profile.vipDaysRemaining(nowMs)
    var showVipUpiDialog by rememberSaveable { mutableStateOf(false) }
    val booyahXp = remember(profile.referralCount, dailyBonusState?.totalClaimCount, adRewardState?.totalAdsWatched) {
        computeBooyahPassXp(
            referralCount = profile.referralCount,
            totalBonusClaims = dailyBonusState?.totalClaimCount ?: 0L,
            totalAdsWatched = adRewardState?.totalAdsWatched ?: 0L
        )
    }
    val claimedKeys = remember(myPassClaims) {
        myPassClaims.map { "${it.track.uppercase()}_${it.tier}" }.toSet()
    }
    val maxXp = BOOYAH_PASS_TIERS.last().requiredXp.coerceAtLeast(1L)
    val xpProgress = (booyahXp.toFloat() / maxXp.toFloat()).coerceIn(0f, 1f)
    val proBonusTotal = BOOYAH_PASS_TIERS.sumOf { it.proBonus }

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, CoinGold.copy(alpha = 0.78f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("booyah_vip_pass_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // PRO VIP Membership Banner
            Surface(
                color = if (isVip) EmeraldWinContainer else BlazeOrangeContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isVip) EmeraldWin else CoinGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = stringResource(R.string.vip_pass_title),
                                tint = CoinGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.vip_pass_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isVip) {
                                        "Active for $vipDaysLeft more day(s) • All PRO perks unlocked"
                                    } else {
                                        "Pay ₹${settings.vipPassPrice} for ${settings.vipPassDays} Days • Unlock PRO Track"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVip) EmeraldWin else CoinGold
                                )
                            }
                        }

                        Surface(
                            color = if (isVip) EmeraldWin else CoinGold,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isVip) "ACTIVE" else "₹${settings.vipPassPrice}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArenaObsidian,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VipPerkChip(label = "50% Fee Off", modifier = Modifier.weight(1f))
                        VipPerkChip(label = "2X Scratch", modifier = Modifier.weight(1f))
                        VipPerkChip(label = "+₹$proBonusTotal PRO", modifier = Modifier.weight(1f))
                    }

                    if (!isVip && settings.hasVipPassEnabled) {
                        if (pendingVipDeposit != null) {
                            PendingPassVerificationBanner(
                                passName = "PRO VIP Battle Pass",
                                deposit = pendingVipDeposit
                            )
                        } else {
                            Button(
                                onClick = { showVipUpiDialog = true },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoinGold,
                                    contentColor = ArenaObsidian
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("earn_hub_unlock_vip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pay ₹${settings.vipPassPrice} via UPI (PhonePe/GPay/Paytm)",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Direct UPI payment required • Wallet balance cannot buy Passes",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (showVipUpiDialog) {
                PassUpiPaymentDialog(
                    passTitle = "Unlock PRO VIP Battle Pass (${settings.vipPassDays} Days)",
                    passBenefits = "50% Off Withdrawal Fee • 2X Daily Scratch • PRO Booyah Track (+₹$proBonusTotal)",
                    amount = settings.vipPassPrice,
                    settings = settings,
                    prefsKeyPrefix = "vip_pass",
                    transactionNotePrefix = "Firebattle VIP Pass",
                    isBusy = isBusy,
                    onSubmitUpiOrder = { utr, onSuccess ->
                        onSubmitPassUpi(DEPOSIT_PURPOSE_VIP_PASS, utr, onSuccess)
                    },
                    onFeedback = onFeedback,
                    onDismiss = { showVipUpiDialog = false }
                )
            }

            // Booyah Pass XP Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.booyah_pass_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Invite +40 XP • Check-in/Spin/Scratch +10 XP • Ad +15 XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Surface(
                    color = ContestPurple.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ContestPurple)
                ) {
                    Text(
                        text = "$booyahXp XP",
                        style = MaterialTheme.typography.labelLarge,
                        color = CoinGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { xpProgress },
                color = BlazeOrange,
                trackColor = ArenaObsidian,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            )

            // 5 Tier Rows (Free + PRO Track)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BOOYAH_PASS_TIERS.forEach { tierSpec ->
                    BooyahPassTierRow(
                        tierSpec = tierSpec,
                        currentXp = booyahXp,
                        isVip = isVip,
                        freeClaimed = "FREE_${tierSpec.tier}" in claimedKeys,
                        proClaimed = "PRO_${tierSpec.tier}" in claimedKeys,
                        isBusy = isBusy,
                        onClaim = { track -> onClaimPassTier(tierSpec.tier, track) },
                        onNeedVip = {
                            onFeedback("Unlock PRO VIP Pass (₹${settings.vipPassPrice}) above to claim PRO Track rewards!")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VipPerkChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArenaObsidian.copy(alpha = 0.78f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CoinGold,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun BooyahPassTierRow(
    tierSpec: BooyahPassTier,
    currentXp: Long,
    isVip: Boolean,
    freeClaimed: Boolean,
    proClaimed: Boolean,
    isBusy: Boolean,
    onClaim: (String) -> Unit,
    onNeedVip: () -> Unit
) {
    val xpUnlocked = currentXp >= tierSpec.requiredXp
    Surface(
        color = ArenaObsidian,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (xpUnlocked) CoinGold.copy(alpha = 0.5f) else ArenaSlateBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booyah_tier_row_${tierSpec.tier}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (xpUnlocked) BlazeOrange else ArenaSlateSurface,
                shape = CircleShape,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${tierSpec.tier}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (xpUnlocked) ArenaObsidian else TextSecondary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tierSpec.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (xpUnlocked) {
                        "${tierSpec.requiredXp} XP ✓"
                    } else {
                        "${tierSpec.requiredXp - currentXp} XP needed"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (xpUnlocked) EmeraldWin else TextSecondary
                )
            }

            // FREE Track Button
            BooyahTrackClaimButton(
                trackLabel = "FREE",
                bonus = tierSpec.freeBonus,
                xpUnlocked = xpUnlocked,
                isLockedByVip = false,
                claimed = freeClaimed,
                isBusy = isBusy,
                accentColor = EmeraldWin,
                testTag = "claim_booyah_free_${tierSpec.tier}",
                onClick = { onClaim("FREE") }
            )

            // PRO Track Button
            BooyahTrackClaimButton(
                trackLabel = "PRO",
                bonus = tierSpec.proBonus,
                xpUnlocked = xpUnlocked,
                isLockedByVip = !isVip,
                claimed = proClaimed,
                isBusy = isBusy,
                accentColor = CoinGold,
                testTag = "claim_booyah_pro_${tierSpec.tier}",
                onClick = {
                    if (isVip) onClaim("PRO") else onNeedVip()
                }
            )
        }
    }
}

@Composable
private fun BooyahTrackClaimButton(
    trackLabel: String,
    bonus: Long,
    xpUnlocked: Boolean,
    isLockedByVip: Boolean,
    claimed: Boolean,
    isBusy: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit
) {
    val canClick = when {
        claimed -> false
        isLockedByVip && xpUnlocked -> true
        xpUnlocked -> !isBusy
        else -> false
    }
    Surface(
        color = when {
            claimed -> EmeraldWinContainer
            xpUnlocked && !isLockedByVip -> accentColor
            else -> ArenaSlateSurface
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                claimed -> EmeraldWin.copy(alpha = 0.6f)
                xpUnlocked -> accentColor
                else -> ArenaSlateBorder
            }
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = canClick, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            when {
                claimed -> {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "$trackLabel Claimed",
                        tint = EmeraldWin,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$trackLabel ₹$bonus",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.Bold
                    )
                }
                isLockedByVip -> {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "$trackLabel Requires VIP",
                        tint = CoinGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "VIP ₹$bonus",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                xpUnlocked -> {
                    Text(
                        text = "Claim ₹$bonus",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaObsidian,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                else -> {
                    Text(
                        text = "$trackLabel ₹$bonus",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun Refer2xPassCard(
    profile: UserProfile,
    settings: AppSettings,
    pendingReferDeposit: DepositRequest? = null,
    isBusy: Boolean,
    onSubmitPassUpi: (purpose: String, utr: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val hasPass = profile.hasReferPassActive(nowMs)
    if (!settings.hasReferPassEnabled && !hasPass) return

    val daysLeft = profile.referPassDaysRemaining(nowMs)
    val baseBonus = settings.referralBonus.coerceAtLeast(0L)
    val boostedBonus = (baseBonus * 2L).coerceAtMost(2000L)
    val accent = if (hasPass) EmeraldWin else CoinGold
    var showReferUpiDialog by rememberSaveable { mutableStateOf(false) }

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("refer_2x_pass_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        if (hasPass) {
                            listOf(EmeraldWinContainer, ArenaSlateDark)
                        } else {
                            listOf(BlazeOrangeContainer, ArenaSlateDark)
                        }
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = stringResource(R.string.refer_pass_title),
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.refer_pass_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (hasPass) {
                                "You earn ₹$boostedBonus per invite (2X)! Your friend gets ₹$baseBonus."
                            } else {
                                "Pay ₹${settings.referPassPrice} via UPI for ${settings.referPassDays} Days • Earn ₹$boostedBonus per invite instead of ₹$baseBonus!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    color = accent.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (hasPass) {
                            "${stringResource(R.string.refer_pass_active_badge)} • ${daysLeft}d"
                        } else {
                            "2X • ₹${settings.referPassPrice}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VipPerkChip(label = "2X Invite: ₹$boostedBonus", modifier = Modifier.weight(1f))
                VipPerkChip(label = "No Match Needed", modifier = Modifier.weight(1f))
                VipPerkChip(label = "${settings.referPassDays}d Validity", modifier = Modifier.weight(1f))
            }

            if (!hasPass && settings.hasReferPassEnabled) {
                if (pendingReferDeposit != null) {
                    PendingPassVerificationBanner(
                        passName = "2X Refer Pass",
                        deposit = pendingReferDeposit
                    )
                } else {
                    Button(
                        onClick = { showReferUpiDialog = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoinGold,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("activate_refer_pass_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pay ₹${settings.referPassPrice} via UPI (PhonePe/GPay/Paytm)",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Direct UPI payment required • Wallet balance cannot buy Passes",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }

    if (showReferUpiDialog) {
        PassUpiPaymentDialog(
            passTitle = "Unlock 2X Refer Pass (${settings.referPassDays} Days)",
            passBenefits = "Earn ₹$boostedBonus (2X) for every friend invite • No match needed",
            amount = settings.referPassPrice,
            settings = settings,
            prefsKeyPrefix = "refer_pass",
            transactionNotePrefix = "Firebattle 2X Refer Pass",
            isBusy = isBusy,
            onSubmitUpiOrder = { utr, onSuccess ->
                onSubmitPassUpi(DEPOSIT_PURPOSE_REFER_PASS, utr, onSuccess)
            },
            onFeedback = onFeedback,
            onDismiss = { showReferUpiDialog = false }
        )
    }
}

@Composable
private fun PendingPassVerificationBanner(
    passName: String,
    deposit: DepositRequest
) {
    Surface(
        color = BlazeOrangeContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_pass_verification_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AccessTime,
                contentDescription = "Pending UPI verification",
                tint = CoinGold,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "UPI Submitted • Waiting Admin Verification",
                    style = MaterialTheme.typography.labelLarge,
                    color = CoinGold,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "$passName (₹${deposit.amount}) • Ref: ${deposit.utr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun PassUpiPaymentDialog(
    passTitle: String,
    passBenefits: String,
    amount: Long,
    settings: AppSettings,
    prefsKeyPrefix: String,
    transactionNotePrefix: String,
    isBusy: Boolean,
    onSubmitUpiOrder: (utr: String, onSuccess: () -> Unit) -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var utrInput by rememberSaveable(prefsKeyPrefix) { mutableStateOf("") }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = passTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = CoinGold,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = passBenefits,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BlazeOrangeContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Direct UPI Only (PhonePe / GPay / Paytm). Wallet balance cannot be used to activate this Pass.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                UpiQrPaymentCard(
                    upiId = settings.upiId,
                    upiName = settings.upiName,
                    amount = amount,
                    onFeedback = onFeedback,
                    isBusy = isBusy,
                    prefsKeyPrefix = prefsKeyPrefix,
                    transactionNotePrefix = transactionNotePrefix,
                    payButtonLabel = "Pay ₹$amount via PhonePe / GPay / Paytm",
                    onUpiRefCaptured = { ref ->
                        if (utrInput.isBlank()) utrInput = ref
                    },
                    onAutoSubmitUpiDeposit = { _, ref ->
                        onSubmitUpiOrder(ref) {
                            onDismiss()
                        }
                    }
                )

                Text(
                    text = "Paid by scanning QR from another phone? Enter 12-digit UTR / Ref ID & tap Submit:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                OutlinedTextField(
                    value = utrInput,
                    onValueChange = { utrInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(32) },
                    label = { Text("UPI UTR / Reference ID (optional if paid above)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldWin,
                        unfocusedBorderColor = ArenaSlateBorder,
                        focusedContainerColor = ArenaSlateSurface,
                        unfocusedContainerColor = ArenaSlateSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pass_upi_utr_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUtr = utrInput.trim()
                    if (cleanUtr.length < 6) {
                        onFeedback("Tap 'Pay ₹$amount via PhonePe / GPay / Paytm' above or enter your 12-digit UTR first.")
                    } else {
                        onSubmitUpiOrder(cleanUtr) {
                            onDismiss()
                        }
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldWin,
                    contentColor = ArenaObsidian
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pass_upi_manual_submit_button")
            ) {
                Text("I Paid ₹$amount — Submit UTR", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}
