package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.TaskClaim
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberPending
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaInkMuted
import com.example.ui.theme.ArenaLightBorder
import com.example.ui.theme.ArenaLightSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun InstallEarnTasksCard(
    profile: UserProfile,
    settings: AppSettings,
    activeTasks: List<AppTask>,
    myClaims: List<TaskClaim>,
    isBusy: Boolean,
    darkTheme: Boolean,
    onSubmitClaim: (AppTask, String, () -> Unit) -> Unit,
    onFeedback: (String) -> Unit,
    onPurchaseOfferPass: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hasOfferwall = settings.hasOfferwallConfigured
    if (!settings.tasksEnabled || (activeTasks.isEmpty() && !hasOfferwall)) return

    val context = LocalContext.current
    val nowMs = System.currentTimeMillis()
    val hasOfferPass = profile.hasOfferPassActive(nowMs)
    val offerDaysLeft = profile.offerPassDaysRemaining(nowMs)
    val claimsByTaskId = remember(myClaims) { myClaims.associateBy { it.taskId } }
    val totalTaskBonusEarned = remember(myClaims) {
        myClaims.filter { it.status == "Approved" }.sumOf { it.rewardBonus }
    }
    var submittingTask by remember { mutableStateOf<AppTask?>(null) }

    val cardBg = if (darkTheme) ArenaSlateDark else ArenaLightSurface
    val innerBg = if (darkTheme) ArenaSlateSurface else ArenaWhiteCard
    val titleColor = if (darkTheme) TextPrimary else ArenaInkDark
    val mutedColor = if (darkTheme) TextSecondary else ArenaInkMuted
    val borderColor = EmeraldWin.copy(alpha = if (darkTheme) 0.55f else 0.7f)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("install_earn_tasks_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DownloadForOffline,
                            contentDescription = "Install and Earn",
                            tint = EmeraldWin,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Install Apps & Earn Bonus",
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Install & register partner apps for Bonus cash (Tournaments & Matches).",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor
                        )
                    }
                }
                if (totalTaskBonusEarned > 0L) {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "₹$totalTaskBonusEarned Won",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (settings.hasOfferPassEnabled || hasOfferPass) {
                val passAccent = if (hasOfferPass) EmeraldWin else CoinGold
                Surface(
                    color = passAccent.copy(alpha = if (darkTheme) 0.14f else 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, passAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offer_pass_banner_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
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
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = stringResource(R.string.offer_pass_title),
                                    tint = passAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.offer_pass_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = titleColor,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (hasOfferPass) {
                                            "Every Partner App Offer below pays DOUBLE (2X) Bonus!"
                                        } else {
                                            "Pay ₹${settings.offerPassPrice} for ${settings.offerPassDays} Days • Double (2X) Rewards on Every App Offer"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedColor
                                    )
                                }
                            }
                            if (hasOfferPass) {
                                Surface(
                                    color = EmeraldWin.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.offer_pass_active_badge)} • ${offerDaysLeft}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    color = CoinGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "2X • ₹${settings.offerPassPrice}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoinGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (!hasOfferPass && settings.hasOfferPassEnabled) {
                            val canAfford = profile.wallet >= settings.offerPassPrice
                            Button(
                                onClick = if (canAfford) onPurchaseOfferPass else onOpenWallet,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canAfford) CoinGold else BlazeOrange,
                                    contentColor = ArenaObsidian
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("activate_offer_pass_button")
                            ) {
                                Text(
                                    text = if (canAfford) {
                                        "Activate 2X Offer Pass • ₹${settings.offerPassPrice} (${settings.offerPassDays}d)"
                                    } else {
                                        "Add ₹${settings.offerPassPrice - profile.wallet} in Wallet"
                                    },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            if (hasOfferwall) {
                Button(
                    onClick = {
                        val url = settings.resolvedOfferwallUrl(profile.userId)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }.onFailure {
                            onFeedback("Could not open Offerwall link on this device.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContestPurple,
                        contentColor = ArenaWhiteCard
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_offerwall_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Partner Offerwall (Instant Offers)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            activeTasks.forEach { task ->
                val claim = claimsByTaskId[task.id]
                val effectiveReward = if (claim != null && claim.rewardBonus > 0L) {
                    claim.rewardBonus
                } else {
                    profile.effectiveTaskReward(task.rewardBonus, nowMs)
                }
                val isBoosted2x = effectiveReward > task.rewardBonus
                val itemBorder = when (claim?.status) {
                    "Approved" -> EmeraldWin.copy(alpha = 0.55f)
                    "Pending" -> AmberPending.copy(alpha = 0.55f)
                    "Rejected" -> CrimsonReject.copy(alpha = 0.55f)
                    else -> if (darkTheme) ArenaSlateBorder else ArenaLightBorder
                }

                Surface(
                    color = innerBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, itemBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_task_item_${task.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (task.badge.isNotBlank()) {
                                    Surface(
                                        color = BlazeOrange.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = task.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BlazeOrange,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = (if (isBoosted2x) CoinGold else EmeraldWin).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isBoosted2x) {
                                        "+₹$effectiveReward (2X)"
                                    } else {
                                        "+₹$effectiveReward Bonus"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isBoosted2x) CoinGold else EmeraldWin,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedColor
                        )

                        when (claim?.status) {
                            "Approved" -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Approved",
                                        tint = EmeraldWin,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Verified! ₹${claim.rewardBonus} Bonus credited to wallet",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            "Pending" -> {
                                Surface(
                                    color = AmberPending.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.HourglassTop,
                                            contentDescription = "Pending Verification",
                                            tint = AmberPending,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Pending Verification • Proof: ${claim.proofText}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberPending,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            else -> {
                                if (claim?.status == "Rejected") {
                                    Text(
                                        text = "Rejected: ${claim.adminNote.ifBlank { "Re-check registration and submit proof again." }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonReject,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(task.actionUrl))
                                                )
                                            }.onFailure {
                                                onFeedback("Could not open offer link.")
                                            }
                                        },
                                        border = BorderStroke(1.dp, BlazeOrange),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("task_install_btn_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = BlazeOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "1. Install App",
                                            color = BlazeOrange,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { submittingTask = task },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldWin,
                                            contentColor = ArenaObsidian
                                        ),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("task_claim_btn_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (claim?.status == "Rejected") {
                                                Icons.Filled.Refresh
                                            } else {
                                                Icons.Filled.TaskAlt
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (claim?.status == "Rejected") "Retry Proof" else "2. Claim ₹$effectiveReward",
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeDialogTask = submittingTask
    if (activeDialogTask != null) {
        val existingClaim = claimsByTaskId[activeDialogTask.id]
        val existingProof = existingClaim?.proofText.orEmpty()
        val dialogReward = existingClaim?.rewardBonus?.takeIf { it > 0L }
            ?: profile.effectiveTaskReward(activeDialogTask.rewardBonus, nowMs)
        TaskProofSubmitDialog(
            task = activeDialogTask,
            effectiveReward = dialogReward,
            isBoosted2x = dialogReward > activeDialogTask.rewardBonus,
            initialProof = existingProof,
            isBusy = isBusy,
            onDismiss = { submittingTask = null },
            onSubmit = { proof ->
                onSubmitClaim(activeDialogTask, proof) {
                    submittingTask = null
                }
            }
        )
    }
}

@Composable
private fun TaskProofSubmitDialog(
    task: AppTask,
    effectiveReward: Long,
    isBoosted2x: Boolean,
    initialProof: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var proofText by rememberSaveable(task.id) { mutableStateOf(initialProof) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldWin,
        unfocusedBorderColor = ArenaSlateBorder,
        focusedContainerColor = ArenaSlateSurface,
        unfocusedContainerColor = ArenaSlateSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Text(
                text = "Submit Proof • ${task.title}",
                style = MaterialTheme.typography.titleMedium,
                color = CoinGold,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    color = EmeraldWin.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val boostTag = if (isBoosted2x) " (2X Offer Pass Boost!)" else ""
                    Text(
                        text = "Reward: ₹$effectiveReward Bonus$boostTag (usable for Tournaments & Matches after Admin verification)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = proofText,
                    onValueChange = { proofText = it.take(120) },
                    label = {
                        Text(
                            task.proofHint.ifBlank { "Registered mobile, username, or ref ID" }
                        )
                    },
                    placeholder = {
                        Text("e.g. Mobile 98xx210 / User alex99", color = TextMuted)
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_proof_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(proofText) },
                enabled = !isBusy && proofText.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldWin,
                    contentColor = ArenaObsidian
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("task_proof_submit_button")
            ) {
                Text("Submit Proof", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
