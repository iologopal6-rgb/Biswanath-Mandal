package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ArenaRepository
import com.example.data.repository.PlayerAccount
import com.example.data.repository.PrizePoolTier
import com.example.data.repository.TournamentMatch
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaDanger
import com.example.ui.theme.ArenaDangerContainer
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaEmeraldSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentEditorDialog(
    existingMatch: TournamentMatch?,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        mode: String,
        timeLabel: String,
        entryFee: Int,
        prizePool: Int,
        perKill: Int,
        maxSlots: Int,
        roomId: String,
        roomPass: String,
        mapKey: String,
        prizePoolList: List<PrizePoolTier>,
        rules: List<String>
    ) -> Unit,
    onUpdate: (
        match: TournamentMatch,
        newTitle: String,
        newTimeLabel: String,
        newEntryFee: Int,
        newPrizePool: Int,
        newPerKill: Int,
        newMaxSlots: Int,
        newRoomId: String,
        newRoomPass: String,
        newPrizePoolList: List<PrizePoolTier>,
        newRules: List<String>
    ) -> Unit
) {
    val key = existingMatch?.id ?: -1
    var title by rememberSaveable(key) { mutableStateOf(existingMatch?.title ?: "") }
    var mode by rememberSaveable(key) { mutableStateOf(existingMatch?.mode ?: "SOLO") }
    var mapKey by rememberSaveable(key) { mutableStateOf(existingMatch?.mapKey ?: "bermuda") }
    var timeLabel by rememberSaveable(key) { mutableStateOf(existingMatch?.timeLabel ?: "Today 9:00 PM") }
    var entryFee by rememberSaveable(key) { mutableStateOf((existingMatch?.entryFee ?: 20).toString()) }
    var prizePool by rememberSaveable(key) { mutableStateOf((existingMatch?.prizePool ?: 500).toString()) }
    var perKill by rememberSaveable(key) { mutableStateOf((existingMatch?.perKill ?: 10).toString()) }
    var maxSlots by rememberSaveable(key) { mutableStateOf((existingMatch?.maxSlots ?: 48).toString()) }
    var roomId by rememberSaveable(key) { mutableStateOf(existingMatch?.roomId ?: "") }
    var roomPass by rememberSaveable(key) { mutableStateOf(existingMatch?.roomPass ?: "") }
    var showClockPicker by rememberSaveable { mutableStateOf(false) }

    val prizeTiers = remember(key) {
        mutableStateListOf<PrizePoolTier>().apply {
            val initial = existingMatch?.prizePoolList
                ?.takeIf { it.isNotEmpty() }
                ?: ArenaRepository.defaultPrizePoolTiers(500, 10)
            addAll(initial)
        }
    }

    val rulesList = remember(key) {
        mutableStateListOf<String>().apply {
            val initial = existingMatch?.rules
                ?: ArenaRepository.defaultTournamentRules(mode)
            addAll(initial)
        }
    }

    val modes = listOf("SOLO", "DUO", "SQUAD")
    val maps = listOf(
        "bermuda" to "Bermuda",
        "clash_squad" to "Clash Squad",
        "purgatory" to "Purgatory"
    )
    val timePresets = listOf(
        "Today 8:00 PM",
        "Today 9:30 PM",
        "Today 11:00 PM",
        "Tomorrow 5:00 PM"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (existingMatch == null) {
                    stringResource(R.string.admin_create_tournament)
                } else {
                    stringResource(R.string.admin_edit_tournament)
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.admin_match_title_label)) },
                    singleLine = true,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_match_title_input")
                )

                if (existingMatch == null) {
                    Text(
                        text = stringResource(R.string.admin_match_mode_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaTextMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        modes.forEach { m ->
                            val selected = mode == m
                            FilterChip(
                                selected = selected,
                                onClick = { mode = m },
                                label = { Text(m) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSlate,
                                    labelColor = ArenaTextMuted,
                                    selectedContainerColor = ArenaOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.admin_match_map_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaTextMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        maps.forEach { (id, label) ->
                            val selected = mapKey == id
                            FilterChip(
                                selected = selected,
                                onClick = { mapKey = id },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSlate,
                                    labelColor = ArenaTextMuted,
                                    selectedContainerColor = ArenaEmerald,
                                    selectedLabelColor = ArenaObsidian
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = timeLabel,
                    onValueChange = { timeLabel = it },
                    label = { Text(stringResource(R.string.admin_match_time_label)) },
                    placeholder = { Text(stringResource(R.string.admin_match_time_hint)) },
                    singleLine = true,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_match_time_input")
                )

                OutlinedButton(
                    onClick = { showClockPicker = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ArenaEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("admin_pick_clock_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.admin_pick_clock_time))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timePresets.forEach { preset ->
                        AssistChip(
                            onClick = { timeLabel = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = ArenaSlate,
                                labelColor = ArenaOrange
                            ),
                            border = BorderStroke(1.dp, ArenaBorder)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = entryFee,
                        onValueChange = { entryFee = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text(stringResource(R.string.admin_entry_fee_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = prizePool,
                        onValueChange = { prizePool = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text(stringResource(R.string.admin_prize_pool_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = perKill,
                        onValueChange = { perKill = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text(stringResource(R.string.admin_per_kill_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxSlots,
                        onValueChange = { maxSlots = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text(stringResource(R.string.admin_max_slots_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = roomId,
                        onValueChange = { roomId = it.take(20) },
                        label = { Text(stringResource(R.string.admin_room_id_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_room_id_input")
                    )
                    OutlinedTextField(
                        value = roomPass,
                        onValueChange = { roomPass = it.take(20) },
                        label = { Text(stringResource(R.string.admin_room_pass_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_room_pass_input")
                    )
                }

                HorizontalDivider(color = ArenaBorder)

                PrizePoolTiersEditorSection(
                    tiers = prizeTiers,
                    onAutoSum = { sum -> prizePool = sum.toString() }
                )

                HorizontalDivider(color = ArenaBorder)

                TournamentRulesEditorSection(
                    rules = rulesList,
                    mode = mode
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fee = entryFee.toIntOrNull() ?: 0
                    val prize = prizePool.toIntOrNull() ?: 0
                    val kill = perKill.toIntOrNull() ?: 0
                    val slots = maxSlots.toIntOrNull() ?: 48
                    val cleanedTiers = prizeTiers.filter {
                        it.rankLabel.isNotBlank() && it.prizeText.isNotBlank()
                    }
                    val cleanedRules = rulesList.map { it.trim() }.filter { it.isNotEmpty() }
                    if (existingMatch == null) {
                        onCreate(title, mode, timeLabel, fee, prize, kill, slots, roomId, roomPass, mapKey, cleanedTiers, cleanedRules)
                    } else {
                        onUpdate(existingMatch, title, timeLabel, fee, prize, kill, slots, roomId, roomPass, cleanedTiers, cleanedRules)
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange, contentColor = Color.White),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_save_tournament_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.cancel), color = ArenaTextMuted)
            }
        }
    )

    if (showClockPicker) {
        val pickerState = rememberTimePickerState(initialHour = 20, initialMinute = 0, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showClockPicker = false },
            containerColor = ArenaCard,
            title = {
                Text(
                    text = stringResource(R.string.admin_pick_clock_time),
                    style = MaterialTheme.typography.titleMedium,
                    color = ArenaTextPrimary
                )
            },
            text = {
                TimePicker(
                    state = pickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = ArenaSlate,
                        selectorColor = ArenaOrange,
                        containerColor = ArenaCard,
                        periodSelectorSelectedContainerColor = ArenaOrange,
                        periodSelectorSelectedContentColor = Color.White,
                        timeSelectorSelectedContainerColor = ArenaOrange,
                        timeSelectorSelectedContentColor = Color.White,
                        clockDialSelectedContentColor = Color.White,
                        clockDialUnselectedContentColor = ArenaTextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        timeLabel = formatMatchTime(pickerState.hour, pickerState.minute)
                        showClockPicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange)
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClockPicker = false }) {
                    Text(stringResource(R.string.cancel), color = ArenaTextMuted)
                }
            }
        )
    }
}

private fun formatMatchTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val minuteStr = String.format(Locale.US, "%02d", minute)
    return "Today $hour12:$minuteStr $amPm"
}

@Composable
fun PrizePoolEditorDialog(
    match: TournamentMatch,
    onDismiss: () -> Unit,
    onSave: (matchId: Int, newPrizePool: Int, tiers: List<PrizePoolTier>) -> Unit
) {
    var totalPrizeText by rememberSaveable(match.id) { mutableStateOf(match.prizePool.toString()) }
    val tiers = remember(match.id) {
        mutableStateListOf<PrizePoolTier>().apply {
            addAll(
                match.prizePoolList.ifEmpty {
                    ArenaRepository.defaultPrizePoolTiers(match.prizePool, match.perKill)
                }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = ArenaEmerald
                )
                Column {
                    Text(
                        text = stringResource(R.string.admin_prize_pool_editor_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = match.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaOrange
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = totalPrizeText,
                    onValueChange = { totalPrizeText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(stringResource(R.string.admin_prize_pool_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_prize_pool_total_input")
                )

                PrizePoolTiersEditorSection(
                    tiers = tiers,
                    onAutoSum = { sum -> totalPrizeText = sum.toString() }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val total = totalPrizeText.toIntOrNull() ?: 0
                    val cleaned = tiers.filter { it.rankLabel.isNotBlank() && it.prizeText.isNotBlank() }
                    onSave(match.id, total, cleaned)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_save_prize_pool_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.cancel), color = ArenaTextMuted)
            }
        }
    )
}

@Composable
private fun PrizePoolTiersEditorSection(
    tiers: MutableList<PrizePoolTier>,
    onAutoSum: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.prize_pool_dialog_title),
                style = MaterialTheme.typography.titleSmall,
                color = ArenaEmerald
            )
            TextButton(
                onClick = {
                    val sum = tiers.sumOf { tier ->
                        if (tier.rankLabel.contains("kill", ignoreCase = true)) {
                            0
                        } else {
                            val match = Regex("\\d+").find(tier.prizeText)
                            match?.value?.toIntOrNull() ?: 0
                        }
                    }
                    if (sum > 0) onAutoSum(sum)
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = stringResource(R.string.admin_prize_pool_auto_sum),
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaOrange
                )
            }
        }

        tiers.forEachIndexed { index, tier ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArenaObsidian.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ArenaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = tier.rankLabel,
                        onValueChange = { updated ->
                            tiers[index] = tier.copy(rankLabel = updated.take(40))
                        },
                        label = { Text(stringResource(R.string.prize_pool_rank_label)) },
                        placeholder = { Text(stringResource(R.string.admin_prize_tier_rank_hint)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("admin_prize_rank_input_$index")
                    )
                    OutlinedTextField(
                        value = tier.prizeText,
                        onValueChange = { updated ->
                            tiers[index] = tier.copy(prizeText = updated.take(24))
                        },
                        label = { Text(stringResource(R.string.prize_pool_reward_label)) },
                        placeholder = { Text(stringResource(R.string.admin_prize_tier_amount_hint)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("admin_prize_amount_input_$index")
                    )
                    IconButton(
                        onClick = { tiers.removeAt(index) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_delete_prize_tier_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.admin_delete_tournament),
                            tint = ArenaDanger
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                val nextRank = tiers.size + 1
                tiers.add(PrizePoolTier(rankLabel = "${nextRank}th Place", prizeText = "₹50"))
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ArenaEmerald),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("admin_add_prize_tier_button")
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.admin_add_prize_tier),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun AddCoinsToPlayerDialog(
    player: PlayerAccount,
    onDismiss: () -> Unit,
    onConfirmAddCoins: (amount: Int, note: String) -> Unit
) {
    var amountText by rememberSaveable(player.id) { mutableStateOf("") }
    var noteText by rememberSaveable(player.id) { mutableStateOf("") }
    val quickAmounts = listOf(20, 50, 100, 200, 500)
    val parsedAmount = amountText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = ArenaOrange
                )
                Text(
                    text = stringResource(R.string.admin_add_coins_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ArenaTextPrimary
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArenaEmeraldSurface,
                    border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = ArenaEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = player.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Text(
                            text = "FF ID: ${player.ffUid} • ${player.identifier}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = ChakraPetchFontFamily),
                            color = ArenaEmerald
                        )
                        Text(
                            text = stringResource(R.string.admin_current_wallet_balance, player.balance),
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaTextPrimary
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.admin_quick_amount_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaTextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAmounts.forEach { preset ->
                            AssistChip(
                                onClick = { amountText = preset.toString() },
                                label = {
                                    Text(
                                        text = "+₹$preset",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ChakraPetchFontFamily)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ArenaSlate,
                                    labelColor = ArenaEmerald
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_dialog_quick_amount_$preset")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(stringResource(R.string.admin_coin_amount_label)) },
                    placeholder = { Text("e.g., 100") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_dialog_coin_amount_input")
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(80) },
                    label = { Text(stringResource(R.string.admin_coin_note_label)) },
                    singleLine = true,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_dialog_coin_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedAmount > 0) {
                        onConfirmAddCoins(parsedAmount, noteText.trim())
                    }
                },
                enabled = parsedAmount > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaOrange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_dialog_confirm_add_coins")
            ) {
                Text(stringResource(R.string.admin_add_coins_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.cancel), color = ArenaTextMuted)
            }
        }
    )
}

@Composable
fun TournamentRulesEditorDialog(
    match: TournamentMatch,
    onDismiss: () -> Unit,
    onSave: (matchId: Int, rules: List<String>) -> Unit
) {
    val rules = remember(match.id) {
        mutableStateListOf<String>().apply {
            addAll(match.rules.ifEmpty { ArenaRepository.defaultTournamentRules(match.mode) })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Gavel,
                    contentDescription = null,
                    tint = ArenaOrange
                )
                Column {
                    Text(
                        text = stringResource(R.string.admin_rules_editor_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = "${match.title} • ${match.mode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaEmerald
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TournamentRulesEditorSection(
                    rules = rules,
                    mode = match.mode
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleaned = rules.map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(match.id, cleaned)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = ArenaObsidian
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_save_rules_button")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.cancel), color = ArenaTextMuted)
            }
        }
    )
}

@Composable
private fun TournamentRulesEditorSection(
    rules: MutableList<String>,
    mode: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.admin_rules_section_title),
                style = MaterialTheme.typography.titleSmall,
                color = ArenaEmerald
            )
            TextButton(
                onClick = {
                    rules.clear()
                    rules.addAll(ArenaRepository.defaultTournamentRules(mode))
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_reset_default_rules_button")
            ) {
                Text(
                    text = stringResource(R.string.admin_reset_default_rules),
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaOrange
                )
            }
        }

        rules.forEachIndexed { index, rule ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArenaObsidian.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ArenaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = rule,
                        onValueChange = { updated ->
                            rules[index] = updated.take(180)
                        },
                        label = { Text(stringResource(R.string.admin_rule_label_format, index + 1)) },
                        placeholder = { Text(stringResource(R.string.admin_rule_hint)) },
                        minLines = 1,
                        maxLines = 3,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_rule_input_$index")
                    )
                    IconButton(
                        onClick = { rules.removeAt(index) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_delete_rule_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.admin_delete_tournament),
                            tint = ArenaDanger
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { rules.add("") },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ArenaEmerald),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("admin_add_rule_button")
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.admin_add_rule),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun BanPlayerDialog(
    targetPlayer: PlayerAccount?,
    initialFfUid: String = targetPlayer?.ffUid ?: "",
    initialPlayerName: String = targetPlayer?.displayName ?: "",
    onDismiss: () -> Unit,
    onConfirmBan: (playerId: Long?, ffUid: String, playerName: String, reason: String) -> Unit
) {
    var ffUid by rememberSaveable(targetPlayer?.id ?: -1L, initialFfUid) {
        mutableStateOf(initialFfUid)
    }
    var playerName by rememberSaveable(targetPlayer?.id ?: -1L, initialPlayerName) {
        mutableStateOf(initialPlayerName)
    }
    var reason by rememberSaveable(targetPlayer?.id ?: -1L) {
        mutableStateOf("")
    }
    val quickReasons = listOf(
        "Hacking / Mod Menu",
        "Teaming / Cheating",
        "Fake Payment Proof",
        "Abusive Behavior"
    )
    val canConfirm = targetPlayer != null || ffUid.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = null,
                    tint = ArenaDanger
                )
                Text(
                    text = stringResource(R.string.admin_ban_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ArenaTextPrimary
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
                if (targetPlayer != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArenaDangerContainer,
                        border = BorderStroke(1.dp, ArenaDanger.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = targetPlayer.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "FF ID: ${targetPlayer.ffUid} • ${targetPlayer.identifier}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = ChakraPetchFontFamily),
                                color = ArenaDanger
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = ffUid,
                        onValueChange = { ffUid = it.take(32) },
                        label = { Text(stringResource(R.string.admin_ban_ff_uid_input_label)) },
                        placeholder = { Text(stringResource(R.string.admin_ban_ff_uid_input_hint)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ban_ff_uid_input")
                    )

                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { playerName = it.take(40) },
                        label = { Text(stringResource(R.string.admin_ban_player_name_optional_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ban_player_name_input")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.admin_ban_quick_reasons_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaTextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickReasons.forEach { preset ->
                            AssistChip(
                                onClick = { reason = preset },
                                label = {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ArenaSlate,
                                    labelColor = ArenaDanger
                                ),
                                border = BorderStroke(1.dp, ArenaDanger.copy(alpha = 0.45f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(120) },
                    label = { Text(stringResource(R.string.admin_ban_reason_label)) },
                    placeholder = { Text(stringResource(R.string.admin_ban_reason_hint)) },
                    minLines = 1,
                    maxLines = 3,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ban_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canConfirm) {
                        onConfirmBan(
                            targetPlayer?.id,
                            if (targetPlayer != null) targetPlayer.ffUid else ffUid.trim(),
                            if (targetPlayer != null) targetPlayer.displayName else playerName.trim(),
                            reason.trim()
                        )
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaDanger,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_confirm_ban_button")
            ) {
                Text(stringResource(R.string.admin_ban_confirm_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.cancel), color = ArenaTextMuted)
            }
        }
    )
}


