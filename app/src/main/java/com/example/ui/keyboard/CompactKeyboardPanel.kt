package com.example.ui.keyboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.SpaceBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.VietnameseTelexEngine
import com.example.ui.theme.WatchAccentBlue
import com.example.ui.theme.WatchBlack
import com.example.ui.theme.WatchBorderSubtle
import com.example.ui.theme.WatchKeyAction
import com.example.ui.theme.WatchKeySurface
import com.example.ui.theme.WatchSecondaryText
import com.example.ui.theme.WatchWhite

private val row1Letters = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val row2Letters = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val row3Letters = listOf("z", "x", "c", "v", "b", "n", "m")

private val row1Numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val row2Symbols = listOf("@", "#", "$", "%", "&", "*", "-", "+", "(", ")")
private val row3Symbols = listOf("!", "\"", "'", ":", ";", "/", "?", ",", ".")

@Composable
fun CompactKeyboardPanel(
    telexEnabled: Boolean,
    isShiftOn: Boolean,
    isCapsLock: Boolean,
    onToggleShift: () -> Unit,
    onToggleTelex: () -> Unit,
    onKeyPress: (Char) -> Unit,
    onDirectChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSymbols by remember { mutableStateOf(false) }
    var activePopupBase by remember { mutableStateOf<Char?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WatchBlack)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Optional floating Vietnamese diacritic selector when long-pressing a vowel or 'd'
        val popupChars = activePopupBase?.let { VietnameseTelexEngine.longPressDiacritics[it] }
        if (popupChars != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WatchKeyAction)
                    .border(1.dp, WatchWhite.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                popupChars.forEach { accented ->
                    val display = if (isShiftOn || isCapsLock) accented.uppercase() else accented
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WatchKeySurface)
                            .clickable {
                                onDirectChar(display)
                                activePopupBase = null
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = display,
                            color = WatchWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(WatchBlack)
                        .clickable { activePopupBase = null }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(text = "✕", color = WatchSecondaryText, fontSize = 13.sp)
                }
            }
        }

        if (!showSymbols) {
            // Row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row1Letters.forEach { raw ->
                    val ch = raw.first()
                    val label = if (isShiftOn || isCapsLock) raw.uppercase() else raw
                    WatchKeyButton(
                        label = label,
                        hasPopup = ch in VietnameseTelexEngine.longPressDiacritics,
                        onClick = {
                            activePopupBase = null
                            onKeyPress(label.first())
                        },
                        onLongClick = if (ch in VietnameseTelexEngine.longPressDiacritics) {
                            { activePopupBase = ch }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$raw")
                    )
                }
            }

            // Row 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row2Letters.forEach { raw ->
                    val ch = raw.first()
                    val label = if (isShiftOn || isCapsLock) raw.uppercase() else raw
                    WatchKeyButton(
                        label = label,
                        hasPopup = ch in VietnameseTelexEngine.longPressDiacritics,
                        onClick = {
                            activePopupBase = null
                            onKeyPress(label.first())
                        },
                        onLongClick = if (ch in VietnameseTelexEngine.longPressDiacritics) {
                            { activePopupBase = ch }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$raw")
                    )
                }
            }

            // Row 3: Shift + z..m + Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionKeyButton(
                    onClick = onToggleShift,
                    containerColor = if (isShiftOn || isCapsLock) WatchWhite else WatchKeyAction,
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("key_shift")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardCapslock,
                        contentDescription = "Viết hoa",
                        tint = if (isShiftOn || isCapsLock) WatchBlack else WatchWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }

                row3Letters.forEach { raw ->
                    val label = if (isShiftOn || isCapsLock) raw.uppercase() else raw
                    WatchKeyButton(
                        label = label,
                        hasPopup = false,
                        onClick = {
                            activePopupBase = null
                            onKeyPress(label.first())
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$raw")
                    )
                }

                ActionKeyButton(
                    onClick = {
                        activePopupBase = null
                        onBackspace()
                    },
                    containerColor = WatchKeyAction,
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("key_backspace")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Xóa ký tự",
                        tint = WatchWhite,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        } else {
            // Symbols & Numbers layer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row1Numbers.forEach { sym ->
                    WatchKeyButton(
                        label = sym,
                        hasPopup = false,
                        onClick = { onDirectChar(sym) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row2Symbols.forEach { sym ->
                    WatchKeyButton(
                        label = sym,
                        hasPopup = false,
                        onClick = { onDirectChar(sym) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row3Symbols.forEach { sym ->
                    WatchKeyButton(
                        label = sym,
                        hasPopup = false,
                        onClick = { onDirectChar(sym) },
                        modifier = Modifier.weight(1f)
                    )
                }
                ActionKeyButton(
                    onClick = onBackspace,
                    containerColor = WatchKeyAction,
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Xóa",
                        tint = WatchWhite,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Compact utility row right above bottom bar: [?123] [Telex VI/EN] [Space] [.] [Enter]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionKeyButton(
                onClick = { showSymbols = !showSymbols },
                containerColor = if (showSymbols) WatchAccentBlue else WatchKeyAction,
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("key_symbols")
            ) {
                Text(
                    text = if (showSymbols) "ABC" else "123",
                    color = WatchWhite,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            ActionKeyButton(
                onClick = onToggleTelex,
                containerColor = WatchKeyAction,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("key_telex_toggle")
            ) {
                Text(
                    text = if (telexEnabled) "VNI/TX" else "EN",
                    color = if (telexEnabled) WatchWhite else WatchSecondaryText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            ActionKeyButton(
                onClick = onSpace,
                containerColor = WatchKeySurface,
                modifier = Modifier
                    .weight(3.2f)
                    .testTag("key_space")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SpaceBar,
                        contentDescription = "Dấu cách",
                        tint = WatchSecondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (telexEnabled) "Tiếng Việt" else "Space",
                        color = WatchWhite,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            ActionKeyButton(
                onClick = { onDirectChar(".") },
                containerColor = WatchKeySurface,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("key_dot")
            ) {
                Text(
                    text = ".",
                    color = WatchWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            ActionKeyButton(
                onClick = onEnter,
                containerColor = WatchAccentBlue,
                modifier = Modifier
                    .weight(1.35f)
                    .testTag("key_enter")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    contentDescription = "Gửi / Xuống dòng",
                    tint = WatchWhite,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WatchKeyButton(
    label: String,
    hasPopup: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(WatchKeySurface)
            .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(8.dp))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = WatchWhite),
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = WatchWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        if (hasPopup) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WatchSecondaryText.copy(alpha = 0.65f))
            )
        }
    }
}

@Composable
private fun ActionKeyButton(
    onClick: () -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(0.6.dp, WatchBorderSubtle, RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = WatchWhite)
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
