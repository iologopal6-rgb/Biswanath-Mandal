package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.TournamentMatch
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaControlSurface
import com.example.ui.theme.ArenaDanger
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaEmeraldSurface
import com.example.ui.theme.ArenaEmeraldText
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeDeep
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily

@Composable
fun ArenaTopBar(
    playerName: String,
    balance: Int,
    onWalletClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ArenaCard)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(listOf(ArenaOrange, ArenaOrangeDeep))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.brand_header),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = ArenaOrange,
                        maxLines = 1
                    )
                    Text(
                        text = playerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArenaControlSurface,
                    border = BorderStroke(1.dp, ArenaEmerald),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onWalletClick)
                        .testTag("wallet_badge_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = stringResource(R.string.cd_wallet_badge),
                            tint = ArenaEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "₹ $balance",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArenaEmerald
                        )
                    }
                }

                IconButton(
                    onClick = onLogoutClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(R.string.cd_logout),
                        tint = ArenaTextSecondary
                    )
                }
            }
        }
        HorizontalDivider(thickness = 2.dp, color = ArenaOrange)
    }
}

@Composable
fun LogoutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = stringResource(R.string.logout_confirm_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.logout_confirm_message),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaDanger,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_logout_button")
            ) {
                Text(stringResource(R.string.logout_label))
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
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ArenaOrange)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextSecondary
        )
    }
}

@Composable
fun MatchCard(
    match: TournamentMatch,
    onJoinClick: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    onPrizePoolClick: () -> Unit = {},
    onRulesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = match.fillFraction,
        animationSpec = spring(),
        label = "slot_progress"
    )
    val clipboardManager = LocalClipboardManager.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("match_card_${match.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(
            width = 1.dp,
            color = if (match.isJoined) ArenaEmerald.copy(alpha = 0.55f) else ArenaBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                Image(
                    painter = painterResource(id = mapDrawableFor(match.mapKey)),
                    contentDescription = stringResource(R.string.cd_map_preview),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.20f),
                                    ArenaCard.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ArenaOrange,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = match.mode,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = ArenaOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = match.timeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = match.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ArenaTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArenaSlate,
                        border = BorderStroke(1.dp, ArenaOrange.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRulesClick)
                            .testTag("tournament_rules_button_${match.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = ArenaOrange,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.tournament_rules_button),
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaOrange
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaSlate)
                        .border(1.dp, ArenaBorder, RoundedCornerShape(10.dp))
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArenaEmeraldSurface,
                        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1.1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPrizePoolClick)
                            .testTag("prize_pool_button_${match.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = ArenaEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.prize_pool),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaEmeraldText
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${match.prizePool}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ArenaEmerald
                            )
                            Text(
                                text = "${stringResource(R.string.prize_pool_tap_hint)} ▾",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = ArenaEmeraldText
                            )
                        }
                    }
                    StatColumn(
                        label = stringResource(R.string.per_kill),
                        value = "₹${match.perKill}",
                        valueColor = ArenaTextPrimary,
                        modifier = Modifier.weight(0.95f)
                    )
                    StatColumn(
                        label = stringResource(R.string.entry_fee),
                        value = "₹${match.entryFee}",
                        valueColor = ArenaOrange,
                        modifier = Modifier.weight(0.95f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ArenaBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (match.isJoined) {
                                        listOf(ArenaEmerald, Color(0xFF27AE60))
                                    } else {
                                        listOf(ArenaOrange, ArenaOrangeDeep)
                                    }
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            R.string.joined_slots_format,
                            match.joinedSlots,
                            match.maxSlots
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextMuted
                    )
                    Text(
                        text = stringResource(
                            R.string.remaining_slots_format,
                            match.remainingSlots
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (match.remainingSlots <= 3) ArenaOrange else ArenaTextMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (match.isJoined) {
                    Button(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = ArenaEmerald,
                            disabledContentColor = ArenaObsidian
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("joined_status_button_${match.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.joined_badge),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    AnimatedVisibility(visible = true) {
                        RoomCredentialsBox(
                            match = match,
                            onCopy = { label, value ->
                                clipboardManager.setText(AnnotatedString(value))
                                onCopyFeedback(label)
                            },
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                } else {
                    val isFull = match.remainingSlots == 0
                    Button(
                        onClick = onJoinClick,
                        enabled = !isFull,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaOrange,
                            contentColor = Color.White,
                            disabledContainerColor = ArenaControlSurface,
                            disabledContentColor = ArenaTextMuted
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("join_match_button_${match.id}")
                    ) {
                        Text(
                            text = if (isFull) {
                                stringResource(R.string.slots_full)
                            } else {
                                stringResource(R.string.join_now_format, match.entryFee)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun RoomCredentialsBox(
    match: TournamentMatch,
    onCopy: (label: String, value: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val roomIdLabel = stringResource(R.string.room_id_label)
    val roomPassLabel = stringResource(R.string.room_pass_label)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaEmeraldSurface)
            .border(1.dp, ArenaEmerald.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!match.registeredUid.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = ArenaEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.registered_uid_format, match.registeredUid),
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaEmeraldText
                )
            }
        }

        CredentialRow(
            icon = Icons.Filled.Key,
            label = roomIdLabel,
            value = match.roomId,
            copyTag = "copy_room_id_${match.id}",
            onCopyClick = { onCopy(roomIdLabel, match.roomId) }
        )

        CredentialRow(
            icon = Icons.Filled.Lock,
            label = roomPassLabel,
            value = match.roomPass,
            copyTag = "copy_room_pass_${match.id}",
            onCopyClick = { onCopy(roomPassLabel, match.roomPass) }
        )
    }
}

@Composable
private fun CredentialRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    copyTag: String,
    onCopyClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ArenaObsidian.copy(alpha = 0.45f))
            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArenaEmerald,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$label:",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaEmeraldText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
        IconButton(
            onClick = onCopyClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(copyTag)
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy),
                tint = ArenaEmerald,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun JoinMatchDialog(
    match: TournamentMatch,
    initialUid: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var uidInput by rememberSaveable(match.id) { mutableStateOf(initialUid) }
    var showError by rememberSaveable(match.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.join_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ArenaTextPrimary
                )
                Text(
                    text = "${match.title} • ${match.mode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaOrange
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uidInput,
                    onValueChange = {
                        uidInput = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    label = { Text(stringResource(R.string.join_dialog_uid_label)) },
                    placeholder = { Text(stringResource(R.string.join_dialog_uid_hint)) },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.msg_invalid_uid)) }
                    } else null,
                    colors = arenaTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uid_input_field")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaSlate,
                    border = BorderStroke(1.dp, ArenaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.entry_fee),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaTextSecondary
                        )
                        Text(
                            text = "₹${match.entryFee}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArenaOrange
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (uidInput.trim().isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(uidInput)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaOrange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_join_button")
            ) {
                Text(
                    text = stringResource(R.string.join_dialog_confirm, match.entryFee),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cancel_join_button")
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = ArenaTextMuted
                )
            }
        }
    )
}

@Composable
fun PrizePoolListDialog(
    match: TournamentMatch,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ArenaEmeraldSurface)
                        .border(1.dp, ArenaEmerald.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = ArenaEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.prize_pool_dialog_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = "${match.title} • ${match.mode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArenaEmeraldSurface,
                    border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.prize_pool_total_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = ArenaEmeraldText
                        )
                        Text(
                            text = "₹${match.prizePool}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArenaEmerald
                        )
                    }
                }

                if (match.prizePoolList.isEmpty()) {
                    Text(
                        text = stringResource(R.string.prize_pool_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaTextMuted
                    )
                } else {
                    match.prizePoolList.forEachIndexed { index, tier ->
                        val rankColor = when (index) {
                            0 -> ArenaOrange
                            1 -> ArenaEmerald
                            else -> ArenaTextSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ArenaSlate,
                            border = BorderStroke(
                                1.dp,
                                if (index == 0) ArenaOrange.copy(alpha = 0.45f) else ArenaBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prize_pool_tier_row_${match.id}_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = rankColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "#${index + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = rankColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = tier.rankLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ArenaTextPrimary
                                    )
                                }
                                Text(
                                    text = tier.prizeText,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ArenaEmerald
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaOrange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("close_prize_pool_dialog_button")
            ) {
                Text(stringResource(R.string.close_label))
            }
        }
    )
}

