package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

class SoundFeedbackManager(context: Context) {

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    @Volatile
    private var activeSoundJob: Job? = null

    init {
        runCatching {
            lateinit var instance: TextToSpeech
            instance = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: instance
                    var result = engine.setLanguage(Locale.FRANCE)
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        result = engine.setLanguage(Locale.FRENCH)
                    }
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    engine.setSpeechRate(0.95f)
                }
            }
            tts = instance
        }
    }

    fun playCorrect(enabled: Boolean, scope: CoroutineScope) {
        if (!enabled) return
        // Crisp short ascending 2-note chime (D5 -> A5)
        playNotesAsync(scope, listOf(587.33 to 75, 880.0 to 120), volume = 0.28)
    }

    fun playWrong(enabled: Boolean, scope: CoroutineScope) {
        if (!enabled) return
        // Soft, non-harsh descending 2-note tone (F4 -> C4)
        playNotesAsync(scope, listOf(349.23 to 95, 261.63 to 150), volume = 0.24)
    }

    fun playTap(enabled: Boolean, scope: CoroutineScope) {
        if (!enabled) return
        playNotesAsync(scope, listOf(660.0 to 35), volume = 0.16)
    }

    fun playCelebration(enabled: Boolean, scope: CoroutineScope) {
        if (!enabled) return
        // Joyful ascending arpeggio (C5 -> E5 -> G5 -> C6)
        playNotesAsync(
            scope,
            listOf(523.25 to 80, 659.25 to 80, 783.99 to 90, 1046.5 to 190),
            volume = 0.30
        )
    }

    fun speakQuestion(text: String, soundEnabled: Boolean) {
        if (!soundEnabled || !ttsReady) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "question_prompt")
        }
    }

    private fun playNotesAsync(
        scope: CoroutineScope,
        notes: List<Pair<Double, Int>>,
        volume: Double
    ) {
        activeSoundJob?.cancel()
        activeSoundJob = scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (_, ms) -> (sampleRate * ms) / 1000 }
                if (totalSamples <= 0) return@launch
                val buffer = ShortArray(totalSamples)
                var cursor = 0

                notes.forEach { (freqHz, durationMs) ->
                    val count = (sampleRate * durationMs) / 1000
                    val fadeSamples = (count * 0.18).toInt().coerceAtLeast(1)
                    for (i in 0 until count) {
                        val env = when {
                            i < fadeSamples -> i.toDouble() / fadeSamples
                            i > count - fadeSamples -> (count - i).toDouble() / fadeSamples
                            else -> 1.0
                        }
                        val t = i.toDouble() / sampleRate
                        // Soft sine + subtle harmonic for warm bell-like educational sound
                        val wave = 0.82 * sin(2.0 * PI * freqHz * t) +
                            0.18 * sin(2.0 * PI * freqHz * 2.0 * t)
                        val sample = (wave * env * volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        if (cursor < buffer.size) {
                            buffer[cursor++] = sample.toShort()
                        }
                    }
                }

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    return@launch
                }
                track.write(buffer, 0, buffer.size)
                track.play()
                val totalMs = notes.sumOf { it.second }.toLong()
                delay(totalMs + 60L)
            } catch (_: Throwable) {
                // Ignore audio hardware failures or cancellation
            } finally {
                runCatching {
                    if (track?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track?.release()
                }
            }
        }
    }

    fun release() {
        activeSoundJob?.cancel()
        activeSoundJob = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }
}
