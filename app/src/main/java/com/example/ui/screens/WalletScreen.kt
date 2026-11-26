package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ArenaConfig
import com.example.data.repository.ArenaRepository
import com.example.data.repository.CoinPaymentRequest
import com.example.data.repository.PaymentRequestStatus
import com.example.data.repository.PaymentRequestType
import com.example.data.repository.PlayerAccount
import com.example.data.repository.TransactionType
import com.example.data.repository.WalletTransaction
import com.example.ui.components.PaymentQrCard
import com.example.ui.components.PaymentQrZoomDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.components.buildUpiPaymentUri
import com.example.ui.state.WalletFormState
import com.example.ui.state.WalletTransactionFilter
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaControlSurface
import com.example.ui.theme.ArenaDanger
import com.example.ui.theme.ArenaDangerContainer
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaEmeraldSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeContainer
import com.example.ui.theme.ArenaOrangeDeep
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    player: PlayerAccount,
    referredPlayers: List<PlayerAccount>,
    balance: Int,
    config: ArenaConfig,
    totalDeposited: Int,
    totalWithdrawn: Int,
    formState: WalletFormState,
    transactions: List<WalletTransaction>,
    paymentRequests: List<CoinPaymentRequest>,
    hasAnyTransactions: Boolean,
    selectedTxFilter: WalletTransactionFilter,
    onTxFilterSelected: (WalletTransactionFilter) -> Unit,
    onRequestAmountChanged: (String) -> Unit,
    onRequestMethodChanged: (String) -> Unit,
    onRequestReferenceChanged: (String) -> Unit,
    onSubmitCoinRequest: () -> Unit,
    onUpiIdChanged: (String) -> Unit,
    onWithdrawAmountChanged: (String) -> Unit,
    onWithdrawMoneyClicked: () -> Unit,
    onClaimReferCode: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val historyItemIndex = if (paymentRequests.isEmpty()) 4 else 5 + paymentRequests.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            item {
                WalletBalanceHeroCard(
                    balance = balance,
                    totalDeposited = totalDeposited,
                    totalWithdrawn = totalWithdrawn,
                    onViewHistoryClick = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(historyItemIndex)
                        }
                    }
                )
            }

            item {
                ReferAndEarnCard(
                    player = player,
                    referredPlayers = referredPlayers,
                    onClaimReferCode = onClaimReferCode,
                    onCopyFeedback = onCopyFeedback
                )
            }

            item {
                PaymentReceiveAndCoinRequestCard(
                    config = config,
                    amountText = formState.requestAmountText,
                    selectedMethod = formState.requestMethod,
                    referenceText = formState.requestReferenceText,
                    onAmountChanged = onRequestAmountChanged,
                    onMethodChanged = onRequestMethodChanged,
                    onReferenceChanged = onRequestReferenceChanged,
                    onSubmitRequest = onSubmitCoinRequest,
                    onCopyFeedback = onCopyFeedback
                )
            }

            item {
                WithdrawRequestCard(
                    upiText = formState.upiIdText,
                    amountText = formState.withdrawAmountText,
                    onUpiChanged = onUpiIdChanged,
                    onAmountChanged = onWithdrawAmountChanged,
                    onWithdrawClick = onWithdrawMoneyClicked
                )
            }

            if (paymentRequests.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.wallet_requests_status_title))
                }
                items(
                    items = paymentRequests,
                    key = { "req_${it.id}" }
                ) { req ->
                    PlayerRequestStatusCard(request = req)
                }
            }

            item {
                TransactionHistoryHeader(
                    selectedFilter = selectedTxFilter,
                    totalDeposited = totalDeposited,
                    totalWithdrawn = totalWithdrawn,
                    onFilterSelected = onTxFilterSelected
                )
            }

            if (transactions.isEmpty()) {
                item {
                    EmptyTransactionsCard(
                        message = if (hasAnyTransactions) {
                            stringResource(R.string.tx_filter_empty)
                        } else {
                            stringResource(R.string.wallet_history_empty)
                        }
                    )
                }
            } else {
                items(
                    items = transactions,
                    key = { "tx_${it.id}" }
                ) { tx ->
                    TransactionRowCard(transaction = tx)
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun WalletBalanceHeroCard(
    balance: Int,
    totalDeposited: Int,
    totalWithdrawn: Int,
    onViewHistoryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(ArenaOrange, ArenaOrangeDeep))
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.25f)
            ) {
                Text(
                    text = stringResource(R.string.wallet_demo_badge),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ChakraPetchFontFamily
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Text(
                text = stringResource(R.string.wallet_total_balance),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
            Text(
                text = "₹ $balance",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                modifier = Modifier.testTag("wallet_hero_balance")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroSummaryPill(
                    label = stringResource(R.string.wallet_total_deposits),
                    amount = "₹$totalDeposited",
                    modifier = Modifier.weight(1f)
                )
                HeroSummaryPill(
                    label = stringResource(R.string.wallet_total_withdrawals),
                    amount = "₹$totalWithdrawn",
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = onViewHistoryClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.18f),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("view_history_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.wallet_view_history),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun HeroSummaryPill(
    label: String,
    amount: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.22f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun ReferAndEarnCard(
    player: PlayerAccount,
    referredPlayers: List<PlayerAccount>,
    onClaimReferCode: (String) -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var claimCodeInput by rememberSaveable { mutableStateOf("") }
    val myReferCode = player.referralCode.ifBlank { ArenaRepository.formatPlayerReferCode(player.id) }
    val bonusEarned = referredPlayers.size * ArenaRepository.REFERRAL_BONUS_COINS

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaOrange.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_refer_earn_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = ArenaOrange,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.refer_earn_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ArenaTextPrimary
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = ArenaOrangeContainer) {
                    Text(
                        text = stringResource(R.string.refer_earn_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaOrange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.refer_earn_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaObsidian.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.refer_your_code_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextMuted
                    )
                    Text(
                        text = myReferCode,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ArenaEmerald,
                        modifier = Modifier.testTag("wallet_my_refer_code")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(myReferCode))
                                onCopyFeedback("Refer Code ($myReferCode)")
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ArenaEmerald),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_copy_refer_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.refer_copy_code_button),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Button(
                            onClick = {
                                val shareText = context.getString(R.string.refer_share_message, myReferCode)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                val launched = runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    clipboardManager.setText(AnnotatedString(myReferCode))
                                    onCopyFeedback("Refer Code ($myReferCode)")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaOrange,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_share_refer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.refer_share_button),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaSlate,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.refer_friends_joined_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaTextMuted
                        )
                        Text(
                            text = "${referredPlayers.size}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArenaTextPrimary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaEmeraldSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.refer_bonus_earned_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaEmerald
                        )
                        Text(
                            text = "₹$bonusEarned",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArenaEmerald
                        )
                    }
                }
            }

            if (player.referredByCode.isBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.refer_claim_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaTextPrimary
                    )
                    OutlinedTextField(
                        value = claimCodeInput,
                        onValueChange = { claimCodeInput = it.take(32) },
                        label = { Text(stringResource(R.string.auth_refer_code_label)) },
                        placeholder = { Text(stringResource(R.string.auth_refer_code_hint)) },
                        singleLine = true,
                        colors = arenaTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_refer_code_input")
                    )
                    Button(
                        onClick = {
                            onClaimReferCode(claimCodeInput)
                            claimCodeInput = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaEmerald,
                            contentColor = ArenaObsidian
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("wallet_claim_refer_button")
                    ) {
                        Text(
                            text = stringResource(R.string.refer_claim_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaEmeraldSurface,
                    border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = ArenaEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.refer_claimed_badge,
                                    player.referredByCode,
                                    player.referralBonusAmount
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = ArenaEmerald
                            )
                            if (player.referredByName.isNotBlank() &&
                                !player.referredByName.equals(player.referredByCode, ignoreCase = true)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.admin_player_referred_by_format,
                                        player.referredByName,
                                        player.referredByCode
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArenaTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (referredPlayers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.refer_friends_list_title, referredPlayers.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaOrange
                    )
                    referredPlayers.forEach { friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArenaObsidian.copy(alpha = 0.5f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArenaTextPrimary
                                )
                                Text(
                                    text = "FF ID: ${friend.ffUid}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArenaTextMuted
                                )
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = ArenaEmeraldSurface) {
                                Text(
                                    text = "+₹${ArenaRepository.REFERRAL_BONUS_COINS} Bonus",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentReceiveAndCoinRequestCard(
    config: ArenaConfig,
    amountText: String,
    selectedMethod: String,
    referenceText: String,
    onAmountChanged: (String) -> Unit,
    onMethodChanged: (String) -> Unit,
    onReferenceChanged: (String) -> Unit,
    onSubmitRequest: () -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var showQrZoom by rememberSaveable { mutableStateOf(false) }
    val methods = listOf("UPI", "bKash", "Nagad")
    val quickDepositAmounts = listOf(5, 20, 50, 100, 250)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(title = stringResource(R.string.wallet_add_title))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaEmeraldSurface,
                border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = ArenaEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.wallet_receive_account_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ArenaEmerald
                        )
                    }

                    if (config.qrEnabled) {
                        PaymentQrCard(
                            upiId = config.receiveUpiId,
                            qrLabel = config.qrLabel,
                            customQrImagePath = config.customQrImagePath,
                            qrSize = 168.dp,
                            onZoomClick = { showQrZoom = true }
                        )
                    }

                    CopyableAccountRow(
                        label = "UPI",
                        value = config.receiveUpiId,
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(config.receiveUpiId))
                            onCopyFeedback("UPI ID")
                        }
                    )
                    CopyableAccountRow(
                        label = "Mobile",
                        value = config.receiveMobileNumber,
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(config.receiveMobileNumber))
                            onCopyFeedback("Payment Number")
                        }
                    )
                    Text(
                        text = config.receiveNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary
                    )

                    if (config.qrEnabled && config.receiveUpiId.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val enteredAmt = amountText.toIntOrNull()?.takeIf { it >= 5 }
                                val upiUri = buildUpiPaymentUri(
                                    upiId = config.receiveUpiId,
                                    merchantLabel = config.qrLabel,
                                    amount = enteredAmt
                                )
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                                val launched = runCatching {
                                    context.startActivity(intent)
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    clipboardManager.setText(AnnotatedString(config.receiveUpiId))
                                    onCopyFeedback("UPI ID (${context.getString(R.string.wallet_no_upi_app)})")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ArenaEmerald),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_pay_upi_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.wallet_pay_via_upi_app),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                methods.forEach { method ->
                    val selected = method == selectedMethod
                    FilterChip(
                        selected = selected,
                        onClick = { onMethodChanged(method) },
                        label = { Text(method, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ArenaSlate,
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
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickDepositAmounts.forEach { preset ->
                    AssistChip(
                        onClick = { onAmountChanged(preset.toString()) },
                        label = {
                            Text("₹$preset", style = MaterialTheme.typography.labelMedium)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ArenaSlate,
                            labelColor = ArenaEmerald
                        ),
                        border = BorderStroke(1.dp, ArenaBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("preset_request_$preset")
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = onAmountChanged,
                label = { Text(stringResource(R.string.wallet_amount_label)) },
                placeholder = { Text(stringResource(R.string.wallet_amount_hint)) },
                supportingText = {
                    Text(
                        text = stringResource(R.string.wallet_deposit_min_helper),
                        color = ArenaTextMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coin_request_amount_input")
            )

            OutlinedTextField(
                value = referenceText,
                onValueChange = onReferenceChanged,
                label = { Text(stringResource(R.string.wallet_txn_ref_label)) },
                placeholder = { Text(stringResource(R.string.wallet_txn_ref_hint)) },
                singleLine = true,
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coin_request_ref_input")
            )

            Button(
                onClick = onSubmitRequest,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = ArenaObsidian
                ),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("submit_coin_request_button")
            ) {
                Text(
                    text = stringResource(R.string.wallet_request_coins_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showQrZoom) {
        PaymentQrZoomDialog(
            upiId = config.receiveUpiId,
            qrLabel = config.qrLabel,
            customQrImagePath = config.customQrImagePath,
            onDismiss = { showQrZoom = false }
        )
    }
}

@Composable
private fun CopyableAccountRow(
    label: String,
    value: String,
    onCopy: () -> Unit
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
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onCopy,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy),
                tint = ArenaEmerald,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PlayerRequestStatusCard(request: CoinPaymentRequest) {
    val (statusLabel, statusBg, statusColor) = when (request.status) {
        PaymentRequestStatus.PENDING -> Triple("Pending", ArenaOrangeContainer, ArenaOrange)
        PaymentRequestStatus.APPROVED -> Triple("Approved", ArenaEmeraldSurface, ArenaEmerald)
        PaymentRequestStatus.REJECTED -> Triple("Rejected", ArenaDangerContainer, ArenaDanger)
    }
    val isWithdraw = request.requestType == PaymentRequestType.WITHDRAW
    val typeLabel = if (isWithdraw) "Withdraw" else "Coin Add"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArenaCard,
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$typeLabel • ₹${request.amount}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaTextPrimary
                )
                Text(
                    text = if (isWithdraw) {
                        "UPI ID: ${request.paymentAccount}"
                    } else {
                        "${request.paymentMethod}: ${request.paymentAccount}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextMuted
                )
                if (request.adminNote.isNotBlank()) {
                    Text(
                        text = request.adminNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }
            Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TransactionHistoryHeader(
    selectedFilter: WalletTransactionFilter,
    totalDeposited: Int,
    totalWithdrawn: Int,
    onFilterSelected: (WalletTransactionFilter) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_history_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = stringResource(R.string.wallet_history_title),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "+₹$totalDeposited / -₹$totalWithdrawn",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ChakraPetchFontFamily
                ),
                color = ArenaTextMuted
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WalletTransactionFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                val labelRes = when (filter) {
                    WalletTransactionFilter.ALL -> R.string.tx_filter_all
                    WalletTransactionFilter.DEPOSIT -> R.string.tx_filter_deposits
                    WalletTransactionFilter.WITHDRAW -> R.string.tx_filter_withdrawals
                    WalletTransactionFilter.ENTRY_FEE -> R.string.tx_filter_entry
                }
                FilterChip(
                    selected = selected,
                    onClick = { onFilterSelected(filter) },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge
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
                        selected = selected,
                        borderColor = ArenaBorder,
                        selectedBorderColor = ArenaOrange
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tx_filter_${filter.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard(message: String) {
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
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ArenaControlSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = ArenaTextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WithdrawRequestCard(
    upiText: String,
    amountText: String,
    onUpiChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onWithdrawClick: () -> Unit
) {
    val withdrawPresets = listOf(50, 100, 200, 500)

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
            SectionHeader(title = stringResource(R.string.wallet_withdraw_title))

            OutlinedTextField(
                value = upiText,
                onValueChange = onUpiChanged,
                label = { Text(stringResource(R.string.wallet_upi_label)) },
                placeholder = { Text(stringResource(R.string.wallet_upi_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upi_id_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                withdrawPresets.forEach { preset ->
                    AssistChip(
                        onClick = { onAmountChanged(preset.toString()) },
                        label = {
                            Text("₹$preset", style = MaterialTheme.typography.labelMedium)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ArenaSlate,
                            labelColor = ArenaEmerald
                        ),
                        border = BorderStroke(1.dp, ArenaBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("preset_withdraw_$preset")
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = onAmountChanged,
                label = { Text(stringResource(R.string.wallet_amount_label)) },
                placeholder = { Text(stringResource(R.string.wallet_withdraw_amount_hint)) },
                supportingText = {
                    Text(
                        text = stringResource(R.string.wallet_withdraw_min_helper),
                        color = ArenaTextMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdraw_amount_input")
            )

            Button(
                onClick = onWithdrawClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = ArenaObsidian
                ),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("withdraw_money_button")
            ) {
                Text(
                    text = stringResource(R.string.wallet_withdraw_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun TransactionRowCard(transaction: WalletTransaction) {
    val isPositive = transaction.amount >= 0
    val iconBg = when (transaction.type) {
        TransactionType.DEPOSIT -> ArenaEmeraldSurface
        TransactionType.WITHDRAW -> ArenaDangerContainer
        TransactionType.ENTRY_FEE -> ArenaOrangeContainer
    }
    val iconTint = when (transaction.type) {
        TransactionType.DEPOSIT -> ArenaEmerald
        TransactionType.WITHDRAW -> ArenaDanger
        TransactionType.ENTRY_FEE -> ArenaOrange
    }
    val iconVector = when (transaction.type) {
        TransactionType.DEPOSIT -> Icons.Filled.ArrowDownward
        TransactionType.WITHDRAW -> Icons.Filled.ArrowUpward
        TransactionType.ENTRY_FEE -> Icons.Filled.SportsEsports
    }
    val badgeRes = when (transaction.type) {
        TransactionType.DEPOSIT -> R.string.tx_badge_deposit
        TransactionType.WITHDRAW -> R.string.tx_badge_withdraw
        TransactionType.ENTRY_FEE -> R.string.tx_badge_entry
    }
    val formattedDate = remember(transaction.createdAtMillis) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
            .format(Date(transaction.createdAtMillis))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArenaCard,
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_row_${transaction.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaTextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = iconBg
                    ) {
                        Text(
                            text = stringResource(badgeRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = iconTint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = "${transaction.subtitle} • $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextMuted
                )
            }
            Text(
                text = if (isPositive) "+₹${transaction.amount}" else "-₹${kotlin.math.abs(transaction.amount)}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isPositive) ArenaEmerald else iconTint
            )
        }
    }
}
