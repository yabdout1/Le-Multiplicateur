package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TableStatEntity
import com.example.domain.MathEngine
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import kotlinx.coroutines.delay

/**
 * Animated step-by-step repeated addition visual ribbon:
 * e.g. for 3 x 4, lights up [4] + [4] + [4] = 12 with bouncing pills and running subtotal.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimatedRepeatedAdditionView(
    groups: Int,
    itemsPerGroup: Int,
    activeStep: Int,
    modifier: Modifier = Modifier
) {
    val steps = remember(groups, itemsPerGroup) { MathEngine.repeatedAdditionSteps(groups, itemsPerGroup) }
    val finalTotal = groups * itemsPerGroup
    val isComplete = activeStep >= groups

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Addition répétée animée",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isComplete) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    val running = (activeStep.coerceAtMost(groups)) * itemsPerGroup
                    Text(
                        text = if (isComplete) "= ${MathEngine.formatFrenchNumber(finalTotal)}" else "Cumul : ${MathEngine.formatFrenchNumber(running)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isComplete) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (groups == 0 || itemsPerGroup == 0) {
                Text(
                    text = MathEngine.buildVisualAdditionText(groups, itemsPerGroup),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    steps.forEachIndexed { idx, cumulative ->
                        val stepIndex = idx + 1
                        val isLit = stepIndex <= activeStep
                        val isCurrent = stepIndex == activeStep
                        val chipScale by animateFloatAsState(
                            targetValue = when {
                                isCurrent -> 1.12f
                                isLit -> 1f
                                else -> 0.88f
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "addition_chip_scale"
                        )

                        if (idx > 0) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLit) BrandBlue else MaterialTheme.colorScheme.outline
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.scale(chipScale)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isCurrent -> BrandOrange
                                    isLit -> BrandBlue
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = MathEngine.formatFrenchNumber(itemsPerGroup),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = if (isLit) "→ ${MathEngine.formatFrenchNumber(cumulative)}" else " ",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) BrandOrange else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "=",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isComplete) BrandGreen else MaterialTheme.colorScheme.outline
                    )

                    val resultScale by animateFloatAsState(
                        targetValue = if (isComplete) 1.1f else 0.9f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "result_scale"
                    )
                    Surface(
                        modifier = Modifier.scale(resultScale),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isComplete) BrandGreen else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isComplete) MathEngine.formatFrenchNumber(finalTotal) else "?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isComplete) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Self-animating compact repeated addition widget for error feedback cards in Practice & Quiz.
 */
