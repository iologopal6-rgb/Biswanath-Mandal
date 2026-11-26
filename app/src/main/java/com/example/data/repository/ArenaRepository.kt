package com.example.data.repository

import com.example.data.local.ArenaConfigEntity
import com.example.data.local.ArenaDao
import com.example.data.local.CoinPaymentRequestEntity
import com.example.data.local.DepositOutcome
import com.example.data.local.JoinOutcome
import com.example.data.local.PlayerAccountEntity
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
    val ffUid: String,
    val balance: Int,
    val createdAtMillis: Long
)

data class ArenaConfig(
    val receiveUpiId: String = "ffarena.pay@upi",
    val receiveMobileNumber: String = "01700-000000 (bKash/Nagad)",
    val receiveNote: String = "QR কোড স্ক্যান করে বা UPI তে টাকা পাঠিয়ে Transaction ID দিয়ে রিকোয়েস্ট পাঠান (সর্বনিম্ন ₹৫)।",
    val qrEnabled: Boolean = true,
    val qrLabel: String = "FF Arena Official Pay",
    val customQrImagePath: String = "",
    val supportHelpline: String = "+880 1700-112233 (WhatsApp)",
    val supportEmail: String = "support@ffarena.demo",
    val supportHours: String = "সকাল ১০:০০ - রাত ১১:০০"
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
    val mapKey: String
) {
    val remainingSlots: Int get() = (maxSlots - joinedSlots).coerceAtLeast(0)
    val fillFraction: Float
        get() = if (maxSlots > 0) (joinedSlots.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f) else 0f
}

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
                        if (entity != null) {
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

    val adminMatches: Flow<List<TournamentMatch>> = dao.observeMatches().map { list ->
        list.map { it.toDomain(isJoined = false, registeredUid = null) }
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
                            receiveNote = "QR কোড স্ক্যান করে বা UPI তে টাকা পাঠিয়ে Transaction ID দিয়ে রিকোয়েস্ট পাঠান (সর্বনিম্ন ₹৫)।",
                            qrEnabled = true,
                            qrLabel = "FF Arena Official Pay",
                            customQrImagePath = "",
                            supportHelpline = "+880 1700-112233 (WhatsApp)",
                            supportEmail = "support@ffarena.demo",
                            supportHours = "সকাল ১০:০০ - রাত ১১:০০"
                        )
                    )
                }
                if (dao.getPlayerCount() == 0) {
                    val salt = AuthSecurity.generateSaltHex()
                    val hash = AuthSecurity.hashPassword(salt, "demo123")
                    val demoPlayerId = dao.insertPlayer(
                        PlayerAccountEntity(
                            displayName = "Player_One",
                            identifier = "player1",
                            ffUid = "2489104821",
                            passwordSalt = salt,
                            passwordHash = hash,
                            balance = 100
                        )
                    )
                    dao.insertTransaction(
                        WalletTransactionEntity(
                            playerId = demoPlayerId,
                            title = "ওয়েলকাম বোনাস (Demo)",
                            subtitle = "শুরু করার জন্য ফ্রি ডেমো কয়েন",
                            amount = 100,
                            type = "DEPOSIT"
                        )
                    )
                }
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
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleanId = identifier.trim()
        if (dao.getPlayerByIdentifier(cleanId) != null) {
            return@withContext AuthResult.AccountAlreadyExists
        }
        val salt = AuthSecurity.generateSaltHex()
        val hash = AuthSecurity.hashPassword(salt, password)
        val playerId = dao.insertPlayer(
            PlayerAccountEntity(
                displayName = displayName.trim(),
                identifier = cleanId,
                ffUid = ffUid.trim(),
                passwordSalt = salt,
                passwordHash = hash,
                balance = 100
            )
        )
        dao.insertTransaction(
            WalletTransactionEntity(
                playerId = playerId,
                title = "ওয়েলকাম বোনাস (Demo)",
                subtitle = "নতুন অ্যাকাউন্ট জয়েন বোনাস",
                amount = 100,
                type = "DEPOSIT"
            )
        )
        dao.upsertSession(SessionStateEntity(id = 1, role = "PLAYER", activePlayerId = playerId))
        AuthResult.Success
    }

    suspend fun loginPlayer(identifier: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            val player = dao.getPlayerByIdentifier(identifier.trim())
                ?: return@withContext AuthResult.InvalidCredentials
            if (!AuthSecurity.verifyPassword(player.passwordSalt, password, player.passwordHash)) {
                return@withContext AuthResult.InvalidCredentials
            }
            dao.upsertSession(SessionStateEntity(id = 1, role = "PLAYER", activePlayerId = player.id))
            AuthResult.Success
        }

    suspend fun loginDemoPlayer(): AuthResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val demoPlayer = dao.getPlayerByIdentifier("player1")
            ?: dao.getPlayerById(1L)
            ?: return@withContext AuthResult.InvalidCredentials
        dao.upsertSession(SessionStateEntity(id = 1, role = "PLAYER", activePlayerId = demoPlayer.id))
        AuthResult.Success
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
                txSubtitle = "UID: ${uid.trim()} • ${match.mode} এন্ট্রি ফি"
            )
        }

    suspend fun depositDemoCoins(playerId: Long, amount: Int): DepositOutcome =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            if (amount < MIN_DEPOSIT_RUPEES) return@withContext DepositOutcome.BELOW_MINIMUM
            dao.depositCoinsAtomic(
                playerId = playerId,
                amount = amount,
                txTitle = "ডেমো কয়েন যোগ",
                txSubtitle = "তাৎক্ষণিক ওয়ালেট রিচার্জ (Demo)"
            )
            DepositOutcome.SUCCESS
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
            txTitle = "উইথড্র রিকোয়েস্ট",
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
        mapKey: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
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
                mapKey = mapKey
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
        newRoomPass: String
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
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
                mapKey = match.mapKey
            )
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
            txTitle = "অ্যাডমিন কয়েন অ্যাড",
            txSubtitle = note.ifBlank { "অ্যাডমিন প্যানেল থেকে কয়েন যোগ করা হয়েছে" }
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

    private fun PlayerAccountEntity.toDomain() = PlayerAccount(
        id = id,
        displayName = displayName,
        identifier = identifier,
        ffUid = ffUid,
        balance = balance,
        createdAtMillis = createdAtMillis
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
        mapKey = mapKey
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

        fun defaultMatches(): List<TournamentMatchEntity> = listOf(
            TournamentMatchEntity(
                id = 1,
                title = "Bermuda Full Map (Solo)",
                mode = "SOLO",
                timeLabel = "আজ রাত ৮:০০ টা",
                entryFee = 20,
                prizePool = 500,
                perKill = 10,
                joinedSlots = 38,
                maxSlots = 48,
                roomId = "8492014",
                roomPass = "FF2026",
                mapKey = "bermuda"
            ),
            TournamentMatchEntity(
                id = 2,
                title = "Clash Squad 4v4 Battle",
                mode = "SQUAD",
                timeLabel = "আজ রাত ৯:৩০ টা",
                entryFee = 50,
                prizePool = 350,
                perKill = 0,
                joinedSlots = 1,
                maxSlots = 2,
                roomId = "9921045",
                roomPass = "CSWIN",
                mapKey = "clash_squad"
            ),
            TournamentMatchEntity(
                id = 3,
                title = "Purgatory Duo Survival",
                mode = "DUO",
                timeLabel = "আগামীকাল বিকাল ৫:০০ টা",
                entryFee = 30,
                prizePool = 600,
                perKill = 15,
                joinedSlots = 12,
                maxSlots = 24,
                roomId = "7741209",
                roomPass = "DUO99",
                mapKey = "purgatory"
            )
        )
    }
}
