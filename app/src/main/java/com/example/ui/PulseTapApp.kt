package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.example.domain.AppLanguage
import com.example.ui.components.ArabicOnScreenKeyboard
import com.example.ui.components.FloatingPulseOrb
import com.example.ui.components.LiveExecutionBar
import com.example.ui.components.TopTelemetryHud
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextSecondary
import com.example.ui.screens.BridgeScreen
import com.example.ui.screens.CommandDeckScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.LocalPulseAccent
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.PulseTapTheme
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.stringsFor
import com.example.viewmodel.PulseTapViewModel

const val ROUTE_DECK = "command_deck"
const val ROUTE_ROUTINES = "routines"
const val ROUTE_BRIDGE = "device_bridge"
const val ROUTE_STUDIO = "studio_settings"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseTapApp(viewModel: PulseTapViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val agentPhase by viewModel.agentPhase.collectAsStateWithLifecycle()
    val activeExecution by viewModel.activeExecution.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val promptInput by viewModel.promptInput.collectAsStateWithLifecycle()
    val attachedBitmap by viewModel.attachedBitmap.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isGeneratingRoutine by viewModel.isGeneratingRoutine.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val phoneMirror by viewModel.phoneMirror.collectAsStateWithLifecycle()

    PulseTapTheme(
        accentTheme = settings.accentTheme,
        fontChoice = settings.fontChoice,
        language = settings.language
    ) {
        val strings = remember(settings.language) { stringsFor(settings.language) }
        val accent = LocalPulseAccent.current
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DECK
        val snackbarHostState = remember { SnackbarHostState() }
        var showQuickOrbSheet by remember { mutableStateOf(false) }

        LaunchedEffect(toastMessage) {
            toastMessage?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                viewModel.consumeToast()
            }
        }

        val navItems = listOf(
            NavDestinationItem(ROUTE_DECK, strings.navDeck, Icons.Rounded.Terminal, Icons.Outlined.Terminal),
            NavDestinationItem(ROUTE_ROUTINES, strings.navRoutines, Icons.Rounded.Bolt, Icons.Outlined.Bolt),
            NavDestinationItem(ROUTE_BRIDGE, strings.navBridge, Icons.Rounded.DevicesOther, Icons.Outlined.DevicesOther),
            NavDestinationItem(ROUTE_STUDIO, strings.navStudio, Icons.Rounded.Tune, Icons.Outlined.Tune)
        )

        fun navigateTo(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(ObsidianNight, DeepCarbon, ObsidianNight))
                )
        ) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = DeepCarbon,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.Black,
                                        selectedTextColor = accent.primary,
                                        indicatorColor = accent.primary,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = DeepCarbon,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.Black,
                                        selectedTextColor = accent.primary,
                                        indicatorColor = accent.primary,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1060.dp)
                        ) {
                            TopTelemetryHud(
                                settings = settings,
                                accessibilityActive = telemetry.accessibilityBridgeActive,
                                strings = strings,
                                onToggleLanguage = viewModel::toggleLanguage
                            )

                            LiveExecutionBar(
                                state = activeExecution,
                                strings = strings,
                                onTogglePause = viewModel::togglePauseExecution,
                                onStop = viewModel::stopExecution
                            )

                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_DECK,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(ROUTE_DECK) {
                                    CommandDeckScreen(
                                        settings = settings,
                                        strings = strings,
                                        selectedMode = selectedMode,
                                        agentPhase = agentPhase,
                                        entries = entries,
                                        promptInput = promptInput,
                                        attachedBitmap = attachedBitmap,
                                        isListening = isListening,
                                        phoneMirror = phoneMirror,
                                        telemetry = telemetry,
                                        onSelectMode = viewModel::setMode,
                                        onPromptChange = viewModel::updatePromptInput,
                                        onSubmitCommand = viewModel::submitCommand,
                                        onAttachImageUri = viewModel::attachImageUri,
                                        onClearImage = viewModel::clearAttachedImage,
                                        onStartVoice = viewModel::startVoiceCapture,
                                        onStopVoice = viewModel::stopVoiceCapture,
                                        onRunAllSteps = viewModel::executePlan,
                                        onRunSingleStep = viewModel::executeSingleStep,
                                        onDismissError = viewModel::clearErrorState,
                                        onVoicePermissionDenied = {
                                            viewModel.showMessage(
                                                if (settings.language == AppLanguage.AR) "يرجى منح إذن الميكروفون للأوامر الصوتية"
                                                else "Microphone permission is required for voice commands"
                                            )
                                        },
                                        onOpenSystemKeyboardSettings = {
                                            viewModel.openSystemPanel("keyboard")
                                        },
                                        onTogglePhoneMirror = viewModel::togglePhoneMirrorVisibility,
                                        onToggleExternalLaunch = viewModel::setLaunchExternalApps,
                                        onSelectPhoneApp = viewModel::selectPhoneMirrorApp
                                    )
                                }
                                composable(ROUTE_ROUTINES) {
                                    RoutinesScreen(
                                        settings = settings,
                                        strings = strings,
                                        routines = routines,
                                        isGeneratingRoutine = isGeneratingRoutine,
                                        onRunRoutine = { routine ->
                                            viewModel.runRoutine(routine) { navigateTo(ROUTE_DECK) }
                                        },
                                        onAddCustomRoutine = viewModel::addCustomRoutine,
                                        onGenerateRoutineWithAi = viewModel::generateAndSaveRoutine,
                                        onDeleteRoutine = viewModel::deleteRoutine,
                                        onShowMessage = viewModel::showMessage
                                    )
                                }
                                composable(ROUTE_BRIDGE) {
                                    BridgeScreen(
                                        settings = settings,
                                        strings = strings,
                                        telemetry = telemetry,
                                        onRefreshTelemetry = viewModel::refreshTelemetry,
                                        onToggleFlashlight = viewModel::toggleFlashlight,
                                        onMediaVolumeChange = viewModel::setMediaVolume,
                                        onRingVolumeChange = viewModel::setRingVolume,
                                        onOpenPanel = viewModel::openSystemPanel,
                                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings
                                    )
                                }
                                composable(ROUTE_STUDIO) {
                                    StudioScreen(
                                        settings = settings,
                                        strings = strings,
                                        onSelectAccent = viewModel::setAccentTheme,
                                        onSelectOrbStyle = viewModel::setOrbStyle,
                                        onSelectFont = viewModel::setFontChoice,
                                        onFloatingOrbToggle = viewModel::setFloatingOrbEnabled,
                                        onOrbGlowToggle = viewModel::setOrbGlowEnabled,
                                        onWakeWordConfigChange = viewModel::setWakeWordConfig,
                                        onTtsToggle = viewModel::setTtsEnabled,
                                        onSelectEngine = viewModel::setEngineMode,
                                        onUpdateByok = viewModel::updateByokConfig,
                                        onEphemeralToggle = viewModel::setEphemeralPrivacy,
                                        onAutoExecuteToggle = viewModel::setAutoExecuteSteps,
                                        onNukeSession = viewModel::clearSession,
                                        onToggleLanguage = viewModel::toggleLanguage
                                    )
                                }
                            }
                        }

                        if (settings.floatingOrbEnabled) {
                            FloatingPulseOrb(
                                orbStyle = settings.orbStyle,
                                glowEnabled = settings.orbGlowEnabled,
                                onClick = { showQuickOrbSheet = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 92.dp)
                            )
                        }
                    }
                }
            }

            if (showQuickOrbSheet) {
                var orbPrompt by remember { mutableStateOf("") }
                var showOrbArabicKb by remember { mutableStateOf(true) }
                val keyboardController = LocalSoftwareKeyboardController.current
                ModalBottomSheet(
                    onDismissRequest = { showQuickOrbSheet = false },
                    containerColor = TacticalSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.quickOrbTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (showOrbArabicKb) accent.container else TacticalSurfaceElevated,
                                border = BorderStroke(1.dp, if (showOrbArabicKb) accent.primary else TacticalBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        showOrbArabicKb = !showOrbArabicKb
                                        if (showOrbArabicKb) keyboardController?.hide()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Keyboard,
                                        contentDescription = "Arabic Keyboard",
                                        tint = if (showOrbArabicKb) accent.primary else TextSecondary,
                                        modifier = Modifier.height(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "عربي",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (showOrbArabicKb) accent.primary else TextSecondary
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = orbPrompt,
                            onValueChange = { orbPrompt = it },
                            placeholder = { Text(strings.promptPlaceholder) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )
                        if (showOrbArabicKb) {
                            ArabicOnScreenKeyboard(
                                onKeyPress = { ch -> orbPrompt += ch },
                                onBackspace = {
                                    if (orbPrompt.isNotEmpty()) orbPrompt = orbPrompt.dropLast(1)
                                },
                                onSpace = { orbPrompt += " " },
                                onSubmit = {
                                    if (orbPrompt.isNotBlank()) {
                                        viewModel.submitCommand(orbPrompt)
                                        showQuickOrbSheet = false
                                        navigateTo(ROUTE_DECK)
                                    }
                                },
                                onClose = { showOrbArabicKb = false }
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (orbPrompt.isNotBlank()) {
                                            viewModel.submitCommand(orbPrompt)
                                            showQuickOrbSheet = false
                                            navigateTo(ROUTE_DECK)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.primary,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(strings.sendAction)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
