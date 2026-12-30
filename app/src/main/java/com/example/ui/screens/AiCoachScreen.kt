package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ProgressSummary
import com.example.domain.MathEngine
import com.example.ui.components.FormattedAiText
import com.example.ui.components.MultipleChoiceOptionsGrid
import com.example.ui.components.SectionBannerTitle
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import com.example.viewmodel.AiCoachViewModel
import com.example.viewmodel.CoachChatMessage
import com.example.viewmodel.CoachChatUiState
import com.example.viewmodel.WordProblemUiState

@Composable
fun AiCoachScreen(
    progress: ProgressSummary,
    onAnswerRecorded: (factorA: Int, factorB: Int, isCorrect: Boolean) -> Unit,
    onVisualizePair: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    coachViewModel: AiCoachViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val messages by coachViewModel.messages.collectAsStateWithLifecycle()
    val chatState by coachViewModel.chatState.collectAsStateWithLifecycle()
    val problemState by coachViewModel.problemState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionBannerTitle(
                title = "Coach IA",
                subtitle = "Pose tes questions, découvre des astuces et résous des problèmes sur mesure.",
                icon = Icons.Filled.AutoAwesome,
                accentColor = BrandBlue
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("coach_tab_chat")
                ) {
                    Text("Discuter")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("coach_tab_problems")
                ) {
                    Text("Problèmes IA")
                }
            }

            if (selectedTab == 0) {
                CoachChatTab(
                    messages = messages,
                    chatState = chatState,
                    progress = progress,
                    onSendMessage = { coachViewModel.sendMessage(it, progress) },
                    onRetry = { coachViewModel.retryLastMessage(progress) },
                    onClearChat = { coachViewModel.clearChat() },
                    modifier = Modifier.weight(1f)
                )
            } else {
                WordProblemsTab(
                    problemState = problemState,
                    onGenerate = { theme, maxFactor ->
                        coachViewModel.generateWordProblem(theme, maxFactor, progress)
                    },
                    onToggleHint = { coachViewModel.toggleHint() },
                    onSelectOption = { chosen ->
                        coachViewModel.answerWordProblem(chosen, onAnswerRecorded)
                    },
                    onVisualizePair = onVisualizePair,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachChatTab(
    messages: List<CoachChatMessage>,
    chatState: CoachChatUiState,
    progress: ProgressSummary,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = chatState is CoachChatUiState.Loading || chatState is CoachChatUiState.Streaming

    val quickSuggestions = remember(progress.missedFacts, progress.tablesToReview) {
        val weakestFact = progress.missedFacts.firstOrNull()
        val weakestTable = progress.tablesToReview.firstOrNull()
        buildList {
            if (weakestFact != null) {
                add("Astuce pour retenir ${weakestFact.factorA} × ${weakestFact.factorB}")
            } else {
                add("Astuce pour retenir 7 × 8")
            }
            if (weakestTable != null) {
                add("Aide-moi sur la table de ${weakestTable.tableNumber}")
            } else {
                add("Explique-moi la table de 9 facilement")
            }
            add("Comment utiliser la distributivité ?")
            add("Donne-moi un plan de révision rapide")
        }
    }

    LaunchedEffect(messages.size, chatState) {
        val totalItems = messages.size + if (chatState !is CoachChatUiState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    fun submit() {
        val cleaned = inputText.trim()
        if (cleaned.isNotEmpty() && !isBusy) {
            onSendMessage(cleaned)
            inputText = ""
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 6.dp)
        ) {
            if (messages.isEmpty() && chatState is CoachChatUiState.Idle) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Bonjour ! Je suis ton Coach IA.",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Je peux t'expliquer une multiplication étape par étape, te donner des astuces mnémotechniques ou préparer un petit plan de révision adapté à tes résultats.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickSuggestions.forEach { prompt ->
                                    AssistChip(
                                        onClick = { onSendMessage(prompt) },
                                        label = { Text(prompt) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = BrandBlue
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(isUser = msg.isUser, text = msg.text)
            }

            when (chatState) {
                is CoachChatUiState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Le Coach réfléchit…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is CoachChatUiState.Streaming -> {
                    item {
                        ChatBubble(isUser = false, text = chatState.partialReply)
                    }
                }
                is CoachChatUiState.Error -> {
                    item {
                        AiErrorCard(
                            message = chatState.message,
                            onRetry = onRetry
                        )
                    }
                }
                CoachChatUiState.Idle -> Unit
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("btn_coach_clear_chat")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Effacer la conversation",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Pose une question sur les tables…") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_chat_input")
            )

            FilledTonalIconButton(
                onClick = { submit() },
                enabled = inputText.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_coach_send")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Envoyer la question"
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    isUser: Boolean,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            if (isUser) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            } else {
                FormattedAiText(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordProblemsTab(
    problemState: WordProblemUiState,
    onGenerate: (theme: String, maxFactor: Int) -> Unit,
    onToggleHint: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onVisualizePair: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val themes = listOf("Cuisine", "Espace", "Sport", "Animaux", "Aventure")
    var selectedTheme by remember { mutableStateOf(themes.first()) }
    var maxFactor by remember { mutableIntStateOf(12) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Choisis un thème",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        themes.forEach { theme ->
                            FilterChip(
                                selected = selectedTheme == theme,
                                onClick = { selectedTheme = theme },
                                label = { Text(theme) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Difficulté :",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(10, 12, 20).forEach { cap ->
                            FilterChip(
                                selected = maxFactor == cap,
                                onClick = { maxFactor = cap },
                                label = { Text("1–$cap") }
                            )
                        }
                    }

                    Button(
                        onClick = { onGenerate(selectedTheme, maxFactor) },
                        enabled = problemState !is WordProblemUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_generate_ai_problem")
                    ) {
                        if (problemState is WordProblemUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Création du problème…")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (problemState is WordProblemUiState.Ready) "Nouveau problème" else "Générer un problème")
                        }
                    }
                }
            }
        }

        when (problemState) {
            WordProblemUiState.Idle -> Unit
            WordProblemUiState.Loading -> Unit
            is WordProblemUiState.Error -> {
                item {
                    AiErrorCard(
                        message = problemState.message,
                        onRetry = { onGenerate(selectedTheme, maxFactor) }
                    )
                }
            }
            is WordProblemUiState.Ready -> {
                val problem = problemState.problem
                val chosen = problemState.selectedAnswer
                val isCorrect = chosen == problem.answer

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = problem.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onToggleHint,
                                    modifier = Modifier.testTag("btn_problem_hint")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = "Afficher un indice",
                                        tint = BrandOrange
                                    )
                                }
                            }

                            FormattedAiText(
                                text = problem.story,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (problemState.showHint) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    FormattedAiText(
                                        text = "Indice : ${problem.hint}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            MultipleChoiceOptionsGrid(
                                options = problem.options,
                                correctAnswer = problem.answer,
                                selectedAnswer = chosen,
                                onSelect = onSelectOption,
                                testTagPrefix = "ai_problem_option",
                                buttonHeight = 60.dp
                            )

                            if (chosen != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isCorrect) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                                contentDescription = null,
                                                tint = if (isCorrect) BrandGreen else BrandSoftRed
                                            )
                                            Text(
                                                text = if (isCorrect) {
                                                    "Bravo ! ${problem.factorA} × ${problem.factorB} = ${MathEngine.formatFrenchNumber(problem.answer)}"
                                                } else {
                                                    "Bonne réponse : ${problem.factorA} × ${problem.factorB} = ${MathEngine.formatFrenchNumber(problem.answer)}"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        FormattedAiText(
                                            text = problem.explanation,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (problem.factorA <= 12 && problem.factorB <= 12) {
                                            FilledTonalButton(
                                                onClick = { onVisualizePair(problem.factorA, problem.factorB) },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Visualiser ${problem.factorA} × ${problem.factorB}")
                                            }
                                        }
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

@Composable
private fun AiErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = BrandSoftRed
                )
                Text(
                    text = "Erreur Coach IA",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Réessayer")
            }
        }
    }
}
