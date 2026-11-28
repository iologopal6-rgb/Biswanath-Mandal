package com.example.data.repository

import com.example.data.local.ArenaConfigEntity
import com.example.data.local.ArenaDao
import com.example.data.local.BannedFfUidEntity
import com.example.data.local.CoinPaymentRequestEntity
import com.example.data.local.DepositOutcome
import com.example.data.local.JoinOutcome
import com.example.data.local.PasswordResetOtpEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.ResetPasswordOutcome
import com.example.data.local.SessionStateEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TournamentMatchEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.local.WithdrawOutcome
import com.example.data.security.AuthSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SessionRole {
    NONE,
    PLAYER,
    ADMIN
}

data class ActiveSession(
    val role: SessionRole = SessionRole.NONE,
    val activePlayer: PlayerAccount? = null
)

data class PlayerAccount(
    val id: Long,
    val displayName: String,
    val identifier: String,
    val mobileNumber: String = "",
    val ffUid: String,
    val balance: Int,
    val createdAtMillis: Long,
    val referralCode: String = "",
    val referredByPlayerId: Long? = null,
    val referredByName: String = "",
    val referredByCode: String = "",
    val referralBonusAmount: Int = 0,
    val isBanned: Boolean = false,
    val banReason: String = "",
    val bannedAtMillis: Long? = null
)

data class BannedFfUid(
    val ffUid: String,
    val playerName: String,
    val reason: String,
    val bannedAtMillis: Long
)

data class ArenaConfig(
    val receiveUpiId: String = "ffarena.pay@upi",
    val receiveMobileNumber: String = "01700-000000 (bKash/Nagad)",
    val receiveNote: String = "Scan the QR code or send money via UPI and submit a request with Transaction ID (Min ₹5).",
    val qrEnabled: Boolean = true,
    val qrLabel: String = "FF Arena Official Pay",
    val customQrImagePath: String = "",
    val supportHelpline: String = "+880 1700-112233 (WhatsApp)",
    val supportEmail: String = "support@ffarena.demo",
    val supportHours: String = "10:00 AM - 11:00 PM"
)

data class TournamentMatch(
    val id: Int,
    val title: String,
    val mode: String,
    val timeLabel: String,
    val entryFee: Int,
    val prizePool: Int,
    val perKill: Int,
    val joinedSlots: Int,
    val maxSlots: Int,
    val isJoined: Boolean,
    val registeredUid: String?,
    val roomId: String,
    val roomPass: String,
    val mapKey: String,
    val prizePoolList: List<PrizePoolTier> = emptyList(),
    val rules: List<String> = emptyList()
) {
    val remainingSlots: Int get() = (maxSlots - joinedSlots).coerceAtLeast(0)
    val fillFraction: Float
        get() = if (maxSlots > 0) (joinedSlots.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f) else 0f
}

data class PrizePoolTier(
    val rankLabel: String,
    val prizeText: String
)

data class JoinedPlayerRecord(
    val registrationId: Long,
    val playerId: Long,
    val playerName: String,
    val playerIdentifier: String,
    val gameId: String,
    val matchId: Int,
    val matchTitle: String,
    val matchTimeLabel: String,
    val joinedAtMillis: Long
)

enum class TransactionType {
    DEPOSIT,
    WITHDRAW,
    ENTRY_FEE
}

data class WalletTransaction(
    val id: Long,
    val title: String,
    val subtitle: String,
    val amount: Int,
    val type: TransactionType,
    val createdAtMillis: Long
)

enum class PaymentRequestType {
    DEPOSIT,
    WITHDRAW
}

enum class PaymentRequestStatus {
    PENDING,
    APPROVED,
    REJECTED
}

data class CoinPaymentRequest(
    val id: Long,
    val playerId: Long,
    val playerName: String,
    val requestType: PaymentRequestType,
    val amount: Int,
    val paymentAccount: String,
    val paymentMethod: String,
    val status: PaymentRequestStatus,
    val adminNote: String,
    val createdAtMillis: Long
)

enum class TicketStatus {
    OPEN,
    REPLIED,
    RESOLVED
}

