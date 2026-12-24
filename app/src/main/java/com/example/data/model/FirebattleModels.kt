package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppMode {
    PLAYER,
    ADMIN
}

enum class PlayerTab {
    TOURNAMENTS,
    WALLET,
    REFER,
    REQUESTS,
    PROFILE
}

enum class AdminTab {
    MATCHES,
    DEPOSITS,
    WITHDRAWALS,
    PLAYERS,
    SETTINGS
}

enum class GameTitle(val label: String) {
    FREE_FIRE_MAX("Free Fire MAX"),
    BGMI("BGMI");

    companion object {
        fun fromRaw(raw: String?): GameTitle =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: FREE_FIRE_MAX
    }
}

enum class MatchStatus(val wireValue: String) {
    LIVE("LIVE"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromRaw(raw: String?): MatchStatus =
            entries.firstOrNull { it.wireValue == raw || it.name == raw } ?: LIVE
    }
}

enum class MatchMode(val label: String) {
    CUSTOM("Custom"),
    CLASH_SQUAD("Clash Squad"),
    LONE_WOLF("Lone Wolf");

    companion object {
        fun fromRaw(raw: String?): MatchMode =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: CUSTOM
    }
}

enum class TeamFormat(val label: String, val defaultSlots: Long) {
    ONE_VS_ONE("1vs1", 2L),
    TWO_VS_TWO("2vs2", 4L),
    THREE_VS_THREE("3vs3", 6L),
    FOUR_VS_FOUR("4vs4", 8L),
    FULL_MAP("Full Map", 48L);

    companion object {
        fun fromRaw(raw: String?): TeamFormat {
            val norm = raw?.trim()?.lowercase()?.replace(" ", "")?.replace("_", "") ?: ""
            return when (norm) {
                "1vs1", "1v1", "onevsone" -> ONE_VS_ONE
                "2vs2", "2v2", "twovstwo" -> TWO_VS_TWO
                "3vs3", "3v3", "threevsthree" -> THREE_VS_THREE
                "4vs4", "4v4", "fourvsfour" -> FOUR_VS_FOUR
                "fullmap", "full" -> FULL_MAP
                else -> entries.firstOrNull { it.label == raw || it.name == raw } ?: FULL_MAP
            }
        }
    }
}

const val LEGACY_APK_DOWNLOAD_URL =
    "https://github.com/chauhanjignesh8320-cmd/firebattle-esports/releases/latest/download/Firebattle.apk"

const val LEGACY_GITHUB_PAGES_URL =
    "https://chauhanjignesh8320-cmd.github.io/firebattle-esports/"

const val LEGACY_VERCEL_URL =
    "https://firebattle-esports-k62s.vercel.app/"

const val DEFAULT_APP_DOWNLOAD_URL =
    "https://firebattle-esports-k62s.vercel.app/"

const val CUSTOM_DOMAIN_URL =
    "https://firebetal.com/"

fun sanitizeReferralCode(raw: String): String =
    raw.trim().uppercase().filter { it.isLetterOrDigit() }.take(16)

fun extractReferralCodeFromInput(raw: String): String {
    val trimmed = raw.trim()
    val paramMatch = Regex("""(?:[?&#]|^)(?:ref|code|referral|referralCode)=([A-Za-z0-9]{4,16})""", RegexOption.IGNORE_CASE)
        .find(trimmed)
    if (paramMatch != null) {
        return sanitizeReferralCode(paramMatch.groupValues[1])
    }
    val pathMatch = Regex("""/refer/([A-Za-z0-9]{4,16})""", RegexOption.IGNORE_CASE)
        .find(trimmed)
    if (pathMatch != null) {
        return sanitizeReferralCode(pathMatch.groupValues[1])
    }
    return sanitizeReferralCode(trimmed)
}

