package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.MathEngine
import com.example.domain.MathRuleType
import com.example.ui.components.AnimatedRepeatedAdditionView
import com.example.ui.components.InteractiveMultiplicationGrid
import com.example.ui.components.SectionBannerTitle
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import kotlinx.coroutines.delay

@Composable
fun LearnScreen(
    initialA: Int,
    initialB: Int,
    onVisualExplored: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 0 = Visualiser (Groupes + Addition animée), 1 = Grille Rectangles, 2 = Règles d'or
    var selectedTab by remember { mutableIntStateOf(0) }
    var groups by remember(initialA, initialB) { mutableIntStateOf(initialA.coerceIn(0, 12)) }
    var itemsPerGroup by remember(initialA, initialB) { mutableIntStateOf(initialB.coerceIn(0, 12)) }
    var animationRunId by remember { mutableIntStateOf(1) }
    var visibleGroupsCount by remember { mutableIntStateOf(0) }
    val exploredPairs = remember { mutableSetOf<Pair<Int, Int>>() }

    val effectiveGroups = if (selectedTab == 1) groups.coerceIn(1, 12) else groups
    val effectiveItems = if (selectedTab == 1) itemsPerGroup.coerceIn(1, 12) else itemsPerGroup

    LaunchedEffect(effectiveGroups, effectiveItems, animationRunId, selectedTab) {
        if (selectedTab == 2) return@LaunchedEffect
        visibleGroupsCount = 0
        if (effectiveGroups > 0) {
            for (g in 1..effectiveGroups) {
                delay(420L)
                visibleGroupsCount = g
            }
        }
        val pair = effectiveGroups to effectiveItems
        if (exploredPairs.add(pair)) {
            onVisualExplored()
        }
    }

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
                    title = "Apprentissage visuel & Règles",
                    subtitle = "Groupes animés, addition répétée, rectangles et propriétés mathématiques.",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    accentColor = BrandGreen
                )
            }

            item {
                val tabs = listOf("Visualiser", "Rectangles", "Règles")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("learn_tab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        VisualControlsCard(
                            groups = groups,
                            itemsPerGroup = itemsPerGroup,
                            onGroupsChange = { groups = it.coerceIn(0, 12) },
                            onItemsChange = { itemsPerGroup = it.coerceIn(0, 12) },
                            onSwap = {
                                val oldA = groups
                                groups = itemsPerGroup
                                itemsPerGroup = oldA
                            },
                            onReplay = { animationRunId += 1 }
                        )
                    }

                    item {
                        VisualQuickExamples(
                            currentA = groups,
                            currentB = itemsPerGroup,
                            onSelect = { a, b ->
                                groups = a
                                itemsPerGroup = b
                                animationRunId += 1
                            }
                        )
                    }

                    item {
                        AnimatedRepeatedAdditionView(
                            groups = groups,
                            itemsPerGroup = itemsPerGroup,
                            activeStep = visibleGroupsCount
                        )
                    }

                    item {
                        VisualStageCard(
                            groups = groups,
                            itemsPerGroup = itemsPerGroup,
                            visibleGroupsCount = visibleGroupsCount
                        )
                    }

                    item {
                        VisualExplanationCard(
                            groups = groups,
                            itemsPerGroup = itemsPerGroup,
                            visibleGroupsCount = visibleGroupsCount
                        )
                    }
                }

                1 -> {
                    item {
                        InteractiveMultiplicationGrid(
                            rows = effectiveGroups,
                            cols = effectiveItems,
                            onSelect = { r, c ->
                                if (groups != r || itemsPerGroup != c) {
                                    groups = r
                                    itemsPerGroup = c
                                }
                            },
                            onSwap = {
                                groups = effectiveItems
                                itemsPerGroup = effectiveGroups
                                animationRunId += 1
                            }
                        )
                    }

                    item {
                        AnimatedRepeatedAdditionView(
                            groups = effectiveGroups,
                            itemsPerGroup = effectiveItems,
                            activeStep = visibleGroupsCount.coerceAtMost(effectiveGroups)
                        )
                    }

                    item {
                        VisualExplanationCard(
                            groups = effectiveGroups,
                            itemsPerGroup = effectiveItems,
                            visibleGroupsCount = visibleGroupsCount.coerceAtMost(effectiveGroups)
                        )
                    }
                }

                else -> {
                    item {
                        MathRulesInteractiveSection()
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun VisualControlsCard(
    groups: Int,
    itemsPerGroup: Int,
    onGroupsChange: (Int) -> Unit,
    onItemsChange: (Int) -> Unit,
    onSwap: () -> Unit,
    onReplay: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberStepper(
                    label = "Groupes",
                    value = groups,
                    accent = BrandBlue,
                    tagPrefix = "visual_a",
                    onDecrement = { onGroupsChange(groups - 1) },
                    onIncrement = { onGroupsChange(groups + 1) }
                )

                Text(
                    text = "×",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                NumberStepper(
                    label = "Objets / groupe",
                    value = itemsPerGroup,
                    accent = BrandOrange,
                    tagPrefix = "visual_b",
                    onDecrement = { onItemsChange(itemsPerGroup - 1) },
                    onIncrement = { onItemsChange(itemsPerGroup + 1) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onReplay,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_visual_replay")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Animer")
                }

                FilledTonalButton(
                    onClick = onSwap,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_visual_swap")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inverser ($itemsPerGroup×$groups)")
                }
            }
        }
    }
}

