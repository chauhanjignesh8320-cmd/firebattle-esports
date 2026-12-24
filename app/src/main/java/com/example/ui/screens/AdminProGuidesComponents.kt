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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PRO_GUIDE_CATEGORIES
import com.example.data.model.ProGuide
import com.example.data.model.ProGuideOrder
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
fun AdminProGuideOrdersCard(
    orders: List<ProGuideOrder>,
    isBusy: Boolean,
    onApproveOrder: (ProGuideOrder) -> Unit,
    onRejectOrder: (String, String) -> Unit
) {
    val pendingCount = remember(orders) { orders.count { it.status == "Pending" } }
    val approvedSales = remember(orders) { orders.filter { it.status == "Approved" }.sumOf { it.price } }

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (pendingCount > 0) BlazeOrange.copy(alpha = 0.75f) else ArenaSlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_pro_guide_orders_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = BlazeOrange)
                    Column {
                        Text(
                            text = "Pro Guide Unlocks",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$pendingCount pending • ₹$approvedSales pure profit",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (pendingCount > 0) {
                    Surface(
                        color = BlazeOrange.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$pendingCount NEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = BlazeOrange,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (orders.isEmpty()) {
                Text(
                    text = "1-tap auto UPI guide unlock requests will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                orders.take(25).forEach { ord ->
                    Surface(
                        color = ArenaSlateSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ord.guideTitle} (₹${ord.price})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${ord.ign} • ${ord.phone} • Ref: ${ord.utr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatTimestampShort(ord.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                StatusBadge(status = ord.status)
                            }
                            if (ord.status == "Pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApproveOrder(ord) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldWin,
                                            contentColor = ArenaObsidian
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("approve_guide_order_${ord.id}")
                                    ) {
                                        Text("Approve & Unlock", fontWeight = FontWeight.ExtraBold)
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectOrder(ord.id, "UPI payment not received") },
                                        enabled = !isBusy,
                                        border = BorderStroke(1.dp, CrimsonReject),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("reject_guide_order_${ord.id}")
                                    ) {
                                        Text("Reject", color = CrimsonReject, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminProGuidesManageCard(
    guides: List<ProGuide>,
    isBusy: Boolean,
    onSeedStarterGuides: () -> Unit,
    onCreateGuide: (
        title: String,
        deviceCategory: String,
        priceText: String,
        badge: String,
        shortPreview: String,
        generalText: String,
        redDotText: String,
        scope2xText: String,
        scope4xText: String,
        sniperText: String,
        freeLookText: String,
        dpiText: String,
        fireButtonSize: String,
        hudType: String,
        tips: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleActive: (ProGuide) -> Unit,
    onDeleteGuide: (String) -> Unit
) {
    var showForm by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("LOW_END") }
    var priceText by rememberSaveable { mutableStateOf("19") }
    var badge by rememberSaveable { mutableStateOf("NEW") }
    var preview by rememberSaveable { mutableStateOf("") }
    var general by rememberSaveable { mutableStateOf("195") }
    var redDot by rememberSaveable { mutableStateOf("185") }
    var scope2x by rememberSaveable { mutableStateOf("170") }
    var scope4x by rememberSaveable { mutableStateOf("155") }
    var sniper by rememberSaveable { mutableStateOf("90") }
    var freeLook by rememberSaveable { mutableStateOf("130") }
    var dpi by rememberSaveable { mutableStateOf("550 DPI • Pointer Speed Max") }
    var fireBtn by rememberSaveable { mutableStateOf("42% size • Bottom-right") }
    var hud by rememberSaveable { mutableStateOf("2-Finger / 3-Finger Claw") }
    var tips by rememberSaveable { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BlazeOrange,
        unfocusedBorderColor = ArenaSlateBorder,
        focusedContainerColor = ArenaSlateSurface,
        unfocusedContainerColor = ArenaSlateSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_pro_guides_manage_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = BlazeOrange)
                    Column {
                        Text(
                            text = "Pro Sensitivity & HUD Guides",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${guides.size} packs • 100% pure digital profit",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSeedStarterGuides,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoinGold,
                        contentColor = ArenaObsidian
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("seed_starter_pro_guides_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("1-Tap Add 4 Packs", fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showForm = !showForm },
                    border = BorderStroke(1.dp, BlazeOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_new_pro_guide_form")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = BlazeOrange)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showForm) "Close" else "Custom", color = BlazeOrange, fontWeight = FontWeight.Bold)
                }
            }

            if (showForm) {
                HorizontalDivider(color = ArenaSlateBorder)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Pack Title (e.g. Poco X5 Headshot)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PRO_GUIDE_CATEGORIES, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BlazeOrange,
                                selectedLabelColor = ArenaObsidian
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = badge,
                        onValueChange = { badge = it.take(12).uppercase() },
                        label = { Text("Badge") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = preview,
                    onValueChange = { preview = it.take(140) },
                    label = { Text("Public Teaser (shown while locked)") },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = general,
                        onValueChange = { general = it.filter(Char::isDigit).take(3) },
                        label = { Text("Gen") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = redDot,
                        onValueChange = { redDot = it.filter(Char::isDigit).take(3) },
                        label = { Text("RedDot") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = scope2x,
                        onValueChange = { scope2x = it.filter(Char::isDigit).take(3) },
                        label = { Text("2x") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = scope4x,
                        onValueChange = { scope4x = it.filter(Char::isDigit).take(3) },
                        label = { Text("4x") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sniper,
                        onValueChange = { sniper = it.filter(Char::isDigit).take(3) },
                        label = { Text("Sniper") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = freeLook,
                        onValueChange = { freeLook = it.filter(Char::isDigit).take(3) },
                        label = { Text("FreeLook") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dpi,
                    onValueChange = { dpi = it.take(120) },
                    label = { Text("DPI & Pointer Speed (Locked)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fireBtn,
                    onValueChange = { fireBtn = it.take(120) },
                    label = { Text("Fire Button Size (Locked)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hud,
                    onValueChange = { hud = it.take(120) },
                    label = { Text("HUD Layout Type (Locked)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tips,
                    onValueChange = { tips = it.take(1200) },
                    label = { Text("Headshot Drag & Pro Tips (Locked)") },
                    minLines = 3,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onCreateGuide(
                            title, category, priceText, badge, preview,
                            general, redDot, scope2x, scope4x, sniper, freeLook,
                            dpi, fireBtn, hud, tips
                        ) {
                            title = ""
                            preview = ""
                            tips = ""
                            showForm = false
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldWin,
                        contentColor = ArenaObsidian
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Publish Pro Guide", fontWeight = FontWeight.ExtraBold)
                }
            }

            if (guides.isNotEmpty()) {
                HorizontalDivider(color = ArenaSlateBorder)
                guides.forEach { guide ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = guide.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "₹${guide.price} • ${guide.soldCount} sold • ${if (guide.active) "LIVE" else "PAUSED"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (guide.active) EmeraldWin else TextMuted
                            )
                        }
                        Switch(
                            checked = guide.active,
                            onCheckedChange = { onToggleActive(guide) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ArenaObsidian,
                                checkedTrackColor = EmeraldWin
                            )
                        )
                        IconButton(
                            onClick = { onDeleteGuide(guide.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete Guide",
                                tint = CrimsonReject
                            )
                        }
                    }
                }
            }
        }
    }
}
