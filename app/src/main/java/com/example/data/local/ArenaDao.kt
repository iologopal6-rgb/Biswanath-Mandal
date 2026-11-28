package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class JoinOutcome {
    SUCCESS,
    NOT_FOUND,
    ALREADY_JOINED,
    SLOT_FULL,
    INSUFFICIENT_BALANCE,
    PLAYER_BANNED
}

enum class WithdrawOutcome {
    SUCCESS,
    BELOW_MINIMUM,
    INSUFFICIENT_BALANCE
}

enum class DepositOutcome {
    SUCCESS,
    BELOW_MINIMUM,
    INVALID_REFERENCE
}

enum class ResetPasswordOutcome {
    SUCCESS,
    INVALID_OTP,
    OTP_EXPIRED,
    ACCOUNT_NOT_FOUND,
    ACCOUNT_BANNED
}

@Dao
interface ArenaDao {

    // Session & Accounts
    @Query("SELECT * FROM session_state WHERE id = 1 LIMIT 1")
    fun observeSession(): Flow<SessionStateEntity?>

    @Query("SELECT * FROM session_state WHERE id = 1 LIMIT 1")
    suspend fun getSession(): SessionStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionStateEntity)

    @Query("SELECT * FROM player_accounts ORDER BY createdAtMillis DESC")
    fun observeAllPlayers(): Flow<List<PlayerAccountEntity>>

    @Query("SELECT * FROM player_accounts WHERE id = :playerId LIMIT 1")
    fun observePlayerById(playerId: Long): Flow<PlayerAccountEntity?>

    @Query("SELECT * FROM player_accounts WHERE id = :playerId LIMIT 1")
    suspend fun getPlayerById(playerId: Long): PlayerAccountEntity?

    @Query("SELECT * FROM player_accounts WHERE LOWER(identifier) = LOWER(:identifier) LIMIT 1")
    suspend fun getPlayerByIdentifier(identifier: String): PlayerAccountEntity?

    @Query("SELECT * FROM player_accounts ORDER BY createdAtMillis DESC")
    suspend fun getAllPlayersOnce(): List<PlayerAccountEntity>

    @Query("UPDATE player_accounts SET passwordSalt = :passwordSalt, passwordHash = :passwordHash WHERE id = :playerId")
    suspend fun updatePlayerPassword(playerId: Long, passwordSalt: String, passwordHash: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPasswordResetOtp(otp: PasswordResetOtpEntity)

    @Query("SELECT * FROM password_reset_otps WHERE playerId = :playerId LIMIT 1")
    suspend fun getPasswordResetOtp(playerId: Long): PasswordResetOtpEntity?

    @Query("DELETE FROM password_reset_otps WHERE playerId = :playerId")
    suspend fun deletePasswordResetOtp(playerId: Long)

    @Query("SELECT COUNT(*) FROM player_accounts")
    suspend fun getPlayerCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlayer(account: PlayerAccountEntity): Long

    @Query("UPDATE player_accounts SET balance = balance + :amount WHERE id = :playerId")
    suspend fun addPlayerBalance(playerId: Long, amount: Int): Int

    @Query("UPDATE player_accounts SET balance = balance - :amount WHERE id = :playerId AND balance >= :amount")
    suspend fun deductPlayerBalanceIfEnough(playerId: Long, amount: Int): Int

    @Query("SELECT * FROM player_accounts WHERE referredByPlayerId = :referrerId ORDER BY createdAtMillis DESC")
    fun observeReferredPlayers(referrerId: Long): Flow<List<PlayerAccountEntity>>

    @Query(
        "UPDATE player_accounts SET referredByPlayerId = :referrerId, referredByName = :referrerName, " +
            "referredByCode = :referCodeUsed, referralBonusAmount = :bonusAmount WHERE id = :playerId"
    )
    suspend fun updatePlayerReferralInfo(
        playerId: Long,
        referrerId: Long?,
        referrerName: String,
        referCodeUsed: String,
        bonusAmount: Int
    )

    @Query(
        "UPDATE player_accounts SET isBanned = :isBanned, banReason = :banReason, " +
            "bannedAtMillis = :bannedAtMillis WHERE id = :playerId"
    )
    suspend fun updatePlayerBanStatus(
        playerId: Long,
        isBanned: Boolean,
        banReason: String,
        bannedAtMillis: Long?
    )

    @Query(
        "UPDATE player_accounts SET isBanned = :isBanned, banReason = :banReason, " +
            "bannedAtMillis = :bannedAtMillis WHERE LOWER(ffUid) = LOWER(:ffUid)"
    )
    suspend fun updatePlayersBanStatusByFfUid(
        ffUid: String,
        isBanned: Boolean,
        banReason: String,
        bannedAtMillis: Long?
    )

    @Query("SELECT * FROM banned_ff_uids ORDER BY bannedAtMillis DESC")
    fun observeBannedFfUids(): Flow<List<BannedFfUidEntity>>

    @Query("SELECT * FROM banned_ff_uids WHERE LOWER(ffUid) = LOWER(:ffUid) LIMIT 1")
    suspend fun getBannedFfUid(ffUid: String): BannedFfUidEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBannedFfUid(entity: BannedFfUidEntity)

    @Query("DELETE FROM banned_ff_uids WHERE LOWER(ffUid) = LOWER(:ffUid)")
    suspend fun deleteBannedFfUid(ffUid: String)

    @Query("UPDATE session_state SET role = 'NONE', activePlayerId = NULL WHERE id = 1 AND role = 'PLAYER' AND activePlayerId = :playerId")
    suspend fun clearSessionIfPlayer(playerId: Long)

    @Query(
        "UPDATE session_state SET role = 'NONE', activePlayerId = NULL " +
            "WHERE id = 1 AND role = 'PLAYER' AND activePlayerId IN " +
            "(SELECT id FROM player_accounts WHERE LOWER(ffUid) = LOWER(:ffUid))"
    )
    suspend fun clearSessionIfFfUid(ffUid: String)

    // Arena Config (Payment Receive + Customer Care)
    @Query("SELECT * FROM arena_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<ArenaConfigEntity?>

    @Query("SELECT * FROM arena_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): ArenaConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: ArenaConfigEntity)

    // Matches & Registrations
    @Query("SELECT * FROM tournament_matches ORDER BY id ASC")
    fun observeMatches(): Flow<List<TournamentMatchEntity>>

    @Query("SELECT * FROM tournament_matches WHERE id = :matchId LIMIT 1")
    suspend fun getMatchById(matchId: Int): TournamentMatchEntity?

    @Query("SELECT COUNT(*) FROM tournament_matches")
    suspend fun getMatchCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMatchesIgnore(matches: List<TournamentMatchEntity>)

    @Insert
    suspend fun insertMatch(match: TournamentMatchEntity): Long

    @Update
    suspend fun updateMatch(match: TournamentMatchEntity)

    @Query("UPDATE tournament_matches SET prizePool = :prizePool, prizeBreakdown = :prizeBreakdown WHERE id = :matchId")
    suspend fun updateTournamentPrizePool(matchId: Int, prizePool: Int, prizeBreakdown: String)

    @Query("UPDATE tournament_matches SET rulesText = :rulesText WHERE id = :matchId")
    suspend fun updateTournamentRules(matchId: Int, rulesText: String)

    @Query("DELETE FROM tournament_matches WHERE id = :matchId")
    suspend fun deleteMatchById(matchId: Int)

    @Query("DELETE FROM match_registrations WHERE matchId = :matchId")
    suspend fun deleteRegistrationsForMatch(matchId: Int)

    @Query("SELECT * FROM match_registrations WHERE playerId = :playerId")
    fun observeRegistrationsForPlayer(playerId: Long): Flow<List<MatchRegistrationEntity>>

    @Query("SELECT * FROM match_registrations ORDER BY joinedAtMillis DESC, id DESC")
    fun observeAllRegistrations(): Flow<List<MatchRegistrationEntity>>

    @Query("SELECT * FROM match_registrations WHERE playerId = :playerId AND matchId = :matchId LIMIT 1")
    suspend fun getRegistration(playerId: Long, matchId: Int): MatchRegistrationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRegistration(registration: MatchRegistrationEntity)

    @Query("UPDATE tournament_matches SET joinedSlots = joinedSlots + 1 WHERE id = :matchId AND joinedSlots < maxSlots")
    suspend fun incrementMatchSlot(matchId: Int): Int

    // Transactions
    @Query("SELECT * FROM wallet_transactions WHERE playerId = :playerId ORDER BY createdAtMillis DESC, id DESC")
    fun observeTransactionsForPlayer(playerId: Long): Flow<List<WalletTransactionEntity>>

    @Insert
    suspend fun insertTransaction(transaction: WalletTransactionEntity)

    @Query("SELECT * FROM wallet_transactions WHERE title = 'ওয়েলকাম বোনাস (Demo)' OR subtitle = 'শুরু করার জন্য ফ্রি ডেমো কয়েন'")
    suspend fun getLegacyWelcomeBonusTransactions(): List<WalletTransactionEntity>

    @Query("DELETE FROM wallet_transactions WHERE id = :txId")
    suspend fun deleteTransactionById(txId: Long)

    @Query("UPDATE player_accounts SET balance = MAX(0, balance - :amount) WHERE id = :playerId")
    suspend fun clampDeductPlayerBalance(playerId: Long, amount: Int)

    @Transaction
    suspend fun revokeLegacyWelcomeBonusesAtomic() {
        val legacyBonuses = getLegacyWelcomeBonusTransactions()
        for (tx in legacyBonuses) {
            if (tx.amount > 0) {
                clampDeductPlayerBalance(tx.playerId, tx.amount)
            }
            deleteTransactionById(tx.id)
        }
    }

    // Coin Payment Requests
    @Query("SELECT * FROM coin_payment_requests WHERE playerId = :playerId ORDER BY createdAtMillis DESC, id DESC")
    fun observePaymentRequestsForPlayer(playerId: Long): Flow<List<CoinPaymentRequestEntity>>

    @Query("SELECT * FROM coin_payment_requests ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, createdAtMillis DESC, id DESC")
    fun observeAllPaymentRequests(): Flow<List<CoinPaymentRequestEntity>>

    @Query("SELECT * FROM coin_payment_requests WHERE id = :requestId LIMIT 1")
    suspend fun getPaymentRequestById(requestId: Long): CoinPaymentRequestEntity?

    @Insert
    suspend fun insertPaymentRequest(request: CoinPaymentRequestEntity): Long

    @Query("UPDATE coin_payment_requests SET status = :status, adminNote = :adminNote WHERE id = :requestId")
    suspend fun updatePaymentRequestStatus(requestId: Long, status: String, adminNote: String)

    // Customer Care Tickets
    @Query("SELECT * FROM support_tickets WHERE playerId = :playerId ORDER BY updatedAtMillis DESC, id DESC")
    fun observeTicketsForPlayer(playerId: Long): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets ORDER BY CASE WHEN status = 'OPEN' THEN 0 WHEN status = 'REPLIED' THEN 1 ELSE 2 END, updatedAtMillis DESC, id DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Insert
    suspend fun insertTicket(ticket: SupportTicketEntity): Long

    @Query("UPDATE support_tickets SET adminReply = :reply, status = :status, updatedAtMillis = :updatedAt WHERE id = :ticketId")
    suspend fun replyToTicket(ticketId: Long, reply: String, status: String, updatedAt: Long)

    // Atomic Transactions
    @Transaction
    suspend fun joinMatchAtomic(
        playerId: Long,
        matchId: Int,
        uid: String,
        txTitle: String,
        txSubtitle: String
    ): JoinOutcome {
        val match = getMatchById(matchId) ?: return JoinOutcome.NOT_FOUND
        if (getRegistration(playerId, matchId) != null) return JoinOutcome.ALREADY_JOINED
        if (match.joinedSlots >= match.maxSlots) return JoinOutcome.SLOT_FULL

        val player = getPlayerById(playerId) ?: return JoinOutcome.INSUFFICIENT_BALANCE
        if (player.isBanned || getBannedFfUid(player.ffUid) != null || getBannedFfUid(uid) != null) {
            return JoinOutcome.PLAYER_BANNED
        }
        if (player.balance < match.entryFee) return JoinOutcome.INSUFFICIENT_BALANCE

        val deducted = deductPlayerBalanceIfEnough(playerId, match.entryFee)
        if (deducted == 0) return JoinOutcome.INSUFFICIENT_BALANCE

        val slotUpdated = incrementMatchSlot(matchId)
        if (slotUpdated == 0) {
            addPlayerBalance(playerId, match.entryFee)
            return JoinOutcome.SLOT_FULL
        }

        insertRegistration(
            MatchRegistrationEntity(
                playerId = playerId,
                matchId = matchId,
                registeredUid = uid
            )
        )
        insertTransaction(
            WalletTransactionEntity(
                playerId = playerId,
                title = txTitle,
                subtitle = txSubtitle,
                amount = -match.entryFee,
                type = "ENTRY_FEE"
            )
        )
        return JoinOutcome.SUCCESS
    }

    @Transaction
    suspend fun depositCoinsAtomic(
        playerId: Long,
        amount: Int,
        txTitle: String,
        txSubtitle: String
    ) {
        addPlayerBalance(playerId, amount)
        insertTransaction(
            WalletTransactionEntity(
                playerId = playerId,
                title = txTitle,
                subtitle = txSubtitle,
                amount = amount,
                type = "DEPOSIT"
            )
        )
    }

    @Transaction
    suspend fun requestWithdrawAtomic(
        playerId: Long,
        playerName: String,
        amount: Int,
        upiId: String,
        txTitle: String,
        txSubtitle: String,
        minWithdrawAmount: Int = 50
    ): WithdrawOutcome {
        if (amount < minWithdrawAmount) return WithdrawOutcome.BELOW_MINIMUM
        val deducted = deductPlayerBalanceIfEnough(playerId, amount)
        if (deducted == 0) return WithdrawOutcome.INSUFFICIENT_BALANCE

        insertPaymentRequest(
            CoinPaymentRequestEntity(
                playerId = playerId,
                playerName = playerName,
                requestType = "WITHDRAW",
                amount = amount,
                paymentAccount = upiId,
                paymentMethod = "UPI ID",
                status = "PENDING"
            )
        )
        insertTransaction(
            WalletTransactionEntity(
                playerId = playerId,
                title = txTitle,
                subtitle = txSubtitle,
                amount = -amount,
                type = "WITHDRAW"
            )
        )
        return WithdrawOutcome.SUCCESS
    }

    @Transaction
    suspend fun processPaymentRequestAtomic(
        requestId: Long,
        approve: Boolean,
        adminNote: String
    ) {
        val request = getPaymentRequestById(requestId) ?: return
        if (request.status != "PENDING") return

        if (approve) {
            updatePaymentRequestStatus(requestId, "APPROVED", adminNote)
            if (request.requestType == "DEPOSIT") {
                addPlayerBalance(request.playerId, request.amount)
                insertTransaction(
                    WalletTransactionEntity(
                        playerId = request.playerId,
                        title = "Admin Coin Approved",
                        subtitle = "${request.paymentMethod}: ${request.paymentAccount}",
                        amount = request.amount,
                        type = "DEPOSIT"
                    )
                )
            }
        } else {
            updatePaymentRequestStatus(requestId, "REJECTED", adminNote)
            if (request.requestType == "WITHDRAW") {
                addPlayerBalance(request.playerId, request.amount)
                insertTransaction(
                    WalletTransactionEntity(
                        playerId = request.playerId,
                        title = "Withdraw Rejected (Refund)",
                        subtitle = adminNote.ifBlank { request.paymentAccount },
                        amount = request.amount,
                        type = "DEPOSIT"
                    )
                )
            }
        }
    }

    @Transaction
    suspend fun applyReferralBonusAtomic(
        newPlayerId: Long,
        referrerId: Long?,
        referrerName: String,
        referCodeUsed: String,
        bonusAmount: Int,
        newPlayerTxTitle: String,
        newPlayerTxSubtitle: String,
        referrerTxTitle: String,
        referrerTxSubtitle: String
    ): Boolean {
        val newPlayer = getPlayerById(newPlayerId) ?: return false
        if (newPlayer.referredByCode.isNotBlank()) return false
        if (referrerId != null && referrerId == newPlayerId) return false

        updatePlayerReferralInfo(
            playerId = newPlayerId,
            referrerId = referrerId,
            referrerName = referrerName,
            referCodeUsed = referCodeUsed,
            bonusAmount = bonusAmount
        )
        addPlayerBalance(newPlayerId, bonusAmount)
        insertTransaction(
            WalletTransactionEntity(
                playerId = newPlayerId,
                title = newPlayerTxTitle,
                subtitle = newPlayerTxSubtitle,
                amount = bonusAmount,
                type = "DEPOSIT"
            )
        )

        if (referrerId != null && getPlayerById(referrerId) != null) {
            addPlayerBalance(referrerId, bonusAmount)
            insertTransaction(
                WalletTransactionEntity(
                    playerId = referrerId,
                    title = referrerTxTitle,
                    subtitle = referrerTxSubtitle,
                    amount = bonusAmount,
                    type = "DEPOSIT"
                )
            )
        }
        return true
    }

    @Transaction
    suspend fun banPlayerAtomic(
        playerId: Long,
        ffUid: String,
        playerName: String,
        reason: String,
        now: Long
    ) {
        updatePlayerBanStatus(
            playerId = playerId,
            isBanned = true,
            banReason = reason,
            bannedAtMillis = now
        )
        val cleanUid = ffUid.trim()
        if (cleanUid.isNotEmpty()) {
            updatePlayersBanStatusByFfUid(
                ffUid = cleanUid,
                isBanned = true,
                banReason = reason,
                bannedAtMillis = now
            )
            upsertBannedFfUid(
                BannedFfUidEntity(
                    ffUid = cleanUid,
                    playerName = playerName,
                    reason = reason,
                    bannedAtMillis = now
                )
            )
            clearSessionIfFfUid(cleanUid)
        }
        clearSessionIfPlayer(playerId)
    }

    @Transaction
    suspend fun banFfUidAtomic(
        ffUid: String,
        playerName: String,
        reason: String,
        now: Long
    ) {
        val cleanUid = ffUid.trim()
        if (cleanUid.isEmpty()) return
        upsertBannedFfUid(
            BannedFfUidEntity(
                ffUid = cleanUid,
                playerName = playerName,
                reason = reason,
                bannedAtMillis = now
            )
        )
        updatePlayersBanStatusByFfUid(
            ffUid = cleanUid,
            isBanned = true,
            banReason = reason,
            bannedAtMillis = now
        )
        clearSessionIfFfUid(cleanUid)
    }

    @Transaction
    suspend fun unbanPlayerAtomic(
        playerId: Long?,
        ffUid: String
    ) {
        if (playerId != null) {
            updatePlayerBanStatus(
                playerId = playerId,
                isBanned = false,
                banReason = "",
                bannedAtMillis = null
            )
        }
        val cleanUid = ffUid.trim()
        if (cleanUid.isNotEmpty()) {
            deleteBannedFfUid(cleanUid)
            updatePlayersBanStatusByFfUid(
                ffUid = cleanUid,
                isBanned = false,
                banReason = "",
                bannedAtMillis = null
            )
        }
    }

    @Transaction
    suspend fun resetPasswordWithOtpAtomic(
        playerId: Long,
        otpCode: String,
        newSalt: String,
        newHash: String,
        nowMillis: Long
    ): ResetPasswordOutcome {
        val player = getPlayerById(playerId) ?: return ResetPasswordOutcome.ACCOUNT_NOT_FOUND
        if (player.isBanned || getBannedFfUid(player.ffUid) != null) {
            return ResetPasswordOutcome.ACCOUNT_BANNED
        }
        val storedOtp = getPasswordResetOtp(playerId) ?: return ResetPasswordOutcome.INVALID_OTP
        if (nowMillis > storedOtp.expiresAtMillis) {
            deletePasswordResetOtp(playerId)
            return ResetPasswordOutcome.OTP_EXPIRED
        }
        if (storedOtp.otpCode != otpCode.trim()) {
            return ResetPasswordOutcome.INVALID_OTP
        }
        updatePlayerPassword(playerId, newSalt, newHash)
        deletePasswordResetOtp(playerId)
        return ResetPasswordOutcome.SUCCESS
    }

    @Transaction
    suspend fun deleteTournamentWithRegistrations(matchId: Int) {
        deleteRegistrationsForMatch(matchId)
        deleteMatchById(matchId)
    }
}
