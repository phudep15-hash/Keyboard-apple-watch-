package com.example.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.keyboard.DrawGranularity
import com.example.keyboard.HandwritingEngine
import com.example.keyboard.HandwritingModelState
import com.example.keyboard.InkPoint
import com.example.keyboard.VietnameseTelexEngine
import com.example.ui.theme.WatchAccentBlue
import com.example.ui.theme.WatchAccentCyan
import com.example.ui.theme.WatchAccentGreen
import com.example.ui.theme.WatchBlack
import com.example.ui.theme.WatchBorderSubtle
import com.example.ui.theme.WatchDeepSurface
import com.example.ui.theme.WatchKeyAction
import com.example.ui.theme.WatchKeySurface
import com.example.ui.theme.WatchMutedText
import com.example.ui.theme.WatchSecondaryText
import com.example.ui.theme.WatchWhite
import kotlinx.coroutines.delay

private val quickVietnameseMarks = listOf("´", "`", "̉", "˜", ".", "^", "˘", "đ")

@Composable
fun DrawModePanel(
    handwritingEngine: HandwritingEngine,
    granularity: DrawGranularity,
    preContextWord: String,
    onToggleGranularity: (DrawGranularity) -> Unit,
    onCommitHandwriting: (String, Boolean) -> Unit,
    onApplyQuickMark: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modelState by handwritingEngine.modelState.collectAsStateWithLifecycle()
    val completedStrokes = remember { mutableStateListOf<List<InkPoint>>() }
    var activeStroke by remember { mutableStateOf<List<InkPoint>>(emptyList()) }
    var candidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(300, 140)) }
    var strokeEpoch by remember { mutableStateOf(0) }

    // Recognize smoothly after a brief pause once user lifts finger
    LaunchedEffect(strokeEpoch, granularity) {
        if (completedStrokes.isEmpty()) {
            candidates = emptyList()
            return@LaunchedEffect
        }
        delay(320L)
        handwritingEngine.recognize(
            strokes = completedStrokes.toList(),
            canvasWidth = canvasSize.width.toFloat(),
            canvasHeight = canvasSize.height.toFloat(),
            granularity = granularity,
            preContext = preContextWord
        ) { results ->
            candidates = results
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchBlack)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Top header: Word / Letter toggle + ML Kit Vietnamese status
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(WatchKeySurface)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DrawGranularity.entries.forEach { option ->
                    val selected = granularity == option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) WatchWhite else WatchKeySurface)
                            .clickable { onToggleGranularity(option) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("draw_granularity_${option.name.lowercase()}")
                    ) {
                        Text(
                            text = option.label,
                            color = if (selected) WatchBlack else WatchSecondaryText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val (dotColor, statusText) = when (modelState) {
                    is HandwritingModelState.Ready -> WatchAccentGreen to "VI sẵn sàng"
                    is HandwritingModelState.Downloading -> WatchAccentCyan to "Đang tải VI…"
                    is HandwritingModelState.Checking -> WatchSecondaryText to "Kiểm tra…"
                    is HandwritingModelState.Fallback -> WatchAccentCyan to "Nét nhanh"
                }
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = statusText,
                    color = WatchSecondaryText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // Candidate prediction strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (candidates.isEmpty()) {
                Text(
                    text = if (granularity == DrawGranularity.WORD) {
                        "Vẽ nguyên chữ có dấu tiếng Việt lên khung đen…"
                    } else {
                        "Vẽ từng chữ cái lên khung đen…"
                    },
                    color = WatchMutedText,
                    style = MaterialTheme.typography.labelSmall
                )
            } else {
                candidates.forEachIndexed { idx, word ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (idx == 0) WatchAccentBlue else WatchKeyAction)
                            .border(
                                0.6.dp,
                                if (idx == 0) WatchAccentCyan else WatchBorderSubtle,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable {
                                val appendSpace = granularity == DrawGranularity.WORD
                                onCommitHandwriting(word, appendSpace)
                                completedStrokes.clear()
                                activeStroke = emptyList()
                                candidates = emptyList()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("draw_candidate_$idx")
                    ) {
                        Text(
                            text = word,
                            color = WatchWhite,
                            fontSize = 13.sp,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // OLED Handwriting Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(WatchDeepSurface)
                .border(1.dp, WatchBorderSubtle, RoundedCornerShape(14.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val now = System.currentTimeMillis()
                            activeStroke = listOf(InkPoint(offset.x, offset.y, now))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val now = System.currentTimeMillis()
                            activeStroke = activeStroke + InkPoint(
                                change.position.x,
                                change.position.y,
                                now
                            )
                        },
                        onDragEnd = {
                            if (activeStroke.isNotEmpty()) {
                                completedStrokes.add(activeStroke)
                                activeStroke = emptyList()
                                strokeEpoch++
                            }
                        },
                        onDragCancel = {
                            activeStroke = emptyList()
                        }
                    )
                }
                .testTag("draw_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle baseline guide for Vietnamese diacritics above/below
                val baselineY = size.height * 0.70f
                val toplineY = size.height * 0.30f
                drawLine(
                    color = WatchBorderSubtle.copy(alpha = 0.45f),
                    start = Offset(12f, toplineY),
                    end = Offset(size.width - 12f, toplineY),
                    strokeWidth = 1f
                )
                drawLine(
                    color = WatchBorderSubtle.copy(alpha = 0.75f),
                    start = Offset(12f, baselineY),
                    end = Offset(size.width - 12f, baselineY),
                    strokeWidth = 1.5f
                )

                val allStrokes = completedStrokes + listOfNotNull(activeStroke.takeIf { it.isNotEmpty() })
                allStrokes.forEach { stroke ->
                    if (stroke.size == 1) {
                        drawCircle(
                            color = WatchWhite,
                            radius = 3.5f,
                            center = Offset(stroke[0].x, stroke[0].y)
                        )
                    } else if (stroke.size > 1) {
                        val path = Path().apply {
                            moveTo(stroke.first().x, stroke.first().y)
                            for (i in 1 until stroke.size) {
                                lineTo(stroke[i].x, stroke[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = WatchWhite,
                            style = Stroke(
                                width = 6.5f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }

        // Quick Vietnamese diacritic bar + actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            quickVietnameseMarks.forEach { mark ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(WatchKeySurface)
                        .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(7.dp))
                        .clickable { onApplyQuickMark(mark) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = mark,
                        color = WatchWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bottom control row for Draw mode
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DrawActionChip(
                onClick = {
                    if (completedStrokes.isNotEmpty()) {
                        completedStrokes.removeAt(completedStrokes.lastIndex)
                        strokeEpoch++
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hoàn tác nét",
                    tint = WatchWhite,
                    modifier = Modifier.size(16.dp)
                )
            }

            DrawActionChip(
                onClick = {
                    completedStrokes.clear()
                    activeStroke = emptyList()
                    candidates = emptyList()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("draw_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Xóa bảng vẽ",
                    tint = WatchWhite,
                    modifier = Modifier.size(16.dp)
                )
            }

            DrawActionChip(
                onClick = onSpace,
                modifier = Modifier.weight(1.4f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SpaceBar,
                    contentDescription = "Dấu cách",
                    tint = WatchWhite,
                    modifier = Modifier.size(16.dp)
                )
            }

            DrawActionChip(
                onClick = onBackspace,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Xóa chữ",
                    tint = WatchWhite,
                    modifier = Modifier.size(16.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (candidates.isNotEmpty()) WatchAccentGreen else WatchKeyAction)
                    .clickable(enabled = candidates.isNotEmpty()) {
                        val top = candidates.firstOrNull() ?: return@clickable
                        val appendSpace = granularity == DrawGranularity.WORD
                        onCommitHandwriting(top, appendSpace)
                        completedStrokes.clear()
                        activeStroke = emptyList()
                        candidates = emptyList()
                    }
                    .testTag("draw_commit_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Chèn chữ vừa vẽ",
                        tint = if (candidates.isNotEmpty()) WatchBlack else WatchSecondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Chèn",
                        color = if (candidates.isNotEmpty()) WatchBlack else WatchSecondaryText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawActionChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(WatchKeyAction)
            .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(9.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = WatchWhite)
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
