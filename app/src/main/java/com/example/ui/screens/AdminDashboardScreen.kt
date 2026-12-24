package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.UnityAdsController
import com.example.data.model.AdRewardState
import com.example.data.model.AdminTab
import com.example.data.model.AppInstall
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.AutoMatchSchedule
import com.example.data.model.CUSTOM_DOMAIN_URL
import com.example.data.model.DEFAULT_APP_DOWNLOAD_URL
import com.example.data.model.DailyBonusState
import com.example.data.model.DepositRequest
import com.example.data.model.LEGACY_GITHUB_PAGES_URL
import com.example.data.model.LEGACY_VERCEL_URL
import com.example.data.model.MatchRegistration
import com.example.data.model.OwnerPayout
import com.example.data.model.ProGuide
import com.example.data.model.ProGuideOrder
import com.example.data.model.ReferPassPurchase
import com.example.data.model.StoreItem
import com.example.data.model.StoreOrder
import com.example.data.model.TaskClaim
import com.example.data.model.TournamentMatch
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VipPassPurchase
import com.example.data.model.WithdrawalRequest
import com.example.data.model.parseAutoSlotScheduledMillis
import com.example.notifications.AdminNotificationHelper
import com.example.ui.components.AdminTasksAndClaimsSection
import com.example.ui.components.AdminUpiQrPreviewCard
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatTile
import com.example.ui.components.StatusBadge
import com.example.ui.components.buildUpiPaymentUri
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BlazeOrangeContainer
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminSettingsDraft

