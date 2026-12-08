package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.AccentTheme
import com.example.domain.AiEngineMode
import com.example.domain.AppFontChoice
import com.example.domain.AppLanguage
import com.example.domain.OrbStyle
import com.example.domain.PulseSettings
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalPulseAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiStrings

@Composable
fun StudioScreen(
    settings: PulseSettings,
    strings: UiStrings,
    onSelectAccent: (AccentTheme) -> Unit,
    onSelectOrbStyle: (OrbStyle) -> Unit,
    onSelectFont: (AppFontChoice) -> Unit,
    onFloatingOrbToggle: (Boolean) -> Unit,
    onOrbGlowToggle: (Boolean) -> Unit,
    onWakeWordConfigChange: (Boolean, String) -> Unit,
    onTtsToggle: (Boolean) -> Unit,
    onSelectEngine: (AiEngineMode) -> Unit,
    onUpdateByok: (Boolean, String, String, String) -> Unit,
    onEphemeralToggle: (Boolean) -> Unit,
    onAutoExecuteToggle: (Boolean) -> Unit,
    onNukeSession: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    var wakePhraseDraft by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }
    var byokUrlDraft by remember(settings.byokBaseUrl) { mutableStateOf(settings.byokBaseUrl) }
    var byokKeyDraft by remember(settings.byokApiKey) { mutableStateOf(settings.byokApiKey) }
    var byokModelDraft by remember(settings.byokModelName) { mutableStateOf(settings.byokModelName) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(strings.studioHeader, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(strings.studioSubtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        // Section 1: Appearance & Floating Orb
        item {
            StudioSectionCard(title = strings.appearanceSection, icon = Icons.Rounded.Palette) {
                Text(strings.accentThemeLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentTheme.entries.forEach { theme ->
                        val color = when (theme) {
                            AccentTheme.EMERALD_PULSE -> EmeraldPrimary
                            AccentTheme.SOLAR_AMBER -> AmberPrimary
                            AccentTheme.PLASMA_CYAN -> CyanPrimary
                            AccentTheme.CRIMSON_CORE -> CrimsonPrimary
                        }
                        val selected = settings.accentTheme == theme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(color.copy(alpha = if (selected) 0.28f else 0.12f))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) color else TacticalBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectAccent(theme) }
                                .testTag("accent_${theme.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                }

                Text(strings.orbStyleLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrbStyle.entries.forEach { style ->
                        ChoiceChip(
                            label = if (settings.language == AppLanguage.AR) style.labelAr else style.labelEn,
                            selected = settings.orbStyle == style,
                            onClick = { onSelectOrbStyle(style) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(strings.fontChoiceLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontChoice.entries.forEach { font ->
                        ChoiceChip(
                            label = if (settings.language == AppLanguage.AR) font.labelAr else font.labelEn,
                            selected = settings.fontChoice == font,
                            onClick = { onSelectFont(font) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingSwitchRow(
                    label = strings.floatingOrbToggle,
                    checked = settings.floatingOrbEnabled,
                    onCheckedChange = onFloatingOrbToggle,
                    testTag = "floating_orb_switch"
                )
                SettingSwitchRow(
                    label = strings.orbGlowToggle,
                    checked = settings.orbGlowEnabled,
                    onCheckedChange = onOrbGlowToggle,
                    testTag = "orb_glow_switch"
                )
                SettingSwitchRow(
                    label = strings.languageLabel,
                    checked = settings.language == AppLanguage.EN,
                    onCheckedChange = { onToggleLanguage() },
                    testTag = "studio_language_switch"
                )
            }
        }

        // Section 2: Voice & Wake Word
        item {
            StudioSectionCard(title = strings.voiceSection, icon = Icons.Rounded.RecordVoiceOver) {
                SettingSwitchRow(
                    label = strings.wakeWordToggle,
                    checked = settings.wakeWordEnabled,
                    onCheckedChange = { enabled -> onWakeWordConfigChange(enabled, wakePhraseDraft) },
                    testTag = "wake_word_switch"
                )
                OutlinedTextField(
                    value = wakePhraseDraft,
                    onValueChange = {
                        wakePhraseDraft = it
                        onWakeWordConfigChange(settings.wakeWordEnabled, it)
                    },
                    label = { Text(strings.wakeWordLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SettingSwitchRow(
                    label = strings.ttsToggle,
                    checked = settings.ttsEnabled,
                    onCheckedChange = onTtsToggle,
                    testTag = "tts_switch"
                )
            }
        }

        // Section 3: AI Engine & BYOK
        item {
            StudioSectionCard(title = strings.engineSection, icon = Icons.Rounded.Key) {
                AiEngineMode.entries.forEach { engine ->
                    val label = if (settings.language == AppLanguage.AR) engine.labelAr else engine.labelEn
                    ChoiceChip(
                        label = label,
                        selected = !settings.byokEnabled && settings.engineMode == engine,
                        onClick = {
                            onUpdateByok(false, byokUrlDraft, byokKeyDraft, byokModelDraft)
                            onSelectEngine(engine)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SettingSwitchRow(
                    label = strings.byokToggle,
                    checked = settings.byokEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateByok(enabled, byokUrlDraft, byokKeyDraft, byokModelDraft)
                    },
                    testTag = "byok_switch"
                )

                if (settings.byokEnabled) {
                    OutlinedTextField(
                        value = byokUrlDraft,
                        onValueChange = {
                            byokUrlDraft = it
                            onUpdateByok(true, it, byokKeyDraft, byokModelDraft)
                        },
                        label = { Text(strings.byokUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = byokKeyDraft,
                        onValueChange = {
                            byokKeyDraft = it
                            onUpdateByok(true, byokUrlDraft, it, byokModelDraft)
                        },
                        label = { Text(strings.byokKeyLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = byokModelDraft,
                        onValueChange = {
                            byokModelDraft = it
                            onUpdateByok(true, byokUrlDraft, byokKeyDraft, it)
                        },
                        label = { Text(strings.byokModelLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Section 4: Privacy & Execution
        item {
            StudioSectionCard(title = strings.privacySection, icon = Icons.Rounded.Shield) {
                SettingSwitchRow(
                    label = strings.ephemeralToggle,
                    checked = settings.ephemeralPrivacyMode,
                    onCheckedChange = onEphemeralToggle,
                    testTag = "ephemeral_privacy_switch"
                )
                SettingSwitchRow(
                    label = strings.autoExecuteToggle,
                    checked = settings.autoExecuteSteps,
                    onCheckedChange = onAutoExecuteToggle,
                    testTag = "auto_execute_switch"
                )
                Button(
                    onClick = onNukeSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("nuke_session_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusError.copy(alpha = 0.2f),
                        contentColor = StatusError
                    ),
                    border = BorderStroke(1.dp, StatusError),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.nukeSession)
                }
            }
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val accent = LocalPulseAccent.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(1.dp, TacticalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = accent.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val accent = LocalPulseAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = accent.primary
            )
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.container else TacticalSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent.primary else TacticalBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent.primary else TextSecondary
            )
        }
    }
}