fun buildReferralInviteLink(downloadUrl: String, referralCode: String): String {
    val trimmed = downloadUrl.trim().ifBlank { DEFAULT_APP_DOWNLOAD_URL }
    val pathOnly = trimmed.substringBefore('?').substringBefore('#').lowercase()
    val isDirectBinaryOrAlias = pathOnly.endsWith(".apk") ||
        pathOnly.endsWith("/download") ||
        pathOnly.endsWith("/apk")
    val baseUrl = if (isDirectBinaryOrAlias) DEFAULT_APP_DOWNLOAD_URL else trimmed
    val cleanCode = sanitizeReferralCode(referralCode)
    if (cleanCode.isBlank()) return baseUrl
    val separator = if ('?' in baseUrl) "&" else "?"
    return "$baseUrl${separator}ref=$cleanCode"
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val upiId: String = "firebattle@upi",
    val upiName: String = "Firebattle Esports",
    val adminPhone: String = "9876543210",
    val referralBonus: Long = 10L,
    val appDownloadUrl: String = DEFAULT_APP_DOWNLOAD_URL,
    val withdrawalFeePercent: Long = 5L,
    val minWithdrawal: Long = 50L,
    val sponsorTitle: String = "",
    val sponsorSubtitle: String = "",
    val sponsorUrl: String = "",
    val depositBonusPercent: Long = 0L,
    val depositOfferMinAmount: Long = 0L,
    val depositOfferLabel: String = "",
    val adsEnabled: Boolean = false,
    val adsTestMode: Boolean = false,
    val unityGameId: String = "",
    val unityBannerPlacementId: String = "Banner_Android",
    val unityInterstitialPlacementId: String = "Interstitial_Android",
    val unityRewardedPlacementId: String = "Rewarded_Android",
    val adRewardAmount: Long = 1L,
    val dailyAdLimit: Long = 5L,
    val dailyStreakEnabled: Boolean = true,
    val dailyStreakBaseReward: Long = 1L,
    val dailyStreakDay7Reward: Long = 10L,
    val spinEnabled: Boolean = true,
    val dailyFreeSpins: Long = 1L,
    val dailyAdSpins: Long = 2L,
    val spinMaxReward: Long = 10L,
    val tasksEnabled: Boolean = true,
    val offerwallUrl: String = "",
    val vipPassEnabled: Boolean = true,
    val vipPassPrice: Long = 49L,
    val vipPassDays: Long = 30L,
    val referPassEnabled: Boolean = true,
    val referPassPrice: Long = 29L,
    val referPassDays: Long = 30L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasVipPassEnabled: Boolean
        get() = vipPassEnabled && vipPassPrice in 19L..999L && vipPassDays in 7L..90L
    val hasReferPassEnabled: Boolean
        get() = referPassEnabled && referPassPrice in 19L..499L && referPassDays in 7L..90L
    val hasActiveDepositOffer: Boolean
        get() = depositBonusPercent in 1L..100L

    val hasWatchAndEarnEnabled: Boolean
        get() = adsEnabled && unityGameId.isNotBlank() && adRewardAmount > 0L && dailyAdLimit > 0L

    val hasDailyStreakEnabled: Boolean
        get() = dailyStreakEnabled && dailyStreakBaseReward in 1L..5L && dailyStreakDay7Reward in 1L..50L

    val hasSpinEnabled: Boolean
        get() = spinEnabled && spinMaxReward in 1L..50L &&
            (dailyFreeSpins > 0L || (adsEnabled && unityGameId.isNotBlank() && dailyAdSpins > 0L))

    fun streakRewardForDay(day: Long): Long {
        val d = day.coerceIn(1L, 7L)
        return if (d == 7L) {
            dailyStreakDay7Reward.coerceIn(1L, 50L)
        } else {
            d * dailyStreakBaseReward.coerceIn(1L, 5L)
        }
    }

    fun spinWheelPrizes(): List<Long> {
        val maxR = spinMaxReward.coerceIn(1L, 50L)
        return listOf(
            1L,
            minOf(2L, maxR),
            1L,
            minOf(3L, maxR),
            minOf(5L, maxR),
            minOf(2L, maxR),
            maxOf(1L, (maxR * 7L) / 10L),
            maxR
        )
    }

    val hasOfferwallConfigured: Boolean
        get() {
            val trimmed = offerwallUrl.trim()
            return trimmed.startsWith("https://") || trimmed.startsWith("http://")
        }

    fun resolvedOfferwallUrl(userId: String): String {
        val raw = offerwallUrl.trim()
        if (raw.isEmpty()) return ""
        val encoded = android.net.Uri.encode(userId.trim())
        return raw
            .replace("{USER_ID}", encoded)
            .replace("{UID}", encoded)
            .replace("[USER_ID]", encoded)
    }

    fun calculateDepositBonus(amount: Long): Long {
        if (amount <= 0L || depositBonusPercent <= 0L) return 0L
        if (amount < depositOfferMinAmount) return 0L
        return ((amount * depositBonusPercent.coerceIn(0L, 100L)) / 100L).coerceIn(0L, amount)
    }
}

