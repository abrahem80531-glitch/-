package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.LocalPulseAccent
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ArabicOnScreenKeyboard(
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
    onOpenSystemKeyboardSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    var symbolsMode by remember { mutableStateOf(false) }

    val letterRow1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "د")
    val letterRow2 = listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط")
    val letterRow3 = listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "ذ")
    val extraLetters = listOf("أ", "إ", "آ", "؟", "،", ".")

    val numRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val numRow2 = listOf("@", "#", "%", ":", "/", "-", "+", "(", ")", "&")
    val numRow3 = listOf("!", "؟", "،", ".", "_", "*", "=", "\"", "'", "؛")

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("arabic_onscreen_keyboard"),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
            color = DeepCarbon,
            border = BorderStroke(1.dp, TacticalBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Header strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "لوحة المفاتيح العربية",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent.primary
                        )
                        if (onOpenSystemKeyboardSettings != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TacticalSurfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenSystemKeyboardSettings)
                                    .testTag("open_system_ime_settings")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "System keyboard settings",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "إعدادات النظام",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TacticalSurfaceElevated,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClose)
                            .testTag("close_arabic_keyboard")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardHide,
                            contentDescription = "Hide Arabic keyboard",
                            tint = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp).size(18.dp)
                        )
                    }
                }

                if (!symbolsMode) {
                    KeyRow(keys = letterRow1, onKeyPress = onKeyPress)
                    KeyRow(keys = letterRow2, onKeyPress = onKeyPress)
                    KeyRow(keys = letterRow3, onKeyPress = onKeyPress)
                    KeyRow(keys = extraLetters, onKeyPress = onKeyPress)
                } else {
                    KeyRow(keys = numRow1, onKeyPress = onKeyPress)
                    KeyRow(keys = numRow2, onKeyPress = onKeyPress)
                    KeyRow(keys = numRow3, onKeyPress = onKeyPress)
                }

                // Bottom action row: 123 toggle, Space, Backspace, Execute
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KeyActionTile(
                        modifier = Modifier.weight(1.3f),
                        backgroundColor = TacticalSurface,
                        onClick = { symbolsMode = !symbolsMode },
                        testTag = "arabic_kb_symbols_toggle"
                    ) {
                        Text(
                            text = if (symbolsMode) "أ ب ت" else "123",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent.primary
                        )
                    }

                    KeyActionTile(
                        modifier = Modifier.weight(3.2f),
                        backgroundColor = TacticalSurfaceElevated,
                        onClick = onSpace,
                        testTag = "arabic_kb_space"
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SpaceBar,
                                contentDescription = "Space",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "مسافة",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                        }
                    }

                    KeyActionTile(
                        modifier = Modifier.weight(1.3f),
                        backgroundColor = TacticalSurface,
                        onClick = onBackspace,
                        testTag = "arabic_kb_backspace"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    KeyActionTile(
                        modifier = Modifier.weight(1.6f),
                        backgroundColor = accent.primary,
                        onClick = onSubmit,
                        testTag = "arabic_kb_submit"
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Execute",
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تنفيذ",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<String>,
    onKeyPress: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        keys.forEach { key ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TacticalSurfaceElevated)
                    .clickable { onKeyPress(key) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = key,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun KeyActionTile(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
