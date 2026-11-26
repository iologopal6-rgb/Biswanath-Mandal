package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ArenaConfig
import com.example.data.repository.SupportTicket
import com.example.data.repository.TicketStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaControlSurface
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaEmeraldSurface
import com.example.ui.theme.ArenaEmeraldText
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeContainer
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CustomerCareScreen(
    config: ArenaConfig,
    tickets: List<SupportTicket>,
    onSubmitTicket: (topic: String, message: String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val topics = listOf(
        "Payments & Coins",
        "Room ID / Password",
        "Account / Login",
        "Other"
    )
    var selectedTopic by rememberSaveable { mutableStateOf(topics.first()) }
    var messageInput by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            item {
                SupportHeaderCard(
                    config = config,
                    onCopy = { label, value ->
                        clipboardManager.setText(AnnotatedString(value))
                        onCopyFeedback(label)
                    }
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ArenaCard),
                    border = BorderStroke(1.dp, ArenaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(title = stringResource(R.string.support_submit_title))

                        Text(
                            text = stringResource(R.string.support_topic_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = ArenaTextSecondary
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topics.forEach { topic ->
                                val selected = topic == selectedTopic
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTopic = topic },
                                    label = { Text(topic, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ArenaSlate,
                                        labelColor = ArenaTextMuted,
                                        selectedContainerColor = ArenaOrange,
                                        selectedLabelColor = Color.White
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = ArenaBorder,
                                        selectedBorderColor = ArenaOrange
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it.take(400) },
                            label = { Text(stringResource(R.string.support_message_label)) },
                            placeholder = { Text(stringResource(R.string.support_message_hint)) },
                            minLines = 3,
                            maxLines = 5,
                            colors = arenaTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_message_input")
                        )

                        Button(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    onSubmitTicket(selectedTopic, messageInput)
                                    messageInput = ""
                                } else {
                                    onSubmitTicket(selectedTopic, "")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaOrange,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("support_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.support_send_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(title = stringResource(R.string.support_my_tickets_title))
            }

            if (tickets.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArenaCard,
                        border = BorderStroke(1.dp, ArenaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.support_no_tickets),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaTextMuted,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(items = tickets, key = { it.id }) { ticket ->
                    PlayerSupportTicketCard(ticket = ticket)
                }
            }

            item {
                FaqSectionCard()
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SupportHeaderCard(
    config: ArenaConfig,
    onCopy: (label: String, value: String) -> Unit
) {
    val helplineLabel = stringResource(R.string.support_helpline_label)
    val emailLabel = stringResource(R.string.support_email_label)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(ArenaEmeraldSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        tint = ArenaEmerald,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.support_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = ArenaTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.support_helpline_title),
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaEmerald
                    )
                }
            }

            SupportInfoRow(
                icon = Icons.Filled.PhoneInTalk,
                label = helplineLabel,
                value = config.supportHelpline,
                onCopy = { onCopy(helplineLabel, config.supportHelpline) }
            )
            SupportInfoRow(
                icon = Icons.Filled.Email,
                label = emailLabel,
                value = config.supportEmail,
                onCopy = { onCopy(emailLabel, config.supportEmail) }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = ArenaOrange,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${stringResource(R.string.support_hours_label)}: ${config.supportHours}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextMuted
                )
            }
        }
    }
}

@Composable
private fun SupportInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ArenaSlate)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ArenaEmerald,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = ArenaTextMuted)
                Text(text = value, style = MaterialTheme.typography.bodyMedium, color = ArenaTextPrimary)
            }
        }
        IconButton(
            onClick = onCopy,
            modifier = Modifier.minimumInteractiveComponentSize()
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
private fun PlayerSupportTicketCard(ticket: SupportTicket) {
    val formattedDate = remember(ticket.updatedAtMillis) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
            .format(Date(ticket.updatedAtMillis))
    }
    val (statusLabel, statusBg, statusColor) = when (ticket.status) {
        TicketStatus.OPEN -> Triple("OPEN", ArenaOrangeContainer, ArenaOrange)
        TicketStatus.REPLIED -> Triple("REPLIED", ArenaControlSurface, ArenaTextPrimary)
        TicketStatus.RESOLVED -> Triple("RESOLVED", ArenaEmeraldSurface, ArenaEmerald)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_ticket_card_${ticket.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ticket.topic,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaOrange
                )
                Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = ticket.message,
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextPrimary
            )

            if (ticket.adminReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaEmeraldSurface,
                    border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.support_admin_reply_prefix),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaEmerald
                        )
                        Text(
                            text = ticket.adminReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaEmeraldText
                        )
                    }
                }
            }

            Text(
                text = formattedDate,
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextMuted
            )
        }
    }
}

@Composable
private fun FaqSectionCard() {
    val faqs = listOf(
        "How long does it take to add coins?" to "Send money to the payment receive account and submit a request with the Transaction ID. An admin will verify it and credit the coins to your account.",
        "Where do I find the Room ID & Password?" to "After joining a match, you can view and copy the Room ID and Password in one tap from the My Matches tab or directly on the match card.",
        "How long does a withdraw request take?" to "Submit a withdraw request with a valid UPI ID or mobile number, and an admin will review and process your payout."
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(title = stringResource(R.string.support_faq_title))

            faqs.forEach { (q, a) ->
                var expanded by rememberSaveable(q) { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaSlate,
                    border = BorderStroke(1.dp, ArenaBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { expanded = !expanded }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = q,
                                style = MaterialTheme.typography.titleSmall,
                                color = ArenaTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = ArenaOrange
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(
                                text = a,
                                style = MaterialTheme.typography.bodySmall,
                                color = ArenaTextSecondary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
