package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundFeedbackManager
import com.example.data.ProgressRepository
import com.example.data.ProgressSummary
import com.example.data.local.AppDatabase
import com.example.data.local.AppThemeMode
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserSettings
import com.example.domain.MathEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PracticeLaunchRequest(
    val id: Int,
    val tables: Set<Int>? = null,
    val startSmartReview: Boolean = false
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val repository = ProgressRepository(database.multiplierDao(), settingsStore)
    private val soundManager = SoundFeedbackManager(application)

    val settings: StateFlow<UserSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val progressSummary: StateFlow<ProgressSummary> = repository.progressSummaryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressSummary()
    )

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    private val _visualPair = MutableStateFlow(3 to 4)
    val visualPair: StateFlow<Pair<Int, Int>> = _visualPair.asStateFlow()

    private var nextLaunchRequestId = 1
    private val _practiceLaunchRequest = MutableStateFlow<PracticeLaunchRequest?>(null)
    val practiceLaunchRequest: StateFlow<PracticeLaunchRequest?> = _practiceLaunchRequest.asStateFlow()

    fun setVisualPair(a: Int, b: Int) {
        _visualPair.value = a.coerceIn(0, 12) to b.coerceIn(0, 12)
    }

    fun requestPracticeForTables(tables: Set<Int>) {
        if (tables.isNotEmpty()) {
            _practiceLaunchRequest.value = PracticeLaunchRequest(
                id = nextLaunchRequestId++,
                tables = tables,
                startSmartReview = false
            )
        }
    }

    fun requestSmartReviewLaunch() {
        _practiceLaunchRequest.value = PracticeLaunchRequest(
            id = nextLaunchRequestId++,
            tables = null,
            startSmartReview = true
        )
    }

    fun consumePracticeLaunchRequest(requestId: Int) {
        if (_practiceLaunchRequest.value?.id == requestId) {
            _practiceLaunchRequest.value = null
        }
    }

    fun triggerCelebration() {
        _confettiTrigger.value += 1
        soundManager.playCelebration(settings.value.soundEnabled, viewModelScope)
    }

    fun playCorrectSound() {
        soundManager.playCorrect(settings.value.soundEnabled, viewModelScope)
    }

    fun playWrongSound() {
        soundManager.playWrong(settings.value.soundEnabled, viewModelScope)
    }

    fun playTapSound() {
        soundManager.playTap(settings.value.soundEnabled, viewModelScope)
    }

    fun speakQuestion(a: Int, b: Int) {
        val prompt = MathEngine.spokenQuestionPrompt(a, b)
        soundManager.speakQuestion(prompt, settings.value.soundEnabled)
    }

    fun recordAnswer(factorA: Int, factorB: Int, isCorrect: Boolean, currentStreak: Int) {
        if (isCorrect) {
            playCorrectSound()
        } else {
            playWrongSound()
        }
        viewModelScope.launch {
            repository.recordSingleAnswer(
                factorA = factorA,
                factorB = factorB,
                isCorrect = isCorrect,
                currentStreak = currentStreak
            )
        }
    }

    fun recordSession(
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
        bestStreak: Int,
        onResult: (isNewRecord: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val isNewRecord = repository.recordSessionCompletion(
                mode = mode,
                score = score,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                wrongCount = wrongCount,
                durationSeconds = durationSeconds,
                tablesLabel = tablesLabel,
                categoryKey = categoryKey,
                categoryLabel = categoryLabel,
                bonusPoints = bonusPoints,
                starsEarned = starsEarned,
                bestStreak = bestStreak
            )
            val accuracy = MathEngine.calculateAccuracyPercent(correctCount, totalQuestions)
            if (isNewRecord || accuracy >= 75 || (mode == "DEFI" && score >= 10)) {
                triggerCelebration()
            }
            onResult(isNewRecord)
        }
    }

    fun recordVisualLessonExplored() {
        viewModelScope.launch {
            repository.recordVisualExploration()
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setTimerEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setTimerEnabled(enabled) }
    }

    fun setDefaultQuestionCount(count: Int) {
        viewModelScope.launch { repository.setDefaultQuestionCount(count) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun resetAllProgress() {
        viewModelScope.launch { repository.resetAllProgress() }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
