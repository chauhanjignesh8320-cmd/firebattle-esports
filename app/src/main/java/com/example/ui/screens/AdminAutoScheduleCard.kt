package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.AutoMatchSchedule
import com.example.data.model.GameTitle
import com.example.data.model.MatchMode
import com.example.data.model.TeamFormat
import com.example.data.model.defaultRulesForGame
import com.example.data.model.formatMinutesOfDay
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrimsonReject
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class AutoSchedulePreset(
    val label: String,
    val game: GameTitle,
    val mode: MatchMode,
    val format: TeamFormat,
    val titlePrefix: String,
    val mapName: String,
    val entry: String,
    val perKill: String,
    val prize: String,
    val slots: String
)

@Composable
fun AdminAutoScheduleCard(
    initialSchedule: AutoMatchSchedule,
    isBusy: Boolean,
    onSaveAndGenerate: (AutoMatchSchedule) -> Unit,
    onClearEmptyAutoSlots: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }

    var enabled by rememberSaveable(initialSchedule.enabled) { mutableStateOf(initialSchedule.enabled) }
    var selectedGame by rememberSaveable(initialSchedule.game) { mutableStateOf(initialSchedule.game) }
    var selectedMode by rememberSaveable(initialSchedule.matchMode) { mutableStateOf(initialSchedule.matchMode) }
    var selectedFormat by rememberSaveable(initialSchedule.teamFormat) { mutableStateOf(initialSchedule.teamFormat) }
    var titlePrefix by rememberSaveable(initialSchedule.titlePrefix) { mutableStateOf(initialSchedule.titlePrefix) }
    var mapName by rememberSaveable(initialSchedule.mapName) { mutableStateOf(initialSchedule.mapName) }
    var entryText by rememberSaveable(initialSchedule.entry) { mutableStateOf(initialSchedule.entry.toString()) }
    var perKillText by rememberSaveable(initialSchedule.perKill) { mutableStateOf(initialSchedule.perKill.toString()) }
    var prizeText by rememberSaveable(initialSchedule.prize) { mutableStateOf(initialSchedule.prize.toString()) }
    var slotsText by rememberSaveable(initialSchedule.slots) { mutableStateOf(initialSchedule.slots.toString()) }
    var intervalMinutes by rememberSaveable(initialSchedule.intervalMinutes) { mutableIntStateOf(initialSchedule.intervalMinutes) }
    var startMinutes by rememberSaveable(initialSchedule.startMinutesOfDay) { mutableIntStateOf(initialSchedule.startMinutesOfDay) }
    var endMinutes by rememberSaveable(initialSchedule.endMinutesOfDay) { mutableIntStateOf(initialSchedule.endMinutesOfDay) }
    var daysAhead by rememberSaveable(initialSchedule.daysAhead) { mutableIntStateOf(initialSchedule.daysAhead) }
    var autoCleanExpired by rememberSaveable(initialSchedule.autoCleanExpired) { mutableStateOf(initialSchedule.autoCleanExpired) }
    var rulesText by rememberSaveable(initialSchedule.rules) { mutableStateOf(initialSchedule.rules) }
    var gameMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val draftSchedule = remember(
        enabled, selectedGame, selectedMode, selectedFormat, titlePrefix, mapName,
        entryText, perKillText, prizeText, slotsText, intervalMinutes,
        startMinutes, endMinutes, daysAhead, autoCleanExpired, rulesText
    ) {
        AutoMatchSchedule(
            enabled = enabled,
            game = selectedGame,
            matchMode = selectedMode,
            teamFormat = selectedFormat,
            titlePrefix = titlePrefix,
            mapName = mapName,
            entry = entryText.toLongOrNull() ?: 0L,
            perKill = perKillText.toLongOrNull() ?: 0L,
            prize = prizeText.toLongOrNull() ?: 0L,
            slots = slotsText.toLongOrNull() ?: 48L,
            intervalMinutes = intervalMinutes,
            startMinutesOfDay = startMinutes,
            endMinutesOfDay = endMinutes.coerceAtLeast(startMinutes),
            daysAhead = daysAhead,
            autoCleanExpired = autoCleanExpired,
            rules = rulesText
        ).normalized()
    }

    val upcomingCount = remember(draftSchedule) {
        draftSchedule.copy(enabled = true).computeScheduledSlots().size
    }
    val slotsPerDay = remember(draftSchedule) { draftSchedule.slotsPerDay() }

    val presets = remember {
        listOf(
            AutoSchedulePreset("₹20 FF Custom", GameTitle.FREE_FIRE_MAX, MatchMode.CUSTOM, TeamFormat.FULL_MAP, "FF Custom", "Bermuda", "20", "10", "650", "48"),
            AutoSchedulePreset("₹50 FF Pro", GameTitle.FREE_FIRE_MAX, MatchMode.CUSTOM, TeamFormat.FULL_MAP, "FF Pro Custom", "Bermuda", "50", "25", "1600", "48"),
            AutoSchedulePreset("1v1 Lone Wolf", GameTitle.FREE_FIRE_MAX, MatchMode.LONE_WOLF, TeamFormat.ONE_VS_ONE, "FF Lone Wolf", "Iron Cage", "50", "0", "80", "2"),
            AutoSchedulePreset("4v4 CS Squad", GameTitle.FREE_FIRE_MAX, MatchMode.CLASH_SQUAD, TeamFormat.FOUR_VS_FOUR, "FF Clash Squad", "Bermuda CS", "50", "10", "320", "8")
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldWin,
        unfocusedBorderColor = ArenaSlateBorder,
        focusedContainerColor = ArenaSlateSurface,
        unfocusedContainerColor = ArenaSlateSurface,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )

    Surface(
        color = ArenaSlateDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) EmeraldWin.copy(alpha = 0.55f) else ArenaSlateBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_auto_schedule_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .minimumInteractiveComponentSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = if (enabled) EmeraldWin else BlazeOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Auto Daily FF Slots",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (enabled) EmeraldWin else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (enabled) EmeraldWin.copy(alpha = 0.16f) else ArenaSlateSurface,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (enabled) "EVERY ${intervalMinutes}M • ON" else "OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enabled) EmeraldWin else TextMuted,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (enabled) {
                                "$slotsPerDay slots/day (${formatMinutesOfDay(startMinutes)} – ${formatMinutesOfDay(endMinutes)})"
                            } else {
                                "Tap to auto-create Free Fire slots every 30 mins daily"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("admin_auto_schedule_expand_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse auto schedule" else "Expand auto schedule",
                        tint = TextSecondary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Generate Daily Slots",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Automatically keeps Today & Tomorrow filled every ${intervalMinutes} mins on app open.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { enabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ArenaObsidian,
                                    checkedTrackColor = EmeraldWin
                                ),
                                modifier = Modifier.testTag("auto_schedule_enabled_switch")
                            )
                        }
                    }

                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { preset ->
                            val isSelected = selectedGame == preset.game.label &&
                                selectedMode == preset.mode.label &&
                                selectedFormat == preset.format.label &&
                                entryText == preset.entry &&
                                slotsText == preset.slots
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val prevDefault = defaultRulesForGame(selectedGame)
                                    selectedGame = preset.game.label
                                    selectedMode = preset.mode.label
                                    selectedFormat = preset.format.label
                                    titlePrefix = preset.titlePrefix
                                    mapName = preset.mapName
                                    entryText = preset.entry
                                    perKillText = preset.perKill
                                    prizeText = preset.prize
                                    slotsText = preset.slots
                                    if (rulesText.isBlank() || rulesText == prevDefault) {
                                        rulesText = defaultRulesForGame(preset.game.label)
                                    }
                                },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldWin,
                                    selectedLabelColor = ArenaObsidian,
                                    containerColor = ArenaSlateSurface,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = "Gap Between Matches (Minutes)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(15, 30, 45, 60)) { mins ->
                            FilterChip(
                                selected = intervalMinutes == mins,
                                onClick = { intervalMinutes = mins },
                                label = { Text("$mins Min") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BlazeOrange,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ArenaSlateSurface,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("auto_interval_${mins}_chip")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeStepperCard(
                            label = "Start Time",
                            minutesOfDay = startMinutes,
                            onDecrease = {
                                startMinutes = (startMinutes - 30).coerceAtLeast(0)
                            },
                            onIncrease = {
                                val next = (startMinutes + 30).coerceAtMost(23 * 60 + 30)
                                startMinutes = next
                                if (endMinutes < next) endMinutes = next
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TimeStepperCard(
                            label = "End Time",
                            minutesOfDay = endMinutes,
                            onDecrease = {
                                endMinutes = (endMinutes - 30).coerceAtLeast(startMinutes)
                            },
                            onIncrease = {
                                endMinutes = (endMinutes + 30).coerceAtMost(23 * 60 + 30)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Schedule Ahead",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(1 to "Today Only", 2 to "2 Days (Recommended)", 3 to "3 Days")) { (days, label) ->
                            FilterChip(
                                selected = daysAhead == days,
                                onClick = { daysAhead = days },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldWin,
                                    selectedLabelColor = ArenaObsidian,
                                    containerColor = ArenaSlateSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { gameMenuExpanded = true },
                            border = BorderStroke(1.dp, ArenaSlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Game: $selectedGame", color = TextPrimary)
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select game", tint = BlazeOrange)
                            }
                        }
                        DropdownMenu(
                            expanded = gameMenuExpanded,
                            onDismissRequest = { gameMenuExpanded = false }
                        ) {
                            GameTitle.entries.forEach { gameOption ->
                                DropdownMenuItem(
                                    text = { Text(gameOption.label) },
                                    onClick = {
                                        val prevDefault = defaultRulesForGame(selectedGame)
                                        selectedGame = gameOption.label
                                        if (rulesText.isBlank() || rulesText == prevDefault) {
                                            rulesText = defaultRulesForGame(gameOption.label)
                                        }
                                        if (gameOption == GameTitle.BGMI && titlePrefix == "FF Custom") {
                                            titlePrefix = "BGMI Custom"
                                            if (mapName == "Bermuda") mapName = "Erangel"
                                        } else if (gameOption == GameTitle.FREE_FIRE_MAX && titlePrefix == "BGMI Custom") {
                                            titlePrefix = "FF Custom"
                                            if (mapName == "Erangel") mapName = "Bermuda"
                                        }
                                        gameMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MatchMode.entries) { modeOption ->
                            FilterChip(
                                selected = selectedMode == modeOption.label,
                                onClick = {
                                    selectedMode = modeOption.label
                                    when (modeOption) {
                                        MatchMode.LONE_WOLF -> {
                                            if (selectedFormat != TeamFormat.ONE_VS_ONE.label && selectedFormat != TeamFormat.TWO_VS_TWO.label) {
                                                selectedFormat = TeamFormat.ONE_VS_ONE.label
                                                slotsText = TeamFormat.ONE_VS_ONE.defaultSlots.toString()
                                            }
                                        }
                                        MatchMode.CLASH_SQUAD -> {
                                            if (selectedFormat == TeamFormat.FULL_MAP.label) {
                                                selectedFormat = TeamFormat.FOUR_VS_FOUR.label
                                                slotsText = TeamFormat.FOUR_VS_FOUR.defaultSlots.toString()
                                            }
                                        }
                                        MatchMode.CUSTOM -> {
                                            if (selectedFormat != TeamFormat.FULL_MAP.label) {
                                                selectedFormat = TeamFormat.FULL_MAP.label
                                                slotsText = TeamFormat.FULL_MAP.defaultSlots.toString()
                                            }
                                        }
                                    }
                                },
                                label = { Text(modeOption.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BlazeOrange,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ArenaSlateSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TeamFormat.entries) { fmtOption ->
                            FilterChip(
                                selected = selectedFormat == fmtOption.label,
                                onClick = {
                                    selectedFormat = fmtOption.label
                                    slotsText = fmtOption.defaultSlots.toString()
                                },
                                label = { Text("${fmtOption.label} (${fmtOption.defaultSlots})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldWin,
                                    selectedLabelColor = ArenaObsidian,
                                    containerColor = ArenaSlateSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = titlePrefix,
                            onValueChange = { titlePrefix = it.take(55) },
                            label = { Text("Title Prefix") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mapName,
                            onValueChange = { mapName = it.take(40) },
                            label = { Text("Map") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = entryText,
                            onValueChange = { entryText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Entry (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = perKillText,
                            onValueChange = { perKillText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Per Kill (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = prizeText,
                            onValueChange = { prizeText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Prize Pool (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = slotsText,
                            onValueChange = { raw ->
                                val digits = raw.filter { ch -> ch.isDigit() }
                                slotsText = digits
                                when (digits.toLongOrNull()) {
                                    2L -> selectedFormat = TeamFormat.ONE_VS_ONE.label
                                    4L -> selectedFormat = TeamFormat.TWO_VS_TWO.label
                                    6L -> selectedFormat = TeamFormat.THREE_VS_THREE.label
                                    8L -> selectedFormat = TeamFormat.FOUR_VS_FOUR.label
                                    in 12L..200L -> selectedFormat = TeamFormat.FULL_MAP.label
                                }
                            },
                            label = { Text("Slots (2..200)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        color = ArenaSlateSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ArenaSlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Clean Expired Empty Slots",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Removes old 0-player auto slots immediately after start time.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = autoCleanExpired,
                                onCheckedChange = { autoCleanExpired = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ArenaObsidian,
                                    checkedTrackColor = EmeraldWin
                                )
                            )
                        }
                    }

                    val maxCol = draftSchedule.entry * draftSchedule.slots
                    val estProfit = maxCol - draftSchedule.prize
                    Surface(
                        color = ArenaObsidian,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Preview: $slotsPerDay slots/day • $upcomingCount upcoming (${draftSchedule.daysAhead}d)",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoinGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${draftSchedule.titlePrefix} • ${formatMinutesOfDay(startMinutes)} → ${formatMinutesOfDay(endMinutes)} (Every $intervalMinutes min)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            if (draftSchedule.entry > 0L) {
                                Text(
                                    text = if (estProfit >= 0L) {
                                        "Profit per full match: +₹$estProfit (₹$maxCol collection)"
                                    } else {
                                        "Loss warning per match: -₹${-estProfit}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (estProfit >= 0L) EmeraldWin else CrimsonReject,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveAndGenerate(draftSchedule)
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (enabled) EmeraldWin else BlazeOrange,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("save_generate_auto_slots_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (enabled) {
                                "SAVE & GENERATE $upcomingCount SLOTS"
                            } else {
                                "SAVE SCHEDULE (PAUSED)"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, CrimsonReject.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clear_empty_auto_slots_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            tint = CrimsonReject,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CLEAR EMPTY AUTO SLOTS",
                            color = CrimsonReject,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = ArenaSlateDark,
            title = { Text("Clear Empty Auto Slots?", color = TextPrimary) },
            text = {
                Text(
                    "This removes all LIVE auto-scheduled slots that currently have 0 joined players. Slots with joined players are kept safe.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearEmptyAutoSlots()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonReject)
                ) {
                    Text("Clear Empty")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TimeStepperCard(
    label: String,
    minutesOfDay: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArenaSlateSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ArenaSlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDecrease,
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Earlier $label",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = formatMinutesOfDay(minutesOfDay),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = onIncrease,
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Later $label",
                        tint = EmeraldWin,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
