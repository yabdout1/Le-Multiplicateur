package com.example.ai

import android.util.Log
import com.example.data.ProgressSummary
import com.example.domain.MathEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiCoachService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedWordProblem(
    val title: String,
    val story: String,
    val factorA: Int,
    val factorB: Int,
    val options: List<Int>,
    val hint: String,
    val explanation: String
) {
    val answer: Int get() = factorA * factorB
}

class GeminiCoachService {

    private val coachSystemInstruction: Content by lazy {
        content {
            text(
                """
                Tu es le « Coach IA » de l'application pédagogique française « Le Multiplicateur ».
                Tu aides les élèves et étudiants à comprendre et mémoriser les tables de multiplication (de 0 à 20),
                ainsi que les règles clés (commutativité, multiplication par 0 et 1, associativité, distributivité, ×10/×100/×1 000).
                Réponds toujours en français clair, bienveillant, concis et adapté aux jeunes apprenants.
                Vérifie rigoureusement chaque calcul mathématique avant de répondre.
                Utilise directement le symbole × pour la multiplication, + pour l'addition et = pour l'égalité.
                N'utilise jamais de syntaxe LaTeX (aucun $, aucun \times, aucun \cdot, aucun \( \)).
                Pour les listes à puces, utilise le caractère • plutôt que *.
                Tu peux utiliser le gras Markdown uniquement avec modération pour les mots-clés.
                Propose des astuces visuelles ou mnémotechniques simples.
                """.trimIndent()
            )
        }
    }

    private val wordProblemSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Titre court et amusant du problème en français"),
                "story" to Schema.string(
                    description = "Énoncé clair en français d'un problème concret de la vie quotidienne qui se résout uniquement par factorA × factorB. N'indique jamais la réponse finale dans l'énoncé."
                ),
                "factorA" to Schema.integer(description = "Premier facteur entier de la multiplication"),
                "factorB" to Schema.integer(description = "Second facteur entier de la multiplication"),
                "hint" to Schema.string(description = "Indice court pour guider l'élève sans donner directement la réponse"),
                "explanation" to Schema.string(description = "Explication étape par étape exacte du calcul factorA × factorB. Utilise directement ×, + et = sans LaTeX ni astérisques (*).")
            )
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createProblemModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = wordProblemSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val primaryProblemModel by lazy {
        createProblemModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackProblemModel by lazy {
        createProblemModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendChatMessageStream(
        history: List<Content>,
        userMessage: String,
        progressContext: String,
        onPartialText: (String) -> Unit
    ): String {
        val contextualPrompt = if (history.isEmpty() && progressContext.isNotBlank()) {
            "Contexte élève (ne répète pas tout, sers-t'en pour personnaliser) : $progressContext\n\nQuestion : $userMessage"
        } else {
            userMessage
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generateWordProblem(
        theme: String,
        maxFactor: Int,
        progress: ProgressSummary
    ): GeneratedWordProblem {
        val safeMax = maxFactor.coerceIn(5, 20)
        val priorityHints = progress.missedFacts
            .take(5)
            .joinToString(", ") { "${it.factorA} × ${it.factorB}" }
        val targetHint = if (priorityHints.isNotBlank()) {
            "Si possible, inspire-toi de l'une de ces multiplications à réviser : $priorityHints (en restant entre 2 et $safeMax)."
        } else {
            "Choisis deux facteurs entiers factorA et factorB compris entre 2 et $safeMax."
        }

        val prompt = """
            Crée un problème concret et amusant en français sur le thème « $theme ».
            $targetHint
            Vérifie que l'énoncé décrit exactement factorA groupes de factorB objets (ou une surface rectangulaire factorA sur factorB).
            N'écris jamais le produit final dans le champ story.
        """.trimIndent()

        val rawJson = runWithFallback(primaryProblemModel, fallbackProblemModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Le modèle a renvoyé une réponse JSON vide.")
        }

        val json = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            throw IllegalStateException("La réponse du Coach IA était incomplète. Réessaie.", e)
        }

        val title = json.optString("title").trim()
        val story = json.optString("story").trim()
        val rawA = json.optInt("factorA", -1)
        val rawB = json.optInt("factorB", -1)
        val hint = json.optString("hint").trim()
        val explanation = json.optString("explanation").trim()

        if (title.isBlank() || story.isBlank() || rawA <= 0 || rawB <= 0) {
            throw IllegalStateException("Le problème généré est incomplet. Essaie d'en générer un nouveau.")
        }

        val factorA = rawA.coerceIn(1, 20)
        val factorB = rawB.coerceIn(1, 20)
        val safeHint = hint.ifBlank { "Essaie de multiplier $factorA par $factorB." }
        val safeExplanation = explanation.ifBlank { MathEngine.buildErrorExplanation(factorA, factorB).repeatedAddition }

        // Generate answer choices deterministically so options and exact answer are guaranteed accurate
        val options = MathEngine.generateOptions(factorA, factorB)

        return GeneratedWordProblem(
            title = title,
            story = story,
            factorA = factorA,
            factorB = factorB,
            options = options,
            hint = safeHint,
            explanation = safeExplanation
        )
    }

    companion object {
        fun buildProgressSummaryContext(progress: ProgressSummary): String {
            if (progress.totalQuestions == 0) {
                return "L'élève débute tout juste et n'a pas encore répondu à des questions."
            }
            val mastered = progress.masteredTables.joinToString(", ") { "Table de ${it.tableNumber}" }.ifEmpty { "aucune" }
            val toReview = progress.tablesToReview.joinToString(", ") { "Table de ${it.tableNumber} (${it.accuracyPercent}%)" }.ifEmpty { "aucune" }
            val missed = progress.missedFacts.take(5).joinToString(", ") { "${it.factorA}×${it.factorB}" }.ifEmpty { "aucune" }
            return "Questions traitées: ${progress.totalQuestions}, réussite globale: ${progress.overallAccuracyPercent}%, " +
                "tables maîtrisées: $mastered, tables à revoir: $toReview, opérations ratées récentes: $missed."
        }
    }
}
