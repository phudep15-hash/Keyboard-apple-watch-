package com.example.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.keyboard.WatchKeyboardRoot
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

@Composable
fun WatchSimulatorScreen(
    viewModel: WatchSimulatorViewModel,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onRequestMicPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val draftText by viewModel.draftText.collectAsStateWithLifecycle()
    val sentEntries by viewModel.sentEntries.collectAsStateWithLifecycle()
    var systemTestText by remember { mutableStateOf("") }

    val chatListState = rememberLazyListState()
    LaunchedEffect(sentEntries.size) {
        if (sentEntries.isNotEmpty()) {
            chatListState.animateScrollToItem(sentEntries.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = WatchBlack,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(WatchKeySurface)
                                .border(1.dp, WatchAccentCyan.copy(alpha = 0.6f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Watch,
                                contentDescription = stringResource(R.string.app_name),
                                tint = WatchWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.setup_title),
                                color = WatchWhite,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.setup_subtitle),
                                color = WatchSecondaryText,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Apple Watch Interactive Frame ("Màn hình Watch trực tiếp")
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Watch screen bezel
                    Column(
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(WatchBlack)
                            .border(2.5.dp, Color(0xFF3A3A3F), RoundedCornerShape(32.dp))
                            .padding(8.dp)
                    ) {
                        // Watch status top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WatchKey • OLED",
                                color = WatchAccentCyan,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Nền đen • Chữ trắng",
                                    color = WatchMutedText,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (sentEntries.isNotEmpty() || draftText.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Xóa khung thử",
                                        tint = WatchSecondaryText,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { viewModel.clearAllDraftAndChat() }
                                            .testTag("clear_watch_chat_button")
                                    )
                                }
                            }
                        }

                        // Watch message feed + live composing preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(WatchDeepSurface)
                                .border(0.8.dp, WatchBorderSubtle, RoundedCornerShape(16.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            if (sentEntries.isEmpty() && draftText.isEmpty()) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Chế độ: 1. Vẽ chữ • 2. Mic • 3. Bàn phím",
                                        color = WatchSecondaryText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Chạm phím, vẽ, nói hoặc gửi Sticker bên dưới",
                                        color = WatchMutedText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = chatListState,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(sentEntries, key = { it.id }) { entry ->
                                            if (entry.sticker != null) {
                                                val s = entry.sticker
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(WatchKeySurface)
                                                            .border(
                                                                1.dp,
                                                                Color(s.accentColorInt),
                                                                RoundedCornerShape(12.dp)
                                                            )
                                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(text = s.emoji, fontSize = 18.sp)
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = s.label,
                                                            color = WatchWhite,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            } else if (!entry.text.isNullOrEmpty()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    Text(
                                                        text = entry.text,
                                                        color = WatchWhite,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(WatchAccentBlue)
                                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Current draft composing bar inside Watch display
                                    if (draftText.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(WatchKeySurface)
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "$draftText|",
                                                color = WatchWhite,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("watch_draft_preview")
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Gửi tin nhắn thử",
                                                tint = WatchAccentCyan,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { viewModel.sendCurrentDraft() }
                                                    .testTag("watch_send_draft_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Actual shared WatchKeyboardRoot anchored neatly at bottom of Watch screen
                        WatchKeyboardRoot(
                            bridge = viewModel.simulatorBridge,
                            prefsRepository = viewModel.prefsRepository,
                            handwritingEngine = viewModel.handwritingEngine,
                            voiceController = viewModel.voiceController,
                            isSystemIme = false
                        )
                    }

                    // Subtle Apple Watch Digital Crown visual accent on the right side
                    Column(
                        modifier = Modifier.padding(start = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF48484A))
                        )
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF3A3A3C))
                        )
                    }
                }

                // System-Wide Activation Card (works in ALL apps on Android 7+)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(WatchDeepSurface)
                        .border(1.dp, WatchBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dùng cho tất cả app (Android 7+)",
                            color = WatchWhite,
                            style = MaterialTheme.typography.titleMedium
                        )
                        val badgeColor = when {
                            imeStatus.isImeSelected -> WatchAccentGreen
                            imeStatus.isImeEnabled -> WatchAccentBlue
                            else -> WatchSecondaryText
                        }
                        val badgeLabel = when {
                            imeStatus.isImeSelected -> stringResource(R.string.ime_active_badge)
                            imeStatus.isImeEnabled -> stringResource(R.string.ime_enabled_badge)
                            else -> stringResource(R.string.ime_disabled_badge)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(WatchKeySurface)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = badgeLabel,
                                color = WatchWhite,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenImeSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WatchWhite,
                                contentColor = WatchBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("enable_ime_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "1. Bật bàn phím",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onShowImePicker,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = WatchKeySurface,
                                contentColor = WatchWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_ime_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Keyboard,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "2. Chọn WatchKey",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Microphone Permission Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WatchKeySurface)
                            .clickable(enabled = !imeStatus.hasMicPermission) {
                                onRequestMicPermission()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("mic_permission_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (imeStatus.hasMicPermission) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Mic
                                },
                                contentDescription = null,
                                tint = if (imeStatus.hasMicPermission) WatchAccentGreen else WatchAccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (imeStatus.hasMicPermission) {
                                    stringResource(R.string.mic_permission_granted)
                                } else {
                                    stringResource(R.string.btn_grant_mic)
                                },
                                color = WatchWhite,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (!imeStatus.hasMicPermission) {
                            Text(
                                text = "Cấp ngay",
                                color = WatchAccentCyan,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Preferences: Telex + Haptic
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gõ tiếng Việt Telex (aw, aa, s, f, r, x, j)",
                            color = WatchWhite,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.telexEnabled,
                            onCheckedChange = viewModel::setTelexEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = WatchBlack,
                                checkedTrackColor = WatchWhite,
                                uncheckedThumbColor = WatchSecondaryText,
                                uncheckedTrackColor = WatchKeyAction
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rung phản hồi khi chạm phím",
                            color = WatchWhite,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.hapticEnabled,
                            onCheckedChange = viewModel::setHapticEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = WatchBlack,
                                checkedTrackColor = WatchWhite,
                                uncheckedThumbColor = WatchSecondaryText,
                                uncheckedTrackColor = WatchKeyAction
                            )
                        )
                    }

                    // Live system IME text box to test WatchKey once selected in Android Settings
                    OutlinedTextField(
                        value = systemTestText,
                        onValueChange = { systemTestText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.test_input_hint),
                                color = WatchMutedText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = WatchWhite,
                            unfocusedTextColor = WatchWhite,
                            focusedBorderColor = WatchAccentCyan,
                            unfocusedBorderColor = WatchBorderSubtle,
                            cursorColor = WatchWhite,
                            focusedContainerColor = WatchBlack,
                            unfocusedContainerColor = WatchBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("system_ime_test_field")
                    )
                }
            }
        }
    }
}
