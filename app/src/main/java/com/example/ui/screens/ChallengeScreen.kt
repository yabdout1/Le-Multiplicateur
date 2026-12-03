package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BestScoreEntity
import com.example.domain.MathEngine
import com.example.domain.MultiplicationQuestion
import com.example.ui.components.NumericKeypad
import com.example.ui.components.RepeatQuestionBar
import com.example.ui.components.SectionBannerTitle
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import kotlinx.coroutines.delay

private enum class ChallengePhase { SETUP, RUNNING, FINISHED }

private data class DurationOption(
    val seconds: Int,
    val label: String,
    val categoryKey: String
)

private val CHALLENGE_DURATIONS = listOf(
    DurationOption(30, "30 secondes", "challenge_30"),
    DurationOption(60, "1 minute", "challenge_60"),
    DurationOption(120, "2 minutes", "challenge_120"),
    DurationOption(300, "5 minutes", "challenge_300")
)

@Composable
fun ChallengeScreen(
    bestScores: List<BestScoreEntity>,
    onRepeatQuestion: (Int, Int) -> Unit,
    onAnswerRecorded: (factorA: Int, factorB: Int, isCorrect: Boolean, streak: Int) -> Unit,
    onChallengeCompleted: (
        durationOptionKey: String,
        durationLabel: String,
        durationSeconds: Int,
        correctCount: Int,
        wrongCount: Int,
        tablesLabel: String,
        bestStreak: Int,
        onNewRecord: (Boolean) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(ChallengePhase.SETUP) }
    var selectedDurationIndex by remember { mutableIntStateOf(1) }
    var rangeIndex by remember { mutableIntStateOf(1) }
    var useKeypad by remember { mutableStateOf(false) }

    var remainingSeconds by remember { mutableIntStateOf(60) }
    var currentQuestion by remember { mutableStateOf<MultiplicationQuestion?>(null) }
    var typedAnswer by remember { mutableStateOf("") }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    var lastFlashCorrect by remember { mutableStateOf<Boolean?>(null) }
    var isNewRecord by remember { mutableStateOf(false) }

    val selectedDuration = CHALLENGE_DURATIONS[selectedDurationIndex]
    val rangeMax = when (rangeIndex) {
        0 -> 10
        1 -> 12
        else -> 20
    }
    val rangeLabel = "Tables 1 à $rangeMax"
    val bestScoreByKey = remember(bestScores) { bestScores.associateBy { it.categoryKey } }

    fun spawnNext() {
        val prev = currentQuestion?.let { it.a to it.b }
        currentQuestion = MathEngine.generateQuestion(
            selectedTables = (1..rangeMax).toSet(),
            maxMultiplier = rangeMax,
            includeSpecialRules = false,
            previousPair = prev
        )
        typedAnswer = ""
    }

    fun startChallenge() {
        remainingSeconds = selectedDuration.seconds
        correctCount = 0
        wrongCount = 0
        streak = 0
        bestStreak = 0
        lastFlashCorrect = null
        isNewRecord = false
        spawnNext()
        phase = ChallengePhase.RUNNING
    }

    LaunchedEffect(phase, selectedDurationIndex) {
        if (phase == ChallengePhase.RUNNING) {
            while (remainingSeconds > 0 && phase == ChallengePhase.RUNNING) {
                delay(1000L)
                remainingSeconds -= 1
            }
            if (phase == ChallengePhase.RUNNING && remainingSeconds <= 0) {
                phase = ChallengePhase.FINISHED
                onChallengeCompleted(
                    selectedDuration.categoryKey,
                    "Défi ${selectedDuration.label}",
                    selectedDuration.seconds,
                    correctCount,
                    wrongCount,
                    rangeLabel,
                    bestStreak
                ) { record -> isNewRecord = record }
            }
        }
    }

    fun submitAnswer(value: Int) {
        val q = currentQuestion ?: return
        val isCorrect = value == q.answer
        if (isCorrect) {
            correctCount += 1
            streak += 1
            if (streak > bestStreak) bestStreak = streak
        } else {
            wrongCount += 1
            streak = 0
        }
        lastFlashCorrect = isCorrect
        onAnswerRecorded(q.a, q.b, isCorrect, streak)
        spawnNext()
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
                    title = "Mode Défi Chronométré",
                    subtitle = "Enchaîne un maximum de bonnes réponses avant la fin du chrono !",
                    icon = Icons.Filled.Timer,
                    accentColor = BrandSoftRed
                )
            }

            when (phase) {
                ChallengePhase.SETUP -> {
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
                                Text(
                                    text = "Choisis la durée du défi",
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CHALLENGE_DURATIONS.chunked(2).forEachIndexed { rowIdx, pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEachIndexed { colIdx, option ->
                                                val idx = rowIdx * 2 + colIdx
                                                val isSelected = selectedDurationIndex == idx
                                                val record = bestScoreByKey[option.categoryKey]?.bestScore ?: 0
                                                Surface(
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                    border = BorderStroke(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .clickable { selectedDurationIndex = idx }
                                                        .testTag("challenge_duration_${option.seconds}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = option.label,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.EmojiEvents,
                                                                contentDescription = null,
                                                                tint = BrandGold,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Text(
                                                                text = "Record : $record",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Tables incluses",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    listOf("1–10", "1–12", "1–20").forEachIndexed { idx, label ->
                                        SegmentedButton(
                                            selected = rangeIndex == idx,
                                            onClick = { rangeIndex = idx },
                                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                                        ) {
                                            Text(label)
                                        }
                                    }
                                }

                                Text(
                                    text = "Mode de saisie",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = !useKeypad,
                                        onClick = { useKeypad = false },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                                    ) {
                                        Text("4 choix rapides")
                                    }
                                    SegmentedButton(
                                        selected = useKeypad,
                                        onClick = { useKeypad = true },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                                    ) {
                                        Text("Clavier rapide")
                                    }
                                }

                                Button(
                                    onClick = { startChallenge() },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("btn_start_challenge")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Lancer le défi (${selectedDuration.label})", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }

                ChallengePhase.RUNNING -> {
                    val progressFraction = remainingSeconds.toFloat() / selectedDuration.seconds.toFloat()
                    val timerColor = when {
                        remainingSeconds <= 8 -> BrandSoftRed
                        remainingSeconds <= 15 -> BrandOrange
                        else -> BrandBlue
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = timerColor.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Timer, contentDescription = "Temps restant", tint = timerColor)
                                        Text(
                                            text = formatDurationMMSS(remainingSeconds),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = timerColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Score", tint = BrandGreen, modifier = Modifier.size(18.dp))
                                            Text("$correctCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Série", tint = BrandOrange, modifier = Modifier.size(18.dp))
                                            Text("$streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progressFraction.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = timerColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    currentQuestion?.let { q ->
                        item {
                            val flashBorder = when (lastFlashCorrect) {
                                true -> BorderStroke(2.dp, BrandGreen)
                                false -> BorderStroke(2.dp, BrandSoftRed)
                                null -> null
                            }
                            AnimatedContent(
                                targetState = q,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "challenge_question_transition"
                            ) { question ->
                                Card(
                                    shape = RoundedCornerShape(26.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = flashBorder,
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "${question.a} × ${question.b} = ?",
                                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )

                                        RepeatQuestionBar(
                                            factorA = question.a,
                                            factorB = question.b,
                                            onRepeatClick = { onRepeatQuestion(question.a, question.b) }
                                        )

                                        if (useKeypad) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = typedAnswer.ifEmpty { "Réponse..." },
                                                        style = MaterialTheme.typography.headlineMedium,
                                                        color = if (typedAnswer.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            if (!useKeypad) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    q.options.chunked(2).forEach { row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            row.forEach { option ->
                                                Button(
                                                    onClick = { submitAnswer(option) },
                                                    shape = RoundedCornerShape(18.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.surface,
                                                        contentColor = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(64.dp)
                                                        .testTag("challenge_option_$option")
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
                                    onDigit = { if (typedAnswer.length < 5) typedAnswer += it },
                                    onBackspace = { if (typedAnswer.isNotEmpty()) typedAnswer = typedAnswer.dropLast(1) },
                                    onSubmit = { typedAnswer.toIntOrNull()?.let { submitAnswer(it) } },
                                    submitEnabled = typedAnswer.isNotEmpty()
                                )
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = { phase = ChallengePhase.SETUP },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Abandonner le défi")
                            }
                        }
                    }
                }

                ChallengePhase.FINISHED -> {
                    val totalAttempts = correctCount + wrongCount
                    val accuracy = if (totalAttempts == 0) 0 else (correctCount * 100) / totalAttempts
                    val bestSaved = bestScoreByKey[selectedDuration.categoryKey]?.bestScore ?: correctCount
                    val stars = when {
                        correctCount >= 20 -> 3
                        correctCount >= 10 -> 2
                        correctCount >= 5 -> 1
                        else -> 0
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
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
                                            Text("Nouveau record personnel !", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }

                                StarRatingRow(stars = stars)

                                Text(
                                    text = "$correctCount bonnes réponses",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = BrandGreen,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Défi ${selectedDuration.label} • Précision : $accuracy % • Meilleure série : $bestStreak",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Meilleur score (${selectedDuration.label}) : ${maxOf(bestSaved, correctCount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = MathEngine.encouragingMessage(accuracy, isNewRecord),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { startChallenge() },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("btn_challenge_replay")
                                    ) {
                                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rejouer")
                                    }
                                    OutlinedButton(
                                        onClick = { phase = ChallengePhase.SETUP },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                    ) {
                                        Text("Autre durée")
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
