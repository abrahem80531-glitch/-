package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.ActionType
import com.example.domain.ActiveExecutionState
import com.example.domain.AgentEntry
import com.example.domain.AgentMode
import com.example.domain.AppLanguage
import com.example.domain.ExecutionStep
import com.example.domain.OrbStyle
import com.example.domain.PulseSettings
import com.example.domain.StepStatus
import com.example.ui.theme.LocalPulseAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiStrings
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TopTelemetryHud(
    settings: PulseSettings,
    accessibilityActive: Boolean,
    strings: UiStrings,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = TacticalSurface,
        border = BorderStroke(1.dp, TacticalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(accent.primary, accent.secondary))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = strings.appTitle,
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.container
                        ) {
                            Text(
                                text = if (settings.byokEnabled) "BYOK" else "GEMINI",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (settings.ephemeralPrivacyMode) accent.primary else TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (settings.ephemeralPrivacyMode) strings.privacyBadgeOn else strings.privacyBadgeOff,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (accessibilityActive) {
                            Text(
                                text = "• ${strings.bridgeAccessibilityOn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusSuccess,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TacticalSurfaceElevated,
                border = BorderStroke(1.dp, TacticalBorder),
                modifier = Modifier
                    .testTag("language_toggle_button")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleLanguage)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = strings.languageLabel,
                        tint = accent.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (settings.language == AppLanguage.AR) "EN" else "AR",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun LiveExecutionBar(
    state: ActiveExecutionState?,
    strings: UiStrings,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    AnimatedVisibility(visible = state != null, modifier = modifier) {
        state?.let { exec ->
            val progress = if (exec.totalSteps > 0) {
                exec.currentStepIndex.toFloat() / exec.totalSteps.toFloat()
            } else {
                0f
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("live_execution_bar"),
                shape = RoundedCornerShape(18.dp),
                color = TacticalSurfaceElevated,
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    exec.isCompleted -> strings.executionDone
                                    exec.isPaused -> strings.executionPaused
                                    else -> strings.executionRunning
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (exec.isCompleted) StatusSuccess else accent.primary
                            )
                            Text(
                                text = exec.currentStepLabel.ifBlank { exec.taskTitle },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!exec.isCompleted) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onTogglePause,
                                    modifier = Modifier
                                        .testTag("execution_pause_button")
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (exec.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = if (exec.isPaused) strings.resume else strings.pause,
                                        tint = accent.primary
                                    )
                                }
                                IconButton(
                                    onClick = onStop,
                                    modifier = Modifier
                                        .testTag("execution_stop_button")
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = strings.stop,
                                        tint = StatusError
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (exec.isCompleted) StatusSuccess else accent.primary,
                        trackColor = TacticalSurface
                    )
                }
            }
        }
    }
}

