package com.example.data

import com.example.data.local.AppThemeMode
import com.example.data.local.BestScoreEntity
import com.example.data.local.MissedFactEntity
import com.example.data.local.MotivationCounters
import com.example.data.local.MultiplierDao
import com.example.data.local.SessionRecordEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TableStatEntity
import com.example.data.local.UserSettings
import com.example.domain.BadgeInfo
import com.example.domain.LevelInfo
import com.example.domain.MathEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ProgressSummary(
    val totalQuestions: Int = 0,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val overallAccuracyPercent: Int = 0,
    val tableStats: List<TableStatEntity> = emptyList(),
    val masteredTables: List<TableStatEntity> = emptyList(),
    val tablesToReview: List<TableStatEntity> = emptyList(),
    val missedFacts: List<MissedFactEntity> = emptyList(),
    val bestScores: List<BestScoreEntity> = emptyList(),
    val recentSessions: List<SessionRecordEntity> = emptyList(),
    val totalPoints: Int = 0,
    val totalStars: Int = 0,
    val bestStreak: Int = 0,
    val visualLessonsExplored: Int = 0,
    val level: LevelInfo = MathEngine.calculateLevel(0),
    val badges: List<BadgeInfo> = emptyList()
)

class ProgressRepository(
    private val dao: MultiplierDao,
    private val settingsStore: SettingsDataStore
) {
    private val writeMutex = Mutex()

    val settingsFlow: Flow<UserSettings> = settingsStore.settingsFlow

    val progressSummaryFlow: Flow<ProgressSummary> = combine(
        dao.observeTableStats(),
        combine(dao.observeRecentSessions(), dao.observeHasPerfectQuiz()) { sessions, hasPerfect ->
            sessions to hasPerfect
        },
        dao.observeBestScores(),
        dao.observeMissedFacts(),
        settingsStore.motivationFlow
    ) { stats, (sessions, hasPerfectQuiz), bestScores, missedFacts, counters ->
        buildSummary(stats, sessions, hasPerfectQuiz, bestScores, missedFacts, counters)
    }

    private fun buildSummary(
        stats: List<TableStatEntity>,
        sessions: List<SessionRecordEntity>,
        hasPerfectQuiz: Boolean,
        bestScores: List<BestScoreEntity>,
        missedFacts: List<MissedFactEntity>,
        counters: MotivationCounters
    ): ProgressSummary {
        val totalQuestions = stats.sumOf { it.totalAttempts }
        val totalCorrect = stats.sumOf { it.correctAnswers }
        val totalWrong = stats.sumOf { it.wrongAnswers }
        val accuracy = MathEngine.calculateAccuracyPercent(totalCorrect, totalQuestions)

        val mastered = stats
            .filter { it.totalAttempts >= 5 && it.accuracyPercent >= 85 }
            .sortedBy { it.tableNumber }

        val toReview = stats
            .filter { it.totalAttempts >= 2 && it.accuracyPercent < 75 }
            .sortedBy { it.accuracyPercent }

        val activeMissedFacts = missedFacts
            .filter { it.priorityWeight > 0 }
            .sortedWith(compareByDescending<MissedFactEntity> { it.priorityWeight }.thenByDescending { it.lastMissedAt })

        val bestChallenge = bestScores.filter { it.categoryKey.startsWith("challenge_") }.maxOfOrNull { it.bestScore } ?: 0

        val badges = listOf(
            // Requested core progression badges
            BadgeInfo(
                id = "debutant",
                title = "Débutant",
                description = "Réussir tes 5 premières multiplications",
                unlocked = totalCorrect >= 5,
                progressLabel = "${totalCorrect.coerceAtMost(5)}/5"
            ),
            BadgeInfo(
                id = "apprenti",
                title = "Apprenti",
                description = "Réussir 25 calculs ou maîtriser 2 tables",
                unlocked = totalCorrect >= 25 || mastered.size >= 2,
                progressLabel = "${totalCorrect.coerceAtMost(25)}/25"
            ),
            BadgeInfo(
                id = "champion_tables",
                title = "Champion des tables",
                description = "Maîtriser 5 tables ou réussir 100 calculs",
                unlocked = mastered.size >= 5 || totalCorrect >= 100,
                progressLabel = "${mastered.size.coerceAtMost(5)}/5 tables"
            ),
            BadgeInfo(
                id = "maitre_multiplication",
                title = "Maître de la multiplication",
                description = "Maîtriser 10 tables ou réussir 250 calculs",
                unlocked = mastered.size >= 10 || totalCorrect >= 250,
                progressLabel = "${mastered.size.coerceAtMost(10)}/10 tables"
            ),
            // Bonus milestone badges
            BadgeInfo(
                id = "sharp_mind",
                title = "Sans Faute",
                description = "Obtenir 100 % dans un quiz",
                unlocked = hasPerfectQuiz,
                progressLabel = if (hasPerfectQuiz) "Débloqué" else "0/1"
            ),
            BadgeInfo(
                id = "streak_master",
                title = "Série Éclair",
                description = "Enchaîner 10 bonnes réponses",
                unlocked = counters.bestStreak >= 10,
                progressLabel = "${counters.bestStreak.coerceAtMost(10)}/10"
            ),
            BadgeInfo(
                id = "speed_champion",
                title = "Chrono Turbo",
                description = "Réussir 15 réponses en mode Défi",
                unlocked = bestChallenge >= 15,
                progressLabel = "${bestChallenge.coerceAtMost(15)}/15"
            ),
            BadgeInfo(
                id = "visual_explorer",
                title = "Explorateur Visuel",
                description = "Explorer 5 animations visuelles",
                unlocked = counters.visualLessonsExplored >= 5,
                progressLabel = "${counters.visualLessonsExplored.coerceAtMost(5)}/5"
            )
        )

        return ProgressSummary(
            totalQuestions = totalQuestions,
            totalCorrect = totalCorrect,
            totalWrong = totalWrong,
            overallAccuracyPercent = accuracy,
            tableStats = stats,
            masteredTables = mastered,
            tablesToReview = toReview,
            missedFacts = activeMissedFacts,
            bestScores = bestScores,
            recentSessions = sessions,
            totalPoints = counters.totalPoints,
            totalStars = counters.totalStars,
            bestStreak = counters.bestStreak,
            visualLessonsExplored = counters.visualLessonsExplored,
            level = MathEngine.calculateLevel(counters.totalPoints),
            badges = badges
        )
    }

    suspend fun recordSingleAnswer(
        factorA: Int,
        factorB: Int,
        isCorrect: Boolean,
        currentStreak: Int
    ) = writeMutex.withLock {
        val safeTable = (if (factorA in 0..20) factorA else factorB).coerceIn(0, 20)
        val existing = dao.getTableStat(safeTable)
        val updated = if (existing == null) {
            TableStatEntity(
                tableNumber = safeTable,
                totalAttempts = 1,
                correctAnswers = if (isCorrect) 1 else 0,
                wrongAnswers = if (isCorrect) 0 else 1,
                lastPracticedAt = System.currentTimeMillis()
            )
        } else {
            existing.copy(
                totalAttempts = existing.totalAttempts + 1,
                correctAnswers = existing.correctAnswers + if (isCorrect) 1 else 0,
                wrongAnswers = existing.wrongAnswers + if (isCorrect) 0 else 1,
                lastPracticedAt = System.currentTimeMillis()
            )
        }
        dao.upsertTableStat(updated)

        // Track missed facts for Smart Review (Révision intelligente)
        val key = "${factorA}x${factorB}"
        val existingMissed = dao.getMissedFact(key)
        if (!isCorrect) {
            val nextMissed = if (existingMissed == null) {
                MissedFactEntity(
                    factKey = key,
                    factorA = factorA,
                    factorB = factorB,
                    missCount = 1,
                    reviewSuccessCount = 0,
                    lastMissedAt = System.currentTimeMillis()
                )
            } else {
                existingMissed.copy(
                    missCount = existingMissed.missCount + 1,
                    lastMissedAt = System.currentTimeMillis()
                )
            }
            dao.upsertMissedFact(nextMissed)
        } else if (existingMissed != null) {
            val updatedReview = existingMissed.copy(
                reviewSuccessCount = existingMissed.reviewSuccessCount + 1
            )
            if (updatedReview.priorityWeight <= 0) {
                dao.deleteMissedFact(key)
            } else {
                dao.upsertMissedFact(updatedReview)
            }
        }

        if (isCorrect) {
            val points = 10 + (currentStreak.coerceAtMost(5) * 2)
            settingsStore.addRewards(pointsDelta = points, starsDelta = 0, streak = currentStreak)
        }
    }

    suspend fun recordSessionCompletion(
        mode: String,
        score: Int,
        totalQuestions: Int,
        correctCount: Int,
        wrongCount: Int,
        durationSeconds: Int,
        tablesLabel: String,
        categoryKey: String?,
        categoryLabel: String?,
        bonusPoints: Int,
        starsEarned: Int,
        bestStreak: Int
    ): Boolean = writeMutex.withLock {
        val accuracy = MathEngine.calculateAccuracyPercent(correctCount, totalQuestions)
        dao.insertSession(
            SessionRecordEntity(
                mode = mode,
                score = score,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                wrongCount = wrongCount,
                durationSeconds = durationSeconds,
                tablesLabel = tablesLabel,
                pointsEarned = bonusPoints,
                starsEarned = starsEarned,
                timestamp = System.currentTimeMillis()
            )
        )
        settingsStore.addRewards(pointsDelta = bonusPoints, starsDelta = starsEarned, streak = bestStreak)

        var isNewRecord = false
        if (categoryKey != null && categoryLabel != null && score > 0) {
            val prev = dao.getBestScore(categoryKey)
            if (prev == null || score > prev.bestScore || (score == prev.bestScore && accuracy > prev.bestAccuracy)) {
                isNewRecord = true
                dao.upsertBestScore(
                    BestScoreEntity(
                        categoryKey = categoryKey,
                        label = categoryLabel,
                        bestScore = score,
                        bestAccuracy = accuracy,
                        achievedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        return isNewRecord
    }

    suspend fun recordVisualExploration() {
        settingsStore.incrementVisualLessons()
    }

    suspend fun setSoundEnabled(enabled: Boolean) = settingsStore.setSoundEnabled(enabled)
    suspend fun setTimerEnabled(enabled: Boolean) = settingsStore.setTimerEnabled(enabled)
    suspend fun setDefaultQuestionCount(count: Int) = settingsStore.setDefaultQuestionCount(count)
    suspend fun setThemeMode(mode: AppThemeMode) = settingsStore.setThemeMode(mode)

    suspend fun resetAllProgress() = writeMutex.withLock {
        dao.clearTableStats()
        dao.clearSessions()
        dao.clearBestScores()
        dao.clearMissedFacts()
        settingsStore.resetProgressCounters()
    }
}
