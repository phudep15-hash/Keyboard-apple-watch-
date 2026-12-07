package com.example.ui.keyboard

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.keyboard.DrawGranularity
import com.example.keyboard.HandwritingEngine
import com.example.keyboard.KeyboardBridge
import com.example.keyboard.VietnameseTelexEngine
import com.example.keyboard.VoiceDictationController
import com.example.keyboard.WatchInputMode
import com.example.keyboard.WatchKeyboardPrefs
import com.example.keyboard.WatchPreferencesRepository
import com.example.ui.theme.WatchAccentBlue
import com.example.ui.theme.WatchBlack
import com.example.ui.theme.WatchBorderSubtle
import com.example.ui.theme.WatchKeyAction
import com.example.ui.theme.WatchKeySurface
import com.example.ui.theme.WatchSecondaryText
import com.example.ui.theme.WatchWhite
import kotlinx.coroutines.launch

@Composable
fun WatchKeyboardRoot(
    bridge: KeyboardBridge,
    prefsRepository: WatchPreferencesRepository,
    handwritingEngine: HandwritingEngine,
    voiceController: VoiceDictationController,
    isSystemIme: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by prefsRepository.prefsFlow.collectAsStateWithLifecycle(initialValue = WatchKeyboardPrefs())

    var activeMode by remember(prefs.lastMode) { mutableStateOf(prefs.lastMode) }
    var showStickerPanel by remember { mutableStateOf(false) }
    var isShiftOn by remember { mutableStateOf(false) }
    var isCapsLock by remember { mutableStateOf(false) }
    var composingPreview by remember { mutableStateOf("") }

    fun triggerHaptic() {
        if (!prefs.hapticEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(12L)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun selectMode(newMode: WatchInputMode) {
        triggerHaptic()
        showStickerPanel = false
        if (newMode != WatchInputMode.VOICE) {
            voiceController.stopListening()
        }
        scope.launch { prefsRepository.setLastMode(newMode) }
    }

    fun handleTelexKey(ch: Char) {
        triggerHaptic()
        val isPassword = bridge.isPasswordField()
        if (!prefs.telexEnabled || isPassword) {
            bridge.commitRawText(ch.toString())
            composingPreview = ""
        } else {
            val currentWord = bridge.getWordBeforeCursor()
            val updatedWord = VietnameseTelexEngine.applyTelexKey(currentWord, ch)
            if (updatedWord != currentWord + ch && currentWord.isNotEmpty()) {
                bridge.deleteBackspace(currentWord.length)
                bridge.commitRawText(updatedWord)
            } else {
                bridge.commitRawText(updatedWord.takeLast(1))
            }
            composingPreview = updatedWord
        }
        if (isShiftOn && !isCapsLock) {
            isShiftOn = false
        }
    }

    fun handleDirectText(text: String) {
        triggerHaptic()
        bridge.commitRawText(text)
        composingPreview = ""
        if (isShiftOn && !isCapsLock) {
            isShiftOn = false
        }
    }

    fun handleBackspace() {
        triggerHaptic()
        bridge.deleteBackspace(1)
        composingPreview = bridge.getWordBeforeCursor()
    }

    fun handleSpace() {
        triggerHaptic()
        bridge.finishComposing()
        bridge.commitRawText(" ")
        composingPreview = ""
    }

    val currentWordForSuggestions = composingPreview.ifEmpty { bridge.getWordBeforeCursor() }
    val suggestions = remember(currentWordForSuggestions, prefs.telexEnabled) {
        if (bridge.isPasswordField()) emptyList()
        else VietnameseTelexEngine.getSuggestions(currentWordForSuggestions)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchBlack)
            .border(width = 0.8.dp, color = WatchBorderSubtle)
            .then(if (isSystemIme) Modifier.navigationBarsPadding() else Modifier)
            .padding(top = 4.dp, bottom = 4.dp)
    ) {
        // Top watch-compact suggestion strip (shows Vietnamese completions when in Keyboard mode)
        if (!showStickerPanel && activeMode == WatchInputMode.KEYBOARD) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                suggestions.forEachIndexed { idx, suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (idx == 0 && currentWordForSuggestions.isNotEmpty()) WatchKeyAction else WatchKeySurface)
                            .clickable {
                                triggerHaptic()
                                val current = bridge.getWordBeforeCursor()
                                if (current.isNotEmpty() && !suggestion.contains(' ')) {
                                    bridge.deleteBackspace(current.length)
                                }
                                bridge.commitRawText("$suggestion ")
                                composingPreview = ""
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = suggestion,
                            color = WatchWhite,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Active Surface: Sticker Drawer OR one of the 3 Modes (Draw / Mic / Keyboard)
        if (showStickerPanel) {
            StickerPanel(
                onStickerSelected = { sticker ->
                    triggerHaptic()
                    bridge.sendSticker(sticker)
                },
                onClose = {
                    triggerHaptic()
                    showStickerPanel = false
                }
            )
        } else {
            when (activeMode) {
                WatchInputMode.KEYBOARD -> {
                    CompactKeyboardPanel(
                        telexEnabled = prefs.telexEnabled && !bridge.isPasswordField(),
                        isShiftOn = isShiftOn,
                        isCapsLock = isCapsLock,
                        onToggleShift = {
                            triggerHaptic()
                            when {
                                !isShiftOn && !isCapsLock -> isShiftOn = true
                                isShiftOn && !isCapsLock -> {
                                    isShiftOn = true
                                    isCapsLock = true
                                }
                                else -> {
                                    isShiftOn = false
                                    isCapsLock = false
                                }
                            }
                        },
                        onToggleTelex = {
                            triggerHaptic()
                            scope.launch { prefsRepository.setTelexEnabled(!prefs.telexEnabled) }
                        },
                        onKeyPress = ::handleTelexKey,
                        onDirectChar = ::handleDirectText,
                        onBackspace = ::handleBackspace,
                        onSpace = ::handleSpace,
                        onEnter = {
                            triggerHaptic()
                            bridge.sendEnterAction()
                            composingPreview = ""
                        }
                    )
                }

                WatchInputMode.DRAW -> {
                    DrawModePanel(
                        handwritingEngine = handwritingEngine,
                        granularity = prefs.drawGranularity,
                        preContextWord = bridge.getWordBeforeCursor(),
                        onToggleGranularity = { next ->
                            triggerHaptic()
                            scope.launch { prefsRepository.setDrawGranularity(next) }
                        },
                        onCommitHandwriting = { text, appendSpace ->
                            triggerHaptic()
                            bridge.commitRawText(if (appendSpace) "$text " else text)
                        },
                        onApplyQuickMark = { mark ->
                            triggerHaptic()
                            val currentWord = bridge.getWordBeforeCursor()
                            if (currentWord.isNotEmpty()) {
                                val updated = VietnameseTelexEngine.applyQuickDiacritic(currentWord, mark)
                                if (updated != currentWord) {
                                    bridge.deleteBackspace(currentWord.length)
                                    bridge.commitRawText(updated)
                                }
                            }
                        },
                        onBackspace = ::handleBackspace,
                        onSpace = ::handleSpace
                    )
                }

                WatchInputMode.VOICE -> {
                    VoiceModePanel(
                        voiceController = voiceController,
                        onLanguageChange = { option ->
                            triggerHaptic()
                            scope.launch { prefsRepository.setVoiceLanguage(option) }
                        },
                        onRequestMicPermission = {
                            triggerHaptic()
                            bridge.requestMicPermission()
                        },
                        onCommitVoiceText = { text ->
                            triggerHaptic()
                            bridge.commitRawText(text)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Persistent Compact Bottom Bar:
        // Bottom-Left: Sticker trigger (+ optional Globe IME switch)
        // Bottom-Right: 3-Mode Switcher (Vẽ | Mic | Phím)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Bottom-Left: Sticker button
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showStickerPanel) WatchWhite else WatchKeyAction)
                        .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = WatchWhite)
                        ) {
                            triggerHaptic()
                            showStickerPanel = !showStickerPanel
                        }
                        .padding(horizontal = 9.dp)
                        .testTag("bottom_left_sticker_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEmotions,
                        contentDescription = "Mở Sticker",
                        tint = if (showStickerPanel) WatchBlack else WatchWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sticker",
                        color = if (showStickerPanel) WatchBlack else WatchWhite,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (bridge.canSwitchSystemIme()) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(WatchKeySurface)
                            .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable {
                                triggerHaptic()
                                bridge.switchToNextSystemKeyboard()
                            }
                            .testTag("system_ime_switch_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "Đổi bàn phím hệ thống",
                            tint = WatchSecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bottom-Right: 3-Mode Switcher (1: Vẽ chữ, 2: Mic, 3: Bàn phím)
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WatchKeySurface)
                    .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(2.dp)
                    .testTag("bottom_right_mode_switcher"),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePillButton(
                    selected = !showStickerPanel && activeMode == WatchInputMode.DRAW,
                    icon = Icons.Rounded.Draw,
                    label = "Vẽ",
                    tag = "mode_tab_draw",
                    onClick = { selectMode(WatchInputMode.DRAW) }
                )
                ModePillButton(
                    selected = !showStickerPanel && activeMode == WatchInputMode.VOICE,
                    icon = Icons.Rounded.Mic,
                    label = "Mic",
                    tag = "mode_tab_voice",
                    onClick = { selectMode(WatchInputMode.VOICE) }
                )
                ModePillButton(
                    selected = !showStickerPanel && activeMode == WatchInputMode.KEYBOARD,
                    icon = Icons.Rounded.Keyboard,
                    label = "Phím",
                    tag = "mode_tab_keyboard",
                    onClick = { selectMode(WatchInputMode.KEYBOARD) }
                )
            }
        }
    }
}

@Composable
private fun ModePillButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) WatchAccentBlue else WatchKeySurface)
            .clickable { onClick() }
            .padding(horizontal = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = WatchWhite,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            color = WatchWhite,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
