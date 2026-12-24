package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AdminPushNotifier
import com.example.data.firebase.FirebattleRepository
import com.example.data.model.AdRewardState
import com.example.data.model.AppInstall
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.AutoMatchSchedule
import com.example.data.model.DailyBonusState
import com.example.data.model.DepositRequest
import com.example.data.model.MatchRegistration
import com.example.data.model.MatchStatus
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AdminSettingsDraft(
    val upiId: String,
    val upiName: String,
    val adminPhone: String,
    val referralBonusText: String,
    val appDownloadUrl: String,
    val withdrawalFeePercentText: String,
    val minWithdrawalText: String,
    val sponsorTitle: String,
    val sponsorSubtitle: String,
    val sponsorUrl: String,
    val depositBonusPercentText: String = "0",
    val depositOfferMinAmountText: String = "0",
    val depositOfferLabel: String = "",
    val adsEnabled: Boolean = false,
    val adsTestMode: Boolean = false,
    val unityGameId: String = "",
    val unityBannerPlacementId: String = "Banner_Android",
    val unityInterstitialPlacementId: String = "Interstitial_Android",
    val unityRewardedPlacementId: String = "Rewarded_Android",
    val adRewardAmountText: String = "1",
    val dailyAdLimitText: String = "5",
    val dailyStreakEnabled: Boolean = true,
    val dailyStreakBaseRewardText: String = "1",
    val dailyStreakDay7RewardText: String = "10",
    val spinEnabled: Boolean = true,
    val dailyFreeSpinsText: String = "1",
    val dailyAdSpinsText: String = "2",
    val spinMaxRewardText: String = "10",
    val tasksEnabled: Boolean = true,
    val offerwallUrl: String = "",
    val vipPassEnabled: Boolean = true,
    val vipPassPriceText: String = "49",
    val vipPassDaysText: String = "30",
    val referPassEnabled: Boolean = true,
    val referPassPriceText: String = "29",
    val referPassDaysText: String = "30"
)

