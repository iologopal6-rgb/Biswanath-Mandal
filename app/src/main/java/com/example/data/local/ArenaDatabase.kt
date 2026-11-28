package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerAccountEntity::class,
        SessionStateEntity::class,
        ArenaConfigEntity::class,
        TournamentMatchEntity::class,
        MatchRegistrationEntity::class,
        WalletTransactionEntity::class,
        CoinPaymentRequestEntity::class,
        SupportTicketEntity::class,
        BannedFfUidEntity::class,
        PasswordResetOtpEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class ArenaDatabase : RoomDatabase() {
    abstract fun arenaDao(): ArenaDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tournament_matches ADD COLUMN prizeBreakdown TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tournament_matches ADD COLUMN rulesText TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN referredByPlayerId INTEGER")
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN referredByName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN referredByCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN referralBonusAmount INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN isBanned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN banReason TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN bannedAtMillis INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `banned_ff_uids` (" +
                        "`ffUid` TEXT NOT NULL, " +
                        "`playerName` TEXT NOT NULL, " +
                        "`reason` TEXT NOT NULL, " +
                        "`bannedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`ffUid`)" +
                    ")"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_accounts ADD COLUMN mobileNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `password_reset_otps` (" +
                        "`playerId` INTEGER NOT NULL, " +
                        "`mobileNumber` TEXT NOT NULL, " +
                        "`otpCode` TEXT NOT NULL, " +
                        "`expiresAtMillis` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`playerId`)" +
                    ")"
                )
            }
        }

        @Volatile
        private var instance: ArenaDatabase? = null

        fun getInstance(context: Context): ArenaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArenaDatabase::class.java,
                    "ff_arena.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
