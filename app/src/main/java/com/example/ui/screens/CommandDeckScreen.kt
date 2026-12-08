package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.example.R
import com.example.domain.AgentEntry
import com.example.domain.AgentMode
import com.example.domain.AgentPhase
import com.example.domain.AppLanguage
import com.example.domain.PulseSettings
import com.example.ui.components.ArabicOnScreenKeyboard
import com.example.ui.components.TacticalActionCard
import com.example.ui.theme.LocalPulseAccent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.PhoneAndroid
import com.example.domain.DeviceTelemetry
import com.example.domain.PhoneAppScreen
import com.example.domain.PhoneMirrorState
import com.example.ui.components.PhoneAgentMirror
import com.example.ui.theme.StatusError
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiStrings

@Composable
fun CommandDeckScreen(
    settings: PulseSettings,
    strings: UiStrings,
    selectedMode: AgentMode,
    agentPhase: AgentPhase,
    entries: List<AgentEntry>,
    promptInput: String,
    attachedBitmap: Bitmap?,
    isListening: Boolean,
    phoneMirror: PhoneMirrorState,
    telemetry: DeviceTelemetry,
    onSelectMode: (AgentMode) -> Unit,
    onPromptChange: (String) -> Unit,
    onSubmitCommand: (String?) -> Unit,
    onAttachImageUri: (android.net.Uri) -> Unit,
    onClearImage: () -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onRunAllSteps: (String) -> Unit,
    onRunSingleStep: (String, String) -> Unit,
    onDismissError: () -> Unit,
    onVoicePermissionDenied: () -> Unit,
    onOpenSystemKeyboardSettings: () -> Unit,
    onTogglePhoneMirror: () -> Unit,
    onToggleExternalLaunch: (Boolean) -> Unit,
    onSelectPhoneApp: (PhoneAppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalPulseAccent.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showArabicKeyboard by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(onAttachImageUri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoice() else onVoicePermissionDenied()
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Segmented Mode Switcher + Phone Simulator Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModePill(
                label = strings.modeInstant,
                icon = Icons.Rounded.AutoAwesome,
                selected = selectedMode == AgentMode.INSTANT,
                onClick = { onSelectMode(AgentMode.INSTANT) },
                testTag = "mode_instant_button",
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = strings.modePlanning,
                icon = Icons.Rounded.Route,
                selected = selectedMode == AgentMode.PLANNING,
                onClick = { onSelectMode(AgentMode.PLANNING) },
                testTag = "mode_planning_button",
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = strings.modeVision,
                icon = Icons.Rounded.Visibility,
                selected = selectedMode == AgentMode.VISION,
                onClick = { onSelectMode(AgentMode.VISION) },
                testTag = "mode_vision_button",
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = if (settings.language == AppLanguage.AR) "الهاتف" else "Phone",
                icon = Icons.Rounded.PhoneAndroid,
                selected = phoneMirror.isVisible,
                onClick = onTogglePhoneMirror,
                testTag = "toggle_phone_mirror_button",
                modifier = Modifier.weight(0.9f)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isSideBySide = maxWidth >= 680.dp && phoneMirror.isVisible

            if (isSideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PhoneAgentMirror(
                        phoneState = phoneMirror,
                        telemetry = telemetry,
                        language = settings.language,
                        onSelectApp = onSelectPhoneApp,
                        onToggleExternalLaunch = onToggleExternalLaunch,
                        onQuickAppCommand = { cmd -> onSubmitCommand(cmd) },
                        modifier = Modifier
                            .weight(0.44f)
                            .padding(vertical = 6.dp)
                    )

                    Column(modifier = Modifier.weight(0.56f)) {
                        AgentPhaseBanner(
                            agentPhase = agentPhase,
                            language = settings.language,
                            onDismissError = onDismissError
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (entries.isEmpty()) {
                                item {
                                    HeroCommandCard(
                                        settings = settings,
                                        strings = strings,
                                        onPickStarter = { starter -> onSubmitCommand(starter) }
                                    )
                                }
                            } else {
                                items(entries, key = { it.id }) { entry ->
                                    TacticalActionCard(
                                        entry = entry,
                                        strings = strings,
                                        onRunAllSteps = { onRunAllSteps(entry.id) },
                                        onRunSingleStep = { stepId -> onRunSingleStep(entry.id, stepId) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(visible = phoneMirror.isVisible) {
                        PhoneAgentMirror(
                            phoneState = phoneMirror,
                            telemetry = telemetry,
                            language = settings.language,
                            onSelectApp = onSelectPhoneApp,
                            onToggleExternalLaunch = onToggleExternalLaunch,
                            onQuickAppCommand = { cmd -> onSubmitCommand(cmd) },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }

                    AgentPhaseBanner(
                        agentPhase = agentPhase,
                        language = settings.language,
                        onDismissError = onDismissError
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (entries.isEmpty()) {
                            item {
                                HeroCommandCard(
                                    settings = settings,
                                    strings = strings,
                                    onPickStarter = { starter -> onSubmitCommand(starter) }
                                )
                            }
                        } else {
                            items(entries, key = { it.id }) { entry ->
                                TacticalActionCard(
                                    entry = entry,
                                    strings = strings,
                                    onRunAllSteps = { onRunAllSteps(entry.id) },
                                    onRunSingleStep = { stepId -> onRunSingleStep(entry.id, stepId) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Command Dock
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = TacticalSurface,
            border = BorderStroke(1.dp, TacticalBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                if (attachedBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = attachedBitmap.asImageBitmap(),
                            contentDescription = "Selected screenshot",
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (settings.language == AppLanguage.AR) "صورة جاهزة للتحليل البصري" else "Image attached for Vision Assist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearImage) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove image",
                                tint = TextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (showArabicKeyboard) accent.container else TacticalSurfaceElevated,
                        border = BorderStroke(1.dp, if (showArabicKeyboard) accent.primary else TacticalBorder),
                        modifier = Modifier
                            .testTag("toggle_arabic_keyboard_button")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showArabicKeyboard = !showArabicKeyboard
                                if (showArabicKeyboard) {
                                    keyboardController?.hide()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (showArabicKeyboard) Icons.Rounded.KeyboardHide else Icons.Rounded.Keyboard,
                                contentDescription = "Arabic Keyboard",
                                tint = if (showArabicKeyboard) accent.primary else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showArabicKeyboard) "إخفاء الكيبورد العربي" else "لوحة مفاتيح عربية مدمجة",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showArabicKeyboard) accent.primary else TextSecondary
                            )
                        }
                    }

                    if (settings.wakeWordEnabled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "\"${settings.wakeWord}\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.primary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .testTag("attach_image_button")
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = strings.attachImage,
                            tint = TextSecondary
                        )
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = onPromptChange,
                        placeholder = {
                            Text(
                                text = when (selectedMode) {
                                    AgentMode.INSTANT -> strings.promptPlaceholder
                                    AgentMode.PLANNING -> strings.planningPlaceholder
                                    AgentMode.VISION -> strings.visionPlaceholder
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = TextMuted
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_prompt_input"),
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = TacticalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = accent.primary
                        )
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (isListening) {
                                onStopVoice()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onStartVoice()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .testTag("voice_command_button")
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (isListening) StatusError.copy(alpha = 0.2f) else TacticalSurfaceElevated)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isListening) strings.voiceListening else strings.voiceListen,
                            tint = if (isListening) StatusError else accent.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(accent.primary, accent.secondary))
                            )
                            .clickable(
                                enabled = agentPhase !is AgentPhase.Thinking && agentPhase !is AgentPhase.Streaming
                            ) {
                                onSubmitCommand(null)
                            }
                            .testTag("send_command_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.sendAction,
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = showArabicKeyboard) {
            ArabicOnScreenKeyboard(
                onKeyPress = { ch -> onPromptChange(promptInput + ch) },
                onBackspace = {
                    if (promptInput.isNotEmpty()) {
                        onPromptChange(promptInput.dropLast(1))
                    }
                },
                onSpace = { onPromptChange("$promptInput ") },
                onSubmit = {
                    if (promptInput.isNotBlank()) {
                        showArabicKeyboard = false
                        onSubmitCommand(null)
                    }
                },
                onClose = { showArabicKeyboard = false },
                onOpenSystemKeyboardSettings = onOpenSystemKeyboardSettings,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    Surface(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.container else TacticalSurface,
        border = BorderStroke(1.dp, if (selected) accent.primary else TacticalBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent.primary else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeroCommandCard(
    settings: PulseSettings,
    strings: UiStrings,
    onPickStarter: (String) -> Unit
) {
    val accent = LocalPulseAccent.current
    val starters = if (settings.language == AppLanguage.AR) {
        listOf(
            "شغّل الكشاف واضبط مؤقت 10 دقائق",
            "ابحث في الويب عن أفضل المطاعم القريبة",
            "جهز رسالة SMS أنني سأتأخر 5 دقائق ثم افتح الخرائط",
            "أنشئ موعد في التقويم لاجتماع الفريق غداً"
        )
    } else {
        listOf(
            "Turn on the flashlight and start a 10m timer",
            "Search the web for top-rated cafes nearby",
            "Draft an SMS saying I'm 5 mins late and open Maps",
            "Create a calendar event for tomorrow's team sync"
        )
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(1.dp, TacticalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_command_deck_hero_1796580778375),
                    contentDescription = strings.heroTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, TacticalSurface.copy(alpha = 0.96f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = strings.heroTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.heroSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.starterCommandsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starters.forEachIndexed { idx, command ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TacticalSurfaceElevated,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier
                                .testTag("starter_chip_$idx")
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPickStarter(command) }
                        ) {
                            Text(
                                text = command,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentPhaseBanner(
    agentPhase: AgentPhase,
    language: AppLanguage,
    onDismissError: () -> Unit
) {
    val accent = LocalPulseAccent.current
    when (agentPhase) {
        is AgentPhase.Thinking, is AgentPhase.Streaming -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = accent.container,
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (agentPhase is AgentPhase.Streaming) {
                            if (language == AppLanguage.AR) "جاري صياغة خطة التنفيذ..." else "Synthesizing execution blueprint..."
                        } else {
                            if (language == AppLanguage.AR) "يتصل الوكيل بالنواة..." else "Agent analyzing request..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
        is AgentPhase.Error -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = StatusError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusError)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Error",
                        tint = StatusError
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = agentPhase.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissError) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }
        AgentPhase.Idle -> Unit
    }
}

