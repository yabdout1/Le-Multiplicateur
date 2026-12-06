package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.MathEngine

@Entity(tableName = "table_stats")
data class TableStatEntity(
    @PrimaryKey val tableNumber: Int,
    val totalAttempts: Int = 0,
    val correctAnswers: Int = 0,
    val wrongAnswers: Int = 0,
    val lastPracticedAt: Long = System.currentTimeMillis()
) {
    val accuracyPercent: Int
        get() = MathEngine.calculateAccuracyPercent(correctAnswers, totalAttempts)
}

@Entity(tableName = "session_records")
data class SessionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val score: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val durationSeconds: Int,
    val tablesLabel: String,
    val pointsEarned: Int,
    val starsEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    val accuracyPercent: Int
        get() = MathEngine.calculateAccuracyPercent(correctCount, totalQuestions)
}

@Entity(tableName = "best_scores")
data class BestScoreEntity(
    @PrimaryKey val categoryKey: String,
    val label: String,
    val bestScore: Int,
    val bestAccuracy: Int,
    val achievedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "missed_facts")
data class MissedFactEntity(
    @PrimaryKey val factKey: String, // e.g. "7x8"
    val factorA: Int,
    val factorB: Int,
    val missCount: Int = 1,
    val reviewSuccessCount: Int = 0,
    val lastMissedAt: Long = System.currentTimeMillis()
) {
    val priorityWeight: Int
        get() = (missCount * 2 - reviewSuccessCount).coerceAtLeast(0)
}

