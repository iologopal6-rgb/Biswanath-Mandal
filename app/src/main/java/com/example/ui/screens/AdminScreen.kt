package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ArenaConfig
import com.example.data.repository.CoinPaymentRequest
import com.example.data.repository.JoinedPlayerRecord
import com.example.data.repository.PaymentRequestStatus
import com.example.data.repository.PaymentRequestType
import com.example.data.repository.PlayerAccount
import com.example.data.repository.PrizePoolTier
import com.example.data.repository.SupportTicket
import com.example.data.repository.TicketStatus
import com.example.data.repository.TournamentMatch
import com.example.ui.components.PaymentQrCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.components.copyPickedQrImageToInternalStorage
import com.example.ui.state.ArenaUiStatus
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaDanger
import com.example.ui.theme.ArenaDangerContainer
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaEmeraldSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeContainer
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminTab(
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
) {
    TOURNAMENTS(R.string.admin_tab_tournaments, Icons.Filled.SportsEsports, "admin_tab_tournaments"),
    PLAYERS(R.string.admin_tab_players, Icons.Filled.Groups, "admin_tab_players"),
    PAYMENTS(R.string.admin_tab_payments, Icons.Filled.AccountBalanceWallet, "admin_tab_payments"),
    SUPPORT(R.string.admin_tab_support, Icons.Filled.SupportAgent, "admin_tab_support")
}

