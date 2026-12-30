package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MultiplierDao {

    @Query("SELECT * FROM table_stats ORDER BY tableNumber ASC")
    fun observeTableStats(): Flow<List<TableStatEntity>>

    @Query("SELECT * FROM table_stats WHERE tableNumber = :tableNumber LIMIT 1")
    suspend fun getTableStat(tableNumber: Int): TableStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTableStat(stat: TableStatEntity)

    @Query("SELECT * FROM session_records ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentSessions(): Flow<List<SessionRecordEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM session_records WHERE mode = 'QUIZ' AND totalQuestions >= 10 AND wrongCount = 0)")
    fun observeHasPerfectQuiz(): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionRecordEntity)

    @Query("SELECT * FROM best_scores ORDER BY categoryKey ASC")
    fun observeBestScores(): Flow<List<BestScoreEntity>>

    @Query("SELECT * FROM best_scores WHERE categoryKey = :categoryKey LIMIT 1")
    suspend fun getBestScore(categoryKey: String): BestScoreEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBestScore(bestScore: BestScoreEntity)

    @Query("SELECT * FROM missed_facts ORDER BY (missCount * 2 - reviewSuccessCount) DESC, lastMissedAt DESC")
    fun observeMissedFacts(): Flow<List<MissedFactEntity>>

    @Query("SELECT * FROM missed_facts WHERE factKey = :factKey LIMIT 1")
    suspend fun getMissedFact(factKey: String): MissedFactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissedFact(fact: MissedFactEntity)

    @Query("DELETE FROM missed_facts WHERE factKey = :factKey")
    suspend fun deleteMissedFact(factKey: String)

    @Query("DELETE FROM table_stats")
    suspend fun clearTableStats()

    @Query("DELETE FROM session_records")
    suspend fun clearSessions()

    @Query("DELETE FROM best_scores")
    suspend fun clearBestScores()

    @Query("DELETE FROM missed_facts")
    suspend fun clearMissedFacts()
}
