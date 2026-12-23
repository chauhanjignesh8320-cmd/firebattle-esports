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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.StoreItem
import com.example.data.model.StoreOrder
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.StatusBadge
import com.example.ui.components.UpiQrPaymentCard
import com.example.ui.components.formatTimestampShort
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
fun StorePromoBannerCard(
    itemCount: Int,
    pendingOrdersCount: Int,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, CoinGold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenStore)
            .testTag("open_diamond_store_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF1F1633),
                            ArenaSlateDark,
                            Color(0xFF0E2922)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(CoinGold.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Diamond,
                        contentDescription = "Diamond & Redeem Store",
                        tint = CoinGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Diamond & Redeem Store",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = EmeraldWin.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (pendingOrdersCount > 0) "$pendingOrdersCount PENDING" else "FAST",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (itemCount > 0) {
                            "$itemCount packs live • Free Fire Diamonds, Memberships & Redeem Codes"
                        } else {
                            "Free Fire Diamonds, BGMI UC & Google Play Redeem Codes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Store",
                    tint = CoinGold
                )
            }
        }
    }
}

@Composable
fun PlayerStoreScreen(
    profile: UserProfile,
    settings: AppSettings,
    storeItems: List<StoreItem>,
    myOrders: List<StoreOrder>,
    isBusy: Boolean,
    onSubmitOrder: (StoreItem, String, String, () -> Unit) -> Unit,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedItemForBuy by remember { mutableStateOf<StoreItem?>(null) }

    val filteredItems = remember(storeItems, selectedFilter) {
        if (selectedFilter == "ALL") storeItems
        else storeItems.filter { it.category == selectedFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenaObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = ArenaHeaderNavy, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("store_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Diamond & Redeem Store",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Direct UPI • Verified Fast Delivery",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin
                        )
                    }
                    Surface(
                        color = CoinGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                tint = CoinGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${myOrders.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoinGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = ArenaSlateDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = EmeraldWin,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Pay exact pack price via UPI, enter your Game UID & 12-digit UTR. Redeem codes appear directly in My Orders below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val chips = listOf(
                        "ALL" to "All Packs",
                        "DIAMOND" to "Diamonds",
                        "REDEEM_CODE" to "Redeem Code",
                        "MEMBERSHIP" to "Membership",
                        "UC" to "BGMI UC"
                    )
                    items(chips) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoinGold,
                                selectedLabelColor = ArenaObsidian,
                                containerColor = ArenaSlateDark,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    EmptyArenaState(
                        title = "No Packs Available",
                        subtitle = "Admin is updating Diamond & Redeem Code packs. Check back shortly!"
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    StorePackCard(
                        item = item,
                        onBuyClick = { selectedItemForBuy = item }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "My Store Orders (${myOrders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = CoinGold,
                    fontWeight = FontWeight.Bold
                )
            }

            if (myOrders.isEmpty()) {
                item {
                    Surface(
                        color = ArenaSlateDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No orders placed yet. Buy any pack above to see your live status & redeem code here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(myOrders, key = { it.id }) { order ->
                    PlayerStoreOrderCard(
                        order = order,
                        onFeedback = onFeedback
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    selectedItemForBuy?.let { item ->
        StoreCheckoutDialog(
            item = item,
            profile = profile,
            settings = settings,
            isBusy = isBusy,
            onDismiss = { selectedItemForBuy = null },
            onFeedback = onFeedback,
            onSubmit = { targetInfo, utr ->
                onSubmitOrder(item, targetInfo, utr) {
                    selectedItemForBuy = null
                }
            }
        )
    }
}

@Composable
private fun StorePackCard(
    item: StoreItem,
    onBuyClick: () -> Unit
) {
    val (icon, accent) = storeCategoryVisual(item.category)
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_pack_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.title,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.gameOrPlatform,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.badge.isNotBlank()) {
                        Surface(
                            color = accent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = item.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.deliveryNote.ifBlank { "Delivered in 10–30 min" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onBuyClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoinGold,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("store_buy_button_${item.id}")
            ) {
                Text(
                    text = "₹${item.price}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun PlayerStoreOrderCard(
    order: StoreOrder,
    onFeedback: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            when (order.status) {
                "Delivered" -> EmeraldWin.copy(alpha = 0.65f)
                "Rejected" -> BlazeOrange.copy(alpha = 0.55f)
                else -> ArenaSlateBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_store_order_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.itemTitle} • ₹${order.price}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "ID/Info: ${order.targetInfo} • UTR: ${order.utr}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimestampShort(order.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                StatusBadge(status = order.status)
            }

            if (order.status == "Delivered" && order.deliveryCode.isNotBlank()) {
                Surface(
                    color = EmeraldWin.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DELIVERY CODE / STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = order.deliveryCode,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(order.deliveryCode))
                                onFeedback("Copied: ${order.deliveryCode}")
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Delivery Code",
                                tint = EmeraldWin
                            )
                        }
                    }
                }
            }

            if (order.adminNote.isNotBlank()) {
                Text(
                    text = "Admin Note: ${order.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (order.status == "Rejected") BlazeOrange else CoinGold
                )
            }
        }
    }
}

@Composable
private fun StoreCheckoutDialog(
    item: StoreItem,
    profile: UserProfile,
    settings: AppSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onSubmit: (targetInfo: String, utr: String) -> Unit
) {
    val isRedeem = item.category == "REDEEM_CODE"
    var targetInfo by rememberSaveable(item.id) {
        mutableStateOf(if (isRedeem) profile.phone else profile.gameUid)
    }
    var utr by rememberSaveable(item.id) { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoinGold,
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Buy ${item.title}",
                    color = CoinGold,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${item.gameOrPlatform} • Pay ₹${item.price} via UPI",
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UpiQrPaymentCard(
                    upiId = settings.upiId,
                    upiName = settings.upiName,
                    amount = item.price,
                    onFeedback = onFeedback,
                    showQrSection = true,
                    buttonContainerColor = EmeraldWin,
                    buttonContentColor = ArenaObsidian,
                    buttonTestTag = "store_open_upi_button",
                    isBusy = isBusy,
                    prefsKeyPrefix = "store_${item.id}",
                    transactionNotePrefix = "Store ${item.title}".take(28),
                    onUpiRefCaptured = { refId ->
                        if (refId.isNotBlank()) utr = refId.filter { it.isLetterOrDigit() }.uppercase().take(24)
                    }
                )

                OutlinedTextField(
                    value = targetInfo,
                    onValueChange = { targetInfo = it.take(80) },
                    label = {
                        Text(if (isRedeem) "WhatsApp No. or Email" else "Game Player UID")
                    },
                    placeholder = {
                        Text(if (isRedeem) "e.g. 9876543210" else "e.g. 1234567890")
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("store_target_input")
                )

                OutlinedTextField(
                    value = utr,
                    onValueChange = { utr = it.filter { ch -> ch.isLetterOrDigit() }.uppercase().take(24) },
                    label = { Text("12-Digit UPI UTR / Ref ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("store_utr_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(targetInfo, utr) },
                enabled = !isBusy && targetInfo.trim().length >= 3 && utr.trim().length >= 10,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoinGold,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("store_confirm_order_button")
            ) {
                Text(if (isBusy) "Submitting..." else "Submit Order", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

internal fun storeCategoryVisual(category: String): Pair<ImageVector, Color> = when (category) {
    "REDEEM_CODE" -> Icons.Filled.CardGiftcard to EmeraldWin
    "MEMBERSHIP" -> Icons.Filled.Verified to CoinGold
    "UC" -> Icons.Filled.SportsEsports to BlazeOrange
    else -> Icons.Filled.Diamond to ContestPurple
}
