package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ProgressSummary
import com.example.data.local.SessionRecordEntity
import com.example.domain.MathEngine
import com.example.ui.components.BadgeTile
import com.example.ui.components.SectionBannerTitle
import com.example.ui.components.StatMiniCard
import com.example.ui.components.TableProgressionBarChart
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    progress: ProgressSummary,
    onPracticeTable: (Int) -> Unit,
    onStartSmartReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { SimpleDateFormat("dd/MM à HH:mm", Locale.FRANCE) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionBannerTitle(
                    title = "Mes Progrès & Récompenses",
                    subtitle = "Graphique par table, révision intelligente, records et badges.",
                    icon = Icons.Filled.BarChart,
                    accentColor = BrandBlue
                )
            }

            // Level & Motivation card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Niveau ${progress.level.levelNumber} • ${progress.level.title}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${MathEngine.formatFrenchNumber(progress.totalPoints)} points cumulés",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = "Étoiles", tint = BrandGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${progress.totalStars}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress.level.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = BrandGreen,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                        )

                        val nextTarget = progress.level.nextLevelPoints
                        Text(
                            text = if (nextTarget != null) {
                                "Encore ${MathEngine.formatFrenchNumber((nextTarget - progress.totalPoints).coerceAtLeast(0))} points pour le niveau suivant !"
                            } else {
                                "Tu as atteint le plus haut niveau ! Félicitations !"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 4 KPI stats grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMiniCard(
                            label = "Questions",
                            value = MathEngine.formatFrenchNumber(progress.totalQuestions),
                            icon = Icons.Filled.QuestionAnswer,
                            tint = BrandBlue,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            label = "Réussite",
                            value = "${progress.overallAccuracyPercent} %",
                            icon = Icons.Filled.Percent,
                            tint = BrandOrange,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMiniCard(
                            label = "Bonnes réponses",
                            value = MathEngine.formatFrenchNumber(progress.totalCorrect),
                            icon = Icons.Filled.CheckCircle,
                            tint = BrandGreen,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            label = "Erreurs",
                            value = MathEngine.formatFrenchNumber(progress.totalWrong),
                            icon = Icons.Filled.Cancel,
                            tint = BrandSoftRed,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Progression bar chart per table
            item {
                TableProgressionBarChart(
                    tableStats = progress.tableStats,
                    onPracticeTable = onPracticeTable
                )
            }

            // Smart review spotlight card when missed facts exist
            if (progress.missedFacts.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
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
                                Icon(Icons.Filled.Psychology, contentDescription = null, tint = BrandOrange)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Révision intelligente (${progress.missedFacts.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "Retravaille tes opérations ratées en priorité pour progresser vite.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Button(
                                onClick = onStartSmartReview,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_progress_smart_review")
                            ) {
                                Text("Lancer la révision intelligente")
                            }
                        }
                    }
                }
            }

            // Mastered & To-review tables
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Tables maîtrisées (≥ 85 %)",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandGreen
                            )
                            if (progress.masteredTables.isEmpty()) {
                                Text(
                                    text = "Réponds à au moins 5 questions sur une table avec 85 % de réussite pour la maîtriser.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    progress.masteredTables.forEach { stat ->
                                        AssistChip(
                                            onClick = { onPracticeTable(stat.tableNumber) },
                                            label = { Text("Table ${stat.tableNumber} (${stat.accuracyPercent} %)") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = BrandGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Tables à revoir (< 75 %)",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandSoftRed
                            )
                            if (progress.tablesToReview.isEmpty()) {
                                Text(
                                    text = if (progress.totalQuestions == 0) {
                                        "Aucune table à revoir pour l'instant. Lance un entraînement ou un quiz !"
                                    } else {
                                        "Super ! Aucune table en difficulté pour le moment."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    progress.tablesToReview.forEach { stat ->
                                        AssistChip(
                                            onClick = { onPracticeTable(stat.tableNumber) },
                                            label = { Text("Table ${stat.tableNumber} (${stat.accuracyPercent} %) • Réviser") },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer
                                            ),
                                            modifier = Modifier.testTag("review_table_${stat.tableNumber}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Best Scores
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrandGold)
                            Text(
                                text = "Meilleurs scores",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (progress.bestScores.isEmpty()) {
                            Text(
                                text = "Termine un quiz ou un défi chronométré pour enregistrer ton premier record !",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            progress.bestScores.forEach { best ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = best.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${best.bestScore} rép. (${best.bestAccuracy} %)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Badges Grid
            item {
                Text(
                    text = "Badges (${progress.badges.count { it.unlocked }}/${progress.badges.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    progress.badges.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { badge ->
                                BadgeTile(
                                    badge = badge,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Session History
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = BrandBlue)
                    Text(
                        text = "Historique des sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (progress.recentSessions.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "Aucune session enregistrée pour l'instant. Tes entraînements, quiz et défis apparaîtront ici automatiquement.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(progress.recentSessions.take(15), key = { it.id }) { session ->
                    SessionHistoryRow(
                        session = session,
                        formattedDate = dateFormatter.format(Date(session.timestamp))
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: SessionRecordEntity,
    formattedDate: String
) {
    val (modeLabel, modeColor) = when (session.mode) {
        "QUIZ" -> "Quiz" to BrandBlue
        "DEFI" -> "Défi" to BrandSoftRed
        else -> "Entraînement" to BrandOrange
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = modeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = modeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${session.tablesLabel} • ${MathEngine.formatDuration(session.durationSeconds)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${session.correctCount}/${session.totalQuestions} (${session.accuracyPercent} %)",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (session.accuracyPercent >= 75) BrandGreen else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (session.starsEarned > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(session.starsEarned) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = BrandGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