@Composable
fun AdminScreen(
    state: ArenaUiStatus.AdminReady,
    snackbarHostState: SnackbarHostState,
    onCreateTournament: (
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
        prizePoolList: List<PrizePoolTier>
    ) -> Unit,
    onUpdateTournament: (
        match: TournamentMatch,
        newTitle: String,
        newTimeLabel: String,
        newEntryFee: Int,
        newPrizePool: Int,
        newPerKill: Int,
        newMaxSlots: Int,
        newRoomId: String,
        newRoomPass: String,
        newPrizePoolList: List<PrizePoolTier>
    ) -> Unit,
    onUpdatePrizePoolList: (matchId: Int, newPrizePool: Int, tiers: List<PrizePoolTier>) -> Unit,
    onDeleteTournament: (Int) -> Unit,
    onUpdateConfig: (ArenaConfig) -> Unit,
    onAddCoinsToPlayer: (playerId: Long, playerName: String, amount: Int, note: String) -> Unit,
    onProcessPaymentRequest: (requestId: Long, approve: Boolean, note: String) -> Unit,
    onReplyTicket: (ticketId: Long, reply: String, markResolved: Boolean) -> Unit,
    onCopyFeedback: (String) -> Unit,
    onLogoutClick: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(AdminTab.TOURNAMENTS) }
    var editingMatch by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingPrizePoolMatchId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    val joinedPlayersCount = state.joinedPlayers.size
    val pendingRequestsCount = state.paymentRequests.count { it.status == PaymentRequestStatus.PENDING }
    val openTicketsCount = state.supportTickets.count { it.status == TicketStatus.OPEN }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ArenaObsidian,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ArenaCard)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = stringResource(R.string.cd_admin_badge),
                                tint = ArenaEmerald,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.admin_panel_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ArenaEmerald
                            )
                        }

                        IconButton(
                            onClick = onLogoutClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.cd_logout),
                                tint = ArenaTextSecondary
                            )
                        }
                    }
                    HorizontalDivider(thickness = 2.dp, color = ArenaEmerald)
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ArenaCard,
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val badgeCount = when (tab) {
                                AdminTab.PLAYERS -> joinedPlayersCount
                                AdminTab.PAYMENTS -> pendingRequestsCount
                                AdminTab.SUPPORT -> openTicketsCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { AdminTabIcon(tab, badgeCount) },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ArenaEmerald,
                                    selectedTextColor = ArenaEmerald,
                                    indicatorColor = ArenaEmeraldSurface,
                                    unselectedIconColor = ArenaTextMuted,
                                    unselectedTextColor = ArenaTextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ArenaCard,
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                    ) {
                        AdminTab.entries.forEach { tab ->
                            val badgeCount = when (tab) {
                                AdminTab.PLAYERS -> joinedPlayersCount
                                AdminTab.PAYMENTS -> pendingRequestsCount
                                AdminTab.SUPPORT -> openTicketsCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { AdminTabIcon(tab, badgeCount) },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ArenaEmerald,
                                    selectedTextColor = ArenaEmerald,
                                    indicatorColor = ArenaEmeraldSurface,
                                    unselectedIconColor = ArenaTextMuted,
                                    unselectedTextColor = ArenaTextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (selectedTab) {
                        AdminTab.TOURNAMENTS -> AdminTournamentsTab(
                            matches = state.matches,
                            joinedPlayers = state.joinedPlayers,
                            onCreateClick = { showCreateDialog = true },
                            onEditClick = { editingMatch = it.id },
                            onEditPrizePoolClick = { editingPrizePoolMatchId = it.id },
                            onDeleteClick = { onDeleteTournament(it.id) },
                            onCopyFeedback = onCopyFeedback
                        )

                        AdminTab.PLAYERS -> AdminPlayersTab(
                            matches = state.matches,
                            players = state.players,
                            joinedPlayers = state.joinedPlayers,
                            onCopyFeedback = onCopyFeedback
                        )

                        AdminTab.PAYMENTS -> AdminPaymentsTab(
                            config = state.config,
                            players = state.players,
                            requests = state.paymentRequests,
                            snackbarHostState = snackbarHostState,
                            onSaveConfig = onUpdateConfig,
                            onAddCoins = onAddCoinsToPlayer,
                            onProcessRequest = onProcessPaymentRequest,
                            onCopyFeedback = onCopyFeedback
                        )

                        AdminTab.SUPPORT -> AdminSupportTab(
                            config = state.config,
                            tickets = state.supportTickets,
                            onSaveSupportConfig = onUpdateConfig,
                            onReplyTicket = onReplyTicket
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TournamentEditorDialog(
            existingMatch = null,
            onDismiss = { showCreateDialog = false },
            onCreate = onCreateTournament,
            onUpdate = onUpdateTournament
        )
    }

    val matchToEdit = editingMatch?.let { id -> state.matches.firstOrNull { it.id == id } }
    if (matchToEdit != null) {
        TournamentEditorDialog(
            existingMatch = matchToEdit,
            onDismiss = { editingMatch = null },
            onCreate = onCreateTournament,
            onUpdate = onUpdateTournament
        )
    }

    val prizePoolMatchToEdit = editingPrizePoolMatchId?.let { id -> state.matches.firstOrNull { it.id == id } }
    if (prizePoolMatchToEdit != null) {
        PrizePoolEditorDialog(
            match = prizePoolMatchToEdit,
            onDismiss = { editingPrizePoolMatchId = null },
            onSave = onUpdatePrizePoolList
        )
    }
}

@Composable
private fun AdminTabIcon(tab: AdminTab, badgeCount: Int) {
    val label = stringResource(tab.labelRes)
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = ArenaOrange, contentColor = Color.White) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = tab.icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = tab.icon, contentDescription = label)
    }
}

