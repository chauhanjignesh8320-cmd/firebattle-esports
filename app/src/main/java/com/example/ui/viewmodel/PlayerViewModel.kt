package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AdminPushNotifier
import com.example.data.firebase.FirebattleRepository
import com.example.data.firebase.PhonePeCreateOrderResult
import com.example.data.firebase.PhonePeGatewayClient
import com.example.data.firebase.PhonePeVerifyResult
import com.example.data.model.AdRewardState
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.BooyahPassClaim
import com.example.data.model.DailyBonusState
import com.example.data.model.DepositRequest
import com.example.data.model.MatchRegistration
import com.example.data.model.ProGuide
import com.example.data.model.ProGuideEntitlement
import com.example.data.model.ProGuideOrder
import com.example.data.model.ProGuideSecret
import com.example.data.model.ReferralMilestoneClaim
import com.example.data.model.ReferralRecord
import com.example.data.model.StoreItem
import com.example.data.model.StoreOrder
import com.example.data.model.TaskClaim
import com.example.data.model.TournamentMatch
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VipPassPurchase
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.matchRoomTopic
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.tasks.await

class PlayerViewModel(
    private val repository: FirebattleRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(false)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiState("profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val settingsState: StateFlow<UiState<AppSettings>> = repository.observeAppSettings(currentUserId)
        .toUiState("settings")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val liveMatchesState: StateFlow<UiState<List<TournamentMatch>>> = repository.observeLiveMatches(currentUserId)
        .toUiState("matches")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val completedMatchesState: StateFlow<UiState<List<TournamentMatch>>> = repository.observeCompletedMatches(currentUserId)
        .toUiState("completed matches")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myRegistrationsListState: StateFlow<UiState<List<MatchRegistration>>> = repository.observeMyRegistrations(currentUserId)
        .toUiState("registration details")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myRegistrationsState: StateFlow<UiState<Set<String>>> = myRegistrationsListState
        .map { state ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> UiState.Error(state.message)
                is UiState.Success -> UiState.Success(state.data.map { it.matchId }.toSet())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myDepositsState: StateFlow<UiState<List<DepositRequest>>> = repository.observeMyDeposits(currentUserId)
        .toUiState("deposits")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> = repository.observeMyWithdrawals(currentUserId)
        .toUiState("withdrawals")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myReferralsState: StateFlow<UiState<List<ReferralRecord>>> = repository.observeMyReferrals(currentUserId)
        .toUiState("referrals")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myReferralMilestonesState: StateFlow<UiState<List<ReferralMilestoneClaim>>> = repository.observeMyReferralMilestones(currentUserId)
        .toUiState("referral milestones")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val adRewardState: StateFlow<UiState<AdRewardState?>> = repository.observeAdRewardState(currentUserId)
        .toUiState("ad rewards")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(null))

    val dailyBonusState: StateFlow<UiState<DailyBonusState?>> = repository.observeDailyBonusState(currentUserId)
        .toUiState("daily bonus")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(null))

    val activeTasksState: StateFlow<UiState<List<AppTask>>> = repository.observeActiveAppTasks(currentUserId)
        .toUiState("app tasks")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val myTaskClaimsState: StateFlow<UiState<List<TaskClaim>>> = repository.observeMyTaskClaims(currentUserId)
        .toUiState("task claims")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val myVipPassesState: StateFlow<UiState<List<VipPassPurchase>>> = repository.observeMyVipPasses(currentUserId)
        .toUiState("vip passes")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val myPassClaimsState: StateFlow<UiState<List<BooyahPassClaim>>> = repository.observeMyPassClaims(currentUserId)
        .toUiState("booyah pass claims")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val activeStoreItemsState: StateFlow<UiState<List<StoreItem>>> = repository.observeActiveStoreItems(currentUserId)
        .toUiState("store packs")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val myStoreOrdersState: StateFlow<UiState<List<StoreOrder>>> = repository.observeMyStoreOrders(currentUserId)
        .toUiState("store orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val activeProGuidesState: StateFlow<UiState<List<ProGuide>>> = repository.observeActiveProGuides(currentUserId)
        .toUiState("pro guides")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val myProGuideOrdersState: StateFlow<UiState<List<ProGuideOrder>>> = repository.observeMyProGuideOrders(currentUserId)
        .toUiState("pro guide orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val myProGuideEntitlementsState: StateFlow<UiState<List<ProGuideEntitlement>>> = repository.observeMyProGuideEntitlements(currentUserId)
        .toUiState("unlocked guides")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    private val _unlockedGuideSecrets = MutableStateFlow<Map<String, ProGuideSecret>>(emptyMap())
    val unlockedGuideSecretsState: StateFlow<Map<String, ProGuideSecret>> = _unlockedGuideSecrets

    private var referralCodeEnsured = false
    private var installHeartbeatRecorded = false

    fun recordDeviceInstallHeartbeat(installId: String, deviceModel: String, appVersion: String) {
        if (installHeartbeatRecorded) return
        installHeartbeatRecorded = true
        viewModelScope.launch {
            val result = repository.recordDeviceInstallHeartbeat(installId, deviceModel, appVersion)
            if (result.isFailure) {
                installHeartbeatRecorded = false
            }
        }
    }

    fun ensureReferralCodeIfMissing(profile: UserProfile) {
        if (profile.referralCode.isNotBlank() || referralCodeEnsured) return
        referralCodeEnsured = true
        viewModelScope.launch {
            val result = repository.ensureReferralCode(profile)
            if (result.isFailure) {
                referralCodeEnsured = false
            }
        }
    }

    fun saveProfile(
        ign: String,
        gameUid: String,
        phone: String,
        isExisting: Boolean,
        optionalFriendReferralCode: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val msg = if (!isExisting && optionalFriendReferralCode.isNotBlank()) {
            "Profile saved & referral bonus credited!"
        } else {
            "Profile saved!"
        }
        runAction(msg) {
            repository.savePlayerProfile(ign, gameUid, phone, isExisting, optionalFriendReferralCode).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun applyReferralCode(profile: UserProfile, rawCode: String, onSuccess: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.applyReferralCodeAtomic(profile, rawCode)
                result.fold(
                    onSuccess = { (selfBonus, referrerBonus) ->
                        val msg = if (referrerBonus > selfBonus) {
                            "Referral applied! ₹$selfBonus added to your wallet & ₹$referrerBonus to your friend (2X Refer Pass)!"
                        } else {
                            "Referral applied! ₹$selfBonus added to your wallet & your friend's wallet."
                        }
                        _events.tryEmit(msg)
                        onSuccess()
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Failed to apply referral code.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimWatchedAdReward(onCredited: (Long) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimWatchedAdRewardAtomic()
                result.fold(
                    onSuccess = { credited ->
                        _events.tryEmit("🎉 +₹$credited Bonus added to your wallet from Watch & Earn!")
                        onCredited(credited)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not claim ad reward right now.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimDailyCheckIn(onClaimed: (Long, Long) -> Unit = { _, _ -> }) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimDailyCheckInAtomic()
                result.fold(
                    onSuccess = { (day, amount) ->
                        _events.tryEmit("🔥 Day $day Streak Claimed! +₹$amount Bonus added to wallet!")
                        onClaimed(day, amount)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not claim daily check-in right now.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimSpinReward(prizeAmount: Long, isAdSpin: Boolean, onCredited: (Long) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimSpinRewardAtomic(prizeAmount, isAdSpin)
                result.fold(
                    onSuccess = { credited ->
                        _events.tryEmit("🎡 Lucky Spin Won ₹$credited Bonus!")
                        onCredited(credited)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not claim spin reward right now.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimScratchReward(prizeAmount: Long, onCredited: (Long) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimScratchRewardAtomic(prizeAmount)
                result.fold(
                    onSuccess = { credited ->
                        _events.tryEmit("🎟️ Mystery Scratch Won ₹$credited Bonus!")
                        onCredited(credited)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not claim scratch reward right now.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun claimReferralMilestone(tier: Long, onCredited: (Long) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimReferralMilestoneAtomic(tier)
                result.fold(
                    onSuccess = { credited ->
                        _events.tryEmit("🏆 Squad Milestone Unlocked! +₹$credited Bonus credited to wallet!")
                        onCredited(credited)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not claim milestone reward right now.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitPassUpiPayment(
        profile: UserProfile,
        purpose: String,
        utr: String,
        onSuccess: () -> Unit = {}
    ) {
        val passLabel = if (purpose == com.example.data.model.DEPOSIT_PURPOSE_VIP_PASS) {
            "PRO VIP Battle Pass"
        } else {
            "2X Refer Pass"
        }
        runAction("UPI payment submitted for $passLabel! It will activate right after Admin verifies your UPI.") {
            repository.submitPassUpiDepositRequest(profile, purpose, utr).map { depositId ->
                onSuccess()
                viewModelScope.launch {
                    val idToken = runCatching {
                        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                    }.getOrNull()
                    if (!idToken.isNullOrBlank()) {
                        AdminPushNotifier.notifyNewDeposit(idToken, depositId)
                    }
                }
            }
        }
    }

    fun claimBooyahPassTier(tier: Long, track: String, onCredited: (Long) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.claimBooyahPassTierAtomic(tier, track)
                result.fold(
                    onSuccess = { credited ->
                        _events.tryEmit("🔥 Booyah Pass Lv $tier ($track) Claimed! +₹$credited Bonus added to wallet!")
                        onCredited(credited)
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not claim Booyah Pass reward right now.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitTaskClaim(
        task: AppTask,
        profile: UserProfile,
        proofText: String,
        onSuccess: () -> Unit = {}
    ) {
        runAction("Proof submitted for ${task.title}! Admin will verify & credit ₹${task.rewardBonus} Bonus.") {
            repository.submitTaskClaimAtomic(task, profile, proofText).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun joinMatch(
        match: TournamentMatch,
        profile: UserProfile,
        slotNumber: Long,
        customIgn: String
    ) {
        val cleanIgn = customIgn.trim().ifBlank { profile.ign }
        runAction("Joined ${match.title} • Slot #$slotNumber ($cleanIgn)!") {
            repository.joinMatchAtomic(match.id, profile, slotNumber, cleanIgn).also { result ->
                if (result.isSuccess) {
                    val topic = matchRoomTopic(match.id)
                    if (topic != "match_") {
                        runCatching { Firebase.messaging.subscribeToTopic(topic) }
                    }
                }
            }
        }
    }

    fun observeAdminDepositsFlow(): Flow<List<DepositRequest>> =
        repository.observeAllDeposits(currentUserId)

    fun submitDeposit(profile: UserProfile, amountText: String, utr: String, onSuccess: () -> Unit = {}) {
        val amount = amountText.trim().toLongOrNull()
        if (amount == null || amount <= 0L) {
            _events.tryEmit("Enter a valid deposit amount.")
            return
        }
        runAction("₹$amount deposit request sent to Admin! Wallet updates once verified.") {
            repository.submitDepositRequest(profile, amount, utr).map { depositId ->
                onSuccess()
                viewModelScope.launch {
                    val idToken = runCatching {
                        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                    }.getOrNull()
                    if (!idToken.isNullOrBlank()) {
                        AdminPushNotifier.notifyNewDeposit(idToken, depositId)
                    }
                }
            }
        }
    }

    fun startPhonePeCheckout(
        amount: Long,
        onCheckoutReady: (merchantOrderId: String, redirectUrl: String) -> Unit,
        onFallbackDirectUpi: () -> Unit
    ) {
        if (amount !in 1L..100_000L) {
            _events.tryEmit("Enter an amount between ₹1 and ₹1,00,000.")
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                if (idToken.isNullOrBlank()) {
                    _events.tryEmit("Please sign in again to add money.")
                    return@launch
                }
                when (val result = PhonePeGatewayClient.createOrder(idToken, amount)) {
                    is PhonePeCreateOrderResult.Success -> {
                        onCheckoutReady(result.merchantOrderId, result.redirectUrl)
                    }
                    is PhonePeCreateOrderResult.NotConfigured -> {
                        onFallbackDirectUpi()
                    }
                    is PhonePeCreateOrderResult.Error -> {
                        _events.tryEmit(result.message)
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _events.tryEmit(e.localizedMessage ?: "Failed to start payment.")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun verifyPhonePeOrder(orderId: String, onDone: (state: String, summary: String) -> Unit = { _, _ -> }) {
        val cleanOrderId = orderId.trim()
        if (cleanOrderId.isBlank()) return
        viewModelScope.launch {
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token ?: return@launch
                var result = PhonePeGatewayClient.verifyOrder(idToken, cleanOrderId)
                if (result is PhonePeVerifyResult.Pending) {
                    delay(1500L)
                    result = PhonePeGatewayClient.verifyOrder(idToken, cleanOrderId)
                }
                when (result) {
                    is PhonePeVerifyResult.Completed -> {
                        val total = result.amount + result.bonusAmount
                        val msg = if (result.bonusAmount > 0L) {
                            "₹${result.amount} + ₹${result.bonusAmount} bonus (₹$total) added to your wallet!"
                        } else {
                            "₹${result.amount} added to your wallet via PhonePe PG!"
                        }
                        _events.tryEmit(msg)
                        onDone("COMPLETED", msg)
                    }
                    is PhonePeVerifyResult.Failed -> {
                        _events.tryEmit(result.message)
                        onDone("FAILED", result.message)
                    }
                    is PhonePeVerifyResult.Pending -> {
                        val msg = "Payment is still processing. Your wallet updates automatically once confirmed."
                        _events.tryEmit(msg)
                        onDone("PENDING", msg)
                    }
                    is PhonePeVerifyResult.Error -> {
                        _events.tryEmit(result.message)
                        onDone("ERROR", result.message)
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _events.tryEmit(e.localizedMessage ?: "Unable to verify PhonePe payment.")
            }
        }
    }

    fun submitWithdrawal(profile: UserProfile, amountText: String, upiId: String, onSuccess: () -> Unit = {}) {
        val amount = amountText.trim().toLongOrNull()
        if (amount == null || amount <= 0L) {
            _events.tryEmit("Enter a valid withdrawal amount.")
            return
        }
        runAction("Withdrawal request submitted!") {
            repository.submitWithdrawalAtomic(profile, amount, upiId).also {
                if (it.isSuccess) onSuccess()
            }
        }
    }

    fun submitStoreOrder(
        item: StoreItem,
        profile: UserProfile,
        targetInfo: String,
        utr: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.submitStoreOrderAtomic(item, profile, targetInfo, utr)
                result.fold(
                    onSuccess = {
                        _events.tryEmit("💎 Order placed! Admin will verify UPI & deliver shortly.")
                        onSuccess()
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not submit store order.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitProGuideOrder(
        guide: ProGuide,
        profile: UserProfile,
        utr: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.submitProGuideOrderAtomic(guide, profile, utr)
                result.fold(
                    onSuccess = {
                        _events.tryEmit("🎯 Unlock request sent! Admin will verify UPI & unlock your Pro Guide.")
                        onSuccess()
                    },
                    onFailure = { err ->
                        _events.tryEmit(err.localizedMessage ?: "Could not submit unlock request.")
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun loadProGuideSecret(guideId: String, onLoaded: (ProGuideSecret) -> Unit = {}) {
        val cached = _unlockedGuideSecrets.value[guideId]
        if (cached != null) {
            onLoaded(cached)
            return
        }
        viewModelScope.launch {
            val res = repository.fetchProGuideSecret(guideId)
            res.fold(
                onSuccess = { secret ->
                    _unlockedGuideSecrets.value = _unlockedGuideSecrets.value + (guideId to secret)
                    onLoaded(secret)
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Unlock this pack to view secret settings.")
                }
            )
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
                    onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Action failed.") }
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
        const val TAG = "PlayerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
