package com.example.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.ArenaDatabase
import com.example.data.local.DepositOutcome
import com.example.data.local.JoinOutcome
import com.example.data.local.ResetPasswordOutcome
import com.example.data.local.WithdrawOutcome
import com.example.data.repository.ArenaConfig
import com.example.data.repository.ArenaRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.BannedFfUid
import com.example.data.repository.JoinedPlayerRecord
import com.example.data.repository.OtpSendResult
import com.example.data.repository.OtpVerifyResult
import com.example.data.repository.PlayerAccount
import com.example.data.repository.PrizePoolTier
import com.example.data.repository.ReferralClaimOutcome
import com.example.data.repository.SessionRole
import com.example.data.repository.TournamentMatch
import com.example.data.repository.TransactionType
import com.example.ui.state.ArenaEvent
import com.example.ui.state.ArenaUiStatus
import com.example.ui.state.ForgotPasswordStep
import com.example.ui.state.ForgotPasswordUiState
import com.example.ui.state.MatchModeFilter
import com.example.ui.state.WalletFormState
import com.example.ui.state.WalletTransactionFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ArenaViewModel(
    private val application: Application,
    private val repository: ArenaRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(MatchModeFilter.ALL)
    private val selectedTxFilter = MutableStateFlow(WalletTransactionFilter.ALL)

    private val _pendingJoinMatch = MutableStateFlow<TournamentMatch?>(null)
    val pendingJoinMatch: StateFlow<TournamentMatch?> = _pendingJoinMatch.asStateFlow()

    private val _walletForm = MutableStateFlow(WalletFormState())
    val walletForm: StateFlow<WalletFormState> = _walletForm.asStateFlow()

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    private val _events = MutableSharedFlow<ArenaEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ArenaEvent> = _events.asSharedFlow()

    private val filterPairFlow = combine(selectedFilter, selectedTxFilter) { matchFilter, txFilter ->
        matchFilter to txFilter
    }

    val uiStatus: StateFlow<ArenaUiStatus> = repository.session.flatMapLatest { session ->
        when (session.role) {
            SessionRole.NONE -> repository.config.map { config ->
                ArenaUiStatus.Unauthenticated(config = config)
            }

            SessionRole.ADMIN -> {
                val rosterFlow = combine(
                    repository.adminMatches,
                    repository.allPlayers,
                    repository.allJoinedPlayers,
                    repository.bannedFfUids
                ) { matches, players, joinedPlayers, bannedUids ->
                    AdminRosterBundle(matches, players, joinedPlayers, bannedUids)
                }
                combine(
                    repository.config,
                    rosterFlow,
                    repository.allPaymentRequests,
                    repository.allSupportTickets
                ) { config, roster, requests, tickets ->
                    ArenaUiStatus.AdminReady(
                        config = config,
                        matches = roster.matches,
                        players = roster.players,
                        joinedPlayers = roster.joinedPlayers,
                        paymentRequests = requests,
                        supportTickets = tickets,
                        bannedFfUids = roster.bannedFfUids
                    )
                }
            }

            SessionRole.PLAYER -> {
                val player = session.activePlayer
                if (player == null) {
                    repository.config.map { config ->
                        ArenaUiStatus.Unauthenticated(config = config)
                    }
                } else {
                    val playerStreams = combine(
                        repository.observeMatchesForPlayer(player.id),
                        repository.observeTransactionsForPlayer(player.id),
                        repository.observePaymentRequestsForPlayer(player.id),
                        repository.observeTicketsForPlayer(player.id),
                        repository.observeReferredPlayers(player.id)
                    ) { matches, txs, requests, tickets, referred ->
                        PlayerDataBundle(matches, txs, requests, tickets, referred)
                    }

                    combine(
                        repository.config,
                        playerStreams,
                        filterPairFlow
                    ) { config, bundle, (matchFilter, txFilter) ->
                        val filteredMatches = if (matchFilter.modeKey == null) {
                            bundle.matches
                        } else {
                            bundle.matches.filter {
                                it.mode.equals(matchFilter.modeKey, ignoreCase = true)
                            }
                        }
                        val joinedMatches = bundle.matches.filter { it.isJoined }
                        val filteredTxs = if (txFilter.type == null) {
                            bundle.transactions
                        } else {
                            bundle.transactions.filter { it.type == txFilter.type }
                        }
                        val totalDeposited = bundle.transactions
                            .filter { it.type == TransactionType.DEPOSIT }
                            .sumOf { it.amount }
                        val totalWithdrawn = bundle.transactions
                            .filter { it.type == TransactionType.WITHDRAW }
                            .sumOf { kotlin.math.abs(it.amount) }

                        ArenaUiStatus.PlayerReady(
                            player = player,
                            config = config,
                            allMatches = bundle.matches,
                            filteredMatches = filteredMatches,
                            joinedMatches = joinedMatches,
                            transactions = bundle.transactions,
                            filteredTransactions = filteredTxs,
                            paymentRequests = bundle.requests,
                            supportTickets = bundle.tickets,
                            referredPlayers = bundle.referredPlayers,
                            totalDeposited = totalDeposited,
                            totalWithdrawn = totalWithdrawn,
                            selectedFilter = matchFilter,
                            selectedTxFilter = txFilter
                        )
                    }
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ArenaUiStatus.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    // --- Authentication ---

    fun onPlayerLogin(identifier: String, password: String) {
        if (identifier.isBlank() || password.isBlank()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_fill_all_fields)))
            return
        }
        viewModelScope.launch {
            when (val result = repository.loginPlayer(identifier, password)) {
                AuthResult.Success -> Unit
                is AuthResult.AccountBanned -> {
                    _events.emit(ArenaEvent.ShowMessage(formatBanMessage(result.reason)))
                }
                AuthResult.InvalidCredentials,
                AuthResult.AccountAlreadyExists,
                AuthResult.InvalidReferralCode -> {
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.auth_invalid_credentials)))
                }
            }
        }
    }

    fun onPlayerSignUp(
        displayName: String,
        identifier: String,
        mobileNumber: String,
        ffUid: String,
        password: String,
        referCode: String = ""
    ) {
        if (displayName.isBlank() || identifier.isBlank() || ffUid.isBlank() || password.length < 4) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_fill_all_fields)))
            return
        }
        if (ArenaRepository.normalizePhoneDigits(mobileNumber).length < 10) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_invalid_mobile)))
            return
        }
        viewModelScope.launch {
            when (
                val result = repository.registerPlayer(
                    displayName = displayName,
                    identifier = identifier,
                    ffUid = ffUid,
                    password = password,
                    referCode = referCode,
                    mobileNumber = mobileNumber
                )
            ) {
                AuthResult.Success -> Unit
                is AuthResult.AccountBanned -> {
                    _events.emit(ArenaEvent.ShowMessage(formatBanMessage(result.reason)))
                }
                AuthResult.AccountAlreadyExists -> {
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.auth_account_exists)))
                }
                AuthResult.InvalidReferralCode -> {
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.auth_invalid_refer_code)))
                }
                AuthResult.InvalidCredentials -> {
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.auth_fill_all_fields)))
                }
            }
        }
    }

    fun onClaimReferralCode(referCode: String) {
        val currentState = uiStatus.value as? ArenaUiStatus.PlayerReady ?: return
        if (referCode.isBlank()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_invalid_refer_code)))
            return
        }
        viewModelScope.launch {
            val msgRes = when (repository.claimReferralCode(currentState.player.id, referCode)) {
                ReferralClaimOutcome.SUCCESS -> R.string.refer_claim_success
                ReferralClaimOutcome.ALREADY_CLAIMED -> R.string.refer_claim_already_used
                ReferralClaimOutcome.SELF_REFERRAL -> R.string.refer_claim_self_error
                ReferralClaimOutcome.INVALID_CODE -> R.string.auth_invalid_refer_code
            }
            _events.emit(ArenaEvent.ShowMessage(application.getString(msgRes)))
        }
    }

    fun onOpenForgotPassword() {
        _forgotPasswordState.value = ForgotPasswordUiState(isOpen = true)
    }

    fun onDismissForgotPassword() {
        _forgotPasswordState.value = ForgotPasswordUiState(isOpen = false)
    }

    fun onForgotMobileChanged(input: String) {
        val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(16)
        _forgotPasswordState.update { it.copy(mobileInput = filtered, errorMessage = null) }
    }

    fun onSendForgotPasswordOtp() {
        val mobile = _forgotPasswordState.value.mobileInput
        if (ArenaRepository.normalizePhoneDigits(mobile).length < 10) {
            _forgotPasswordState.update {
                it.copy(errorMessage = application.getString(R.string.auth_invalid_mobile))
            }
            return
        }
        viewModelScope.launch {
            when (val result = repository.sendPasswordResetOtp(mobile)) {
                is OtpSendResult.Sent -> {
                    _forgotPasswordState.update {
                        it.copy(
                            step = ForgotPasswordStep.VERIFY_OTP,
                            targetPlayerId = result.playerId,
                            targetPlayerName = result.playerName,
                            maskedMobile = result.maskedMobile,
                            generatedOtpPreview = result.otpCode,
                            otpInput = "",
                            errorMessage = null
                        )
                    }
                }
                OtpSendResult.InvalidMobile -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.auth_invalid_mobile))
                    }
                }
                OtpSendResult.AccountNotFound -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.forgot_error_account_not_found))
                    }
                }
                is OtpSendResult.AccountBanned -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = formatBanMessage(result.reason))
                    }
                }
            }
        }
    }

    fun onForgotOtpChanged(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(4)
        _forgotPasswordState.update { it.copy(otpInput = digitsOnly, errorMessage = null) }
    }

    fun onChangeForgotMobileStep() {
        _forgotPasswordState.update {
            it.copy(
                step = ForgotPasswordStep.ENTER_MOBILE,
                otpInput = "",
                generatedOtpPreview = null,
                errorMessage = null
            )
        }
    }

    fun onVerifyForgotPasswordOtp() {
        val state = _forgotPasswordState.value
        val playerId = state.targetPlayerId ?: return
        if (state.otpInput.length != 4) {
            _forgotPasswordState.update {
                it.copy(errorMessage = application.getString(R.string.forgot_error_invalid_otp))
            }
            return
        }
        viewModelScope.launch {
            when (val result = repository.verifyPasswordResetOtp(playerId, state.otpInput)) {
                is OtpVerifyResult.Verified -> {
                    _forgotPasswordState.update {
                        it.copy(
                            step = ForgotPasswordStep.RESET_PASSWORD,
                            targetPlayerName = result.playerName,
                            errorMessage = null
                        )
                    }
                }
                OtpVerifyResult.InvalidOtp -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.forgot_error_invalid_otp))
                    }
                }
                OtpVerifyResult.ExpiredOtp -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.forgot_error_expired_otp))
                    }
                }
                OtpVerifyResult.AccountNotFound -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.forgot_error_account_not_found))
                    }
                }
                is OtpVerifyResult.AccountBanned -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = formatBanMessage(result.reason))
                    }
                }
            }
        }
    }

    fun onResetPasswordWithOtp(newPassword: String, confirmPassword: String) {
        val state = _forgotPasswordState.value
        val playerId = state.targetPlayerId ?: return
        if (newPassword.length < 4) {
            _forgotPasswordState.update {
                it.copy(errorMessage = application.getString(R.string.forgot_error_password_short))
            }
            return
        }
        if (newPassword != confirmPassword) {
            _forgotPasswordState.update {
                it.copy(errorMessage = application.getString(R.string.forgot_error_password_mismatch))
            }
            return
        }
        viewModelScope.launch {
            when (repository.resetPasswordWithOtp(playerId, state.otpInput, newPassword)) {
                ResetPasswordOutcome.SUCCESS -> {
                    _forgotPasswordState.value = ForgotPasswordUiState(isOpen = false)
                    _events.emit(
                        ArenaEvent.ShowMessage(application.getString(R.string.forgot_password_success))
                    )
                }
                ResetPasswordOutcome.INVALID_OTP -> {
                    _forgotPasswordState.update {
                        it.copy(
                            step = ForgotPasswordStep.VERIFY_OTP,
                            errorMessage = application.getString(R.string.forgot_error_invalid_otp)
                        )
                    }
                }
                ResetPasswordOutcome.OTP_EXPIRED -> {
                    _forgotPasswordState.update {
                        it.copy(
                            step = ForgotPasswordStep.VERIFY_OTP,
                            errorMessage = application.getString(R.string.forgot_error_expired_otp)
                        )
                    }
                }
                ResetPasswordOutcome.ACCOUNT_NOT_FOUND -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.forgot_error_account_not_found))
                    }
                }
                ResetPasswordOutcome.ACCOUNT_BANNED -> {
                    _forgotPasswordState.update {
                        it.copy(errorMessage = application.getString(R.string.auth_account_banned_default))
                    }
                }
            }
        }
    }

    fun onAdminLogin(password: String) {
        if (password.isBlank()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_invalid_admin_password)))
            return
        }
        viewModelScope.launch {
            when (repository.loginAdmin(password)) {
                AuthResult.Success -> Unit
                is AuthResult.AccountBanned,
                AuthResult.InvalidCredentials,
                AuthResult.AccountAlreadyExists,
                AuthResult.InvalidReferralCode -> {
                    _events.emit(
                        ArenaEvent.ShowMessage(application.getString(R.string.auth_invalid_admin_password))
                    )
                }
            }
        }
    }

    private fun formatBanMessage(reason: String): String =
        if (reason.isBlank()) {
            application.getString(R.string.auth_account_banned_default)
        } else {
            application.getString(R.string.auth_account_banned_with_reason, reason)
        }

    fun onLogout() {
        viewModelScope.launch {
            _pendingJoinMatch.value = null
            _walletForm.value = WalletFormState()
            selectedFilter.value = MatchModeFilter.ALL
            selectedTxFilter.value = WalletTransactionFilter.ALL
            repository.logout()
        }
    }

    // --- Player Actions ---

    fun onFilterSelected(filter: MatchModeFilter) {
        selectedFilter.value = filter
    }

    fun onTxFilterSelected(filter: WalletTransactionFilter) {
        selectedTxFilter.value = filter
    }

    fun onJoinClicked(match: TournamentMatch) {
        val currentState = uiStatus.value as? ArenaUiStatus.PlayerReady ?: return
        if (match.isJoined) return
        if (match.joinedSlots >= match.maxSlots) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_slot_full)))
            return
        }
        if (currentState.player.balance < match.entryFee) {
            _events.tryEmit(
                ArenaEvent.ShowMessage(
                    message = application.getString(R.string.msg_insufficient_balance),
                    navigateToWalletAction = true
                )
            )
            return
        }
        _pendingJoinMatch.value = match
    }

    fun onDismissJoinDialog() {
        _pendingJoinMatch.value = null
    }

    fun onConfirmJoin(uidInput: String) {
        val currentState = uiStatus.value as? ArenaUiStatus.PlayerReady ?: return
        val match = _pendingJoinMatch.value ?: return
        val trimmedUid = uidInput.trim()
        if (trimmedUid.isEmpty()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_invalid_uid)))
            return
        }
        viewModelScope.launch {
            when (repository.joinMatch(currentState.player.id, match, trimmedUid)) {
                JoinOutcome.SUCCESS -> {
                    _pendingJoinMatch.value = null
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.msg_join_success)))
                }
                JoinOutcome.SLOT_FULL -> {
                    _pendingJoinMatch.value = null
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.msg_slot_full)))
                }
                JoinOutcome.INSUFFICIENT_BALANCE -> {
                    _pendingJoinMatch.value = null
                    _events.emit(
                        ArenaEvent.ShowMessage(
                            message = application.getString(R.string.msg_insufficient_balance),
                            navigateToWalletAction = true
                        )
                    )
                }
                JoinOutcome.PLAYER_BANNED -> {
                    _pendingJoinMatch.value = null
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.auth_account_banned_default)))
                }
                JoinOutcome.ALREADY_JOINED, JoinOutcome.NOT_FOUND -> {
                    _pendingJoinMatch.value = null
                }
            }
        }
    }

    fun onRequestAmountChanged(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(6)
        _walletForm.update { it.copy(requestAmountText = digitsOnly) }
    }

    fun onRequestMethodChanged(method: String) {
        _walletForm.update { it.copy(requestMethod = method) }
    }

    fun onRequestReferenceChanged(input: String) {
        _walletForm.update { it.copy(requestReferenceText = input.take(40)) }
    }

    fun onSubmitCoinRequest() {
        val currentState = uiStatus.value as? ArenaUiStatus.PlayerReady ?: return
        val form = _walletForm.value
        val amount = form.requestAmountText.toIntOrNull()
        val ref = form.requestReferenceText.trim()
        if (amount == null || amount < ArenaRepository.MIN_DEPOSIT_RUPEES) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_min_deposit_error)))
            return
        }
        if (ref.isEmpty()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_invalid_coin_request)))
            return
        }
        viewModelScope.launch {
            when (
                repository.submitCoinDepositRequest(
                    playerId = currentState.player.id,
                    playerName = currentState.player.displayName,
                    amount = amount,
                    paymentMethod = form.requestMethod,
                    referenceId = ref
                )
            ) {
                DepositOutcome.SUCCESS -> {
                    _walletForm.update { it.copy(requestAmountText = "", requestReferenceText = "") }
                    _events.emit(
                        ArenaEvent.ShowMessage(application.getString(R.string.msg_coin_request_sent, amount))
                    )
                }
                DepositOutcome.BELOW_MINIMUM -> {
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.msg_min_deposit_error)))
                }
                DepositOutcome.INVALID_REFERENCE -> {
                    _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.msg_invalid_coin_request)))
                }
            }
        }
    }

    fun onUpiIdChanged(input: String) {
        _walletForm.update { it.copy(upiIdText = input.take(64)) }
    }

    fun onWithdrawAmountChanged(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(6)
        _walletForm.update { it.copy(withdrawAmountText = digitsOnly) }
    }

    fun onWithdrawMoneyClicked() {
        val currentState = uiStatus.value as? ArenaUiStatus.PlayerReady ?: return
        val form = _walletForm.value
        val upi = form.upiIdText.trim()
        val amount = form.withdrawAmountText.toIntOrNull()
        if (upi.length < 4) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_invalid_withdraw_upi)))
            return
        }
        if (amount == null || amount < ArenaRepository.MIN_WITHDRAW_RUPEES) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_min_withdraw_error)))
            return
        }
        viewModelScope.launch {
            when (
                repository.requestWithdraw(
                    playerId = currentState.player.id,
                    playerName = currentState.player.displayName,
                    amount = amount,
                    upiId = upi
                )
            ) {
                WithdrawOutcome.SUCCESS -> {
                    _walletForm.update { it.copy(withdrawAmountText = "") }
                    _events.emit(
                        ArenaEvent.ShowMessage(application.getString(R.string.msg_withdraw_success, amount, upi))
                    )
                }
                WithdrawOutcome.BELOW_MINIMUM -> {
                    _events.emit(
                        ArenaEvent.ShowMessage(application.getString(R.string.msg_min_withdraw_error))
                    )
                }
                WithdrawOutcome.INSUFFICIENT_BALANCE -> {
                    _events.emit(
                        ArenaEvent.ShowMessage(application.getString(R.string.msg_withdraw_insufficient))
                    )
                }
            }
        }
    }

    fun onSubmitSupportTicket(topic: String, message: String) {
        val currentState = uiStatus.value as? ArenaUiStatus.PlayerReady ?: return
        if (message.isBlank()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.support_invalid_message)))
            return
        }
        viewModelScope.launch {
            repository.submitSupportTicket(
                playerId = currentState.player.id,
                playerName = currentState.player.displayName,
                topic = topic,
                message = message
            )
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.support_ticket_sent)))
        }
    }

    // --- Admin Actions ---

    fun onAdminCreateTournament(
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
        prizePoolList: List<PrizePoolTier> = emptyList(),
        rules: List<String> = emptyList()
    ) {
        if (title.isBlank() || timeLabel.isBlank() || maxSlots <= 0) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_fill_all_fields)))
            return
        }
        viewModelScope.launch {
            repository.createTournament(
                title = title,
                mode = mode,
                timeLabel = timeLabel,
                entryFee = entryFee.coerceAtLeast(0),
                prizePool = prizePool.coerceAtLeast(0),
                perKill = perKill.coerceAtLeast(0),
                maxSlots = maxSlots.coerceAtLeast(2),
                roomId = roomId.ifBlank { "TBD" },
                roomPass = roomPass.ifBlank { "TBD" },
                mapKey = mapKey,
                prizePoolList = prizePoolList,
                rules = rules
            )
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_tournament_created)))
        }
    }

    fun onAdminUpdateTournament(
        match: TournamentMatch,
        newTitle: String,
        newTimeLabel: String,
        newEntryFee: Int,
        newPrizePool: Int,
        newPerKill: Int,
        newMaxSlots: Int,
        newRoomId: String,
        newRoomPass: String,
        newPrizePoolList: List<PrizePoolTier> = match.prizePoolList,
        newRules: List<String> = match.rules
    ) {
        if (newTitle.isBlank() || newTimeLabel.isBlank() || newMaxSlots <= 0) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.auth_fill_all_fields)))
            return
        }
        viewModelScope.launch {
            repository.updateTournamentScheduleAndInfo(
                match = match,
                newTitle = newTitle,
                newTimeLabel = newTimeLabel,
                newEntryFee = newEntryFee.coerceAtLeast(0),
                newPrizePool = newPrizePool.coerceAtLeast(0),
                newPerKill = newPerKill.coerceAtLeast(0),
                newMaxSlots = newMaxSlots.coerceAtLeast(2),
                newRoomId = newRoomId.ifBlank { "TBD" },
                newRoomPass = newRoomPass.ifBlank { "TBD" },
                newPrizePoolList = newPrizePoolList,
                newRules = newRules
            )
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_tournament_saved)))
        }
    }

    fun onAdminUpdatePrizePoolList(
        matchId: Int,
        newPrizePool: Int,
        tiers: List<PrizePoolTier>
    ) {
        viewModelScope.launch {
            repository.updateTournamentPrizePoolList(matchId, newPrizePool, tiers)
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_prize_pool_saved)))
        }
    }

    fun onAdminUpdateTournamentRules(
        matchId: Int,
        rules: List<String>
    ) {
        viewModelScope.launch {
            repository.updateTournamentRules(matchId, rules)
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_rules_saved)))
        }
    }

    fun onAdminDeleteTournament(matchId: Int) {
        viewModelScope.launch {
            repository.deleteTournament(matchId)
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_tournament_deleted)))
        }
    }

    fun onAdminUpdateConfig(config: ArenaConfig) {
        viewModelScope.launch {
            repository.updateArenaConfig(config)
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_config_saved)))
        }
    }

    fun onAdminAddCoinsToPlayer(playerId: Long, playerName: String, amount: Int, note: String) {
        if (amount <= 0) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.msg_invalid_amount)))
            return
        }
        viewModelScope.launch {
            repository.addCoinsToPlayerAccount(playerId, amount, note)
            _events.emit(
                ArenaEvent.ShowMessage(
                    application.getString(R.string.admin_coins_added_success, playerName, amount)
                )
            )
        }
    }

    fun onAdminBanPlayer(playerId: Long?, ffUid: String, playerName: String, reason: String) {
        val cleanUid = ffUid.trim()
        if (playerId == null && cleanUid.isEmpty()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.admin_ban_invalid_uid)))
            return
        }
        val targetLabel = playerName.trim().ifBlank { "FF ID: $cleanUid" }
        viewModelScope.launch {
            repository.banPlayerOrFfUid(playerId, cleanUid, playerName, reason)
            _events.emit(
                ArenaEvent.ShowMessage(
                    application.getString(R.string.admin_player_banned_success, targetLabel)
                )
            )
        }
    }

    fun onAdminUnbanPlayer(playerId: Long?, ffUid: String, playerName: String) {
        val targetLabel = playerName.trim().ifBlank { "FF ID: ${ffUid.trim()}" }
        viewModelScope.launch {
            repository.unbanPlayerOrFfUid(playerId, ffUid)
            _events.emit(
                ArenaEvent.ShowMessage(
                    application.getString(R.string.admin_player_unbanned_success, targetLabel)
                )
            )
        }
    }

    fun onAdminProcessPaymentRequest(requestId: Long, approve: Boolean, adminNote: String = "") {
        viewModelScope.launch {
            repository.processPaymentRequest(requestId, approve, adminNote)
            val msgRes = if (approve) R.string.admin_request_approved else R.string.admin_request_rejected
            _events.emit(ArenaEvent.ShowMessage(application.getString(msgRes)))
        }
    }

    fun onAdminReplyTicket(ticketId: Long, reply: String, markResolved: Boolean) {
        if (reply.isBlank()) {
            _events.tryEmit(ArenaEvent.ShowMessage(application.getString(R.string.support_invalid_message)))
            return
        }
        viewModelScope.launch {
            repository.replySupportTicket(ticketId, reply, markResolved)
            _events.emit(ArenaEvent.ShowMessage(application.getString(R.string.admin_reply_sent)))
        }
    }

    private data class PlayerDataBundle(
        val matches: List<TournamentMatch>,
        val transactions: List<com.example.data.repository.WalletTransaction>,
        val requests: List<com.example.data.repository.CoinPaymentRequest>,
        val tickets: List<com.example.data.repository.SupportTicket>,
        val referredPlayers: List<PlayerAccount>
    )

    private data class AdminRosterBundle(
        val matches: List<TournamentMatch>,
        val players: List<PlayerAccount>,
        val joinedPlayers: List<JoinedPlayerRecord>,
        val bannedFfUids: List<BannedFfUid>
    )
}

class ArenaViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ArenaViewModel::class.java)) {
            val db = ArenaDatabase.getInstance(application)
            val repository = ArenaRepository(db.arenaDao())
            return ArenaViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