object ServerClock {
    @Volatile
    private var offsetMs: Long = 0L

    @Volatile
    private var synced: Boolean = false

    fun isSynced(): Boolean = synced

    fun updateFromServerMillis(serverMillis: Long) {
        if (serverMillis > 0L) {
            offsetMs = serverMillis - System.currentTimeMillis()
            synced = true
        }
    }

    fun nowMillis(): Long = System.currentTimeMillis() + offsetMs
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val ign: String = "",
    val gameUid: String = "",
    val phone: String = "",
    val wallet: Long = 0L,
    val winningBalance: Long = 0L,
    val referralCode: String = "",
    val referredByUid: String = "",
    val referredByCode: String = "",
    val referralCount: Long = 0L,
    val referralEarnings: Long = 0L,
    val vipExpiresAt: Timestamp? = null,
    val vipPassCount: Long = 0L,
    val vipTotalSpent: Long = 0L,
    val lastVipPassId: String = "",
    val lastPassClaimId: String = "",
    val referPassExpiresAt: Timestamp? = null,
    val referPassCount: Long = 0L,
    val referPassTotalSpent: Long = 0L,
    val lastReferPassId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isVipActive(nowMillis: Long = ServerClock.nowMillis()): Boolean {
        val expMs = vipExpiresAt?.toDate()?.time ?: return false
        return expMs > nowMillis
    }

    fun vipDaysRemaining(nowMillis: Long = ServerClock.nowMillis()): Long {
        val expMs = vipExpiresAt?.toDate()?.time ?: return 0L
        if (expMs <= nowMillis) return 0L
        return ((expMs - nowMillis) + 86_399_999L) / 86_400_000L
    }

    fun hasReferPassActive(nowMillis: Long = ServerClock.nowMillis()): Boolean {
        val expMs = referPassExpiresAt?.toDate()?.time ?: return false
        return expMs > nowMillis
    }

    fun referPassDaysRemaining(nowMillis: Long = ServerClock.nowMillis()): Long {
        val expMs = referPassExpiresAt?.toDate()?.time ?: return 0L
        if (expMs <= nowMillis) return 0L
        return ((expMs - nowMillis) + 86_399_999L) / 86_400_000L
    }

    fun effectiveReferrerReward(baseBonus: Long, nowMillis: Long = ServerClock.nowMillis()): Long {
        val safeBase = baseBonus.coerceIn(0L, 1000L)
        if (safeBase == 0L) return 0L
        return if (hasReferPassActive(nowMillis)) (safeBase * 2L).coerceAtMost(2000L) else safeBase
    }

    fun effectiveWithdrawalFeePercent(baseFeePercent: Long): Long =
        if (isVipActive()) baseFeePercent.coerceIn(0L, 20L) / 2L else baseFeePercent.coerceIn(0L, 20L)
}

