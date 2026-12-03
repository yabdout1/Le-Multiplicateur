package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TableStatEntity::class,
        SessionRecordEntity::class,
        BestScoreEntity::class,
        MissedFactEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun multiplierDao(): MultiplierDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `missed_facts` (
                        `factKey` TEXT NOT NULL,
                        `factorA` INTEGER NOT NULL,
                        `factorB` INTEGER NOT NULL,
                        `missCount` INTEGER NOT NULL,
                        `reviewSuccessCount` INTEGER NOT NULL,
                        `lastMissedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`factKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "le_multiplicateur.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
