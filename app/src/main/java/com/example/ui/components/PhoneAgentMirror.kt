package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.DeviceTelemetry
import com.example.domain.PhoneAppScreen
import com.example.domain.PhoneMirrorState
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.LocalPulseAccent
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun PhoneAgentMirror(
    phoneState: PhoneMirrorState,
    telemetry: DeviceTelemetry,
    language: AppLanguage,
    onSelectApp: (PhoneAppScreen) -> Unit,
    onToggleExternalLaunch: (Boolean) -> Unit,
    onQuickAppCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPulseAccent.current
    val animCursorX by animateFloatAsState(
        targetValue = phoneState.cursorX.coerceIn(0.08f, 0.92f),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "cursor_x"
    )
    val animCursorY by animateFloatAsState(
        targetValue = phoneState.cursorY.coerceIn(0.12f, 0.88f),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "cursor_y"
    )
    val tapRingProgress by animateFloatAsState(
        targetValue = if (phoneState.isTapping) 1f else 0f,
        animationSpec = tween(320),
        label = "tap_ring"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("phone_agent_mirror"),
        shape = RoundedCornerShape(24.dp),
        color = DeepCarbon,
        border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Top Simulator Control Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (phoneState.statusOverlay.isNotBlank()) accent.primary else StatusSuccess)
                    )
                    Text(
                        text = if (language == AppLanguage.AR) "محاكي الهاتف مع الوكيل" else "Live Phone + Agent",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.AR) "فتح خارجي" else "Real Apps",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Switch(
                        checked = phoneState.launchExternalApps,
                        onCheckedChange = onToggleExternalLaunch,
                        modifier = Modifier.testTag("mirror_external_launch_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accent.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Smartphone Bezel Frame
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianNight,
                                if (telemetry.flashlightOn) accent.container else Color(0xFF0E1626)
                            )
                        )
                    )
                    .border(2.dp, TacticalBorder, RoundedCornerShape(20.dp))
            ) {
                val boxW = constraints.maxWidth.toFloat()
                val boxH = constraints.maxHeight.toFloat()

                Column(modifier = Modifier.fillMaxSize()) {
                    // Phone Status Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = phoneState.headerTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.primary
                        )
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(TacticalBorder)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = if (telemetry.isNetworkOnline) accent.secondary else TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = StatusSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }

                    // Active Simulated App Screen
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        AnimatedContent(
                            targetState = phoneState.activeApp,
                            label = "phone_screen_content"
                        ) { screen ->
                            when (screen) {
                                PhoneAppScreen.HOME -> PhoneHomeGrid(
                                    language = language,
                                    telemetry = telemetry,
                                    onSelectApp = onSelectApp,
                                    onQuickAppCommand = onQuickAppCommand
                                )
                                PhoneAppScreen.MESSAGES -> PhoneMessagesView(phoneState, language)
                                PhoneAppScreen.MAPS -> PhoneMapsView(phoneState, language)
                                PhoneAppScreen.CLOCK -> PhoneClockView(phoneState, language)
                                PhoneAppScreen.CALENDAR -> PhoneCalendarView(phoneState, language)
                                PhoneAppScreen.BROWSER -> PhoneBrowserView(phoneState, language)
                                PhoneAppScreen.DIALER -> PhoneDialerView(phoneState, language)
                                PhoneAppScreen.SETTINGS, PhoneAppScreen.TORCH_CONTROLS ->
                                    PhoneSettingsView(phoneState, telemetry, language)
                            }
                        }
                    }

                    // Bottom Phone Navigation Pill + Status Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = phoneState.statusOverlay.ifBlank {
                                if (language == AppLanguage.AR) "جاهز لتنفيذ أوامر الوكيل" else "Ready for agent control"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (phoneState.statusOverlay.isNotBlank()) accent.primary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TacticalSurfaceElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectApp(PhoneAppScreen.HOME) }
                                .testTag("phone_mirror_home_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = "Home",
                                    tint = accent.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (language == AppLanguage.AR) "الرئيسية" else "Home",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                // Animated Agent Tap Cursor + Ripple Overlay
                if (phoneState.statusOverlay.isNotBlank() || phoneState.isTapping) {
                    val px = boxW * animCursorX
                    val py = boxH * animCursorY
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (tapRingProgress > 0.01f) {
                            drawCircle(
                                color = accent.primary.copy(alpha = (1f - tapRingProgress) * 0.7f),
                                radius = 14f + (tapRingProgress * 36f),
                                center = Offset(px, py),
                                style = Stroke(width = 4f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((px - 14f).roundToInt(), (py - 14f).roundToInt()) }
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.primary.copy(alpha = 0.85f))
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = "Agent Cursor",
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneHomeGrid(
    language: AppLanguage,
    telemetry: DeviceTelemetry,
    onSelectApp: (PhoneAppScreen) -> Unit,
    onQuickAppCommand: (String) -> Unit
) {
    val accent = LocalPulseAccent.current
    val items = listOf(
        Triple(if (language == AppLanguage.AR) "الرسائل" else "Messages", Icons.Rounded.Sms, PhoneAppScreen.MESSAGES),
        Triple(if (language == AppLanguage.AR) "الخرائط" else "Maps", Icons.Rounded.Explore, PhoneAppScreen.MAPS),
        Triple(if (language == AppLanguage.AR) "الساعة" else "Clock", Icons.Rounded.Alarm, PhoneAppScreen.CLOCK),
        Triple(if (language == AppLanguage.AR) "التقويم" else "Calendar", Icons.Rounded.CalendarMonth, PhoneAppScreen.CALENDAR),
        Triple(if (language == AppLanguage.AR) "المتصفح" else "Browser", Icons.Rounded.Language, PhoneAppScreen.BROWSER),
        Triple(if (language == AppLanguage.AR) "الهاتف" else "Phone", Icons.Rounded.Call, PhoneAppScreen.DIALER),
        Triple(if (language == AppLanguage.AR) "الكشاف" else "Torch", Icons.Rounded.FlashlightOn, PhoneAppScreen.TORCH_CONTROLS),
        Triple(if (language == AppLanguage.AR) "الإعدادات" else "Settings", Icons.Rounded.Settings, PhoneAppScreen.SETTINGS)
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        items.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { (label, icon, targetScreen) ->
                    val highlighted = targetScreen == PhoneAppScreen.TORCH_CONTROLS && telemetry.flashlightOn
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectApp(targetScreen)
                                if (targetScreen == PhoneAppScreen.TORCH_CONTROLS) {
                                    onQuickAppCommand(
                                        if (language == AppLanguage.AR) "بدّل حالة الكشاف" else "Toggle flashlight"
                                    )
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (highlighted) accent.primary else TacticalSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (highlighted) accent.primary else TacticalBorder,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (highlighted) Color.Black else accent.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneMessagesView(state: PhoneMirrorState, language: AppLanguage) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Sms, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = state.targetLabel.ifBlank { if (language == AppLanguage.AR) "رسالة جديدة" else "New Message" },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.container,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.typedText.ifBlank { if (language == AppLanguage.AR) "جاري كتابة الرسالة..." else "Composing message..." },
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(10.dp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PhoneMapsView(state: PhoneMirrorState, language: AppLanguage) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0E2233))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NearMe, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = state.targetLabel.ifBlank { if (language == AppLanguage.AR) "تحديد الوجهة..." else "Routing destination..." },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TacticalSurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = state.typedText.ifBlank { if (language == AppLanguage.AR) "المسار جاهز • تتبع GPS مباشر" else "Route ready • Live turn-by-turn" },
                style = MaterialTheme.typography.bodyMedium,
                color = accent.primary,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun PhoneClockView(state: PhoneMirrorState, language: AppLanguage) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = accent.primary, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                state.alarmTime != null -> state.alarmTime
                state.timerMinutes != null -> "${state.timerMinutes}:00"
                else -> "07:30"
            },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Text(
            text = state.targetLabel.ifBlank { if (language == AppLanguage.AR) "المنبه والمؤقت" else "Alarm & Timer" },
            style = MaterialTheme.typography.bodyMedium,
            color = accent.secondary
        )
    }
}

@Composable
private fun PhoneCalendarView(state: PhoneMirrorState, language: AppLanguage) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = accent.primary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = state.targetLabel.ifBlank { if (language == AppLanguage.AR) "حدث جديد في التقويم" else "New Calendar Event" },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        Text(
            text = state.typedText.ifBlank { if (language == AppLanguage.AR) "جاهز للحفظ في التقويم" else "Ready to save event" },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 2
        )
    }
}

@Composable
private fun PhoneBrowserView(state: PhoneMirrorState, language: AppLanguage) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TacticalSurfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = state.targetLabel.ifBlank { state.typedText }.ifBlank { "https://search.google.com" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = state.typedText.ifBlank { if (language == AppLanguage.AR) "جاري تحميل نتائج البحث..." else "Loading search results..." },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 3
        )
    }
}