class AdminViewModel(
    private val repository: FirebattleRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _apkDownloadsCount = MutableStateFlow<Long?>(null)
    val apkDownloadsCount: StateFlow<Long?> = _apkDownloadsCount.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettingsIfMissing()
        }
        refreshApkDownloadCount()
    }

    fun refreshApkDownloadCount() {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(GITHUB_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "Firebattle-Android")
                    }
                    try {
                        if (conn.responseCode != 200) return@runCatching null
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val assets = JSONObject(body).optJSONArray("assets") ?: return@runCatching 0L
                        var total = 0L
                        for (i in 0 until assets.length()) {
                            total += assets.optJSONObject(i)?.optLong("download_count", 0L) ?: 0L
                        }
                        total
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
            if (count != null) {
                _apkDownloadsCount.value = count
            }
        }
    }

    val allMatchesState: StateFlow<UiState<List<TournamentMatch>>> = repository.observeAllMatches(currentUserId)
        .toUiState("admin matches")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val registrationsByMatchState: StateFlow<UiState<Map<String, List<MatchRegistration>>>> =
        repository.observeAllRegistrations(currentUserId)
            .map { regs -> regs.groupBy { it.matchId } }
            .toUiState("registrations")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allDepositsState: StateFlow<UiState<List<DepositRequest>>> = repository.observeAllDeposits(currentUserId)
        .toUiState("deposits")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> = repository.observeAllWithdrawals(currentUserId)
        .toUiState("withdrawals")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allUsersState: StateFlow<UiState<List<UserProfile>>> = repository.observeAllUsers(currentUserId)
        .toUiState("players")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allAppInstallsState: StateFlow<UiState<List<AppInstall>>> = repository.observeAllAppInstalls(currentUserId)
        .toUiState("app installs")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val settingsState: StateFlow<UiState<AppSettings>> = repository.observeAppSettings(currentUserId)
        .toUiState("settings")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val ownerPayoutsState: StateFlow<UiState<List<OwnerPayout>>> = repository.observeOwnerPayouts(currentUserId)
        .toUiState("owner payouts")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allAppTasksState: StateFlow<UiState<List<AppTask>>> = repository.observeAllAppTasks(currentUserId)
        .toUiState("app tasks")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allTaskClaimsState: StateFlow<UiState<List<TaskClaim>>> = repository.observeAllTaskClaims(currentUserId)
        .toUiState("task claims")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allAdRewardStates: StateFlow<UiState<List<AdRewardState>>> = repository.observeAllAdRewardStates(currentUserId)
        .toUiState("ad rewards")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allDailyBonusStates: StateFlow<UiState<List<DailyBonusState>>> = repository.observeAllDailyBonusStates(currentUserId)
        .toUiState("daily bonus")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allVipPassesState: StateFlow<UiState<List<VipPassPurchase>>> = repository.observeAllVipPasses(currentUserId)
        .toUiState("vip passes")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allReferPassesState: StateFlow<UiState<List<ReferPassPurchase>>> = repository.observeAllReferPasses(currentUserId)
        .toUiState("refer passes")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allStoreItemsState: StateFlow<UiState<List<StoreItem>>> = repository.observeAllStoreItems(currentUserId)
        .toUiState("store packs")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allStoreOrdersState: StateFlow<UiState<List<StoreOrder>>> = repository.observeAllStoreOrders(currentUserId)
        .toUiState("store orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allProGuidesState: StateFlow<UiState<List<ProGuide>>> = repository.observeAllProGuides(currentUserId)
        .toUiState("pro guides")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val allProGuideOrdersState: StateFlow<UiState<List<ProGuideOrder>>> = repository.observeAllProGuideOrders(currentUserId)
        .toUiState("pro guide orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    fun createMatch(
        title: String,
        game: String,
        matchMode: String,
        teamFormat: String,
        matchTime: String,
        mapName: String,
        entryText: String,
        perKillText: String,
        prizeText: String,
        slotsText: String,
        rules: String = "",
        onSuccess: () -> Unit
    ) {
        val entry = entryText.trim().ifEmpty { "0" }.toLongOrNull()
        val perKill = perKillText.trim().ifEmpty { "0" }.toLongOrNull()
        val prize = prizeText.trim().ifEmpty { "0" }.toLongOrNull()
        val slots = slotsText.trim().toLongOrNull()

        if (entry == null || perKill == null || prize == null || slots == null) {
            _events.tryEmit("Enter valid numeric values for fees, prize, and slots.")
            return
        }

        runAction("Tournament published live!") {
            repository.createMatch(
                title = title,
                game = game,
                matchMode = matchMode,
                teamFormat = teamFormat,
                matchTime = matchTime,
                mapName = mapName,
                entry = entry,
                perKill = perKill,
                prize = prize,
                slots = slots,
                rules = rules
            ).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun updateRoomCredentials(matchId: String, roomId: String, roomPass: String) {
        val cleanRoomId = roomId.trim()
        val successMessage = if (cleanRoomId.isNotBlank()) {
            "Room ID & Password updated! Registered players notified."
        } else {
            "Room credentials cleared."
        }
        runAction(successMessage) {
            repository.updateRoomCredentials(matchId, roomId, roomPass).also { result ->
                if (result.isSuccess && cleanRoomId.isNotBlank()) {
                    viewModelScope.launch {
                        val idToken = runCatching {
                            Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                        }.getOrNull()
                        if (!idToken.isNullOrBlank()) {
                            AdminPushNotifier.notifyRoomReady(idToken, matchId)
                        }
                    }
                }
            }
        }
    }

    fun toggleMatchStatus(match: TournamentMatch) {
        val next = if (MatchStatus.fromRaw(match.status) == MatchStatus.LIVE) {
            MatchStatus.COMPLETED
        } else {
            MatchStatus.LIVE
        }
        runAction("Match marked ${next.wireValue}.") {
            repository.updateMatchStatus(match.id, next)
        }
    }

    fun deleteMatch(matchId: String) {
        runAction("Tournament deleted.") {
            repository.deleteMatch(matchId)
        }
    }

    fun syncAutoSlots(
        schedule: AutoMatchSchedule,
        suppressedIds: Set<String> = emptySet(),
        forceRecreate: Boolean = true,
        quietIfEmpty: Boolean = false
    ) {
        if (_isBusy.value && forceRecreate) return
        viewModelScope.launch {
            if (forceRecreate) _isBusy.value = true
            try {
                val result = repository.syncAutoScheduledMatches(
                    schedule = schedule,
                    suppressedIds = suppressedIds,
                    forceRecreate = forceRecreate
                )
                result.fold(
                    onSuccess = { res ->
                        if (forceRecreate || res.createdCount > 0 || res.cleanedCount > 0 || !quietIfEmpty) {
                            val parts = buildList {
                                if (res.createdCount > 0) add("${res.createdCount} created")
                                if (res.updatedCount > 0) add("${res.updatedCount} updated")
                                if (res.cleanedCount > 0) add("${res.cleanedCount} expired cleaned")
                            }
                            val msg = if (parts.isEmpty()) {
                                if (schedule.enabled) "All upcoming scheduled slots are already live!"
                                else "Auto-schedule saved (Paused)."
                            } else {
                                "Auto-Schedule: ${parts.joinToString(", ")}."
                            }
                            _events.tryEmit(msg)
                        }
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to sync auto slots.")
                    }
                )
            } finally {
                if (forceRecreate) _isBusy.value = false
            }
        }
    }

    fun clearEmptyAutoSlots() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.clearEmptyAutoScheduledMatches()
                result.fold(
                    onSuccess = { count ->
                        _events.tryEmit(
                            if (count > 0) "Removed $count empty auto-scheduled slots."
                            else "No empty auto-scheduled slots to remove."
                        )
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to clear empty auto slots.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun payMatchReward(
        matchId: String,
        registration: MatchRegistration,
        killsText: String,
        amountText: String,
        markWinner: Boolean,
        note: String,
        markMatchCompleted: Boolean,
        onSuccess: () -> Unit
    ) {
        val kills = killsText.trim().ifEmpty { "0" }.toLongOrNull()
        val amount = amountText.trim().toLongOrNull()
        if (kills == null || kills < 0L) {
            _events.tryEmit("Enter a valid non-negative number of kills.")
            return
        }
        if (amount == null || amount <= 0L) {
            _events.tryEmit("Enter a valid payout amount of ₹1 or more.")
            return
        }
        runAction("₹$amount credited to ${registration.ign}'s wallet!") {
            repository.payMatchRewardAtomic(
                matchId = matchId,
                registration = registration,
                killsCount = kills,
                prizeAmount = amount,
                markWinner = markWinner,
                note = note,
                markMatchCompleted = markMatchCompleted
            ).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun approveDeposit(deposit: DepositRequest) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.approveDepositAtomic(deposit)
                result.fold(
                    onSuccess = { bonus ->
                        val msg = when {
                            deposit.isVipPassOrder ->
                                "👑 PRO VIP Pass activated for ${deposit.ign} (₹${deposit.amount} UPI verified)!"
                            deposit.isReferPassOrder ->
                                "⚡ 2X Refer Pass activated for ${deposit.ign} (₹${deposit.amount} UPI verified)!"
                            bonus > 0L ->
                                "₹${deposit.amount} + ₹$bonus Offer Bonus = ₹${deposit.amount + bonus} credited to ${deposit.ign}!"
                            else ->
                                "₹${deposit.amount} credited to ${deposit.ign}!"
                        }
                        _events.tryEmit(msg)
                    },
                    onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Admin action failed.") }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun rejectDeposit(depositId: String) {
        runAction("Deposit request rejected.") {
            repository.rejectDeposit(depositId)
        }
    }

    fun markWithdrawalPaid(withdrawalId: String) {
        runAction("Withdrawal marked as Paid!") {
            repository.markWithdrawalPaid(withdrawalId)
        }
    }

    fun rejectAndRefundWithdrawal(withdrawal: WithdrawalRequest) {
        runAction("₹${withdrawal.amount} refunded to ${withdrawal.ign}!") {
            repository.rejectAndRefundWithdrawalAtomic(withdrawal)
        }
    }

    fun adjustUserWallet(
        user: UserProfile,
        deltaText: String,
        addAsWinning: Boolean = false,
        onSuccess: () -> Unit
    ) {
        val delta = deltaText.trim().toLongOrNull()
        if (delta == null || delta == 0L) {
            _events.tryEmit("Enter a valid non-zero amount (e.g. 50 or -50).")
            return
        }
        runAction("Updated ${user.ign}'s wallet!") {
            repository.adjustUserWalletAtomic(user.userId, delta, addAsWinning).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun withdrawOwnerProfit(
        amountText: String,
        upiId: String,
        note: String,
        availableProfit: Long,
        onSuccess: () -> Unit
    ) {
        val amount = amountText.trim().toLongOrNull()
        if (amount == null || amount <= 0L) {
            _events.tryEmit("Enter a valid positive profit withdrawal amount.")
            return
        }
        if (availableProfit > 0L && amount > availableProfit) {
            _events.tryEmit("Available organizer profit is ₹$availableProfit.")
            return
        }
        runAction("₹$amount profit withdrawal recorded!") {
            repository.recordOwnerProfitWithdrawal(amount, upiId, note).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun saveSettings(draft: AdminSettingsDraft) {
        val bonus = draft.referralBonusText.trim().ifEmpty { "0" }.toLongOrNull()
        val feePercent = draft.withdrawalFeePercentText.trim().ifEmpty { "0" }.toLongOrNull()
        val minWd = draft.minWithdrawalText.trim().ifEmpty { "50" }.toLongOrNull()
        val offerPercent = draft.depositBonusPercentText.trim().ifEmpty { "0" }.toLongOrNull()
        val offerMinAmount = draft.depositOfferMinAmountText.trim().ifEmpty { "0" }.toLongOrNull()
        val adRewardAmount = draft.adRewardAmountText.trim().ifEmpty { "0" }.toLongOrNull()
        val dailyAdLimit = draft.dailyAdLimitText.trim().ifEmpty { "0" }.toLongOrNull()
        val streakBaseReward = draft.dailyStreakBaseRewardText.trim().ifEmpty { "1" }.toLongOrNull()
        val streakDay7Reward = draft.dailyStreakDay7RewardText.trim().ifEmpty { "10" }.toLongOrNull()
        val freeSpins = draft.dailyFreeSpinsText.trim().ifEmpty { "0" }.toLongOrNull()
        val adSpins = draft.dailyAdSpinsText.trim().ifEmpty { "0" }.toLongOrNull()
        val spinMax = draft.spinMaxRewardText.trim().ifEmpty { "10" }.toLongOrNull()
        val vipPrice = draft.vipPassPriceText.trim().ifEmpty { "49" }.toLongOrNull()
        val vipDays = draft.vipPassDaysText.trim().ifEmpty { "30" }.toLongOrNull()
        val referPassPrice = draft.referPassPriceText.trim().ifEmpty { "29" }.toLongOrNull()
        val referPassDays = draft.referPassDaysText.trim().ifEmpty { "30" }.toLongOrNull()
        if (bonus == null) {
            _events.tryEmit("Enter a valid numeric referral bonus (₹0 - ₹1000).")
            return
        }
        if (feePercent == null || feePercent !in 0L..20L) {
            _events.tryEmit("Platform withdrawal fee must be between 0% and 20%.")
            return
        }
        if (minWd == null || minWd !in 1L..5000L) {
            _events.tryEmit("Minimum withdrawal must be between ₹1 and ₹5,000.")
            return
        }
        if (offerPercent == null || offerPercent !in 0L..100L) {
            _events.tryEmit("Add Money offer bonus must be between 0% and 100%.")
            return
        }
        if (offerMinAmount == null || offerMinAmount !in 0L..100_000L) {
            _events.tryEmit("Minimum deposit for offer must be between ₹0 and ₹1,00,000.")
            return
        }
        if (adRewardAmount == null || adRewardAmount !in 0L..10L) {
            _events.tryEmit("Watch & Earn reward per ad must be between ₹0 and ₹10.")
            return
        }
        if (dailyAdLimit == null || dailyAdLimit !in 0L..20L) {
            _events.tryEmit("Daily Watch & Earn ad limit must be between 0 and 20.")
            return
        }
        if (streakBaseReward == null || streakBaseReward !in 1L..5L) {
            _events.tryEmit("Daily streak Day 1 reward must be between ₹1 and ₹5.")
            return
        }
        if (streakDay7Reward == null || streakDay7Reward !in 1L..50L) {
            _events.tryEmit("Daily streak Day 7 mega bonus must be between ₹1 and ₹50.")
            return
        }
        if (freeSpins == null || freeSpins !in 0L..5L) {
            _events.tryEmit("Daily free spins must be between 0 and 5.")
            return
        }
        if (adSpins == null || adSpins !in 0L..10L) {
            _events.tryEmit("Daily ad spins must be between 0 and 10.")
            return
        }
        if (spinMax == null || spinMax !in 1L..50L) {
            _events.tryEmit("Spin wheel max reward must be between ₹1 and ₹50.")
            return
        }
        if (vipPrice == null || vipPrice !in 19L..999L) {
            _events.tryEmit("PRO VIP Pass price must be between ₹19 and ₹999.")
            return
        }
        if (vipDays == null || vipDays !in 7L..90L) {
            _events.tryEmit("PRO VIP Pass validity must be between 7 and 90 days.")
            return
        }
        if (referPassPrice == null || referPassPrice !in 19L..499L) {
            _events.tryEmit("2X Refer Pass price must be between ₹19 and ₹499.")
            return
        }
        if (referPassDays == null || referPassDays !in 7L..90L) {
            _events.tryEmit("2X Refer Pass validity must be between 7 and 90 days.")
            return
        }
        runAction("Settings saved to Firestore!") {
            repository.saveAppSettings(
                upiId = draft.upiId,
                upiName = draft.upiName,
                adminPhone = draft.adminPhone,
                referralBonus = bonus,
                appDownloadUrl = draft.appDownloadUrl,
                withdrawalFeePercent = feePercent,
                minWithdrawal = minWd,
                sponsorTitle = draft.sponsorTitle,
                sponsorSubtitle = draft.sponsorSubtitle,
                sponsorUrl = draft.sponsorUrl,
                depositBonusPercent = offerPercent,
                depositOfferMinAmount = offerMinAmount,
                depositOfferLabel = draft.depositOfferLabel,
                adsEnabled = draft.adsEnabled,
                adsTestMode = draft.adsTestMode,
                unityGameId = draft.unityGameId,
                unityBannerPlacementId = draft.unityBannerPlacementId,
                unityInterstitialPlacementId = draft.unityInterstitialPlacementId,
                unityRewardedPlacementId = draft.unityRewardedPlacementId,
                adRewardAmount = adRewardAmount,
                dailyAdLimit = dailyAdLimit,
                dailyStreakEnabled = draft.dailyStreakEnabled,
                dailyStreakBaseReward = streakBaseReward,
                dailyStreakDay7Reward = streakDay7Reward,
                spinEnabled = draft.spinEnabled,
                dailyFreeSpins = freeSpins,
                dailyAdSpins = adSpins,
                spinMaxReward = spinMax,
                tasksEnabled = draft.tasksEnabled,
                offerwallUrl = draft.offerwallUrl,
                vipPassEnabled = draft.vipPassEnabled,
                vipPassPrice = vipPrice,
                vipPassDays = vipDays,
                referPassEnabled = draft.referPassEnabled,
                referPassPrice = referPassPrice,
                referPassDays = referPassDays
            )
        }
    }

    fun createAppTask(
        title: String,
        description: String,
        actionUrl: String,
        rewardBonusText: String,
        proofHint: String,
        badge: String,
        onSuccess: () -> Unit = {}
    ) {
        val rewardBonus = rewardBonusText.trim().toLongOrNull()
        if (rewardBonus == null || rewardBonus !in 1L..500L) {
            _events.tryEmit("Enter a valid player bonus reward between ₹1 and ₹500.")
            return
        }
        runAction("Partner App Offer '$title' published live!") {
            repository.createAppTask(
                title = title,
                description = description,
                actionUrl = actionUrl,
                rewardBonus = rewardBonus,
                proofHint = proofHint,
                badge = badge
            ).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun toggleAppTaskActive(task: AppTask) {
        val next = !task.active
        val label = if (next) "activated" else "paused"
        runAction("${task.title} $label.") {
            repository.toggleAppTaskActive(task.id, next)
        }
    }

    fun deleteAppTask(taskId: String) {
        runAction("Partner App Offer deleted.") {
            repository.deleteAppTask(taskId)
        }
    }

    fun approveTaskClaim(claim: TaskClaim, note: String = "") {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.approveTaskClaimAtomic(claim, note)
                result.fold(
                    onSuccess = { bonus ->
                        _events.tryEmit("✅ ₹$bonus Bonus credited to ${claim.ign} for ${claim.taskTitle}!")
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to approve task claim.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun rejectTaskClaim(claimId: String, note: String = "") {
        runAction("Task claim marked Rejected.") {
            repository.rejectTaskClaim(claimId, note)
        }
    }

    fun createStoreItem(
        title: String,
        category: String,
        gameOrPlatform: String,
        priceText: String,
        badge: String,
        deliveryNote: String,
        onSuccess: () -> Unit
    ) {
        val price = priceText.trim().toLongOrNull()
        if (price == null || price !in 10L..20000L) {
            _events.tryEmit("Enter a valid price between ₹10 and ₹20,000.")
            return
        }
        runAction("Store pack added!") {
            repository.createStoreItem(title, category, gameOrPlatform, price, badge, deliveryNote).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun seedStarterStoreItems() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.seedStarterStoreItems()
                res.fold(
                    onSuccess = { count ->
                        val msg = if (count > 0) "$count popular packs added to Store!" else "Popular packs are already added."
                        _events.tryEmit(msg)
                    },
                    onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Failed to add starter packs.") }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleStoreItemActive(item: StoreItem) {
        runAction(if (item.active) "Pack paused." else "Pack live!") {
            repository.toggleStoreItemActive(item.id, !item.active)
        }
    }

    fun deleteStoreItem(itemId: String) {
        runAction("Pack deleted.") { repository.deleteStoreItem(itemId) }
    }

    fun fulfillStoreOrder(order: StoreOrder, deliveryCode: String, note: String, onSuccess: () -> Unit) {
        runAction("Order marked Delivered!") {
            repository.fulfillStoreOrderAtomic(order, deliveryCode, note).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun rejectStoreOrder(orderId: String, reason: String) {
        runAction("Order rejected.") {
            repository.rejectStoreOrder(orderId, reason.ifBlank { "UPI payment not verified" })
        }
    }

    fun seedStarterProGuides() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.seedStarterProGuides()
                res.fold(
                    onSuccess = { count ->
                        val msg = if (count > 0) "$count Pro Sensitivity & HUD Guides added!" else "Starter Pro Guides are already added."
                        _events.tryEmit(msg)
                    },
                    onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Failed to add Pro Guides.") }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createProGuide(
        title: String,
        deviceCategory: String,
        priceText: String,
        badge: String,
        shortPreview: String,
        generalText: String,
        redDotText: String,
        scope2xText: String,
        scope4xText: String,
        sniperText: String,
        freeLookText: String,
        dpiText: String,
        fireButtonSize: String,
        hudType: String,
        tips: String,
        onSuccess: () -> Unit
    ) {
        val price = priceText.trim().toLongOrNull()
        if (price == null || price !in 5L..999L) {
            _events.tryEmit("Enter a valid guide price between ₹5 and ₹999.")
            return
        }
        runAction("Pro Guide added!") {
            repository.createProGuideWithSecret(
                title = title,
                deviceCategory = deviceCategory,
                price = price,
                badge = badge,
                shortPreview = shortPreview,
                generalSens = generalText.trim().toLongOrNull() ?: 195L,
                redDot = redDotText.trim().toLongOrNull() ?: 185L,
                scope2x = scope2xText.trim().toLongOrNull() ?: 170L,
                scope4x = scope4xText.trim().toLongOrNull() ?: 155L,
                sniperScope = sniperText.trim().toLongOrNull() ?: 90L,
                freeLook = freeLookText.trim().toLongOrNull() ?: 125L,
                dpiText = dpiText,
                fireButtonSize = fireButtonSize,
                hudType = hudType,
                tips = tips
            ).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun toggleProGuideActive(guide: ProGuide) {
        runAction(if (guide.active) "Guide paused." else "Guide live!") {
            repository.toggleProGuideActive(guide.id, !guide.active)
        }
    }

    fun deleteProGuide(guideId: String) {
        runAction("Guide deleted.") { repository.deleteProGuide(guideId) }
    }

    fun approveProGuideOrder(order: ProGuideOrder, note: String = "") {
        runAction("Guide unlocked for ${order.ign}!") {
            repository.approveProGuideOrderAtomic(
                order = order,
                adminNote = note.ifBlank { "Unlocked! Open Pro Sensitivity Guides to copy settings." }
            )
        }
    }

    fun rejectProGuideOrder(orderId: String, reason: String) {
        runAction("Guide order rejected.") {
            repository.rejectProGuideOrder(orderId, reason.ifBlank { "UPI payment not verified" })
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = block()
                result.fold(
                    onSuccess = { _events.tryEmit(successMessage) },
                    onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Admin action failed.") }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val GITHUB_LATEST_RELEASE_API =
            "https://api.github.com/repos/chauhanjignesh8320-cmd/firebattle-esports/releases/latest"
    }
}
