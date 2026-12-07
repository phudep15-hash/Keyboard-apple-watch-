package com.example.ui.keyboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.keyboard.VietnameseTelexEngine
import com.example.keyboard.VoiceDictationController
import com.example.keyboard.VoiceLanguageOption
import com.example.ui.theme.WatchAccentBlue
import com.example.ui.theme.WatchAccentCyan
import com.example.ui.theme.WatchAccentGreen
import com.example.ui.theme.WatchAccentRed
import com.example.ui.theme.WatchBlack
import com.example.ui.theme.WatchBorderSubtle
import com.example.ui.theme.WatchDeepSurface
import com.example.ui.theme.WatchKeyAction
import com.example.ui.theme.WatchKeySurface
import com.example.ui.theme.WatchMutedText
import com.example.ui.theme.WatchSecondaryText
import com.example.ui.theme.WatchWhite

@Composable
fun VoiceModePanel(
    voiceController: VoiceDictationController,
    onLanguageChange: (VoiceLanguageOption) -> Unit,
    onRequestMicPermission: () -> Unit,
    onCommitVoiceText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by voiceController.state.collectAsStateWithLifecycle()
    var showInlineCorrectionKeyboard by remember { mutableStateOf(false) }
    var inlineShift by remember { mutableStateOf(false) }

    val micScale by animateFloatAsState(
        targetValue = if (state.isListening) 1.06f + state.rmsLevel * 0.14f else 1f,
        label = "micPulse"
    )
    val micBg by animateColorAsState(
        targetValue = if (state.isListening) WatchAccentRed else WatchAccentGreen,
        label = "micColor"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchBlack)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Language switcher row: Bilingual (VI + EN) | Vietnamese | English
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VoiceLanguageOption.entries.forEach { option ->
                val selected = state.languageOption == option
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) WatchWhite else WatchKeySurface)
                        .clickable {
                            voiceController.setLanguageOption(option)
                            onLanguageChange(option)
                        }
                        .padding(vertical = 5.dp)
                        .testTag("voice_lang_${option.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        color = if (selected) WatchBlack else WatchSecondaryText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Editable Correction Box ("có chỗ sửa chữ lại")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(WatchDeepSurface)
                .border(1.dp, WatchBorderSubtle, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Vùng sửa chữ (Việt / Anh)",
                    color = WatchSecondaryText,
                    style = MaterialTheme.typography.labelSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (showInlineCorrectionKeyboard) "Ẩn phím" else "Sửa chữ ✎",
                        color = WatchAccentCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showInlineCorrectionKeyboard = !showInlineCorrectionKeyboard }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("voice_toggle_edit_keyboard")
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            val displayText = buildString {
                append(state.editableDraft)
                if (state.partialText.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append(state.partialText)
                }
            }

            if (displayText.isEmpty()) {
                Text(
                    text = state.statusMessage,
                    color = WatchMutedText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = displayText,
                    color = WatchWhite,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("voice_draft_text")
                )
            }

            // Quick word-level & character correction tools
            if (state.editableDraft.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallEditChip("⌫ 1 ký tự") {
                        if (state.editableDraft.isNotEmpty()) {
                            voiceController.updateDraft(state.editableDraft.dropLast(1))
                        }
                    }
                    SmallEditChip("Xóa từ cuối") {
                        voiceController.removeLastWordFromDraft()
                    }
                    SmallEditChip("Viết hoa đầu") {
                        val updated = state.editableDraft.replaceFirstChar { it.uppercaseChar() }
                        voiceController.updateDraft(updated)
                    }
                    SmallEditChip("Xóa hết") {
                        voiceController.clearDraft()
                    }
                }
            }
        }

        if (showInlineCorrectionKeyboard) {
            // Compact inline Telex editor right inside Mic mode so user can edit every character in any app!
            InlineCorrectionPad(
                isShiftOn = inlineShift,
                onToggleShift = { inlineShift = !inlineShift },
                onChar = { ch ->
                    val current = state.editableDraft
                    val lastSpace = current.lastIndexOf(' ')
                    val prefix = if (lastSpace >= 0) current.substring(0, lastSpace + 1) else ""
                    val currentWord = if (lastSpace >= 0) current.substring(lastSpace + 1) else current
                    val transformed = VietnameseTelexEngine.applyTelexKey(currentWord, ch)
                    voiceController.updateDraft(prefix + transformed)
                    if (inlineShift) inlineShift = false
                },
                onSpace = { voiceController.updateDraft(state.editableDraft + " ") },
                onBackspace = {
                    if (state.editableDraft.isNotEmpty()) {
                        voiceController.updateDraft(state.editableDraft.dropLast(1))
                    }
                }
            )
        } else {
            // Mic button + Insert / Clear controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Clear draft button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(WatchKeyAction)
                        .border(0.6.dp, WatchBorderSubtle, CircleShape)
                        .clickable(enabled = state.editableDraft.isNotEmpty()) {
                            voiceController.clearDraft()
                        }
                        .testTag("voice_clear_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Xóa bản nháp",
                        tint = if (state.editableDraft.isNotEmpty()) WatchWhite else WatchMutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Main Apple-Watch style Mic button or Permission prompt
                if (!state.hasMicPermission) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(WatchAccentBlue)
                            .clickable { onRequestMicPermission() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("voice_request_permission_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Cấp quyền Micro",
                                tint = WatchWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cấp quyền Mic",
                                color = WatchWhite,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .scale(micScale)
                            .clip(CircleShape)
                            .background(micBg)
                            .border(2.dp, WatchWhite.copy(alpha = 0.8f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = WatchWhite)
                            ) { voiceController.toggleListening() }
                            .testTag("voice_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (state.isListening) "Dừng nói" else "Bắt đầu nói",
                            tint = WatchBlack,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Commit corrected text into target app
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (state.editableDraft.isNotBlank()) WatchWhite else WatchKeyAction
                        )
                        .clickable(enabled = state.editableDraft.isNotBlank()) {
                            val toCommit = state.editableDraft.trim() + " "
                            onCommitVoiceText(toCommit)
                            voiceController.clearDraft()
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("voice_commit_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Chèn văn bản",
                            tint = if (state.editableDraft.isNotBlank()) WatchBlack else WatchMutedText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Chèn",
                            color = if (state.editableDraft.isNotBlank()) WatchBlack else WatchMutedText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallEditChip(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(WatchKeySurface)
            .border(0.5.dp, WatchBorderSubtle, RoundedCornerShape(7.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = WatchWhite,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun InlineCorrectionPad(
    isShiftOn: Boolean,
    onToggleShift: () -> Unit,
    onChar: (Char) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        rows.forEachIndexed { idx, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (idx == 2) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isShiftOn) WatchWhite else WatchKeyAction)
                            .clickable { onToggleShift() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⇧",
                            color = if (isShiftOn) WatchBlack else WatchWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                row.forEach { raw ->
                    val label = if (isShiftOn) raw.uppercase() else raw
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(WatchKeySurface)
                            .clickable { onChar(label.first()) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = WatchWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (idx == 2) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(WatchKeyAction)
                            .clickable { onBackspace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Xóa",
                            tint = WatchWhite,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(WatchKeySurface)
                    .clickable { onSpace() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Dấu cách (Telex)",
                    color = WatchSecondaryText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
