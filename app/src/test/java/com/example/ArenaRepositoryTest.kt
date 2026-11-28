package com.example

import com.example.data.local.ArenaConfigEntity
import com.example.data.local.ArenaDao
import com.example.data.local.BannedFfUidEntity
import com.example.data.local.CoinPaymentRequestEntity
import com.example.data.local.DepositOutcome
import com.example.data.local.JoinOutcome
import com.example.data.local.MatchRegistrationEntity
import com.example.data.local.PasswordResetOtpEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.ResetPasswordOutcome
import com.example.data.local.SessionStateEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TournamentMatchEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.local.WithdrawOutcome
import com.example.data.qr.QrCodeEncoder
import com.example.data.repository.ArenaConfig
import com.example.data.repository.ArenaRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.OtpSendResult
import com.example.data.repository.OtpVerifyResult
import com.example.data.repository.PaymentRequestStatus
import com.example.data.repository.PaymentRequestType
import com.example.data.repository.PrizePoolTier
import com.example.data.repository.ReferralClaimOutcome
import com.example.data.repository.SessionRole
import com.example.data.repository.TicketStatus
import com.example.data.repository.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeArenaDao : ArenaDao {
    private val sessionFlow = MutableStateFlow<SessionStateEntity?>(null)
    private val playersFlow = MutableStateFlow<List<PlayerAccountEntity>>(emptyList())
    private val configFlow = MutableStateFlow<ArenaConfigEntity?>(null)
    private val matchesFlow = MutableStateFlow<List<TournamentMatchEntity>>(emptyList())
    private val registrationsFlow = MutableStateFlow<List<MatchRegistrationEntity>>(emptyList())
    private val txFlow = MutableStateFlow<List<WalletTransactionEntity>>(emptyList())
    private val requestsFlow = MutableStateFlow<List<CoinPaymentRequestEntity>>(emptyList())
    private val ticketsFlow = MutableStateFlow<List<SupportTicketEntity>>(emptyList())
    private val bannedFfUidsFlow = MutableStateFlow<List<BannedFfUidEntity>>(emptyList())
    private val otpsMap = mutableMapOf<Long, PasswordResetOtpEntity>()

    private var playerSeq = 1L
    private var matchSeq = 10
    private var regSeq = 1L
    private var txSeq = 1L
    private var requestSeq = 1L
    private var ticketSeq = 1L

    override fun observeSession(): Flow<SessionStateEntity?> = sessionFlow
    override suspend fun getSession(): SessionStateEntity? = sessionFlow.value
    override suspend fun upsertSession(session: SessionStateEntity) {
        sessionFlow.value = session
    }

    override fun observeAllPlayers(): Flow<List<PlayerAccountEntity>> =
        playersFlow.map { list -> list.sortedByDescending { it.createdAtMillis } }

    override fun observePlayerById(playerId: Long): Flow<PlayerAccountEntity?> =
        playersFlow.map { list -> list.firstOrNull { it.id == playerId } }

    override suspend fun getPlayerById(playerId: Long): PlayerAccountEntity? =
        playersFlow.value.firstOrNull { it.id == playerId }

    override suspend fun getPlayerByIdentifier(identifier: String): PlayerAccountEntity? =
        playersFlow.value.firstOrNull { it.identifier.equals(identifier, ignoreCase = true) }

    override suspend fun getAllPlayersOnce(): List<PlayerAccountEntity> =
        playersFlow.value.sortedByDescending { it.createdAtMillis }

    override suspend fun updatePlayerPassword(playerId: Long, passwordSalt: String, passwordHash: String) {
        playersFlow.value = playersFlow.value.map { p ->
            if (p.id == playerId) p.copy(passwordSalt = passwordSalt, passwordHash = passwordHash) else p
        }
    }

    override suspend fun upsertPasswordResetOtp(otp: PasswordResetOtpEntity) {
        otpsMap[otp.playerId] = otp
    }

    override suspend fun getPasswordResetOtp(playerId: Long): PasswordResetOtpEntity? =
        otpsMap[playerId]

    override suspend fun deletePasswordResetOtp(playerId: Long) {
        otpsMap.remove(playerId)
    }

    override suspend fun getPlayerCount(): Int = playersFlow.value.size

    override suspend fun insertPlayer(account: PlayerAccountEntity): Long {
        val nextId = if (account.id != 0L) account.id else playerSeq++
        val saved = account.copy(id = nextId)
        playersFlow.value = playersFlow.value + saved
        return nextId
    }

    override suspend fun addPlayerBalance(playerId: Long, amount: Int): Int {
        var updated = 0
        playersFlow.value = playersFlow.value.map { p ->
            if (p.id == playerId) {
                updated = 1
                p.copy(balance = p.balance + amount)
            } else p
        }
        return updated
    }

    override suspend fun deductPlayerBalanceIfEnough(playerId: Long, amount: Int): Int {
        var updated = 0
        playersFlow.value = playersFlow.value.map { p ->
            if (p.id == playerId && p.balance >= amount) {
                updated = 1
                p.copy(balance = p.balance - amount)
            } else p
        }
        return updated
    }

    override fun observeReferredPlayers(referrerId: Long): Flow<List<PlayerAccountEntity>> =
        playersFlow.map { list ->
            list.filter { it.referredByPlayerId == referrerId }
                .sortedByDescending { it.createdAtMillis }
        }

    override suspend fun updatePlayerReferralInfo(
        playerId: Long,
        referrerId: Long?,
        referrerName: String,
        referCodeUsed: String,
        bonusAmount: Int
    ) {
        playersFlow.value = playersFlow.value.map { p ->
            if (p.id == playerId) {
                p.copy(
                    referredByPlayerId = referrerId,
                    referredByName = referrerName,
                    referredByCode = referCodeUsed,
                    referralBonusAmount = bonusAmount
                )
            } else p
        }
    }

    override suspend fun updatePlayerBanStatus(
        playerId: Long,
        isBanned: Boolean,
        banReason: String,
        bannedAtMillis: Long?
    ) {
        playersFlow.value = playersFlow.value.map { p ->
            if (p.id == playerId) {
                p.copy(isBanned = isBanned, banReason = banReason, bannedAtMillis = bannedAtMillis)
            } else p
        }
    }

    override suspend fun updatePlayersBanStatusByFfUid(
        ffUid: String,
        isBanned: Boolean,
        banReason: String,
        bannedAtMillis: Long?
    ) {
        playersFlow.value = playersFlow.value.map { p ->
            if (p.ffUid.equals(ffUid, ignoreCase = true)) {
                p.copy(isBanned = isBanned, banReason = banReason, bannedAtMillis = bannedAtMillis)
            } else p
        }
    }

    override fun observeBannedFfUids(): Flow<List<BannedFfUidEntity>> =
        bannedFfUidsFlow.map { list -> list.sortedByDescending { it.bannedAtMillis } }

    override suspend fun getBannedFfUid(ffUid: String): BannedFfUidEntity? =
        bannedFfUidsFlow.value.firstOrNull { it.ffUid.equals(ffUid, ignoreCase = true) }

    override suspend fun upsertBannedFfUid(entity: BannedFfUidEntity) {
        bannedFfUidsFlow.value = bannedFfUidsFlow.value.filterNot {
            it.ffUid.equals(entity.ffUid, ignoreCase = true)
        } + entity
    }

    override suspend fun deleteBannedFfUid(ffUid: String) {
        bannedFfUidsFlow.value = bannedFfUidsFlow.value.filterNot {
            it.ffUid.equals(ffUid, ignoreCase = true)
        }
    }

    override suspend fun clearSessionIfPlayer(playerId: Long) {
        val current = sessionFlow.value
        if (current != null && current.role == "PLAYER" && current.activePlayerId == playerId) {
            sessionFlow.value = SessionStateEntity(id = 1, role = "NONE", activePlayerId = null)
        }
    }

    override suspend fun clearSessionIfFfUid(ffUid: String) {
        val current = sessionFlow.value
        if (current != null && current.role == "PLAYER" && current.activePlayerId != null) {
            val player = playersFlow.value.firstOrNull { it.id == current.activePlayerId }
            if (player != null && player.ffUid.equals(ffUid, ignoreCase = true)) {
                sessionFlow.value = SessionStateEntity(id = 1, role = "NONE", activePlayerId = null)
            }
        }
    }

    override fun observeConfig(): Flow<ArenaConfigEntity?> = configFlow
    override suspend fun getConfig(): ArenaConfigEntity? = configFlow.value
    override suspend fun upsertConfig(config: ArenaConfigEntity) {
        configFlow.value = config
    }

    override fun observeMatches(): Flow<List<TournamentMatchEntity>> =
        matchesFlow.map { list -> list.sortedBy { it.id } }

    override suspend fun getMatchById(matchId: Int): TournamentMatchEntity? =
        matchesFlow.value.firstOrNull { it.id == matchId }

    override suspend fun getMatchCount(): Int = matchesFlow.value.size

    override suspend fun insertMatchesIgnore(matches: List<TournamentMatchEntity>) {
        if (matchesFlow.value.isEmpty()) {
            matchesFlow.value = matches
        }
    }

    override suspend fun insertMatch(match: TournamentMatchEntity): Long {
        val id = if (match.id != 0) match.id else matchSeq++
        matchesFlow.value = matchesFlow.value + match.copy(id = id)
        return id.toLong()
    }

    override suspend fun updateMatch(match: TournamentMatchEntity) {
        matchesFlow.value = matchesFlow.value.map { if (it.id == match.id) match else it }
    }

    override suspend fun updateTournamentPrizePool(matchId: Int, prizePool: Int, prizeBreakdown: String) {
        matchesFlow.value = matchesFlow.value.map {
            if (it.id == matchId) it.copy(prizePool = prizePool, prizeBreakdown = prizeBreakdown) else it
        }
    }

    override suspend fun updateTournamentRules(matchId: Int, rulesText: String) {
        matchesFlow.value = matchesFlow.value.map {
            if (it.id == matchId) it.copy(rulesText = rulesText) else it
        }
    }

    override suspend fun deleteMatchById(matchId: Int) {
        matchesFlow.value = matchesFlow.value.filterNot { it.id == matchId }
    }

    override suspend fun deleteRegistrationsForMatch(matchId: Int) {
        registrationsFlow.value = registrationsFlow.value.filterNot { it.matchId == matchId }
    }

    override fun observeRegistrationsForPlayer(playerId: Long): Flow<List<MatchRegistrationEntity>> =
        registrationsFlow.map { list -> list.filter { it.playerId == playerId } }

    override fun observeAllRegistrations(): Flow<List<MatchRegistrationEntity>> =
        registrationsFlow.map { list -> list.sortedByDescending { it.joinedAtMillis } }

    override suspend fun getRegistration(playerId: Long, matchId: Int): MatchRegistrationEntity? =
        registrationsFlow.value.firstOrNull { it.playerId == playerId && it.matchId == matchId }

    override suspend fun insertRegistration(registration: MatchRegistrationEntity) {
        registrationsFlow.value = registrationsFlow.value + registration.copy(id = regSeq++)
    }

    override suspend fun incrementMatchSlot(matchId: Int): Int {
        var updated = 0
        matchesFlow.value = matchesFlow.value.map { m ->
            if (m.id == matchId && m.joinedSlots < m.maxSlots) {
                updated = 1
                m.copy(joinedSlots = m.joinedSlots + 1)
            } else m
        }
        return updated
    }

    override fun observeTransactionsForPlayer(playerId: Long): Flow<List<WalletTransactionEntity>> =
        txFlow.map { list -> list.filter { it.playerId == playerId } }

    override suspend fun insertTransaction(transaction: WalletTransactionEntity) {
        val next = transaction.copy(id = txSeq++)
        txFlow.value = listOf(next) + txFlow.value
    }

    override suspend fun getLegacyWelcomeBonusTransactions(): List<WalletTransactionEntity> =
        txFlow.value.filter {
            it.title == "ওয়েলকাম বোনাস (Demo)" || it.subtitle == "শুরু করার জন্য ফ্রি ডেমো কয়েন"
        }

    override suspend fun deleteTransactionById(txId: Long) {
        txFlow.value = txFlow.value.filterNot { it.id == txId }
    }

    override suspend fun clampDeductPlayerBalance(playerId: Long, amount: Int) {
        playersFlow.value = playersFlow.value.map { p ->
            if (p.id == playerId) p.copy(balance = (p.balance - amount).coerceAtLeast(0)) else p
        }
    }

    override fun observePaymentRequestsForPlayer(playerId: Long): Flow<List<CoinPaymentRequestEntity>> =
        requestsFlow.map { list -> list.filter { it.playerId == playerId } }

    override fun observeAllPaymentRequests(): Flow<List<CoinPaymentRequestEntity>> = requestsFlow

    override suspend fun getPaymentRequestById(requestId: Long): CoinPaymentRequestEntity? =
        requestsFlow.value.firstOrNull { it.id == requestId }

    override suspend fun insertPaymentRequest(request: CoinPaymentRequestEntity): Long {
        val id = requestSeq++
        requestsFlow.value = listOf(request.copy(id = id)) + requestsFlow.value
        return id
    }

    override suspend fun updatePaymentRequestStatus(requestId: Long, status: String, adminNote: String) {
        requestsFlow.value = requestsFlow.value.map { req ->
            if (req.id == requestId) req.copy(status = status, adminNote = adminNote) else req
        }
    }

    override fun observeTicketsForPlayer(playerId: Long): Flow<List<SupportTicketEntity>> =
        ticketsFlow.map { list -> list.filter { it.playerId == playerId } }

    override fun observeAllTickets(): Flow<List<SupportTicketEntity>> = ticketsFlow

    override suspend fun insertTicket(ticket: SupportTicketEntity): Long {
        val id = ticketSeq++
        ticketsFlow.value = listOf(ticket.copy(id = id)) + ticketsFlow.value
        return id
    }

    override suspend fun replyToTicket(ticketId: Long, reply: String, status: String, updatedAt: Long) {
        ticketsFlow.value = ticketsFlow.value.map { t ->
            if (t.id == ticketId) t.copy(adminReply = reply, status = status, updatedAtMillis = updatedAt) else t
        }
    }
}

