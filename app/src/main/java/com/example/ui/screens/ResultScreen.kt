package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.omr.GradedQuestion
import com.example.omr.MarkedBubble
import com.example.omr.OmrGradeResult
import com.example.omr.QuestionResultStatus
import com.example.ui.theme.LocalOmrSemanticColors

enum class ResultFilter {
    ALL,
    WRONG,
    CORRECT,
    LEFT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    result: OmrGradeResult?,
    sheetNotes: String,
    onOverrideBubble: (Int, MarkedBubble) -> Unit,
    onCopyResult: (String) -> Unit,
    onShareResult: (String) -> Unit,
    onGoToScanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalOmrSemanticColors.current

    if (result == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Filled.Assessment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(20.dp)
                            .size(40.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.result_empty_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.result_empty_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onGoToScanClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("go_to_scan_button")
                ) {
                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_go_to_scan))
                }
            }
        }
        return
    }

    var activeFilter by remember { mutableStateOf(ResultFilter.ALL) }
    val filteredItems = remember(result.items, activeFilter) {
        when (activeFilter) {
            ResultFilter.ALL -> result.items
            ResultFilter.WRONG -> result.items.filter { it.status == QuestionResultStatus.WRONG }
            ResultFilter.CORRECT -> result.items.filter { it.status == QuestionResultStatus.CORRECT }
            ResultFilter.LEFT -> result.items.filter { it.status == QuestionResultStatus.LEFT }
        }
    }
    val formattedSummary = remember(result) { result.formatSummaryText() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Marks Hero Scorecard
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    semanticColors.heroBannerStart,
                                    semanticColors.heroBannerEnd
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "MARKS OBTAINED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "${result.formatMarksValue(result.marksObtained)} / ${result.formatMarksValue(result.maxMarks)}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White
                                )
                            }
                            val pct = if (result.maxMarks > 0) {
                                ((result.marksObtained / result.maxMarks) * 100.0).coerceAtLeast(0.0).toInt()
                            } else 0
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semanticColors.scannerAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPill(
                                label = "Correct",
                                value = result.correctCount.toString(),
                                containerColor = semanticColors.correctContainer,
                                contentColor = semanticColors.onCorrectContainer,
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "Wrong",
                                value = result.wrongCount.toString(),
                                containerColor = semanticColors.wrongContainer,
                                contentColor = semanticColors.onWrongContainer,
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "Left",
                                value = result.leftCount.toString(),
                                containerColor = semanticColors.leftContainer,
                                contentColor = semanticColors.onLeftContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Exact Requested Formatted Result Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("formatted_summary_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_formatted_report),
                            style = MaterialTheme.typography.titleMedium
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = formattedSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .testTag("formatted_summary_text")
                            )
                        }

                        if (sheetNotes.isNotBlank()) {
                            Text(
                                text = "Scanner Note: $sheetNotes",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onCopyResult(formattedSummary) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_result_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.btn_copy_result))
                            }
                            FilledTonalButton(
                                onClick = { onShareResult(formattedSummary) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_result_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.btn_share_result))
                            }
                        }
                    }
                }
            }

            // Filter Chips + Review Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.label_review_breakdown),
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = activeFilter == ResultFilter.ALL,
                            onClick = { activeFilter = ResultFilter.ALL },
                            label = { Text("${stringResource(R.string.filter_all)} (${result.totalQuestions})") }
                        )
                        FilterChip(
                            selected = activeFilter == ResultFilter.WRONG,
                            onClick = { activeFilter = ResultFilter.WRONG },
                            label = { Text("${stringResource(R.string.filter_wrong)} (${result.wrongCount})") }
                        )
                        FilterChip(
                            selected = activeFilter == ResultFilter.CORRECT,
                            onClick = { activeFilter = ResultFilter.CORRECT },
                            label = { Text("${stringResource(R.string.filter_correct)} (${result.correctCount})") }
                        )
                        FilterChip(
                            selected = activeFilter == ResultFilter.LEFT,
                            onClick = { activeFilter = ResultFilter.LEFT },
                            label = { Text("${stringResource(R.string.filter_left)} (${result.leftCount})") }
                        )
                    }
                }
            }

            items(filteredItems, key = { it.number }) { item ->
                GradedQuestionRow(
                    item = item,
                    onOverrideBubble = { bubble -> onOverrideBubble(item.number, bubble) }
                )
            }

            item {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = MaterialTheme.shapes.small
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun GradedQuestionRow(
    item: GradedQuestion,
    onOverrideBubble: (MarkedBubble) -> Unit
) {
    val semanticColors = LocalOmrSemanticColors.current
    val (badgeText, badgeBg, badgeFg) = when (item.status) {
        QuestionResultStatus.CORRECT -> Triple(
            stringResource(R.string.status_correct),
            semanticColors.correctContainer,
            semanticColors.onCorrectContainer
        )
        QuestionResultStatus.WRONG -> Triple(
            stringResource(R.string.status_wrong),
            semanticColors.wrongContainer,
            semanticColors.onWrongContainer
        )
        QuestionResultStatus.LEFT -> Triple(
            stringResource(R.string.status_left),
            semanticColors.leftContainer,
            semanticColors.onLeftContainer
        )
        QuestionResultStatus.NO_KEY -> Triple(
            stringResource(R.string.status_no_key),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.small
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Q${item.number.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Key: ${item.correctAnswer?.label ?: "—"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.marked == MarkedBubble.MULTIPLE) {
                        Text(
                            text = "(Multi-marked)",
                            style = MaterialTheme.typography.labelSmall,
                            color = semanticColors.wrong
                        )
                    }
                }

                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    MarkedBubble.A,
                    MarkedBubble.B,
                    MarkedBubble.C,
                    MarkedBubble.D,
                    MarkedBubble.NONE
                ).forEach { bubble ->
                    val isSelected = item.marked == bubble
                    val isKey = item.correctAnswer?.label == bubble.label
                    val bgColor = when {
                        isSelected && item.status == QuestionResultStatus.CORRECT -> semanticColors.correct
                        isSelected && item.status == QuestionResultStatus.WRONG -> semanticColors.wrong
                        isSelected && item.status == QuestionResultStatus.LEFT -> semanticColors.left
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val borderColor = when {
                        isKey && !isSelected -> semanticColors.correct
                        isSelected -> bgColor
                        else -> MaterialTheme.colorScheme.outline
                    }
                    val textColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .weight(if (bubble == MarkedBubble.NONE) 1.3f else 1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(width = if (isKey) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(10.dp))
                            .clickable { onOverrideBubble(bubble) }
                            .testTag("review_q${item.number}_${bubble.label}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (bubble == MarkedBubble.NONE) "LEFT" else bubble.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}
