package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.ArenaTopBar
import com.example.ui.components.JoinMatchDialog
import com.example.ui.components.LogoutConfirmDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerCareScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.state.ArenaEvent
import com.example.ui.state.ArenaUiStatus
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeContainer
import com.example.ui.theme.ArenaTextMuted
import kotlinx.coroutines.launch

enum class ArenaRoute(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    MATCHES(
        route = "matches",
        labelRes = R.string.nav_matches,
        selectedIcon = Icons.Filled.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_tab_matches"
    ),
    MY_MATCHES(
        route = "my_matches",
        labelRes = R.string.nav_my_matches,
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_tab_my_matches"
    ),
    WALLET(
        route = "wallet",
        labelRes = R.string.nav_wallet,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_wallet"
    ),
    SUPPORT(
        route = "support",
        labelRes = R.string.nav_support,
        selectedIcon = Icons.Filled.SupportAgent,
        unselectedIcon = Icons.Outlined.SupportAgent,
        testTag = "nav_tab_support"
    )
}

@Composable
fun ArenaApp(viewModel: ArenaViewModel) {
    val uiStatus by viewModel.uiStatus.collectAsStateWithLifecycle()
    val pendingJoinMatch by viewModel.pendingJoinMatch.collectAsStateWithLifecycle()
    val walletForm by viewModel.walletForm.collectAsStateWithLifecycle()
    val forgotPasswordState by viewModel.forgotPasswordState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var pendingWalletNavigate by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ArenaEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.navigateToWalletAction) {
                            context.getString(R.string.go_to_wallet)
                        } else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.navigateToWalletAction) {
                        pendingWalletNavigate = true
                    }
                }
            }
        }
    }

    val onCopyFeedback: (String) -> Unit = { label ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.copied_to_clipboard, label),
                duration = SnackbarDuration.Short
            )
        }
    }

    when (val state = uiStatus) {
        ArenaUiStatus.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ArenaObsidian),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ArenaOrange)
            }
        }

        is ArenaUiStatus.Unauthenticated -> {
            Scaffold(
                containerColor = ArenaObsidian,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                AuthScreen(
                    config = state.config,
                    forgotPasswordState = forgotPasswordState,
                    onPlayerLogin = viewModel::onPlayerLogin,
                    onPlayerSignUp = viewModel::onPlayerSignUp,
                    onOpenForgotPassword = viewModel::onOpenForgotPassword,
                    onDismissForgotPassword = viewModel::onDismissForgotPassword,
                    onForgotMobileChanged = viewModel::onForgotMobileChanged,
                    onSendForgotPasswordOtp = viewModel::onSendForgotPasswordOtp,
                    onForgotOtpChanged = viewModel::onForgotOtpChanged,
                    onVerifyForgotPasswordOtp = viewModel::onVerifyForgotPasswordOtp,
                    onChangeForgotMobileStep = viewModel::onChangeForgotMobileStep,
                    onResetPasswordWithOtp = viewModel::onResetPasswordWithOtp,
                    onAdminLogin = viewModel::onAdminLogin,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        is ArenaUiStatus.AdminReady -> {
            AdminScreen(
                state = state,
                snackbarHostState = snackbarHostState,
                onCreateTournament = viewModel::onAdminCreateTournament,
                onUpdateTournament = viewModel::onAdminUpdateTournament,
                onUpdatePrizePoolList = viewModel::onAdminUpdatePrizePoolList,
                onUpdateTournamentRules = viewModel::onAdminUpdateTournamentRules,
                onDeleteTournament = viewModel::onAdminDeleteTournament,
                onUpdateConfig = viewModel::onAdminUpdateConfig,
                onAddCoinsToPlayer = viewModel::onAdminAddCoinsToPlayer,
                onBanPlayer = viewModel::onAdminBanPlayer,
                onUnbanPlayer = viewModel::onAdminUnbanPlayer,
                onProcessPaymentRequest = viewModel::onAdminProcessPaymentRequest,
                onReplyTicket = viewModel::onAdminReplyTicket,
                onCopyFeedback = onCopyFeedback,
                onLogoutClick = { showLogoutDialog = true }
            )
        }

        is ArenaUiStatus.PlayerReady -> {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            fun navigateToRoute(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            LaunchedEffect(pendingWalletNavigate) {
                if (pendingWalletNavigate) {
                    navigateToRoute(ArenaRoute.WALLET.route)
                    pendingWalletNavigate = false
                }
            }

            val joinedCount = state.joinedMatches.size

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
                        ArenaTopBar(
                            playerName = state.player.displayName,
                            balance = state.player.balance,
                            onWalletClick = { navigateToRoute(ArenaRoute.WALLET.route) },
                            onLogoutClick = { showLogoutDialog = true }
                        )
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = ArenaCard,
                                contentColor = ArenaOrange,
                                windowInsets = NavigationBarDefaults.windowInsets
                            ) {
                                ArenaRoute.entries.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == tab.route
                                    } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToRoute(tab.route) },
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                joinedCount = joinedCount
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ArenaOrange,
                                            selectedTextColor = ArenaOrange,
                                            indicatorColor = ArenaOrangeContainer,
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
                                contentColor = ArenaOrange,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .navigationBarsPadding()
                            ) {
                                ArenaRoute.entries.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == tab.route
                                    } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToRoute(tab.route) },
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                joinedCount = joinedCount
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ArenaOrange,
                                            selectedTextColor = ArenaOrange,
                                            indicatorColor = ArenaOrangeContainer,
                                            unselectedIconColor = ArenaTextMuted,
                                            unselectedTextColor = ArenaTextMuted
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ArenaRoute.MATCHES.route,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(ArenaRoute.MATCHES.route) {
                                MatchesScreen(
                                    matches = state.filteredMatches,
                                    selectedFilter = state.selectedFilter,
                                    onFilterSelected = viewModel::onFilterSelected,
                                    onJoinClick = viewModel::onJoinClicked,
                                    onCopyFeedback = onCopyFeedback
                                )
                            }
                            composable(ArenaRoute.MY_MATCHES.route) {
                                MyMatchesScreen(
                                    joinedMatches = state.joinedMatches,
                                    onBrowseMatchesClick = {
                                        navigateToRoute(ArenaRoute.MATCHES.route)
                                    },
                                    onCopyFeedback = onCopyFeedback
                                )
                            }
                            composable(ArenaRoute.WALLET.route) {
                                WalletScreen(
                                    player = state.player,
                                    referredPlayers = state.referredPlayers,
                                    balance = state.player.balance,
                                    config = state.config,
                                    totalDeposited = state.totalDeposited,
                                    totalWithdrawn = state.totalWithdrawn,
                                    formState = walletForm,
                                    transactions = state.filteredTransactions,
                                    paymentRequests = state.paymentRequests,
                                    hasAnyTransactions = state.transactions.isNotEmpty(),
                                    selectedTxFilter = state.selectedTxFilter,
                                    onTxFilterSelected = viewModel::onTxFilterSelected,
                                    onRequestAmountChanged = viewModel::onRequestAmountChanged,
                                    onRequestMethodChanged = viewModel::onRequestMethodChanged,
                                    onRequestReferenceChanged = viewModel::onRequestReferenceChanged,
                                    onSubmitCoinRequest = viewModel::onSubmitCoinRequest,
                                    onUpiIdChanged = viewModel::onUpiIdChanged,
                                    onWithdrawAmountChanged = viewModel::onWithdrawAmountChanged,
                                    onWithdrawMoneyClicked = viewModel::onWithdrawMoneyClicked,
                                    onClaimReferCode = viewModel::onClaimReferralCode,
                                    onCopyFeedback = onCopyFeedback
                                )
                            }
                            composable(ArenaRoute.SUPPORT.route) {
                                CustomerCareScreen(
                                    config = state.config,
                                    tickets = state.supportTickets,
                                    onSubmitTicket = viewModel::onSubmitSupportTicket,
                                    onCopyFeedback = onCopyFeedback
                                )
                            }
                        }
                    }
                }
            }

            pendingJoinMatch?.let { match ->
                JoinMatchDialog(
                    match = match,
                    initialUid = state.player.ffUid,
                    onDismiss = viewModel::onDismissJoinDialog,
                    onConfirm = viewModel::onConfirmJoin
                )
            }
        }
    }

    if (showLogoutDialog) {
        LogoutConfirmDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                viewModel.onLogout()
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: ArenaRoute,
    selected: Boolean,
    joinedCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val label = stringResource(tab.labelRes)
    if (tab == ArenaRoute.MY_MATCHES && joinedCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = ArenaEmerald,
                    contentColor = Color.Black
                ) {
                    Text(text = joinedCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
