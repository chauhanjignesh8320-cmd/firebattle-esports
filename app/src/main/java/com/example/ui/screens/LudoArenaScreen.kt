package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.UnityAdsController
import com.example.ads.UnityBannerAdSlot
import com.example.data.model.AppSettings
import com.example.data.model.LudoPlayMode
import com.example.data.model.LudoRoom
import com.example.data.model.LudoRoomStatus
import com.example.data.model.MatchRegistration
import com.example.data.model.TeamFormat
import com.example.data.model.TournamentMatch
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ludo.LudoEngine
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.hasInternetConnection
import com.example.ui.theme.ArenaHeaderNavy
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaInkMuted
import com.example.ui.theme.ArenaLightBorder
import com.example.ui.theme.ArenaLightSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaPurpleDeep
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.EmeraldWinContainer
import com.example.ui.theme.LudoEntryGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WalletTeal
import com.example.ui.viewmodel.LudoMatchmakingState
import com.example.ui.viewmodel.LudoViewModel

@Composable
fun LudoArenaScreen(
    ludoViewModel: LudoViewModel,
    profile: UserProfile,
    settings: AppSettings = AppSettings(),
    liveLudoMatches: List<TournamentMatch>,
    completedLudoMatches: List<TournamentMatch>,
    joinedIds: Set<String>,
    myRegistrations: List<MatchRegistration>,
    activeLudoBoards: List<LudoRoom> = emptyList(),
    ludoBoardByMatchId: Map<String, LudoRoom> = emptyMap(),
    initialFormatFilter: String = "All",
    isMatchBusy: Boolean = false,
    onRequestJoinMatch: (TournamentMatch) -> Unit,
    onInspectMatch: (TournamentMatch) -> Unit,
    onPlayLudoMatch: (TournamentMatch, MatchRegistration) -> Unit,
    onOpenLudoBoard: (LudoRoom) -> Unit = { room -> ludoViewModel.openOnlineRoom(room.id) },
    onBackToHome: () -> Unit,
    onOpenWallet: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val localState by ludoViewModel.localState.collectAsStateWithLifecycle()
    val matchmakingState by ludoViewModel.matchmakingState.collectAsStateWithLifecycle()
    val activeRoomId by ludoViewModel.activeRoomId.collectAsStateWithLifecycle()
    val activeRoomState by ludoViewModel.activeOnlineRoomState.collectAsStateWithLifecycle()
    val waitingRoomsState by ludoViewModel.waitingRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by ludoViewModel.myRoomsState.collectAsStateWithLifecycle()
    val isBusy by ludoViewModel.isBusy.collectAsStateWithLifecycle()

    var showBoardHub by rememberSaveable { mutableStateOf(false) }
    var feedFilter by rememberSaveable { mutableStateOf("Upcoming") }
    var formatFilter by rememberSaveable(initialFormatFilter) { mutableStateOf(initialFormatFilter) }

    LaunchedEffect(initialFormatFilter) {
        formatFilter = initialFormatFilter
    }

    val myRegByMatch = remember(myRegistrations) { myRegistrations.associateBy { it.matchId } }
    val waitingQuickTables = remember(waitingRoomsState) {
        (waitingRoomsState as? UiState.Success)?.data
            ?.filter { !it.isTournamentBoard }
            .orEmpty()
    }
    val waitingCountByEntry = remember(waitingQuickTables, profile.userId) {
        waitingQuickTables
            .filter { it.hostUid != profile.userId }
            .groupingBy { it.entry }
            .eachCount()
    }
    val isLocalActive = localState.mode == LudoPlayMode.VS_BOT || localState.mode == LudoPlayMode.PASS_AND_PLAY
    val isOnlineActive = !activeRoomId.isNullOrBlank()
    val isSearchingMatch = matchmakingState.isSearching

    val navigateBackStep = {
        when {
            isSearchingMatch -> ludoViewModel.cancelMatchmaking()
            isLocalActive -> ludoViewModel.exitLocalMatch()
            isOnlineActive -> ludoViewModel.closeActiveRoom()
            showBoardHub -> showBoardHub = false
            else -> onBackToHome()
        }
    }

    BackHandler { navigateBackStep() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaObsidian)
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArenaHeaderNavy)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = navigateBackStep,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ludo_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                val activeRoomObj = (activeRoomState as? UiState.Success)?.data
                Text(
                    text = when {
                        isSearchingMatch -> "Finding Ludo Opponent..."
                        localState.mode == LudoPlayMode.VS_BOT -> "Ludo vs Computer (FireBot)"
                        localState.mode == LudoPlayMode.PASS_AND_PLAY -> "Ludo Pass & Play"
                        isOnlineActive && activeRoomObj?.isTournamentBoard == true ->
                            "Board #${activeRoomObj.boardNumber} • Ludo"
                        isOnlineActive -> "In-App Ludo Board"
                        showBoardHub -> "Play In-App Board"
                        else -> "FIREBATTLE LUDO"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!showBoardHub && !isLocalActive && !isOnlineActive && !isSearchingMatch) {
                    Surface(
                        color = BlazeOrange,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showBoardHub = true }
                            .testTag("ludo_switch_to_board_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = "Open playable Ludo board",
                                tint = ArenaWhiteCard,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Board",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArenaWhiteCard,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Surface(
                    color = EmeraldWinContainer,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenWallet)
                        .testTag("ludo_wallet_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Wallet",
                            tint = EmeraldWin,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "₹${profile.wallet}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                isSearchingMatch -> {
                    LudoMatchmakingSearchStage(
                        state = matchmakingState,
                        isBusy = isBusy,
                        onPlayBotNow = { ludoViewModel.switchMatchmakingToBotNow(profile.ign) },
                        onCancelSearch = { ludoViewModel.cancelMatchmaking() }
                    )
                }

                isLocalActive -> {
                    val winnerName = when (localState.winnerSlot) {
                        0 -> localState.hostName
                        1 -> localState.guestName
                        else -> null
                    }
                    val isHumanTurn = if (localState.mode == LudoPlayMode.VS_BOT) {
                        localState.turnSlot == 0
                    } else {
                        true
                    }
                    LudoMatchBoardStage(
                        modeBadge = if (localState.mode == LudoPlayMode.VS_BOT) "VS COMPUTER (FAIR BOT)" else "2P PASS & PLAY",
                        hostName = localState.hostName,
                        guestName = localState.guestName,
                        isBotOpponent = localState.mode == LudoPlayMode.VS_BOT,
                        hostTokens = localState.hostTokens,
                        guestTokens = localState.guestTokens,
                        activeTurnSlot = localState.turnSlot,
                        diceValue = localState.diceValue,
                        awaitingMove = localState.awaitingMove,
                        canRollNow = isHumanTurn && !localState.awaitingMove && winnerName == null,
                        canMoveTokenNow = isHumanTurn && localState.awaitingMove && winnerName == null,
                        isBusy = false,
                        lastAction = localState.lastAction,
                        prizePool = 0L,
                        winnerName = winnerName,
                        isOnlineMatch = false,
                        didLocalUserWin = winnerName != null && (localState.mode == LudoPlayMode.PASS_AND_PLAY || localState.winnerSlot == 0),
                        onRollClick = { ludoViewModel.rollLocalDice() },
                        onTokenSelected = { idx -> ludoViewModel.moveLocalToken(idx) },
                        onForfeitOrExit = { ludoViewModel.exitLocalMatch() },
                        onPlayAgainLocal = {
                            UnityAdsController.maybeShowInterstitial(context, settings)
                            if (localState.mode == LudoPlayMode.VS_BOT) {
                                ludoViewModel.startBotMatch(profile.ign)
                            } else {
                                ludoViewModel.startPassAndPlayMatch(localState.hostName, localState.guestName)
                            }
                        },
                        onReturnLobby = {
                            ludoViewModel.exitLocalMatch()
                            UnityAdsController.maybeShowInterstitial(context, settings)
                        }
                    )
                }

            isOnlineActive -> {
                when (val roomState = activeRoomState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BlazeOrange)
                    }

                    is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        ErrorBannerCard(roomState.message)
                    }

                    is UiState.Success -> {
                        val room = roomState.data
                        if (room == null) {
                            EmptyArenaState(
                                title = "Table Closed",
                                subtitle = "This Ludo room is no longer available."
                            )
                        } else {
                            val status = LudoRoomStatus.fromRaw(room.status)
                            val isHost = room.hostUid == profile.userId
                            when (status) {
                                LudoRoomStatus.WAITING -> LudoOnlineWaitingRoomCard(
                                    room = room,
                                    isHost = isHost,
                                    isBusy = isBusy,
                                    onCancelAndRefund = { ludoViewModel.cancelRoom(room.id) },
                                    onBackToLobby = { ludoViewModel.closeActiveRoom() },
                                    onCopyFeedback = onCopyFeedback
                                )

                                LudoRoomStatus.CANCELLED -> Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    EmptyArenaState(
                                        title = "Table Cancelled",
                                        subtitle = "Host cancelled this table and entry fees were refunded."
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { ludoViewModel.closeActiveRoom() },
                                        colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange)
                                    ) {
                                        Text("Back to Board Hub", fontWeight = FontWeight.Bold)
                                    }
                                }

                                LudoRoomStatus.PLAYING, LudoRoomStatus.COMPLETED -> {
                                    val mySlot = if (isHost) 0 else 1
                                    val isPlaying = status == LudoRoomStatus.PLAYING
                                    val isMyTurn = isPlaying && room.turnSlot.toInt() == mySlot
                                    val winnerName = room.winnerIgn.takeIf { status == LudoRoomStatus.COMPLETED && it.isNotBlank() }

                                    LudoMatchBoardStage(
                                        modeBadge = when {
                                            room.isTournamentBoard -> "BOARD #${room.boardNumber}"
                                            room.entry > 0L -> "1v1 ₹${room.entry}"
                                            else -> "1v1 ONLINE FREE"
                                        },
                                        hostName = room.hostIgn.ifBlank { "Host" },
                                        guestName = room.guestIgn.ifBlank { "Opponent" },
                                        isBotOpponent = false,
                                        hostTokens = LudoEngine.normalizedTokens(room.hostTokens),
                                        guestTokens = LudoEngine.normalizedTokens(room.guestTokens),
                                        activeTurnSlot = room.turnSlot.toInt(),
                                        diceValue = room.diceValue.toInt(),
                                        awaitingMove = room.awaitingMove,
                                        canRollNow = isMyTurn && !room.awaitingMove,
                                        canMoveTokenNow = isMyTurn && room.awaitingMove,
                                        isBusy = isBusy,
                                        lastAction = room.lastAction,
                                        prizePool = room.prizePool,
                                        winnerName = winnerName,
                                        isOnlineMatch = true,
                                        didLocalUserWin = winnerName != null && room.winnerUid == profile.userId,
                                        isTournamentBoard = room.isTournamentBoard,
                                        onRollClick = {
                                            if (!hasInternetConnection(context)) {
                                                onCopyFeedback("No internet connection.")
                                            } else {
                                                ludoViewModel.rollDiceOnline(profile.ign)
                                            }
                                        },
                                        onTokenSelected = { idx ->
                                            if (!hasInternetConnection(context)) {
                                                onCopyFeedback("No internet connection.")
                                            } else {
                                                ludoViewModel.moveTokenOnline(idx, profile.ign)
                                            }
                                        },
                                        onForfeitOrExit = { ludoViewModel.forfeitOnlineRoom() },
                                        onPlayAgainLocal = null,
                                        onReturnLobby = {
                                            ludoViewModel.closeActiveRoom()
                                            UnityAdsController.maybeShowInterstitial(context, settings)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            showBoardHub -> LudoBuiltInBoardHub(
                profile = profile,
                waitingRoomsState = waitingRoomsState,
                myRoomsState = myRoomsState,
                isBusy = isBusy,
                onPlayBot = { ludoViewModel.startBotMatch(profile.ign) },
                onPlayPassAndPlay = { ludoViewModel.startPassAndPlayMatch(profile.ign, "Friend") },
                onCreateCashTable = { entry ->
                    if (!hasInternetConnection(context)) {
                        onCopyFeedback("Turn on internet to host an online Ludo board.")
                    } else if (entry > profile.wallet) {
                        onCopyFeedback("Insufficient wallet balance (need ₹$entry). Opening Wallet...")
                        onOpenWallet()
                    } else {
                        ludoViewModel.createCashRoom(profile, entry)
                    }
                },
                onJoinByCode = { code ->
                    if (!hasInternetConnection(context)) {
                        onCopyFeedback("Turn on internet to join a Ludo board.")
                    } else {
                        ludoViewModel.joinByCode(code, profile)
                    }
                },
                onJoinRoom = { room ->
                    if (!hasInternetConnection(context)) {
                        onCopyFeedback("Turn on internet to join a Ludo board.")
                    } else if (room.entry > profile.wallet) {
                        onCopyFeedback("Need ₹${room.entry} to join this board. Add Money in Wallet.")
                        onOpenWallet()
                    } else {
                        ludoViewModel.joinRoom(room.id, profile)
                    }
                },
                onOpenRoom = { roomId -> ludoViewModel.openOnlineRoom(roomId) },
                onCancelRoom = { roomId -> ludoViewModel.cancelRoom(roomId) }
            )

            else -> LudoSlotsTournamentFeed(
                currentUserId = profile.userId,
                liveLudoMatches = liveLudoMatches,
                completedLudoMatches = completedLudoMatches,
                joinedIds = joinedIds,
                myRegByMatch = myRegByMatch,
                activeLudoBoards = activeLudoBoards,
                ludoBoardByMatchId = ludoBoardByMatchId,
                waitingCountByEntry = waitingCountByEntry,
                feedFilter = feedFilter,
                formatFilter = formatFilter,
                isMatchBusy = isMatchBusy || isBusy,
                onSelectFeed = { feedFilter = it },
                onSelectFormat = { formatFilter = it },
                onQuickPlayTier = { entry ->
                    if (!hasInternetConnection(context)) {
                        onCopyFeedback("Turn on internet to play ₹$entry Ludo.")
                    } else if (entry > profile.wallet) {
                        onCopyFeedback("Need ₹$entry in Wallet (have ₹${profile.wallet}). Opening Wallet...")
                        onOpenWallet()
                    } else {
                        ludoViewModel.quickPlayEntryTier(profile, entry)
                    }
                },
                onPlayFreeBot = { ludoViewModel.startBotMatch(profile.ign) },
                onJoinMatchClick = onRequestJoinMatch,
                onViewMoreMatchClick = onInspectMatch,
                onPlayLudoMatch = onPlayLudoMatch,
                onOpenLudoBoard = onOpenLudoBoard,
                onOpenBoardHub = { showBoardHub = true }
            )
            }
        }

        if (!isLocalActive && !isOnlineActive && !isSearchingMatch) {
            UnityBannerAdSlot(settings = settings)
        }
    }
}

@Composable
private fun LudoSlotsTournamentFeed(
    currentUserId: String,
    liveLudoMatches: List<TournamentMatch>,
    completedLudoMatches: List<TournamentMatch>,
    joinedIds: Set<String>,
    myRegByMatch: Map<String, MatchRegistration>,
    activeLudoBoards: List<LudoRoom>,
    ludoBoardByMatchId: Map<String, LudoRoom>,
    waitingCountByEntry: Map<Long, Int>,
    feedFilter: String,
    formatFilter: String,
    isMatchBusy: Boolean,
    onSelectFeed: (String) -> Unit,
    onSelectFormat: (String) -> Unit,
    onQuickPlayTier: (Long) -> Unit,
    onPlayFreeBot: () -> Unit,
    onJoinMatchClick: (TournamentMatch) -> Unit,
    onViewMoreMatchClick: (TournamentMatch) -> Unit,
    onPlayLudoMatch: (TournamentMatch, MatchRegistration) -> Unit,
    onOpenLudoBoard: (LudoRoom) -> Unit,
    onOpenBoardHub: () -> Unit
) {
    val activeSource = if (feedFilter == "Results") completedLudoMatches else liveLudoMatches
    val filteredMatches = remember(activeSource, feedFilter, formatFilter, joinedIds) {
        val byFormat = activeSource.filter { match ->
            val fmt = TeamFormat.fromRaw(match.teamFormat).label
            formatFilter == "All" || fmt == formatFilter
        }
        when (feedFilter) {
            "Ongoing" -> byFormat.filter { it.id in joinedIds || it.roomId.isNotBlank() }
            else -> byFormat
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ContestPurple)
    ) {
        // Purple 3-Tab Strip matching FF/BGMI Tournament Feed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ContestPurple)
        ) {
            listOf("Ongoing", "Upcoming", "Results").forEach { tabKey ->
                val selected = feedFilter == tabKey
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectFeed(tabKey) }
                        .testTag("ludo_feed_${tabKey.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tabKey.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(if (selected) Color.White else Color.Transparent)
                    )
                }
            }
        }

        // Dedicated Ludo Format Strip: All | 1vs1 | 2vs2 | 3vs3 | 4vs4
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArenaPurpleDeep)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val formatOptions = listOf("All", "1vs1", "2vs2", "3vs3", "4vs4")
            items(formatOptions) { fmt ->
                val count = if (fmt == "All") {
                    activeSource.size
                } else {
                    activeSource.count { TeamFormat.fromRaw(it.teamFormat).label == fmt }
                }
                val selected = formatFilter == fmt
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFormat(fmt) },
                    label = {
                        Text(
                            text = if (count > 0) "$fmt ($count)" else fmt,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BlazeOrange,
                        selectedLabelColor = ArenaWhiteCard,
                        containerColor = Color.White.copy(alpha = 0.14f),
                        labelColor = Color.White
                    ),
                    modifier = Modifier.testTag("ludo_format_chip_$fmt")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(if (feedFilter == "Upcoming") ArenaLightSurface else ContestPurple),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (feedFilter == "Upcoming") {
                items(LudoRoom.QUICK_ENTRY_TIERS, key = { "quick_tier_$it" }) { tierEntry ->
                    LudoQuickContestCard(
                        entry = tierEntry,
                        prizePool = LudoRoom.calculatePrizePool(tierEntry),
                        waitingCount = waitingCountByEntry[tierEntry] ?: 0,
                        isBusy = isMatchBusy,
                        onEnterClick = { onQuickPlayTier(tierEntry) }
                    )
                }

                item {
                    OutlinedButton(
                        onClick = onPlayFreeBot,
                        border = BorderStroke(1.2.dp, ContestPurple.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ludo_quick_free_bot_button")
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = ContestPurple, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Free Practice vs Computer (FireBot)", color = ContestPurple, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (filteredMatches.isEmpty()) {
                if (feedFilter != "Upcoming") {
                    item {
                        EmptyArenaState(
                            title = when {
                                formatFilter != "All" -> "No $formatFilter Tournament Slots Yet"
                                feedFilter == "Ongoing" -> "No Ongoing Ludo Matches"
                                else -> "No Ludo Results Yet"
                            },
                            subtitle = "Join a ₹5 – ₹1,000 table or scheduled Ludo tournament to track live boards and results here.",
                            useLightCard = true
                        )
                    }
                }
            } else {
                items(filteredMatches, key = { it.id }) { match ->
                    TournamentMatchCard(
                        match = match,
                        alreadyJoined = match.id in joinedIds,
                        myRegistration = myRegByMatch[match.id],
                        ludoBoardRoom = ludoBoardByMatchId[match.id],
                        currentUserId = currentUserId,
                        isBusy = isMatchBusy,
                        onJoinClick = { onJoinMatchClick(match) },
                        onViewMoreClick = { onViewMoreMatchClick(match) },
                        onPlayLudoClick = { reg -> onPlayLudoMatch(match, reg) }
                    )
                }
            }

            item {
                Surface(
                    color = ArenaSlateDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenBoardHub)
                        .testTag("ludo_practice_board_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "In-App 15×15 Playable Ludo Board",
                                style = MaterialTheme.typography.titleSmall,
                                color = CoinGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Room Code Tables, Pass & Play or Computer Bot",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Filled.Casino, contentDescription = null, tint = BlazeOrange)
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoQuickContestCard(
    entry: Long,
    prizePool: Long,
    waitingCount: Int,
    isBusy: Boolean,
    onEnterClick: () -> Unit
) {
    Surface(
        color = ArenaWhiteCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (waitingCount > 0) 1.5.dp else 1.dp,
            color = if (waitingCount > 0) LudoEntryGreen else ArenaLightBorder
        ),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ludo_quick_tier_$entry")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header: Player Count • 2 PLAYERS • 1 WINNER • TURBO ⚡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = "Players waiting",
                        tint = if (waitingCount > 0) LudoEntryGreen else ArenaInkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (waitingCount > 0) "$waitingCount Live" else "2",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (waitingCount > 0) LudoEntryGreen else ArenaInkDark,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "2 PLAYERS • 1 WINNER",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArenaInkMuted,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "TURBO",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaInkDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = WalletTeal.copy(alpha = 0.14f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, WalletTeal),
                        modifier = Modifier.size(19.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Instant match",
                                tint = WalletTeal,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ArenaLightBorder, thickness = 1.dp)

            // Card Body: PRIZE POOL pill • Clock badge • Green ENTRY button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "PRIZE POOL",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = ArenaLightBorder.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "₹$prizePool",
                                style = MaterialTheme.typography.titleLarge,
                                color = ArenaInkDark,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    color = ArenaLightSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, ArenaLightBorder),
                    modifier = Modifier.padding(top = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Instant matchmaking",
                            tint = CrimsonReject,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (waitingCount > 0) "Live Now" else "10s Match",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaInkDark,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "ENTRY",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        enabled = !isBusy,
                        onClick = onEnterClick,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LudoEntryGreen,
                            contentColor = ArenaWhiteCard
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "₹$entry",
                            style = MaterialTheme.typography.titleLarge,
                            color = ArenaWhiteCard,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LudoMatchmakingSearchStage(
    state: LudoMatchmakingState,
    isBusy: Boolean,
    onPlayBotNow: () -> Unit,
    onCancelSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = ArenaSlateDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, BlazeOrange.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = BlazeOrange.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = BlazeOrange,
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "${state.secondsRemaining}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = CoinGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = "Searching Live Opponent...",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Entry: ₹${state.entry}  •  1v1 Win Prize: ₹${state.prizePool}",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldWin,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                LinearProgressIndicator(
                    progress = { (state.secondsRemaining.coerceIn(0, 10)) / 10f },
                    color = BlazeOrange,
                    trackColor = ArenaObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )

                Text(
                    text = "If no live player joins in ${state.secondsRemaining}s, your ₹${state.entry} entry is safely refunded and a fair match vs Computer (FireBot) starts automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Button(
                    enabled = !isBusy,
                    onClick = onPlayBotNow,
                    colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange, contentColor = ArenaWhiteCard),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ludo_matchmaking_play_bot_now")
                ) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play vs Computer Now (Refund ₹${state.entry})", fontWeight = FontWeight.ExtraBold)
                }

                TextButton(
                    enabled = !isBusy,
                    onClick = onCancelSearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ludo_matchmaking_cancel_button")
                ) {
                    Text(
                        text = "Cancel & Refund ₹${state.entry}",
                        color = CrimsonReject,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