data class SupportTicket(
    val id: Long,
    val playerId: Long,
    val playerName: String,
    val topic: String,
    val message: String,
    val status: TicketStatus,
    val adminReply: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

sealed interface AuthResult {
    data object Success : AuthResult
    data object InvalidCredentials : AuthResult
    data object AccountAlreadyExists : AuthResult
    data object InvalidReferralCode : AuthResult
    data class AccountBanned(val reason: String = "") : AuthResult
}

sealed interface OtpSendResult {
    data class Sent(
        val playerId: Long,
        val playerName: String,
        val maskedMobile: String,
        val otpCode: String,
        val expiresAtMillis: Long
    ) : OtpSendResult

    data object InvalidMobile : OtpSendResult
    data object AccountNotFound : OtpSendResult
    data class AccountBanned(val reason: String = "") : OtpSendResult
}

sealed interface OtpVerifyResult {
    data class Verified(val playerId: Long, val playerName: String) : OtpVerifyResult
    data object InvalidOtp : OtpVerifyResult
    data object ExpiredOtp : OtpVerifyResult
    data object AccountNotFound : OtpVerifyResult
    data class AccountBanned(val reason: String = "") : OtpVerifyResult
}

enum class ReferralClaimOutcome {
    SUCCESS,
    INVALID_CODE,
    ALREADY_CLAIMED,
    SELF_REFERRAL
}

@OptIn(ExperimentalCoroutinesApi::class)
class ArenaRepository(private val dao: ArenaDao) {

    private val seedMutex = Mutex()
    @Volatile
    private var seeded = false

    val session: Flow<ActiveSession> = dao.observeSession().flatMapLatest { state ->
        when (state?.role) {
            "ADMIN" -> flowOf(ActiveSession(role = SessionRole.ADMIN, activePlayer = null))
            "PLAYER" -> {
                val playerId = state.activePlayerId
                if (playerId == null) {
                    flowOf(ActiveSession(role = SessionRole.NONE))
                } else {
                    dao.observePlayerById(playerId).map { entity ->
                        if (entity != null && !entity.isBanned) {
                            ActiveSession(role = SessionRole.PLAYER, activePlayer = entity.toDomain())
                        } else {
                            ActiveSession(role = SessionRole.NONE)
                        }
                    }
                }
            }
            else -> flowOf(ActiveSession(role = SessionRole.NONE))
        }
    }

    val config: Flow<ArenaConfig> = dao.observeConfig().map { entity ->
        entity?.toDomain() ?: ArenaConfig()
    }

    val allPlayers: Flow<List<PlayerAccount>> = dao.observeAllPlayers().map { list ->
        list.map { it.toDomain() }
    }

    val bannedFfUids: Flow<List<BannedFfUid>> = dao.observeBannedFfUids().map { list ->
        list.map { it.toDomain() }
    }

    fun observeReferredPlayers(referrerId: Long): Flow<List<PlayerAccount>> =
        dao.observeReferredPlayers(referrerId).map { list ->
            list.map { it.toDomain() }
        }

    val adminMatches: Flow<List<TournamentMatch>> = dao.observeMatches().map { list ->
        list.map { it.toDomain(isJoined = false, registeredUid = null) }
    }

    val allJoinedPlayers: Flow<List<JoinedPlayerRecord>> = combine(
        dao.observeAllRegistrations(),
        dao.observeAllPlayers(),
        dao.observeMatches()
    ) { registrations, players, matches ->
        val playerMap = players.associateBy { it.id }
        val matchMap = matches.associateBy { it.id }
        registrations.map { reg ->
            val player = playerMap[reg.playerId]
            val match = matchMap[reg.matchId]
            JoinedPlayerRecord(
                registrationId = reg.id,
                playerId = reg.playerId,
                playerName = player?.displayName ?: "Player #${reg.playerId}",
                playerIdentifier = player?.identifier ?: "",
                gameId = reg.registeredUid,
                matchId = reg.matchId,
                matchTitle = match?.title ?: "Match #${reg.matchId}",
                matchTimeLabel = match?.timeLabel ?: "",
                joinedAtMillis = reg.joinedAtMillis
            )
        }
    }

    fun observeMatchesForPlayer(playerId: Long): Flow<List<TournamentMatch>> =
        combine(
            dao.observeMatches(),
            dao.observeRegistrationsForPlayer(playerId)
        ) { matches, registrations ->
            val regMap = registrations.associateBy { it.matchId }
            matches.map { entity ->
                val reg = regMap[entity.id]
                entity.toDomain(
                    isJoined = reg != null,
                    registeredUid = reg?.registeredUid
                )
            }
        }

    fun observeTransactionsForPlayer(playerId: Long): Flow<List<WalletTransaction>> =
        dao.observeTransactionsForPlayer(playerId).map { list ->
            list.map { it.toDomain() }
        }

    fun observePaymentRequestsForPlayer(playerId: Long): Flow<List<CoinPaymentRequest>> =
        dao.observePaymentRequestsForPlayer(playerId).map { list ->
            list.map { it.toDomain() }
        }

    val allPaymentRequests: Flow<List<CoinPaymentRequest>> =
        dao.observeAllPaymentRequests().map { list -> list.map { it.toDomain() } }

    fun observeTicketsForPlayer(playerId: Long): Flow<List<SupportTicket>> =
        dao.observeTicketsForPlayer(playerId).map { list ->
            list.map { it.toDomain() }
        }

    val allSupportTickets: Flow<List<SupportTicket>> =
        dao.observeAllTickets().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            withContext(Dispatchers.IO) {
                if (dao.getMatchCount() == 0) {
                    dao.insertMatchesIgnore(defaultMatches())
                }
                if (dao.getConfig() == null) {
                    dao.upsertConfig(
                        ArenaConfigEntity(
                            id = 1,
                            receiveUpiId = "ffarena.pay@upi",
                            receiveMobileNumber = "01700-000000 (bKash/Nagad)",
                            receiveNote = "Scan the QR code or send money via UPI and submit a request with Transaction ID (Min ₹5).",
                            qrEnabled = true,
                            qrLabel = "FF Arena Official Pay",
                            customQrImagePath = "",
                            supportHelpline = "+880 1700-112233 (WhatsApp)",
                            supportEmail = "support@ffarena.demo",
                            supportHours = "10:00 AM - 11:00 PM"
                        )
                    )
                }
                if (dao.getPlayerCount() == 0) {
                    val salt = AuthSecurity.generateSaltHex()
                    val hash = AuthSecurity.hashPassword(salt, "demo123")
                    dao.insertPlayer(
                        PlayerAccountEntity(
                            displayName = "Player_One",
                            identifier = "player1",
                            ffUid = "2489104821",
                            passwordSalt = salt,
                            passwordHash = hash,
                            balance = 0
                        )
                    )
                }
                dao.revokeLegacyWelcomeBonusesAtomic()
                if (dao.getSession() == null) {
                    dao.upsertSession(SessionStateEntity(id = 1, role = "NONE", activePlayerId = null))
                }
                seeded = true
            }
        }
    }

    // Auth operations
    suspend fun registerPlayer(
        displayName: String,
        identifier: String,
        ffUid: String,
        password: String,
        referCode: String = "",
        mobileNumber: String = ""
    ): AuthResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleanId = identifier.trim()
        val cleanFfUid = ffUid.trim()
        val rawMobile = mobileNumber.trim().ifBlank {
            if (normalizePhoneDigits(cleanId).length >= 10) cleanId else ""
        }
        val uidBan = dao.getBannedFfUid(cleanFfUid)
        if (uidBan != null) {
            return@withContext AuthResult.AccountBanned(uidBan.reason)
        }
        if (dao.getPlayerByIdentifier(cleanId) != null) {
            return@withContext AuthResult.AccountAlreadyExists
        }
        if (rawMobile.isNotBlank() && findPlayerByMobile(rawMobile) != null) {
            return@withContext AuthResult.AccountAlreadyExists
        }
        val cleanReferCode = referCode.trim()
        val resolvedReferral = if (cleanReferCode.isNotEmpty()) {
            resolveReferCode(cleanReferCode) ?: return@withContext AuthResult.InvalidReferralCode
        } else {
            null
        }
        val cleanName = displayName.trim()
        val salt = AuthSecurity.generateSaltHex()
        val hash = AuthSecurity.hashPassword(salt, password)
        val playerId = dao.insertPlayer(
            PlayerAccountEntity(
                displayName = cleanName,
                identifier = cleanId,
                mobileNumber = rawMobile,
                ffUid = ffUid.trim(),
                passwordSalt = salt,
                passwordHash = hash,
                balance = 0
            )
        )
        if (resolvedReferral != null) {
            val (referrerId, referrerName) = resolvedReferral
            val canonicalCode = if (referrerId != null) formatPlayerReferCode(referrerId) else APP_REFER_CODE
            dao.applyReferralBonusAtomic(
                newPlayerId = playerId,
                referrerId = referrerId,
                referrerName = referrerName,
                referCodeUsed = canonicalCode,
                bonusAmount = REFERRAL_BONUS_COINS,
                newPlayerTxTitle = "Referral Join Bonus",
                newPlayerTxSubtitle = "Joined with Refer Code: $canonicalCode",
                referrerTxTitle = "Referral Bonus ($cleanName)",
                referrerTxSubtitle = "New player joined using your FF Arena refer code"
            )
        }
        dao.upsertSession(SessionStateEntity(id = 1, role = "PLAYER", activePlayerId = playerId))
        AuthResult.Success
    }

    suspend fun claimReferralCode(
        playerId: Long,
        referCode: String
    ): ReferralClaimOutcome = withContext(Dispatchers.IO) {
        ensureSeeded()
        val player = dao.getPlayerById(playerId) ?: return@withContext ReferralClaimOutcome.INVALID_CODE
        if (player.referredByCode.isNotBlank()) {
            return@withContext ReferralClaimOutcome.ALREADY_CLAIMED
        }
        val resolved = resolveReferCode(referCode) ?: return@withContext ReferralClaimOutcome.INVALID_CODE
        val (referrerId, referrerName) = resolved
        if (referrerId != null && referrerId == playerId) {
            return@withContext ReferralClaimOutcome.SELF_REFERRAL
        }
        val canonicalCode = if (referrerId != null) formatPlayerReferCode(referrerId) else APP_REFER_CODE
        val applied = dao.applyReferralBonusAtomic(
            newPlayerId = playerId,
            referrerId = referrerId,
            referrerName = referrerName,
            referCodeUsed = canonicalCode,
            bonusAmount = REFERRAL_BONUS_COINS,
            newPlayerTxTitle = "Referral Login Bonus",
            newPlayerTxSubtitle = "Applied Refer Code: $canonicalCode",
            referrerTxTitle = "Referral Bonus (${player.displayName})",
            referrerTxSubtitle = "${player.displayName} joined using your FF Arena refer code"
        )
        if (applied) ReferralClaimOutcome.SUCCESS else ReferralClaimOutcome.ALREADY_CLAIMED
    }

    private suspend fun resolveReferCode(rawCode: String): Pair<Long?, String>? {
        val normalized = rawCode
            .trim()
            .uppercase()
            .replace(" ", "")
            .replace("-", "")
            .replace("_", "")
        if (normalized.isEmpty()) return null
        if (normalized == "FFARENA") {
            return null to APP_REFER_CODE
        }
        if (normalized.startsWith("FFARENA")) {
            val suffix = normalized.removePrefix("FFARENA")
            val referrerId = suffix.toLongOrNull() ?: return null
            val referrer = dao.getPlayerById(referrerId) ?: return null
            return referrer.id to referrer.displayName
        }
        return null
    }

    suspend fun loginPlayer(identifier: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            val cleanInput = identifier.trim()
            val player = dao.getPlayerByIdentifier(cleanInput)
                ?: findPlayerByMobile(cleanInput)
                ?: return@withContext AuthResult.InvalidCredentials
            if (!AuthSecurity.verifyPassword(player.passwordSalt, password, player.passwordHash)) {
                return@withContext AuthResult.InvalidCredentials
            }
            val uidBan = dao.getBannedFfUid(player.ffUid)
            if (player.isBanned || uidBan != null) {
                return@withContext AuthResult.AccountBanned(
                    player.banReason.ifBlank { uidBan?.reason.orEmpty() }
                )
            }
            dao.upsertSession(SessionStateEntity(id = 1, role = "PLAYER", activePlayerId = player.id))
            AuthResult.Success
        }

    suspend fun sendPasswordResetOtp(
        mobileInput: String,
        nowMillis: Long = System.currentTimeMillis()
    ): OtpSendResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val digits = normalizePhoneDigits(mobileInput)
        if (digits.length < 10) {
            return@withContext OtpSendResult.InvalidMobile
        }
        val player = findPlayerByMobile(mobileInput) ?: return@withContext OtpSendResult.AccountNotFound
        val uidBan = dao.getBannedFfUid(player.ffUid)
        if (player.isBanned || uidBan != null) {
            return@withContext OtpSendResult.AccountBanned(
                player.banReason.ifBlank { uidBan?.reason.orEmpty() }
            )
        }
        val otpCode = AuthSecurity.generateFourDigitOtp()
        val expiresAt = nowMillis + OTP_VALIDITY_MILLIS
        val storedMobile = player.mobileNumber.ifBlank { mobileInput.trim() }
        dao.upsertPasswordResetOtp(
            PasswordResetOtpEntity(
                playerId = player.id,
                mobileNumber = storedMobile,
                otpCode = otpCode,
                expiresAtMillis = expiresAt,
                createdAtMillis = nowMillis
            )
        )
        OtpSendResult.Sent(
            playerId = player.id,
            playerName = player.displayName,
            maskedMobile = maskMobileNumber(storedMobile),
            otpCode = otpCode,
            expiresAtMillis = expiresAt
        )
    }

    suspend fun verifyPasswordResetOtp(
        playerId: Long,
        otpInput: String,
        nowMillis: Long = System.currentTimeMillis()
    ): OtpVerifyResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleanOtp = otpInput.trim()
        if (cleanOtp.length != 4 || !cleanOtp.all { it.isDigit() }) {
            return@withContext OtpVerifyResult.InvalidOtp
        }
        val player = dao.getPlayerById(playerId) ?: return@withContext OtpVerifyResult.AccountNotFound
        val uidBan = dao.getBannedFfUid(player.ffUid)
        if (player.isBanned || uidBan != null) {
            return@withContext OtpVerifyResult.AccountBanned(
                player.banReason.ifBlank { uidBan?.reason.orEmpty() }
            )
        }
        val storedOtp = dao.getPasswordResetOtp(playerId) ?: return@withContext OtpVerifyResult.InvalidOtp
        if (nowMillis > storedOtp.expiresAtMillis) {
            dao.deletePasswordResetOtp(playerId)
            return@withContext OtpVerifyResult.ExpiredOtp
        }
        if (storedOtp.otpCode != cleanOtp) {
            return@withContext OtpVerifyResult.InvalidOtp
        }
        OtpVerifyResult.Verified(playerId = player.id, playerName = player.displayName)
    }

    suspend fun resetPasswordWithOtp(
        playerId: Long,
        otpInput: String,
        newPassword: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ResetPasswordOutcome = withContext(Dispatchers.IO) {
        ensureSeeded()
        val salt = AuthSecurity.generateSaltHex()
        val hash = AuthSecurity.hashPassword(salt, newPassword)
        dao.resetPasswordWithOtpAtomic(
            playerId = playerId,
            otpCode = otpInput.trim(),
            newSalt = salt,
            newHash = hash,
            nowMillis = nowMillis
        )
    }

    private suspend fun findPlayerByMobile(mobileInput: String): PlayerAccountEntity? {
        val targetDigits = normalizePhoneDigits(mobileInput)
        if (targetDigits.length < 10) return null
        return dao.getAllPlayersOnce().firstOrNull { candidate ->
            phoneDigitsMatch(candidate.mobileNumber, targetDigits) ||
                phoneDigitsMatch(candidate.identifier, targetDigits)
        }
    }

    suspend fun loginAdmin(password: String): AuthResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        if (!AuthSecurity.verifyAdminPassword(password)) {
            return@withContext AuthResult.InvalidCredentials
        }
        dao.upsertSession(SessionStateEntity(id = 1, role = "ADMIN", activePlayerId = null))
        AuthResult.Success
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        dao.upsertSession(SessionStateEntity(id = 1, role = "NONE", activePlayerId = null))
    }

    // Player actions
    suspend fun joinMatch(playerId: Long, match: TournamentMatch, uid: String): JoinOutcome =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            dao.joinMatchAtomic(
                playerId = playerId,
                matchId = match.id,
                uid = uid.trim(),
                txTitle = match.title,
                txSubtitle = "UID: ${uid.trim()} • ${match.mode} Entry Fee"
            )
        }

    suspend fun submitCoinDepositRequest(
        playerId: Long,
        playerName: String,
        amount: Int,
        paymentMethod: String,
        referenceId: String
    ): DepositOutcome = withContext(Dispatchers.IO) {
        ensureSeeded()
        if (amount < MIN_DEPOSIT_RUPEES) return@withContext DepositOutcome.BELOW_MINIMUM
        val cleanRef = referenceId.trim()
        if (cleanRef.isEmpty()) return@withContext DepositOutcome.INVALID_REFERENCE
        dao.insertPaymentRequest(
            CoinPaymentRequestEntity(
                playerId = playerId,
                playerName = playerName,
                requestType = "DEPOSIT",
                amount = amount,
                paymentAccount = cleanRef,
                paymentMethod = paymentMethod.trim(),
                status = "PENDING"
            )
        )
        DepositOutcome.SUCCESS
    }

    suspend fun requestWithdraw(
        playerId: Long,
        playerName: String,
        amount: Int,
        upiId: String
    ): WithdrawOutcome = withContext(Dispatchers.IO) {
        ensureSeeded()
        if (amount < MIN_WITHDRAW_RUPEES) return@withContext WithdrawOutcome.BELOW_MINIMUM
        dao.requestWithdrawAtomic(
            playerId = playerId,
            playerName = playerName,
            amount = amount,
            upiId = upiId.trim(),
            txTitle = "Withdraw Request",
            txSubtitle = "UPI ID: ${upiId.trim()}",
            minWithdrawAmount = MIN_WITHDRAW_RUPEES
        )
    }

    suspend fun submitSupportTicket(
        playerId: Long,
        playerName: String,
        topic: String,
        message: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val now = System.currentTimeMillis()
        dao.insertTicket(
            SupportTicketEntity(
                playerId = playerId,
                playerName = playerName,
                topic = topic.trim(),
                message = message.trim(),
                status = "OPEN",
                adminReply = "",
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    // Admin actions
    suspend fun createTournament(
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
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val effectiveTiers = prizePoolList
            .filter { it.rankLabel.isNotBlank() && it.prizeText.isNotBlank() }
            .ifEmpty { defaultPrizePoolTiers(prizePool, perKill) }
        val effectiveRules = rules
            .map { it.trim().replace("\n", " ") }
            .filter { it.isNotEmpty() }
            .ifEmpty { defaultTournamentRules(mode) }
        dao.insertMatch(
            TournamentMatchEntity(
                title = title.trim(),
                mode = mode.trim(),
                timeLabel = timeLabel.trim(),
                entryFee = entryFee,
                prizePool = prizePool,
                perKill = perKill,
                joinedSlots = 0,
                maxSlots = maxSlots,
                roomId = roomId.trim(),
                roomPass = roomPass.trim(),
                mapKey = mapKey,
                prizeBreakdown = serializePrizePoolTiers(effectiveTiers),
                rulesText = serializeTournamentRules(effectiveRules)
            )
        )
    }

    suspend fun updateTournamentScheduleAndInfo(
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
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val effectiveTiers = newPrizePoolList
            .filter { it.rankLabel.isNotBlank() && it.prizeText.isNotBlank() }
            .ifEmpty { defaultPrizePoolTiers(newPrizePool, newPerKill) }
        val cleanedRules = newRules
            .map { it.trim().replace("\n", " ") }
            .filter { it.isNotEmpty() }
        dao.updateMatch(
            TournamentMatchEntity(
                id = match.id,
                title = newTitle.trim(),
                mode = match.mode,
                timeLabel = newTimeLabel.trim(),
                entryFee = newEntryFee,
                prizePool = newPrizePool,
                perKill = newPerKill,
                joinedSlots = match.joinedSlots.coerceAtMost(newMaxSlots),
                maxSlots = newMaxSlots,
                roomId = newRoomId.trim(),
                roomPass = newRoomPass.trim(),
                mapKey = match.mapKey,
                prizeBreakdown = serializePrizePoolTiers(effectiveTiers),
                rulesText = if (cleanedRules.isEmpty()) RULES_EMPTY_SENTINEL else serializeTournamentRules(cleanedRules)
            )
        )
    }

    suspend fun updateTournamentPrizePoolList(
        matchId: Int,
        newPrizePool: Int,
        tiers: List<PrizePoolTier>
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val sanitized = tiers
            .map {
                PrizePoolTier(
                    rankLabel = it.rankLabel.trim().replace("|", " ").replace("\n", " "),
                    prizeText = formatPrizeValue(it.prizeText)
                )
            }
            .filter { it.rankLabel.isNotBlank() && it.prizeText.isNotBlank() }
        dao.updateTournamentPrizePool(
            matchId = matchId,
            prizePool = newPrizePool.coerceAtLeast(0),
            prizeBreakdown = serializePrizePoolTiers(sanitized)
        )
    }

    suspend fun updateTournamentRules(
        matchId: Int,
        rules: List<String>
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleaned = rules
            .map { it.trim().replace("\n", " ") }
            .filter { it.isNotEmpty() }
        dao.updateTournamentRules(
            matchId = matchId,
            rulesText = if (cleaned.isEmpty()) RULES_EMPTY_SENTINEL else serializeTournamentRules(cleaned)
        )
    }

    suspend fun deleteTournament(matchId: Int) = withContext(Dispatchers.IO) {
        ensureSeeded()
        dao.deleteTournamentWithRegistrations(matchId)
    }

    suspend fun updateArenaConfig(config: ArenaConfig) = withContext(Dispatchers.IO) {
        ensureSeeded()
        dao.upsertConfig(
            ArenaConfigEntity(
                id = 1,
                receiveUpiId = config.receiveUpiId.trim(),
                receiveMobileNumber = config.receiveMobileNumber.trim(),
                receiveNote = config.receiveNote.trim(),
                qrEnabled = config.qrEnabled,
                qrLabel = config.qrLabel.trim().ifBlank { "FF Arena Official Pay" },
                customQrImagePath = config.customQrImagePath.trim(),
                supportHelpline = config.supportHelpline.trim(),
                supportEmail = config.supportEmail.trim(),
                supportHours = config.supportHours.trim()
            )
        )
    }

    suspend fun addCoinsToPlayerAccount(
        playerId: Long,
        amount: Int,
        note: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        dao.depositCoinsAtomic(
            playerId = playerId,
            amount = amount,
            txTitle = "Admin Coin Credit",
            txSubtitle = note.ifBlank { "Coins added from Admin Panel" }
        )
    }

    suspend fun processPaymentRequest(
        requestId: Long,
        approve: Boolean,
        adminNote: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        dao.processPaymentRequestAtomic(requestId, approve, adminNote.trim())
    }

    suspend fun replySupportTicket(
        ticketId: Long,
        reply: String,
        markResolved: Boolean
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        dao.replyToTicket(
            ticketId = ticketId,
            reply = reply.trim(),
            status = if (markResolved) "RESOLVED" else "REPLIED",
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun banPlayerOrFfUid(
        playerId: Long?,
        ffUid: String,
        playerName: String,
        reason: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleanUid = ffUid.trim()
        val cleanName = playerName.trim()
        val cleanReason = reason.trim().ifBlank { "Rule violation by Admin" }
        val now = System.currentTimeMillis()
        if (playerId != null) {
            dao.banPlayerAtomic(
                playerId = playerId,
                ffUid = cleanUid,
                playerName = cleanName,
                reason = cleanReason,
                now = now
            )
        } else if (cleanUid.isNotEmpty()) {
            dao.banFfUidAtomic(
                ffUid = cleanUid,
                playerName = cleanName,
                reason = cleanReason,
                now = now
            )
        }
    }

    suspend fun unbanPlayerOrFfUid(
        playerId: Long?,
        ffUid: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        dao.unbanPlayerAtomic(playerId = playerId, ffUid = ffUid.trim())
    }

    private fun PlayerAccountEntity.toDomain() = PlayerAccount(
        id = id,
        displayName = displayName,
        identifier = identifier,
        mobileNumber = mobileNumber,
        ffUid = ffUid,
        balance = balance,
        createdAtMillis = createdAtMillis,
        referralCode = formatPlayerReferCode(id),
        referredByPlayerId = referredByPlayerId,
        referredByName = referredByName,
        referredByCode = referredByCode,
        referralBonusAmount = referralBonusAmount,
        isBanned = isBanned,
        banReason = banReason,
        bannedAtMillis = bannedAtMillis
    )

    private fun BannedFfUidEntity.toDomain() = BannedFfUid(
        ffUid = ffUid,
        playerName = playerName,
        reason = reason,
        bannedAtMillis = bannedAtMillis
    )

    private fun ArenaConfigEntity.toDomain() = ArenaConfig(
        receiveUpiId = receiveUpiId,
        receiveMobileNumber = receiveMobileNumber,
        receiveNote = receiveNote,
        qrEnabled = qrEnabled,
        qrLabel = qrLabel,
        customQrImagePath = customQrImagePath,
        supportHelpline = supportHelpline,
        supportEmail = supportEmail,
        supportHours = supportHours
    )

    private fun TournamentMatchEntity.toDomain(
        isJoined: Boolean,
        registeredUid: String?
    ) = TournamentMatch(
        id = id,
        title = title,
        mode = mode,
        timeLabel = timeLabel,
        entryFee = entryFee,
        prizePool = prizePool,
        perKill = perKill,
        joinedSlots = joinedSlots,
        maxSlots = maxSlots,
        isJoined = isJoined,
        registeredUid = registeredUid,
        roomId = roomId,
        roomPass = roomPass,
        mapKey = mapKey,
        prizePoolList = parsePrizePoolTiers(prizeBreakdown, prizePool, perKill),
        rules = parseTournamentRules(rulesText, mode)
    )

    private fun WalletTransactionEntity.toDomain() = WalletTransaction(
        id = id,
        title = title,
        subtitle = subtitle,
        amount = amount,
        type = when (type) {
            "DEPOSIT" -> TransactionType.DEPOSIT
            "WITHDRAW" -> TransactionType.WITHDRAW
            else -> TransactionType.ENTRY_FEE
        },
        createdAtMillis = createdAtMillis
    )

    private fun CoinPaymentRequestEntity.toDomain() = CoinPaymentRequest(
        id = id,
        playerId = playerId,
        playerName = playerName,
        requestType = if (requestType == "WITHDRAW") PaymentRequestType.WITHDRAW else PaymentRequestType.DEPOSIT,
        amount = amount,
        paymentAccount = paymentAccount,
        paymentMethod = paymentMethod,
        status = when (status) {
            "APPROVED" -> PaymentRequestStatus.APPROVED
            "REJECTED" -> PaymentRequestStatus.REJECTED
            else -> PaymentRequestStatus.PENDING
        },
        adminNote = adminNote,
        createdAtMillis = createdAtMillis
    )

    private fun SupportTicketEntity.toDomain() = SupportTicket(
        id = id,
        playerId = playerId,
        playerName = playerName,
        topic = topic,
        message = message,
        status = when (status) {
            "REPLIED" -> TicketStatus.REPLIED
            "RESOLVED" -> TicketStatus.RESOLVED
            else -> TicketStatus.OPEN
        },
        adminReply = adminReply,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        const val MIN_DEPOSIT_RUPEES = 5
        const val MIN_WITHDRAW_RUPEES = 50
        const val REFERRAL_BONUS_COINS = 5
        const val APP_REFER_CODE = "FF ARENA"
        const val OTP_VALIDITY_MILLIS = 5 * 60 * 1000L

        fun normalizePhoneDigits(raw: String): String =
            raw.filter { it.isDigit() }

        fun phoneDigitsMatch(candidateRaw: String, targetDigits: String): Boolean {
            val candidateDigits = normalizePhoneDigits(candidateRaw)
            if (candidateDigits.length < 10 || targetDigits.length < 10) return false
            return candidateDigits == targetDigits ||
                candidateDigits.takeLast(10) == targetDigits.takeLast(10)
        }

        fun maskMobileNumber(raw: String): String {
            val digits = normalizePhoneDigits(raw)
            if (digits.length < 4) return raw.trim()
            return "******${digits.takeLast(4)}"
        }

        fun formatPlayerReferCode(playerId: Long): String = "FFARENA-$playerId"

        fun formatPrizeValue(raw: String): String {
            val trimmed = raw.trim().replace("|", " ").replace("\n", " ")
            if (trimmed.isEmpty()) return ""
            return if (trimmed.all { it.isDigit() }) "₹$trimmed" else trimmed
        }

        fun serializePrizePoolTiers(tiers: List<PrizePoolTier>): String =
            tiers
                .mapNotNull { tier ->
                    val rank = tier.rankLabel.trim().replace("|", " ").replace("\n", " ")
                    val prize = formatPrizeValue(tier.prizeText)
                    if (rank.isNotEmpty() && prize.isNotEmpty()) "$rank|$prize" else null
                }
                .joinToString("\n")

        fun parsePrizePoolTiers(
            raw: String,
            prizePool: Int,
            perKill: Int
        ): List<PrizePoolTier> {
            val parsed = raw.lines()
                .mapNotNull { line ->
                    val parts = line.split("|", limit = 2)
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        PrizePoolTier(parts[0].trim(), parts[1].trim())
                    } else null
                }
            return if (parsed.isNotEmpty()) parsed else defaultPrizePoolTiers(prizePool, perKill)
        }

        fun defaultPrizePoolTiers(prizePool: Int, perKill: Int): List<PrizePoolTier> {
            val list = mutableListOf<PrizePoolTier>()
            if (prizePool > 0) {
                val first = (prizePool * 50) / 100
                val second = (prizePool * 30) / 100
                val third = (prizePool - first - second).coerceAtLeast(0)
                list += PrizePoolTier("1st Place (Booyah)", "₹$first")
                if (second > 0) list += PrizePoolTier("2nd Place", "₹$second")
                if (third > 0) list += PrizePoolTier("3rd Place", "₹$third")
            }
            if (perKill > 0) {
                list += PrizePoolTier("Per Kill Bonus", "₹$perKill / Kill")
            }
            return list
        }

        private const val RULES_EMPTY_SENTINEL = "__NONE__"

        fun serializeTournamentRules(rules: List<String>): String =
            rules
                .map { it.trim().replace("\n", " ") }
                .filter { it.isNotEmpty() }
                .joinToString("\n")

        fun parseTournamentRules(raw: String, mode: String = "SOLO"): List<String> {
            if (raw == RULES_EMPTY_SENTINEL) return emptyList()
            val parsed = raw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            return if (parsed.isNotEmpty()) parsed else defaultTournamentRules(mode)
        }

        fun defaultTournamentRules(mode: String = "SOLO"): List<String> {
            val rules = mutableListOf(
                "Join using only the Free Fire UID/IGN you entered during registration.",
                "No hacks, scripts, mods, or third-party tools — violators are banned without refund.",
                "Room ID & Password are revealed inside My Matches before match start.",
                "Enter the custom room at least 5 minutes early; late entries will not be refunded."
            )
            when (mode.uppercase()) {
                "SOLO" -> rules += "No teaming with other players in Solo matches."
                "DUO" -> rules += "Both Duo teammates must join the same slot before start."
                "SQUAD" -> rules += "No grenade/emulator abuse unless allowed; full squad must enter on time."
            }
            return rules
        }

        fun filterPlayersByFfIdOrName(
            players: List<PlayerAccount>,
            query: String
        ): List<PlayerAccount> {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return players
            val lower = trimmed.lowercase()
            return players
                .filter { player ->
                    player.ffUid.contains(lower, ignoreCase = true) ||
                        player.displayName.contains(lower, ignoreCase = true) ||
                        player.identifier.contains(lower, ignoreCase = true) ||
                        player.mobileNumber.contains(lower, ignoreCase = true)
                }
                .sortedWith(
                    compareByDescending<PlayerAccount> { it.ffUid.equals(trimmed, ignoreCase = true) }
                        .thenByDescending { it.ffUid.startsWith(trimmed, ignoreCase = true) }
                        .thenByDescending { it.displayName.startsWith(trimmed, ignoreCase = true) }
                        .thenBy { it.displayName.lowercase() }
                )
        }

        fun defaultMatches(): List<TournamentMatchEntity> = listOf(
            TournamentMatchEntity(
                id = 1,
                title = "Bermuda Full Map (Solo)",
                mode = "SOLO",
                timeLabel = "Today 8:00 PM",
                entryFee = 20,
                prizePool = 500,
                perKill = 10,
                joinedSlots = 38,
                maxSlots = 48,
                roomId = "8492014",
                roomPass = "FF2026",
                mapKey = "bermuda",
                prizeBreakdown = serializePrizePoolTiers(
                    listOf(
                        PrizePoolTier("1st Place (Booyah)", "₹250"),
                        PrizePoolTier("2nd Place", "₹150"),
                        PrizePoolTier("3rd Place", "₹100"),
                        PrizePoolTier("Per Kill Bonus", "₹10 / Kill")
                    )
                )
            ),
            TournamentMatchEntity(
                id = 2,
                title = "Clash Squad 4v4 Battle",
                mode = "SQUAD",
                timeLabel = "Today 9:30 PM",
                entryFee = 50,
                prizePool = 350,
                perKill = 0,
                joinedSlots = 1,
                maxSlots = 2,
                roomId = "9921045",
                roomPass = "CSWIN",
                mapKey = "clash_squad",
                prizeBreakdown = serializePrizePoolTiers(
                    listOf(
                        PrizePoolTier("Winning Squad (Booyah)", "₹300"),
                        PrizePoolTier("MVP Player", "₹50")
                    )
                )
            ),
            TournamentMatchEntity(
                id = 3,
                title = "Purgatory Duo Survival",
                mode = "DUO",
                timeLabel = "Tomorrow 5:00 PM",
                entryFee = 30,
                prizePool = 600,
                perKill = 15,
                joinedSlots = 12,
                maxSlots = 24,
                roomId = "7741209",
                roomPass = "DUO99",
                mapKey = "purgatory",
                prizeBreakdown = serializePrizePoolTiers(
                    listOf(
                        PrizePoolTier("1st Place Duo (Booyah)", "₹300"),
                        PrizePoolTier("2nd Place Duo", "₹180"),
                        PrizePoolTier("3rd Place Duo", "₹120"),
                        PrizePoolTier("Per Kill Bonus", "₹15 / Kill")
                    )
                )
            )
        )
    }
}
