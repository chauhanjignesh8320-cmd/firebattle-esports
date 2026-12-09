package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdRewardState
import com.example.data.model.AppSettings
import com.example.data.model.AppTask
import com.example.data.model.DailyBonusState
import com.example.data.model.GameTitle
import com.example.data.model.LudoRoom
import com.example.data.model.MatchRegistration
import com.example.data.model.TaskClaim
import com.example.data.model.TournamentMatch
import com.example.data.model.UserProfile
import com.example.ui.components.DailyCheckInStreakCard
import com.example.ui.components.InstallEarnTasksCard
import com.example.ui.components.LuckySpinWheelDialog
import com.example.ui.components.SpinWheelPromoCard
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.EmeraldWinContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

data class ArenaFilterSelection(
    val feed: String = "Live",
    val game: String = "All",
    val mode: String = "All",
    val format: String = "All",
    val onlyJoinedOrOngoing: Boolean = false,
    val title: String = "All Matches"
)

private data class EsportGameTile(
    val id: String,
    val title: String,
    @DrawableRes val imageRes: Int,
    val selection: ArenaFilterSelection
)

private data class PromoSlide(
    @DrawableRes val imageRes: Int,
    val tag: String,
    val headline: String,
    val actionSelection: ArenaFilterSelection? = null,
    val openReferTab: Boolean = false,
    val openLudoArena: Boolean = false
)

