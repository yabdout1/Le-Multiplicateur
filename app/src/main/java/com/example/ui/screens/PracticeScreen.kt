package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MissedFactEntity
import com.example.domain.MathEngine
import com.example.domain.MultiplicationExplanation
import com.example.domain.MultiplicationQuestion
import com.example.ui.components.AutoAnimatedErrorAddition
import com.example.ui.components.NumericKeypad
import com.example.ui.components.RepeatQuestionBar
import com.example.ui.components.SectionBannerTitle
import com.example.ui.components.TableNumberGridSelector
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import kotlinx.coroutines.delay

private data class PracticeFeedback(
    val isCorrect: Boolean,
    val chosenAnswer: Int,
    val message: String,
    val explanation: MultiplicationExplanation?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeScreen(
    presetTables: Set<Int>,
    missedFacts: List<MissedFactEntity>,
    smartReviewLaunchCounter: Int,
    timerEnabled: Boolean,
    onRepeatQuestion: (Int, Int) -> Unit,
    onAnswerRecorded: (factorA: Int, factorB: Int, isCorrect: Boolean, streak: Int) -> Unit,
    onStreakMilestone: () -> Unit,
    onSaveSession: (score: Int, total: Int, correct: Int, wrong: Int, durationSec: Int, tablesLabel: String, bestStreak: Int) -> Unit,
    onVisualizePair: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTables by remember(presetTables) { mutableStateOf(presetTables) }
    var smartReviewMode by remember { mutableStateOf(false) }
    var extendTo20 by remember { mutableStateOf(presetTables.any { it > 12 }) }
    var includeSpecialRules by remember { mutableStateOf(false) }
    var manualInputMode by remember { mutableStateOf(false) }
    var isStarted by remember { mutableStateOf(false) }

    var currentQuestion by remember { mutableStateOf<MultiplicationQuestion?>(null) }
    var typedInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<PracticeFeedback?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    val maxTable = if (extendTo20) 20 else 12
    val prioritizedPairs = remember(missedFacts) {
        missedFacts.map { it.factorA to it.factorB }
    }

    fun nextQuestion(forceSmartReview: Boolean = smartReviewMode) {
        val prev = currentQuestion?.let { it.a to it.b }
        currentQuestion = if (forceSmartReview) {
            MathEngine.generateSmartReviewQuestion(
                prioritizedPairs = prioritizedPairs,
                fallbackTables = selectedTables.ifEmpty { (2..12).toSet() },
                previousPair = prev
            )
        } else {
            MathEngine.generateQuestion(
                selectedTables = selectedTables,
                maxMultiplier = maxTable,
                includeSpecialRules = includeSpecialRules,
                previousPair = prev
            )
        }
        typedInput = ""
        feedback = null
    }

    // Automatically activate Smart Review when launched from Home or Progress shortcut
    LaunchedEffect(smartReviewLaunchCounter) {
        if (smartReviewLaunchCounter > 0) {
            smartReviewMode = true
            correctCount = 0
            wrongCount = 0
            streak = 0
            bestStreak = 0
            elapsedSeconds = 0
            isStarted = true
            nextQuestion(forceSmartReview = true)
        }
    }

    LaunchedEffect(isStarted, timerEnabled) {
        if (isStarted && timerEnabled) {
            while (isStarted) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    fun evaluate(answerValue: Int) {
        val q = currentQuestion ?: return
        if (feedback != null) return
        val isCorrect = answerValue == q.answer
        if (isCorrect) {
            correctCount += 1
            streak += 1
            if (streak > bestStreak) bestStreak = streak
            if (streak % 10 == 0) onStreakMilestone()
            feedback = PracticeFeedback(
                isCorrect = true,
                chosenAnswer = answerValue,
                message = MathEngine.instantCorrectPraise(streak),
                explanation = null
            )
        } else {
            wrongCount += 1
            streak = 0
            feedback = PracticeFeedback(
                isCorrect = false,
                chosenAnswer = answerValue,
                message = "Ce n'est pas $answerValue. Regarde comment trouver la bonne réponse :",
                explanation = MathEngine.buildErrorExplanation(q.a, q.b)
            )
        }
        onAnswerRecorded(q.a, q.b, isCorrect, streak)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionBannerTitle(
                    title = if (smartReviewMode) "Révision intelligente" else "Mode Entraînement",
                    subtitle = if (smartReviewMode) {
                        "Révise en priorité les multiplications que tu as ratées."
                    } else {
                        "Choisis tes tables ou passe en révision intelligente avec correction animée."
                    },
                    icon = if (smartReviewMode) Icons.Filled.Psychology else Icons.Filled.FitnessCenter,
                    accentColor = if (smartReviewMode) BrandBlue else BrandOrange
                )
            }

            if (!isStarted) {
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !smartReviewMode,
                            onClick = { smartReviewMode = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("practice_tab_free")
                        ) {
                            Text("Libre")
                        }
                        SegmentedButton(
                            selected = smartReviewMode,
                            onClick = { smartReviewMode = true },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("practice_tab_smart_review")
                        ) {
                            val badge = if (missedFacts.isNotEmpty()) " (${missedFacts.size})" else ""
                            Text("Révision intelligente$badge", maxLines = 1)
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (smartReviewMode) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Ciblage automatique de tes erreurs",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (missedFacts.isEmpty()) {
                                                "Aucune erreur en attente ! Nous te proposerons des multiplications variées."
                                            } else {
                                                "${missedFacts.size} multiplication(s) à consolider en priorité."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (missedFacts.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        missedFacts.take(10).forEach { fact ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.errorContainer
                                            ) {
                                                Text(
                                                    text = "${fact.factorA} × ${fact.factorB}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "1. Choisis les tables à travailler",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedTables == (1..5).toSet(),
                                        onClick = { selectedTables = (1..5).toSet() },
                                        label = { Text("1 à 5") }
                                    )
                                    FilterChip(
                                        selected = selectedTables == (1..10).toSet(),
                                        onClick = { selectedTables = (1..10).toSet() },
                                        label = { Text("1 à 10") }
                                    )
                                    FilterChip(
                                        selected = selectedTables == (1..12).toSet(),
                                        onClick = { selectedTables = (1..12).toSet() },
                                        label = { Text("1 à 12") }
                                    )
                                }

                                TableNumberGridSelector(
                                    maxTable = maxTable,
                                    selectedTables = selectedTables,
                                    includeZero = true,
                                    onToggleTable = { num ->
                                        selectedTables = if (num in selectedTables && selectedTables.size > 1) {
                                            selectedTables - num
                                        } else {
                                            selectedTables + num
                                        }
                                    }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Étendre jusqu'à 20",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Switch(
                                        checked = extendTo20,
                                        onCheckedChange = { checked ->
                                            extendTo20 = checked
                                            if (!checked) {
                                                selectedTables = selectedTables.filter { it <= 12 }.toSet().ifEmpty { setOf(2, 3, 4) }
                                            }
                                        },
                                        modifier = Modifier.testTag("practice_switch_20")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Inclure ×0, ×1, ×10, ×100, ×1 000",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "Ajoute des questions sur les règles clés",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = includeSpecialRules,
                                        onCheckedChange = { includeSpecialRules = it },
                                        modifier = Modifier.testTag("practice_switch_rules")
                                    )
                                }
                            }

                            Text(
                                text = "Mode de réponse",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = !manualInputMode,
                                    onClick = { manualInputMode = false },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("practice_mode_qcm")
                                ) {
                                    Text("4 choix (QCM)")
                                }
                                SegmentedButton(
                                    selected = manualInputMode,
                                    onClick = { manualInputMode = true },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("practice_mode_manual")
                                ) {
                                    Text("Saisie manuelle")
                                }
                            }

                            Button(
                                onClick = {
                                    correctCount = 0
                                    wrongCount = 0
                                    streak = 0
                                    bestStreak = 0
                                    elapsedSeconds = 0
                                    isStarted = true
                                    nextQuestion(forceSmartReview = smartReviewMode)
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (smartReviewMode) BrandBlue else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("btn_start_practice")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (smartReviewMode) "Lancer la révision intelligente" else "Démarrer l'entraînement",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Bonnes réponses", tint = BrandGreen, modifier = Modifier.size(18.dp))
                                Text("$correctCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Filled.Cancel, contentDescription = "Erreurs", tint = BrandSoftRed, modifier = Modifier.size(18.dp))
                                Text("$wrongCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Série", tint = BrandOrange, modifier = Modifier.size(18.dp))
                                Text("$streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (timerEnabled) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = "Temps", tint = BrandBlue, modifier = Modifier.size(18.dp))
                                    Text(formatDurationMMSS(elapsedSeconds), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }

                currentQuestion?.let { question ->
                    item {
                        AnimatedContent(
                            targetState = question,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "practice_question_transition"
                        ) { q ->
                            Card(
                                shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (smartReviewMode) BrandOrange.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = q.ruleLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (smartReviewMode) BrandOrange else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }

                                    Text(
                                        text = "${MathEngine.formatFrenchNumber(q.a)} × ${MathEngine.formatFrenchNumber(q.b)} = ?",
                                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )

                                    RepeatQuestionBar(
                                        factorA = q.a,
                                        factorB = q.b,
                                        onRepeatClick = { onRepeatQuestion(q.a, q.b) }
                                    )

                                    if (manualInputMode) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = typedInput.ifEmpty { "Tape ta réponse..." },
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = if (typedInput.isEmpty()) {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        if (!manualInputMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                question.options.chunked(2).forEach { rowOptions ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowOptions.forEach { option ->
                                            val fb = feedback
                                            val bgColor = when {
                                                fb == null -> MaterialTheme.colorScheme.surface
                                                option == question.answer -> BrandGreen
                                                option == fb.chosenAnswer && !fb.isCorrect -> BrandSoftRed
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                            val fgColor = when {
                                                fb == null -> MaterialTheme.colorScheme.onSurface
                                                option == question.answer || (option == fb.chosenAnswer && !fb.isCorrect) -> Color.White
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            Button(
                                                onClick = { evaluate(option) },
                                                enabled = fb == null,
                                                shape = RoundedCornerShape(18.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = bgColor,
                                                    contentColor = fgColor,
                                                    disabledContainerColor = bgColor,
                                                    disabledContentColor = fgColor
                                                ),
                                                border = if (fb == null) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(62.dp)
                                                    .testTag("practice_option_$option")
                                            ) {
                                                Text(
                                                    text = MathEngine.formatFrenchNumber(option),
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            NumericKeypad(
                                onDigit = { d ->
                                    if (typedInput.length < 6) typedInput += d
                                },
                                onBackspace = {
                                    if (typedInput.isNotEmpty()) typedInput = typedInput.dropLast(1)
                                },
                                onSubmit = {
                                    typedInput.toIntOrNull()?.let { evaluate(it) }
                                },
                                submitEnabled = typedInput.isNotEmpty(),
                                enabled = feedback == null
                            )
                        }
                    }

                    item {
                        AnimatedVisibility(visible = feedback != null) {
                            feedback?.let { fb ->
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (fb.isCorrect) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (fb.isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                                contentDescription = null,
                                                tint = if (fb.isCorrect) BrandGreen else BrandSoftRed,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                text = fb.message,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (fb.isCorrect) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onErrorContainer
                                                }
                                            )
                                        }

                                        fb.explanation?.let { exp ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surface
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = exp.repeatedAddition,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${exp.ruleTitle} : ${exp.ruleDetail}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            AutoAnimatedErrorAddition(
                                                factorA = question.a,
                                                factorB = question.b
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (!fb.isCorrect && question.a <= 12 && question.b <= 12) {
                                                OutlinedButton(
                                                    onClick = { onVisualizePair(question.a, question.b) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                ) {
                                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Visualiser")
                                                }
                                            }

                                            Button(
                                                onClick = { nextQuestion() },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("btn_practice_next")
                                            ) {
                                                Text("Question suivante")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { manualInputMode = !manualInputMode; typedInput = "" },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(if (manualInputMode) "Passer en QCM" else "Passer au clavier")
                            }

                            FilledTonalButton(
                                onClick = {
                                    val total = correctCount + wrongCount
                                    if (total > 0) {
                                        val label = if (smartReviewMode) {
                                            "Révision intelligente"
                                        } else if (selectedTables.size <= 4) {
                                            "Tables ${selectedTables.sorted().joinToString(", ")}"
                                        } else {
                                            "${selectedTables.size} tables"
                                        }
                                        onSaveSession(correctCount, total, correctCount, wrongCount, elapsedSeconds, label, bestStreak)
                                    }
                                    isStarted = false
                                    feedback = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_practice_finish")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Changer / Terminer")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

fun formatDurationMMSS(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val min = safe / 60
    val sec = safe % 60
    return "%02d:%02d".format(min, sec)
}
