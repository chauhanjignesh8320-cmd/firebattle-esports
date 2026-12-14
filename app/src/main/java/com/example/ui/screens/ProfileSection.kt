package com.example.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.MatchRegistration
import com.example.data.model.TournamentMatch
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.ArenaHeaderNavy
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaInkMuted
import com.example.ui.theme.ArenaLightBorder
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val ProfileLightBg = Color(0xFFEEF2F6)
private val ProfileTealIcon = Color(0xFF0284C7)
private val ProfileLabelInk = Color(0xFF475569)
private val ProfileChevronInk = Color(0xFF94A3B8)
private val ProfileVerifiedGreen = Color(0xFF16A34A)
private val ProfileAvatarGold = Color(0xFFFBBF24)

private enum class ProfileDialogType {
    MY_PROFILE,
    MY_STATISTICS,
    TOP_PLAYERS,
    CONTACT_SUPPORT,
    FAQ,
    ABOUT_US,
    PRIVACY_POLICY,
    TERMS_CONDITIONS
}

@Composable
fun ProfileSection(
    profile: UserProfile,
    joinedMatchesCount: Int,
    settingsState: UiState<AppSettings>,
    isBusy: Boolean,
    onUpdateProfile: (ign: String, gameUid: String, phone: String, onSuccess: () -> Unit) -> Unit,
    onCopyFeedback: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    completedMatches: List<TournamentMatch> = emptyList(),
    myRegistrations: List<MatchRegistration> = emptyList(),
    onOpenWallet: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenAlerts: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings = (settingsState as? UiState.Success)?.data ?: AppSettings()
    val prefs = remember(context) {
        context.getSharedPreferences("firebattle_prefs", Context.MODE_PRIVATE)
    }

    var activeDialog by rememberSaveable { mutableStateOf<ProfileDialogType?>(null) }
    var importantNoticeEnabled by rememberSaveable {
        mutableStateOf(prefs.getBoolean("important_notice_enabled", true))
    }

    val totalKills = remember(myRegistrations) { myRegistrations.sumOf { it.kills } }
    val totalWon = remember(myRegistrations) { myRegistrations.sumOf { it.prizeWon } }
    val matchesDisplay = maxOf(joinedMatchesCount, myRegistrations.size)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ProfileLightBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Navy Curved Top Band + Overlapping Circular Avatar + Name + Verified Badge
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(ArenaHeaderNavy)
                    )
                    Surface(
                        color = ProfileAvatarGold,
                        shape = CircleShape,
                        border = BorderStroke(3.dp, ArenaHeaderNavy),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(84.dp)
                            .align(Alignment.BottomCenter)
                            .testTag("profile_header_card")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Player Avatar",
                                tint = ProfileTealIcon,
                                modifier = Modifier.size(50.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = profile.ign.ifBlank { "Firebattle Player" },
                    style = MaterialTheme.typography.titleLarge,
                    color = ArenaInkDark,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Verified Player",
                    style = MaterialTheme.typography.titleSmall,
                    color = ProfileVerifiedGreen,
                    fontWeight = FontWeight.Bold
                )
                if (profile.isVipActive()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = CoinGold,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ArenaHeaderNavy),
                        modifier = Modifier.testTag("profile_vip_badge")
                    ) {
                        Text(
                            text = "👑 PRO VIP MEMBER • ${profile.vipDaysRemaining()}d left",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArenaHeaderNavy,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // 3-Column Stats Summary Card
        item {
            Surface(
                color = ArenaWhiteCard,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileSummaryMetric(
                        value = matchesDisplay.toString(),
                        label = "Matches Played",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = ArenaLightBorder,
                        modifier = Modifier.height(44.dp)
                    )
                    ProfileSummaryMetric(
                        value = totalKills.toString(),
                        label = "Total Kills",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = ArenaLightBorder,
                        modifier = Modifier.height(44.dp)
                    )
                    ProfileSummaryMetric(
                        value = "$totalWon",
                        label = "Prize Won",
                        showCoinIcon = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Menu Items
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.AccountCircle,
                label = "My Profile",
                testTag = "profile_menu_my_profile",
                onClick = { activeDialog = ProfileDialogType.MY_PROFILE }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.AccountBalanceWallet,
                label = "My Wallet",
                testTag = "profile_menu_my_wallet",
                onClick = onOpenWallet
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.BarChart,
                label = "My Statistics",
                testTag = "profile_menu_statistics",
                onClick = { activeDialog = ProfileDialogType.MY_STATISTICS }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.EmojiEvents,
                label = "Top Players",
                testTag = "profile_menu_top_players",
                onClick = { activeDialog = ProfileDialogType.TOP_PLAYERS }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.Notifications,
                label = "Notifications",
                testTag = "profile_menu_notifications",
                onClick = onOpenAlerts
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.HeadsetMic,
                label = "Contact Us",
                testTag = "profile_menu_contact_us",
                onClick = { activeDialog = ProfileDialogType.CONTACT_SUPPORT }
            )
        }
        item {
            Surface(
                color = ArenaWhiteCard,
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        importantNoticeEnabled = !importantNoticeEnabled
                        prefs.edit().putBoolean("important_notice_enabled", importantNoticeEnabled).apply()
                        onCopyFeedback(
                            if (importantNoticeEnabled) "Important match notices enabled" else "Important match notices muted"
                        )
                    }
                    .testTag("profile_menu_important_notice")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = ProfileTealIcon,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Importance Notice",
                        style = MaterialTheme.typography.titleMedium,
                        color = ProfileLabelInk,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = importantNoticeEnabled,
                        onCheckedChange = { checked ->
                            importantNoticeEnabled = checked
                            prefs.edit().putBoolean("important_notice_enabled", checked).apply()
                            onCopyFeedback(
                                if (checked) "Important match notices enabled" else "Important match notices muted"
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ProfileTealIcon,
                            checkedTrackColor = ProfileTealIcon.copy(alpha = 0.35f)
                        )
                    )
                }
            }
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.AutoMirrored.Filled.Help,
                label = "FAQ",
                testTag = "profile_menu_faq",
                onClick = { activeDialog = ProfileDialogType.FAQ }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.Info,
                label = "About Us",
                testTag = "profile_menu_about_us",
                onClick = { activeDialog = ProfileDialogType.ABOUT_US }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.Lock,
                label = "Privacy Policy",
                testTag = "profile_menu_privacy",
                onClick = { activeDialog = ProfileDialogType.PRIVACY_POLICY }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.VerifiedUser,
                label = "Terms & Conditions",
                testTag = "profile_menu_terms",
                onClick = { activeDialog = ProfileDialogType.TERMS_CONDITIONS }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.Share,
                label = "Share App",
                testTag = "profile_menu_share_app",
                onClick = {
                    val refCode = profile.referralCode.trim()
                    val inviteUrl = if (refCode.isNotBlank()) {
                        "https://firebattle-esports-k62s.vercel.app/?ref=$refCode"
                    } else {
                        "https://firebattle-esports-k62s.vercel.app"
                    }
                    val shareBody = "Join me on FIRE BETAL Esports Tournaments! Download & join using my invite link: $inviteUrl"
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Join FIRE BETAL Tournaments")
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share FIRE BETAL"))
                    }
                }
            )
        }
        item {
            ProfileMenuItemCard(
                icon = Icons.Filled.PowerSettingsNew,
                label = "Logout",
                testTag = "profile_logout_button",
                onClick = onLogout
            )
        }

        item {
            Text(
                text = "App Version : v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = ProfileLabelInk,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp)
            )
        }
    }

    when (activeDialog) {
        ProfileDialogType.MY_PROFILE -> {
            MyProfileDetailsDialog(
                profile = profile,
                isBusy = isBusy,
                onUpdateProfile = { ign, uid, phone ->
                    onUpdateProfile(ign, uid, phone) {
                        activeDialog = null
                    }
                },
                onCopyFeedback = onCopyFeedback,
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.MY_STATISTICS -> {
            MyStatisticsDialog(
                profile = profile,
                matchesPlayed = matchesDisplay,
                totalKills = totalKills,
                totalWon = totalWon,
                onOpenHistory = {
                    activeDialog = null
                    onOpenHistory()
                },
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.TOP_PLAYERS -> {
            TopPlayersDialog(
                profile = profile,
                completedMatches = completedMatches,
                myRegistrations = myRegistrations,
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.CONTACT_SUPPORT -> {
            FireBetalSupportDialog(
                onCopyFeedback = onCopyFeedback,
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.FAQ -> {
            ProfileInfoDialog(
                title = "Frequently Asked Questions",
                body = "1. How do I join a match?\nAdd balance in My Wallet, select a tournament, pick your open slot, and confirm your IGN & Game UID.\n\n" +
                    "2. When will I receive Room ID & Password?\nRoom ID & Password appear in Notifications and on your match card 10 minutes before match time.\n\n" +
                    "3. How fast are Withdrawals?\nMinimum withdrawal is ₹${settings.minWithdrawal}. Verified payouts are settled directly to your UPI ID.",
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.ABOUT_US -> {
            ProfileInfoDialog(
                title = "About FIRE BETAL",
                body = "FIRE BETAL is a competitive mobile esports tournament arena built for BGMI, Free Fire MAX, Clash Squad, and Lone Wolf players.\n\n" +
                    "Book verified match slots, track kill & win rewards transparently, and play fair skill contests with instant wallet settlement.",
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.PRIVACY_POLICY -> {
            ProfileInfoDialog(
                title = "Privacy Policy",
                body = "• We collect only your Google sign-in ID, In-Game Name (IGN), Game UID, and payout/contact details needed to run tournament rooms and wallet settlements.\n\n" +
                    "• Your personal account credentials are never shared with third-party advertisers.\n\n" +
                    "• For privacy or account deletion requests, reach out via FIRE BETAL Support.",
                onDismiss = { activeDialog = null }
            )
        }

        ProfileDialogType.TERMS_CONDITIONS -> {
            ProfileInfoDialog(
                title = "Terms & Conditions",
                body = "• Fair Play Policy: Cheating, hacks, teaming in Solo, or emulator spoofing leads to immediate disqualification and prize forfeiture.\n\n" +
                    "• Correct IGN & UID: Always enter your exact in-game ID before joining. Wrong IDs cannot be verified for kill/win payouts.\n\n" +
                    "• Forfeits & No-Show: Missing match room timing or sitting in a wrong slot counts as a forfeit.",
                onDismiss = { activeDialog = null }
            )
        }

        null -> Unit
    }
}

@Composable
private fun ProfileSummaryMetric(
    value: String,
    label: String,
    showCoinIcon: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showCoinIcon) {
                Surface(
                    color = CoinGold,
                    shape = CircleShape,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "C",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = ProfileTealIcon,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ProfileLabelInk,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMenuItemCard(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = ArenaWhiteCard,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ProfileTealIcon,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = ProfileLabelInk,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ProfileChevronInk,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun MyProfileDetailsDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onUpdateProfile: (String, String, String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var ign by rememberSaveable(profile.ign) { mutableStateOf(profile.ign) }
    var gameUid by rememberSaveable(profile.gameUid) { mutableStateOf(profile.gameUid) }
    var phone by rememberSaveable(profile.phone) { mutableStateOf(profile.phone) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BlazeOrange,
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
                text = stringResource(R.string.profile_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (profile.email.isNotBlank()) {
                    Text(
                        text = "${profile.email} • Joined ${formatTimestampShort(profile.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                // Copyable UID & Referral Card
                Surface(
                    color = ArenaObsidian,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Game UID", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = profile.gameUid.ifBlank { "-" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (profile.gameUid.isNotBlank()) {
                                        clipboard.setText(AnnotatedString(profile.gameUid))
                                        onCopyFeedback("Game UID copied!")
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_copy_uid_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UID", tint = BlazeOrange)
                            }
                        }

                        HorizontalDivider(color = ArenaSlateBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = null,
                                    tint = EmeraldWin,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("My Referral Code", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = profile.referralCode.ifBlank { "GENERATING..." },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = EmeraldWin,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (profile.referralCode.isNotBlank()) {
                                        clipboard.setText(AnnotatedString(profile.referralCode))
                                        onCopyFeedback("Referral code ${profile.referralCode} copied!")
                                    }
                                },
                                enabled = profile.referralCode.isNotBlank(),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_copy_referral_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Referral Code", tint = EmeraldWin)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it.take(30); localError = null },
                    label = { Text("In-Game Name (IGN)") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = BlazeOrange) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_tab_ign_input")
                )

                OutlinedTextField(
                    value = gameUid,
                    onValueChange = { gameUid = it.take(30); localError = null },
                    label = { Text("Game UID (Free Fire MAX / BGMI)") },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = BlazeOrange) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_tab_uid_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { input ->
                        phone = input.filter { it.isDigit() }.take(10)
                        localError = null
                    },
                    label = { Text("10-Digit Mobile Number") },
                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = BlazeOrange) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_tab_phone_input")
                )

                if (localError != null) {
                    ErrorBannerCard(message = localError!!)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val cleanIgn = ign.trim()
                    val cleanUid = gameUid.trim()
                    val cleanPhone = phone.trim()
                    when {
                        cleanIgn.length < 2 -> localError = "IGN must be at least 2 characters."
                        cleanUid.length < 3 -> localError = "Game UID must be at least 3 characters."
                        cleanPhone.length != 10 -> localError = "Enter a valid 10-digit mobile number."
                        else -> onUpdateProfile(cleanIgn, cleanUid, cleanPhone)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ArenaObsidian),
                modifier = Modifier.testTag("profile_tab_save_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ArenaObsidian, strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.profile_save_changes), fontWeight = FontWeight.Bold)
                }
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
private fun MyStatisticsDialog(
    profile: UserProfile,
    matchesPlayed: Int,
    totalKills: Long,
    totalWon: Long,
    onOpenHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.BarChart, contentDescription = null, tint = ProfileTealIcon)
                Text("My Statistics", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatRowTile("Player IGN", profile.ign.ifBlank { "-" }, TextPrimary)
                StatRowTile("Matches Played", matchesPlayed.toString(), BlazeOrange)
                StatRowTile("Total Kills", totalKills.toString(), ProfileTealIcon)
                StatRowTile("Total Prize Won", "₹$totalWon", EmeraldWin)
                StatRowTile("Current Wallet Balance", "₹${profile.wallet}", EmeraldWin)
                StatRowTile("Friends Referred", profile.referralCount.toString(), CoinGold)
                if (profile.isVipActive() || profile.vipPassCount > 0L) {
                    StatRowTile(
                        label = "PRO VIP Battle Pass",
                        value = if (profile.isVipActive()) {
                            "ACTIVE (${profile.vipDaysRemaining()}d left)"
                        } else {
                            "Expired (${profile.vipPassCount} owned)"
                        },
                        valueColor = if (profile.isVipActive()) EmeraldWin else CoinGold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenHistory,
                colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange, contentColor = ArenaWhiteCard)
            ) {
                Text("View History", fontWeight = FontWeight.Bold)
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
private fun StatRowTile(
    label: String,
    value: String,
    valueColor: Color
) {
    Surface(
        color = ArenaObsidian,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ProfileInfoDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange, contentColor = ArenaWhiteCard)
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        }
    )
}
