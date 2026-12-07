package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.omr.OmrUiState
import com.example.omr.ScanUiState
import com.example.ui.theme.LocalOmrSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanSheetScreen(
    state: OmrUiState,
    onCaptureCameraClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onClearImageClick: () -> Unit,
    onOpenAnswerKeyClick: () -> Unit,
    onTotalQuestionsChange: (Int) -> Unit,
    onNegativeMarkingChange: (Double) -> Unit,
    onScanClick: () -> Unit,
    onViewResultClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalOmrSemanticColors.current
    val isScanning = state.scanState is ScanUiState.Scanning
    val keyCount = state.parsedAnswerKey.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner with subtle OMR bubble pattern drawn via Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                semanticColors.heroBannerStart,
                                semanticColors.heroBannerEnd
                            )
                        )
                    )
            ) {
                val accentColor = semanticColors.scannerAccent
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cols = 4
                    val rows = 3
                    val radius = 10.dp.toPx()
                    val startX = size.width - 132.dp.toPx()
                    val startY = 20.dp.toPx()
                    val gapX = 30.dp.toPx()
                    val gapY = 28.dp.toPx()
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val center = Offset(startX + c * gapX, startY + r * gapY)
                            val isFilled = (r == 0 && c == 1) || (r == 1 && c == 2) || (r == 2 && c == 0)
                            if (isFilled) {
                                drawCircle(
                                    color = accentColor.copy(alpha = 0.28f),
                                    radius = radius,
                                    center = center
                                )
                            } else {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.14f),
                                    radius = radius,
                                    center = center,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = null,
                                tint = semanticColors.scannerAccent,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.hero_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }

            // Answer Key Status Pill Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("answer_key_status_card")
                    .clickable(enabled = !isScanning, onClick = onOpenAnswerKeyClick),
                colors = CardDefaults.cardColors(
                    containerColor = if (keyCount > 0) {
                        semanticColors.correctContainer.copy(alpha = 0.55f)
                    } else {
                        semanticColors.leftContainer.copy(alpha = 0.65f)
                    }
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (keyCount > 0) Icons.Filled.Key else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (keyCount > 0) semanticColors.onCorrectContainer else semanticColors.onLeftContainer
                        )
                        Column {
                            Text(
                                text = if (keyCount > 0) {
                                    stringResource(R.string.label_answer_key_status_ready, keyCount, state.totalQuestions)
                                } else {
                                    stringResource(R.string.label_answer_key_status_empty)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (keyCount > 0) semanticColors.onCorrectContainer else semanticColors.onLeftContainer
                            )
                            Text(
                                text = if (keyCount > 0) "Tap to edit Answer Key" else "Required to calculate marks & wrong questions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = (if (keyCount > 0) semanticColors.onCorrectContainer else semanticColors.onLeftContainer).copy(alpha = 0.8f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (keyCount > 0) semanticColors.onCorrectContainer else semanticColors.onLeftContainer
                    )
                }
            }

            // OMR Sheet Photo Picker & Preview Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.selectedImageUri == null) {
                        EmptySheetPlaceholder()
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    MaterialTheme.shapes.medium
                                )
                        ) {
                            AsyncImage(
                                model = state.selectedImageUri,
                                contentDescription = stringResource(R.string.cd_omr_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (isScanning) {
                                ScanningBeamOverlay()
                            } else {
                                IconButton(
                                    onClick = onClearImageClick,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .minimumInteractiveComponentSize()
                                        .background(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                            CircleShape
                                        )
                                        .testTag("clear_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_clear_photo),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onCaptureCameraClick,
                            enabled = !isScanning,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("camera_capture_button"),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(R.string.btn_camera_capture))
                        }

                        FilledTonalButton(
                            onClick = onPickGalleryClick,
                            enabled = !isScanning,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("gallery_pick_button"),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(R.string.btn_gallery_pick))
                        }
                    }
                }
            }

            // Exam Configuration Card (Total Questions & Negative Marking)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_question_count),
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(25, 50, 75, 100).forEach { count ->
                            FilterChip(
                                selected = state.totalQuestions == count,
                                onClick = { onTotalQuestionsChange(count) },
                                enabled = !isScanning,
                                label = { Text("$count Qs") },
                                modifier = Modifier.testTag("qcount_chip_$count")
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.label_negative_marking),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val penaltyOptions = listOf(0.0 to "None", 0.25 to "-0.25", 0.33 to "-0.33", 1.0 to "-1")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        penaltyOptions.forEach { (value, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(state.negativePerWrong - value) < 0.01,
                                onClick = { onNegativeMarkingChange(value) },
                                enabled = !isScanning,
                                label = { Text(label) },
                                modifier = Modifier.testTag("penalty_chip_${label.replace(".", "_")}")
                            )
                        }
                    }
                }
            }

            // Error Feedback Banner
            AnimatedVisibility(visible = state.scanState is ScanUiState.Error) {
                val errMsg = (state.scanState as? ScanUiState.Error)?.message.orEmpty()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Result Banner if already scanned
            AnimatedVisibility(visible = state.scanState is ScanUiState.Scanned && state.gradeResult != null) {
                val res = state.gradeResult
                if (res != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onViewResultClick),
                        colors = CardDefaults.cardColors(containerColor = semanticColors.correctContainer),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = semanticColors.onCorrectContainer
                                )
                                Column {
                                    Text(
                                        text = "Scan Complete • Marks: ${res.formatMarksValue(res.marksObtained)} / ${res.formatMarksValue(res.maxMarks)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = semanticColors.onCorrectContainer
                                    )
                                    Text(
                                        text = "Tap to view full report & Galat Questions",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = semanticColors.onCorrectContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = semanticColors.onCorrectContainer
                            )
                        }
                    }
                }
            }

            // Primary Scan CTA
            Button(
                onClick = onScanClick,
                enabled = state.selectedImageUri != null && !isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("scan_omr_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.btn_scanning_progress),
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = if (state.scanState is ScanUiState.Error) Icons.Filled.Refresh else Icons.Filled.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.scanState is ScanUiState.Error) {
                            stringResource(R.string.btn_retry_scan)
                        } else {
                            stringResource(R.string.btn_scan_and_grade)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EmptySheetPlaceholder() {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.medium
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val stepX = size.width / 5f
                val stepY = size.height / 4f
                val r = 6.dp.toPx()
                for (row in 1..3) {
                    for (col in 1..4) {
                        val center = Offset(col * stepX, row * stepY)
                        val filled = (row == 1 && col == 2) || (row == 2 && col == 4) || (row == 3 && col == 1)
                        if (filled) {
                            drawCircle(color = primaryColor, radius = r, center = center)
                        } else {
                            drawCircle(
                                color = outlineColor,
                                radius = r,
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.empty_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_sheet_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ScanningBeamOverlay() {
    val semanticColors = LocalOmrSemanticColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "scan_beam")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val y = size.height * progress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        semanticColors.scannerAccent,
                        Color.Transparent
                    )
                ),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 4.dp.toPx()
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(R.string.btn_scanning_progress),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
