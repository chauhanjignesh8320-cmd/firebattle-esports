package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdRewardState
import com.example.data.model.AppInstall
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.AutoMatchSchedule
import com.example.data.model.AutoSyncResult
import com.example.data.model.DailyBonusState
import com.example.data.model.parseAutoSlotScheduledMillis
import com.example.data.model.DEFAULT_APP_DOWNLOAD_URL
import com.example.data.model.LEGACY_APK_DOWNLOAD_URL
import com.example.data.model.LEGACY_GITHUB_PAGES_URL
import com.example.data.model.LEGACY_VERCEL_URL
import com.example.data.model.BooyahPassClaim
import com.example.data.model.BOOYAH_PASS_TIERS
import com.example.data.model.DEPOSIT_PURPOSE_REFER_PASS
import com.example.data.model.DEPOSIT_PURPOSE_VIP_PASS
import com.example.data.model.DEPOSIT_PURPOSE_WALLET
import com.example.data.model.DepositRequest
import com.example.data.model.MatchRegistration
import com.example.data.model.MatchStatus
import com.example.data.model.OwnerPayout
import com.example.data.model.ReferPassPurchase
import com.example.data.model.ReferralMilestoneClaim
import com.example.data.model.ReferralRecord
import com.example.data.model.DEFAULT_STARTER_PRO_GUIDES
import com.example.data.model.DEFAULT_STARTER_STORE_ITEMS
import com.example.data.model.ProGuide
import com.example.data.model.ProGuideEntitlement
import com.example.data.model.ProGuideOrder
import com.example.data.model.ProGuideSecret
import com.example.data.model.ServerClock
import com.example.data.model.StoreItem
import com.example.data.model.StoreOrder
import com.example.data.model.TaskClaim
import com.example.data.model.TournamentMatch
import com.example.data.model.UserProfile
import com.example.data.model.VipPassPurchase
import com.example.data.model.WithdrawalRequest
import com.example.data.model.booyahBonusFor
import com.example.data.model.computeBooyahPassXp
import com.example.data.model.squadMilestoneBonusForTier
import java.util.Date
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class FirebattleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private suspend fun fetchServerTimeMs(uid: String): Long {
        val clockRef = db.collection("serverClocks").document(uid)
        return try {
            clockRef.set(mapOf("ts" to FieldValue.serverTimestamp())).await()
            val snap = clockRef.get(Source.SERVER).await()
            val serverMs = snap.getTimestamp("ts")?.toDate()?.time
            if (serverMs != null && serverMs > 0L) {
                ServerClock.updateFromServerMillis(serverMs)
                serverMs
            } else {
                ServerClock.nowMillis()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ServerClock.nowMillis()
        }
    }

    suspend fun syncServerClockIfNeeded() {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (!ServerClock.isSynced()) {
            fetchServerTimeMs(uid)
        }
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun observeIsAdmin(uid: String): Flow<Boolean> = flow {
        val user = auth.currentUser
        val isBootstrappedOwner = user != null &&
            user.uid == uid &&
            user.isEmailVerified &&
            user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        if (isBootstrappedOwner) {
            emit(true)
            return@flow
        }
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeAppSettings(uid: String): Flow<AppSettings> = flow {
        val path = "settings/app"
        emitAll(
            db.collection("settings").document("app")
                .snapshots()
                .map { snapshot ->
                    val parsed = snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                    val trimmedUrl = parsed.appDownloadUrl.trim()
                    val resolvedUrl = trimmedUrl.ifBlank { DEFAULT_APP_DOWNLOAD_URL }
                    val resolvedFee = if (snapshot.exists() && !snapshot.contains("withdrawalFeePercent")) {
                        0L
                    } else {
                        parsed.withdrawalFeePercent.coerceIn(0L, 20L)
                    }
                    val resolvedMinWd = if (snapshot.exists() && !snapshot.contains("minWithdrawal")) {
                        1L
                    } else {
                        parsed.minWithdrawal.coerceIn(1L, 5000L)
                    }
                    val resolvedRewardedId = parsed.unityRewardedPlacementId.trim().ifBlank { "Rewarded_Android" }
                    val resolvedAdReward = if (snapshot.exists() && !snapshot.contains("adRewardAmount")) {
                        1L
                    } else {
                        parsed.adRewardAmount.coerceIn(0L, 10L)
                    }
                    val resolvedDailyLimit = if (snapshot.exists() && !snapshot.contains("dailyAdLimit")) {
                        5L
                    } else {
                        parsed.dailyAdLimit.coerceIn(0L, 20L)
                    }
                    val resolvedStreakEnabled = if (snapshot.exists() && !snapshot.contains("dailyStreakEnabled")) {
                        true
                    } else {
                        parsed.dailyStreakEnabled
                    }
                    val resolvedStreakBase = if (snapshot.exists() && !snapshot.contains("dailyStreakBaseReward")) {
                        1L
                    } else {
                        parsed.dailyStreakBaseReward.coerceIn(1L, 5L)
                    }
                    val resolvedStreakDay7 = if (snapshot.exists() && !snapshot.contains("dailyStreakDay7Reward")) {
                        10L
                    } else {
                        parsed.dailyStreakDay7Reward.coerceIn(1L, 50L)
                    }
                    val resolvedSpinEnabled = if (snapshot.exists() && !snapshot.contains("spinEnabled")) {
                        true
                    } else {
                        parsed.spinEnabled
                    }
                    val resolvedFreeSpins = if (snapshot.exists() && !snapshot.contains("dailyFreeSpins")) {
                        1L
                    } else {
                        parsed.dailyFreeSpins.coerceIn(0L, 5L)
                    }
                    val resolvedAdSpins = if (snapshot.exists() && !snapshot.contains("dailyAdSpins")) {
                        2L
                    } else {
                        parsed.dailyAdSpins.coerceIn(0L, 10L)
                    }
                    val resolvedSpinMax = if (snapshot.exists() && !snapshot.contains("spinMaxReward")) {
                        10L
                    } else {
                        parsed.spinMaxReward.coerceIn(1L, 50L)
                    }
                    val resolvedTasksEnabled = if (snapshot.exists() && !snapshot.contains("tasksEnabled")) {
                        true
                    } else {
                        parsed.tasksEnabled
                    }
                    val resolvedOfferwallUrl = parsed.offerwallUrl.trim()
                    val resolvedVipEnabled = if (snapshot.exists() && !snapshot.contains("vipPassEnabled")) {
                        true
                    } else {
                        parsed.vipPassEnabled
                    }
                    val resolvedVipPrice = if (snapshot.exists() && !snapshot.contains("vipPassPrice")) {
                        49L
                    } else {
                        parsed.vipPassPrice.coerceIn(19L, 999L)
                    }
                    val resolvedVipDays = if (snapshot.exists() && !snapshot.contains("vipPassDays")) {
                        30L
                    } else {
                        parsed.vipPassDays.coerceIn(7L, 90L)
                    }
                    val resolvedReferPassEnabled = if (snapshot.exists() && !snapshot.contains("referPassEnabled")) {
                        true
                    } else {
                        parsed.referPassEnabled
                    }
                    val resolvedReferPassPrice = if (snapshot.exists() && !snapshot.contains("referPassPrice")) {
                        29L
                    } else {
                        parsed.referPassPrice.coerceIn(19L, 499L)
                    }
                    val resolvedReferPassDays = if (snapshot.exists() && !snapshot.contains("referPassDays")) {
                        30L
                    } else {
                        parsed.referPassDays.coerceIn(7L, 90L)
                    }
                    parsed.copy(
                        appDownloadUrl = resolvedUrl,
                        withdrawalFeePercent = resolvedFee,
                        minWithdrawal = resolvedMinWd,
                        unityRewardedPlacementId = resolvedRewardedId,
                        adRewardAmount = resolvedAdReward,
                        dailyAdLimit = resolvedDailyLimit,
                        dailyStreakEnabled = resolvedStreakEnabled,
                        dailyStreakBaseReward = resolvedStreakBase,
                        dailyStreakDay7Reward = resolvedStreakDay7,
                        spinEnabled = resolvedSpinEnabled,
                        dailyFreeSpins = resolvedFreeSpins,
                        dailyAdSpins = resolvedAdSpins,
                        spinMaxReward = resolvedSpinMax,
                        tasksEnabled = resolvedTasksEnabled,
                        offerwallUrl = resolvedOfferwallUrl,
                        vipPassEnabled = resolvedVipEnabled,
                        vipPassPrice = resolvedVipPrice,
                        vipPassDays = resolvedVipDays,
                        referPassEnabled = resolvedReferPassEnabled,
                        referPassPrice = resolvedReferPassPrice,
                        referPassDays = resolvedReferPassDays
                    )
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeAdRewardState(uid: String): Flow<AdRewardState?> = flow {
        val path = "adRewardStates/$uid"
        emitAll(
            db.collection("adRewardStates").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(AdRewardState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeDailyBonusState(uid: String): Flow<DailyBonusState?> = flow {
        val path = "dailyBonusStates/$uid"
        emitAll(
            db.collection("dailyBonusStates").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(DailyBonusState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeAllAdRewardStates(uid: String): Flow<List<AdRewardState>> = flow {
        val path = "adRewardStates"
        emitAll(
            db.collection("adRewardStates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdRewardState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllDailyBonusStates(uid: String): Flow<List<DailyBonusState>> = flow {
        val path = "dailyBonusStates"
        emitAll(
            db.collection("dailyBonusStates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyBonusState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeLiveMatches(uid: String): Flow<List<TournamentMatch>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereEqualTo("status", MatchStatus.LIVE.wireValue)
                .snapshots()
                .map { snapshot ->
                    val now = System.currentTimeMillis()
                    snapshot.toObjects(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { m ->
                            val scheduledMs = parseAutoSlotScheduledMillis(m.id)
                            scheduledMs == null || m.joinedCount > 0L || scheduledMs >= now
                        }
                        .sortedWith(liveMatchDisplayComparator())
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeCompletedMatches(uid: String): Flow<List<TournamentMatch>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereEqualTo("status", MatchStatus.COMPLETED.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllMatches(uid: String): Flow<List<TournamentMatch>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(adminMatchDisplayComparator())
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    private fun liveMatchDisplayComparator(): Comparator<TournamentMatch> = Comparator { a, b ->
        val aAutoMs = parseAutoSlotScheduledMillis(a.id)
        val bAutoMs = parseAutoSlotScheduledMillis(b.id)
        when {
            aAutoMs == null && bAutoMs != null -> -1
            aAutoMs != null && bAutoMs == null -> 1
            aAutoMs != null && bAutoMs != null -> aAutoMs.compareTo(bAutoMs)
            else -> (b.createdAt ?: Timestamp(0, 0)).compareTo(a.createdAt ?: Timestamp(0, 0))
        }
    }

    private fun adminMatchDisplayComparator(): Comparator<TournamentMatch> = Comparator { a, b ->
        val aLive = a.status == MatchStatus.LIVE.wireValue
        val bLive = b.status == MatchStatus.LIVE.wireValue
        if (aLive != bLive) return@Comparator if (aLive) -1 else 1
        if (aLive) {
            liveMatchDisplayComparator().compare(a, b)
        } else {
            (b.updatedAt ?: b.createdAt ?: Timestamp(0, 0)).compareTo(a.updatedAt ?: a.createdAt ?: Timestamp(0, 0))
        }
    }

    fun observeMyRegistrations(uid: String): Flow<List<MatchRegistration>> = flow {
        val path = "registrations"
        emitAll(
            db.collection("registrations")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllRegistrations(uid: String): Flow<List<MatchRegistration>> = flow {
        val path = "registrations"
        emitAll(
            db.collection("registrations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyDeposits(uid: String): Flow<List<DepositRequest>> = flow {
        val path = "deposits"
        emitAll(
            db.collection("deposits")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllDeposits(uid: String): Flow<List<DepositRequest>> = flow {
        val path = "deposits"
        emitAll(
            db.collection("deposits")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyReferrals(uid: String): Flow<List<ReferralRecord>> = flow {
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyReferralMilestones(uid: String): Flow<List<ReferralMilestoneClaim>> = flow {
        val path = "referralMilestones"
        emitAll(
            db.collection("referralMilestones")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReferralMilestoneClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.tier }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyVipPasses(uid: String): Flow<List<VipPassPurchase>> = flow {
        val path = "vipPasses"
        emitAll(
            db.collection("vipPasses")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VipPassPurchase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.purchasedAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllVipPasses(uid: String): Flow<List<VipPassPurchase>> = flow {
        val path = "vipPasses"
        emitAll(
            db.collection("vipPasses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VipPassPurchase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.purchasedAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllReferPasses(uid: String): Flow<List<ReferPassPurchase>> = flow {
        val path = "referPasses"
        emitAll(
            db.collection("referPasses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReferPassPurchase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.purchasedAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyPassClaims(uid: String): Flow<List<BooyahPassClaim>> = flow {
        val path = "passClaims"
        emitAll(
            db.collection("passClaims")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BooyahPassClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.tier }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllAppInstalls(uid: String): Flow<List<AppInstall>> = flow {
        val path = "appInstalls"
        emitAll(
            db.collection("appInstalls")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppInstall::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveAt ?: it.firstSeenAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeOwnerPayouts(uid: String): Flow<List<OwnerPayout>> = flow {
        val path = "ownerPayouts"
        emitAll(
            db.collection("ownerPayouts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OwnerPayout::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeActiveAppTasks(uid: String): Flow<List<AppTask>> = flow {
        val path = "appTasks"
        emitAll(
            db.collection("appTasks")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllAppTasks(uid: String): Flow<List<AppTask>> = flow {
        val path = "appTasks"
        emitAll(
            db.collection("appTasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyTaskClaims(uid: String): Flow<List<TaskClaim>> = flow {
        val path = "taskClaims"
        emitAll(
            db.collection("taskClaims")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TaskClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllTaskClaims(uid: String): Flow<List<TaskClaim>> = flow {
        val path = "taskClaims"
        emitAll(
            db.collection("taskClaims")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TaskClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeActiveStoreItems(uid: String): Flow<List<StoreItem>> = flow {
        val path = "storeItems"
        emitAll(
            db.collection("storeItems")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.price }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllStoreItems(uid: String): Flow<List<StoreItem>> = flow {
        val path = "storeItems"
        emitAll(
            db.collection("storeItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.price }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyStoreOrders(uid: String): Flow<List<StoreOrder>> = flow {
        val path = "storeOrders"
        emitAll(
            db.collection("storeOrders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllStoreOrders(uid: String): Flow<List<StoreOrder>> = flow {
        val path = "storeOrders"
        emitAll(
            db.collection("storeOrders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun savePlayerProfile(
        ign: String,
        gameUid: String,
        phone: String,
        isExistingProfile: Boolean,
        optionalFriendReferralCode: String = ""
    ): Result<Unit> {
        val cleanIgn = ign.trim()
        val cleanGameUid = gameUid.trim()
        val cleanPhone = phone.trim()
        val cleanFriendCode = optionalFriendReferralCode.trim().uppercase()
        var path = "users"
        return try {
            val uid = requireUserId()
            require(cleanIgn.length in 2..30) { "IGN must be between 2 and 30 characters." }
            require(cleanGameUid.length in 3..30) { "Game UID must be between 3 and 30 characters." }
            require(PHONE_REGEX.matches(cleanPhone)) { "Enter a valid 10-digit mobile number." }
            if (!isExistingProfile && cleanFriendCode.isNotEmpty()) {
                require(REFERRAL_CODE_REGEX.matches(cleanFriendCode)) {
                    "Referral code must be 6 to 16 uppercase letters or digits."
                }
                val friendCodeSnap = db.collection("referralCodes").document(cleanFriendCode).get().await()
                if (!friendCodeSnap.exists()) {
                    throw IllegalArgumentException("Referral code '$cleanFriendCode' not found. Check it or leave empty.")
                }
                if (friendCodeSnap.getString("userId") == uid) {
                    throw IllegalArgumentException("You cannot apply your own referral code.")
                }
            }

            val docRef = db.collection("users").document(uid)
            path = docRef.path
            if (isExistingProfile) {
                docRef.update(
                    mapOf(
                        "ign" to cleanIgn,
                        "gameUid" to cleanGameUid,
                        "phone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val email = (auth.currentUser?.email ?: "").take(120)
                var created = false
                for (attempt in 0..4) {
                    val candidateCode = buildCandidateReferralCode(uid, attempt)
                    val codeRef = db.collection("referralCodes").document(candidateCode)
                    val committed = db.runTransaction { tx ->
                        val userSnap = tx.get(docRef)
                        val codeSnap = tx.get(codeRef)
                        if (userSnap.exists()) return@runTransaction true
                        if (codeSnap.exists()) return@runTransaction false

                        tx.set(
                            docRef,
                            mapOf(
                                "userId" to uid,
                                "email" to email,
                                "ign" to cleanIgn,
                                "gameUid" to cleanGameUid,
                                "phone" to cleanPhone,
                                "wallet" to 0L,
                                "winningBalance" to 0L,
                                "referralCode" to candidateCode,
                                "referredByUid" to "",
                                "referredByCode" to "",
                                "referralCount" to 0L,
                                "referralEarnings" to 0L,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            codeRef,
                            mapOf(
                                "code" to candidateCode,
                                "userId" to uid,
                                "ign" to cleanIgn,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        true
                    }.await()
                    if (committed) {
                        created = true
                        break
                    }
                }
                if (!created) throw IllegalStateException("Could not allocate a unique referral code. Please retry.")

                if (cleanFriendCode.isNotEmpty()) {
                    applyReferralCodeInternal(uid, cleanIgn, cleanFriendCode)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExistingProfile) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureReferralCode(profile: UserProfile): Result<String> {
        if (profile.referralCode.isNotBlank()) return Result.success(profile.referralCode)
        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val cleanIgn = profile.ign.trim().ifBlank { "Player" }.take(30)

            for (attempt in 0..4) {
                val candidate = buildCandidateReferralCode(uid, attempt)
                val codeRef = db.collection("referralCodes").document(candidate)
                val assigned = db.runTransaction { tx ->
                    val userSnap = tx.get(userRef)
                    val codeSnap = tx.get(codeRef)
                    val existing = userSnap.getString("referralCode").orEmpty()
                    if (existing.isNotBlank()) return@runTransaction existing
                    if (codeSnap.exists()) return@runTransaction null

                    tx.set(
                        codeRef,
                        mapOf(
                            "code" to candidate,
                            "userId" to uid,
                            "ign" to cleanIgn,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "referralCode" to candidate,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    candidate
                }.await()
                if (!assigned.isNullOrBlank()) {
                    return Result.success(assigned)
                }
            }
            Result.failure(IllegalStateException("Unable to generate referral code right now."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCodeAtomic(profile: UserProfile, rawCode: String): Result<Pair<Long, Long>> {
        val cleanCode = rawCode.trim().uppercase()
        val path = "referrals/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing referral claim." }
            require(REFERRAL_CODE_REGEX.matches(cleanCode)) {
                "Enter a valid 6 to 16 character alphanumeric referral code."
            }
            val trimmedIgn = profile.ign.trim().take(30)
            val cleanIgn = if (trimmedIgn.length < 2) "Player" else trimmedIgn
            if (!ServerClock.isSynced()) {
                fetchServerTimeMs(uid)
            }
            val bonuses = applyReferralCodeInternal(uid, cleanIgn, cleanCode)
            Result.success(bonuses)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun applyReferralCodeInternal(
        uid: String,
        cleanIgn: String,
        cleanCode: String
    ): Pair<Long, Long> {
        return db.runTransaction { tx ->
            val settingsRef = db.collection("settings").document("app")
            val codeRef = db.collection("referralCodes").document(cleanCode)
            val referralRef = db.collection("referrals").document(uid)
            val selfRef = db.collection("users").document(uid)

            val settingsSnap = tx.get(settingsRef)
            val codeSnap = tx.get(codeRef)
            val existingReferralSnap = tx.get(referralRef)
            val selfSnap = tx.get(selfRef)

            if (!codeSnap.exists()) throw IllegalStateException("Referral code '$cleanCode' not found.")
            val referrerUid = codeSnap.getString("userId").orEmpty()
            if (referrerUid.isBlank()) throw IllegalStateException("Referral code is invalid.")
            if (referrerUid == uid) throw IllegalStateException("You cannot apply your own referral code.")
            if (existingReferralSnap.exists() || selfSnap.getString("referredByUid").orEmpty().isNotBlank()) {
                throw IllegalStateException("You have already claimed a referral reward.")
            }

            val referrerRef = db.collection("users").document(referrerUid)
            val referrerSnap = tx.get(referrerRef)

            val bonus = if (settingsSnap.exists()) (settingsSnap.getLong("referralBonus") ?: 10L) else 10L
            if (bonus <= 0L) throw IllegalStateException("Referral rewards are currently paused by the organizer.")

            val referrerPassExpMs = referrerSnap.getTimestamp("referPassExpiresAt")?.toDate()?.time ?: 0L
            val referrerHasPass = referrerPassExpMs > ServerClock.nowMillis() + 5_000L
            val referrerBonus = if (referrerHasPass) (bonus * 2L).coerceAtMost(2000L) else bonus

            val selfWallet = selfSnap.getLong("wallet") ?: 0L

            tx.set(
                referralRef,
                mapOf(
                    "referredUid" to uid,
                    "referredIgn" to cleanIgn,
                    "referrerUid" to referrerUid,
                    "referrerCode" to cleanCode,
                    "bonusAmount" to bonus,
                    "referrerBonus" to referrerBonus,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                referrerRef,
                mapOf(
                    "wallet" to FieldValue.increment(referrerBonus),
                    "referralCount" to FieldValue.increment(1L),
                    "referralEarnings" to FieldValue.increment(referrerBonus),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                selfRef,
                mapOf(
                    "wallet" to (selfWallet + bonus),
                    "referredByUid" to referrerUid,
                    "referredByCode" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            bonus to referrerBonus
        }.await()
    }

    private fun buildCandidateReferralCode(uid: String, attempt: Int): String {
        val cleaned = uid.filter { it.isLetterOrDigit() }.uppercase()
        val base = ("FB" + cleaned.take(6)).padEnd(8, 'X').take(8)
        if (attempt == 0) return base
        val suffix = ((uid.hashCode() xor (attempt * 7919)) and 0xFFFF)
            .toString(36)
            .uppercase()
            .filter { it.isLetterOrDigit() }
            .padStart(2, '0')
            .take(2)
        return (base.take(6) + suffix).take(8)
    }

    suspend fun joinMatchAtomic(
        matchId: String,
        profile: UserProfile,
        slotNumber: Long,
        customIgn: String = profile.ign
    ): Result<Unit> {
        val cleanIgn = customIgn.trim().ifBlank { profile.ign.trim() }
        var path = "matches/$matchId"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing match join." }
            require(matchId.isNotBlank()) { "Match ID is invalid." }
            require(cleanIgn.length in 2..30) { "In-Game Name must be between 2 and 30 characters." }
            require(slotNumber in 1L..200L) { "Please pick a valid slot number." }

            val matchRef = db.collection("matches").document(matchId)
            val userRef = db.collection("users").document(uid)
            val regId = "${matchId}_$uid"
            val regRef = db.collection("registrations").document(regId)
            path = regRef.path

            db.runTransaction { tx ->
                val matchSnap = tx.get(matchRef)
                val userSnap = tx.get(userRef)
                val existingReg = tx.get(regRef)

                if (!matchSnap.exists()) throw IllegalStateException("Tournament not found.")
                if (!userSnap.exists()) throw IllegalStateException("Please complete your player profile first.")
                if (existingReg.exists()) throw IllegalStateException("You have already joined this match.")

                val status = matchSnap.getString("status") ?: ""
                if (status != MatchStatus.LIVE.wireValue) throw IllegalStateException("Match is no longer open.")

                val joinedCount = matchSnap.getLong("joinedCount") ?: 0L
                val slots = matchSnap.getLong("slots") ?: 0L
                if (joinedCount >= slots) throw IllegalStateException("All slots are full.")
                if (slotNumber > slots) throw IllegalStateException("Slot #$slotNumber does not exist in this $slots-slot match.")

                val currentTakenSlots = (matchSnap.get("takenSlots") as? List<*>)
                    ?.mapNotNull { (it as? Number)?.toLong() }
                    .orEmpty()
                if (slotNumber in currentTakenSlots) {
                    throw IllegalStateException("Slot #$slotNumber was already taken. Pick another open slot.")
                }

                val entry = matchSnap.getLong("entry") ?: 0L
                val currentWallet = userSnap.getLong("wallet") ?: 0L
                if (currentWallet < entry) {
                    throw IllegalStateException("Insufficient wallet balance (₹$currentWallet). Deposit ₹${entry - currentWallet} more.")
                }

                val playerGameUid = userSnap.getString("gameUid")?.takeIf { it.isNotBlank() } ?: profile.gameUid
                val playerPhone = userSnap.getString("phone")?.takeIf { it.isNotBlank() } ?: profile.phone
                val updatedTakenSlots = (currentTakenSlots + slotNumber).distinct().sorted()

                tx.set(
                    regRef,
                    mapOf(
                        "matchId" to matchId,
                        "userId" to uid,
                        "ign" to cleanIgn,
                        "gameUid" to playerGameUid,
                        "phone" to playerPhone,
                        "entryPaid" to entry,
                        "slotNumber" to slotNumber,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    matchRef,
                    mapOf(
                        "joinedCount" to (joinedCount + 1L),
                        "takenSlots" to updatedTakenSlots,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (entry > 0L) {
                    val currentWinning = (userSnap.getLong("winningBalance") ?: 0L).coerceIn(0L, currentWallet)
                    val newWallet = currentWallet - entry
                    val newWinning = minOf(currentWinning, newWallet)
                    tx.update(
                        userRef,
                        mapOf(
                            "wallet" to newWallet,
                            "winningBalance" to newWinning,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDepositRequest(profile: UserProfile, amount: Long, utr: String): Result<String> {
        val rawUtr = utr.trim().take(32)
        val cleanUtr = when {
            rawUtr.isEmpty() -> {
                val timePart = System.currentTimeMillis().toString(36).uppercase().takeLast(7)
                val randPart = (100..999).random().toString()
                "UPI$timePart$randPart"
            }
            rawUtr.length < 6 -> "REF-$rawUtr".padEnd(6, '0')
            else -> rawUtr
        }
        var path = "deposits"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing deposit request." }
            require(amount in 1L..100_000L) { "Amount must be between ₹1 and ₹1,00,000." }

            val docRef = db.collection("deposits").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "phone" to profile.phone,
                    "ign" to profile.ign,
                    "amount" to amount,
                    "utr" to cleanUtr,
                    "purpose" to DEPOSIT_PURPOSE_WALLET,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPassUpiDepositRequest(
        profile: UserProfile,
        purpose: String,
        utr: String
    ): Result<String> {
        val cleanPurpose = purpose.trim().uppercase()
        val rawUtr = utr.trim().take(32)
        val cleanUtr = when {
            rawUtr.isEmpty() -> {
                val timePart = System.currentTimeMillis().toString(36).uppercase().takeLast(7)
                val randPart = (100..999).random().toString()
                "UPI$timePart$randPart"
            }
            rawUtr.length < 6 -> "REF-$rawUtr".padEnd(6, '0')
            else -> rawUtr
        }
        var path = "deposits"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing Pass UPI order." }
            require(cleanPurpose == DEPOSIT_PURPOSE_VIP_PASS || cleanPurpose == DEPOSIT_PURPOSE_REFER_PASS) {
                "Invalid Pass payment type."
            }

            val settingsSnap = db.collection("settings").document("app").get().await()
            val userSnap = db.collection("users").document(uid).get().await()
            if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")

            val nowMs = if (ServerClock.isSynced()) ServerClock.nowMillis() else fetchServerTimeMs(uid)
            val exactPrice = when (cleanPurpose) {
                DEPOSIT_PURPOSE_VIP_PASS -> {
                    val enabled = if (settingsSnap.exists()) settingsSnap.getBoolean("vipPassEnabled") ?: true else true
                    if (!enabled) throw IllegalStateException("PRO VIP Battle Pass is currently paused by Admin.")
                    val vipMs = userSnap.getTimestamp("vipExpiresAt")?.toDate()?.time ?: 0L
                    if (vipMs > nowMs) throw IllegalStateException("Your PRO VIP Battle Pass is already active!")
                    if (settingsSnap.exists()) (settingsSnap.getLong("vipPassPrice") ?: 49L).coerceIn(19L, 999L) else 49L
                }
                else -> {
                    val enabled = if (settingsSnap.exists()) settingsSnap.getBoolean("referPassEnabled") ?: true else true
                    if (!enabled) throw IllegalStateException("2X Refer Pass is currently paused by Admin.")
                    val refMs = userSnap.getTimestamp("referPassExpiresAt")?.toDate()?.time ?: 0L
                    if (refMs > nowMs) throw IllegalStateException("Your 2X Refer Pass is already active!")
                    if (settingsSnap.exists()) (settingsSnap.getLong("referPassPrice") ?: 29L).coerceIn(19L, 499L) else 29L
                }
            }

            val existingPending = db.collection("deposits")
                .whereEqualTo("userId", uid)
                .whereEqualTo("status", "Pending")
                .get()
                .await()
            val alreadyPending = existingPending.documents.any { doc ->
                (doc.getString("purpose") ?: DEPOSIT_PURPOSE_WALLET).trim().uppercase() == cleanPurpose
            }
            if (alreadyPending) {
                val passName = if (cleanPurpose == DEPOSIT_PURPOSE_VIP_PASS) "PRO VIP Pass" else "2X Refer Pass"
                throw IllegalStateException("Your ₹$exactPrice UPI request for $passName is already pending Admin verification!")
            }

            val docRef = db.collection("deposits").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "phone" to profile.phone,
                    "ign" to profile.ign,
                    "amount" to exactPrice,
                    "utr" to cleanUtr,
                    "purpose" to cleanPurpose,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawalAtomic(profile: UserProfile, amount: Long, upiId: String): Result<Unit> {
        val cleanUpi = upiId.trim()
        var path = "withdrawals"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing withdrawal request." }
            require(amount in 1L..100_000L) { "Withdraw amount must be between ₹1 and ₹1,00,000." }
            require(cleanUpi.length in 3..80 && cleanUpi.contains("@")) { "Enter a valid UPI ID (e.g. player@ybl)." }

            val userRef = db.collection("users").document(uid)
            val settingsRef = db.collection("settings").document("app")
            val wdRef = db.collection("withdrawals").document()
            path = wdRef.path

            db.runTransaction { tx ->
                val settingsSnap = tx.get(settingsRef)
                val userSnap = tx.get(userRef)

                val minWithdrawal = if (settingsSnap.exists()) {
                    (settingsSnap.getLong("minWithdrawal") ?: 1L).coerceIn(1L, 5000L)
                } else {
                    1L
                }
                val baseFeePercent = if (settingsSnap.exists()) {
                    (settingsSnap.getLong("withdrawalFeePercent") ?: 0L).coerceIn(0L, 20L)
                } else {
                    0L
                }
                val isVip = (userSnap.getTimestamp("vipExpiresAt")?.toDate()?.time ?: 0L) > ServerClock.nowMillis()
                val effectiveFeePercent = if (isVip) baseFeePercent / 2L else baseFeePercent

                if (amount < minWithdrawal) {
                    throw IllegalStateException("Minimum withdrawal is ₹$minWithdrawal.")
                }

                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val currentWinning = (userSnap.getLong("winningBalance") ?: 0L).coerceIn(0L, currentWallet)
                if (amount > currentWinning) {
                    throw IllegalStateException(
                        "Only Winning balance can be withdrawn (Withdrawable Winning: ₹$currentWinning). Play & win matches to unlock withdrawals!"
                    )
                }
                if (currentWallet < amount) {
                    throw IllegalStateException("Insufficient wallet balance (₹$currentWallet).")
                }

                val feeAmount = (amount * effectiveFeePercent) / 100L
                val netPayout = amount - feeAmount
                if (netPayout < 1L) {
                    throw IllegalStateException("Net payout after platform fee must be at least ₹1.")
                }

                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to (currentWallet - amount),
                        "winningBalance" to (currentWinning - amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "phone" to profile.phone,
                        "ign" to profile.ign,
                        "amount" to amount,
                        "feeAmount" to feeAmount,
                        "netPayout" to netPayout,
                        "upiId" to cleanUpi,
                        "status" to "Pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ==================== ADMIN OPERATIONS ====================

    suspend fun ensureDefaultSettingsIfMissing(): Result<Unit> {
        val path = "settings/app"
        return try {
            requireUserId()
            val ref = db.collection("settings").document("app")
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "upiId" to "firebattle@upi",
                        "upiName" to "Firebattle Esports",
                        "adminPhone" to "9876543210",
                        "referralBonus" to 10L,
                        "appDownloadUrl" to DEFAULT_APP_DOWNLOAD_URL,
                        "withdrawalFeePercent" to 5L,
                        "minWithdrawal" to 50L,
                        "sponsorTitle" to "",
                        "sponsorSubtitle" to "",
                        "sponsorUrl" to "",
                        "depositBonusPercent" to 0L,
                        "depositOfferMinAmount" to 0L,
                        "depositOfferLabel" to "",
                        "adsEnabled" to false,
                        "adsTestMode" to false,
                        "unityGameId" to "",
                        "unityBannerPlacementId" to "Banner_Android",
                        "unityInterstitialPlacementId" to "Interstitial_Android",
                        "unityRewardedPlacementId" to "Rewarded_Android",
                        "adRewardAmount" to 1L,
                        "dailyAdLimit" to 5L,
                        "dailyStreakEnabled" to true,
                        "dailyStreakBaseReward" to 1L,
                        "dailyStreakDay7Reward" to 10L,
                        "spinEnabled" to true,
                        "dailyFreeSpins" to 1L,
                        "dailyAdSpins" to 2L,
                        "spinMaxReward" to 10L,
                        "tasksEnabled" to true,
                        "offerwallUrl" to "",
                        "vipPassEnabled" to true,
                        "vipPassPrice" to 49L,
                        "vipPassDays" to 30L,
                        "referPassEnabled" to true,
                        "referPassPrice" to 29L,
                        "referPassDays" to 30L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createMatch(
        title: String,
        game: String,
        matchMode: String,
        teamFormat: String,
        matchTime: String,
        mapName: String,
        entry: Long,
        perKill: Long,
        prize: Long,
        slots: Long,
        rules: String = ""
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanTime = matchTime.trim()
        val cleanMap = mapName.trim().ifEmpty { "Standard" }
        val cleanRules = rules.trim().take(500)
        var path = "matches"
        return try {
            val uid = requireUserId()
            require(cleanTitle.length in 2..80) { "Title must be 2 to 80 characters." }
            require(game == "Free Fire MAX" || game == "BGMI") { "Select Free Fire MAX or BGMI." }
            require(matchMode in VALID_MATCH_MODES) { "Select Custom, Clash Squad, or Lone Wolf mode." }
            require(teamFormat in VALID_TEAM_FORMATS) { "Select 1vs1, 2vs2, 3vs3, 4vs4, or Full Map." }
            require(cleanTime.length in 2..50) { "Match time must be 2 to 50 characters." }
            require(cleanMap.length in 2..40) { "Map name must be 2 to 40 characters." }
            require(entry in 0L..100_000L) { "Entry fee must be ₹0 to ₹1,00,000." }
            require(perKill in 0L..100_000L) { "Per kill reward must be ₹0 to ₹1,00,000." }
            require(prize in 0L..10_000_000L) { "Prize pool must be non-negative." }
            require(slots in 2L..200L) { "Slots must be between 2 and 200." }

            val docRef = db.collection("matches").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "game" to game,
                    "matchMode" to matchMode,
                    "teamFormat" to teamFormat,
                    "matchTime" to cleanTime,
                    "mapName" to cleanMap,
                    "entry" to entry,
                    "perKill" to perKill,
                    "prize" to prize,
                    "slots" to slots,
                    "joinedCount" to 0L,
                    "takenSlots" to emptyList<Long>(),
                    "rules" to cleanRules,
                    "roomId" to "",
                    "roomPass" to "",
                    "status" to MatchStatus.LIVE.wireValue,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAutoScheduledMatches(
        schedule: AutoMatchSchedule,
        suppressedIds: Set<String> = emptySet(),
        forceRecreate: Boolean = false
    ): Result<AutoSyncResult> {
        val path = "matches"
        return try {
            val uid = requireUserId()
            val norm = schedule.normalized()
            if (!norm.enabled && !forceRecreate) {
                return Result.success(AutoSyncResult(createdCount = 0, updatedCount = 0, cleanedCount = 0))
            }

            val nowMillis = System.currentTimeMillis()
            val snapshot = db.collection("matches").get().await()
            val existingById = snapshot.documents.associateBy { it.id }

            val batchOps = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            var cleanedCount = 0
            var createdCount = 0
            var updatedCount = 0

            if (norm.autoCleanExpired) {
                snapshot.documents.forEach { doc ->
                    val scheduledMs = parseAutoSlotScheduledMillis(doc.id) ?: return@forEach
                    val joined = doc.getLong("joinedCount") ?: 0L
                    val status = doc.getString("status") ?: MatchStatus.LIVE.wireValue
                    if (status == MatchStatus.LIVE.wireValue && joined == 0L && scheduledMs < nowMillis) {
                        val ref = doc.reference
                        batchOps += { batch -> batch.delete(ref) }
                        cleanedCount += 1
                    }
                }
            }

            if (norm.enabled) {
                val slots = norm.computeScheduledSlots(nowMillis)
                for (slot in slots) {
                    val existingDoc = existingById[slot.docId]
                    if (existingDoc == null) {
                        if (!forceRecreate && slot.docId in suppressedIds) continue
                        val docRef = db.collection("matches").document(slot.docId)
                        val createPayload = mapOf(
                            "title" to slot.title,
                            "game" to norm.game,
                            "matchMode" to norm.matchMode,
                            "teamFormat" to norm.teamFormat,
                            "matchTime" to slot.matchTime,
                            "mapName" to norm.mapName,
                            "entry" to norm.entry,
                            "perKill" to norm.perKill,
                            "prize" to norm.prize,
                            "slots" to norm.slots,
                            "joinedCount" to 0L,
                            "takenSlots" to emptyList<Long>(),
                            "rules" to norm.rules,
                            "roomId" to "",
                            "roomPass" to "",
                            "status" to MatchStatus.LIVE.wireValue,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        batchOps += { batch -> batch.set(docRef, createPayload) }
                        createdCount += 1
                    } else if (forceRecreate) {
                        val joined = existingDoc.getLong("joinedCount") ?: 0L
                        val status = existingDoc.getString("status") ?: MatchStatus.LIVE.wireValue
                        if (status == MatchStatus.LIVE.wireValue && joined == 0L) {
                            val docRef = existingDoc.reference
                            val updatePayload = mapOf(
                                "title" to slot.title,
                                "game" to norm.game,
                                "matchMode" to norm.matchMode,
                                "teamFormat" to norm.teamFormat,
                                "matchTime" to slot.matchTime,
                                "mapName" to norm.mapName,
                                "entry" to norm.entry,
                                "perKill" to norm.perKill,
                                "prize" to norm.prize,
                                "slots" to norm.slots,
                                "rules" to norm.rules,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            batchOps += { batch -> batch.update(docRef, updatePayload) }
                            updatedCount += 1
                        }
                    }
                }
            }

            batchOps.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op -> op(batch) }
                batch.commit().await()
            }

            Result.success(
                AutoSyncResult(
                    createdCount = createdCount,
                    updatedCount = updatedCount,
                    cleanedCount = cleanedCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearEmptyAutoScheduledMatches(): Result<Int> {
        val path = "matches"
        return try {
            requireUserId()
            val snapshot = db.collection("matches")
                .whereEqualTo("status", MatchStatus.LIVE.wireValue)
                .get()
                .await()
            val targets = snapshot.documents.filter { doc ->
                doc.id.startsWith("auto_") && (doc.getLong("joinedCount") ?: 0L) == 0L
            }
            targets.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomCredentials(matchId: String, roomId: String, roomPass: String): Result<Unit> {
        val cleanId = roomId.trim()
        val cleanPass = roomPass.trim()
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank()) { "Match ID missing." }
            require(cleanId.length <= 40 && cleanPass.length <= 40) { "Room credentials must be at most 40 characters." }
            db.collection("matches").document(matchId).update(
                mapOf(
                    "roomId" to cleanId,
                    "roomPass" to cleanPass,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchStatus(matchId: String, newStatus: MatchStatus): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank()) { "Match ID missing." }
            db.collection("matches").document(matchId).update(
                mapOf(
                    "status" to newStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank()) { "Match ID missing." }
            db.collection("matches").document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun payMatchRewardAtomic(
        matchId: String,
        registration: MatchRegistration,
        killsCount: Long,
        prizeAmount: Long,
        markWinner: Boolean,
        note: String,
        markMatchCompleted: Boolean
    ): Result<Unit> {
        val cleanNote = note.trim().take(100)
        val path = "registrations/${registration.id}"
        return try {
            requireUserId()
            require(matchId.isNotBlank() && registration.userId.isNotBlank()) { "Invalid match registration." }
            require(killsCount in 0L..1000L) { "Kills must be between 0 and 1000." }
            require(prizeAmount in 1L..10_000_000L) { "Payout amount must be at least ₹1." }

            val regId = registration.id.ifBlank { "${matchId}_${registration.userId}" }
            val regRef = db.collection("registrations").document(regId)
            val userRef = db.collection("users").document(registration.userId)
            val matchRef = db.collection("matches").document(matchId)

            db.runTransaction { tx ->
                val regSnap = tx.get(regRef)
                val userSnap = tx.get(userRef)
                val matchSnap = tx.get(matchRef)

                if (!regSnap.exists()) throw IllegalStateException("Player registration not found.")
                if (!userSnap.exists()) throw IllegalStateException("Player account not found.")
                if (!matchSnap.exists()) throw IllegalStateException("Match not found.")

                val prevKills = regSnap.getLong("kills") ?: 0L
                val prevPrizeWon = regSnap.getLong("prizeWon") ?: 0L
                val prevIsWinner = regSnap.getBoolean("isWinner") ?: false
                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val prevTotalPaid = matchSnap.getLong("totalPrizePaid") ?: 0L
                val existingSummary = matchSnap.getString("winnerSummary").orEmpty()
                val existingStatus = matchSnap.getString("status") ?: MatchStatus.LIVE.wireValue

                val newPlayerKills = (prevKills + killsCount).coerceAtMost(1000L)
                val newPlayerPrizeWon = (prevPrizeWon + prizeAmount).coerceAtMost(10_000_000L)
                val newIsWinner = prevIsWinner || markWinner
                val resolvedNote = cleanNote.ifBlank {
                    buildString {
                        if (markWinner) append("Winner")
                        if (killsCount > 0L) {
                            if (isNotEmpty()) append(" • ")
                            append("$killsCount Kills")
                        }
                        if (isEmpty()) append("Match Reward")
                    }
                }
                val newMatchTotalPaid = (prevTotalPaid + prizeAmount).coerceAtMost(10_000_000L)
                val playerIgn = regSnap.getString("ign") ?: registration.ign
                val winnerTag = "$playerIgn (₹$newPlayerPrizeWon)"
                val updatedSummary = when {
                    markWinner -> {
                        if (existingSummary.isBlank()) winnerTag
                        else if (existingSummary.contains(playerIgn)) winnerTag
                        else "$winnerTag, $existingSummary"
                    }
                    existingSummary.isBlank() -> "$playerIgn (₹$newPlayerPrizeWon)"
                    else -> existingSummary
                }.take(160)

                val nextStatus = if (markMatchCompleted) MatchStatus.COMPLETED.wireValue else existingStatus
                val currentWinning = (userSnap.getLong("winningBalance") ?: 0L).coerceIn(0L, currentWallet)
                val updatedWallet = (currentWallet + prizeAmount).coerceAtMost(10_000_000L)
                val updatedWinning = (currentWinning + prizeAmount).coerceAtMost(updatedWallet)

                tx.update(
                    regRef,
                    mapOf(
                        "kills" to newPlayerKills,
                        "prizeWon" to newPlayerPrizeWon,
                        "isWinner" to newIsWinner,
                        "payoutNote" to resolvedNote,
                        "paidAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "winningBalance" to updatedWinning,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    matchRef,
                    mapOf(
                        "totalPrizePaid" to newMatchTotalPaid,
                        "winnerSummary" to updatedSummary,
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun approveDepositAtomic(deposit: DepositRequest): Result<Long> {
        val path = "deposits/${deposit.id}"
        return try {
            val uid = requireUserId()
            require(deposit.id.isNotBlank() && deposit.userId.isNotBlank()) { "Invalid deposit record." }
            val serverNowMs = if (deposit.isPassOrder) {
                fetchServerTimeMs(uid)
            } else {
                ServerClock.nowMillis()
            }

            val depRef = db.collection("deposits").document(deposit.id)
            val userRef = db.collection("users").document(deposit.userId)
            val settingsRef = db.collection("settings").document("app")
            val vipPassRef = db.collection("vipPasses").document()
            val referPassRef = db.collection("referPasses").document()

            val creditedBonus = db.runTransaction { tx ->
                val settingsSnap = tx.get(settingsRef)
                val depSnap = tx.get(depRef)
                val userSnap = tx.get(userRef)
                if (!depSnap.exists()) throw IllegalStateException("Deposit request not found.")
                if (!userSnap.exists()) throw IllegalStateException("Player account not found.")
                if (depSnap.getString("status") != "Pending") throw IllegalStateException("Deposit already processed.")

                val amount = depSnap.getLong("amount") ?: 0L
                val purpose = (depSnap.getString("purpose") ?: DEPOSIT_PURPOSE_WALLET).trim().uppercase()
                val nowMs = serverNowMs
                val trimmedIgn = (userSnap.getString("ign") ?: deposit.ign).trim().take(30)
                val cleanIgn = if (trimmedIgn.length < 2) "Player" else trimmedIgn

                when (purpose) {
                    DEPOSIT_PURPOSE_VIP_PASS -> {
                        val existingVipMs = userSnap.getTimestamp("vipExpiresAt")?.toDate()?.time ?: 0L
                        if (existingVipMs > nowMs) {
                            throw IllegalStateException("Player already has an active PRO VIP Pass.")
                        }
                        val durationDays = if (settingsSnap.exists()) {
                            (settingsSnap.getLong("vipPassDays") ?: 30L).coerceIn(7L, 90L)
                        } else 30L
                        val expiresAt = Timestamp(Date(nowMs + durationDays * 86_400_000L))
                        val prevVipCount = userSnap.getLong("vipPassCount") ?: 0L
                        val prevVipSpent = userSnap.getLong("vipTotalSpent") ?: 0L

                        tx.update(
                            depRef,
                            mapOf(
                                "status" to "Approved",
                                "bonusAmount" to 0L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            vipPassRef,
                            mapOf(
                                "userId" to deposit.userId,
                                "ign" to cleanIgn,
                                "pricePaid" to amount,
                                "durationDays" to durationDays,
                                "depositId" to deposit.id,
                                "purchasedAt" to FieldValue.serverTimestamp(),
                                "expiresAt" to expiresAt
                            )
                        )
                        tx.update(
                            userRef,
                            mapOf(
                                "vipExpiresAt" to expiresAt,
                                "vipPassCount" to (prevVipCount + 1L),
                                "vipTotalSpent" to (prevVipSpent + amount),
                                "lastVipPassId" to vipPassRef.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        0L
                    }

                    DEPOSIT_PURPOSE_REFER_PASS -> {
                        val existingRefMs = userSnap.getTimestamp("referPassExpiresAt")?.toDate()?.time ?: 0L
                        if (existingRefMs > nowMs) {
                            throw IllegalStateException("Player already has an active 2X Refer Pass.")
                        }
                        val durationDays = if (settingsSnap.exists()) {
                            (settingsSnap.getLong("referPassDays") ?: 30L).coerceIn(7L, 90L)
                        } else 30L
                        val expiresAt = Timestamp(Date(nowMs + durationDays * 86_400_000L))
                        val prevCount = userSnap.getLong("referPassCount") ?: 0L
                        val prevSpent = userSnap.getLong("referPassTotalSpent") ?: 0L

                        tx.update(
                            depRef,
                            mapOf(
                                "status" to "Approved",
                                "bonusAmount" to 0L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            referPassRef,
                            mapOf(
                                "userId" to deposit.userId,
                                "ign" to cleanIgn,
                                "pricePaid" to amount,
                                "durationDays" to durationDays,
                                "depositId" to deposit.id,
                                "purchasedAt" to FieldValue.serverTimestamp(),
                                "expiresAt" to expiresAt
                            )
                        )
                        tx.update(
                            userRef,
                            mapOf(
                                "referPassExpiresAt" to expiresAt,
                                "referPassCount" to (prevCount + 1L),
                                "referPassTotalSpent" to (prevSpent + amount),
                                "lastReferPassId" to referPassRef.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        0L
                    }

                    else -> {
                        val currentWallet = userSnap.getLong("wallet") ?: 0L
                        val bonusPercent = if (settingsSnap.exists()) {
                            (settingsSnap.getLong("depositBonusPercent") ?: 0L).coerceIn(0L, 100L)
                        } else {
                            0L
                        }
                        val minOfferAmount = if (settingsSnap.exists()) {
                            (settingsSnap.getLong("depositOfferMinAmount") ?: 0L).coerceIn(0L, 100_000L)
                        } else {
                            0L
                        }
                        val bonusAmount = if (bonusPercent > 0L && amount >= minOfferAmount) {
                            ((amount * bonusPercent) / 100L).coerceIn(0L, amount)
                        } else {
                            0L
                        }
                        val updatedWallet = (currentWallet + amount + bonusAmount).coerceAtMost(10_000_000L)

                        tx.update(
                            depRef,
                            mapOf(
                                "status" to "Approved",
                                "bonusAmount" to bonusAmount,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            userRef,
                            mapOf(
                                "wallet" to updatedWallet,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        bonusAmount
                    }
                }
            }.await()
            Result.success(creditedBonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectDeposit(depositId: String): Result<Unit> {
        val path = "deposits/$depositId"
        return try {
            requireUserId()
            require(depositId.isNotBlank()) { "Deposit ID missing." }
            db.collection("deposits").document(depositId).update(
                mapOf(
                    "status" to "Rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markWithdrawalPaid(withdrawalId: String): Result<Unit> {
        val path = "withdrawals/$withdrawalId"
        return try {
            requireUserId()
            require(withdrawalId.isNotBlank()) { "Withdrawal ID missing." }
            db.collection("withdrawals").document(withdrawalId).update(
                mapOf(
                    "status" to "Paid",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectAndRefundWithdrawalAtomic(withdrawal: WithdrawalRequest): Result<Unit> {
        val path = "withdrawals/${withdrawal.id}"
        return try {
            requireUserId()
            require(withdrawal.id.isNotBlank() && withdrawal.userId.isNotBlank()) { "Invalid withdrawal record." }

            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val userRef = db.collection("users").document(withdrawal.userId)
            db.runTransaction { tx ->
                val wdSnap = tx.get(wdRef)
                val userSnap = tx.get(userRef)
                if (!wdSnap.exists()) throw IllegalStateException("Withdrawal request not found.")
                if (wdSnap.getString("status") != "Pending") throw IllegalStateException("Withdrawal already processed.")
                val amount = wdSnap.getLong("amount") ?: 0L
                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val currentWinning = (userSnap.getLong("winningBalance") ?: 0L).coerceIn(0L, currentWallet)
                val updatedWallet = (currentWallet + amount).coerceAtMost(10_000_000L)
                val updatedWinning = (currentWinning + amount).coerceAtMost(updatedWallet)

                tx.update(
                    wdRef,
                    mapOf(
                        "status" to "Rejected",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "winningBalance" to updatedWinning,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustUserWalletAtomic(
        targetUserId: String,
        delta: Long,
        addAsWinning: Boolean = false
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID missing." }
            require(delta != 0L) { "Enter a non-zero amount." }

            val userRef = db.collection("users").document(targetUserId)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                val current = userSnap.getLong("wallet") ?: 0L
                val currentWinning = (userSnap.getLong("winningBalance") ?: 0L).coerceIn(0L, current)
                val updated = max(0L, current + delta).coerceAtMost(10_000_000L)
                val updatedWinning = when {
                    delta > 0L && addAsWinning -> (currentWinning + delta).coerceAtMost(updated)
                    else -> currentWinning.coerceAtMost(updated)
                }
                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updated,
                        "winningBalance" to updatedWinning,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimWatchedAdRewardAtomic(): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "adRewardStates/$uid"
        return try {
            val serverNowMs = if (ServerClock.isSynced()) ServerClock.nowMillis() else fetchServerTimeMs(uid)
            val settingsRef = db.collection("settings").document("app")
            val userRef = db.collection("users").document(uid)
            val adStateRef = db.collection("adRewardStates").document(uid)

            val credited = db.runTransaction { tx ->
                val settingsSnap = tx.get(settingsRef)
                val userSnap = tx.get(userRef)
                val adSnap = tx.get(adStateRef)

                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                val adsEnabled = if (settingsSnap.exists()) (settingsSnap.getBoolean("adsEnabled") ?: false) else true
                if (!adsEnabled) throw IllegalStateException("Watch & Earn ads are currently paused by Admin.")

                val rewardAmount = if (settingsSnap.exists()) {
                    (settingsSnap.getLong("adRewardAmount") ?: 1L).coerceIn(0L, 10L)
                } else {
                    1L
                }
                val dailyLimit = if (settingsSnap.exists()) {
                    (settingsSnap.getLong("dailyAdLimit") ?: 5L).coerceIn(0L, 20L)
                } else {
                    5L
                }
                if (rewardAmount <= 0L || dailyLimit <= 0L) {
                    throw IllegalStateException("Ad rewards are currently disabled by Admin.")
                }

                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val updatedWallet = (currentWallet + rewardAmount).coerceAtMost(10_000_000L)

                if (!adSnap.exists()) {
                    tx.set(
                        adStateRef,
                        mapOf(
                            "userId" to uid,
                            "dayStartAt" to FieldValue.serverTimestamp(),
                            "adsWatchedToday" to 1L,
                            "totalAdsWatched" to 1L,
                            "totalAdEarnings" to rewardAmount,
                            "lastRewardAmount" to rewardAmount,
                            "lastAdRewardAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val nowMs = max(serverNowMs, ServerClock.nowMillis())
                    val lastRewardMs = adSnap.getTimestamp("lastAdRewardAt")?.toDate()?.time ?: 0L
                    if (nowMs - lastRewardMs < 5_000L) {
                        throw IllegalStateException("Please wait a few seconds before claiming the next ad reward.")
                    }
                    val existingDayStart = adSnap.getTimestamp("dayStartAt")
                    val dayStartMs = existingDayStart?.toDate()?.time ?: 0L
                    val isNewWindow = existingDayStart == null ||
                        AdRewardState.istDayIndex(nowMs) > AdRewardState.istDayIndex(dayStartMs)
                    val prevWatchedToday = adSnap.getLong("adsWatchedToday") ?: 0L
                    val newWatchedToday = if (isNewWindow) 1L else prevWatchedToday + 1L
                    if (newWatchedToday > dailyLimit) {
                        throw IllegalStateException("Daily limit of $dailyLimit ads reached! Next $dailyLimit ads unlock at 12:00 AM tonight.")
                    }
                    val prevTotalWatched = adSnap.getLong("totalAdsWatched") ?: 0L
                    val prevTotalEarnings = adSnap.getLong("totalAdEarnings") ?: 0L

                    val updates = mutableMapOf<String, Any>(
                        "adsWatchedToday" to newWatchedToday,
                        "totalAdsWatched" to (prevTotalWatched + 1L),
                        "totalAdEarnings" to (prevTotalEarnings + rewardAmount),
                        "lastRewardAmount" to rewardAmount,
                        "lastAdRewardAt" to FieldValue.serverTimestamp()
                    )
                    if (isNewWindow) {
                        updates["dayStartAt"] = FieldValue.serverTimestamp()
                    }
                    tx.update(adStateRef, updates)
                }

                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                rewardAmount
            }.await()
            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckInAtomic(): Result<Pair<Long, Long>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "dailyBonusStates/$uid"
        return try {
            val settingsRef = db.collection("settings").document("app")
            val userRef = db.collection("users").document(uid)
            val bonusRef = db.collection("dailyBonusStates").document(uid)

            val outcome = db.runTransaction { tx ->
                val settingsSnap = tx.get(settingsRef)
                val userSnap = tx.get(userRef)
                val bonusSnap = tx.get(bonusRef)

                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                val streakOn = if (settingsSnap.exists() && settingsSnap.contains("dailyStreakEnabled")) {
                    settingsSnap.getBoolean("dailyStreakEnabled") ?: true
                } else true
                if (!streakOn) throw IllegalStateException("Daily Check-in Streak is currently paused by Admin.")

                val baseReward = if (settingsSnap.exists() && settingsSnap.contains("dailyStreakBaseReward")) {
                    (settingsSnap.getLong("dailyStreakBaseReward") ?: 1L).coerceIn(1L, 5L)
                } else 1L
                val day7Reward = if (settingsSnap.exists() && settingsSnap.contains("dailyStreakDay7Reward")) {
                    (settingsSnap.getLong("dailyStreakDay7Reward") ?: 10L).coerceIn(1L, 50L)
                } else 10L

                val currentWallet = userSnap.getLong("wallet") ?: 0L

                if (!bonusSnap.exists()) {
                    val reward = baseReward
                    val updatedWallet = (currentWallet + reward).coerceAtMost(10_000_000L)
                    tx.set(
                        bonusRef,
                        mapOf(
                            "userId" to uid,
                            "streakCount" to 1L,
                            "lastCheckInAt" to FieldValue.serverTimestamp(),
                            "totalCheckIns" to 1L,
                            "totalStreakEarnings" to reward,
                            "freeSpinsToday" to 0L,
                            "adSpinsToday" to 0L,
                            "totalSpins" to 0L,
                            "totalSpinEarnings" to 0L,
                            "lastClaimType" to "CHECKIN",
                            "lastClaimAmount" to reward,
                            "lastClaimAt" to FieldValue.serverTimestamp(),
                            "totalClaimCount" to 1L
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "wallet" to updatedWallet,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    Pair(1L, reward)
                } else {
                    val nowMs = System.currentTimeMillis()
                    val lastClaimMs = bonusSnap.getTimestamp("lastClaimAt")?.toDate()?.time ?: 0L
                    if (nowMs - lastClaimMs < 4_500L) {
                        throw IllegalStateException("Please wait a few seconds before claiming again.")
                    }
                    val lastCheckIn = bonusSnap.getTimestamp("lastCheckInAt")
                    val lastCheckInMs = lastCheckIn?.toDate()?.time ?: 0L
                    if (lastCheckIn != null && (nowMs - lastCheckInMs) < (20L * 3600L * 1000L + 5_000L)) {
                        throw IllegalStateException("Today's check-in bonus is already claimed! Come back tomorrow.")
                    }
                    val prevStreak = bonusSnap.getLong("streakCount") ?: 0L
                    val keepStreak = lastCheckIn != null &&
                        prevStreak in 1L..6L &&
                        (nowMs - lastCheckInMs) < (48L * 3600L * 1000L - 10_000L)
                    val nextStreak = if (keepStreak) prevStreak + 1L else 1L
                    val reward = if (nextStreak == 7L) day7Reward else nextStreak * baseReward

                    val prevTotalCheckIns = bonusSnap.getLong("totalCheckIns") ?: 0L
                    val prevTotalStreakEarnings = bonusSnap.getLong("totalStreakEarnings") ?: 0L
                    val prevTotalClaims = bonusSnap.getLong("totalClaimCount") ?: 0L
                    val updatedWallet = (currentWallet + reward).coerceAtMost(10_000_000L)

                    tx.update(
                        bonusRef,
                        mapOf(
                            "streakCount" to nextStreak,
                            "lastCheckInAt" to FieldValue.serverTimestamp(),
                            "totalCheckIns" to (prevTotalCheckIns + 1L),
                            "totalStreakEarnings" to (prevTotalStreakEarnings + reward),
                            "lastClaimType" to "CHECKIN",
                            "lastClaimAmount" to reward,
                            "lastClaimAt" to FieldValue.serverTimestamp(),
                            "totalClaimCount" to (prevTotalClaims + 1L)
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "wallet" to updatedWallet,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    Pair(nextStreak, reward)
                }
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimSpinRewardAtomic(prizeAmount: Long, isAdSpin: Boolean): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "dailyBonusStates/$uid"
        return try {
            require(prizeAmount in 1L..50L) { "Invalid spin reward amount." }
            val settingsRef = db.collection("settings").document("app")
            val userRef = db.collection("users").document(uid)
            val bonusRef = db.collection("dailyBonusStates").document(uid)

            val credited = db.runTransaction { tx ->
                val settingsSnap = tx.get(settingsRef)
                val userSnap = tx.get(userRef)
                val bonusSnap = tx.get(bonusRef)

                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                val spinOn = if (settingsSnap.exists() && settingsSnap.contains("spinEnabled")) {
                    settingsSnap.getBoolean("spinEnabled") ?: true
                } else true
                if (!spinOn) throw IllegalStateException("Lucky Spin Wheel is currently paused by Admin.")

                val adsOn = if (settingsSnap.exists()) (settingsSnap.getBoolean("adsEnabled") ?: false) else true
                if (isAdSpin && !adsOn) throw IllegalStateException("Ad Spins are unavailable right now.")

                val freeLimit = if (settingsSnap.exists() && settingsSnap.contains("dailyFreeSpins")) {
                    (settingsSnap.getLong("dailyFreeSpins") ?: 1L).coerceIn(0L, 5L)
                } else 1L
                val adLimit = if (settingsSnap.exists() && settingsSnap.contains("dailyAdSpins")) {
                    (settingsSnap.getLong("dailyAdSpins") ?: 2L).coerceIn(0L, 10L)
                } else 2L
                val spinMax = if (settingsSnap.exists() && settingsSnap.contains("spinMaxReward")) {
                    (settingsSnap.getLong("spinMaxReward") ?: 10L).coerceIn(1L, 50L)
                } else 10L

                val finalPrize = prizeAmount.coerceIn(1L, spinMax)
                val claimType = if (isAdSpin) "SPIN_AD" else "SPIN_FREE"
                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val updatedWallet = (currentWallet + finalPrize).coerceAtMost(10_000_000L)

                if (!bonusSnap.exists()) {
                    if (!isAdSpin && freeLimit < 1L) throw IllegalStateException("No free spins enabled today.")
                    if (isAdSpin && adLimit < 1L) throw IllegalStateException("No ad spins enabled today.")

                    tx.set(
                        bonusRef,
                        mapOf(
                            "userId" to uid,
                            "streakCount" to 0L,
                            "totalCheckIns" to 0L,
                            "totalStreakEarnings" to 0L,
                            "spinDayStartAt" to FieldValue.serverTimestamp(),
                            "freeSpinsToday" to if (isAdSpin) 0L else 1L,
                            "adSpinsToday" to if (isAdSpin) 1L else 0L,
                            "totalSpins" to 1L,
                            "totalSpinEarnings" to finalPrize,
                            "lastClaimType" to claimType,
                            "lastClaimAmount" to finalPrize,
                            "lastClaimAt" to FieldValue.serverTimestamp(),
                            "totalClaimCount" to 1L
                        )
                    )
                } else {
                    val nowMs = System.currentTimeMillis()
                    val lastClaimMs = bonusSnap.getTimestamp("lastClaimAt")?.toDate()?.time ?: 0L
                    if (nowMs - lastClaimMs < 4_500L) {
                        throw IllegalStateException("Please wait a few seconds before spinning again.")
                    }
                    val existingSpinStart = bonusSnap.getTimestamp("spinDayStartAt")
                    val spinStartMs = existingSpinStart?.toDate()?.time ?: 0L
                    val isNewWindow = existingSpinStart == null || (nowMs - spinStartMs) >= 86_402_000L

                    val prevFree = if (isNewWindow) 0L else (bonusSnap.getLong("freeSpinsToday") ?: 0L)
                    val prevAd = if (isNewWindow) 0L else (bonusSnap.getLong("adSpinsToday") ?: 0L)
                    val nextFree = if (isAdSpin) prevFree else prevFree + 1L
                    val nextAd = if (isAdSpin) prevAd + 1L else prevAd

                    if (!isAdSpin && nextFree > freeLimit) {
                        throw IllegalStateException("Daily free spin used! Watch an ad for an extra spin.")
                    }
                    if (isAdSpin && nextAd > adLimit) {
                        throw IllegalStateException("All daily extra spins used! Come back after 24 hours.")
                    }

                    val prevTotalSpins = bonusSnap.getLong("totalSpins") ?: 0L
                    val prevTotalSpinEarnings = bonusSnap.getLong("totalSpinEarnings") ?: 0L
                    val prevTotalClaims = bonusSnap.getLong("totalClaimCount") ?: 0L

                    val updates = mutableMapOf<String, Any>(
                        "freeSpinsToday" to nextFree,
                        "adSpinsToday" to nextAd,
                        "totalSpins" to (prevTotalSpins + 1L),
                        "totalSpinEarnings" to (prevTotalSpinEarnings + finalPrize),
                        "lastClaimType" to claimType,
                        "lastClaimAmount" to finalPrize,
                        "lastClaimAt" to FieldValue.serverTimestamp(),
                        "totalClaimCount" to (prevTotalClaims + 1L)
                    )
                    if (isNewWindow) {
                        updates["spinDayStartAt"] = FieldValue.serverTimestamp()
                    }
                    tx.update(bonusRef, updates)
                }

                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                finalPrize
            }.await()
            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimScratchRewardAtomic(prizeAmount: Long): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "dailyBonusStates/$uid"
        return try {
            val safePrize = prizeAmount.coerceIn(1L, 10L)
            val userRef = db.collection("users").document(uid)
            val bonusRef = db.collection("dailyBonusStates").document(uid)

            val credited = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val bonusSnap = tx.get(bonusRef)
                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val updatedWallet = (currentWallet + safePrize).coerceAtMost(10_000_000L)

                if (!bonusSnap.exists()) {
                    tx.set(
                        bonusRef,
                        mapOf(
                            "userId" to uid,
                            "streakCount" to 0L,
                            "totalCheckIns" to 0L,
                            "totalStreakEarnings" to 0L,
                            "freeSpinsToday" to 0L,
                            "adSpinsToday" to 0L,
                            "totalSpins" to 0L,
                            "totalSpinEarnings" to 0L,
                            "scratchDayStartAt" to FieldValue.serverTimestamp(),
                            "scratchesToday" to 1L,
                            "totalScratches" to 1L,
                            "totalScratchEarnings" to safePrize,
                            "lastClaimType" to "SCRATCH_FREE",
                            "lastClaimAmount" to safePrize,
                            "lastClaimAt" to FieldValue.serverTimestamp(),
                            "totalClaimCount" to 1L
                        )
                    )
                } else {
                    val nowMs = System.currentTimeMillis()
                    val lastClaimMs = bonusSnap.getTimestamp("lastClaimAt")?.toDate()?.time ?: 0L
                    if (nowMs - lastClaimMs < 4_500L) {
                        throw IllegalStateException("Please wait a few seconds before claiming again.")
                    }
                    val isVip = (userSnap.getTimestamp("vipExpiresAt")?.toDate()?.time ?: 0L) > ServerClock.nowMillis()
                    val existingScratchStart = bonusSnap.getTimestamp("scratchDayStartAt")
                    val scratchStartMs = existingScratchStart?.toDate()?.time ?: 0L
                    val isNewWindow = existingScratchStart == null || (nowMs - scratchStartMs) >= 86_402_000L
                    val prevScratchesToday = bonusSnap.getLong("scratchesToday") ?: 0L
                    val canSecondVipScratch = isVip && !isNewWindow && prevScratchesToday == 1L
                    if (!isNewWindow && !canSecondVipScratch) {
                        val msg = if (isVip) {
                            "Both VIP scratch cards (2/2) are claimed today! Come back tomorrow."
                        } else {
                            "Today's mystery scratch card is already claimed! Upgrade to PRO VIP for 2x daily scratch cards."
                        }
                        throw IllegalStateException(msg)
                    }
                    val prevTotalScratches = bonusSnap.getLong("totalScratches") ?: 0L
                    val prevTotalScratchEarnings = bonusSnap.getLong("totalScratchEarnings") ?: 0L
                    val prevTotalClaims = bonusSnap.getLong("totalClaimCount") ?: 0L

                    val updateMap = mutableMapOf<String, Any>(
                        "scratchesToday" to if (isNewWindow) 1L else 2L,
                        "totalScratches" to (prevTotalScratches + 1L),
                        "totalScratchEarnings" to (prevTotalScratchEarnings + safePrize),
                        "lastClaimType" to "SCRATCH_FREE",
                        "lastClaimAmount" to safePrize,
                        "lastClaimAt" to FieldValue.serverTimestamp(),
                        "totalClaimCount" to (prevTotalClaims + 1L)
                    )
                    if (isNewWindow) {
                        updateMap["scratchDayStartAt"] = FieldValue.serverTimestamp()
                    }
                    tx.update(bonusRef, updateMap)
                }

                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                safePrize
            }.await()
            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimReferralMilestoneAtomic(tier: Long): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val expectedBonus = squadMilestoneBonusForTier(tier)
        if (expectedBonus <= 0L) {
            return Result.failure(IllegalArgumentException("Unknown squad milestone tier."))
        }
        val docId = "${uid}_$tier"
        val path = "referralMilestones/$docId"
        return try {
            val userRef = db.collection("users").document(uid)
            val claimRef = db.collection("referralMilestones").document(docId)

            val credited = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val claimSnap = tx.get(claimRef)

                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                if (claimSnap.exists()) throw IllegalStateException("This squad milestone reward is already claimed.")

                val currentReferrals = userSnap.getLong("referralCount") ?: 0L
                if (currentReferrals < tier) {
                    throw IllegalStateException("Invite ${tier - currentReferrals} more friend(s) to unlock this bonus.")
                }

                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val updatedWallet = (currentWallet + expectedBonus).coerceAtMost(10_000_000L)

                tx.set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "tier" to tier,
                        "bonusAmount" to expectedBonus,
                        "referralCountAtClaim" to currentReferrals,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                expectedBonus
            }.await()
            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Pass activation is exclusively executed atomically via Admin UPI deposit verification (approveDepositAtomic).

    suspend fun claimBooyahPassTierAtomic(tier: Long, track: String): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTrack = track.trim().uppercase()
        if (cleanTrack != "FREE" && cleanTrack != "PRO") {
            return Result.failure(IllegalArgumentException("Invalid Booyah Pass track."))
        }
        val tierSpec = BOOYAH_PASS_TIERS.firstOrNull { it.tier == tier }
            ?: return Result.failure(IllegalArgumentException("Unknown Booyah Pass tier."))
        val expectedBonus = booyahBonusFor(cleanTrack, tier)
        val claimId = "${uid}_${cleanTrack}_$tier"
        val path = "passClaims/$claimId"
        return try {
            val userRef = db.collection("users").document(uid)
            val bonusRef = db.collection("dailyBonusStates").document(uid)
            val adRef = db.collection("adRewardStates").document(uid)
            val claimRef = db.collection("passClaims").document(claimId)

            val credited = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val bonusSnap = tx.get(bonusRef)
                val adSnap = tx.get(adRef)
                val claimSnap = tx.get(claimRef)

                if (!userSnap.exists()) throw IllegalStateException("Player profile not found.")
                if (claimSnap.exists()) throw IllegalStateException("Level $tier ($cleanTrack) reward is already claimed.")

                if (cleanTrack == "PRO") {
                    val vipMs = userSnap.getTimestamp("vipExpiresAt")?.toDate()?.time ?: 0L
                    if (vipMs <= ServerClock.nowMillis()) {
                        throw IllegalStateException("PRO VIP Battle Pass required to claim PRO track rewards!")
                    }
                }

                val refCount = userSnap.getLong("referralCount") ?: 0L
                val totalClaims = if (bonusSnap.exists()) bonusSnap.getLong("totalClaimCount") ?: 0L else 0L
                val totalAds = if (adSnap.exists()) adSnap.getLong("totalAdsWatched") ?: 0L else 0L
                val booyahXp = computeBooyahPassXp(
                    referralCount = refCount,
                    totalBonusClaims = totalClaims,
                    totalAdsWatched = totalAds
                )
                if (booyahXp < tierSpec.requiredXp) {
                    throw IllegalStateException("Earn ${tierSpec.requiredXp - booyahXp} more Booyah XP (Check-ins, Spin, Scratch, Ads or Invites) to unlock Level $tier!")
                }

                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val updatedWallet = (currentWallet + expectedBonus).coerceAtMost(10_000_000L)

                tx.set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "track" to cleanTrack,
                        "tier" to tier,
                        "bonusAmount" to expectedBonus,
                        "xpAtClaim" to booyahXp,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "lastPassClaimId" to claimId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                expectedBonus
            }.await()
            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(
        upiId: String,
        upiName: String,
        adminPhone: String,
        referralBonus: Long = 10L,
        appDownloadUrl: String = DEFAULT_APP_DOWNLOAD_URL,
        withdrawalFeePercent: Long = 5L,
        minWithdrawal: Long = 50L,
        sponsorTitle: String = "",
        sponsorSubtitle: String = "",
        sponsorUrl: String = "",
        depositBonusPercent: Long = 0L,
        depositOfferMinAmount: Long = 0L,
        depositOfferLabel: String = "",
        adsEnabled: Boolean = false,
        adsTestMode: Boolean = false,
        unityGameId: String = "",
        unityBannerPlacementId: String = "Banner_Android",
        unityInterstitialPlacementId: String = "Interstitial_Android",
        unityRewardedPlacementId: String = "Rewarded_Android",
        adRewardAmount: Long = 1L,
        dailyAdLimit: Long = 5L,
        dailyStreakEnabled: Boolean = true,
        dailyStreakBaseReward: Long = 1L,
        dailyStreakDay7Reward: Long = 10L,
        spinEnabled: Boolean = true,
        dailyFreeSpins: Long = 1L,
        dailyAdSpins: Long = 2L,
        spinMaxReward: Long = 10L,
        tasksEnabled: Boolean = true,
        offerwallUrl: String = "",
        vipPassEnabled: Boolean = true,
        vipPassPrice: Long = 49L,
        vipPassDays: Long = 30L,
        referPassEnabled: Boolean = true,
        referPassPrice: Long = 29L,
        referPassDays: Long = 30L
    ): Result<Unit> {
        val cleanUpiId = upiId.trim()
        val cleanUpiName = upiName.trim()
        val cleanPhone = adminPhone.trim()
        val cleanDownloadUrl = appDownloadUrl.trim().ifBlank { DEFAULT_APP_DOWNLOAD_URL }
        val cleanSponsorTitle = sponsorTitle.trim()
        val cleanSponsorSubtitle = sponsorSubtitle.trim()
        val cleanSponsorUrl = sponsorUrl.trim()
        val cleanOfferLabel = depositOfferLabel.trim()
        val cleanUnityGameId = unityGameId.trim()
        val cleanBannerId = unityBannerPlacementId.trim().ifBlank { "Banner_Android" }
        val cleanInterstitialId = unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" }
        val cleanRewardedId = unityRewardedPlacementId.trim().ifBlank { "Rewarded_Android" }
        val cleanOfferwallUrl = offerwallUrl.trim()
        val path = "settings/app"
        return try {
            requireUserId()
            require(cleanUpiId.length in 3..80) { "UPI ID must be 3 to 80 characters." }
            require(cleanUpiName.length in 2..60) { "Receiver Name must be 2 to 60 characters." }
            require(PHONE_REGEX.matches(cleanPhone)) { "Admin phone must be 10 digits." }
            require(referralBonus in 0L..1000L) { "Referral bonus must be ₹0 to ₹1,000." }
            require(
                cleanDownloadUrl.length <= 300 &&
                    (cleanDownloadUrl.startsWith("https://") || cleanDownloadUrl.startsWith("http://"))
            ) {
                "App Download Link must start with https:// or http:// (max 300 chars)."
            }
            require(withdrawalFeePercent in 0L..20L) { "Platform withdrawal fee must be 0% to 20%." }
            require(minWithdrawal in 1L..5000L) { "Minimum withdrawal must be ₹1 to ₹5,000." }
            require(cleanSponsorTitle.length <= 100) { "Sponsor headline max 100 characters." }
            require(cleanSponsorSubtitle.length <= 180) { "Sponsor subtitle max 180 characters." }
            require(
                cleanSponsorUrl.isEmpty() ||
                    (cleanSponsorUrl.length <= 300 &&
                        (cleanSponsorUrl.startsWith("https://") || cleanSponsorUrl.startsWith("http://")))
            ) {
                "Sponsor link must start with https:// or http:// (max 300 chars)."
            }
            require(depositBonusPercent in 0L..100L) { "Add Money offer bonus must be between 0% and 100%." }
            require(depositOfferMinAmount in 0L..100_000L) { "Minimum deposit for offer must be ₹0 to ₹1,00,000." }
            require(cleanOfferLabel.length <= 80) { "Offer banner text max 80 characters." }
            require(
                cleanUnityGameId.isEmpty() ||
                    Regex("^[A-Za-z0-9_-]{4,32}$").matches(cleanUnityGameId)
            ) {
                "Unity Game ID must be 4–32 letters or digits (from Unity Ads Dashboard)."
            }
            require(!adsEnabled || cleanUnityGameId.isNotEmpty()) {
                "Enter your Unity Game ID before enabling Unity Ads."
            }
            require(cleanBannerId.length <= 60 && cleanInterstitialId.length <= 60 && cleanRewardedId.length <= 60) {
                "Placement IDs must be at most 60 characters."
            }
            require(adRewardAmount in 0L..10L) { "Ad reward per view must be between ₹0 and ₹10." }
            require(dailyAdLimit in 0L..20L) { "Daily ad limit must be between 0 and 20." }
            require(dailyStreakBaseReward in 1L..5L) { "Daily streak Day 1 reward must be ₹1 to ₹5." }
            require(dailyStreakDay7Reward in 1L..50L) { "Daily streak Day 7 mega bonus must be ₹1 to ₹50." }
            require(dailyFreeSpins in 0L..5L) { "Daily free spins must be between 0 and 5." }
            require(dailyAdSpins in 0L..10L) { "Daily ad spins must be between 0 and 10." }
            require(spinMaxReward in 1L..50L) { "Spin wheel max reward must be ₹1 to ₹50." }
            require(
                cleanOfferwallUrl.isEmpty() ||
                    (cleanOfferwallUrl.length <= 350 &&
                        (cleanOfferwallUrl.startsWith("https://") || cleanOfferwallUrl.startsWith("http://")))
            ) {
                "Offerwall URL must start with https:// or http:// (max 350 chars)."
            }
            require(vipPassPrice in 19L..999L) { "PRO VIP Pass price must be between ₹19 and ₹999." }
            require(vipPassDays in 7L..90L) { "PRO VIP Pass validity must be between 7 and 90 days." }
            require(referPassPrice in 19L..499L) { "2X Refer Pass price must be between ₹19 and ₹499." }
            require(referPassDays in 7L..90L) { "2X Refer Pass validity must be between 7 and 90 days." }

            db.collection("settings").document("app").set(
                mapOf(
                    "upiId" to cleanUpiId,
                    "upiName" to cleanUpiName,
                    "adminPhone" to cleanPhone,
                    "referralBonus" to referralBonus,
                    "appDownloadUrl" to cleanDownloadUrl,
                    "withdrawalFeePercent" to withdrawalFeePercent,
                    "minWithdrawal" to minWithdrawal,
                    "sponsorTitle" to cleanSponsorTitle,
                    "sponsorSubtitle" to cleanSponsorSubtitle,
                    "sponsorUrl" to cleanSponsorUrl,
                    "depositBonusPercent" to depositBonusPercent,
                    "depositOfferMinAmount" to depositOfferMinAmount,
                    "depositOfferLabel" to cleanOfferLabel,
                    "adsEnabled" to adsEnabled,
                    "adsTestMode" to adsTestMode,
                    "unityGameId" to cleanUnityGameId,
                    "unityBannerPlacementId" to cleanBannerId,
                    "unityInterstitialPlacementId" to cleanInterstitialId,
                    "unityRewardedPlacementId" to cleanRewardedId,
                    "adRewardAmount" to adRewardAmount,
                    "dailyAdLimit" to dailyAdLimit,
                    "dailyStreakEnabled" to dailyStreakEnabled,
                    "dailyStreakBaseReward" to dailyStreakBaseReward,
                    "dailyStreakDay7Reward" to dailyStreakDay7Reward,
                    "spinEnabled" to spinEnabled,
                    "dailyFreeSpins" to dailyFreeSpins,
                    "dailyAdSpins" to dailyAdSpins,
                    "spinMaxReward" to spinMaxReward,
                    "tasksEnabled" to tasksEnabled,
                    "offerwallUrl" to cleanOfferwallUrl,
                    "vipPassEnabled" to vipPassEnabled,
                    "vipPassPrice" to vipPassPrice,
                    "vipPassDays" to vipPassDays,
                    "referPassEnabled" to referPassEnabled,
                    "referPassPrice" to referPassPrice,
                    "referPassDays" to referPassDays,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createAppTask(
        title: String,
        description: String,
        actionUrl: String,
        rewardBonus: Long,
        proofHint: String = "",
        badge: String = "HOT"
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val cleanUrl = actionUrl.trim()
        val cleanHint = proofHint.trim().take(80)
        val cleanBadge = badge.trim().uppercase().take(30)
        var path = "appTasks"
        return try {
            val uid = requireUserId()
            require(cleanTitle.length in 2..80) { "App offer title must be 2 to 80 characters." }
            require(cleanDesc.length in 4..240) { "Offer instructions must be 4 to 240 characters." }
            require(
                cleanUrl.length in 8..300 &&
                    (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))
            ) {
                "Partner tracking link must start with https:// or http:// (max 300 chars)."
            }
            require(rewardBonus in 1L..500L) { "Player bonus reward must be ₹1 to ₹500." }

            val docRef = db.collection("appTasks").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "actionUrl" to cleanUrl,
                    "rewardBonus" to rewardBonus,
                    "proofHint" to cleanHint,
                    "badge" to cleanBadge,
                    "active" to true,
                    "approvedCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAppTaskActive(taskId: String, active: Boolean): Result<Unit> {
        val path = "appTasks/$taskId"
        return try {
            requireUserId()
            require(taskId.isNotBlank()) { "Task ID missing." }
            db.collection("appTasks").document(taskId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAppTask(taskId: String): Result<Unit> {
        val path = "appTasks/$taskId"
        return try {
            requireUserId()
            require(taskId.isNotBlank()) { "Task ID missing." }
            db.collection("appTasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskClaimAtomic(
        task: AppTask,
        profile: UserProfile,
        proofText: String
    ): Result<Unit> {
        val cleanProof = proofText.trim()
        val claimId = "${task.id}_${profile.userId}"
        val path = "taskClaims/$claimId"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing task claim." }
            require(task.id.isNotBlank() && task.active) { "This offer is no longer active." }
            require(cleanProof.length in 3..120) {
                "Enter registration proof (3–120 characters, e.g. registered mobile or username)."
            }

            val claimRef = db.collection("taskClaims").document(claimId)
            val taskRef = db.collection("appTasks").document(task.id)
            db.runTransaction { tx ->
                val taskSnap = tx.get(taskRef)
                if (!taskSnap.exists() || !(taskSnap.getBoolean("active") ?: false)) {
                    throw IllegalStateException("This partner app offer is paused or removed.")
                }
                val liveTitle = (taskSnap.getString("title") ?: task.title).take(80)
                val liveReward = (taskSnap.getLong("rewardBonus") ?: task.rewardBonus).coerceIn(1L, 500L)
                val existingSnap = tx.get(claimRef)

                if (!existingSnap.exists()) {
                    tx.set(
                        claimRef,
                        mapOf(
                            "taskId" to task.id,
                            "userId" to uid,
                            "ign" to profile.ign,
                            "phone" to profile.phone,
                            "taskTitle" to liveTitle,
                            "rewardBonus" to liveReward,
                            "proofText" to cleanProof,
                            "status" to "Pending",
                            "adminNote" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val prevStatus = existingSnap.getString("status") ?: ""
                    when (prevStatus) {
                        "Approved" -> throw IllegalStateException("You already earned ₹$liveReward for this app!")
                        "Pending" -> throw IllegalStateException("Your proof is already pending Admin verification.")
                        "Rejected" -> {
                            tx.update(
                                claimRef,
                                mapOf(
                                    "ign" to profile.ign,
                                    "phone" to profile.phone,
                                    "proofText" to cleanProof,
                                    "status" to "Pending",
                                    "adminNote" to "",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        else -> throw IllegalStateException("Unsupported claim status.")
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun approveTaskClaimAtomic(claim: TaskClaim, note: String = ""): Result<Long> {
        val cleanNote = note.trim().take(100)
        val path = "taskClaims/${claim.id}"
        return try {
            requireUserId()
            require(claim.id.isNotBlank() && claim.userId.isNotBlank()) { "Invalid task claim record." }

            val claimRef = db.collection("taskClaims").document(claim.id)
            val userRef = db.collection("users").document(claim.userId)
            val taskRef = db.collection("appTasks").document(claim.taskId)

            val credited = db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                val userSnap = tx.get(userRef)
                val taskSnap = if (claim.taskId.isNotBlank()) tx.get(taskRef) else null

                if (!claimSnap.exists()) throw IllegalStateException("Task claim not found.")
                if (!userSnap.exists()) throw IllegalStateException("Player account not found.")
                if (claimSnap.getString("status") != "Pending") {
                    throw IllegalStateException("Task claim already processed.")
                }

                val rewardBonus = (claimSnap.getLong("rewardBonus") ?: claim.rewardBonus).coerceIn(1L, 500L)
                val currentWallet = userSnap.getLong("wallet") ?: 0L
                val updatedWallet = (currentWallet + rewardBonus).coerceAtMost(10_000_000L)

                tx.update(
                    claimRef,
                    mapOf(
                        "status" to "Approved",
                        "adminNote" to cleanNote.ifBlank { "Verified & ₹$rewardBonus Bonus Credited" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "wallet" to updatedWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (taskSnap != null && taskSnap.exists()) {
                    val prevApproved = (taskSnap.getLong("approvedCount") ?: 0L).coerceAtLeast(0L)
                    tx.update(
                        taskRef,
                        mapOf(
                            "approvedCount" to (prevApproved + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                rewardBonus
            }.await()
            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectTaskClaim(claimId: String, note: String = ""): Result<Unit> {
        val cleanNote = note.trim().take(100)
        val path = "taskClaims/$claimId"
        return try {
            requireUserId()
            require(claimId.isNotBlank()) { "Task claim ID missing." }
            db.collection("taskClaims").document(claimId).update(
                mapOf(
                    "status" to "Rejected",
                    "adminNote" to cleanNote.ifBlank { "Registration not verified. Re-check & retry." },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordOwnerProfitWithdrawal(
        amount: Long,
        upiId: String,
        note: String
    ): Result<Unit> {
        val cleanUpi = upiId.trim()
        val cleanNote = note.trim()
        var path = "ownerPayouts"
        return try {
            val uid = requireUserId()
            require(amount in 1L..10_000_000L) { "Profit withdrawal amount must be ₹1 to ₹1,00,00,000." }
            require(OWNER_UPI_REGEX.matches(cleanUpi) && cleanUpi.length in 3..80) {
                "Enter a valid UPI ID (e.g. owner@okaxis)."
            }
            require(cleanNote.length <= 100) { "Note must be at most 100 characters." }

            val docRef = db.collection("ownerPayouts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "adminUid" to uid,
                    "amount" to amount,
                    "upiId" to cleanUpi,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDeviceInstallHeartbeat(
        installId: String,
        deviceModel: String,
        appVersion: String
    ): Result<Unit> {
        val cleanInstallId = installId.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
        val cleanModel = deviceModel.trim().ifBlank { "Android Device" }.take(80)
        val cleanVersion = appVersion.trim().ifBlank { "1.0" }.take(30)
        if (cleanInstallId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Install ID is invalid."))
        }
        val path = "appInstalls/$cleanInstallId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("appInstalls").document(cleanInstallId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "installId" to cleanInstallId,
                        "userId" to uid,
                        "deviceModel" to cleanModel,
                        "appVersion" to cleanVersion,
                        "firstSeenAt" to FieldValue.serverTimestamp(),
                        "lastActiveAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (snap.getString("userId") == uid) {
                docRef.update(
                    mapOf(
                        "userId" to uid,
                        "deviceModel" to cleanModel,
                        "appVersion" to cleanVersion,
                        "lastActiveAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val serverTsMs = runCatching {
                docRef.get(Source.SERVER).await().getTimestamp("lastActiveAt")?.toDate()?.time
            }.getOrNull()
            if (serverTsMs != null && serverTsMs > 0L) {
                ServerClock.updateFromServerMillis(serverTsMs)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createStoreItem(
        title: String,
        category: String,
        gameOrPlatform: String,
        price: Long,
        badge: String = "",
        deliveryNote: String = "Delivered in 10–30 min"
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanCategory = category.trim().uppercase()
        val cleanGame = gameOrPlatform.trim()
        val cleanBadge = badge.trim().uppercase().take(20)
        val cleanNote = deliveryNote.trim().take(100)
        var path = "storeItems"
        return try {
            val uid = requireUserId()
            require(cleanTitle.length in 2..60) { "Pack title must be 2 to 60 characters." }
            require(cleanCategory in VALID_STORE_CATEGORIES) { "Invalid store category." }
            require(cleanGame.length in 2..40) { "Game/Platform must be 2 to 40 characters." }
            require(price in 10L..20000L) { "Price must be ₹10 to ₹20,000." }

            val docRef = db.collection("storeItems").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "category" to cleanCategory,
                    "gameOrPlatform" to cleanGame,
                    "price" to price,
                    "badge" to cleanBadge,
                    "deliveryNote" to cleanNote,
                    "active" to true,
                    "soldCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterStoreItems(): Result<Int> {
        val path = "storeItems"
        return try {
            val uid = requireUserId()
            var added = 0
            for (pack in DEFAULT_STARTER_STORE_ITEMS) {
                val docRef = db.collection("storeItems").document(pack.id)
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    docRef.set(
                        mapOf(
                            "title" to pack.title,
                            "category" to pack.category,
                            "gameOrPlatform" to pack.gameOrPlatform,
                            "price" to pack.price,
                            "badge" to pack.badge,
                            "deliveryNote" to pack.deliveryNote,
                            "active" to true,
                            "soldCount" to 0L,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    added++
                }
            }
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStoreItemActive(itemId: String, active: Boolean): Result<Unit> {
        val path = "storeItems/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "Store item ID missing." }
            db.collection("storeItems").document(itemId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStoreItem(itemId: String): Result<Unit> {
        val path = "storeItems/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "Store item ID missing." }
            db.collection("storeItems").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitStoreOrderAtomic(
        item: StoreItem,
        profile: UserProfile,
        targetInfo: String,
        utr: String
    ): Result<String> {
        val cleanTarget = targetInfo.trim()
        val cleanUtr = utr.trim().filter { it.isLetterOrDigit() }.uppercase()
        var path = "storeOrders"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing order." }
            require(item.id.isNotBlank() && item.active) { "This pack is currently unavailable." }
            require(cleanTarget.length in 3..80) {
                if (item.category == "REDEEM_CODE") {
                    "Enter your WhatsApp number or Email (3–80 chars)."
                } else {
                    "Enter your valid Game UID (3–80 chars)."
                }
            }
            require(cleanUtr.length in 10..24 && UTR_REGEX.matches(cleanUtr)) {
                "Enter a valid 10–24 character UPI UTR / Ref ID."
            }

            val orderRef = db.collection("storeOrders").document()
            val itemRef = db.collection("storeItems").document(item.id)
            path = orderRef.path

            db.runTransaction { tx ->
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists() || !(itemSnap.getBoolean("active") ?: false)) {
                    throw IllegalStateException("This pack was paused or removed by Admin.")
                }
                val liveTitle = (itemSnap.getString("title") ?: item.title).take(60)
                val liveCategory = (itemSnap.getString("category") ?: item.category).uppercase()
                val livePrice = (itemSnap.getLong("price") ?: item.price).coerceIn(10L, 20000L)

                tx.set(
                    orderRef,
                    mapOf(
                        "itemId" to item.id,
                        "userId" to uid,
                        "ign" to profile.ign.ifBlank { "Player" }.take(30),
                        "phone" to profile.phone.filter { it.isDigit() }.take(10),
                        "itemTitle" to liveTitle,
                        "category" to liveCategory,
                        "price" to livePrice,
                        "targetInfo" to cleanTarget,
                        "utr" to cleanUtr,
                        "status" to "Pending",
                        "deliveryCode" to "",
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fulfillStoreOrderAtomic(
        order: StoreOrder,
        deliveryCode: String,
        adminNote: String = ""
    ): Result<Unit> {
        val cleanCode = deliveryCode.trim().take(120)
        val cleanNote = adminNote.trim().take(120)
        val path = "storeOrders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "Order ID missing." }
            require(cleanCode.isNotBlank()) { "Enter redeem code or confirmation (e.g. Sent to UID)." }
            val orderRef = db.collection("storeOrders").document(order.id)
            val itemRef = db.collection("storeItems").document(order.itemId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) throw IllegalStateException("Order not found.")
                if (orderSnap.getString("status") != "Pending") {
                    throw IllegalStateException("This order is already processed.")
                }
                val itemSnap = tx.get(itemRef)
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "Delivered",
                        "deliveryCode" to cleanCode,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (itemSnap.exists()) {
                    val prevSold = (itemSnap.getLong("soldCount") ?: 0L).coerceAtLeast(0L)
                    tx.update(
                        itemRef,
                        mapOf(
                            "soldCount" to (prevSold + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectStoreOrder(orderId: String, reason: String = "UPI payment not verified"): Result<Unit> {
        val path = "storeOrders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID missing." }
            db.collection("storeOrders").document(orderId).update(
                mapOf(
                    "status" to "Rejected",
                    "adminNote" to reason.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeActiveProGuides(currentUserId: String?): Flow<List<ProGuide>> {
        if (currentUserId.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("proGuides")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGuide::class.java)?.copy(id = doc.id)
                }.sortedWith(compareBy<ProGuide> { it.price }.thenBy { it.title })
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "proGuides")
                throw err
            }
    }

    fun observeAllProGuides(currentUserId: String?): Flow<List<ProGuide>> {
        if (currentUserId.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("proGuides")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGuide::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "proGuides")
                throw err
            }
    }

    fun observeMyProGuideOrders(currentUserId: String?): Flow<List<ProGuideOrder>> {
        if (currentUserId.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("proGuideOrders")
            .whereEqualTo("userId", currentUserId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGuideOrder::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "proGuideOrders")
                throw err
            }
    }

    fun observeAllProGuideOrders(currentUserId: String?): Flow<List<ProGuideOrder>> {
        if (currentUserId.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("proGuideOrders")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGuideOrder::class.java)?.copy(id = doc.id)
                }.sortedWith(
                    compareBy<ProGuideOrder> { if (it.status == "Pending") 0 else 1 }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "proGuideOrders")
                throw err
            }
    }

    fun observeMyProGuideEntitlements(currentUserId: String?): Flow<List<ProGuideEntitlement>> {
        if (currentUserId.isNullOrBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("proGuideEntitlements")
            .whereEqualTo("userId", currentUserId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(ProGuideEntitlement::class.java)?.copy(id = doc.id)
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "proGuideEntitlements")
                throw err
            }
    }

    suspend fun fetchProGuideSecret(guideId: String): Result<ProGuideSecret> {
        val path = "proGuideSecrets/$guideId"
        return try {
            requireUserId()
            require(guideId.isNotBlank()) { "Guide ID missing." }
            val snap = db.collection("proGuideSecrets").document(guideId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Guide details not found yet."))
            }
            val secret = snap.toObject(ProGuideSecret::class.java)?.copy(guideId = snap.id)
                ?: return Result.failure(IllegalStateException("Could not read guide details."))
            Result.success(secret)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterProGuides(): Result<Int> {
        val path = "proGuides"
        return try {
            val uid = requireUserId()
            val existing = db.collection("proGuides").get().await().documents.map { it.id }.toSet()
            val missing = DEFAULT_STARTER_PRO_GUIDES.filter { it.id !in existing }
            if (missing.isEmpty()) return Result.success(0)
            val batch = db.batch()
            missing.forEach { pack ->
                val guideRef = db.collection("proGuides").document(pack.id)
                val secretRef = db.collection("proGuideSecrets").document(pack.id)
                batch.set(
                    guideRef,
                    mapOf(
                        "title" to pack.title.take(60),
                        "deviceCategory" to pack.deviceCategory,
                        "price" to pack.price.coerceIn(5L, 999L),
                        "badge" to pack.badge.take(20),
                        "shortPreview" to pack.shortPreview.take(140),
                        "active" to true,
                        "soldCount" to 0L,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    secretRef,
                    mapOf(
                        "guideId" to pack.id,
                        "generalSens" to pack.generalSens.coerceIn(0L, 200L),
                        "redDot" to pack.redDot.coerceIn(0L, 200L),
                        "scope2x" to pack.scope2x.coerceIn(0L, 200L),
                        "scope4x" to pack.scope4x.coerceIn(0L, 200L),
                        "sniperScope" to pack.sniperScope.coerceIn(0L, 200L),
                        "freeLook" to pack.freeLook.coerceIn(0L, 200L),
                        "dpiText" to pack.dpiText.take(120),
                        "fireButtonSize" to pack.fireButtonSize.take(120),
                        "hudType" to pack.hudType.take(120),
                        "tips" to pack.tips.take(1200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(missing.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createProGuideWithSecret(
        title: String,
        deviceCategory: String,
        price: Long,
        badge: String,
        shortPreview: String,
        generalSens: Long,
        redDot: Long,
        scope2x: Long,
        scope4x: Long,
        sniperScope: Long,
        freeLook: Long,
        dpiText: String,
        fireButtonSize: String,
        hudType: String,
        tips: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(60)
        val cleanCat = deviceCategory.trim().uppercase()
        val path = "proGuides"
        return try {
            val uid = requireUserId()
            require(cleanTitle.length >= 2) { "Enter a guide title (min 2 chars)." }
            require(cleanCat in VALID_PRO_GUIDE_CATEGORIES) { "Invalid guide category." }
            require(price in 5L..999L) { "Price must be between ₹5 and ₹999." }
            require(dpiText.trim().isNotEmpty() && fireButtonSize.trim().isNotEmpty() && hudType.trim().isNotEmpty()) {
                "Enter DPI, Fire Button size, and HUD type."
            }
            require(tips.trim().length >= 2) { "Enter at least one headshot tip." }

            val guideRef = db.collection("proGuides").document()
            val secretRef = db.collection("proGuideSecrets").document(guideRef.id)
            val batch = db.batch()
            batch.set(
                guideRef,
                mapOf(
                    "title" to cleanTitle,
                    "deviceCategory" to cleanCat,
                    "price" to price,
                    "badge" to badge.trim().uppercase().take(20),
                    "shortPreview" to shortPreview.trim().take(140),
                    "active" to true,
                    "soldCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                secretRef,
                mapOf(
                    "guideId" to guideRef.id,
                    "generalSens" to generalSens.coerceIn(0L, 200L),
                    "redDot" to redDot.coerceIn(0L, 200L),
                    "scope2x" to scope2x.coerceIn(0L, 200L),
                    "scope4x" to scope4x.coerceIn(0L, 200L),
                    "sniperScope" to sniperScope.coerceIn(0L, 200L),
                    "freeLook" to freeLook.coerceIn(0L, 200L),
                    "dpiText" to dpiText.trim().take(120),
                    "fireButtonSize" to fireButtonSize.trim().take(120),
                    "hudType" to hudType.trim().take(120),
                    "tips" to tips.trim().take(1200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleProGuideActive(guideId: String, active: Boolean): Result<Unit> {
        val path = "proGuides/$guideId"
        return try {
            requireUserId()
            require(guideId.isNotBlank()) { "Guide ID missing." }
            db.collection("proGuides").document(guideId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProGuide(guideId: String): Result<Unit> {
        val path = "proGuides/$guideId"
        return try {
            requireUserId()
            require(guideId.isNotBlank()) { "Guide ID missing." }
            val batch = db.batch()
            batch.delete(db.collection("proGuides").document(guideId))
            batch.delete(db.collection("proGuideSecrets").document(guideId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitProGuideOrderAtomic(
        guide: ProGuide,
        profile: UserProfile,
        utr: String
    ): Result<String> {
        val cleanUtr = utr.trim().filter { it.isLetterOrDigit() }.uppercase()
        var path = "proGuideOrders"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user changed; refusing order." }
            require(guide.id.isNotBlank() && guide.active) { "This guide pack is currently unavailable." }
            require(cleanUtr.length in 10..24 && UTR_REGEX.matches(cleanUtr)) {
                "Invalid payment reference ID."
            }
            val orderRef = db.collection("proGuideOrders").document()
            val guideRef = db.collection("proGuides").document(guide.id)
            path = orderRef.path
            db.runTransaction { tx ->
                val guideSnap = tx.get(guideRef)
                if (!guideSnap.exists() || !(guideSnap.getBoolean("active") ?: false)) {
                    throw IllegalStateException("This guide pack was paused or removed by Admin.")
                }
                val liveTitle = (guideSnap.getString("title") ?: guide.title).take(60)
                val liveCat = (guideSnap.getString("deviceCategory") ?: guide.deviceCategory).uppercase()
                val livePrice = (guideSnap.getLong("price") ?: guide.price).coerceIn(5L, 999L)
                tx.set(
                    orderRef,
                    mapOf(
                        "guideId" to guide.id,
                        "userId" to uid,
                        "ign" to profile.ign.ifBlank { "Player" }.take(30),
                        "phone" to profile.phone.filter { it.isDigit() }.take(10),
                        "guideTitle" to liveTitle,
                        "deviceCategory" to liveCat,
                        "price" to livePrice,
                        "utr" to cleanUtr,
                        "status" to "Pending",
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveProGuideOrderAtomic(
        order: ProGuideOrder,
        adminNote: String = "Unlocked! Check Pro Sensitivity & HUD."
    ): Result<Unit> {
        val path = "proGuideOrders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank() && order.userId.isNotBlank() && order.guideId.isNotBlank()) {
                "Order data incomplete."
            }
            val orderRef = db.collection("proGuideOrders").document(order.id)
            val guideRef = db.collection("proGuides").document(order.guideId)
            val entId = "${order.userId}_${order.guideId}"
            val entRef = db.collection("proGuideEntitlements").document(entId)
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) throw IllegalStateException("Order not found.")
                if (orderSnap.getString("status") != "Pending") {
                    throw IllegalStateException("This order is already processed.")
                }
                val guideSnap = tx.get(guideRef)
                val entSnap = tx.get(entRef)
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "Approved",
                        "adminNote" to adminNote.trim().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!entSnap.exists()) {
                    tx.set(
                        entRef,
                        mapOf(
                            "userId" to order.userId,
                            "guideId" to order.guideId,
                            "orderId" to order.id,
                            "pricePaid" to order.price.coerceIn(5L, 999L),
                            "unlockedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (guideSnap.exists()) {
                    val prevSold = (guideSnap.getLong("soldCount") ?: 0L).coerceAtLeast(0L)
                    tx.update(
                        guideRef,
                        mapOf(
                            "soldCount" to (prevSold + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectProGuideOrder(orderId: String, reason: String = "UPI payment not verified"): Result<Unit> {
        val path = "proGuideOrders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID missing." }
            db.collection("proGuideOrders").document(orderId).update(
                mapOf(
                    "status" to "Rejected",
                    "adminNote" to reason.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val PHONE_REGEX = Regex("^[0-9]{10}$")
        private val REFERRAL_CODE_REGEX = Regex("^[A-Z0-9]{6,16}$")
        private val UTR_REGEX = Regex("^[A-Za-z0-9]{10,24}$")
        private val OWNER_UPI_REGEX = Regex("^[^\\s@]+@[^\\s@]+$")
        private val VALID_MATCH_MODES = setOf("Custom", "Clash Squad", "Lone Wolf")
        private val VALID_TEAM_FORMATS = setOf("1vs1", "2vs2", "3vs3", "4vs4", "Full Map")
        private val VALID_STORE_CATEGORIES = setOf("DIAMOND", "REDEEM_CODE", "UC", "MEMBERSHIP")
        private val VALID_PRO_GUIDE_CATEGORIES = setOf("LOW_END", "MID_HIGH", "HUD_PRO", "ONE_TAP")
        const val BOOTSTRAPPED_ADMIN_EMAIL = "chauhanjignesh8320@gmail.com"
    }
}