@Composable
fun AdminDashboardScreen(
    matchesState: UiState<List<TournamentMatch>>,
    registrationsState: UiState<Map<String, List<MatchRegistration>>>,
    depositsState: UiState<List<DepositRequest>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    ownerPayoutsState: UiState<List<OwnerPayout>>,
    usersState: UiState<List<UserProfile>>,
    appInstallsState: UiState<List<AppInstall>>,
    apkDownloadsCount: Long?,
    settingsState: UiState<AppSettings>,
    appTasksState: UiState<List<AppTask>> = UiState.Success(emptyList()),
    taskClaimsState: UiState<List<TaskClaim>> = UiState.Success(emptyList()),
    adRewardStatesState: UiState<List<AdRewardState>> = UiState.Success(emptyList()),
    dailyBonusStatesState: UiState<List<DailyBonusState>> = UiState.Success(emptyList()),
    allVipPassesState: UiState<List<VipPassPurchase>> = UiState.Success(emptyList()),
    allReferPassesState: UiState<List<ReferPassPurchase>> = UiState.Success(emptyList()),
    storeItemsState: UiState<List<StoreItem>> = UiState.Success(emptyList()),
    storeOrdersState: UiState<List<StoreOrder>> = UiState.Success(emptyList()),
    proGuidesState: UiState<List<ProGuide>> = UiState.Success(emptyList()),
    proGuideOrdersState: UiState<List<ProGuideOrder>> = UiState.Success(emptyList()),
    isBusy: Boolean,
    openDepositsTrigger: Int = 0,
    autoSchedule: AutoMatchSchedule = AutoMatchSchedule(),
    onBackToPlayer: () -> Unit,
    onRefreshApkDownloads: () -> Unit,
    onSaveAutoSchedule: (AutoMatchSchedule) -> Unit = {},
    onClearEmptyAutoSlots: () -> Unit = {},
    onCreateMatch: (String, String, String, String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateRoom: (matchId: String, roomId: String, roomPass: String) -> Unit,
    onToggleMatchStatus: (TournamentMatch) -> Unit,
    onDeleteMatch: (matchId: String) -> Unit,
    onApproveDeposit: (DepositRequest) -> Unit,
    onRejectDeposit: (String) -> Unit,
    onMarkWithdrawalPaid: (String) -> Unit,
    onRejectWithdrawal: (WithdrawalRequest) -> Unit,
    onAdjustUserWallet: (UserProfile, String, Boolean, () -> Unit) -> Unit,
    onSaveSettings: (AdminSettingsDraft) -> Unit,
    onCreateAppTask: (String, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleAppTask: (AppTask) -> Unit = {},
    onDeleteAppTask: (String) -> Unit = {},
    onApproveTaskClaim: (TaskClaim) -> Unit = {},
    onRejectTaskClaim: (String) -> Unit = {},
    onSeedStarterStoreItems: () -> Unit = {},
    onCreateStoreItem: (String, String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleStoreItem: (StoreItem) -> Unit = {},
    onDeleteStoreItem: (String) -> Unit = {},
    onFulfillStoreOrder: (StoreOrder, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onRejectStoreOrder: (String, String) -> Unit = { _, _ -> },
    onSeedStarterProGuides: () -> Unit = {},
    onCreateProGuide: (
        String, String, String, String, String, String, String, String, String, String, String,
        String, String, String, String, () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onToggleProGuide: (ProGuide) -> Unit = {},
    onDeleteProGuide: (String) -> Unit = {},
    onApproveProGuideOrder: (ProGuideOrder) -> Unit = {},
    onRejectProGuideOrder: (String, String) -> Unit = { _, _ -> },
    onWithdrawOwnerProfit: (amountText: String, upiId: String, note: String, availableProfit: Long, onSuccess: () -> Unit) -> Unit,
    onPayMatchReward: (
        matchId: String,
        registration: MatchRegistration,
        killsText: String,
        amountText: String,
        markWinner: Boolean,
        note: String,
        markMatchCompleted: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(AdminTab.MATCHES) }
    LaunchedEffect(openDepositsTrigger) {
        if (openDepositsTrigger > 0) {
            selectedTab = AdminTab.DEPOSITS
        }
    }
    var matchToDelete by remember { mutableStateOf<TournamentMatch?>(null) }
    var userToAdjustWallet by remember { mutableStateOf<UserProfile?>(null) }
    var rewardTarget by remember { mutableStateOf<Pair<TournamentMatch, MatchRegistration>?>(null) }
    var showProfitWithdrawDialog by rememberSaveable { mutableStateOf(false) }

    val profitSummary = remember(depositsState, withdrawalsState, ownerPayoutsState) {
        computeOwnerProfitSummary(depositsState, withdrawalsState, ownerPayoutsState)
    }

    BackHandler {
        if (selectedTab != AdminTab.MATCHES) {
            selectedTab = AdminTab.MATCHES
        } else {
            onBackToPlayer()
        }
    }

    val pendingDepositsCount = (depositsState as? UiState.Success)?.data?.count { it.status == "Pending" } ?: 0
    val pendingWithdrawalsCount = (withdrawalsState as? UiState.Success)?.data?.count { it.status == "Pending" } ?: 0
    val pendingTaskClaimsCount = (taskClaimsState as? UiState.Success)?.data?.count { it.status == "Pending" } ?: 0

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaObsidian)
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = ArenaSlateDark,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AdminTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                AdminTabIcon(
                                    tab = tab,
                                    pendingDeposits = pendingDepositsCount,
                                    pendingWithdrawals = pendingWithdrawalsCount,
                                    pendingTaskClaims = pendingTaskClaimsCount
                                )
                            },
                            label = { Text(adminTabLabel(tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = BlazeOrange,
                                selectedTextColor = BlazeOrange,
                                indicatorColor = BlazeOrangeContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AdminTabBody(
                        selectedTab = selectedTab,
                        matchesState = matchesState,
                        registrationsState = registrationsState,
                        depositsState = depositsState,
                        withdrawalsState = withdrawalsState,
                        ownerPayoutsState = ownerPayoutsState,
                        profitSummary = profitSummary,
                        usersState = usersState,
                        appInstallsState = appInstallsState,
                        apkDownloadsCount = apkDownloadsCount,
                        settingsState = settingsState,
                        appTasksState = appTasksState,
                        taskClaimsState = taskClaimsState,
                        adRewardStatesState = adRewardStatesState,
                        dailyBonusStatesState = dailyBonusStatesState,
                        allVipPassesState = allVipPassesState,
                        allReferPassesState = allReferPassesState,
                        storeItemsState = storeItemsState,
                        storeOrdersState = storeOrdersState,
                        proGuidesState = proGuidesState,
                        proGuideOrdersState = proGuideOrdersState,
                        isBusy = isBusy,
                        autoSchedule = autoSchedule,
                        onRefreshApkDownloads = onRefreshApkDownloads,
                        onSaveAutoSchedule = onSaveAutoSchedule,
                        onClearEmptyAutoSlots = onClearEmptyAutoSlots,
                        onCreateMatch = onCreateMatch,
                        onUpdateRoom = onUpdateRoom,
                        onToggleMatchStatus = onToggleMatchStatus,
                        onRequestDeleteMatch = { matchToDelete = it },
                        onApproveDeposit = onApproveDeposit,
                        onRejectDeposit = onRejectDeposit,
                        onMarkWithdrawalPaid = onMarkWithdrawalPaid,
                        onRejectWithdrawal = onRejectWithdrawal,
                        onRequestWalletAdjust = { userToAdjustWallet = it },
                        onSaveSettings = onSaveSettings,
                        onCreateAppTask = onCreateAppTask,
                        onToggleAppTask = onToggleAppTask,
                        onDeleteAppTask = onDeleteAppTask,
                        onApproveTaskClaim = onApproveTaskClaim,
                        onRejectTaskClaim = onRejectTaskClaim,
                        onSeedStarterStoreItems = onSeedStarterStoreItems,
                        onCreateStoreItem = onCreateStoreItem,
                        onToggleStoreItem = onToggleStoreItem,
                        onDeleteStoreItem = onDeleteStoreItem,
                        onFulfillStoreOrder = onFulfillStoreOrder,
                        onRejectStoreOrder = onRejectStoreOrder,
                        onSeedStarterProGuides = onSeedStarterProGuides,
                        onCreateProGuide = onCreateProGuide,
                        onToggleProGuide = onToggleProGuide,
                        onDeleteProGuide = onDeleteProGuide,
                        onApproveProGuideOrder = onApproveProGuideOrder,
                        onRejectProGuideOrder = onRejectProGuideOrder,
                        onOpenProfitWithdraw = { showProfitWithdrawDialog = true },
                        onRequestPayPlayer = { match, reg -> rewardTarget = match to reg },
                        modifier = Modifier.widthIn(max = 860.dp)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = ArenaObsidian,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = ArenaSlateDark,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    AdminTabIcon(
                                        tab = tab,
                                        pendingDeposits = pendingDepositsCount,
                                        pendingWithdrawals = pendingWithdrawalsCount,
                                        pendingTaskClaims = pendingTaskClaimsCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = adminTabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BlazeOrange,
                                    selectedTextColor = BlazeOrange,
                                    indicatorColor = BlazeOrangeContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                AdminTabBody(
                    selectedTab = selectedTab,
                    matchesState = matchesState,
                    registrationsState = registrationsState,
                    depositsState = depositsState,
                    withdrawalsState = withdrawalsState,
                    ownerPayoutsState = ownerPayoutsState,
                    profitSummary = profitSummary,
                    usersState = usersState,
                    appInstallsState = appInstallsState,
                    apkDownloadsCount = apkDownloadsCount,
                    settingsState = settingsState,
                    appTasksState = appTasksState,
                    taskClaimsState = taskClaimsState,
                    adRewardStatesState = adRewardStatesState,
                    dailyBonusStatesState = dailyBonusStatesState,
                    allVipPassesState = allVipPassesState,
                    allReferPassesState = allReferPassesState,
                    storeItemsState = storeItemsState,
                    storeOrdersState = storeOrdersState,
                    proGuidesState = proGuidesState,
                    proGuideOrdersState = proGuideOrdersState,
                    isBusy = isBusy,
                    autoSchedule = autoSchedule,
                    onRefreshApkDownloads = onRefreshApkDownloads,
                    onSaveAutoSchedule = onSaveAutoSchedule,
                    onClearEmptyAutoSlots = onClearEmptyAutoSlots,
                    onCreateMatch = onCreateMatch,
                    onUpdateRoom = onUpdateRoom,
                    onToggleMatchStatus = onToggleMatchStatus,
                    onRequestDeleteMatch = { matchToDelete = it },
                    onApproveDeposit = onApproveDeposit,
                    onRejectDeposit = onRejectDeposit,
                    onMarkWithdrawalPaid = onMarkWithdrawalPaid,
                    onRejectWithdrawal = onRejectWithdrawal,
                    onRequestWalletAdjust = { userToAdjustWallet = it },
                    onSaveSettings = onSaveSettings,
                    onCreateAppTask = onCreateAppTask,
                    onToggleAppTask = onToggleAppTask,
                    onDeleteAppTask = onDeleteAppTask,
                    onApproveTaskClaim = onApproveTaskClaim,
                    onRejectTaskClaim = onRejectTaskClaim,
                    onSeedStarterStoreItems = onSeedStarterStoreItems,
                    onCreateStoreItem = onCreateStoreItem,
                    onToggleStoreItem = onToggleStoreItem,
                    onDeleteStoreItem = onDeleteStoreItem,
                    onFulfillStoreOrder = onFulfillStoreOrder,
                    onRejectStoreOrder = onRejectStoreOrder,
                    onSeedStarterProGuides = onSeedStarterProGuides,
                    onCreateProGuide = onCreateProGuide,
                    onToggleProGuide = onToggleProGuide,
                    onDeleteProGuide = onDeleteProGuide,
                    onApproveProGuideOrder = onApproveProGuideOrder,
                    onRejectProGuideOrder = onRejectProGuideOrder,
                    onOpenProfitWithdraw = { showProfitWithdrawDialog = true },
                    onRequestPayPlayer = { match, reg -> rewardTarget = match to reg },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    if (matchToDelete != null) {
        val m = matchToDelete!!
        AlertDialog(
            onDismissRequest = { matchToDelete = null },
            containerColor = ArenaSlateDark,
            title = { Text("Delete Tournament?", color = TextPrimary) },
            text = { Text("Delete \"${m.title}\"? This removes the tournament listing permanently.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMatch(m.id)
                        matchToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonReject)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { matchToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (userToAdjustWallet != null) {
        val target = userToAdjustWallet!!
        var deltaText by rememberSaveable(target.userId) { mutableStateOf("") }
        var addAsWinning by rememberSaveable(target.userId) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { userToAdjustWallet = null },
            containerColor = ArenaSlateDark,
            title = { Text("Adjust ${target.ign}'s Wallet", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Total Balance: ₹${target.wallet} (Winning: ₹${target.winningBalance}). Enter positive amount to add (e.g. 50) or negative to deduct (e.g. -50).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it.take(10) },
                        label = { Text("Amount (+/- ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = addAsWinning,
                            onCheckedChange = { addAsWinning = it },
                            colors = CheckboxDefaults.colors(checkedColor = EmeraldWin)
                        )
                        Text(
                            text = "Add to Winning Balance (Withdrawable)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onAdjustUserWallet(target, deltaText, addAsWinning) {
                            userToAdjustWallet = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange)
                ) {
                    Text("Update Balance")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToAdjustWallet = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
    if (showProfitWithdrawDialog) {
        val defaultUpi = (settingsState as? UiState.Success)?.data?.upiId ?: ""
        val defaultName = (settingsState as? UiState.Success)?.data?.upiName ?: "Firebattle Organizer"
        OwnerProfitWithdrawDialog(
            availableProfit = profitSummary.availableProfit,
            defaultUpiId = defaultUpi,
            defaultUpiName = defaultName,
            isBusy = isBusy,
            onDismiss = { showProfitWithdrawDialog = false },
            onConfirm = { amountText, upiId, note ->
                onWithdrawOwnerProfit(
                    amountText,
                    upiId,
                    note,
                    profitSummary.availableProfit
                ) {
                    showProfitWithdrawDialog = false
                }
            }
        )
    }

    if (rewardTarget != null) {
        val (targetMatch, targetReg) = rewardTarget!!
        PayMatchRewardDialog(
            match = targetMatch,
            registration = targetReg,
            isBusy = isBusy,
            onDismiss = { rewardTarget = null },
            onConfirmPay = { killsText, amountText, markWinner, note, markCompleted ->
                onPayMatchReward(
                    targetMatch.id,
                    targetReg,
                    killsText,
                    amountText,
                    markWinner,
                    note,
                    markCompleted
                ) {
                    rewardTarget = null
                }
            }
        )
    }
}

private data class OwnerProfitSummary(
    val approvedDeposits: Long,
    val paidWithdrawals: Long,
    val ownerWithdrawn: Long,
    val availableProfit: Long
)

private fun computeOwnerProfitSummary(
    depositsState: UiState<List<DepositRequest>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    ownerPayoutsState: UiState<List<OwnerPayout>>
): OwnerProfitSummary {
    val approvedDeposits = (depositsState as? UiState.Success)?.data
        ?.filter { it.status == "Approved" }
        ?.sumOf { it.amount } ?: 0L
    val paidWithdrawals = (withdrawalsState as? UiState.Success)?.data
        ?.filter { it.status == "Paid" }
        ?.sumOf { it.resolvedNetPayout } ?: 0L
    val ownerWithdrawn = (ownerPayoutsState as? UiState.Success)?.data
        ?.sumOf { it.amount } ?: 0L
    val available = (approvedDeposits - paidWithdrawals - ownerWithdrawn).coerceAtLeast(0L)
    return OwnerProfitSummary(
        approvedDeposits = approvedDeposits,
        paidWithdrawals = paidWithdrawals,
        ownerWithdrawn = ownerWithdrawn,
        availableProfit = available
    )
}

@Composable
private fun AdminTabBody(
    selectedTab: AdminTab,
    matchesState: UiState<List<TournamentMatch>>,
    registrationsState: UiState<Map<String, List<MatchRegistration>>>,
    depositsState: UiState<List<DepositRequest>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    ownerPayoutsState: UiState<List<OwnerPayout>>,
    profitSummary: OwnerProfitSummary,
    usersState: UiState<List<UserProfile>>,
    appInstallsState: UiState<List<AppInstall>>,
    apkDownloadsCount: Long?,
    settingsState: UiState<AppSettings>,
    appTasksState: UiState<List<AppTask>>,
    taskClaimsState: UiState<List<TaskClaim>>,
    adRewardStatesState: UiState<List<AdRewardState>>,
    dailyBonusStatesState: UiState<List<DailyBonusState>>,
    allVipPassesState: UiState<List<VipPassPurchase>>,
    allReferPassesState: UiState<List<ReferPassPurchase>>,
    storeItemsState: UiState<List<StoreItem>>,
    storeOrdersState: UiState<List<StoreOrder>>,
    proGuidesState: UiState<List<ProGuide>>,
    proGuideOrdersState: UiState<List<ProGuideOrder>>,
    isBusy: Boolean,
    autoSchedule: AutoMatchSchedule,
    onRefreshApkDownloads: () -> Unit,
    onSaveAutoSchedule: (AutoMatchSchedule) -> Unit,
    onClearEmptyAutoSlots: () -> Unit,
    onCreateMatch: (String, String, String, String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onUpdateRoom: (String, String, String) -> Unit,
    onToggleMatchStatus: (TournamentMatch) -> Unit,
    onRequestDeleteMatch: (TournamentMatch) -> Unit,
    onApproveDeposit: (DepositRequest) -> Unit,
    onRejectDeposit: (String) -> Unit,
    onMarkWithdrawalPaid: (String) -> Unit,
    onRejectWithdrawal: (WithdrawalRequest) -> Unit,
    onRequestWalletAdjust: (UserProfile) -> Unit,
    onSaveSettings: (AdminSettingsDraft) -> Unit,
    onCreateAppTask: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleAppTask: (AppTask) -> Unit,
    onDeleteAppTask: (String) -> Unit,
    onApproveTaskClaim: (TaskClaim) -> Unit,
    onRejectTaskClaim: (String) -> Unit,
    onSeedStarterStoreItems: () -> Unit,
    onCreateStoreItem: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleStoreItem: (StoreItem) -> Unit,
    onDeleteStoreItem: (String) -> Unit,
    onFulfillStoreOrder: (StoreOrder, String, String, () -> Unit) -> Unit,
    onRejectStoreOrder: (String, String) -> Unit,
    onSeedStarterProGuides: () -> Unit,
    onCreateProGuide: (
        String, String, String, String, String, String, String, String, String, String, String,
        String, String, String, String, () -> Unit
    ) -> Unit,
    onToggleProGuide: (ProGuide) -> Unit,
    onDeleteProGuide: (String) -> Unit,
    onApproveProGuideOrder: (ProGuideOrder) -> Unit,
    onRejectProGuideOrder: (String, String) -> Unit,
    onOpenProfitWithdraw: () -> Unit,
    onRequestPayPlayer: (TournamentMatch, MatchRegistration) -> Unit,
    modifier: Modifier = Modifier
) {
    var adminModeFilter by rememberSaveable { mutableStateOf("All") }
    var adminFormatFilter by rememberSaveable { mutableStateOf("All") }
    var adminClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            adminClockMillis = System.currentTimeMillis()
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = ArenaSlateDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = BlazeOrange)
                    Column {
                        Text(
                            text = "Owner Control Panel",
                            style = MaterialTheme.typography.titleMedium,
                            color = BlazeOrange
                        )
                        Text(
                            text = "● Live Connected to Cloud Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldWin
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            AdminTab.MATCHES -> {
                item {
                    AdminEarningsOverviewCard(
                        matchesState = matchesState,
                        withdrawalsState = withdrawalsState,
                        allVipPassesState = allVipPassesState,
                        allReferPassesState = allReferPassesState,
                        profitSummary = profitSummary,
                        onWithdrawProfitClick = onOpenProfitWithdraw
                    )
                }
                item {
                    val activeSettings = (settingsState as? UiState.Success)?.data ?: AppSettings()
                    AdminAdsAndBonusDashboardCard(
                        settings = activeSettings,
                        adRewardStates = (adRewardStatesState as? UiState.Success)?.data.orEmpty(),
                        dailyBonusStates = (dailyBonusStatesState as? UiState.Success)?.data.orEmpty(),
                        taskClaims = (taskClaimsState as? UiState.Success)?.data.orEmpty()
                    )
                }
                item {
                    AdminAutoScheduleCard(
                        initialSchedule = autoSchedule,
                        isBusy = isBusy,
                        onSaveAndGenerate = onSaveAutoSchedule,
                        onClearEmptyAutoSlots = onClearEmptyAutoSlots
                    )
                }
                item {
                    CreateTournamentCard(isBusy = isBusy, onCreateMatch = onCreateMatch)
                }
                when (matchesState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = BlazeOrange) }
                    is UiState.Error -> item { ErrorBannerCard(matchesState.message) }
                    is UiState.Success -> {
                        val regMap = (registrationsState as? UiState.Success)?.data ?: emptyMap()
                        val filteredAdminMatches = matchesState.data.filter { m ->
                            val scheduledMs = parseAutoSlotScheduledMillis(m.id)
                            val expiredEmptyAuto = autoSchedule.autoCleanExpired &&
                                scheduledMs != null &&
                                m.status == com.example.data.model.MatchStatus.LIVE.wireValue &&
                                m.joinedCount == 0L &&
                                scheduledMs < adminClockMillis
                            val mode = com.example.data.model.MatchMode.fromRaw(m.matchMode).label
                            val format = m.resolvedTeamFormat().label
                            !expiredEmptyAuto &&
                                (adminModeFilter == "All" || mode == adminModeFilter) &&
                                (adminFormatFilter == "All" || format == adminFormatFilter)
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(listOf("All", "Lone Wolf", "Clash Squad", "Custom")) { modeOpt ->
                                        androidx.compose.material3.FilterChip(
                                            selected = adminModeFilter == modeOpt,
                                            onClick = { adminModeFilter = modeOpt },
                                            label = { Text(modeOpt) },
                                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = EmeraldWin,
                                                selectedLabelColor = ArenaObsidian,
                                                containerColor = ArenaSlateDark,
                                                labelColor = TextSecondary
                                            )
                                        )
                                    }
                                }
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(listOf("All", "1vs1", "2vs2", "3vs3", "4vs4", "Full Map")) { fmtOpt ->
                                        androidx.compose.material3.FilterChip(
                                            selected = adminFormatFilter == fmtOpt,
                                            onClick = { adminFormatFilter = fmtOpt },
                                            label = { Text(fmtOpt) },
                                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BlazeOrange,
                                                selectedLabelColor = TextPrimary,
                                                containerColor = ArenaSlateDark,
                                                labelColor = TextSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        if (filteredAdminMatches.isEmpty()) {
                            item {
                                EmptyArenaState(
                                    title = "No Matches Published",
                                    subtitle = "Create Lone Wolf, Clash Squad, or Custom rooms above."
                                )
                            }
                        } else {
                            val activeSettings = (settingsState as? UiState.Success)?.data ?: AppSettings()
                            items(filteredAdminMatches, key = { it.id }) { match ->
                                AdminMatchCard(
                                    match = match,
                                    joinedPlayers = regMap[match.id] ?: emptyList(),
                                    isBusy = isBusy,
                                    settings = activeSettings,
                                    onUpdateRoom = { rid, rpass -> onUpdateRoom(match.id, rid, rpass) },
                                    onToggleStatus = { onToggleMatchStatus(match) },
                                    onPayPlayerClick = { reg -> onRequestPayPlayer(match, reg) },
                                    onDeleteRequest = { onRequestDeleteMatch(match) }
                                )
                            }
                        }
                    }
                }
            }

            AdminTab.DEPOSITS -> {
                item {
                    AdminDepositAlertsCard()
                }
                item {
                    val storeOrders = (storeOrdersState as? UiState.Success)?.data.orEmpty()
                    AdminStoreOrdersCard(
                        orders = storeOrders,
                        isBusy = isBusy,
                        onDeliverOrder = onFulfillStoreOrder,
                        onRejectOrder = onRejectStoreOrder
                    )
                }
                item {
                    val guideOrders = (proGuideOrdersState as? UiState.Success)?.data.orEmpty()
                    AdminProGuideOrdersCard(
                        orders = guideOrders,
                        isBusy = isBusy,
                        onApproveOrder = onApproveProGuideOrder,
                        onRejectOrder = onRejectProGuideOrder
                    )
                }
                when (depositsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = BlazeOrange) }
                    is UiState.Error -> item { ErrorBannerCard(depositsState.message) }
                    is UiState.Success -> {
                        if (depositsState.data.isEmpty()) {
                            item {
                                EmptyArenaState(
                                    title = "No Deposit Requests",
                                    subtitle = "Player UPI deposit requests will appear here in real time."
                                )
                            }
                        } else {
                            val activeSettings = (settingsState as? UiState.Success)?.data ?: AppSettings()
                            items(depositsState.data, key = { it.id }) { dep ->
                                AdminDepositCard(
                                    deposit = dep,
                                    settings = activeSettings,
                                    isBusy = isBusy,
                                    onApprove = { onApproveDeposit(dep) },
                                    onReject = { onRejectDeposit(dep.id) }
                                )
                            }
                        }
                    }
                }
            }

            AdminTab.WITHDRAWALS -> {
                item {
                    OwnerProfitWithdrawalsSection(
                        profitSummary = profitSummary,
                        ownerPayoutsState = ownerPayoutsState,
                        onWithdrawProfitClick = onOpenProfitWithdraw
                    )
                }
                item {
                    HorizontalDivider(color = ArenaSlateBorder, thickness = 1.dp)
                }
                item {
                    Text(
                        text = "Player Withdrawal Requests",
                        style = MaterialTheme.typography.titleMedium,
                        color = BlazeOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
                when (withdrawalsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = BlazeOrange) }
                    is UiState.Error -> item { ErrorBannerCard(withdrawalsState.message) }
                    is UiState.Success -> {
                        if (withdrawalsState.data.isEmpty()) {
                            item {
                                EmptyArenaState(
                                    title = "No Withdrawal Requests",
                                    subtitle = "Player prize withdrawal requests will appear here."
                                )
                            }
                        } else {
                            items(withdrawalsState.data, key = { it.id }) { wd ->
                                AdminWithdrawalCard(
                                    withdrawal = wd,
                                    isBusy = isBusy,
                                    onMarkPaid = { onMarkWithdrawalPaid(wd.id) },
                                    onRejectRefund = { onRejectWithdrawal(wd) }
                                )
                            }
                        }
                    }
                }
            }

            AdminTab.PLAYERS -> {
                item {
                    AdminAppReachCard(
                        usersState = usersState,
                        appInstallsState = appInstallsState,
                        apkDownloadsCount = apkDownloadsCount,
                        onRefreshApkDownloads = onRefreshApkDownloads
                    )
                }
                when (usersState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = BlazeOrange) }
                    is UiState.Error -> item { ErrorBannerCard(usersState.message) }
                    is UiState.Success -> {
                        if (usersState.data.isEmpty()) {
                            item {
                                EmptyArenaState(
                                    title = "No Registered Players",
                                    subtitle = "Players who sign in and complete their profile appear here."
                                )
                            }
                        } else {
                            items(usersState.data, key = { it.userId }) { user ->
                                AdminPlayerCard(
                                    player = user,
                                    onAdjustBalance = { onRequestWalletAdjust(user) }
                                )
                            }
                        }
                    }
                }
            }

            AdminTab.SETTINGS -> {
                item {
                    AdminTasksAndClaimsSection(
                        appTasksState = appTasksState,
                        taskClaimsState = taskClaimsState,
                        isBusy = isBusy,
                        onCreateTask = onCreateAppTask,
                        onToggleTaskActive = onToggleAppTask,
                        onDeleteTask = onDeleteAppTask,
                        onApproveClaim = onApproveTaskClaim,
                        onRejectClaim = onRejectTaskClaim
                    )
                }
                item {
                    val storeItems = (storeItemsState as? UiState.Success)?.data.orEmpty()
                    AdminStoreItemsCard(
                        items = storeItems,
                        isBusy = isBusy,
                        onSeedStarterPacks = onSeedStarterStoreItems,
                        onCreateItem = onCreateStoreItem,
                        onToggleItemActive = onToggleStoreItem,
                        onDeleteItem = onDeleteStoreItem
                    )
                }
                item {
                    val guides = (proGuidesState as? UiState.Success)?.data.orEmpty()
                    AdminProGuidesManageCard(
                        guides = guides,
                        isBusy = isBusy,
                        onSeedStarterGuides = onSeedStarterProGuides,
                        onCreateGuide = onCreateProGuide,
                        onToggleActive = onToggleProGuide,
                        onDeleteGuide = onDeleteProGuide
                    )
                }
                item {
                    val settings = (settingsState as? UiState.Success)?.data ?: AppSettings()
                    AdminSettingsCard(
                        initialSettings = settings,
                        isBusy = isBusy,
                        onSave = onSaveSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminDepositCard(
    deposit: DepositRequest,
    settings: AppSettings,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val isVipOrder = deposit.isVipPassOrder
    val isReferOrder = deposit.isReferPassOrder
    val isPassOrder = deposit.isPassOrder
    val previewBonus = if (isPassOrder) {
        0L
    } else if (deposit.status == "Pending") {
        settings.calculateDepositBonus(deposit.amount)
    } else {
        deposit.bonusAmount
    }
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isVipOrder -> CoinGold.copy(alpha = 0.72f)
                isReferOrder -> EmeraldWin.copy(alpha = 0.72f)
                else -> ArenaSlateBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_deposit_card_${deposit.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isPassOrder) {
                Surface(
                    color = (if (isVipOrder) CoinGold else EmeraldWin).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, (if (isVipOrder) CoinGold else EmeraldWin).copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isVipOrder) {
                            "👑 PRO VIP PASS ORDER • No Wallet Credit"
                        } else {
                            "⚡ 2X REFER PASS ORDER • No Wallet Credit"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVipOrder) CoinGold else EmeraldWin,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "₹${deposit.amount} • ${deposit.ign}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isVipOrder) CoinGold else EmeraldWin
                    )
                    Text(
                        text = "+91 ${deposit.phone} • Ref ID: ${deposit.utr}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextPrimary
                    )
                    if (previewBonus > 0L) {
                        val bonusLabel = if (deposit.status == "Pending") {
                            "Offer Preview (+${settings.depositBonusPercent}%): +₹$previewBonus Bonus -> Credit ₹${deposit.amount + previewBonus}"
                        } else {
                            "Credited with +₹$previewBonus Offer Bonus (Total ₹${deposit.amount + previewBonus})"
                        }
                        Text(
                            text = bonusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = CoinGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = formatTimestampShort(deposit.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StatusBadge(status = deposit.status)
            }

            if (deposit.status == "Pending") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isVipOrder) CoinGold else EmeraldWin,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_deposit_approve_${deposit.id}")
                    ) {
                        Text(
                            text = if (isPassOrder) "Verify UPI & Activate Pass" else "Approve",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onReject,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonReject,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_deposit_reject_${deposit.id}")
                    ) {
                        Text("Reject", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWithdrawalCard(
    withdrawal: WithdrawalRequest,
    isBusy: Boolean,
    onMarkPaid: () -> Unit,
    onRejectRefund: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val netPayout = withdrawal.resolvedNetPayout

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = Modifier.fillMaxWidth()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (withdrawal.feeAmount > 0L) {
                            "Pay Net ₹$netPayout • ${withdrawal.ign}"
                        } else {
                            "₹${withdrawal.amount} • ${withdrawal.ign}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = BlazeOrange
                    )
                    Text(
                        text = "UPI: ${withdrawal.upiId} • +91 ${withdrawal.phone}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = EmeraldWin
                    )
                    if (withdrawal.feeAmount > 0L) {
                        Text(
                            text = "Gross: ₹${withdrawal.amount} • Owner Fee Kept: ₹${withdrawal.feeAmount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = formatTimestampShort(withdrawal.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StatusBadge(status = withdrawal.status)
            }

            if (withdrawal.status == "Pending") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val uri = buildUpiPaymentUri(
                                upiId = withdrawal.upiId,
                                upiName = withdrawal.ign.ifBlank { "Firebattle Player" },
                                amount = netPayout,
                                transactionNote = "Firebattle Prize Payout"
                            )
                            try {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(uri)),
                                        "Pay ₹$netPayout to ${withdrawal.ign}"
                                    )
                                )
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(
                                    context,
                                    "No UPI app found. Copy UPI ID and pay manually.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        enabled = !isBusy && netPayout > 0L && withdrawal.upiId.contains("@"),
                        border = BorderStroke(1.dp, EmeraldWin),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_pay_upi_button_${withdrawal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = null,
                            tint = EmeraldWin,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pay ₹$netPayout via UPI",
                            color = EmeraldWin,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(withdrawal.upiId))
                            Toast.makeText(
                                context,
                                "Player UPI copied: ${withdrawal.upiId}",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_copy_wd_upi_${withdrawal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy player UPI ID",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onMarkPaid,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldWin,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Mark Paid", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRejectRefund,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonReject,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Reject & Refund", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAppReachCard(
    usersState: UiState<List<UserProfile>>,
    appInstallsState: UiState<List<AppInstall>>,
    apkDownloadsCount: Long?,
    onRefreshApkDownloads: () -> Unit
) {
    val usersCount = (usersState as? UiState.Success)?.data?.size ?: 0
    val installs = (appInstallsState as? UiState.Success)?.data.orEmpty()
    val phonesCount = installs.size
    val activeTodayCutoffMs = remember { System.currentTimeMillis() - 24L * 60L * 60L * 1000L }
    val activeTodayCount = remember(installs, activeTodayCutoffMs) {
        installs.count { item ->
            val ts = (item.lastActiveAt ?: item.firstSeenAt)?.toDate()?.time ?: 0L
            ts >= activeTodayCutoffMs
        }
    }

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_app_reach_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = null,
                        tint = EmeraldWin,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "App Installs & Active Players",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.Bold
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = onRefreshApkDownloads,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh APK downloads count",
                        tint = BlazeOrange,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = "APK Downloads",
                    value = apkDownloadsCount?.toString() ?: "--",
                    valueColor = CoinGold,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Phones Tracked",
                    value = "$phonesCount",
                    valueColor = EmeraldWin,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = "Registered",
                    value = "$usersCount",
                    valueColor = BlazeOrange,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Active (24h)",
                    value = "$activeTodayCount",
                    valueColor = EmeraldWin,
                    modifier = Modifier.weight(1f)
                )
            }

            if (installs.isNotEmpty()) {
                HorizontalDivider(color = ArenaSlateBorder)
                Text(
                    text = "Recent Phones (${installs.size} total)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                installs.take(5).forEach { device ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${device.deviceModel} • v${device.appVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatTimestampShort(device.lastActiveAt ?: device.firstSeenAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPlayerCard(
    player: UserProfile,
    onAdjustBalance: () -> Unit
) {
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${player.ign} (UID: ${player.gameUid})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "+91 ${player.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (player.referralCount > 0L || player.referralCode.isNotBlank()) {
                    Text(
                        text = "Code: ${player.referralCode.ifBlank { "-" }} • Ref: ${player.referralCount} (₹${player.referralEarnings})",
                        style = MaterialTheme.typography.labelSmall,
                        color = BlazeOrange
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${player.wallet}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldWin,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Win: ₹${player.winningBalance}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoinGold
                )
                Button(
                    onClick = onAdjustBalance,
                    colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Text("+/- Balance", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AdminEarningsOverviewCard(
    matchesState: UiState<List<TournamentMatch>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    allVipPassesState: UiState<List<VipPassPurchase>>,
    allReferPassesState: UiState<List<ReferPassPurchase>>,
    profitSummary: OwnerProfitSummary,
    onWithdrawProfitClick: () -> Unit
) {
    val feeRevenue = (withdrawalsState as? UiState.Success)?.data
        ?.filter { it.status != "Rejected" }
        ?.sumOf { it.feeAmount } ?: 0L
    val entryRevenue = (matchesState as? UiState.Success)?.data
        ?.sumOf { it.entry * it.joinedCount } ?: 0L
    val vipPasses = (allVipPassesState as? UiState.Success)?.data.orEmpty()
    val vipRevenue = remember(vipPasses) { vipPasses.sumOf { it.pricePaid } }
    val referPasses = (allReferPassesState as? UiState.Success)?.data.orEmpty()
    val referPassRevenue = remember(referPasses) { referPasses.sumOf { it.pricePaid } }

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_earnings_overview_card")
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
                Text(
                    text = stringResource(R.string.admin_revenue_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldWin,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Available: ₹${profitSummary.availableProfit}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldWin,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("UPI In", "₹${profitSummary.approvedDeposits}", EmeraldWin, Modifier.weight(1f))
                StatTile("Players Paid", "₹${profitSummary.paidWithdrawals}", BlazeOrange, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Owner Withdrawn", "₹${profitSummary.ownerWithdrawn}", TextPrimary, Modifier.weight(1f))
                StatTile("Available Profit", "₹${profitSummary.availableProfit}", EmeraldWin, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Entry Collected", "₹$entryRevenue", TextPrimary, Modifier.weight(1f))
                StatTile("Withdrawal Fees", "₹$feeRevenue", EmeraldWin, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("VIP Passes Sold", "${vipPasses.size}", CoinGold, Modifier.weight(1f))
                StatTile("VIP Revenue", "₹$vipRevenue", CoinGold, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Refer 2X Sold", "${referPasses.size}", EmeraldWin, Modifier.weight(1f))
                StatTile("Refer Pass Rev", "₹$referPassRevenue", EmeraldWin, Modifier.weight(1f))
            }
            Button(
                onClick = onWithdrawProfitClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldWin,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_withdraw_profit_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.admin_withdraw_profit_button)} (₹${profitSummary.availableProfit})",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AdminAdsAndBonusDashboardCard(
    settings: AppSettings,
    adRewardStates: List<AdRewardState>,
    dailyBonusStates: List<DailyBonusState>,
    taskClaims: List<TaskClaim>
) {
    val context = LocalContext.current
    val totalVideoAdsWatched = remember(adRewardStates) {
        adRewardStates.sumOf { it.totalAdsWatched.coerceAtLeast(0L) }
    }
    val totalVideoAdBonus = remember(adRewardStates) {
        adRewardStates.sumOf { it.totalAdEarnings.coerceAtLeast(0L) }
    }
    val totalSpinsCount = remember(dailyBonusStates) {
        dailyBonusStates.sumOf { it.totalSpins.coerceAtLeast(0L) }
    }
    val totalSpinBonus = remember(dailyBonusStates) {
        dailyBonusStates.sumOf { it.totalSpinEarnings.coerceAtLeast(0L) }
    }
    val totalCheckInsCount = remember(dailyBonusStates) {
        dailyBonusStates.sumOf { it.totalCheckIns.coerceAtLeast(0L) }
    }
    val totalStreakBonus = remember(dailyBonusStates) {
        dailyBonusStates.sumOf { it.totalStreakEarnings.coerceAtLeast(0L) }
    }
    val approvedTaskClaims = remember(taskClaims) {
        taskClaims.filter { it.status == "Approved" }
    }
    val totalTaskBonus = remember(approvedTaskClaims) {
        approvedTaskClaims.sumOf { it.rewardBonus.coerceAtLeast(0L) }
    }
    val totalBonusDistributed = totalVideoAdBonus + totalSpinBonus + totalTaskBonus + totalStreakBonus

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_ads_bonus_dashboard_card")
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
                Text(
                    text = "Ads, Spin & App Bonus Tracker",
                    style = MaterialTheme.typography.titleMedium,
                    color = CoinGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = CoinGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "₹$totalBonusDistributed Paid",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoinGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = "Video Ads ($totalVideoAdsWatched)",
                    value = "₹$totalVideoAdBonus",
                    valueColor = EmeraldWin,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Spin Ads/Wheel ($totalSpinsCount)",
                    value = "₹$totalSpinBonus",
                    valueColor = CoinGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label = "App Tasks (${approvedTaskClaims.size})",
                    value = "₹$totalTaskBonus",
                    valueColor = EmeraldWin,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "7-Day Streak ($totalCheckInsCount)",
                    value = "₹$totalStreakBonus",
                    valueColor = BlazeOrange,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = ArenaSlateSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ArenaSlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Owner Real Ad Revenue (Unity Game ID: ${settings.unityGameId.ifBlank { "Not set" }})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Video Ads + Spin Ads + Banner + Interstitial USD/INR earnings collect together in your Unity Cloud Monetization dashboard. App Offerwall payouts track in your Offerwall partner dashboard.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://cloud.unity.com")))
                    }
                },
                border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_open_unity_dashboard_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = null,
                    tint = CoinGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Open Unity Revenue Dashboard",
                    color = CoinGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OwnerProfitWithdrawalsSection(
    profitSummary: OwnerProfitSummary,
    ownerPayoutsState: UiState<List<OwnerPayout>>,
    onWithdrawProfitClick: () -> Unit
) {
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_owner_payouts_section")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_owner_payouts_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldWin,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Available: ₹${profitSummary.availableProfit} • Withdrawn: ₹${profitSummary.ownerWithdrawn}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Button(
                onClick = onWithdrawProfitClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldWin,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_tab_withdraw_profit_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.admin_withdraw_profit_button),
                    fontWeight = FontWeight.Bold
                )
            }

            when (ownerPayoutsState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(color = EmeraldWin, modifier = Modifier.size(24.dp))
                }
                is UiState.Error -> {
                    ErrorBannerCard(ownerPayoutsState.message)
                }
                is UiState.Success -> {
                    if (ownerPayoutsState.data.isEmpty()) {
                        Text(
                            text = "No owner profit withdrawals recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ownerPayoutsState.data.take(10).forEach { payout ->
                                Surface(
                                    color = ArenaSlateSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ArenaSlateBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "₹${payout.amount} -> ${payout.upiId}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = EmeraldWin,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (payout.note.isNotBlank()) {
                                                Text(
                                                    text = payout.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextPrimary
                                                )
                                            }
                                            Text(
                                                text = formatTimestampShort(payout.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        StatusBadge(status = "Paid")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerProfitWithdrawDialog(
    availableProfit: Long,
    defaultUpiId: String,
    defaultUpiName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amountText: String, upiId: String, note: String) -> Unit
) {
    val context = LocalContext.current
    var amountText by rememberSaveable { mutableStateOf("") }
    var upiId by rememberSaveable(defaultUpiId) { mutableStateOf(defaultUpiId) }
    var note by rememberSaveable { mutableStateOf("") }
    var localFeedback by remember { mutableStateOf("") }

    val parsedAmount = amountText.trim().toLongOrNull()
    val hasValidUpi = upiId.trim().length >= 3 && upiId.trim().contains("@")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Text(
                text = "Withdraw Organizer Profit",
                color = EmeraldWin,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available Profit: ₹$availableProfit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (availableProfit > 0L) {
                        TextButton(
                            onClick = { amountText = availableProfit.toString() },
                            modifier = Modifier.testTag("owner_withdraw_max_button")
                        ) {
                            Text("Max ₹$availableProfit", color = BlazeOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_withdraw_amount_input")
                )
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it.take(80) },
                    label = { Text("Destination UPI ID") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_withdraw_upi_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(100) },
                    label = { Text("Note (Optional, e.g. Weekly Profit)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_withdraw_note_input")
                )
                if (hasValidUpi && parsedAmount != null && parsedAmount > 0L) {
                    OutlinedButton(
                        onClick = {
                            val uri = buildUpiPaymentUri(
                                upiId = upiId.trim(),
                                upiName = defaultUpiName,
                                amount = parsedAmount
                            )
                            try {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(uri)),
                                        "Transfer via UPI App"
                                    )
                                )
                            } catch (_: ActivityNotFoundException) {
                                localFeedback = "No UPI app found on this device. Record payout manually below."
                            }
                        },
                        border = BorderStroke(1.dp, BlazeOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("owner_withdraw_open_upi_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = null,
                            tint = BlazeOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open UPI App for ₹$parsedAmount", color = BlazeOrange)
                    }
                }
                if (localFeedback.isNotBlank()) {
                    Text(
                        text = localFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = BlazeOrange
                    )
                }
                Text(
                    text = "Records an immutable payout entry in Firestore so Available Profit stays accurate.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = { onConfirm(amountText, upiId, note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldWin,
                    contentColor = ArenaObsidian
                ),
                modifier = Modifier.testTag("owner_withdraw_confirm_button")
            ) {
                Text("Record & Withdraw", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AdminSettingsCard(
    initialSettings: AppSettings,
    isBusy: Boolean,
    onSave: (AdminSettingsDraft) -> Unit
) {
    var upiId by rememberSaveable(initialSettings.upiId) { mutableStateOf(initialSettings.upiId) }
    var upiName by rememberSaveable(initialSettings.upiName) { mutableStateOf(initialSettings.upiName) }
    var adminPhone by rememberSaveable(initialSettings.adminPhone) { mutableStateOf(initialSettings.adminPhone) }
    var referralBonus by rememberSaveable(initialSettings.referralBonus) {
        mutableStateOf(initialSettings.referralBonus.toString())
    }
    var appDownloadUrl by rememberSaveable(initialSettings.appDownloadUrl) {
        mutableStateOf(initialSettings.appDownloadUrl)
    }
    var withdrawalFeePercent by rememberSaveable(initialSettings.withdrawalFeePercent) {
        mutableStateOf(initialSettings.withdrawalFeePercent.toString())
    }
    var minWithdrawal by rememberSaveable(initialSettings.minWithdrawal) {
        mutableStateOf(initialSettings.minWithdrawal.toString())
    }
    var sponsorTitle by rememberSaveable(initialSettings.sponsorTitle) {
        mutableStateOf(initialSettings.sponsorTitle)
    }
    var sponsorSubtitle by rememberSaveable(initialSettings.sponsorSubtitle) {
        mutableStateOf(initialSettings.sponsorSubtitle)
    }
    var sponsorUrl by rememberSaveable(initialSettings.sponsorUrl) {
        mutableStateOf(initialSettings.sponsorUrl)
    }
    var depositBonusPercent by rememberSaveable(initialSettings.depositBonusPercent) {
        mutableStateOf(initialSettings.depositBonusPercent.toString())
    }
    var depositOfferMinAmount by rememberSaveable(initialSettings.depositOfferMinAmount) {
        mutableStateOf(initialSettings.depositOfferMinAmount.toString())
    }
    var depositOfferLabel by rememberSaveable(initialSettings.depositOfferLabel) {
        mutableStateOf(initialSettings.depositOfferLabel)
    }
    var adsEnabled by rememberSaveable(initialSettings.adsEnabled) {
        mutableStateOf(initialSettings.adsEnabled)
    }
    var adsTestMode by rememberSaveable(initialSettings.adsTestMode) {
        mutableStateOf(initialSettings.adsTestMode)
    }
    var unityGameId by rememberSaveable(initialSettings.unityGameId) {
        mutableStateOf(initialSettings.unityGameId)
    }
    var unityBannerPlacementId by rememberSaveable(initialSettings.unityBannerPlacementId) {
        mutableStateOf(initialSettings.unityBannerPlacementId.ifBlank { "Banner_Android" })
    }
    var unityInterstitialPlacementId by rememberSaveable(initialSettings.unityInterstitialPlacementId) {
        mutableStateOf(initialSettings.unityInterstitialPlacementId.ifBlank { "Interstitial_Android" })
    }
    var unityRewardedPlacementId by rememberSaveable(initialSettings.unityRewardedPlacementId) {
        mutableStateOf(initialSettings.unityRewardedPlacementId.ifBlank { "Rewarded_Android" })
    }
    var adRewardAmount by rememberSaveable(initialSettings.adRewardAmount) {
        mutableStateOf(initialSettings.adRewardAmount.toString())
    }
    var dailyAdLimit by rememberSaveable(initialSettings.dailyAdLimit) {
        mutableStateOf(initialSettings.dailyAdLimit.toString())
    }
    var dailyStreakEnabled by rememberSaveable(initialSettings.dailyStreakEnabled) {
        mutableStateOf(initialSettings.dailyStreakEnabled)
    }
    var dailyStreakBaseReward by rememberSaveable(initialSettings.dailyStreakBaseReward) {
        mutableStateOf(initialSettings.dailyStreakBaseReward.toString())
    }
    var dailyStreakDay7Reward by rememberSaveable(initialSettings.dailyStreakDay7Reward) {
        mutableStateOf(initialSettings.dailyStreakDay7Reward.toString())
    }
    var spinEnabled by rememberSaveable(initialSettings.spinEnabled) {
        mutableStateOf(initialSettings.spinEnabled)
    }
    var dailyFreeSpins by rememberSaveable(initialSettings.dailyFreeSpins) {
        mutableStateOf(initialSettings.dailyFreeSpins.toString())
    }
    var dailyAdSpins by rememberSaveable(initialSettings.dailyAdSpins) {
        mutableStateOf(initialSettings.dailyAdSpins.toString())
    }
    var spinMaxReward by rememberSaveable(initialSettings.spinMaxReward) {
        mutableStateOf(initialSettings.spinMaxReward.toString())
    }
    var tasksEnabled by rememberSaveable(initialSettings.tasksEnabled) {
        mutableStateOf(initialSettings.tasksEnabled)
    }
    var offerwallUrl by rememberSaveable(initialSettings.offerwallUrl) {
        mutableStateOf(initialSettings.offerwallUrl)
    }
    var vipPassEnabled by rememberSaveable(initialSettings.vipPassEnabled) {
        mutableStateOf(initialSettings.vipPassEnabled)
    }
    var vipPassPrice by rememberSaveable(initialSettings.vipPassPrice) {
        mutableStateOf(initialSettings.vipPassPrice.toString())
    }
    var vipPassDays by rememberSaveable(initialSettings.vipPassDays) {
        mutableStateOf(initialSettings.vipPassDays.toString())
    }
    var referPassEnabled by rememberSaveable(initialSettings.referPassEnabled) {
        mutableStateOf(initialSettings.referPassEnabled)
    }
    var referPassPrice by rememberSaveable(initialSettings.referPassPrice) {
        mutableStateOf(initialSettings.referPassPrice.toString())
    }
    var referPassDays by rememberSaveable(initialSettings.referPassDays) {
        mutableStateOf(initialSettings.referPassDays.toString())
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldWin,
        unfocusedBorderColor = ArenaSlateBorder,
        focusedContainerColor = ArenaSlateSurface,
        unfocusedContainerColor = ArenaSlateSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "UPI, Monetization & Referral Config",
                style = MaterialTheme.typography.titleLarge,
                color = BlazeOrange
            )
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.take(80) },
                label = { Text("Your UPI ID") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = upiName,
                onValueChange = { upiName = it.take(60) },
                label = { Text("Receiver Name") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = adminPhone,
                onValueChange = { adminPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                label = { Text("Admin Contact Phone (10-digit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = withdrawalFeePercent,
                    onValueChange = { withdrawalFeePercent = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Withdraw Fee (0-20%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_withdrawal_fee_input")
                )
                OutlinedTextField(
                    value = minWithdrawal,
                    onValueChange = { minWithdrawal = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Min Withdraw (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_min_withdrawal_input")
                )
            }
            OutlinedTextField(
                value = referralBonus,
                onValueChange = { referralBonus = it.filter { ch -> ch.isDigit() }.take(4) },
                label = { Text("Referral Bonus per Invite (₹0 - ₹1000)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_referral_bonus_input")
            )
            OutlinedTextField(
                value = appDownloadUrl,
                onValueChange = { appDownloadUrl = it.take(300) },
                label = { Text("App Download / Referral Link (https://...)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_app_download_url_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "firebetal.com" to CUSTOM_DOMAIN_URL,
                    "Vercel" to LEGACY_VERCEL_URL,
                    "GitHub Pages" to LEGACY_GITHUB_PAGES_URL
                ).forEach { (label, presetUrl) ->
                    OutlinedButton(
                        onClick = { appDownloadUrl = presetUrl },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (appDownloadUrl.trim().trimEnd('/').equals(presetUrl.trimEnd('/'), ignoreCase = true)) {
                                EmeraldWin
                            } else {
                                ArenaSlateBorder
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = "Partner / Sponsor Banner (Monetize Ad Slot)",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldWin,
                modifier = Modifier.padding(top = 4.dp)
            )
            OutlinedTextField(
                value = sponsorTitle,
                onValueChange = { sponsorTitle = it.take(100) },
                label = { Text("Sponsor Headline (Optional)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sponsor_title_input")
            )
            OutlinedTextField(
                value = sponsorSubtitle,
                onValueChange = { sponsorSubtitle = it.take(180) },
                label = { Text("Sponsor Description (Optional)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sponsor_subtitle_input")
            )
            OutlinedTextField(
                value = sponsorUrl,
                onValueChange = { sponsorUrl = it.take(300) },
                label = { Text("Sponsor Link (https://... Optional)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sponsor_url_input")
            )

            Text(
                text = "Add Money Offer (Deposit Bonus %)",
                style = MaterialTheme.typography.titleMedium,
                color = CoinGold,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("0", "5", "10", "15", "20").forEach { pctPreset ->
                    val isSelected = (depositBonusPercent.toLongOrNull() ?: 0L).toString() == pctPreset
                    FilterChip(
                        selected = isSelected,
                        onClick = { depositBonusPercent = pctPreset },
                        label = {
                            Text(
                                text = if (pctPreset == "0") "Off" else "+$pctPreset%",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoinGold,
                            selectedLabelColor = ArenaObsidian,
                            containerColor = ArenaSlateSurface,
                            labelColor = TextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = ArenaSlateBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = depositBonusPercent,
                    onValueChange = { depositBonusPercent = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Bonus % (0-100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_deposit_bonus_percent_input")
                )
                OutlinedTextField(
                    value = depositOfferMinAmount,
                    onValueChange = { depositOfferMinAmount = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Min Deposit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_deposit_offer_min_input")
                )
            }
            OutlinedTextField(
                value = depositOfferLabel,
                onValueChange = { depositOfferLabel = it.take(80) },
                label = { Text("Offer Banner Title (Optional)") },
                placeholder = { Text("e.g. Diwali Offer: +10% Extra Bonus!", color = TextMuted) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_deposit_offer_label_input")
            )
            val previewPct = (depositBonusPercent.toLongOrNull() ?: 0L).coerceIn(0L, 100L)
            val previewMin = (depositOfferMinAmount.toLongOrNull() ?: 0L).coerceAtLeast(0L)
            if (previewPct > 0L) {
                val sampleAmt = maxOf(100L, previewMin)
                val sampleBonus = (sampleAmt * previewPct) / 100L
                Surface(
                    color = EmeraldWin.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Offer Preview: Player pays ₹$sampleAmt -> gets ₹$sampleAmt + ₹$sampleBonus Bonus = ₹${sampleAmt + sampleBonus} total",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = "Unity Ads Revenue (100% Admin Payout)",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldWin,
                modifier = Modifier.padding(top = 6.dp)
            )
            Surface(
                color = ArenaSlateSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (adsEnabled) EmeraldWin.copy(alpha = 0.6f) else ArenaSlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show LevelPlay Multi-Network Ads (Unity + AppLovin + Mintegral)",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Runs Unity Ads, AppLovin & Mintegral together via LevelPlay Mediation for highest eCPM bidding across Banner, Interstitial & Rewarded Video.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = adsEnabled,
                            onCheckedChange = { adsEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = EmeraldWin
                            ),
                            modifier = Modifier.testTag("settings_ads_enabled_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Test Mode (Keep OFF when live)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Enable while testing so Unity shows test ads safely.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = adsTestMode,
                            onCheckedChange = { adsTestMode = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = CoinGold
                            ),
                            modifier = Modifier.testTag("settings_ads_test_mode_switch")
                        )
                    }
                }
            }
            OutlinedTextField(
                value = unityGameId,
                onValueChange = { ch -> unityGameId = ch.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(32) },
                label = { Text("Unity Game ID or LevelPlay App Key") },
                placeholder = { Text("e.g. LevelPlay App Key or 5721940", color = TextMuted) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_unity_game_id_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = unityBannerPlacementId,
                    onValueChange = { unityBannerPlacementId = it.take(60) },
                    label = { Text("Banner ID / Ad Unit") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_unity_banner_id_input")
                )
                OutlinedTextField(
                    value = unityInterstitialPlacementId,
                    onValueChange = { unityInterstitialPlacementId = it.take(60) },
                    label = { Text("Interstitial ID / Ad Unit") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_unity_interstitial_id_input")
                )
            }
            OutlinedTextField(
                value = unityRewardedPlacementId,
                onValueChange = { unityRewardedPlacementId = it.take(60) },
                label = { Text("Rewarded Video ID / Ad Unit (Watch & Earn)") },
                placeholder = { Text("Rewarded_Android", color = TextMuted) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_unity_rewarded_id_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = adRewardAmount,
                    onValueChange = { adRewardAmount = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Reward / Ad (₹0-10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_ad_reward_amount_input")
                )
                OutlinedTextField(
                    value = dailyAdLimit,
                    onValueChange = { dailyAdLimit = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Daily Limit (0-20)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_daily_ad_limit_input")
                )
            }
            val previewAdReward = (adRewardAmount.toLongOrNull() ?: 0L).coerceIn(0L, 10L)
            val previewDailyAds = (dailyAdLimit.toLongOrNull() ?: 0L).coerceIn(0L, 20L)
            if (adsEnabled && previewAdReward > 0L && previewDailyAds > 0L) {
                Surface(
                    color = CoinGold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Watch & Earn: $previewDailyAds ads/day × ₹$previewAdReward = ₹${previewDailyAds * previewAdReward}/day Bonus (Used for Tournaments & Matches only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoinGold,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            if (adsEnabled && unityGameId.trim().isNotEmpty()) {
                val adminCtx = LocalContext.current
                val videoAdStatus by UnityAdsController.interstitialStatus.collectAsStateWithLifecycle()
                val rewardedAdStatus by UnityAdsController.rewardedStatus.collectAsStateWithLifecycle()
                val previewSettings = remember(
                    adsEnabled,
                    adsTestMode,
                    unityGameId,
                    unityBannerPlacementId,
                    unityInterstitialPlacementId,
                    unityRewardedPlacementId,
                    previewAdReward,
                    previewDailyAds
                ) {
                    initialSettings.copy(
                        adsEnabled = true,
                        adsTestMode = adsTestMode,
                        unityGameId = unityGameId.trim(),
                        unityBannerPlacementId = unityBannerPlacementId.trim().ifBlank { "Banner_Android" },
                        unityInterstitialPlacementId = unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" },
                        unityRewardedPlacementId = unityRewardedPlacementId.trim().ifBlank { "Rewarded_Android" },
                        adRewardAmount = previewAdReward,
                        dailyAdLimit = previewDailyAds
                    )
                }
                LaunchedEffect(
                    previewSettings.unityGameId,
                    previewSettings.adsTestMode,
                    previewSettings.unityInterstitialPlacementId,
                    previewSettings.unityRewardedPlacementId
                ) {
                    UnityAdsController.syncAndPreload(adminCtx, previewSettings)
                }
                Surface(
                    color = ArenaSlateSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = EmeraldWin.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Mediation Adapters Active: Unity Ads + AppLovin + Mintegral (Auto Highest-Bid Auction). Enter your LevelPlay App Key above & link AppLovin + Mintegral inside the LevelPlay dashboard.",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Interstitial Ad Status",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = videoAdStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = { UnityAdsController.showInterstitialNow(adminCtx, previewSettings) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, EmeraldWin),
                                modifier = Modifier.testTag("settings_test_video_ad_button")
                            ) {
                                Text(
                                    text = "Test Interstitial",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldWin,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Rewarded Ad Status (Watch & Earn)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = rewardedAdStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = { UnityAdsController.showRewardedNow(adminCtx, previewSettings) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CoinGold),
                                modifier = Modifier.testTag("settings_test_rewarded_ad_button")
                            ) {
                                Text(
                                    text = "Test Rewarded",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoinGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Daily Check-in Streak & Lucky Spin (Player Retention)",
                style = MaterialTheme.typography.titleMedium,
                color = BlazeOrange,
                modifier = Modifier.padding(top = 6.dp)
            )
            Surface(
                color = ArenaSlateSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (dailyStreakEnabled || spinEnabled) CoinGold.copy(alpha = 0.5f) else ArenaSlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "7-Day Daily Check-in Streak",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Gives Day 1..Day 7 Bonus (used for Tournaments & Matches only, non-withdrawable).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = dailyStreakEnabled,
                            onCheckedChange = { dailyStreakEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = BlazeOrange
                            ),
                            modifier = Modifier.testTag("settings_daily_streak_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = dailyStreakBaseReward,
                            onValueChange = { dailyStreakBaseReward = it.filter { ch -> ch.isDigit() }.take(1) },
                            label = { Text("Day 1 Base (₹1-5)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_streak_base_input")
                        )
                        OutlinedTextField(
                            value = dailyStreakDay7Reward,
                            onValueChange = { dailyStreakDay7Reward = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Day 7 Mega (₹1-50)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_streak_day7_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lucky Spin & Win Wheel",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Daily free spin + extra spins unlocked via Rewarded Video Ads.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = spinEnabled,
                            onCheckedChange = { spinEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = CoinGold
                            ),
                            modifier = Modifier.testTag("settings_spin_enabled_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dailyFreeSpins,
                            onValueChange = { dailyFreeSpins = it.filter { ch -> ch.isDigit() }.take(1) },
                            label = { Text("Free (0-5)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_free_spins_input")
                        )
                        OutlinedTextField(
                            value = dailyAdSpins,
                            onValueChange = { dailyAdSpins = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Ad Spins") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_ad_spins_input")
                        )
                        OutlinedTextField(
                            value = spinMaxReward,
                            onValueChange = { spinMaxReward = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Max ₹ (1-50)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_spin_max_input")
                        )
                    }
                    val previewBase = (dailyStreakBaseReward.toLongOrNull() ?: 1L).coerceIn(1L, 5L)
                    val previewDay7 = (dailyStreakDay7Reward.toLongOrNull() ?: 10L).coerceIn(1L, 50L)
                    val previewWeekPool = (1L..6L).sumOf { it * previewBase } + previewDay7
                    val previewFree = (dailyFreeSpins.toLongOrNull() ?: 1L).coerceIn(0L, 5L)
                    val previewAdSpins = (dailyAdSpins.toLongOrNull() ?: 2L).coerceIn(0L, 10L)
                    val previewMaxSpin = (spinMaxReward.toLongOrNull() ?: 10L).coerceIn(1L, 50L)
                    Text(
                        text = "Streak: ₹$previewBase..₹${6 * previewBase} + Day 7 ₹$previewDay7 (₹$previewWeekPool/wk) • Spin: $previewFree Free + $previewAdSpins Ad Spins (₹1–₹$previewMaxSpin)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "Install & Earn Tasks & Offerwall (CPA Affiliate Revenue)",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldWin,
                modifier = Modifier.padding(top = 6.dp)
            )
            Surface(
                color = ArenaSlateSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (tasksEnabled) EmeraldWin.copy(alpha = 0.55f) else ArenaSlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show Install & Earn Tasks Section",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Lets players install partner apps & register for Bonus cash.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = tasksEnabled,
                            onCheckedChange = { tasksEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = EmeraldWin
                            ),
                            modifier = Modifier.testTag("settings_tasks_enabled_switch")
                        )
                    }
                    OutlinedTextField(
                        value = offerwallUrl,
                        onValueChange = { offerwallUrl = it.take(350) },
                        label = { Text("Offerwall URL (Optional, supports {USER_ID})") },
                        placeholder = { Text("https://offerwall-network.com/wall?uid={USER_ID}", color = TextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_offerwall_url_input")
                    )
                }
            }

            Text(
                text = "👑 PRO VIP Battle Pass (100% Direct Admin Profit)",
                style = MaterialTheme.typography.titleMedium,
                color = CoinGold,
                modifier = Modifier.padding(top = 6.dp)
            )
            Surface(
                color = ArenaSlateSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (vipPassEnabled) CoinGold.copy(alpha = 0.7f) else ArenaSlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_vip_pass_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable PRO VIP Battle Pass",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Players pay via direct UPI (verified in Deposits) for 50% fee off, 2X scratch & PRO Booyah track.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = vipPassEnabled,
                            onCheckedChange = { vipPassEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = CoinGold
                            ),
                            modifier = Modifier.testTag("settings_vip_pass_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = vipPassPrice,
                            onValueChange = { vipPassPrice = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Pass Price (₹19-999)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_vip_price_input")
                        )
                        OutlinedTextField(
                            value = vipPassDays,
                            onValueChange = { vipPassDays = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Validity (7-90d)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_vip_days_input")
                        )
                    }
                    val previewPrice = (vipPassPrice.toLongOrNull() ?: 49L).coerceIn(19L, 999L)
                    val previewDays = (vipPassDays.toLongOrNull() ?: 30L).coerceIn(7L, 90L)
                    Text(
                        text = "Profit Forecast ($previewDays-day cycle): 10 VIPs = ₹${previewPrice * 10L} • 50 VIPs = ₹${previewPrice * 50L} • 100 VIPs = ₹${previewPrice * 100L}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "⚡ 2X Refer Pass (Earn Without Matches + Viral Growth)",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldWin,
                modifier = Modifier.padding(top = 6.dp)
            )
            Surface(
                color = ArenaSlateSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (referPassEnabled) EmeraldWin.copy(alpha = 0.7f) else ArenaSlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_refer_pass_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable 2X Refer Pass",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Players pay via direct UPI (verified in Deposits) to earn 2X bonus on every friend invite (invited friend gets 1X).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = referPassEnabled,
                            onCheckedChange = { referPassEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = EmeraldWin
                            ),
                            modifier = Modifier.testTag("settings_refer_pass_switch")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = referPassPrice,
                            onValueChange = { referPassPrice = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Pass Price (₹19-499)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_refer_price_input")
                        )
                        OutlinedTextField(
                            value = referPassDays,
                            onValueChange = { referPassDays = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Validity (7-90d)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_refer_days_input")
                        )
                    }
                    val previewReferPrice = (referPassPrice.toLongOrNull() ?: 29L).coerceIn(19L, 499L)
                    val previewReferDays = (referPassDays.toLongOrNull() ?: 30L).coerceIn(7L, 90L)
                    Text(
                        text = "Profit Forecast ($previewReferDays-day cycle): 10 Passes = ₹${previewReferPrice * 10L} • 50 Passes = ₹${previewReferPrice * 50L} • 100 Passes = ₹${previewReferPrice * 100L}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldWin,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        AdminSettingsDraft(
                            upiId = upiId,
                            upiName = upiName,
                            adminPhone = adminPhone,
                            referralBonusText = referralBonus,
                            appDownloadUrl = appDownloadUrl,
                            withdrawalFeePercentText = withdrawalFeePercent,
                            minWithdrawalText = minWithdrawal,
                            sponsorTitle = sponsorTitle,
                            sponsorSubtitle = sponsorSubtitle,
                            sponsorUrl = sponsorUrl,
                            depositBonusPercentText = depositBonusPercent,
                            depositOfferMinAmountText = depositOfferMinAmount,
                            depositOfferLabel = depositOfferLabel,
                            adsEnabled = adsEnabled,
                            adsTestMode = adsTestMode,
                            unityGameId = unityGameId,
                            unityBannerPlacementId = unityBannerPlacementId,
                            unityInterstitialPlacementId = unityInterstitialPlacementId,
                            unityRewardedPlacementId = unityRewardedPlacementId,
                            adRewardAmountText = adRewardAmount,
                            dailyAdLimitText = dailyAdLimit,
                            dailyStreakEnabled = dailyStreakEnabled,
                            dailyStreakBaseRewardText = dailyStreakBaseReward,
                            dailyStreakDay7RewardText = dailyStreakDay7Reward,
                            spinEnabled = spinEnabled,
                            dailyFreeSpinsText = dailyFreeSpins,
                            dailyAdSpinsText = dailyAdSpins,
                            spinMaxRewardText = spinMaxReward,
                            tasksEnabled = tasksEnabled,
                            offerwallUrl = offerwallUrl,
                            vipPassEnabled = vipPassEnabled,
                            vipPassPriceText = vipPassPrice,
                            vipPassDaysText = vipPassDays,
                            referPassEnabled = referPassEnabled,
                            referPassPriceText = referPassPrice,
                            referPassDaysText = referPassDays
                        )
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldWin,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_settings_button")
            ) {
                Text(stringResource(R.string.save_settings), fontWeight = FontWeight.Bold)
            }

            AdminUpiQrPreviewCard(
                upiId = upiId,
                upiName = upiName
            )
        }
    }
}

@Composable
private fun AdminTabIcon(
    tab: AdminTab,
    pendingDeposits: Int,
    pendingWithdrawals: Int,
    pendingTaskClaims: Int = 0
) {
    val icon = when (tab) {
        AdminTab.MATCHES -> Icons.Filled.EmojiEvents
        AdminTab.DEPOSITS -> Icons.Filled.ArrowDownward
        AdminTab.WITHDRAWALS -> Icons.Filled.ArrowUpward
        AdminTab.PLAYERS -> Icons.Filled.Group
        AdminTab.SETTINGS -> Icons.Filled.Settings
    }
    val badgeCount = when (tab) {
        AdminTab.DEPOSITS -> pendingDeposits
        AdminTab.WITHDRAWALS -> pendingWithdrawals
        AdminTab.SETTINGS -> pendingTaskClaims
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = BlazeOrange,
                    contentColor = TextPrimary
                ) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = adminTabLabel(tab))
        }
    } else {
        Icon(imageVector = icon, contentDescription = adminTabLabel(tab))
    }
}

@Composable
private fun adminTabLabel(tab: AdminTab): String = when (tab) {
    AdminTab.MATCHES -> stringResource(R.string.admin_tab_matches)
    AdminTab.DEPOSITS -> stringResource(R.string.admin_tab_deposits)
    AdminTab.WITHDRAWALS -> stringResource(R.string.admin_tab_withdrawals)
    AdminTab.PLAYERS -> stringResource(R.string.admin_tab_players)
    AdminTab.SETTINGS -> stringResource(R.string.admin_tab_settings)
}

@Composable
private fun AdminDepositAlertsCard() {
    val context = LocalContext.current
    var alertsEnabled by remember {
        mutableStateOf(AdminNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        alertsEnabled = AdminNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            AdminNotificationHelper.showTestAlert(context)
        }
    }

    Surface(
        color = ArenaSlateSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (alertsEnabled) EmeraldWin.copy(alpha = 0.45f) else BlazeOrange.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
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
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = if (alertsEnabled) EmeraldWin else BlazeOrange
                    )
                    Column {
                        Text(
                            text = if (alertsEnabled) "Top Phone Alerts Active" else "Enable Top Phone Alerts",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (alertsEnabled) {
                                "Whenever a player adds cash, a notification drops at the top of your phone."
                            } else {
                                "Allow notification permission so Add Cash alerts pop up at the top of your phone."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!alertsEnabled) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_enable_alerts_button")
                    ) {
                        Text("Allow Alerts", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        alertsEnabled = AdminNotificationHelper.hasNotificationPermission(context)
                        if (alertsEnabled) {
                            val sent = AdminNotificationHelper.showTestAlert(context)
                            Toast.makeText(
                                context,
                                if (sent) "Test notification sent! Check top of phone." else "Allow notifications in App Settings first.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    },
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_test_alert_button")
                ) {
                    Text("Test Top Alert", color = EmeraldWin, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