@Composable
private fun NumberStepper(
    label: String,
    value: Int,
    accent: Color,
    tagPrefix: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = value > 0,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("${tagPrefix}_minus")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Diminuer $label")
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.width(54.dp)
            ) {
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = value < 12,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("${tagPrefix}_plus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Augmenter $label")
            }
        }
    }
}

@Composable
private fun VisualQuickExamples(
    currentA: Int,
    currentB: Int,
    onSelect: (Int, Int) -> Unit
) {
    val examples = listOf(3 to 4, 4 to 3, 2 to 6, 5 to 4, 6 to 7, 4 to 0, 5 to 1)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(examples) { (a, b) ->
            FilterChip(
                selected = currentA == a && currentB == b,
                onClick = { onSelect(a, b) },
                label = { Text("$a × $b") },
                modifier = Modifier.testTag("visual_preset_${a}_$b")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualStageCard(
    groups: Int,
    itemsPerGroup: Int,
    visibleGroupsCount: Int
) {
    val groupColors = listOf(BrandBlue, BrandGreen, BrandOrange, BrandSoftRed, Color(0xFF8B5CF6), Color(0xFF00A3B4))
    val runningTotal = visibleGroupsCount * itemsPerGroup

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$groups groupe(s) de $itemsPerGroup objet(s)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Total : $runningTotal",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (groups == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "0 groupe = 0 objet au total !",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (index in 1..groups) {
                        val isShown = index <= visibleGroupsCount
                        val accent = groupColors[(index - 1) % groupColors.size]
                        val scale by animateFloatAsState(
                            targetValue = if (isShown) 1f else 0.78f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "group_scale"
                        )

                        Surface(
                            modifier = Modifier
                                .scale(scale)
                                .widthIn(min = 96.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isShown) accent.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = if (isShown) 2.dp else 1.dp,
                                color = if (isShown) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Groupe $index",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isShown) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (itemsPerGroup == 0) {
                                    Text(
                                        text = "Vide (0)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    AnimatedVisibility(
                                        visible = isShown,
                                        enter = fadeIn() + scaleIn()
                                    ) {
                                        FlowRow(
                                            maxItemsInEachRow = 4,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            repeat(itemsPerGroup) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(accent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Star,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = if (isShown) "= ${index * itemsPerGroup}" else "...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isShown) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualExplanationCard(
    groups: Int,
    itemsPerGroup: Int,
    visibleGroupsCount: Int
) {
    val fullEquation = MathEngine.buildVisualAdditionText(groups, itemsPerGroup)
    val partialTerms = if (visibleGroupsCount == 0 || itemsPerGroup == 0) {
        "0"
    } else {
        List(visibleGroupsCount) { "$itemsPerGroup" }.joinToString(" + ") + " = ${visibleGroupsCount * itemsPerGroup}"
    }
    val product = groups * itemsPerGroup

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Explication étape par étape",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(
                text = fullEquation,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Comptage en cours : $partialTerms",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            ) {
                Text(
                    text = "Commutativité : $groups × $itemsPerGroup = $itemsPerGroup × $groups = $product",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MathRulesInteractiveSection() {
    var ruleA by remember { mutableIntStateOf(6) }
    var ruleB by remember { mutableIntStateOf(4) }
    var ruleC by remember { mutableIntStateOf(3) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Teste les règles avec tes propres nombres",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SmallRuleStepper("a", ruleA, 1, 15, BrandBlue) { ruleA = it.coerceIn(1, 15) }
                    SmallRuleStepper("b", ruleB, 1, 10, BrandGreen) { ruleB = it.coerceIn(1, 10) }
                    SmallRuleStepper("c", ruleC, 1, 10, BrandOrange) { ruleC = it.coerceIn(1, 10) }
                }
            }
        }

        val ruleAccents = listOf(BrandBlue, BrandGreen, BrandSoftRed, BrandOrange, Color(0xFF8B5CF6), BrandGold)

        MathRuleType.entries.forEachIndexed { idx, rule ->
            val accent = ruleAccents[idx % ruleAccents.size]
            val liveExample = when (rule) {
                MathRuleType.COMMUTATIVITY ->
                    "$ruleA × $ruleB = ${ruleA * ruleB}   et   $ruleB × $ruleA = ${ruleB * ruleA}"
                MathRuleType.MULTIPLY_BY_ONE ->
                    "$ruleA × 1 = $ruleA   et   1 × $ruleA = $ruleA"
                MathRuleType.MULTIPLY_BY_ZERO ->
                    "$ruleA × 0 = 0   et   0 × $ruleA = 0"
                MathRuleType.ASSOCIATIVITY -> {
                    val left = (ruleA * ruleB) * ruleC
                    val right = ruleA * (ruleB * ruleC)
                    "($ruleA × $ruleB) × $ruleC = ${ruleA * ruleB} × $ruleC = $left\n$ruleA × ($ruleB × $ruleC) = $ruleA × ${ruleB * ruleC} = $right"
                }
                MathRuleType.DISTRIBUTIVITY -> {
                    val sumBC = ruleB + ruleC
                    val part1 = ruleA * ruleB
                    val part2 = ruleA * ruleC
                    val total = ruleA * sumBC
                    "$ruleA × ($ruleB + $ruleC) = $ruleA × $sumBC = $total\n($ruleA × $ruleB) + ($ruleA × $ruleC) = $part1 + $part2 = ${part1 + part2}"
                }
                MathRuleType.POWERS_OF_TEN ->
                    "$ruleA × 10 = ${MathEngine.formatFrenchNumber(ruleA * 10)}\n$ruleA × 100 = ${MathEngine.formatFrenchNumber(ruleA * 100)}\n$ruleA × 1\u00A0000 = ${MathEngine.formatFrenchNumber(ruleA * 1000)}"
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rule.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = rule.shortFormula,
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = rule.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = liveExample,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallRuleStepper(
    name: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$name = $value",
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(
                onClick = { onChange(value - 1) },
                enabled = value > minValue,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Diminuer $name", modifier = Modifier.size(18.dp))
            }
            FilledTonalIconButton(
                onClick = { onChange(value + 1) },
                enabled = value < maxValue,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Augmenter $name", modifier = Modifier.size(18.dp))
            }
        }
    }
}