@Composable
private fun PhoneDialerView(state: PhoneMirrorState, language: AppLanguage) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Call, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(26.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = state.targetLabel.ifBlank { if (language == AppLanguage.AR) "لوحة الاتصال" else "Phone Dialer" },
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Text(
            text = state.typedText.ifBlank { if (language == AppLanguage.AR) "جاهز للاتصال" else "Ready to dial" },
            style = MaterialTheme.typography.bodyMedium,
            color = accent.primary
        )
    }
}

@Composable
private fun PhoneSettingsView(
    state: PhoneMirrorState,
    telemetry: DeviceTelemetry,
    language: AppLanguage
) {
    val accent = LocalPulseAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(TacticalSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FlashlightOn, contentDescription = null, tint = if (telemetry.flashlightOn) accent.primary else TextMuted, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (language == AppLanguage.AR) "الكشاف" else "Flashlight", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
            Text(
                text = if (telemetry.flashlightOn) "ON" else "OFF",
                style = MaterialTheme.typography.labelLarge,
                color = if (telemetry.flashlightOn) accent.primary else TextMuted
            )
        }

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${if (language == AppLanguage.AR) "مستوى الصوت" else "Media Vol"}: ${telemetry.mediaVolume}/${telemetry.maxMediaVolume}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { telemetry.mediaVolume.toFloat() / telemetry.maxMediaVolume.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = accent.primary,
                trackColor = TacticalSurfaceElevated
            )
        }

        if (state.targetLabel.isNotBlank()) {
            Text(
                text = state.targetLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent.secondary
            )
        }
    }
}
