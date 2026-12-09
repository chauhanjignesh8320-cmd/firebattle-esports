package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppTask
import com.example.data.model.TaskClaim
import com.example.data.model.UiState
import com.example.ui.theme.AmberPending
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminTasksAndClaimsSection(
    appTasksState: UiState<List<AppTask>>,
    taskClaimsState: UiState<List<TaskClaim>>,
    isBusy: Boolean,
    onCreateTask: (
        title: String,
        description: String,
        actionUrl: String,
        rewardBonusText: String,
        proofHint: String,
        badge: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleTaskActive: (AppTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onApproveClaim: (TaskClaim) -> Unit,
    onRejectClaim: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tasks = (appTasksState as? UiState.Success)?.data.orEmpty()
    val claims = (taskClaimsState as? UiState.Success)?.data.orEmpty()
    val pendingClaims = claims.filter { it.status == "Pending" }
    val approvedClaimsCount = claims.count { it.status == "Approved" }

    var showCreateForm by rememberSaveable { mutableStateOf(tasks.isEmpty()) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var actionUrl by rememberSaveable { mutableStateOf("") }
    var rewardBonusText by rememberSaveable { mutableStateOf("10") }
    var proofHint by rememberSaveable { mutableStateOf("Registered mobile or username") }
    var badge by rememberSaveable { mutableStateOf("HOT") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldWin,
        unfocusedBorderColor = ArenaSlateBorder,
        focusedContainerColor = ArenaSlateSurface,
        unfocusedContainerColor = ArenaSlateSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Pending Player Proof Verification Card
        Surface(
            color = ArenaSlateDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                width = if (pendingClaims.isNotEmpty()) 1.5.dp else 1.dp,
                color = if (pendingClaims.isNotEmpty()) AmberPending.copy(alpha = 0.7f) else ArenaSlateBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_task_claims_card")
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
                            text = "App Install Proof Verification",
                            style = MaterialTheme.typography.titleMedium,
                            color = BlazeOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${pendingClaims.size} pending • $approvedClaimsCount verified completions",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    if (pendingClaims.isNotEmpty()) {
                        Surface(
                            color = AmberPending.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${pendingClaims.size} PENDING",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberPending,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (pendingClaims.isEmpty()) {
                    Text(
                        text = "No pending app registration proofs right now. When players install a partner app and submit proof, approve or reject them here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    pendingClaims.forEach { claim ->
                        Surface(
                            color = ArenaSlateSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ArenaSlateBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pending_claim_${claim.id}")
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${claim.ign} • ${claim.taskTitle}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "+91 ${claim.phone} • ${formatTimestampShort(claim.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Surface(
                                        color = EmeraldWin.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "₹${claim.rewardBonus} Bonus",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldWin,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Surface(
                                    color = ArenaObsidian,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Proof: ${claim.proofText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = CoinGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onApproveClaim(claim) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldWin,
                                            contentColor = ArenaObsidian
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("approve_claim_btn_${claim.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Approve ₹${claim.rewardBonus}", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = { onRejectClaim(claim.id) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonReject,
                                            contentColor = TextPrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("reject_claim_btn_${claim.id}")
                                    ) {
                                        Text("Reject", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Partner App Install & Registration Offers Manager
        Surface(
            color = ArenaSlateDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_app_tasks_manager_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            imageVector = Icons.Filled.DownloadForOffline,
                            contentDescription = null,
                            tint = EmeraldWin
                        )
                        Column {
                            Text(
                                text = "Partner App Offers (CPA Earn)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Keep Bonus <= 50% of your affiliate CPA payout for profit.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showCreateForm = !showCreateForm },
                        border = BorderStroke(1.dp, EmeraldWin),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_create_task_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            tint = EmeraldWin,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showCreateForm) "Hide" else "Add Offer",
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (showCreateForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(80) },
                            label = { Text("Partner App Name / Offer Title") },
                            placeholder = { Text("e.g. Angel One / Kotak811 / Zupee", color = TextMuted) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_task_title_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(240) },
                            label = { Text("Install & Registration Steps") },
                            placeholder = { Text("Install app via link, sign up & verify OTP", color = TextMuted) },
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_task_desc_input")
                        )
                        OutlinedTextField(
                            value = actionUrl,
                            onValueChange = { actionUrl = it.take(300) },
                            label = { Text("Your Affiliate / Tracking Link (https://...)") },
                            placeholder = { Text("https://cuelinks.com/... or https://play.google.com/...", color = TextMuted) },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_task_url_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = rewardBonusText,
                                onValueChange = { rewardBonusText = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Player Bonus (₹1-500)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("create_task_reward_input")
                            )
                            OutlinedTextField(
                                value = badge,
                                onValueChange = { badge = it.take(30) },
                                label = { Text("Badge (HOT / NEW)") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("create_task_badge_input")
                            )
                        }
                        OutlinedTextField(
                            value = proofHint,
                            onValueChange = { proofHint = it.take(80) },
                            label = { Text("Proof Hint shown to Player") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_task_hint_input")
                        )
                        Button(
                            onClick = {
                                onCreateTask(
                                    title,
                                    description,
                                    actionUrl,
                                    rewardBonusText,
                                    proofHint,
                                    badge
                                ) {
                                    title = ""
                                    description = ""
                                    actionUrl = ""
                                    showCreateForm = false
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldWin,
                                contentColor = ArenaObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("publish_task_button")
                        ) {
                            Text("Publish App Offer Live", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                if (tasks.isEmpty()) {
                    Text(
                        text = "No partner app offers added yet. Add offers from EarnKaro, Cuelinks, Admitad, or direct app sponsors above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    tasks.forEach { task ->
                        Surface(
                            color = ArenaSlateSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (task.active) EmeraldWin.copy(alpha = 0.45f) else ArenaSlateBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_task_row_${task.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${task.title} • ₹${task.rewardBonus} Bonus",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (task.active) TextPrimary else TextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (task.active) "LIVE" else "PAUSED"} • ${task.approvedCount} verified",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (task.active) EmeraldWin else AmberPending,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = { onToggleTaskActive(task) },
                                            enabled = !isBusy,
                                            border = BorderStroke(
                                                1.dp,
                                                if (task.active) AmberPending else EmeraldWin
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("toggle_task_active_${task.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (task.active) {
                                                    Icons.Filled.PauseCircleOutline
                                                } else {
                                                    Icons.Filled.PlayArrow
                                                },
                                                contentDescription = if (task.active) "Pause Offer" else "Activate Offer",
                                                tint = if (task.active) AmberPending else EmeraldWin,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (task.active) "Pause" else "Go Live",
                                                color = if (task.active) AmberPending else EmeraldWin,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteTask(task.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_task_${task.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete Offer",
                                                tint = CrimsonReject
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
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