@Keep
@IgnoreExtraProperties
data class AdRewardState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayStartAt: Timestamp? = null,
    val adsWatchedToday: Long = 0L,
    val totalAdsWatched: Long = 0L,
    val totalAdEarnings: Long = 0L,
    val lastRewardAmount: Long = 0L,
    val lastAdRewardAt: Timestamp? = null
) {
    fun isNewWindow(nowMillis: Long = ServerClock.nowMillis()): Boolean {
        val startMs = dayStartAt?.toDate()?.time ?: return true
        return istDayIndex(nowMillis) > istDayIndex(startMs)
    }

    fun effectiveAdsWatchedToday(nowMillis: Long = ServerClock.nowMillis()): Long {
        if (isNewWindow(nowMillis)) return 0L
        return adsWatchedToday.coerceAtLeast(0L)
    }

    fun millisUntilReset(nowMillis: Long = ServerClock.nowMillis()): Long {
        if (isNewWindow(nowMillis)) return 0L
        return (nextIstMidnightMillis(nowMillis) - nowMillis).coerceAtLeast(0L)
    }

    companion object {
        const val IST_OFFSET_MS: Long = 19_800_000L
        const val DAY_MS: Long = 86_400_000L

        fun istDayIndex(utcMillis: Long): Long {
            val shifted = utcMillis + IST_OFFSET_MS
            return if (shifted >= 0L) shifted / DAY_MS else -((-shifted + DAY_MS - 1L) / DAY_MS)
        }

        fun nextIstMidnightMillis(utcMillis: Long): Long {
            return (istDayIndex(utcMillis) + 1L) * DAY_MS - IST_OFFSET_MS
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DailyBonusState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val streakCount: Long = 0L,
    val lastCheckInAt: Timestamp? = null,
    val totalCheckIns: Long = 0L,
    val totalStreakEarnings: Long = 0L,
    val spinDayStartAt: Timestamp? = null,
    val freeSpinsToday: Long = 0L,
    val adSpinsToday: Long = 0L,
    val totalSpins: Long = 0L,
    val totalSpinEarnings: Long = 0L,
    val scratchDayStartAt: Timestamp? = null,
    val scratchesToday: Long = 0L,
    val totalScratches: Long = 0L,
    val totalScratchEarnings: Long = 0L,
    val lastClaimType: String = "",
    val lastClaimAmount: Long = 0L,
    val lastClaimAt: Timestamp? = null,
    val totalClaimCount: Long = 0L
) {
    fun canCheckInNow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val lastMs = lastCheckInAt?.toDate()?.time ?: return true
        return (nowMillis - lastMs) >= 20L * 3600L * 1000L + 5_000L
    }

    fun millisUntilNextCheckIn(nowMillis: Long = System.currentTimeMillis()): Long {
        val lastMs = lastCheckInAt?.toDate()?.time ?: return 0L
        return (lastMs + 20L * 3600L * 1000L + 5_000L - nowMillis).coerceAtLeast(0L)
    }

    fun nextStreakDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val lastMs = lastCheckInAt?.toDate()?.time ?: return 1L
        val keepStreak = streakCount in 1L..6L && (nowMillis - lastMs) < 48L * 3600L * 1000L
        return if (keepStreak) streakCount + 1L else 1L
    }

    fun displayedCompletedDays(nowMillis: Long = System.currentTimeMillis()): Long {
        val lastMs = lastCheckInAt?.toDate()?.time ?: return 0L
        if ((nowMillis - lastMs) >= 48L * 3600L * 1000L) return 0L
        return streakCount.coerceIn(0L, 7L)
    }

    fun isNewSpinWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val startMs = spinDayStartAt?.toDate()?.time ?: return true
        return (nowMillis - startMs) >= 86_402_000L
    }

    fun effectiveFreeSpinsToday(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isNewSpinWindow(nowMillis)) return 0L
        return freeSpinsToday.coerceAtLeast(0L)
    }

    fun effectiveAdSpinsToday(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isNewSpinWindow(nowMillis)) return 0L
        return adSpinsToday.coerceAtLeast(0L)
    }

    fun millisUntilSpinReset(nowMillis: Long = System.currentTimeMillis()): Long {
        val startMs = spinDayStartAt?.toDate()?.time ?: return 0L
        return (startMs + 86_402_000L - nowMillis).coerceAtLeast(0L)
    }

    fun isNewScratchWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val startMs = scratchDayStartAt?.toDate()?.time ?: return true
        return (nowMillis - startMs) >= 86_402_000L
    }

    fun effectiveScratchesToday(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isNewScratchWindow(nowMillis)) return 0L
        return scratchesToday.coerceAtLeast(0L)
    }

    fun maxDailyScratches(isVip: Boolean = false): Long = if (isVip) 2L else 1L

    fun scratchesRemaining(isVip: Boolean = false, nowMillis: Long = System.currentTimeMillis()): Long =
        (maxDailyScratches(isVip) - effectiveScratchesToday(nowMillis)).coerceAtLeast(0L)

    fun canScratchNow(isVip: Boolean = false, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return scratchesRemaining(isVip, nowMillis) > 0L
    }

    fun millisUntilScratchReset(nowMillis: Long = System.currentTimeMillis()): Long {
        val startMs = scratchDayStartAt?.toDate()?.time ?: return 0L
        return (startMs + 86_402_000L - nowMillis).coerceAtLeast(0L)
    }
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referredUid: String = "",
    val referredIgn: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val bonusAmount: Long = 0L,
    val referrerBonus: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedReferrerBonus: Long
        get() = if (referrerBonus > 0L) referrerBonus else bonusAmount
}

@Keep
@IgnoreExtraProperties
data class ReferralMilestoneClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tier: Long = 0L,
    val bonusAmount: Long = 0L,
    val referralCountAtClaim: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SquadMilestoneTier(
    val requiredReferrals: Long,
    val bonusAmount: Long,
    val badgeTitle: String
)

