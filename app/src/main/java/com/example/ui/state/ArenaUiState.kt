package com.example.ui.state

import com.example.data.repository.ArenaConfig
import com.example.data.repository.BannedFfUid
import com.example.data.repository.CoinPaymentRequest
import com.example.data.repository.JoinedPlayerRecord
import com.example.data.repository.PlayerAccount
import com.example.data.repository.SupportTicket
import com.example.data.repository.TournamentMatch
import com.example.data.repository.TransactionType
import com.example.data.repository.WalletTransaction

enum class MatchModeFilter(val modeKey: String?) {
    ALL(null),
    SOLO("SOLO"),
    DUO("DUO"),
    SQUAD("SQUAD")
}

enum class WalletTransactionFilter(val type: TransactionType?) {
    ALL(null),
    DEPOSIT(TransactionType.DEPOSIT),
    WITHDRAW(TransactionType.WITHDRAW),
    ENTRY_FEE(TransactionType.ENTRY_FEE)
}

sealed interface ArenaUiStatus {
    data object Loading : ArenaUiStatus

    data class Unauthenticated(
        val config: ArenaConfig
    ) : ArenaUiStatus

    data class PlayerReady(
        val player: PlayerAccount,
        val config: ArenaConfig,
        val allMatches: List<TournamentMatch>,
        val filteredMatches: List<TournamentMatch>,
        val joinedMatches: List<TournamentMatch>,
        val transactions: List<WalletTransaction>,
        val filteredTransactions: List<WalletTransaction>,
        val paymentRequests: List<CoinPaymentRequest>,
        val supportTickets: List<SupportTicket>,
        val referredPlayers: List<PlayerAccount> = emptyList(),
        val totalDeposited: Int,
        val totalWithdrawn: Int,
        val selectedFilter: MatchModeFilter,
        val selectedTxFilter: WalletTransactionFilter
    ) : ArenaUiStatus

    data class AdminReady(
        val config: ArenaConfig,
        val matches: List<TournamentMatch>,
        val players: List<PlayerAccount>,
        val joinedPlayers: List<JoinedPlayerRecord>,
        val paymentRequests: List<CoinPaymentRequest>,
        val supportTickets: List<SupportTicket>,
        val bannedFfUids: List<BannedFfUid> = emptyList()
    ) : ArenaUiStatus
}

data class WalletFormState(
    val requestAmountText: String = "",
    val requestMethod: String = "UPI",
    val requestReferenceText: String = "",
    val upiIdText: String = "",
    val withdrawAmountText: String = ""
)

enum class ForgotPasswordStep {
    ENTER_MOBILE,
    VERIFY_OTP,
    RESET_PASSWORD
}

data class ForgotPasswordUiState(
    val isOpen: Boolean = false,
    val step: ForgotPasswordStep = ForgotPasswordStep.ENTER_MOBILE,
    val mobileInput: String = "",
    val maskedMobile: String = "",
    val targetPlayerId: Long? = null,
    val targetPlayerName: String = "",
    val generatedOtpPreview: String? = null,
    val otpInput: String = "",
    val errorMessage: String? = null
)

sealed interface ArenaEvent {
    data class ShowMessage(val message: String, val navigateToWalletAction: Boolean = false) : ArenaEvent
}