@Composable
private fun AdminTournamentsTab(
    matches: List<TournamentMatch>,
    joinedPlayers: List<JoinedPlayerRecord>,
    onCreateClick: () -> Unit,
    onEditClick: (TournamentMatch) -> Unit,
    onEditPrizePoolClick: (TournamentMatch) -> Unit,
    onDeleteClick: (TournamentMatch) -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
    ) {
        item {
            Button(
                onClick = onCreateClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("admin_create_tournament_button")
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.admin_create_tournament), style = MaterialTheme.typography.labelLarge)
            }
        }

        items(items = matches, key = { it.id }) { match ->
            val matchJoined = joinedPlayers.filter { it.matchId == match.id }
            var showJoinedList by rememberSaveable(match.id) { mutableStateOf(false) }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = match.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = ArenaTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = RoundedCornerShape(6.dp), color = ArenaOrange) {
                            Text(
                                text = match.mode,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = ArenaEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = match.timeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArenaEmerald
                        )
                    }

                    Text(
                        text = "Prize: ₹${match.prizePool} • Fee: ₹${match.entryFee} • Slots: ${match.joinedSlots}/${match.maxSlots} • Room: ${match.roomId}/${match.roomPass}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextMuted
                    )

                    if (matchJoined.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showJoinedList = !showJoinedList },
                            border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_toggle_match_players_${match.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = if (showJoinedList) {
                                    stringResource(R.string.admin_hide_joined_players)
                                } else {
                                    stringResource(R.string.admin_view_joined_players, matchJoined.size)
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Icon(
                                imageVector = if (showJoinedList) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (showJoinedList) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ArenaObsidian.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, ArenaBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    matchJoined.forEachIndexed { idx, record ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${idx + 1}. ${record.playerName}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = ArenaTextPrimary
                                                )
                                                Text(
                                                    text = "Game ID: ${record.gameId}",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = ChakraPetchFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = ArenaEmerald
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboardManager.setText(AnnotatedString(record.gameId))
                                                    onCopyFeedback("Game ID (${record.gameId})")
                                                },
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
                                        if (idx < matchJoined.lastIndex) {
                                            HorizontalDivider(color = ArenaBorder.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onEditClick(match) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaEmerald,
                                contentColor = ArenaObsidian
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("admin_edit_match_${match.id}")
                        ) {
                            Icon(imageVector = Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = stringResource(R.string.admin_edit_tournament),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { onEditPrizePoolClick(match) },
                            border = BorderStroke(1.dp, ArenaOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_edit_prize_pool_${match.id}")
                        ) {
                            Icon(imageVector = Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = stringResource(R.string.admin_edit_prize_pool),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { onDeleteClick(match) },
                            border = BorderStroke(1.dp, ArenaDanger),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaDanger),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_delete_match_${match.id}")
                        ) {
                            Icon(imageVector = Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.admin_delete_tournament))
                        }
                    }
                }
            }
        }
    }
}

private enum class AdminPlayersViewMode {
    MATCH_JOINED,
    ALL_APP_PLAYERS
}