val SQUAD_MILESTONE_TIERS: List<SquadMilestoneTier> = listOf(
    SquadMilestoneTier(requiredReferrals = 1L, bonusAmount = 5L, badgeTitle = "Rookie Recruiter"),
    SquadMilestoneTier(requiredReferrals = 3L, bonusAmount = 20L, badgeTitle = "Squad Captain"),
    SquadMilestoneTier(requiredReferrals = 5L, bonusAmount = 40L, badgeTitle = "Clan Leader"),
    SquadMilestoneTier(requiredReferrals = 10L, bonusAmount = 100L, badgeTitle = "Pro Promoter")
)

fun squadMilestoneBonusForTier(tier: Long): Long =
    SQUAD_MILESTONE_TIERS.firstOrNull { it.requiredReferrals == tier }?.bonusAmount ?: 0L

data class ArenaCareerRank(
    val title: String,
    val points: Long,
    val nextTierTitle: String,
    val nextTierPoints: Long
)

fun computeArenaCareerRank(
    matchesPlayed: Int,
    totalKills: Long,
    totalPrizeWon: Long,
    referralCount: Long
): ArenaCareerRank {
    val pts = (matchesPlayed * 20L) + (totalKills * 15L) + (totalPrizeWon / 5L) + (referralCount * 35L)
    return when {
        pts >= 1000L -> ArenaCareerRank("Grandmaster", pts, "Max Rank", 1000L)
        pts >= 550L -> ArenaCareerRank("Heroic", pts, "Grandmaster", 1000L)
        pts >= 280L -> ArenaCareerRank("Elite", pts, "Heroic", 550L)
        pts >= 130L -> ArenaCareerRank("Warrior", pts, "Elite", 280L)
        pts >= 40L -> ArenaCareerRank("Fighter", pts, "Warrior", 130L)
        else -> ArenaCareerRank("Rookie", pts, "Fighter", 40L)
    }
}

@Keep
@IgnoreExtraProperties
data class TournamentMatch(
    @DocumentId val id: String = "",
    val title: String = "",
    val game: String = GameTitle.FREE_FIRE_MAX.label,
    val matchMode: String = MatchMode.CUSTOM.label,
    val teamFormat: String = TeamFormat.FULL_MAP.label,
    val matchTime: String = "",
    val mapName: String = "",
    val entry: Long = 0L,
    val perKill: Long = 0L,
    val prize: Long = 0L,
    val slots: Long = 48L,
    val joinedCount: Long = 0L,
    val takenSlots: List<Long> = emptyList(),
    val rules: String = "",
    val roomId: String = "",
    val roomPass: String = "",
    val status: String = MatchStatus.LIVE.wireValue,
    val winnerSummary: String = "",
    val totalPrizePaid: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTeamFormat(): TeamFormat = when (slots) {
        2L -> TeamFormat.ONE_VS_ONE
        4L -> TeamFormat.TWO_VS_TWO
        6L -> TeamFormat.THREE_VS_THREE
        8L -> TeamFormat.FOUR_VS_FOUR
        else -> if (slots >= 12L) {
            TeamFormat.FULL_MAP
        } else {
            TeamFormat.fromRaw(teamFormat)
        }
    }
}

data class MatchRuleEntry(
    val allowed: Boolean,
    val label: String
)

const val DEFAULT_FF_RULES_TEXT =
    "+ID LEVEL 40+ ALLOWED\n+HUD POV ALLOWED\n-HORSE BAN\n-M79 LAUNCHER BAN\n-DOUBLE VECTOR BAN\n-IDP SHARE NOT ALLOWED"

const val DEFAULT_BGMI_RULES_TEXT =
    "+ID LEVEL 30+ ALLOWED\n+MOBILE FAIR PLAY ALLOWED\n-EMULATOR / GFX BAN\n-TEAMING NOT ALLOWED\n-HACK / CONFIG BAN\n-IDP SHARE NOT ALLOWED"

fun defaultRulesForGame(game: String): String = when (game) {
    GameTitle.BGMI.label -> DEFAULT_BGMI_RULES_TEXT
    else -> DEFAULT_FF_RULES_TEXT
}

fun parseMatchRuleEntries(rawRules: String, game: String): List<MatchRuleEntry> {
    val source = rawRules.trim().ifBlank { defaultRulesForGame(game) }
    return source.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(8)
        .map { line ->
            when {
                line.startsWith("+") -> MatchRuleEntry(true, line.drop(1).trim())
                line.startsWith("-") || line.startsWith("!") -> MatchRuleEntry(false, line.drop(1).trim())
                line.contains("ALLOWED", ignoreCase = true) && !line.contains("NOT ALLOWED", ignoreCase = true) ->
                    MatchRuleEntry(true, line)
                else -> MatchRuleEntry(false, line)
            }
        }
        .filter { it.label.isNotEmpty() }
}

