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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.TournamentMatch
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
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
        mapKey: String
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
        newRoomPass: String
    ) -> Unit
) {
    val key = existingMatch?.id ?: -1
    var title by rememberSaveable(key) { mutableStateOf(existingMatch?.title ?: "") }
    var mode by rememberSaveable(key) { mutableStateOf(existingMatch?.mode ?: "SOLO") }
    var mapKey by rememberSaveable(key) { mutableStateOf(existingMatch?.mapKey ?: "bermuda") }
    var timeLabel by rememberSaveable(key) { mutableStateOf(existingMatch?.timeLabel ?: "আজ রাত ৯:০০ টা") }
    var entryFee by rememberSaveable(key) { mutableStateOf((existingMatch?.entryFee ?: 20).toString()) }
    var prizePool by rememberSaveable(key) { mutableStateOf((existingMatch?.prizePool ?: 500).toString()) }
    var perKill by rememberSaveable(key) { mutableStateOf((existingMatch?.perKill ?: 10).toString()) }
    var maxSlots by rememberSaveable(key) { mutableStateOf((existingMatch?.maxSlots ?: 48).toString()) }
    var roomId by rememberSaveable(key) { mutableStateOf(existingMatch?.roomId ?: "") }
    var roomPass by rememberSaveable(key) { mutableStateOf(existingMatch?.roomPass ?: "") }
    var showClockPicker by rememberSaveable { mutableStateOf(false) }

    val modes = listOf("SOLO", "DUO", "SQUAD")
    val maps = listOf(
        "bermuda" to "Bermuda",
        "clash_squad" to "Clash Squad",
        "purgatory" to "Purgatory"
    )
    val timePresets = listOf(
        "আজ রাত ৮:০০ টা",
        "আজ রাত ৯:৩০ টা",
        "আজ রাত ১১:০০ টা",
        "আগামীকাল বিকাল ৫:০০ টা"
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fee = entryFee.toIntOrNull() ?: 0
                    val prize = prizePool.toIntOrNull() ?: 0
                    val kill = perKill.toIntOrNull() ?: 0
                    val slots = maxSlots.toIntOrNull() ?: 48
                    if (existingMatch == null) {
                        onCreate(title, mode, timeLabel, fee, prize, kill, slots, roomId, roomPass, mapKey)
                    } else {
                        onUpdate(existingMatch, title, timeLabel, fee, prize, kill, slots, roomId, roomPass)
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
                        timeLabel = formatBengaliMatchTime(pickerState.hour, pickerState.minute)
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

private fun formatBengaliMatchTime(hour24: Int, minute: Int): String {
    val period = when (hour24) {
        in 5..11 -> "সকাল"
        in 12..15 -> "দুপুর"
        in 16..18 -> "বিকাল"
        else -> "রাত"
    }
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val minuteStr = String.format(Locale.US, "%02d", minute)
    return "আজ $period $hour12:$minuteStr টা"
}
