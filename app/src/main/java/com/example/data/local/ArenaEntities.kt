package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "player_accounts",
    indices = [Index(value = ["identifier"], unique = true)]
)
data class PlayerAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val identifier: String,
    val mobileNumber: String = "",
    val ffUid: String,
    val passwordSalt: String,
    val passwordHash: String,
    val balance: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val referredByPlayerId: Long? = null,
    val referredByName: String = "",
    val referredByCode: String = "",
    val referralBonusAmount: Int = 0,
    val isBanned: Boolean = false,
    val banReason: String = "",
    val bannedAtMillis: Long? = null
)

@Entity(tableName = "password_reset_otps")
data class PasswordResetOtpEntity(
    @PrimaryKey val playerId: Long,
    val mobileNumber: String,
    val otpCode: String,
    val expiresAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "banned_ff_uids")
data class BannedFfUidEntity(
    @PrimaryKey val ffUid: String,
    val playerName: String = "",
    val reason: String = "",
    val bannedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_state")
data class SessionStateEntity(
    @PrimaryKey val id: Int = 1,
    val role: String,
    val activePlayerId: Long? = null
)

@Entity(tableName = "arena_config")
data class ArenaConfigEntity(
    @PrimaryKey val id: Int = 1,
    val receiveUpiId: String,
    val receiveMobileNumber: String,
    val receiveNote: String,
    val qrEnabled: Boolean = true,
    val qrLabel: String = "FF Arena Official Pay",
    val customQrImagePath: String = "",
    val supportHelpline: String,
    val supportEmail: String,
    val supportHours: String
)

@Entity(tableName = "tournament_matches")
data class TournamentMatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val mode: String,
    val timeLabel: String,
    val entryFee: Int,
    val prizePool: Int,
    val perKill: Int,
    val joinedSlots: Int,
    val maxSlots: Int,
    val roomId: String,
    val roomPass: String,
    val mapKey: String,
    val prizeBreakdown: String = "",
    val rulesText: String = ""
)

@Entity(
    tableName = "match_registrations",
    indices = [Index(value = ["playerId", "matchId"], unique = true)]
)
data class MatchRegistrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val matchId: Int,
    val registeredUid: String,
    val joinedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val title: String,
    val subtitle: String,
    val amount: Int,
    val type: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "coin_payment_requests")
data class CoinPaymentRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val playerName: String,
    val requestType: String,
    val amount: Int,
    val paymentAccount: String,
    val paymentMethod: String,
    val status: String,
    val adminNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerId: Long,
    val playerName: String,
    val topic: String,
    val message: String,
    val status: String,
    val adminReply: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