class ArenaRepositoryTest {

    @Test
    fun `player register login wrong password logout and admin login work`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        assertEquals(SessionRole.NONE, repo.session.first().role)

        assertEquals(
            AuthResult.Success,
            repo.registerPlayer("Sajib", "sajib01", "8899001122", "pass123")
        )
        val playerSession = repo.session.first()
        assertEquals(SessionRole.PLAYER, playerSession.role)
        assertEquals("Sajib", playerSession.activePlayer?.displayName)
        assertEquals(0, playerSession.activePlayer?.balance)

        // Duplicate account blocked
        assertEquals(
            AuthResult.AccountAlreadyExists,
            repo.registerPlayer("Sajib2", "sajib01", "8899001122", "pass123")
        )

        repo.logout()
        assertEquals(SessionRole.NONE, repo.session.first().role)

        // Wrong password rejected
        assertEquals(AuthResult.InvalidCredentials, repo.loginPlayer("sajib01", "wrong"))
        assertEquals(AuthResult.Success, repo.loginPlayer("sajib01", "pass123"))
        assertEquals(SessionRole.PLAYER, repo.session.first().role)

        // Admin login rejects wrong password and accepts Biswanath@123
        assertEquals(AuthResult.InvalidCredentials, repo.loginAdmin("wrongpass"))
        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        assertEquals(SessionRole.ADMIN, repo.session.first().role)
        assertNull(repo.session.first().activePlayer)

