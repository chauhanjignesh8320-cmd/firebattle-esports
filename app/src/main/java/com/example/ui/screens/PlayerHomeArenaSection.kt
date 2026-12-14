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
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.model.BooyahPassClaim
import com.example.data.model.DailyBonusState
import com.example.data.model.MatchRegistration
import com.example.data.model.ReferralMilestoneClaim
import com.example.data.model.SQUAD_MILESTONE_TIERS
import com.example.data.model.TaskClaim
import com.example.data.model.TournamentMatch
import com.example.data.model.UserProfile
import com.example.data.model.buildReferralInviteLink
import com.example.data.model.computeArenaCareerRank
import com.example.ui.components.BooyahVipPassHomeBanner
import com.example.ui.theme.ArenaInkDark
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
    val openReferTab: Boolean = false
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
    milestoneClaims: List<ReferralMilestoneClaim> = emptyList(),
    myPassClaims: List<BooyahPassClaim> = emptyList(),
    isBusy: Boolean = false,
    onOpenArenaFilter: (ArenaFilterSelection) -> Unit,
    onInspectMatch: (TournamentMatch) -> Unit = {},
    onClaimMilestone: (Long) -> Unit = {},
    onPurchaseVipPass: () -> Unit = {},
    onOpenEarnHub: () -> Unit = {},
    onOpenWallet: () -> Unit,
    onOpenRefer: () -> Unit,
    onOpenProfile: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showTopPlayersDialog by rememberSaveable { mutableStateOf(false) }
    var showContactDialog by rememberSaveable { mutableStateOf(false) }

    val inviteLink = remember(settings.appDownloadUrl, profile.referralCode) {
        buildReferralInviteLink(settings.appDownloadUrl, profile.referralCode)
    }
    val spotlightMatch = remember(liveMatches) {
        val openMatches = liveMatches.filter { it.joinedCount < it.slots }
        val pool = openMatches.ifEmpty { liveMatches }
        pool.firstOrNull { it.entry == 0L } ?: pool.maxByOrNull { it.prize }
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
                selection = ArenaFilterSelection(format = "Full Map", title = "Full Map Matches")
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

        // 2b. Gamer Career Rank + 1-Tap Share Card
        item {
            GamerCareerRankHomeCard(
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

        // 2c. Compact Daily Tasks, Ads, Spin & Scratch Slot Entry Card
        item {
            EarnBonusSlotBannerCard(
                settings = settings,
                adRewardState = adRewardState,
                dailyBonusState = dailyBonusState,
                activeTasks = activeTasks,
                darkTheme = true,
                onOpenEarnHub = onOpenEarnHub,
                isVip = profile.isVipActive()
            )
        }

        // 2c-2. PRO VIP Battle Pass & Firebattle Booyah Pass Banner
        if (settings.hasVipPassEnabled || profile.isVipActive() || myPassClaims.isNotEmpty()) {
            item {
                BooyahVipPassHomeBanner(
                    profile = profile,
                    settings = settings,
                    dailyBonusState = dailyBonusState,
                    adRewardState = adRewardState,
                    myPassClaims = myPassClaims,
                    isBusy = isBusy,
                    onPurchaseVipPass = onPurchaseVipPass,
                    onOpenEarnHub = onOpenEarnHub,
                    onOpenWallet = onOpenWallet
                )
            }
        }

        // 2d. Viral Squad Invite Pass Banner
        item {
            SquadInvitePassHomeCard(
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

        // 3. Hero Promo Banner Slider + Dot Indicators
        item {
            PromoBannerCarousel(
                slides = promoSlides,
                onSlideClick = { slide ->
                    when {
                        slide.openReferTab -> onOpenRefer()
                        slide.actionSelection != null -> onOpenArenaFilter(slide.actionSelection)
                    }
                }
            )
        }

        // 3b. Free / Hot Match Spotlight
        if (spotlightMatch != null) {
            item {
                HotMatchSpotlightCard(
                    match = spotlightMatch,
                    alreadyJoined = spotlightMatch.id in joinedIds,
                    onClick = { onInspectMatch(spotlightMatch) }
                )
            }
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
                        badgeCount = liveMatches.size,
                        testTag = "contest_upcoming_card",
                        onClick = {
                            onOpenArenaFilter(
                                ArenaFilterSelection(
                                    feed = "Live",
                                    title = "Upcoming Matches (${liveMatches.size})"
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
                        badgeCount = completedMatches.size,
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
                        text = "View All (${liveMatches.size})",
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
                    val matchingCount = remember(liveMatches, tile.selection) {
                        liveMatches.count { match ->
                            val mode = com.example.data.model.MatchMode.fromRaw(match.matchMode).label
                            val format = match.resolvedTeamFormat().label
                            (tile.selection.game == "All" || match.game == tile.selection.game) &&
                                (tile.selection.mode == "All" || mode == tile.selection.mode) &&
                                (tile.selection.format == "All" || format == tile.selection.format)
                        }
                    }
                    EsportGameGridCard(
                        tile = tile,
                        liveCount = matchingCount,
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
    liveCount: Int = 0,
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
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = tile.imageRes),
                    contentDescription = tile.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                if (liveCount > 0) {
                    Surface(
                        color = ArenaObsidian.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "$liveCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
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
                    text = "Need help with match Room ID, UPI deposit verification, withdrawal payout, or tournament slots? Reach official FIRE BETAL Support:",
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

@Composable
private fun GamerCareerRankHomeCard(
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
private fun SquadInvitePassHomeCard(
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
                            Text(
                                text = when {
                                    claimableTier != null ->
                                        "${claimableTier.badgeTitle} unlocked! Claim ₹${claimableTier.bonusAmount} extra bonus now!"
                                    nextLockedTier != null ->
                                        "Invite ${(nextLockedTier.requiredReferrals - profile.referralCount).coerceAtLeast(1)} more friend(s) -> +₹${nextLockedTier.bonusAmount} bonus!"
                                    else ->
                                        "All Squad Milestones Unlocked! Keep inviting for ₹$referralBonus each."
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

@Composable
private fun HotMatchSpotlightCard(
    match: TournamentMatch,
    alreadyJoined: Boolean,
    onClick: () -> Unit
) {
    val isFree = match.entry == 0L
    val slotsLeft = (match.slots - match.joinedCount).coerceAtLeast(0L)
    val accent = if (isFree) EmeraldWin else BlazeOrange
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_hot_match_spotlight")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Hot Match",
                    tint = accent,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(26.dp)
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
                    Surface(
                        color = accent,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isFree) "FREE ENTRY MATCH" else "HOT PRIZE MATCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaObsidian,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "$slotsLeft slots left",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = match.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${match.game} • ${match.resolvedTeamFormat().label} • Prize ₹${match.prize} • ${match.matchTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = if (alreadyJoined) EmeraldWinContainer else accent,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (alreadyJoined) "JOINED" else if (isFree) "PLAY FREE" else "₹${match.entry}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (alreadyJoined) EmeraldWin else ArenaObsidian,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

