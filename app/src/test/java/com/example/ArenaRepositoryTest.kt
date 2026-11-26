package com.example

import com.example.data.local.ArenaConfigEntity
import com.example.data.local.ArenaDao
import com.example.data.local.CoinPaymentRequestEntity
import com.example.data.local.DepositOutcome
import com.example.data.local.JoinOutcome
import com.example.data.local.MatchRegistrationEntity
import com.example.data.local.PlayerAccountEntity
import com.example.data.local.SessionStateEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.local.TournamentMatchEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.local.WithdrawOutcome
import com.example.data.qr.QrCodeEncoder
import com.example.data.repository.ArenaConfig
import com.example.data.repository.ArenaRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.PaymentRequestStatus
import com.example.data.repository.PaymentRequestType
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

    override suspend fun deleteMatchById(matchId: Int) {
        matchesFlow.value = matchesFlow.value.filterNot { it.id == matchId }
    }

    override suspend fun deleteRegistrationsForMatch(matchId: Int) {
        registrationsFlow.value = registrationsFlow.value.filterNot { it.matchId == matchId }
    }

    override fun observeRegistrationsForPlayer(playerId: Long): Flow<List<MatchRegistrationEntity>> =
        registrationsFlow.map { list -> list.filter { it.playerId == playerId } }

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
        assertEquals(100, playerSession.activePlayer?.balance)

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
        repo.loginDemoPlayer()

        val player = repo.session.first().activePlayer
        assertNotNull(player)
        val playerId = player!!.id
        assertEquals(100, player.balance)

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
    }

    @Test
    fun `admin schedules tournament updates receive config adds coins and processes requests`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginDemoPlayer()
        val demoPlayer = repo.session.first().activePlayer!!

        // Enforce minimum deposit (₹5) and minimum withdraw (₹50)
        assertEquals(
            DepositOutcome.BELOW_MINIMUM,
            repo.depositDemoCoins(demoPlayer.id, 4)
        )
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
        assertEquals(
            WithdrawOutcome.SUCCESS,
            repo.requestWithdraw(demoPlayer.id, demoPlayer.displayName, 50, "player@ybl")
        )
        assertEquals(50, repo.session.first().activePlayer!!.balance)

        // Switch to Admin
        assertEquals(AuthResult.Success, repo.loginAdmin("Biswanath@123"))

        // QR is enabled by default and can be updated
        assertTrue(repo.config.first().qrEnabled)
        repo.updateArenaConfig(
            ArenaConfig(
                receiveUpiId = "biswanath@upi",
                receiveMobileNumber = "01811-223344",
                receiveNote = "সেন্ড মানি করে রেফারেন্স দিন",
                qrEnabled = true,
                qrLabel = "Biswanath Pay",
                supportHelpline = "+880 1811-223344",
                supportEmail = "help@ffarena.demo",
                supportHours = "সকাল ৯টা - রাত ১২টা"
            )
        )
        assertEquals("biswanath@upi", repo.config.first().receiveUpiId)
        assertEquals("Biswanath Pay", repo.config.first().qrLabel)

        // Create and reschedule a tournament
        repo.createTournament(
            title = "Kalahari Evening Clash",
            mode = "SOLO",
            timeLabel = "আজ সন্ধ্যা ৭:০০ টা",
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
            newTimeLabel = "আজ রাত ১০:০০ টা",
            newEntryFee = 30,
            newPrizePool = 800,
            newPerKill = 15,
            newMaxSlots = 48,
            newRoomId = "665544",
            newRoomPass = "NEWPASS"
        )
        assertEquals("আজ রাত ১০:০০ টা", repo.adminMatches.first().first { it.id == created.id }.timeLabel)

        // Direct admin coin add
        repo.addCoinsToPlayerAccount(demoPlayer.id, 100, "বোনাস কয়েন")

        // Verify player's withdraw UPI ID is visible in Admin payment requests
        val requests = repo.allPaymentRequests.first()
        val depositReq = requests.first { it.requestType == PaymentRequestType.DEPOSIT }
        val withdrawReq = requests.first { it.requestType == PaymentRequestType.WITHDRAW }
        assertEquals("player@ybl", withdrawReq.paymentAccount)

        // Approve deposit (+250) and reject withdraw (refund +50)
        repo.processPaymentRequest(depositReq.id, approve = true, adminNote = "Verified")
        repo.processPaymentRequest(withdrawReq.id, approve = false, adminNote = "Invalid UPI")

        val refreshedRequests = repo.allPaymentRequests.first()
        assertEquals(PaymentRequestStatus.APPROVED, refreshedRequests.first { it.id == depositReq.id }.status)
        assertEquals(PaymentRequestStatus.REJECTED, refreshedRequests.first { it.id == withdrawReq.id }.status)

        // Login back as demo player: 50 + 100 (admin add) + 250 (approved deposit) + 50 (refund) = 450
        repo.loginDemoPlayer()
        assertEquals(450, repo.session.first().activePlayer!!.balance)
    }

    @Test
    fun `customer care ticket submission and admin reply work`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginDemoPlayer()
        val demoPlayer = repo.session.first().activePlayer!!

        repo.submitSupportTicket(
            playerId = demoPlayer.id,
            playerName = demoPlayer.displayName,
            topic = "পেমেন্ট / কয়েন সমস্যা",
            message = "বিকাশ পেমেন্ট করার পর কয়েন যোগ হয়নি।"
        )

        val playerTickets = repo.observeTicketsForPlayer(demoPlayer.id).first()
        assertEquals(1, playerTickets.size)
        assertEquals(TicketStatus.OPEN, playerTickets.first().status)

        repo.loginAdmin("Biswanath@123")
        repo.replySupportTicket(
            ticketId = playerTickets.first().id,
            reply = "আপনার কয়েন যোগ করে দেওয়া হয়েছে।",
            markResolved = true
        )

        val updatedTickets = repo.observeTicketsForPlayer(demoPlayer.id).first()
        assertEquals(TicketStatus.RESOLVED, updatedTickets.first().status)
        assertEquals("আপনার কয়েন যোগ করে দেওয়া হয়েছে।", updatedTickets.first().adminReply)
    }

    @Test
    fun `minimum deposit 5 rupees succeeds and qr encoder builds valid finder patterns`() = runBlocking {
        val repo = ArenaRepository(FakeArenaDao())
        repo.ensureSeeded()
        repo.loginDemoPlayer()
        val demoPlayer = repo.session.first().activePlayer!!

        assertEquals(DepositOutcome.SUCCESS, repo.depositDemoCoins(demoPlayer.id, 5))
        assertEquals(105, repo.session.first().activePlayer!!.balance)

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
}
