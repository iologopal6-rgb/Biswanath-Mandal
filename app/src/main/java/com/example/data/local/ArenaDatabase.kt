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
        SupportTicketEntity::class
    ],
    version = 4,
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

        @Volatile
        private var instance: ArenaDatabase? = null

        fun getInstance(context: Context): ArenaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArenaDatabase::class.java,
                    "ff_arena.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