@Composable
fun AutoAnimatedErrorAddition(
    factorA: Int,
    factorB: Int,
    modifier: Modifier = Modifier
) {
    // Use the smaller factor as step count (up to 12) so animation stays lively and readable
    val (stepsCount, valuePerStep) = remember(factorA, factorB) {
        when {
            factorA <= 0 || factorB <= 0 -> factorA to factorB
            factorB <= 12 -> factorB to factorA
            factorA <= 12 -> factorA to factorB
            else -> 0 to 0
        }
    }
    var runKey by remember(factorA, factorB) { mutableIntStateOf(1) }
    var activeStep by remember(factorA, factorB, runKey) { mutableIntStateOf(0) }

    if (stepsCount in 2..12 && valuePerStep > 0) {
        LaunchedEffect(factorA, factorB, runKey) {
            activeStep = 0
            for (s in 1..stepsCount) {
                delay(280L)
                activeStep = s
            }
        }
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AnimatedRepeatedAdditionView(
                groups = stepsCount,
                itemsPerGroup = valuePerStep,
                activeStep = activeStep
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { runKey += 1 }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = "Rejouer l'animation", modifier = Modifier.size(14.dp))
                        Text("Rejouer l'addition", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

/**
 * Interactive 12x12 multiplication rectangle grid (area model).
 * Tap or drag over cells to highlight the exact rows × cols rectangle.
 */
@Composable
fun InteractiveMultiplicationGrid(
    rows: Int,
    cols: Int,
    onSelect: (Int, Int) -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridSize = 12
    val safeRows = rows.coerceIn(1, gridSize)
    val safeCols = cols.coerceIn(1, gridSize)
    val product = safeRows * safeCols

    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Grille des rectangles ($safeRows × $safeCols)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Touche ou glisse sur une case pour former le rectangle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandBlue
                ) {
                    Text(
                        text = "$safeRows × $safeCols = $product",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Column headers (1..12) aligned exactly over the square grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (c in 1..gridSize) {
                    Text(
                        text = "$c",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (c == safeCols) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (c <= safeCols) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val boardSize = (maxWidth - 26.dp).coerceAtLeast(200.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            modifier = Modifier
                                .width(24.dp)
                                .height(boardSize),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            for (r in 1..gridSize) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$r",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (r == safeRows) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (r <= safeRows) BrandOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(2.dp))

                        Canvas(
                            modifier = Modifier
                                .size(boardSize)
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("interactive_multiplication_grid")
                                .pointerInput(gridSize) {
                                    detectTapGestures { offset ->
                                        val cellW = size.width.toFloat() / gridSize
                                        val cellH = size.height.toFloat() / gridSize
                                        val col = (offset.x / cellW).toInt().coerceIn(0, gridSize - 1) + 1
                                        val row = (offset.y / cellH).toInt().coerceIn(0, gridSize - 1) + 1
                                        onSelect(row, col)
                                    }
                                }
                                .pointerInput(gridSize) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        val pos = change.position
                                        val cellW = size.width.toFloat() / gridSize
                                        val cellH = size.height.toFloat() / gridSize
                                        val col = (pos.x / cellW).toInt().coerceIn(0, gridSize - 1) + 1
                                        val row = (pos.y / cellH).toInt().coerceIn(0, gridSize - 1) + 1
                                        onSelect(row, col)
                                    }
                                }
                        ) {
                            val cellW = size.width / gridSize
                            val cellH = size.height / gridSize
                            val pad = 2.dp.toPx()

                            for (r in 1..gridSize) {
                                for (c in 1..gridSize) {
                                    val inRect = r <= safeRows && c <= safeCols
                                    val isCorner = r == safeRows && c == safeCols
                                    val fillColor = when {
                                        isCorner -> BrandOrange
                                        inRect -> if (r % 2 == 0) BrandBlue.copy(alpha = 0.88f) else BrandGreen.copy(alpha = 0.85f)
                                        else -> surfaceVariant.copy(alpha = 0.55f)
                                    }
                                    val left = (c - 1) * cellW + pad
                                    val top = (r - 1) * cellH + pad
                                    drawRoundRect(
                                        color = fillColor,
                                        topLeft = Offset(left, top),
                                        size = Size((cellW - pad * 2).coerceAtLeast(2f), (cellH - pad * 2).coerceAtLeast(2f)),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                }
                            }

                            // Crisp border around the highlighted rectangle
                            drawRoundRect(
                                color = BrandOrange,
                                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                                size = Size(safeCols * cellW - 2.dp.toPx(), safeRows * cellH - 2.dp.toPx()),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
                            )

                            // Outer grid frame
                            drawRoundRect(
                                color = outlineColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                            )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$safeRows lignes de $safeCols carrés = $product carrés",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onSwap,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("btn_grid_swap")
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${safeCols}×${safeRows}")
                }
            }
        }
    }
}

/**
 * Simple, readable bar chart of progression per table (1..12 or 1..20) with tap-to-inspect tooltip.
 */
@Composable
fun TableProgressionBarChart(
    tableStats: List<TableStatEntity>,
    onPracticeTable: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showUpTo20 by remember { mutableStateOf(false) }
    var inspectedTable by remember { mutableStateOf<Int?>(null) }

    val statsMap = remember(tableStats) { tableStats.associateBy { it.tableNumber } }
    val tableRange = remember(showUpTo20) { if (showUpTo20) (1..20).toList() else (1..12).toList() }
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val thresholdColor = BrandGreen.copy(alpha = 0.55f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Progression par table",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Touche une barre pour voir le détail (ligne verte = 85 %)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showUpTo20 = !showUpTo20
                            inspectedTable = null
                        }
                        .testTag("chart_toggle_range")
                ) {
                    Text(
                        text = if (showUpTo20) "1–20" else "1–12",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Bars + Canvas threshold line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 22.dp)
                ) {
                    val y85 = size.height * (1f - 0.85f)
                    drawLine(
                        color = thresholdColor,
                        start = Offset(0f, y85),
                        end = Offset(size.width, y85),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(if (showUpTo20) 3.dp else 6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    tableRange.forEach { tableNum ->
                        val stat = statsMap[tableNum]
                        val pct = stat?.accuracyPercent ?: 0
                        val hasAttempts = (stat?.totalAttempts ?: 0) > 0
                        val isSelected = inspectedTable == tableNum
                        val barColor = when {
                            !hasAttempts -> emptyBarColor
                            pct >= 85 -> BrandGreen
                            pct >= 70 -> BrandBlue
                            pct >= 50 -> BrandOrange
                            else -> BrandSoftRed
                        }
                        val barFraction = if (!hasAttempts) 0.08f else (pct / 100f).coerceIn(0.12f, 1f)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { inspectedTable = tableNum }
                                .testTag("chart_bar_table_$tableNum"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (isSelected) 0.96f else 0.78f)
                                        .fillMaxHeight(barFraction)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(barColor)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$tableNum",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (showUpTo20) 9.sp else 11.sp
                                ),
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Inspected table detail strip
            inspectedTable?.let { tableNum ->
                val stat = statsMap[tableNum]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Table de $tableNum",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (stat == null || stat.totalAttempts == 0) {
                                    "Pas encore pratiquée"
                                } else {
                                    "${stat.correctAnswers} / ${stat.totalAttempts} bonnes réponses (${stat.accuracyPercent} %)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onPracticeTable(tableNum) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Pratiquer")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Accessible "Répéter la question" button + visual re-read spoken prompt pill.
 */
@Composable
fun RepeatQuestionBar(
    factorA: Int,
    factorB: Int,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSpokenPrompt by remember(factorA, factorB) { mutableStateOf(false) }

    LaunchedEffect(showSpokenPrompt, factorA, factorB) {
        if (showSpokenPrompt) {
            delay(3200L)
            showSpokenPrompt = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = {
                showSpokenPrompt = true
                onRepeatClick()
            },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_repeat_question")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Répéter la question",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Répéter la question",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        AnimatedVisibility(
            visible = showSpokenPrompt,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = "« ${MathEngine.spokenQuestionPrompt(factorA, factorB)} »",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
