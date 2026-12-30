package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.domain.MathEngine
import com.example.ui.components.SectionBannerTitle
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange

@Composable
fun TablesScreen(
    onVisualizePair: (Int, Int) -> Unit,
    onPracticeTable: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTable by remember { mutableIntStateOf(2) }
    var extendedTo20 by remember { mutableStateOf(false) }
    var hideResults by remember { mutableStateOf(false) }
    var revealedMultipliers by remember { mutableStateOf(setOf<Int>()) }

    val maxTable = if (extendedTo20) 20 else 12
    val maxMultiplier = if (extendedTo20) 20 else 12
    val availableTables = remember(maxTable) { (0..maxTable).toList() }
    val rows = remember(selectedTable, maxMultiplier) {
        MathEngine.generateTableRows(selectedTable, maxMultiplier)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionBannerTitle(
                    title = "Tables de multiplication",
                    subtitle = "Consulte les tables de 1 à 12 ou étends jusqu'à 20.",
                    icon = Icons.Filled.GridView,
                    accentColor = BrandBlue
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Étendre jusqu'à 20",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (extendedTo20) "Tables et multiplicateurs de 0 à 20" else "Tables classiques de 0 à 12",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = extendedTo20,
                                onCheckedChange = { checked ->
                                    extendedTo20 = checked
                                    if (!checked && selectedTable > 12) {
                                        selectedTable = 12
                                    }
                                    revealedMultipliers = emptySet()
                                },
                                modifier = Modifier.testTag("switch_extend_20")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    hideResults = !hideResults
                                    revealedMultipliers = emptySet()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_toggle_hide_results")
                            ) {
                                Icon(
                                    imageVector = if (hideResults) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (hideResults) "Afficher les résultats" else "Masquer les résultats",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(availableTables) { tableNum ->
                        FilterChip(
                            selected = selectedTable == tableNum,
                            onClick = {
                                selectedTable = tableNum
                                revealedMultipliers = emptySet()
                            },
                            label = {
                                Text(
                                    text = "Table $tableNum",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chip_table_$tableNum")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Table de $selectedTable",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (hideResults) {
                            Text(
                                text = "Touche une ligne pour vérifier ta réponse !",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandOrange
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { onPracticeTable(selectedTable) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("btn_practice_selected_table")
                    ) {
                        Text(text = "S'entraîner")
                    }
                }
            }

            items(rows, key = { (multiplier, _) -> "$selectedTable-$multiplier" }) { (multiplier, product) ->
                val isVisible = !hideResults || (multiplier in revealedMultipliers)
                TableEquationRow(
                    table = selectedTable,
                    multiplier = multiplier,
                    product = product,
                    resultVisible = isVisible,
                    onToggleReveal = {
                        if (hideResults) {
                            revealedMultipliers = if (multiplier in revealedMultipliers) {
                                revealedMultipliers - multiplier
                            } else {
                                revealedMultipliers + multiplier
                            }
                        }
                    },
                    onVisualize = { onVisualizePair(selectedTable, multiplier) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TableEquationRow(
    table: Int,
    multiplier: Int,
    product: Int,
    resultVisible: Boolean,
    onToggleReveal: () -> Unit,
    onVisualize: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggleReveal() }
            .testTag("table_row_${table}_$multiplier")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$table × $multiplier =",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                AnimatedContent(targetState = resultVisible, label = "reveal_product") { shown ->
                    if (shown) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = MathEngine.formatFrenchNumber(product),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = " ? ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (table <= 12 && multiplier <= 12) {
                IconButton(
                    onClick = onVisualize,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_visualize_${table}_$multiplier")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Visualiser $table fois $multiplier",
                        tint = BrandGreen
                    )
                }
            }
        }
    }
}
