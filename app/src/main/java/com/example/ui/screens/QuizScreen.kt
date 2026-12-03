package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MathEngine
import com.example.domain.MultiplicationQuestion
import com.example.ui.components.AutoAnimatedErrorAddition
import com.example.ui.components.RepeatQuestionBar
import com.example.ui.components.SectionBannerTitle
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandSoftRed
import kotlinx.coroutines.delay

private enum class QuizPhase { SETUP, PLAYING, SUMMARY }

private data class QuizMistake(
    val question: MultiplicationQuestion,
    val chosenAnswer: Int
)

@Composable
fun QuizScreen(
    defaultQuestionCount: Int,
    timerEnabled: Boolean,
    onRepeatQuestion: (Int, Int) -> Unit,
    onAnswerRecorded: (factorA: Int, factorB: Int, isCorrect: Boolean, streak: Int) -> Unit,
    onQuizCompleted: (
        questionCount: Int,
        correctCount: Int,
        wrongCount: Int,
        durationSeconds: Int,
        tablesLabel: String,
        bestStreak: Int,
        onNewRecord: (Boolean) -> Unit
    ) -> Unit,
    onVisualizePair: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(QuizPhase.SETUP) }
    var selectedCount by remember(defaultQuestionCount) { mutableIntStateOf(defaultQuestionCount) }
    var rangeIndex by remember { mutableIntStateOf(1) }
    var includeSpecialRules by remember { mutableStateOf(true) }

    var questions by remember { mutableStateOf<List<MultiplicationQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableStateOf<List<QuizMistake>>(emptyList()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isNewRecord by remember { mutableStateOf(false) }

    val rangeLabels = listOf("Tables 1 à 10", "Tables 1 à 12", "Tables 1 à 20")
    val rangeMax = when (rangeIndex) {
        0 -> 10
        1 -> 12
        else -> 20
    }

    LaunchedEffect(phase, timerEnabled) {
        if (phase == QuizPhase.PLAYING && timerEnabled) {
            while (phase == QuizPhase.PLAYING) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    fun finishQuiz() {
        phase = QuizPhase.SUMMARY
        val total = questions.size
        val wrong = total - correctCount
        onQuizCompleted(
            total,
            correctCount,
            wrong,
            elapsedSeconds,
            rangeLabels[rangeIndex],
            bestStreak
        ) { record -> isNewRecord = record }
    }

    fun advanceOrFinish() {
        if (currentIndex + 1 < questions.size) {
            currentIndex += 1
            selectedOption = null
        } else {
            finishQuiz()
        }
    }

    LaunchedEffect(selectedOption, currentIndex) {
        val chosen = selectedOption ?: return@LaunchedEffect
        val q = questions.getOrNull(currentIndex) ?: return@LaunchedEffect
        if (chosen == q.answer) {
            delay(650L)
            advanceOrFinish()
        }
    }

    fun startQuiz() {
        questions = MathEngine.generateQuizQuestions(
            count = selectedCount,
            selectedTables = (1..rangeMax).toSet(),
            maxMultiplier = rangeMax,
            includeSpecialRules = includeSpecialRules
        )
        currentIndex = 0
        selectedOption = null
        correctCount = 0
        streak = 0
        bestStreak = 0
        mistakes = emptyList()
        elapsedSeconds = 0
        isNewRecord = false
        phase = QuizPhase.PLAYING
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
                    title = "Mode Quiz",
                    subtitle = "Teste tes connaissances en 10, 15 ou 20 questions à choix multiples.",
                    icon = Icons.Filled.Quiz,
                    accentColor = BrandBlue
                )
            }

            when (phase) {
                QuizPhase.SETUP -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Nombre de questions",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val counts = listOf(10, 15, 20)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    counts.forEachIndexed { idx, count ->
                                        SegmentedButton(
                                            selected = selectedCount == count,
                                            onClick = { selectedCount = count },
                                            shape = SegmentedButtonDefaults.itemShape(idx, counts.size),
                                            modifier = Modifier.testTag("quiz_count_$count")
                                        ) {
                                            Text("$count")
                                        }
                                    }
                                }

                                Text(
                                    text = "Niveau des tables",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    rangeLabels.forEachIndexed { idx, _ ->
                                        SegmentedButton(
                                            selected = rangeIndex == idx,
                                            onClick = { rangeIndex = idx },
                                            shape = SegmentedButtonDefaults.itemShape(idx, rangeLabels.size),
                                            modifier = Modifier.testTag("quiz_range_$idx")
                                        ) {
                                            Text(
                                                text = when (idx) {
                                                    0 -> "1–10"
                                                    1 -> "1–12"
                                                    else -> "1–20"
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Questions ×0, ×1, ×10, ×100, ×1 000",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "Vérifie aussi les règles mathématiques essentielles",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = includeSpecialRules,
                                        onCheckedChange = { includeSpecialRules = it }
                                    )
                                }

                                Button(
                                    onClick = { startQuiz() },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("btn_start_quiz")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Lancer le quiz ($selectedCount questions)", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }

                QuizPhase.PLAYING -> {
                    val q = questions.getOrNull(currentIndex)
                    if (q != null) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Question ${currentIndex + 1} / ${questions.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Score : $correctCount",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BrandGreen
                                        )
                                        if (timerEnabled) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.Timer, contentDescription = "Temps", tint = BrandBlue, modifier = Modifier.size(16.dp))
                                                Text(formatDurationMMSS(elapsedSeconds), style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = BrandBlue,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }

                        item {
                            AnimatedContent(
                                targetState = q,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "quiz_question_transition"
                            ) { question ->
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
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = question.ruleLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }

                                        Text(
                                            text = "${MathEngine.formatFrenchNumber(question.a)} × ${MathEngine.formatFrenchNumber(question.b)} = ?",
                                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )

                                        RepeatQuestionBar(
                                            factorA = question.a,
                                            factorB = question.b,
                                            onRepeatClick = { onRepeatQuestion(question.a, question.b) }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                q.options.chunked(2).forEach { rowOptions ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowOptions.forEach { option ->
                                            val chosen = selectedOption
                                            val bgColor = when {
                                                chosen == null -> MaterialTheme.colorScheme.surface
                                                option == q.answer -> BrandGreen
                                                option == chosen && chosen != q.answer -> BrandSoftRed
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                            val fgColor = when {
                                                chosen == null -> MaterialTheme.colorScheme.onSurface
                                                option == q.answer || option == chosen -> Color.White
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            Button(
                                                onClick = {
                                                    if (selectedOption == null) {
                                                        selectedOption = option
                                                        val isCorrect = option == q.answer
                                                        if (isCorrect) {
                                                            correctCount += 1
                                                            streak += 1
                                                            if (streak > bestStreak) bestStreak = streak
                                                        } else {
                                                            streak = 0
                                                            mistakes = mistakes + QuizMistake(q, option)
                                                        }
                                                        onAnswerRecorded(q.a, q.b, isCorrect, streak)
                                                    }
                                                },
                                                enabled = selectedOption == null,
                                                shape = RoundedCornerShape(18.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = bgColor,
                                                    contentColor = fgColor,
                                                    disabledContainerColor = bgColor,
                                                    disabledContentColor = fgColor
                                                ),
                                                border = if (selectedOption == null) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline) else null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(64.dp)
                                                    .testTag("quiz_option_$option")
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
                        }

                        if (selectedOption != null && selectedOption != q.answer) {
                            item {
                                val exp = MathEngine.buildErrorExplanation(q.a, q.b)
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Cancel, contentDescription = null, tint = BrandSoftRed)
                                            Text(
                                                text = "Bonne réponse : ${MathEngine.formatFrenchNumber(q.answer)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        Text(
                                            text = exp.repeatedAddition,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        AutoAnimatedErrorAddition(
                                            factorA = q.a,
                                            factorB = q.b
                                        )
                                        Button(
                                            onClick = { advanceOrFinish() },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("btn_quiz_next")
                                        ) {
                                            Text(if (currentIndex + 1 < questions.size) "Question suivante" else "Voir les résultats")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                QuizPhase.SUMMARY -> {
                    val total = questions.size.coerceAtLeast(1)
                    val accuracy = (correctCount * 100) / total
                    val stars = MathEngine.calculateStarsForAccuracy(accuracy)

                    item {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (isNewRecord) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = BrandGold.copy(alpha = 0.25f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrandGold, modifier = Modifier.size(18.dp))
                                            Text("Nouveau record !", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }

                                StarRatingRow(stars = stars)

                                Text(
                                    text = "$correctCount / $total",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (accuracy >= 70) BrandGreen else MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = "$accuracy % de réussite",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = MathEngine.encouragingMessage(accuracy, isNewRecord),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { startQuiz() },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("btn_quiz_replay")
                                    ) {
                                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rejouer")
                                    }

                                    OutlinedButton(
                                        onClick = { phase = QuizPhase.SETUP },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                    ) {
                                        Text("Options")
                                    }
                                }
                            }
                        }
                    }

                    if (mistakes.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandGreen)
                                    Text(
                                        text = "Aucune erreur ! Tu as réussi un sans-faute.",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "Erreurs à revoir (${mistakes.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(mistakes) { mistake ->
                            val exp = MathEngine.buildErrorExplanation(mistake.question.a, mistake.question.b)
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BrandSoftRed.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = exp.equation,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BrandGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Ta réponse : ${MathEngine.formatFrenchNumber(mistake.chosenAnswer)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrandSoftRed
                                        )
                                    }
                                    Text(
                                        text = exp.repeatedAddition,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${exp.ruleTitle} : ${exp.ruleDetail}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (mistake.question.a <= 12 && mistake.question.b <= 12) {
                                        FilledTonalButton(
                                            onClick = { onVisualizePair(mistake.question.a, mistake.question.b) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Voir en visuel")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
