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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.PRO_GUIDE_CATEGORIES
import com.example.data.model.ProGuide
import com.example.data.model.ProGuideOrder
import com.example.data.model.ProGuideSecret
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.StatusBadge
import com.example.ui.components.UpiQrPaymentCard
import com.example.ui.theme.ArenaHeaderNavy
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.ContestPurple
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProGuidesPromoBannerCard(
    guideCount: Int,
    unlockedCount: Int,
    pendingCount: Int,
    onOpenGuides: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, BlazeOrange.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenGuides)
            .testTag("open_pro_guides_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF2B1410),
                            ArenaSlateDark,
                            Color(0xFF1A1430)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(BlazeOrange.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = "Pro Headshot Sensitivity & HUD Guides",
                        tint = BlazeOrange,
                        modifier = Modifier.size(26.dp)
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
                        Text(
                            text = "PRO HEADSHOT & HUD PACK",
                            style = MaterialTheme.typography.titleSmall,
                            color = BlazeOrange,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (unlockedCount > 0) {
                            Surface(
                                color = EmeraldWin.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "$unlockedCount UNLOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldWin,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (pendingCount > 0) {
                            Surface(
                                color = CoinGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "PENDING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoinGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (guideCount > 0) {
                            "$guideCount Pro Packs • Exact Sensitivity, DPI & HUD Settings"
                        } else {
                            "Exact Headshot Sensitivity, DPI & 2/3/4-Finger HUD"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Pro Guides",
                    tint = BlazeOrange
                )
            }
        }
    }
}

@Composable
fun PlayerProGuidesScreen(
    settings: AppSettings,
    guides: List<ProGuide>,
    myOrders: List<ProGuideOrder>,
    unlockedGuideIds: Set<String>,
    loadedSecrets: Map<String, ProGuideSecret>,
    isBusy: Boolean,
    onRequestSecretLoad: (String) -> Unit,
    onSubmitOrder: (ProGuide, String, () -> Unit) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedCategory by rememberSaveable { mutableStateOf("ALL") }
    var guideToBuy by remember { mutableStateOf<ProGuide?>(null) }
    var guideToView by remember { mutableStateOf<ProGuide?>(null) }

    val filteredGuides = remember(guides, selectedCategory) {
        if (selectedCategory == "ALL") guides else guides.filter { it.deviceCategory == selectedCategory }
    }

    val pendingByGuideId = remember(myOrders) {
        myOrders.filter { it.status == "Pending" }.associateBy { it.guideId }
    }

    Scaffold(
        containerColor = ArenaObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = ArenaHeaderNavy,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pro_guides_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pro Headshot & HUD Guides",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "1-Tap Auto UPI • Instant Access After Approval",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf("ALL" to "All Packs") + PRO_GUIDE_CATEGORIES
                    items(chips, key = { it.first }) { (key, label) ->
                        val selected = selectedCategory == key
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = key },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BlazeOrange,
                                selectedLabelColor = ArenaObsidian,
                                containerColor = ArenaSlateDark,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ArenaSlateBorder,
                                selectedBorderColor = BlazeOrange
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("guide_filter_${key.lowercase()}")
                        )
                    }
                }
            }

            if (filteredGuides.isEmpty()) {
                item {
                    EmptyArenaState(
                        title = "No Pro Guides Yet",
                        subtitle = "Admin will publish Pro Sensitivity & HUD packs here shortly."
                    )
                }
            } else {
                items(filteredGuides, key = { it.id }) { guide ->
                    val isUnlocked = guide.id in unlockedGuideIds
                    val pendingOrder = pendingByGuideId[guide.id]
                    ProGuideCard(
                        guide = guide,
                        isUnlocked = isUnlocked,
                        isPending = pendingOrder != null,
                        onBuyClick = { guideToBuy = guide },
                        onViewClick = {
                            onRequestSecretLoad(guide.id)
                            guideToView = guide
                        }
                    )
                }
            }

            if (myOrders.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "My Guide Orders",
                        style = MaterialTheme.typography.titleSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                items(myOrders, key = { it.id }) { ord ->
                    Surface(
                        color = ArenaSlateDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = ord.guideTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "₹${ord.price} • Ref: ${ord.utr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextSecondary
                                )
                                if (ord.adminNote.isNotBlank()) {
                                    Text(
                                        text = ord.adminNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ord.status == "Rejected") BlazeOrange else EmeraldWin
                                    )
                                }
                            }
                            StatusBadge(status = ord.status)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    guideToBuy?.let { guide ->
        ProGuideCheckoutDialog(
            guide = guide,
            settings = settings,
            isBusy = isBusy,
            onDismiss = { guideToBuy = null },
            onFeedback = onFeedback,
            onAutoPaid = { ref ->
                onSubmitOrder(guide, ref) {
                    guideToBuy = null
                }
            }
        )
    }

    guideToView?.let { guide ->
        LaunchedEffect(guide.id) {
            onRequestSecretLoad(guide.id)
        }
        ProGuideUnlockedDialog(
            guide = guide,
            secret = loadedSecrets[guide.id],
            onDismiss = { guideToView = null },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun ProGuideCard(
    guide: ProGuide,
    isUnlocked: Boolean,
    isPending: Boolean,
    onBuyClick: () -> Unit,
    onViewClick: () -> Unit
) {
    val (catIcon, catColor, catLabel) = guideCategoryVisual(guide.deviceCategory)
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.2.dp,
            color = when {
                isUnlocked -> EmeraldWin.copy(alpha = 0.75f)
                isPending -> CoinGold.copy(alpha = 0.6f)
                else -> catColor.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_guide_card_${guide.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = catLabel,
                        tint = catColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = guide.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (guide.badge.isNotBlank()) {
                            Surface(
                                color = CoinGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = guide.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoinGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "$catLabel • ${guide.soldCount} players unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                if (isUnlocked) {
                    Icon(
                        imageVector = Icons.Filled.LockOpen,
                        contentDescription = "Unlocked",
                        tint = EmeraldWin
                    )
                } else {
                    Text(
                        text = "₹${guide.price}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = CoinGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (guide.shortPreview.isNotBlank()) {
                Text(
                    text = guide.shortPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Locked teaser row
            if (!isUnlocked) {
                Surface(
                    color = ArenaSlateSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = CoinGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "General • Red Dot • 2x/4x • DPI • Fire Button • Pro Tips",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when {
                isUnlocked -> {
                    Button(
                        onClick = onViewClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldWin,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_unlocked_guide_${guide.id}")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Full Sensitivity & HUD", fontWeight = FontWeight.ExtraBold)
                    }
                }
                isPending -> {
                    Surface(
                        color = CoinGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Payment sent! Waiting for Admin approval to unlock...",
                            style = MaterialTheme.typography.labelMedium,
                            color = CoinGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = onBuyClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlazeOrange,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("buy_pro_guide_${guide.id}")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock Now — ₹${guide.price}", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProGuideCheckoutDialog(
    guide: ProGuide,
    settings: AppSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onAutoPaid: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Unlock ${guide.title}",
                    color = CoinGold,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "₹${guide.price} • Lifetime Unlock • 1-Tap Auto UPI",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pay once via PhonePe / GPay / Paytm. No UTR entry needed — your unlock request goes to Admin automatically after payment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                UpiQrPaymentCard(
                    upiId = settings.upiId,
                    upiName = settings.upiName,
                    amount = guide.price,
                    onFeedback = onFeedback,
                    showQrSection = false,
                    compactButtonOnly = true,
                    buttonContainerColor = EmeraldWin,
                    buttonContentColor = ArenaObsidian,
                    buttonTestTag = "guide_open_upi_button",
                    payButtonLabel = "Pay ₹${guide.price} via PhonePe / GPay / Paytm",
                    compactCaption = "1-Tap Auto Payment • Unlocks after Admin verifies UPI",
                    isBusy = isBusy,
                    prefsKeyPrefix = "guide_${guide.id}",
                    transactionNotePrefix = "Guide ${guide.title}".take(28),
                    onAutoSubmitUpiDeposit = { _, capturedRef ->
                        val cleanRef = capturedRef.filter { it.isLetterOrDigit() }.uppercase().take(24)
                        if (cleanRef.length >= 10) {
                            onAutoPaid(cleanRef)
                        }
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun ProGuideUnlockedDialog(
    guide: ProGuide,
    secret: ProGuideSecret?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSlateDark,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = null, tint = EmeraldWin)
                Text(
                    text = guide.title,
                    color = EmeraldWin,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            if (secret == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    CircularProgressIndicator(color = BlazeOrange)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensitivityMeterRow("General", secret.generalSens, BlazeOrange)
                    SensitivityMeterRow("Red Dot", secret.redDot, CoinGold)
                    SensitivityMeterRow("2x Scope", secret.scope2x, EmeraldWin)
                    SensitivityMeterRow("4x Scope", secret.scope4x, ContestPurple)
                    SensitivityMeterRow("Sniper Scope", secret.sniperScope, BlazeOrange)
                    SensitivityMeterRow("Free Look", secret.freeLook, TextSecondary)

                    HorizontalDivider(color = ArenaSlateBorder)

                    GuideInfoLine("DPI & Pointer", secret.dpiText)
                    GuideInfoLine("Fire Button", secret.fireButtonSize)
                    GuideInfoLine("HUD Layout", secret.hudType)

                    HorizontalDivider(color = ArenaSlateBorder)

                    Text(
                        text = "PRO HEADSHOT TIPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = secret.tips,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )

                    Button(
                        onClick = {
                            val formatted = buildString {
                                appendLine("${guide.title} (Firebattle Pro)")
                                appendLine("General: ${secret.generalSens} | Red Dot: ${secret.redDot}")
                                appendLine("2x: ${secret.scope2x} | 4x: ${secret.scope4x} | Sniper: ${secret.sniperScope} | Free Look: ${secret.freeLook}")
                                appendLine("DPI: ${secret.dpiText}")
                                appendLine("Fire Button: ${secret.fireButtonSize}")
                                appendLine("HUD: ${secret.hudType}")
                                appendLine("Tips:\n${secret.tips}")
                            }
                            clipboard.setText(AnnotatedString(formatted))
                            onFeedback("Copied all Pro Sensitivity settings!")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoinGold,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("copy_pro_guide_settings")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy All Settings", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Done", color = EmeraldWin, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SensitivityMeterRow(
    label: String,
    value: Long,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(
                text = "$value / 200",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        }
        LinearProgressIndicator(
            progress = { (value.coerceIn(0L, 200L) / 200f) },
            color = accent,
            trackColor = ArenaSlateSurface,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun GuideInfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = CoinGold,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

internal fun guideCategoryVisual(category: String): Triple<ImageVector, Color, String> = when (category) {
    "MID_HIGH" -> Triple(Icons.Filled.Speed, EmeraldWin, "6–12GB / 90FPS")
    "HUD_PRO" -> Triple(Icons.Filled.TouchApp, ContestPurple, "Pro HUD")
    "ONE_TAP" -> Triple(Icons.Filled.GpsFixed, BlazeOrange, "One-Tap")
    else -> Triple(Icons.Filled.PhoneAndroid, CoinGold, "2–4GB RAM")
}