@Composable
private fun AdminPlayersTab(
    matches: List<TournamentMatch>,
    players: List<PlayerAccount>,
    joinedPlayers: List<JoinedPlayerRecord>,
    onCopyFeedback: (String) -> Unit
) {
    var viewMode by rememberSaveable { mutableStateOf(AdminPlayersViewMode.MATCH_JOINED) }
    var selectedMatchId by rememberSaveable { mutableStateOf<Int?>(null) }

    val filteredJoined = if (selectedMatchId == null) {
        joinedPlayers
    } else {
        joinedPlayers.filter { it.matchId == selectedMatchId }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = if (viewMode == AdminPlayersViewMode.MATCH_JOINED) {
                        stringResource(R.string.admin_joined_players_title, filteredJoined.size)
                    } else {
                        stringResource(R.string.admin_app_players_title, players.size)
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = viewMode == AdminPlayersViewMode.MATCH_JOINED,
                        onClick = { viewMode = AdminPlayersViewMode.MATCH_JOINED },
                        label = {
                            Text(
                                text = stringResource(R.string.admin_players_filter_match_joined, joinedPlayers.size),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ArenaCard,
                            labelColor = ArenaTextMuted,
                            selectedContainerColor = ArenaEmerald,
                            selectedLabelColor = ArenaObsidian
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = viewMode == AdminPlayersViewMode.MATCH_JOINED,
                            borderColor = ArenaBorder,
                            selectedBorderColor = ArenaEmerald
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_players_mode_joined")
                    )

                    FilterChip(
                        selected = viewMode == AdminPlayersViewMode.ALL_APP_PLAYERS,
                        onClick = { viewMode = AdminPlayersViewMode.ALL_APP_PLAYERS },
                        label = {
                            Text(
                                text = stringResource(R.string.admin_players_filter_all_app, players.size),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ArenaCard,
                            labelColor = ArenaTextMuted,
                            selectedContainerColor = ArenaOrange,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = viewMode == AdminPlayersViewMode.ALL_APP_PLAYERS,
                            borderColor = ArenaBorder,
                            selectedBorderColor = ArenaOrange
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_players_mode_all")
                    )
                }

                if (viewMode == AdminPlayersViewMode.MATCH_JOINED && matches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedMatchId == null,
                            onClick = { selectedMatchId = null },
                            label = {
                                Text(
                                    text = stringResource(R.string.admin_all_matches_filter),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ArenaSlate,
                                labelColor = ArenaTextMuted,
                                selectedContainerColor = ArenaOrange,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_joined_match_filter_all")
                        )

                        matches.forEach { match ->
                            val selected = selectedMatchId == match.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMatchId = match.id },
                                label = {
                                    Text(
                                        text = match.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSlate,
                                    labelColor = ArenaTextMuted,
                                    selectedContainerColor = ArenaOrange,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_joined_match_filter_${match.id}")
                            )
                        }
                    }
                }
            }
        }

        if (viewMode == AdminPlayersViewMode.MATCH_JOINED) {
            if (filteredJoined.isEmpty()) {
                item {
                    AdminEmptyPlayersCard(message = stringResource(R.string.admin_no_joined_players))
                }
            } else {
                items(items = filteredJoined, key = { "joined_${it.registrationId}" }) { record ->
                    AdminJoinedPlayerCard(
                        record = record,
                        onCopyGameId = { gameId ->
                            onCopyFeedback("Game ID ($gameId)")
                        }
                    )
                }
            }
        } else {
            if (players.isEmpty()) {
                item {
                    AdminEmptyPlayersCard(message = stringResource(R.string.admin_no_app_players))
                }
            } else {
                items(items = players, key = { "player_${it.id}" }) { player ->
                    AdminAppPlayerCard(
                        player = player,
                        onCopyGameId = { gameId ->
                            onCopyFeedback("Game ID ($gameId)")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminEmptyPlayersCard(message: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Groups,
                contentDescription = null,
                tint = ArenaTextMuted,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextMuted
            )
        }
    }
}

@Composable
private fun AdminJoinedPlayerCard(
    record: JoinedPlayerRecord,
    onCopyGameId: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val formattedDate = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        .format(Date(record.joinedAtMillis))

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_joined_player_card_${record.registrationId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = ArenaOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = record.playerName,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArenaTextPrimary
                        )
                        if (record.playerIdentifier.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.admin_player_account_label, record.playerIdentifier),
                                style = MaterialTheme.typography.bodySmall,
                                color = ArenaTextMuted
                            )
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = ArenaOrangeContainer) {
                    Text(
                        text = record.matchTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (record.matchTimeLabel.isNotBlank()) {
                Text(
                    text = "${record.matchTimeLabel} • $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArenaEmeraldSurface,
                border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.admin_player_game_id_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaEmerald
                        )
                        Text(
                            text = record.gameId,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("admin_joined_game_id_${record.registrationId}")
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(record.gameId))
                            onCopyGameId(record.gameId)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_copy_joined_game_id_${record.registrationId}")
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
        }
    }
}

@Composable
private fun AdminAppPlayerCard(
    player: PlayerAccount,
    onCopyGameId: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val formattedDate = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        .format(Date(player.createdAtMillis))

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_app_player_card_${player.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = ArenaEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = ArenaTextPrimary
                        )
                        Text(
                            text = "${stringResource(R.string.admin_player_account_label, player.identifier)} • $formattedDate",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaTextMuted
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = ArenaEmeraldSurface) {
                    Text(
                        text = "₹${player.balance}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ArenaEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ArenaObsidian.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, ArenaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.admin_player_game_id_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaTextMuted
                        )
                        Text(
                            text = player.ffUid,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("admin_app_game_id_${player.id}")
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(player.ffUid))
                            onCopyGameId(player.ffUid)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_copy_app_game_id_${player.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy),
                            tint = ArenaOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class AdminRequestFilter(val labelRes: Int) {
    ALL(R.string.admin_req_filter_all),
    PENDING(R.string.admin_req_filter_pending),
    WITHDRAW(R.string.admin_req_filter_withdraw),
    DEPOSIT(R.string.admin_req_filter_deposit)
}

@Composable
private fun AdminPaymentsTab(
    config: ArenaConfig,
    players: List<PlayerAccount>,
    requests: List<CoinPaymentRequest>,
    snackbarHostState: SnackbarHostState,
    onSaveConfig: (ArenaConfig) -> Unit,
    onAddCoins: (playerId: Long, playerName: String, amount: Int, note: String) -> Unit,
    onProcessRequest: (requestId: Long, approve: Boolean, note: String) -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    var upiId by rememberSaveable(config.receiveUpiId) { mutableStateOf(config.receiveUpiId) }
    var mobileNumber by rememberSaveable(config.receiveMobileNumber) { mutableStateOf(config.receiveMobileNumber) }
    var receiveNote by rememberSaveable(config.receiveNote) { mutableStateOf(config.receiveNote) }
    var qrEnabled by rememberSaveable(config.qrEnabled) { mutableStateOf(config.qrEnabled) }
    var qrLabel by rememberSaveable(config.qrLabel) { mutableStateOf(config.qrLabel) }
    var customQrPath by rememberSaveable(config.customQrImagePath) { mutableStateOf(config.customQrImagePath) }

    var selectedPlayerId by rememberSaveable(players.firstOrNull()?.id) {
        mutableStateOf(players.firstOrNull()?.id ?: 0L)
    }
    var coinAmountText by rememberSaveable { mutableStateOf("") }
    var coinNote by rememberSaveable { mutableStateOf("") }
    var selectedRequestFilter by rememberSaveable { mutableStateOf(AdminRequestFilter.ALL) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = copyPickedQrImageToInternalStorage(context, uri)
            if (savedPath != null) {
                customQrPath = savedPath
                onSaveConfig(
                    config.copy(
                        receiveUpiId = upiId,
                        receiveMobileNumber = mobileNumber,
                        receiveNote = receiveNote,
                        qrEnabled = true,
                        qrLabel = qrLabel,
                        customQrImagePath = savedPath
                    )
                )
                qrEnabled = true
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.admin_qr_upload_success))
                }
            }
        }
    }

    val filteredRequests = when (selectedRequestFilter) {
        AdminRequestFilter.ALL -> requests
        AdminRequestFilter.PENDING -> requests.filter { it.status == PaymentRequestStatus.PENDING }
        AdminRequestFilter.WITHDRAW -> requests.filter { it.requestType == PaymentRequestType.WITHDRAW }
        AdminRequestFilter.DEPOSIT -> requests.filter { it.requestType == PaymentRequestType.DEPOSIT }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
    ) {
        // 1. Receive Account & QR Code Settings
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
                    SectionHeader(title = stringResource(R.string.admin_receive_settings_title))

                    // QR Code ON/OFF Toggle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (qrEnabled) ArenaEmeraldSurface else ArenaObsidian.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (qrEnabled) ArenaEmerald.copy(alpha = 0.6f) else ArenaBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = if (qrEnabled) ArenaEmerald else ArenaTextMuted,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.admin_qr_toggle_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ArenaTextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.admin_qr_toggle_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArenaTextMuted
                                )
                            }
                            Switch(
                                checked = qrEnabled,
                                onCheckedChange = { enabled ->
                                    qrEnabled = enabled
                                    onSaveConfig(
                                        config.copy(
                                            receiveUpiId = upiId,
                                            receiveMobileNumber = mobileNumber,
                                            receiveNote = receiveNote,
                                            qrEnabled = enabled,
                                            qrLabel = qrLabel,
                                            customQrImagePath = customQrPath
                                        )
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ArenaObsidian,
                                    checkedTrackColor = ArenaEmerald,
                                    uncheckedThumbColor = ArenaTextMuted,
                                    uncheckedTrackColor = ArenaSlate
                                ),
                                modifier = Modifier.testTag("admin_qr_toggle_switch")
                            )
                        }
                    }

                    if (qrEnabled) {
                        PaymentQrCard(
                            upiId = upiId,
                            qrLabel = qrLabel,
                            customQrImagePath = customQrPath,
                            qrSize = 152.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    qrPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ArenaEmerald),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_upload_qr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = stringResource(R.string.admin_qr_upload_button),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            if (customQrPath.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        customQrPath = ""
                                        onSaveConfig(
                                            config.copy(
                                                receiveUpiId = upiId,
                                                receiveMobileNumber = mobileNumber,
                                                receiveNote = receiveNote,
                                                qrEnabled = qrEnabled,
                                                qrLabel = qrLabel,
                                                customQrImagePath = ""
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_reset_auto_qr_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        tint = ArenaOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = stringResource(R.string.admin_qr_reset_auto),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaOrange
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = qrLabel,
                        onValueChange = { qrLabel = it.take(40) },
                        label = { Text(stringResource(R.string.admin_qr_label_input)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_qr_label_input")
                    )

                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text(stringResource(R.string.admin_receive_upi_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_receive_upi_input")
                    )

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { mobileNumber = it },
                        label = { Text(stringResource(R.string.admin_receive_mobile_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_receive_mobile_input")
                    )

                    OutlinedTextField(
                        value = receiveNote,
                        onValueChange = { receiveNote = it },
                        label = { Text(stringResource(R.string.admin_receive_note_label)) },
                        minLines = 2,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    receiveUpiId = upiId,
                                    receiveMobileNumber = mobileNumber,
                                    receiveNote = receiveNote,
                                    qrEnabled = qrEnabled,
                                    qrLabel = qrLabel,
                                    customQrImagePath = customQrPath
                                )
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaEmerald, contentColor = ArenaObsidian),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_save_receive_config_button")
                    ) {
                        Text(stringResource(R.string.admin_save_config_button), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 2. Direct Add Coins to Player Account
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ArenaCard),
                border = BorderStroke(1.dp, ArenaOrange.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(title = stringResource(R.string.admin_direct_add_coins_title))

                    Text(
                        text = stringResource(R.string.admin_select_player_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaTextSecondary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        players.forEach { player ->
                            val selected = player.id == selectedPlayerId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedPlayerId = player.id },
                                label = {
                                    Text("${player.displayName} (₹${player.balance})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ArenaSlate,
                                    labelColor = ArenaTextMuted,
                                    selectedContainerColor = ArenaOrange,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_select_player_${player.id}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = coinAmountText,
                        onValueChange = { coinAmountText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text(stringResource(R.string.admin_coin_amount_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_direct_coin_amount_input")
                    )

                    OutlinedTextField(
                        value = coinNote,
                        onValueChange = { coinNote = it.take(80) },
                        label = { Text(stringResource(R.string.admin_coin_note_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val selectedPlayer = players.firstOrNull { it.id == selectedPlayerId }
                    Button(
                        onClick = {
                            if (selectedPlayer != null) {
                                val amt = coinAmountText.toIntOrNull() ?: 0
                                onAddCoins(selectedPlayer.id, selectedPlayer.displayName, amt, coinNote)
                                if (amt > 0) {
                                    coinAmountText = ""
                                    coinNote = ""
                                }
                            }
                        },
                        enabled = selectedPlayer != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_add_coins_submit_button")
                    ) {
                        Text(stringResource(R.string.admin_add_coins_button), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 3. Pending Coin & Withdraw Requests (with Player UPI ID highlight & copy)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.admin_pending_requests_title))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminRequestFilter.entries.forEach { filter ->
                        val selected = filter == selectedRequestFilter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRequestFilter = filter },
                            label = {
                                Text(
                                    text = stringResource(filter.labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ArenaCard,
                                labelColor = ArenaTextMuted,
                                selectedContainerColor = ArenaEmerald,
                                selectedLabelColor = ArenaObsidian
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ArenaBorder,
                                selectedBorderColor = ArenaEmerald
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_req_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredRequests.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.admin_no_requests),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArenaTextMuted
                )
            }
        } else {
            items(items = filteredRequests, key = { it.id }) { req ->
                AdminPaymentRequestCard(
                    request = req,
                    onCopyAccount = { label, value ->
                        onCopyFeedback("$label ($value)")
                    },
                    onApprove = { onProcessRequest(req.id, true, "Approved by Admin") },
                    onReject = { onProcessRequest(req.id, false, "Rejected by Admin") }
                )
            }
        }
    }
}

@Composable
private fun AdminPaymentRequestCard(
    request: CoinPaymentRequest,
    onCopyAccount: (label: String, value: String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val isWithdraw = request.requestType == PaymentRequestType.WITHDRAW
    val typeLabel = if (isWithdraw) "Withdraw" else "Coin Add"
    val (statusLabel, statusBg, statusColor) = when (request.status) {
        PaymentRequestStatus.PENDING -> Triple("PENDING", ArenaOrangeContainer, ArenaOrange)
        PaymentRequestStatus.APPROVED -> Triple("APPROVED", ArenaEmeraldSurface, ArenaEmerald)
        PaymentRequestStatus.REJECTED -> Triple("REJECTED", ArenaDangerContainer, ArenaDanger)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(
            width = 1.dp,
            color = if (isWithdraw) ArenaOrange.copy(alpha = 0.6f) else ArenaBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_request_card_${request.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${request.playerName} • $typeLabel (₹${request.amount})",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaTextPrimary,
                    modifier = Modifier.weight(1f)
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

            // Prominent copyable Player UPI ID box for withdrawals (and Txn Ref for deposits)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isWithdraw) ArenaOrangeContainer else ArenaObsidian.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (isWithdraw) ArenaOrange.copy(alpha = 0.55f) else ArenaBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isWithdraw) {
                                stringResource(R.string.admin_player_upi_label)
                            } else {
                                stringResource(R.string.admin_player_txn_label)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWithdraw) ArenaOrange else ArenaTextMuted
                        )
                        Text(
                            text = if (isWithdraw) {
                                request.paymentAccount
                            } else {
                                "${request.paymentMethod}: ${request.paymentAccount}"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("admin_request_account_${request.id}")
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(request.paymentAccount))
                            val label = if (isWithdraw) "UPI ID" else "Txn Ref"
                            onCopyAccount(label, request.paymentAccount)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_copy_upi_${request.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy),
                            tint = if (isWithdraw) ArenaOrange else ArenaEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (request.status == PaymentRequestStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaEmerald, contentColor = ArenaObsidian),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_approve_req_${request.id}")
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(stringResource(R.string.admin_approve))
                    }

                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, ArenaDanger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaDanger),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_reject_req_${request.id}")
                    ) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(stringResource(R.string.admin_reject))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSupportTab(
    config: ArenaConfig,
    tickets: List<SupportTicket>,
    onSaveSupportConfig: (ArenaConfig) -> Unit,
    onReplyTicket: (ticketId: Long, reply: String, markResolved: Boolean) -> Unit
) {
    var helpline by rememberSaveable(config.supportHelpline) { mutableStateOf(config.supportHelpline) }
    var email by rememberSaveable(config.supportEmail) { mutableStateOf(config.supportEmail) }
    var hours by rememberSaveable(config.supportHours) { mutableStateOf(config.supportHours) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
    ) {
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
                    SectionHeader(title = stringResource(R.string.support_helpline_title))

                    OutlinedTextField(
                        value = helpline,
                        onValueChange = { helpline = it },
                        label = { Text(stringResource(R.string.support_helpline_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.support_email_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it },
                        label = { Text(stringResource(R.string.support_hours_label)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveSupportConfig(
                                config.copy(
                                    supportHelpline = helpline,
                                    supportEmail = email,
                                    supportHours = hours
                                )
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaEmerald, contentColor = ArenaObsidian),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_save_support_config_button")
                    ) {
                        Text(stringResource(R.string.admin_save_config_button), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.admin_support_tickets_title))
        }

        if (tickets.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.support_no_tickets),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArenaTextMuted
                )
            }
        } else {
            items(items = tickets, key = { it.id }) { ticket ->
                AdminTicketCard(ticket = ticket, onReply = onReplyTicket)
            }
        }
    }
}

@Composable
private fun AdminTicketCard(
    ticket: SupportTicket,
    onReply: (ticketId: Long, reply: String, markResolved: Boolean) -> Unit
) {
    var replyText by rememberSaveable(ticket.id, ticket.adminReply) { mutableStateOf(ticket.adminReply) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth()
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
                    text = "${ticket.playerName} • ${ticket.topic}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaOrange
                )
                Text(
                    text = ticket.status.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ticket.status == TicketStatus.RESOLVED) ArenaEmerald else ArenaTextMuted
                )
            }

            Text(
                text = ticket.message,
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextPrimary
            )

            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it.take(300) },
                label = { Text(stringResource(R.string.admin_reply_label)) },
                minLines = 2,
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_reply_input_${ticket.id}")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onReply(ticket.id, replyText, false) },
                    colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_send_reply_${ticket.id}")
                ) {
                    Text(stringResource(R.string.admin_send_reply), style = MaterialTheme.typography.labelSmall)
                }

                Button(
                    onClick = {
                        val finalReply = replyText.ifBlank { "Resolved." }
                        onReply(ticket.id, finalReply, true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArenaEmerald, contentColor = ArenaObsidian),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_resolve_ticket_${ticket.id}")
                ) {
                    Text(stringResource(R.string.admin_mark_resolved), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