@Composable
fun TacticalActionCard(
    entry: AgentEntry,
    strings: UiStrings,
    language: AppLanguage,
    onRunAllSteps: () -> Unit,
    onRunSingleStep: (String) -> Unit,
    onCopyReply: (String) -> Unit,
    onShareReply: (String) -> Unit,
    onSpeakReply: (String) -> Unit,
    onSaveAsRoutine: (AgentEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tactical_action_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(
            1.dp,
            if (entry.isError) StatusError.copy(alpha = 0.6f) else TacticalBorder
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.container
                ) {
                    Text(
                        text = when (entry.mode) {
                            AgentMode.INSTANT -> strings.modeInstant
                            AgentMode.PLANNING -> strings.modePlanning
                            AgentMode.VISION -> strings.modeVision
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = entry.engineLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = entry.prompt,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            entry.attachedBitmap?.let { bmp ->
                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Attached visual input",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TacticalSurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = entry.replyText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (entry.isError) StatusError else TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (!entry.isError && entry.replyText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardUtilityButton(
                        icon = Icons.Rounded.ContentCopy,
                        label = if (language == AppLanguage.AR) "نسخ" else "Copy",
                        onClick = { onCopyReply(entry.replyText) },
                        testTag = "card_copy_button",
                        modifier = Modifier.weight(1f)
                    )
                    CardUtilityButton(
                        icon = Icons.Rounded.Share,
                        label = if (language == AppLanguage.AR) "مشاركة" else "Share",
                        onClick = { onShareReply(entry.replyText) },
                        testTag = "card_share_button",
                        modifier = Modifier.weight(1f)
                    )
                    CardUtilityButton(
                        icon = Icons.Rounded.VolumeUp,
                        label = if (language == AppLanguage.AR) "نطق" else "Speak",
                        onClick = { onSpeakReply(entry.replyText) },
                        testTag = "card_speak_button",
                        modifier = Modifier.weight(1f)
                    )
                    CardUtilityButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        label = if (language == AppLanguage.AR) "حفظ" else "Save",
                        onClick = { onSaveAsRoutine(entry) },
                        testTag = "card_save_routine_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (entry.steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.summary,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.primary,
                        modifier = Modifier
                            .testTag("run_all_steps_button")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRunAllSteps)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = strings.runAll,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.runAll,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.steps.forEachIndexed { idx, step ->
                        ExecutionStepRow(
                            index = idx + 1,
                            step = step,
                            strings = strings,
                            onRun = { onRunSingleStep(step.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardUtilityButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = TacticalSurfaceElevated,
        border = BorderStroke(1.dp, TacticalBorder),
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent.primary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExecutionStepRow(
    index: Int,
    step: ExecutionStep,
    strings: UiStrings,
    onRun: () -> Unit
) {
    val accent = LocalPulseAccent.current
    val statusColor = when (step.status) {
        StepStatus.PENDING -> TextMuted
        StepStatus.RUNNING -> accent.primary
        StepStatus.PAUSED -> StatusWarning
        StepStatus.DONE -> StatusSuccess
        StepStatus.FAILED -> StatusError
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurfaceElevated)
            .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (step.status == StepStatus.RUNNING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = accent.primary
                )
            } else {
                Icon(
                    imageVector = iconForAction(step.actionType),
                    contentDescription = step.actionType.wireName,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$index. ${step.title}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = step.detailLog.ifBlank {
                listOf(step.actionType.wireName, step.target, step.payload)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (step.status == StepStatus.FAILED) StatusError else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onRun,
            modifier = Modifier
                .testTag("run_step_button_${index}")
                .minimumInteractiveComponentSize()
        ) {
            Icon(
                imageVector = if (step.status == StepStatus.DONE) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                contentDescription = strings.runStep,
                tint = if (step.status == StepStatus.DONE) StatusSuccess else accent.primary
            )
        }
    }
}

@Composable
fun FloatingPulseOrb(
    orbStyle: OrbStyle,
    glowEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val radiusScale = if (glowEnabled) 0.84f else 0.72f

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .size(58.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.container, TacticalSurface)
                )
            )
            .border(
                width = if (glowEnabled) 2.dp else 1.5.dp,
                brush = Brush.linearGradient(listOf(accent.primary, accent.secondary)),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("floating_pulse_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(52.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f) * radiusScale
            when (orbStyle) {
                OrbStyle.PULSE_RING -> {
                    drawCircle(
                        color = accent.primary.copy(alpha = 0.55f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.5f)
                    )
                    drawCircle(
                        color = accent.secondary,
                        radius = radius * 0.45f,
                        center = center
                    )
                }
                OrbStyle.HEX_CORE -> {
                    val path = Path()
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val x = center.x + (radius * 0.85f * cos(angle)).toFloat()
                        val y = center.y + (radius * 0.85f * sin(angle)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, color = accent.primary, style = Stroke(width = 4f))
                    drawCircle(color = accent.secondary, radius = radius * 0.25f, center = center)
                }
                OrbStyle.MINIMAL_DOT -> {
                    drawCircle(
                        color = accent.primary,
                        radius = radius * 0.5f,
                        center = center
                    )
                }
            }
        }
    }
}

private fun iconForAction(type: ActionType): ImageVector = when (type) {
    ActionType.OPEN_APP -> Icons.Rounded.Apps
    ActionType.WEB_SEARCH -> Icons.Rounded.Search
    ActionType.OPEN_URL -> Icons.Rounded.Public
    ActionType.CALL_CONTACT -> Icons.Rounded.Call
    ActionType.SEND_SMS -> Icons.Rounded.Sms
    ActionType.SEND_EMAIL -> Icons.Rounded.Email
    ActionType.WHATSAPP_MESSAGE -> Icons.AutoMirrored.Rounded.Chat
    ActionType.SHARE_TEXT -> Icons.Rounded.Share
    ActionType.OPEN_CAMERA -> Icons.Rounded.PhotoCamera
    ActionType.CREATE_CALENDAR_EVENT -> Icons.Rounded.Event
    ActionType.SET_ALARM -> Icons.Rounded.Alarm
    ActionType.SET_TIMER -> Icons.Rounded.Timer
    ActionType.NAVIGATE_MAPS -> Icons.Rounded.Map
    ActionType.TOGGLE_FLASHLIGHT -> Icons.Rounded.FlashlightOn
    ActionType.SET_VOLUME -> Icons.Rounded.VolumeUp
    ActionType.OPEN_SETTINGS -> Icons.Rounded.Settings
    ActionType.COPY_CLIPBOARD -> Icons.Rounded.ContentCopy
    ActionType.SPEAK_RESPONSE -> Icons.Rounded.GraphicEq
    ActionType.WAIT_DELAY -> Icons.Rounded.HourglassTop
    ActionType.INFO_REPLY -> Icons.Rounded.AutoAwesome
}
