package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.STORE_CATEGORIES
import com.example.data.model.StoreItem
import com.example.data.model.StoreOrder
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminStoreOrdersCard(
    orders: List<StoreOrder>,
    isBusy: Boolean,
    onDeliverOrder: (order: StoreOrder, deliveryCode: String, note: String, onSuccess: () -> Unit) -> Unit,
    onRejectOrder: (orderId: String, reason: String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var deliverTarget by remember { mutableStateOf<StoreOrder?>(null) }
    var rejectTarget by remember { mutableStateOf<StoreOrder?>(null) }

    val pendingCount = remember(orders) { orders.count { it.status == "Pending" } }
    val deliveredSales = remember(orders) {
        orders.filter { it.status == "Delivered" }.sumOf { it.price }
    }

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (pendingCount > 0) CoinGold.copy(alpha = 0.75f) else ArenaSlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_store_orders_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Diamond,
                        contentDescription = null,
                        tint = CoinGold
                    )
                    Text(
                        text = "Diamond & Redeem Orders",
                        style = MaterialTheme.typography.titleMedium,
                        color = CoinGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Sales: ₹$deliveredSales",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldWin,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (pendingCount > 0) {
                Text(
                    text = "$pendingCount pending order(s) waiting for UPI verification & code delivery.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlazeOrange,
                    fontWeight = FontWeight.Bold
                )
            }

            if (orders.isEmpty()) {
                Text(
                    text = "No store orders yet. Add popular packs in Settings tab so players can order!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                orders.take(20).forEach { order ->
                    Surface(
                        color = ArenaSlateSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${order.itemTitle} • ₹${order.price}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${order.ign} • +91 ${order.phone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "Deliver To: ${order.targetInfo}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = CoinGold
                                    )
                                    Text(
                                        text = "UTR: ${order.utr} • ${formatTimestampShort(order.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextSecondary
                                    )
                                }
                                StatusBadge(status = order.status)
                            }

                            if (order.status == "Pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(order.targetInfo))
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy UID / Contact",
                                            tint = CoinGold
                                        )
                                    }
                                    Button(
                                        onClick = { deliverTarget = order },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldWin,
                                            contentColor = ArenaObsidian
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_store_deliver_${order.id}")
                                    ) {
                                        Text("Deliver", fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = { rejectTarget = order },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonReject,
                                            contentColor = TextPrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_store_reject_${order.id}")
                                    ) {
                                        Text("Reject", fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (order.deliveryCode.isNotBlank()) {
                                Text(
                                    text = "Delivered: ${order.deliveryCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldWin
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deliverTarget?.let { order ->
        var code by rememberSaveable(order.id) {
            mutableStateOf(if (order.category == "REDEEM_CODE") "" else "Diamonds Sent to UID ✓")
        }
        var note by rememberSaveable(order.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deliverTarget = null },
            containerColor = ArenaSlateDark,
            title = {
                Text(
                    text = "Deliver ${order.itemTitle}",
                    color = EmeraldWin,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Send to: ${order.targetInfo}\nVerify UTR: ${order.utr} (₹${order.price})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.take(120) },
                        label = {
                            Text(if (order.category == "REDEEM_CODE") "Paste Redeem Code" else "Confirmation Note")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(120) },
                        label = { Text("Optional Admin Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeliverOrder(order, code, note) { deliverTarget = null }
                    },
                    enabled = !isBusy && code.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldWin,
                        contentColor = ArenaObsidian
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Mark Delivered", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deliverTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    rejectTarget?.let { order ->
        var reason by rememberSaveable(order.id) { mutableStateOf("UPI payment not received") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            containerColor = ArenaSlateDark,
            title = {
                Text("Reject Order?", color = CrimsonReject, fontWeight = FontWeight.Bold)
            },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(120) },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectOrder(order.id, reason)
                        rejectTarget = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonReject,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reject", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { rejectTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun AdminStoreItemsCard(
    items: List<StoreItem>,
    isBusy: Boolean,
    onSeedStarterPacks: () -> Unit,
    onCreateItem: (
        title: String,
        category: String,
        gameOrPlatform: String,
        priceText: String,
        badge: String,
        deliveryNote: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleItemActive: (StoreItem) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("DIAMOND") }
    var gameOrPlatform by rememberSaveable { mutableStateOf("Free Fire MAX") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var badge by rememberSaveable { mutableStateOf("HOT") }
    var deliveryNote by rememberSaveable { mutableStateOf("Delivered in 10–30 min") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoinGold,
        unfocusedBorderColor = ArenaSlateBorder,
        focusedContainerColor = ArenaSlateSurface,
        unfocusedContainerColor = ArenaSlateSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_store_items_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Diamond & Redeem Store Packs",
                    style = MaterialTheme.typography.titleMedium,
                    color = CoinGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${items.size} Packs",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldWin,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onSeedStarterPacks,
                enabled = !isBusy,
                border = BorderStroke(1.dp, EmeraldWin),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_seed_store_packs_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = EmeraldWin
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("1-Tap Add 6 Popular Packs (FF + Redeem + UC)", color = EmeraldWin, fontWeight = FontWeight.Bold)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(STORE_CATEGORIES) { (key, label) ->
                    FilterChip(
                        selected = category == key,
                        onClick = {
                            category = key
                            gameOrPlatform = when (key) {
                                "REDEEM_CODE" -> "Google Play"
                                "UC" -> "BGMI"
                                else -> "Free Fire MAX"
                            }
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoinGold,
                            selectedLabelColor = ArenaObsidian,
                            containerColor = ArenaSlateSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Pack Title (e.g. 100 Diamonds)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Price ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gameOrPlatform,
                    onValueChange = { gameOrPlatform = it.take(40) },
                    label = { Text("Game / Platform") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it.take(20) },
                    label = { Text("Badge") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.65f)
                )
            }

            OutlinedTextField(
                value = deliveryNote,
                onValueChange = { deliveryNote = it.take(100) },
                label = { Text("Delivery Note") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onCreateItem(title, category, gameOrPlatform, priceText, badge, deliveryNote) {
                        title = ""
                        priceText = ""
                    }
                },
                enabled = !isBusy && title.trim().length >= 2 && priceText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoinGold,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_add_store_pack_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Store Pack", fontWeight = FontWeight.ExtraBold)
            }

            if (items.isNotEmpty()) {
                HorizontalDivider(color = ArenaSlateBorder, thickness = 1.dp)
                items.forEach { item ->
                    Surface(
                        color = ArenaSlateSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.title} • ₹${item.price}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.gameOrPlatform} • Sold: ${item.soldCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = item.active,
                                onCheckedChange = { onToggleItemActive(item) },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldWin)
                            )
                            IconButton(
                                onClick = { onDeleteItem(item.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete Pack",
                                    tint = CrimsonReject
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
