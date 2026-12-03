package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "le_multiplicateur_prefs"
)

enum class AppThemeMode(val label: String) {
    LIGHT("Clair"),
    DARK("Sombre"),
    SYSTEM("Système")
}

data class UserSettings(
    val soundEnabled: Boolean = true,
    val timerEnabled: Boolean = true,
    val defaultQuestionCount: Int = 10,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT
)

data class MotivationCounters(
    val totalPoints: Int = 0,
    val totalStars: Int = 0,
    val visualLessonsExplored: Int = 0,
    val bestStreak: Int = 0
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val TIMER_ENABLED = booleanPreferencesKey("timer_enabled")
        val DEFAULT_QUESTION_COUNT = intPreferencesKey("default_question_count")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TOTAL_POINTS = intPreferencesKey("total_points")
        val TOTAL_STARS = intPreferencesKey("total_stars")
        val VISUAL_LESSONS = intPreferencesKey("visual_lessons")
        val BEST_STREAK = intPreferencesKey("best_streak")
    }

    val settingsFlow: Flow<UserSettings> = context.appDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name
        val themeMode = runCatching { AppThemeMode.valueOf(rawTheme) }.getOrDefault(AppThemeMode.LIGHT)
        UserSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            timerEnabled = prefs[Keys.TIMER_ENABLED] ?: true,
            defaultQuestionCount = (prefs[Keys.DEFAULT_QUESTION_COUNT] ?: 10).let {
                if (it in setOf(10, 15, 20)) it else 10
            },
            themeMode = themeMode
        )
    }

    val motivationFlow: Flow<MotivationCounters> = context.appDataStore.data.map { prefs ->
        MotivationCounters(
            totalPoints = prefs[Keys.TOTAL_POINTS] ?: 0,
            totalStars = prefs[Keys.TOTAL_STARS] ?: 0,
            visualLessonsExplored = prefs[Keys.VISUAL_LESSONS] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setTimerEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.TIMER_ENABLED] = enabled }
    }

    suspend fun setDefaultQuestionCount(count: Int) {
        context.appDataStore.edit { it[Keys.DEFAULT_QUESTION_COUNT] = count }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.appDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun addRewards(pointsDelta: Int, starsDelta: Int, streak: Int = 0) {
        context.appDataStore.edit { prefs ->
            val currentPoints = prefs[Keys.TOTAL_POINTS] ?: 0
            val currentStars = prefs[Keys.TOTAL_STARS] ?: 0
            val currentBestStreak = prefs[Keys.BEST_STREAK] ?: 0
            prefs[Keys.TOTAL_POINTS] = (currentPoints + pointsDelta).coerceAtLeast(0)
            prefs[Keys.TOTAL_STARS] = (currentStars + starsDelta).coerceAtLeast(0)
            if (streak > currentBestStreak) {
                prefs[Keys.BEST_STREAK] = streak
            }
        }
    }

    suspend fun incrementVisualLessons() {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.VISUAL_LESSONS] ?: 0
            prefs[Keys.VISUAL_LESSONS] = current + 1
            val currentPoints = prefs[Keys.TOTAL_POINTS] ?: 0
            prefs[Keys.TOTAL_POINTS] = currentPoints + 5
        }
    }

    suspend fun resetProgressCounters() {
        context.appDataStore.edit { prefs ->
            prefs[Keys.TOTAL_POINTS] = 0
            prefs[Keys.TOTAL_STARS] = 0
            prefs[Keys.VISUAL_LESSONS] = 0
            prefs[Keys.BEST_STREAK] = 0
        }
    }
}
