package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 3,
    exportSchema = false
)
abstract class ArenaDatabase : RoomDatabase() {
    abstract fun arenaDao(): ArenaDao

    companion object {
        @Volatile
        private var instance: ArenaDatabase? = null

        fun getInstance(context: Context): ArenaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArenaDatabase::class.java,
                    "ff_arena.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