        repo.logout()
        assertEquals(SessionRole.NONE, repo.session.first().role)
    }

    @Test
    fun `join match deducts player fee and records registration per player`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginPlayer("player1", "demo123")

        val player = repo.session.first().activePlayer
        assertNotNull(player)
        val playerId = player!!.id
        assertEquals(0, player.balance)

        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        repo.addCoinsToPlayerAccount(playerId, 100, "Test match coins")
        assertEquals(AuthResult.Success, repo.loginPlayer("player1", "demo123"))
        assertEquals(100, repo.session.first().activePlayer!!.balance)

        val matches = repo.observeMatchesForPlayer(playerId).first()
        assertEquals(3, matches.size)

        val bermuda = matches.first { it.id == 1 }
        val result = repo.joinMatch(playerId, bermuda, "FF_PRO_99")
        assertEquals(JoinOutcome.SUCCESS, result)

        val updatedPlayer = repo.session.first().activePlayer!!
        assertEquals(80, updatedPlayer.balance)

        val updatedBermuda = repo.observeMatchesForPlayer(playerId).first().first { it.id == 1 }
        assertTrue(updatedBermuda.isJoined)
        assertEquals("FF_PRO_99", updatedBermuda.registeredUid)
        assertEquals(39, updatedBermuda.joinedSlots)

        val txs = repo.observeTransactionsForPlayer(playerId).first()
        assertEquals(TransactionType.ENTRY_FEE, txs.first().type)
        assertEquals(-20, txs.first().amount)

        val adminJoinedList = repo.allJoinedPlayers.first()
        assertEquals(1, adminJoinedList.size)
        assertEquals("Player_One", adminJoinedList.first().playerName)
        assertEquals("FF_PRO_99", adminJoinedList.first().gameId)
        assertEquals(bermuda.title, adminJoinedList.first().matchTitle)

        val adminPlayersList = repo.allPlayers.first()
        assertTrue(adminPlayersList.any { it.displayName == "Player_One" && it.ffUid == "2489104821" })
    }

    @Test
    fun `admin schedules tournament updates receive config adds coins and processes requests`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginPlayer("player1", "demo123")
        val demoPlayer = repo.session.first().activePlayer!!

        assertEquals(0, demoPlayer.balance)

        // Enforce minimum deposit (₹5) and minimum withdraw (₹50)
        assertEquals(
            DepositOutcome.BELOW_MINIMUM,
            repo.submitCoinDepositRequest(
                playerId = demoPlayer.id,
                playerName = demoPlayer.displayName,
                amount = 4,
                paymentMethod = "UPI",
                referenceId = "TXN001"
            )
        )
        assertEquals(
            DepositOutcome.SUCCESS,
            repo.submitCoinDepositRequest(
                playerId = demoPlayer.id,
                playerName = demoPlayer.displayName,
                amount = 250,
                paymentMethod = "bKash",
                referenceId = "TXN9988"
            )
        )
        assertEquals(
            WithdrawOutcome.BELOW_MINIMUM,
            repo.requestWithdraw(demoPlayer.id, demoPlayer.displayName, 49, "player@ybl")
        )
        assertEquals(
            WithdrawOutcome.INSUFFICIENT_BALANCE,
            repo.requestWithdraw(demoPlayer.id, demoPlayer.displayName, 500, "player@ybl")
        )

        // Switch to Admin
        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))

        // QR is enabled by default and can be updated
        assertTrue(repo.config.first().qrEnabled)
        repo.updateArenaConfig(
            ArenaConfig(
                receiveUpiId = "biswanath@upi",
                receiveMobileNumber = "01811-223344",
                receiveNote = "Send money and enter reference ID",
                qrEnabled = true,
                qrLabel = "Biswanath Pay",
                supportHelpline = "+880 1811-223344",
                supportEmail = "help@ffarena.demo",
                supportHours = "9:00 AM - 12:00 AM"
            )
        )
        assertEquals("biswanath@upi", repo.config.first().receiveUpiId)
        assertEquals("Biswanath Pay", repo.config.first().qrLabel)

        // Create and reschedule a tournament
        repo.createTournament(
            title = "Kalahari Evening Clash",
            mode = "SOLO",
            timeLabel = "Today 7:00 PM",
            entryFee = 25,
            prizePool = 700,
            perKill = 12,
            maxSlots = 40,
            roomId = "554433",
            roomPass = "KAL77",
            mapKey = "bermuda"
        )
        val created = repo.adminMatches.first().first { it.title == "Kalahari Evening Clash" }
        repo.updateTournamentScheduleAndInfo(
            match = created,
            newTitle = created.title,
            newTimeLabel = "Today 10:00 PM",
            newEntryFee = 30,
            newPrizePool = 800,
            newPerKill = 15,
            newMaxSlots = 48,
            newRoomId = "665544",
            newRoomPass = "NEWPASS"
        )
        assertEquals("Today 10:00 PM", repo.adminMatches.first().first { it.id == created.id }.timeLabel)

        // Direct admin coin add (+100) and approve deposit (+250) -> 350
        repo.addCoinsToPlayerAccount(demoPlayer.id, 100, "Bonus coins")

        val depositReq = repo.allPaymentRequests.first().first {
            it.requestType == PaymentRequestType.DEPOSIT
        }
        repo.processPaymentRequest(depositReq.id, approve = true, adminNote = "Verified")
        assertEquals(
            PaymentRequestStatus.APPROVED,
            repo.allPaymentRequests.first().first { it.id == depositReq.id }.status
        )

        // Login back as demo player and submit withdraw of ₹50 (350 -> 300)
        assertEquals(AuthResult.Success, repo.loginPlayer("player1", "demo123"))
        assertEquals(350, repo.session.first().activePlayer!!.balance)
        assertEquals(
            WithdrawOutcome.SUCCESS,
            repo.requestWithdraw(demoPlayer.id, demoPlayer.displayName, 50, "player@ybl")
        )
        assertEquals(300, repo.session.first().activePlayer!!.balance)

        // Switch back to Admin: verify player's withdraw UPI ID is visible and reject withdraw (refund +50)
        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        val withdrawReq = repo.allPaymentRequests.first().first {
            it.requestType == PaymentRequestType.WITHDRAW
        }
        assertEquals("player@ybl", withdrawReq.paymentAccount)
        repo.processPaymentRequest(withdrawReq.id, approve = false, adminNote = "Invalid UPI")
        assertEquals(
            PaymentRequestStatus.REJECTED,
            repo.allPaymentRequests.first().first { it.id == withdrawReq.id }.status
        )

        // Login back as demo player: 300 + 50 (refund) = 350
        assertEquals(AuthResult.Success, repo.loginPlayer("player1", "demo123"))
        assertEquals(350, repo.session.first().activePlayer!!.balance)
    }

    @Test
    fun `customer care ticket submission and admin reply work`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginPlayer("player1", "demo123")
        val demoPlayer = repo.session.first().activePlayer!!

        repo.submitSupportTicket(
            playerId = demoPlayer.id,
            playerName = demoPlayer.displayName,
            topic = "Payments & Coins",
            message = "Coins were not credited after payment."
        )

        val playerTickets = repo.observeTicketsForPlayer(demoPlayer.id).first()
        assertEquals(1, playerTickets.size)
        assertEquals(TicketStatus.OPEN, playerTickets.first().status)

        repo.loginAdmin("Biswanath@123")
        repo.replySupportTicket(
            ticketId = playerTickets.first().id,
            reply = "Your coins have been added to your account.",
            markResolved = true
        )

        val updatedTickets = repo.observeTicketsForPlayer(demoPlayer.id).first()
        assertEquals(TicketStatus.RESOLVED, updatedTickets.first().status)
        assertEquals("Your coins have been added to your account.", updatedTickets.first().adminReply)
    }

    @Test
    fun `minimum deposit 5 rupees succeeds and qr encoder builds valid finder patterns`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginPlayer("player1", "demo123")
        val demoPlayer = repo.session.first().activePlayer!!

        assertEquals(
            DepositOutcome.BELOW_MINIMUM,
            repo.submitCoinDepositRequest(demoPlayer.id, demoPlayer.displayName, 4, "UPI", "TXN004")
        )
        assertEquals(
            DepositOutcome.SUCCESS,
            repo.submitCoinDepositRequest(demoPlayer.id, demoPlayer.displayName, 5, "UPI", "TXN005")
        )
        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        val req = repo.allPaymentRequests.first().first { it.requestType == PaymentRequestType.DEPOSIT }
        repo.processPaymentRequest(req.id, approve = true, adminNote = "Verified ₹5")
        assertEquals(AuthResult.Success, repo.loginPlayer("player1", "demo123"))
        assertEquals(5, repo.session.first().activePlayer!!.balance)

        val qr = QrCodeEncoder.encode("upi://pay?pa=ffarena.pay@upi&pn=FF%20Arena&cu=INR")
        assertTrue(qr.size >= 29)
        // Top-left finder pattern center (3,3) is dark, ring (1,1) is light, border (0,0) is dark
        assertTrue(qr[0, 0])
        assertFalse(qr[1, 1])
        assertTrue(qr[3, 3])
        // Top-right & bottom-left finder centers are dark
        assertTrue(qr[3, qr.size - 4])
        assertTrue(qr[qr.size - 4, 3])
        // Mandatory dark module at (size - 8, 8)
        assertTrue(qr[qr.size - 8, 8])
    }

    @Test
    fun `welcome bonus is off for new accounts and legacy welcome bonuses are cleared`() = runBlocking {
        val dao = FakeArenaDao()
        val legacyPlayerId = dao.insertPlayer(
            PlayerAccountEntity(
                displayName = "LegacyPlayer",
                identifier = "legacy1",
                ffUid = "11223344",
                passwordSalt = "salt",
                passwordHash = "hash",
                balance = 100
            )
        )
        dao.insertTransaction(
            WalletTransactionEntity(
                playerId = legacyPlayerId,
                title = "ওয়েলকাম বোনাস (Demo)",
                subtitle = "শুরু করার জন্য ফ্রি ডেমো কয়েন",
                amount = 100,
                type = "DEPOSIT"
            )
        )

        val repo = ArenaRepository(dao)
        repo.ensureSeeded()

        val legacyPlayer = dao.getPlayerById(legacyPlayerId)!!
        assertEquals(0, legacyPlayer.balance)
        assertTrue(repo.observeTransactionsForPlayer(legacyPlayerId).first().isEmpty())

        assertEquals(AuthResult.Success, repo.registerPlayer("NewPlayer", "newplayer", "99887766", "pass123"))
        val newPlayer = repo.session.first().activePlayer!!
        assertEquals(0, newPlayer.balance)
        assertTrue(repo.observeTransactionsForPlayer(newPlayer.id).first().isEmpty())
    }

    @Test
    fun `tournament prize pool list is exposed to players and editable by admin`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        val initialMatches = repo.adminMatches.first()
        val bermuda = initialMatches.first { it.id == 1 }
        assertTrue(bermuda.prizePoolList.isNotEmpty())
        assertEquals("1st Place (Booyah)", bermuda.prizePoolList.first().rankLabel)

        repo.loginAdmin("Biswanath@123")
        repo.updateTournamentPrizePoolList(
            matchId = bermuda.id,
            newPrizePool = 1000,
            tiers = listOf(
                PrizePoolTier("1st Place (Booyah)", "500"),
                PrizePoolTier("2nd Place", "₹300"),
                PrizePoolTier("3rd Place", "₹200")
            )
        )

        repo.loginPlayer("player1", "demo123")
        val demoId = repo.session.first().activePlayer!!.id
        val updatedBermuda = repo.observeMatchesForPlayer(demoId).first().first { it.id == 1 }
        assertEquals(1000, updatedBermuda.prizePool)
        assertEquals(3, updatedBermuda.prizePoolList.size)
        assertEquals("₹500", updatedBermuda.prizePoolList[0].prizeText)
        assertEquals("2nd Place", updatedBermuda.prizePoolList[1].rankLabel)
        assertEquals("₹200", updatedBermuda.prizePoolList[2].prizeText)
    }

    @Test
    fun `admin searches player by ff id number and adds coins to player wallet`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        assertEquals(AuthResult.Success, repo.registerPlayer("RajuFF", "raju99", "7788990011", "pass123"))
        assertEquals(AuthResult.Success, repo.registerPlayer("OtherPlayer", "other1", "1122334455", "pass123"))

        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        val allPlayers = repo.allPlayers.first()

        val matchedByFfId = ArenaRepository.filterPlayersByFfIdOrName(allPlayers, "7788990011")
        assertEquals(1, matchedByFfId.size)
        val foundPlayer = matchedByFfId.first()
        assertEquals("RajuFF", foundPlayer.displayName)
        assertEquals(0, foundPlayer.balance)

        repo.addCoinsToPlayerAccount(foundPlayer.id, 150, "FF ID Direct Credit")

        val updatedPlayer = repo.allPlayers.first().first { it.id == foundPlayer.id }
        assertEquals(150, updatedPlayer.balance)
        val txs = repo.observeTransactionsForPlayer(foundPlayer.id).first()
        assertEquals(1, txs.size)
        assertEquals(150, txs.first().amount)
        assertEquals("FF ID Direct Credit", txs.first().subtitle)
    }

    @Test
    fun `tournament rules are shown to players and editable by admin`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        val initial = repo.adminMatches.first().first { it.id == 1 }
        assertTrue(initial.rules.isNotEmpty())

        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        repo.updateTournamentRules(
            matchId = initial.id,
            rules = listOf(
                "Only mobile players allowed; no PC emulators.",
                "Screen recording is mandatory for top-3 winners."
            )
        )

        assertEquals(AuthResult.Success, repo.loginPlayer("player1", "demo123"))
        val playerId = repo.session.first().activePlayer!!.id
        val updated = repo.observeMatchesForPlayer(playerId).first().first { it.id == 1 }
        assertEquals(2, updated.rules.size)
        assertEquals("Only mobile players allowed; no PC emulators.", updated.rules[0])
        assertEquals("Screen recording is mandatory for top-3 winners.", updated.rules[1])
    }

    @Test
    fun `old player refers new player on signup and both receive 5 coins with admin visibility`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        assertEquals(AuthResult.Success, repo.registerPlayer("OldPro", "oldpro1", "55001122", "pass123"))
        val oldPlayer = repo.session.first().activePlayer!!
        assertEquals(0, oldPlayer.balance)
        assertEquals("FFARENA-${oldPlayer.id}", oldPlayer.referralCode)
        repo.logout()

        // Invalid refer code rejected
        assertEquals(
            AuthResult.InvalidReferralCode,
            repo.registerPlayer("NewNoob", "newnoob1", "66001122", "pass123", referCode = "BADCODE")
        )

        // Valid refer code credits +5 to new player AND +5 to old player
        assertEquals(
            AuthResult.Success,
            repo.registerPlayer("Rekha", "rekha01", "77001122", "pass123", referCode = oldPlayer.referralCode)
        )
        val newPlayer = repo.session.first().activePlayer!!
        assertEquals(5, newPlayer.balance)
        assertEquals(oldPlayer.id, newPlayer.referredByPlayerId)
        assertEquals("OldPro", newPlayer.referredByName)
        assertEquals(oldPlayer.referralCode, newPlayer.referredByCode)
        assertEquals(5, newPlayer.referralBonusAmount)

        val updatedOldPlayer = repo.allPlayers.first().first { it.id == oldPlayer.id }
        assertEquals(5, updatedOldPlayer.balance)
        val oldReferred = repo.observeReferredPlayers(oldPlayer.id).first()
        assertEquals(1, oldReferred.size)
        assertEquals("Rekha", oldReferred.first().displayName)

        // Admin sees Rekha's refer joined status and OldPro's referral bonus
        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))
        val adminPlayers = repo.allPlayers.first()
        val rekhaInAdmin = adminPlayers.first { it.displayName == "Rekha" }
        assertEquals(oldPlayer.referralCode, rekhaInAdmin.referredByCode)
        assertEquals(5, rekhaInAdmin.referralBonusAmount)
    }

    @Test
    fun `logged in player can claim friend or FF ARENA refer code once and self referral is blocked`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        assertEquals(AuthResult.Success, repo.registerPlayer("Arjun", "arjun1", "10101010", "pass123"))
        val arjun = repo.session.first().activePlayer!!
        repo.logout()

        assertEquals(AuthResult.Success, repo.registerPlayer("Kiran", "kiran1", "20202020", "pass123"))
        val kiran = repo.session.first().activePlayer!!
        assertEquals(0, kiran.balance)

        // Self-referral blocked
        assertEquals(
            ReferralClaimOutcome.SELF_REFERRAL,
            repo.claimReferralCode(kiran.id, kiran.referralCode)
        )

        // Post-login claim with normalized friend code (lowercase / space) succeeds (+5 both)
        assertEquals(
            ReferralClaimOutcome.SUCCESS,
            repo.claimReferralCode(kiran.id, "ff arena ${arjun.id}")
        )
        val updatedKiran = repo.session.first().activePlayer!!
        assertEquals(5, updatedKiran.balance)
        assertEquals(arjun.referralCode, updatedKiran.referredByCode)
        assertEquals(5, repo.allPlayers.first().first { it.id == arjun.id }.balance)

        // Duplicate claim blocked
        assertEquals(
            ReferralClaimOutcome.ALREADY_CLAIMED,
            repo.claimReferralCode(kiran.id, "FF ARENA")
        )

        // New user claiming app promo code "FF ARENA" gets +5 coins
        repo.logout()
        assertEquals(AuthResult.Success, repo.registerPlayer("Vikram", "vikram1", "30303030", "pass123"))
        val vikram = repo.session.first().activePlayer!!
        assertEquals(ReferralClaimOutcome.SUCCESS, repo.claimReferralCode(vikram.id, "FF ARENA"))
        val updatedVikram = repo.session.first().activePlayer!!
        assertEquals(5, updatedVikram.balance)
        assertEquals("FF ARENA", updatedVikram.referredByCode)
    }

    @Test
    fun `admin can ban and unban player account and free fire id blocking login signup and match join`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        assertEquals(AuthResult.Success, repo.registerPlayer("CheaterX", "cheater1", "9900112233", "pass123"))
        val cheater = repo.session.first().activePlayer!!
        assertEquals(SessionRole.PLAYER, repo.session.first().role)

        // Admin bans CheaterX by player ID and FF UID -> logs out active session and records ban
        repo.banPlayerOrFfUid(
            playerId = cheater.id,
            ffUid = cheater.ffUid,
            playerName = cheater.displayName,
            reason = "Hacking / Mod Menu"
        )
        assertEquals(SessionRole.NONE, repo.session.first().role)

        val bannedAccount = repo.allPlayers.first().first { it.id == cheater.id }
        assertTrue(bannedAccount.isBanned)
        assertEquals("Hacking / Mod Menu", bannedAccount.banReason)
        assertTrue(repo.bannedFfUids.first().any { it.ffUid == "9900112233" })

        // Banned player login rejected
        assertEquals(
            AuthResult.AccountBanned("Hacking / Mod Menu"),
            repo.loginPlayer("cheater1", "pass123")
        )

        // New signup with banned FF UID rejected
        assertEquals(
            AuthResult.AccountBanned("Hacking / Mod Menu"),
            repo.registerPlayer("CheaterAlt", "cheater2", "9900112233", "pass123")
        )

        // Another player trying to join a match using a banned FF UID is rejected
        assertEquals(AuthResult.Success, repo.registerPlayer("CleanUser", "clean1", "4455667788", "pass123"))
        val clean = repo.session.first().activePlayer!!
        repo.addCoinsToPlayerAccount(clean.id, 100, "Test")
        val match = repo.observeMatchesForPlayer(clean.id).first().first { it.id == 1 }
        assertEquals(JoinOutcome.PLAYER_BANNED, repo.joinMatch(clean.id, match, "9900112233"))

        // Admin unbans CheaterX -> login works again
        repo.unbanPlayerOrFfUid(cheater.id, cheater.ffUid)
        assertFalse(repo.allPlayers.first().first { it.id == cheater.id }.isBanned)
        assertEquals(AuthResult.Success, repo.loginPlayer("cheater1", "pass123"))
        assertEquals(SessionRole.PLAYER, repo.session.first().role)
    }

    @Test
    fun `forgot password sends 4 digit otp verifies it and resets password for mobile login`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()

        assertEquals(
            AuthResult.Success,
            repo.registerPlayer(
                displayName = "RohanFF",
                identifier = "rohan_ff",
                ffUid = "3344556677",
                password = "oldpass",
                mobileNumber = "9876543210"
            )
        )
        val rohan = repo.session.first().activePlayer!!
        assertEquals("9876543210", rohan.mobileNumber)
        repo.logout()

        // Invalid or unknown mobile rejected
        assertEquals(OtpSendResult.InvalidMobile, repo.sendPasswordResetOtp("12345"))
        assertEquals(OtpSendResult.AccountNotFound, repo.sendPasswordResetOtp("9999988888"))

        // Valid registered mobile sends 4-digit OTP (also matches +91 formatted input)
        val now = 1_000_000L
        val sent = repo.sendPasswordResetOtp("+91 9876543210", nowMillis = now)
        assertTrue(sent is OtpSendResult.Sent)
        val otpSent = sent as OtpSendResult.Sent
        assertEquals(rohan.id, otpSent.playerId)
        assertEquals(4, otpSent.otpCode.length)
        assertTrue(otpSent.otpCode.all { it.isDigit() })
        assertEquals("******3210", otpSent.maskedMobile)

        // Wrong OTP rejected
        val wrongOtp = if (otpSent.otpCode == "0000") "9999" else "0000"
        assertEquals(
            OtpVerifyResult.InvalidOtp,
            repo.verifyPasswordResetOtp(rohan.id, wrongOtp, nowMillis = now + 10_000L)
        )

        // Expired OTP rejected
        assertEquals(
            OtpVerifyResult.ExpiredOtp,
            repo.verifyPasswordResetOtp(rohan.id, otpSent.otpCode, nowMillis = now + ArenaRepository.OTP_VALIDITY_MILLIS + 1L)
        )

        // Request fresh OTP, verify, and reset password
        val freshSent = repo.sendPasswordResetOtp("9876543210", nowMillis = now + 1_000L) as OtpSendResult.Sent
        assertEquals(
            OtpVerifyResult.Verified(rohan.id, "RohanFF"),
            repo.verifyPasswordResetOtp(rohan.id, freshSent.otpCode, nowMillis = now + 2_000L)
        )
        assertEquals(
            ResetPasswordOutcome.SUCCESS,
            repo.resetPasswordWithOtp(rohan.id, freshSent.otpCode, "newpass123", nowMillis = now + 3_000L)
        )

        // Old password fails, new password works via both username and mobile number
        assertEquals(AuthResult.InvalidCredentials, repo.loginPlayer("rohan_ff", "oldpass"))
        assertEquals(AuthResult.Success, repo.loginPlayer("9876543210", "newpass123"))
        repo.logout()
        assertEquals(AuthResult.Success, repo.loginPlayer("rohan_ff", "newpass123"))

        // Re-using same OTP fails
        assertEquals(
            ResetPasswordOutcome.INVALID_OTP,
            repo.resetPasswordWithOtp(rohan.id, freshSent.otpCode, "anotherpass", nowMillis = now + 4_000L)
        )

        // Banned player blocked from forgot password OTP
        repo.banPlayerOrFfUid(rohan.id, rohan.ffUid, rohan.displayName, "Cheating")
        val bannedOtpResult = repo.sendPasswordResetOtp("9876543210")
        assertTrue(bannedOtpResult is OtpSendResult.AccountBanned)
    }
}