@Composable
fun PlayerHomeArenaSection(
    profile: UserProfile,
    settings: AppSettings,
    liveMatches: List<TournamentMatch>,
    completedMatches: List<TournamentMatch>,
    joinedIds: Set<String>,
    myRegistrations: List<MatchRegistration>,
    adRewardState: AdRewardState? = null,
    dailyBonusState: DailyBonusState? = null,
    activeTasks: List<AppTask> = emptyList(),
    myTaskClaims: List<TaskClaim> = emptyList(),
    isBusy: Boolean = false,
    activeLudoBoards: List<LudoRoom> = emptyList(),
    onOpenLudoBoard: (LudoRoom) -> Unit = {},
    onOpenArenaFilter: (ArenaFilterSelection) -> Unit,
    onOpenLudo: (String) -> Unit = {},
    onOpenWallet: () -> Unit,
    onOpenRefer: () -> Unit,
    onOpenProfile: () -> Unit,
    onClaimWatchedAdReward: () -> Unit = {},
    onClaimDailyCheckIn: () -> Unit = {},
    onClaimSpinReward: (Long, Boolean) -> Unit = { _, _ -> },
    onSubmitTaskClaim: (AppTask, String, () -> Unit) -> Unit = { _, _, _ -> },
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showTopPlayersDialog by rememberSaveable { mutableStateOf(false) }
    var showContactDialog by rememberSaveable { mutableStateOf(false) }
    var showSpinWheelDialog by rememberSaveable { mutableStateOf(false) }

    val esportLiveMatches = remember(liveMatches) {
        liveMatches.filter { it.game != GameTitle.LUDO.label }
    }
    val ludoLiveMatches = remember(liveMatches) {
        liveMatches.filter { it.game == GameTitle.LUDO.label }
    }
    val esportCompletedMatches = remember(completedMatches) {
        completedMatches.filter { it.game != GameTitle.LUDO.label }
    }
    val ongoingJoinedCount = remember(liveMatches, joinedIds) {
        liveMatches.count { it.id in joinedIds && it.roomId.isNotBlank() }
    }
    val upcomingJoinedCount = remember(liveMatches, joinedIds) {
        liveMatches.count { it.id in joinedIds }
    }

    val promoSlides = remember(settings.referralBonus) {
        listOf(
            PromoSlide(
                imageRes = R.drawable.img_banner_promo,
                tag = "LIVE TOURNAMENTS",
                headline = "Daily Custom, Clash Squad & Lone Wolf Matches",
                actionSelection = ArenaFilterSelection(title = "All Live Matches")
            ),
            PromoSlide(
                imageRes = R.drawable.img_arena_hero,
                tag = "INSTANT ROOM ID",
                headline = "1vs1, 2vs2 & 4vs4 Quick Cash Contests",
                actionSelection = ArenaFilterSelection(mode = "Clash Squad", title = "Clash Squad")
            ),
            PromoSlide(
                imageRes = R.drawable.img_tile_ludo,
                tag = "SEPARATE LUDO SLOTS",
                headline = "Book 1vs1, 2vs2, 3vs3 & 4vs4 Ludo Tournament Slots",
                openLudoArena = true
            ),
            PromoSlide(
                imageRes = R.drawable.img_trophy_banner,
                tag = "REFER & WIN",
                headline = "Invite Friends & Earn ₹${settings.referralBonus} Bonus Each",
                openReferTab = true
            )
        )
    }

    val gameTiles = remember {
        listOf(
            EsportGameTile(
                id = "bgmi",
                title = "BGMI",
                imageRes = R.drawable.img_game_bgmi,
                selection = ArenaFilterSelection(game = "BGMI", title = "BGMI Tournaments")
            ),
            EsportGameTile(
                id = "ffmax",
                title = "FF MAX",
                imageRes = R.drawable.img_game_ffmax,
                selection = ArenaFilterSelection(game = "Free Fire MAX", title = "Free Fire MAX")
            ),
            EsportGameTile(
                id = "clash_squad",
                title = "CLASH SQUAD",
                imageRes = R.drawable.img_game_clash,
                selection = ArenaFilterSelection(mode = "Clash Squad", title = "Clash Squad")
            ),
            EsportGameTile(
                id = "format_1v1",
                title = "1 vs 1",
                imageRes = R.drawable.img_tile_1v1,
                selection = ArenaFilterSelection(format = "1vs1", title = "1 vs 1 Matches")
            ),
            EsportGameTile(
                id = "format_2v2",
                title = "2 vs 2",
                imageRes = R.drawable.img_tile_2v2,
                selection = ArenaFilterSelection(format = "2vs2", title = "2 vs 2 Matches")
            ),
            EsportGameTile(
                id = "format_4v4",
                title = "4 vs 4",
                imageRes = R.drawable.img_tile_4v4,
                selection = ArenaFilterSelection(format = "4vs4", title = "4 vs 4 Squads")
            ),
            EsportGameTile(
                id = "lone_wolf",
                title = "LONE WOLF",
                imageRes = R.drawable.img_game_lonewolf,
                selection = ArenaFilterSelection(mode = "Lone Wolf", title = "Lone Wolf Matches")
            ),
            EsportGameTile(
                id = "full_map",
                title = "FULL MAP",
                imageRes = R.drawable.img_tile_fullmap,
                selection = ArenaFilterSelection(mode = "Custom", format = "Full Map", title = "Full Map Custom")
            ),
            EsportGameTile(
                id = "all_live",
                title = "ALL MATCHES",
                imageRes = R.drawable.img_tile_all_matches,
                selection = ArenaFilterSelection(title = "All Live Tournaments")
            )
        )
    }

    val tileRows = remember(gameTiles) { gameTiles.chunked(3) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Orange + White Split Announcement Banner
        item {
            val tickerText = settings.sponsorTitle.takeIf { it.isNotBlank() }?.uppercase()
                ?: stringResource(R.string.arena_announcement_default)
            val sponsorUrl = settings.sponsorUrl
            val hasSponsorLink = sponsorUrl.startsWith("https://") || sponsorUrl.startsWith("http://")

            Surface(
                color = ArenaWhiteCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = hasSponsorLink) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sponsorUrl)))
                        }
                    }
                    .testTag("arena_announcement_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 56.dp)
                            .background(BlazeOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = "Announcement",
                            tint = ArenaWhiteCard,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = tickerText,
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaInkDark,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (activeLudoBoards.isNotEmpty()) {
            item {
                ActiveLudoBoardsBanner(
                    boards = activeLudoBoards,
                    currentUserId = profile.userId,
                    onOpenBoard = onOpenLudoBoard
                )
            }
        }

        // 2. Account Details (4 circular bright orange quick actions)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.arena_account_details),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AccountDetailCircleButton(
                        label = "My Profile",
                        icon = Icons.Filled.Person,
                        testTag = "quick_my_profile",
                        onClick = onOpenProfile,
                        modifier = Modifier.weight(1f)
                    )
                    AccountDetailCircleButton(
                        label = "My Wallet",
                        icon = Icons.Filled.AccountBalanceWallet,
                        testTag = "quick_my_wallet",
                        onClick = onOpenWallet,
                        modifier = Modifier.weight(1f)
                    )
                    AccountDetailCircleButton(
                        label = "Top Players",
                        icon = Icons.Filled.EmojiEvents,
                        testTag = "quick_top_players",
                        onClick = { showTopPlayersDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    AccountDetailCircleButton(
                        label = "Contact Us",
                        icon = Icons.Filled.HeadsetMic,
                        testTag = "quick_contact_us",
                        onClick = { showContactDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2b. Watch Ad & Earn Daily Bonus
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

        // 2c. 7-Day Daily Check-in Streak & Lucky Spin Wheel
        if (settings.hasDailyStreakEnabled) {
            item {
                DailyCheckInStreakCard(
                    settings = settings,
                    dailyBonusState = dailyBonusState,
                    isBusy = isBusy,
                    darkTheme = true,
                    onClaimCheckIn = onClaimDailyCheckIn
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

        // 2d. Partner App Install & Registration Tasks + Offerwall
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

        // 3. Hero Promo Banner Slider + Dot Indicators
        item {
            PromoBannerCarousel(
                slides = promoSlides,
                onSlideClick = { slide ->
                    when {
                        slide.openLudoArena -> onOpenLudo("All")
                        slide.openReferTab -> onOpenRefer()
                        slide.actionSelection != null -> onOpenArenaFilter(slide.actionSelection)
                    }
                }
            )
        }

        // 4. My Contest (3 White Rounded Cards with Purple Trophies)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.arena_my_contest),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MyContestTile(
                        label = "Upcoming",
                        badgeCount = esportLiveMatches.size,
                        testTag = "contest_upcoming_card",
                        onClick = {
                            onOpenArenaFilter(
                                ArenaFilterSelection(
                                    feed = "Live",
                                    title = "Upcoming Matches (${esportLiveMatches.size})"
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MyContestTile(
                        label = "Ongoing",
                        badgeCount = if (ongoingJoinedCount > 0) ongoingJoinedCount else upcomingJoinedCount,
                        testTag = "contest_ongoing_card",
                        onClick = {
                            onOpenArenaFilter(
                                ArenaFilterSelection(
                                    feed = "Live",
                                    onlyJoinedOrOngoing = true,
                                    title = "My Joined & Ongoing"
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MyContestTile(
                        label = "Completed",
                        badgeCount = esportCompletedMatches.size,
                        testTag = "contest_completed_card",
                        onClick = {
                            onOpenArenaFilter(
                                ArenaFilterSelection(
                                    feed = "Results",
                                    title = "Winners & Completed"
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4b. Dedicated Firebattle Ludo Slots Section (1vs1, 2vs2, 3vs3, 4vs4)
        item {
            Surface(
                color = ArenaSlateDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, BlazeOrange.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenLudo("All") }
                    .testTag("ludo_open_tile")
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_tile_ludo),
                            contentDescription = "Firebattle Ludo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "FIREBATTLE LUDO",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    color = EmeraldWinContainer,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = if (ludoLiveMatches.isNotEmpty()) "${ludoLiveMatches.size} LIVE" else "24×7 OPEN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "₹5 – ₹1,000 Instant Tables + 1vs1..4vs4 Slots",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = BlazeOrange,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "SLOTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaWhiteCard,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("1vs1", "2vs2", "3vs3", "4vs4").forEach { fmt ->
                            val count = ludoLiveMatches.count { it.teamFormat == fmt }
                            Surface(
                                color = ArenaObsidian,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ContestPurple.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenLudo(fmt) }
                                    .testTag("home_ludo_format_$fmt")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = fmt.replace("vs", "v"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoinGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (count > 0) "$count Live" else "Open",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (count > 0) EmeraldWin else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. eSport Games Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.arena_esport_games),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = { onOpenArenaFilter(ArenaFilterSelection(title = "All Live Tournaments")) },
                    modifier = Modifier.testTag("arena_view_all_matches")
                ) {
                    Text(
                        text = "View All (${esportLiveMatches.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = BlazeOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 6. 3-Column Visual Grid of Game Modes
        items(tileRows) { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    EsportGameGridCard(
                        tile = tile,
                        onClick = { onOpenArenaFilter(tile.selection) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowTiles.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showTopPlayersDialog) {
        TopPlayersDialog(
            profile = profile,
            completedMatches = completedMatches,
            myRegistrations = myRegistrations,
            onDismiss = { showTopPlayersDialog = false }
        )
    }

    if (showContactDialog) {
        FireBetalSupportDialog(
            onCopyFeedback = onCopyFeedback,
            onDismiss = { showContactDialog = false }
        )
    }

    if (showSpinWheelDialog) {
        LuckySpinWheelDialog(
            settings = settings,
            dailyBonusState = dailyBonusState,
            isBusy = isBusy,
            onClaimSpinReward = onClaimSpinReward,
            onFeedback = onCopyFeedback,
            onDismiss = { showSpinWheelDialog = false }
        )
    }
}

@Composable
private fun AccountDetailCircleButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Surface(
            color = BlazeOrange,
            shape = CircleShape,
            shadowElevation = 4.dp,
            modifier = Modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = ArenaWhiteCard,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PromoBannerCarousel(
    slides: List<PromoSlide>,
    onSlideClick: (PromoSlide) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(pagerState, slides.size) {
        if (slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(4200L)
            val next = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val slide = slides[page]
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ArenaSlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSlideClick(slide) }
                    .testTag("promo_banner_slide_$page")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = slide.imageRes),
                        contentDescription = slide.headline,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        ArenaObsidian.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = BlazeOrange,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = slide.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaWhiteCard,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = slide.headline,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArenaWhiteCard,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slides.size) { idx ->
                val isSelected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ContestPurple else ArenaSlateBorder)
                )
            }
        }
    }
}

@Composable
private fun MyContestTile(
    label: String,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArenaWhiteCard,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 3.dp,
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (badgeCount > 0) {
                Surface(
                    color = BlazeOrange.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = BlazeOrange,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = label,
                    tint = ContestPurple,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaInkDark,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EsportGameGridCard(
    tile: EsportGameTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArenaWhiteCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
        shadowElevation = 5.dp,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("game_tile_${tile.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = tile.imageRes),
                contentDescription = tile.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BlazeOrange)
                    .padding(horizontal = 4.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArenaInkDark,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun TopPlayersDialog(
    profile: UserProfile,
    completedMatches: List<TournamentMatch>,
    myRegistrations: List<MatchRegistration>,
    onDismiss: () -> Unit
) {
    val myTotalWon = remember(myRegistrations) { myRegistrations.sumOf { it.prizeWon } }
    val myTotalKills = remember(myRegistrations) { myRegistrations.sumOf { it.kills } }
    val matchChampions = remember(completedMatches) {
        completedMatches.filter { it.winnerSummary.isNotBlank() || it.totalPrizePaid > 0L }.take(10)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = CoinGold
                )
                Text(
                    text = "Top Players & Winners",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = EmeraldWinContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Your Stats (${profile.ign})",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldWin,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$myTotalKills Kills Verified",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "₹$myTotalWon Won",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (matchChampions.isEmpty()) {
                    Text(
                        text = "No completed match champions published yet. Join a live match and be the first on the leaderboard!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    matchChampions.forEach { match ->
                        Surface(
                            color = ArenaObsidian,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ArenaSlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${match.title} (${match.game})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BlazeOrange,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "🏆 ${match.winnerSummary.ifBlank { "Prize Settled" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (match.totalPrizePaid > 0L) {
                                    Text(
                                        text = "Total Paid: ₹${match.totalPrizePaid}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldWin
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun FireBetalSupportDialog(
    onCopyFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val supportPortal = "https://firebattle-esports-k62s.vercel.app"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.HeadsetMic,
                    contentDescription = null,
                    tint = BlazeOrange
                )
                Text(
                    text = "FIRE BETAL Support",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Need help with match Room ID, UPI deposit verification, withdrawal payout, or Ludo matches? Reach official FIRE BETAL Support:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Surface(
                    color = ArenaObsidian,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Official Help Desk",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "FIRE BETAL Support",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldWin,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "24x7 Tournament & Wallet Assistance",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString("FIRE BETAL Support"))
                                onCopyFeedback("FIRE BETAL Support copied!")
                            },
                            border = BorderStroke(1.dp, ArenaSlateBorder),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Support", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Surface(
                    color = ArenaObsidian,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Official Portal", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = supportPortal,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = BlazeOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(supportPortal))
                                onCopyFeedback("Support link copied!")
                            },
                            border = BorderStroke(1.dp, ArenaSlateBorder),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Portal", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(supportPortal)))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ArenaObsidian)
            ) {
                Text("Open Support", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}