@Keep
@IgnoreExtraProperties
data class MatchRegistration(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val userId: String = "",
    val ign: String = "",
    val gameUid: String = "",
    val phone: String = "",
    val entryPaid: Long = 0L,
    val slotNumber: Long = 0L,
    val kills: Long = 0L,
    val prizeWon: Long = 0L,
    val isWinner: Boolean = false,
    val payoutNote: String = "",
    @ServerTimestamp val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

const val DEPOSIT_PURPOSE_WALLET = "WALLET"
const val DEPOSIT_PURPOSE_VIP_PASS = "VIP_PASS"
const val DEPOSIT_PURPOSE_REFER_PASS = "REFER_PASS"

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phone: String = "",
    val ign: String = "",
    val amount: Long = 0L,
    val bonusAmount: Long = 0L,
    val utr: String = "",
    val purpose: String = DEPOSIT_PURPOSE_WALLET,
    val status: String = "Pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedPurpose: String
        get() = when (purpose.trim().uppercase()) {
            DEPOSIT_PURPOSE_VIP_PASS -> DEPOSIT_PURPOSE_VIP_PASS
            DEPOSIT_PURPOSE_REFER_PASS -> DEPOSIT_PURPOSE_REFER_PASS
            else -> DEPOSIT_PURPOSE_WALLET
        }

    val isVipPassOrder: Boolean
        get() = resolvedPurpose == DEPOSIT_PURPOSE_VIP_PASS

    val isReferPassOrder: Boolean
        get() = resolvedPurpose == DEPOSIT_PURPOSE_REFER_PASS

    val isPassOrder: Boolean
        get() = isVipPassOrder || isReferPassOrder
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phone: String = "",
    val ign: String = "",
    val amount: Long = 0L,
    val feeAmount: Long = 0L,
    val netPayout: Long = 0L,
    val upiId: String = "",
    val status: String = "Pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedNetPayout: Long
        get() = if (netPayout > 0L) netPayout else (amount - feeAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class OwnerPayout(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val amount: Long = 0L,
    val upiId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppInstall(
    @DocumentId val id: String = "",
    val installId: String = "",
    val userId: String = "",
    val deviceModel: String = "",
    val appVersion: String = "",
    @ServerTimestamp val firstSeenAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val actionUrl: String = "",
    val rewardBonus: Long = 0L,
    val proofHint: String = "",
    val badge: String = "",
    val active: Boolean = true,
    val approvedCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskClaim(
    @DocumentId val id: String = "",
    val taskId: String = "",
    val userId: String = "",
    val ign: String = "",
    val phone: String = "",
    val taskTitle: String = "",
    val rewardBonus: Long = 0L,
    val proofText: String = "",
    val status: String = "Pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VipPassPurchase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val pricePaid: Long = 0L,
    val durationDays: Long = 30L,
    val depositId: String = "",
    val purchasedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferPassPurchase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ign: String = "",
    val pricePaid: Long = 0L,
    val durationDays: Long = 30L,
    val depositId: String = "",
    val purchasedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BooyahPassClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val track: String = "FREE",
    val tier: Long = 1L,
    val bonusAmount: Long = 0L,
    val xpAtClaim: Long = 0L,
    val createdAt: Timestamp? = null
)

data class BooyahPassTier(
    val tier: Long,
    val title: String,
    val requiredXp: Long,
    val freeBonus: Long,
    val proBonus: Long
)

val BOOYAH_PASS_TIERS: List<BooyahPassTier> = listOf(
    BooyahPassTier(tier = 1L, title = "Recruit", requiredXp = 30L, freeBonus = 1L, proBonus = 4L),
    BooyahPassTier(tier = 2L, title = "Striker", requiredXp = 80L, freeBonus = 2L, proBonus = 6L),
    BooyahPassTier(tier = 3L, title = "Slayer", requiredXp = 150L, freeBonus = 3L, proBonus = 8L),
    BooyahPassTier(tier = 4L, title = "Rusher", requiredXp = 250L, freeBonus = 4L, proBonus = 10L),
    BooyahPassTier(tier = 5L, title = "Booyah King", requiredXp = 400L, freeBonus = 5L, proBonus = 15L)
)

fun booyahBonusFor(track: String, tier: Long): Long {
    val item = BOOYAH_PASS_TIERS.firstOrNull { it.tier == tier } ?: return 0L
    return when (track.uppercase()) {
        "FREE" -> item.freeBonus
        "PRO" -> item.proBonus
        else -> 0L
    }
}

fun computeBooyahPassXp(
    referralCount: Long,
    totalBonusClaims: Long,
    totalAdsWatched: Long
): Long = (referralCount.coerceAtLeast(0L) * 40L) +
    (totalBonusClaims.coerceAtLeast(0L) * 10L) +
    (totalAdsWatched.coerceAtLeast(0L) * 15L)

@Keep
@IgnoreExtraProperties
data class StoreItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "DIAMOND",
    val gameOrPlatform: String = "Free Fire MAX",
    val price: Long = 0L,
    val badge: String = "",
    val deliveryNote: String = "Delivered in 10–30 min",
    val active: Boolean = true,
    val soldCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreOrder(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val userId: String = "",
    val ign: String = "",
    val phone: String = "",
    val itemTitle: String = "",
    val category: String = "DIAMOND",
    val price: Long = 0L,
    val targetInfo: String = "",
    val utr: String = "",
    val status: String = "Pending",
    val deliveryCode: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val STORE_CATEGORIES: List<Pair<String, String>> = listOf(
    "DIAMOND" to "Diamonds",
    "REDEEM_CODE" to "Redeem Code",
    "MEMBERSHIP" to "Membership",
    "UC" to "BGMI UC"
)

data class StarterStorePack(
    val id: String,
    val title: String,
    val category: String,
    val gameOrPlatform: String,
    val price: Long,
    val badge: String,
    val deliveryNote: String
)

val DEFAULT_STARTER_STORE_ITEMS: List<StarterStorePack> = listOf(
    StarterStorePack("starter_ff_100", "100 Diamonds", "DIAMOND", "Free Fire MAX", 85L, "HOT", "Direct UID Top-Up (10–30 min)"),
    StarterStorePack("starter_ff_310", "310 Diamonds", "DIAMOND", "Free Fire MAX", 255L, "POPULAR", "Direct UID Top-Up (10–30 min)"),
    StarterStorePack("starter_ff_weekly", "Weekly Membership", "MEMBERSHIP", "Free Fire MAX", 165L, "BEST", "Direct UID Activation"),
    StarterStorePack("starter_gp_50", "₹50 Redeem Code", "REDEEM_CODE", "Google Play", 52L, "INSTANT", "Code sent in My Orders"),
    StarterStorePack("starter_gp_100", "₹100 Redeem Code", "REDEEM_CODE", "Google Play", 104L, "FAST", "Code sent in My Orders"),
    StarterStorePack("starter_bgmi_60", "60 UC Pack", "UC", "BGMI", 82L, "NEW", "Direct BGMI ID Top-Up")
)

data class ProGuide(
    val id: String = "",
    val title: String = "",
    val deviceCategory: String = "LOW_END",
    val price: Long = 19L,
    val badge: String = "",
    val shortPreview: String = "",
    val active: Boolean = true,
    val soldCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ProGuideSecret(
    val guideId: String = "",
    val generalSens: Long = 195L,
    val redDot: Long = 185L,
    val scope2x: Long = 170L,
    val scope4x: Long = 155L,
    val sniperScope: Long = 90L,
    val freeLook: Long = 120L,
    val dpiText: String = "",
    val fireButtonSize: String = "",
    val hudType: String = "",
    val tips: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ProGuideOrder(
    val id: String = "",
    val guideId: String = "",
    val userId: String = "",
    val ign: String = "",
    val phone: String = "",
    val guideTitle: String = "",
    val deviceCategory: String = "LOW_END",
    val price: Long = 0L,
    val utr: String = "",
    val status: String = "Pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ProGuideEntitlement(
    val id: String = "",
    val userId: String = "",
    val guideId: String = "",
    val orderId: String = "",
    val pricePaid: Long = 0L,
    @ServerTimestamp val unlockedAt: Timestamp? = null
)

val PRO_GUIDE_CATEGORIES: List<Pair<String, String>> = listOf(
    "LOW_END" to "2–4GB RAM",
    "MID_HIGH" to "6–12GB / 90FPS",
    "HUD_PRO" to "Pro HUD",
    "ONE_TAP" to "One-Tap"
)

data class StarterProGuide(
    val id: String,
    val title: String,
    val deviceCategory: String,
    val price: Long,
    val badge: String,
    val shortPreview: String,
    val generalSens: Long,
    val redDot: Long,
    val scope2x: Long,
    val scope4x: Long,
    val sniperScope: Long,
    val freeLook: Long,
    val dpiText: String,
    val fireButtonSize: String,
    val hudType: String,
    val tips: String
)

val DEFAULT_STARTER_PRO_GUIDES: List<StarterProGuide> = listOf(
    StarterProGuide(
        id = "starter_sens_low_end",
        title = "2GB–4GB RAM Headshot Pack",
        deviceCategory = "LOW_END",
        price = 19L,
        badge = "HOT",
        shortPreview = "Zero-lag DPI + smooth drag sensitivity tuned for budget phones.",
        generalSens = 198L,
        redDot = 190L,
        scope2x = 178L,
        scope4x = 165L,
        sniperScope = 92L,
        freeLook = 135L,
        dpiText = "550 DPI (Safe Max: 600) • Pointer Speed: 100%",
        fireButtonSize = "44% size • Placed 15% above bottom bezel",
        hudType = "2-Finger Fast Drag (Compact Right Thumb)",
        tips = "1) Keep Graphics on Smooth + High FPS.\n2) Clear background apps before ranked/custom rooms.\n3) Use short J-curve drag for M1887 & straight upward flick for MP40.\n4) Enable Game Turbo touch response ON."
    ),
    StarterProGuide(
        id = "starter_sens_mid_6gb",
        title = "6GB–12GB / 90FPS Pro Pack",
        deviceCategory = "MID_HIGH",
        price = 25L,
        badge = "POPULAR",
        shortPreview = "High-refresh 90/120Hz esports sensitivity & micro-aim DPI setup.",
        generalSens = 186L,
        redDot = 172L,
        scope2x = 158L,
        scope4x = 142L,
        sniperScope = 82L,
        freeLook = 128L,
        dpiText = "480–520 DPI (Or Default if 120Hz) • Touch Sampling: High",
        fireButtonSize = "41% size • Lower center-right sweet spot",
        hudType = "3-Finger Claw (Left Index Jump/Scope, Right Thumb Drag)",
        tips = "1) Lower General slightly on 90/120Hz to stop aim flying over the head.\n2) Keep enemy chest level at mid-range before snapping up.\n3) Pair finger sleeves for consistent friction on humid days.\n4) Practice 10 mins daily on Training Grounds moving dummy."
    ),
    StarterProGuide(
        id = "starter_sens_hud_pro",
        title = "3-Finger & 4-Finger HUD Pack",
        deviceCategory = "HUD_PRO",
        price = 29L,
        badge = "BEST",
        shortPreview = "Tournament-ready button map for instant gloo wall, crouch & switch.",
        generalSens = 192L,
        redDot = 180L,
        scope2x = 166L,
        scope4x = 150L,
        sniperScope = 88L,
        freeLook = 140L,
        dpiText = "520 DPI • Left Fire Button: Always ON (for sit-up gloo)",
        fireButtonSize = "42% Right Fire • 58% Left Gloo Wall Button",
        hudType = "3-Finger / 4-Finger Sit-Up Gloo Wall Layout",
        tips = "1) Top-Left Index: Gloo Wall + Crouch + Jump.\n2) Top-Right Index: Weapon Switch + Scope.\n3) Set button transparency to 25% so visibility stays wide.\n4) Play 5 Clash Squad matches to lock muscle memory before paid rooms."
    ),
    StarterProGuide(
        id = "starter_sens_one_tap",
        title = "One-Tap Desert Eagle & M1887",
        deviceCategory = "ONE_TAP",
        price = 35L,
        badge = "PRO",
        shortPreview = "Exact white-aim placement, rotation drag timing & close-range flicks.",
        generalSens = 200L,
        redDot = 188L,
        scope2x = 175L,
        scope4x = 160L,
        sniperScope = 95L,
        freeLook = 145L,
        dpiText = "600 DPI (Only 4GB+ RAM) • Disable accidental screen zoom",
        fireButtonSize = "39% size • Lower bottom-right for maximum drag travel",
        hudType = "2-Finger / 3-Finger One-Tap Custom Room HUD",
        tips = "1) Aim placement: White dot slightly below enemy chest or right side of shoulder.\n2) Rotation Drag: Pull fire button down-right then whip straight up in one fluid motion.\n3) Weapon Switch immediately after shot to break recoil delay.\n4) Match drag speed to distance — faster close range, softer long range."
    )
)