@Composable
fun TournamentRulesDialog(
    match: TournamentMatch,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ArenaSlate)
                        .border(1.dp, ArenaOrange.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = null,
                        tint = ArenaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.tournament_rules_dialog_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = "${match.title} • ${match.mode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (match.rules.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tournament_rules_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaTextMuted
                    )
                } else {
                    match.rules.forEachIndexed { index, rule ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ArenaSlate,
                            border = BorderStroke(1.dp, ArenaBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tournament_rule_row_${match.id}_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ArenaOrange.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ArenaOrange,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArenaTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaOrange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("close_rules_dialog_button")
            ) {
                Text(stringResource(R.string.close_label))
            }
        }
    )
}

@Composable
fun arenaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArenaOrange,
    unfocusedBorderColor = ArenaBorder,
    focusedLabelColor = ArenaOrange,
    unfocusedLabelColor = ArenaTextMuted,
    focusedTextColor = ArenaTextPrimary,
    unfocusedTextColor = ArenaTextPrimary,
    focusedPlaceholderColor = ArenaTextMuted,
    unfocusedPlaceholderColor = ArenaTextMuted,
    cursorColor = ArenaOrange
)

@DrawableRes
fun mapDrawableFor(mapKey: String): Int {
    return when (mapKey) {
        "bermuda" -> R.drawable.img_map_bermuda
        "clash_squad" -> R.drawable.img_map_clash_squad
        "purgatory" -> R.drawable.img_map_purgatory
        else -> R.drawable.img_arena_hero
    }
}
