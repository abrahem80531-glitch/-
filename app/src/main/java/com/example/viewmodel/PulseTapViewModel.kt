package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AgentAiRepository
import com.example.data.SettingsRepository
import com.example.device.DeviceActionExecutor
import com.example.device.SpeechBridge
import com.example.domain.AccentTheme
import com.example.domain.ActionType
import com.example.domain.ActiveExecutionState
import com.example.domain.AgentEntry
import com.example.domain.AgentMode
import com.example.domain.AgentPhase
import com.example.domain.AiEngineMode
import com.example.domain.AppFontChoice
import com.example.domain.AppLanguage
import com.example.domain.AutomationRoutine
import com.example.domain.DeviceTelemetry
import com.example.domain.ExecutionStep
import com.example.domain.OrbStyle
import com.example.domain.PhoneAppScreen
import com.example.domain.PhoneMirrorState
import com.example.domain.PulseSettings
import com.example.domain.StepStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "PulseTapViewModel"

class PulseTapViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val aiRepo = AgentAiRepository()
    private val deviceExecutor = DeviceActionExecutor(application)

    val settings: StateFlow<PulseSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PulseSettings())

    val routines: StateFlow<List<AutomationRoutine>> = settingsRepo.routinesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _entries = MutableStateFlow<List<AgentEntry>>(emptyList())
    val entries: StateFlow<List<AgentEntry>> = _entries.asStateFlow()

    private val _selectedMode = MutableStateFlow(AgentMode.PLANNING)
    val selectedMode: StateFlow<AgentMode> = _selectedMode.asStateFlow()

    private val _agentPhase = MutableStateFlow<AgentPhase>(AgentPhase.Idle)
    val agentPhase: StateFlow<AgentPhase> = _agentPhase.asStateFlow()

    private val _activeExecution = MutableStateFlow<ActiveExecutionState?>(null)
    val activeExecution: StateFlow<ActiveExecutionState?> = _activeExecution.asStateFlow()

    private val _telemetry = MutableStateFlow(deviceExecutor.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _promptInput = MutableStateFlow("")
    val promptInput: StateFlow<String> = _promptInput.asStateFlow()

    private val _attachedBitmap = MutableStateFlow<Bitmap?>(null)
    val attachedBitmap: StateFlow<Bitmap?> = _attachedBitmap.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isGeneratingRoutine = MutableStateFlow(false)
    val isGeneratingRoutine: StateFlow<Boolean> = _isGeneratingRoutine.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _phoneMirror = MutableStateFlow(PhoneMirrorState())
    val phoneMirror: StateFlow<PhoneMirrorState> = _phoneMirror.asStateFlow()

    private var executionJob: Job? = null
    private var isExecutionPaused = false

    private val speechBridge = SpeechBridge(
        context = application,
        onPartialText = { partial -> _promptInput.value = partial },
        onFinalText = { spoken ->
            val currentSettings = settings.value
            val cleanCommand = if (currentSettings.wakeWordEnabled && currentSettings.wakeWord.isNotBlank()) {
                spoken.replace(currentSettings.wakeWord, "", ignoreCase = true).trim().ifBlank { spoken }
            } else {
                spoken
            }
            _promptInput.value = cleanCommand
            submitCommand(cleanCommand)
        },
        onListeningChanged = { listening -> _isListening.value = listening },
        onError = { err -> _toastMessage.value = err }
    )

    fun setMode(mode: AgentMode) {
        _selectedMode.value = mode
    }

    fun updatePromptInput(text: String) {
        _promptInput.value = text
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showMessage(message: String) {
        _toastMessage.value = message
    }

    fun togglePhoneMirrorVisibility() {
        _phoneMirror.update { it.copy(isVisible = !it.isVisible) }
    }

    fun setLaunchExternalApps(enabled: Boolean) {
        _phoneMirror.update { it.copy(launchExternalApps = enabled) }
    }

    fun selectPhoneMirrorApp(screen: PhoneAppScreen) {
        _phoneMirror.update {
            it.copy(
                activeApp = screen,
                headerTitle = when (screen) {
                    PhoneAppScreen.HOME -> "PulseOS"
                    PhoneAppScreen.MESSAGES -> "Messages"
                    PhoneAppScreen.MAPS -> "Maps"
                    PhoneAppScreen.CLOCK -> "Clock"
                    PhoneAppScreen.CALENDAR -> "Calendar"
                    PhoneAppScreen.BROWSER -> "Browser"
                    PhoneAppScreen.DIALER -> "Dialer"
                    PhoneAppScreen.SETTINGS -> "Settings"
                    PhoneAppScreen.TORCH_CONTROLS -> "Controls"
                },
                statusOverlay = ""
            )
        }
    }

    fun attachImageUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = getApplication<Application>().contentResolver
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri)) { decoder, _, _ ->
                            decoder.isMutableRequired = true
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(cr, uri)
                    }
                }.getOrNull()
            }
            if (bmp != null) {
                _attachedBitmap.value = bmp
                _selectedMode.value = AgentMode.VISION
            } else {
                _toastMessage.value = "Could not load selected image"
            }
        }
    }

    fun clearAttachedImage() {
        _attachedBitmap.value = null
    }

    fun startVoiceCapture() {
        speechBridge.startListening(settings.value.language)
    }

    fun stopVoiceCapture() {
        speechBridge.stopListening()
    }

    fun refreshTelemetry() {
        _telemetry.value = deviceExecutor.readTelemetry()
    }

    fun submitCommand(overridePrompt: String? = null) {
        val rawText = (overridePrompt ?: _promptInput.value).trim()
        val image = _attachedBitmap.value
        if (rawText.isBlank() && image == null) return

        val effectivePrompt = rawText.ifBlank {
            if (settings.value.language == AppLanguage.AR) "حلل هذه الصورة واقترح الخطوات المناسبة"
            else "Analyze this screen image and suggest actionable steps"
        }

        val mode = if (image != null) AgentMode.VISION else _selectedMode.value
        if (overridePrompt == null) {
            _promptInput.value = ""
            _attachedBitmap.value = null
        }

        viewModelScope.launch {
            _agentPhase.value = AgentPhase.Thinking
            try {
                val currentSettings = settings.value
                val result = aiRepo.runAgentCommand(
                    prompt = effectivePrompt,
                    mode = mode,
                    settings = currentSettings,
                    bitmap = image,
                    onStreamingText = { partial ->
                        _agentPhase.value = AgentPhase.Streaming(partial)
                    }
                )
                val entry = AgentEntry(
                    prompt = effectivePrompt,
                    mode = mode,
                    attachedBitmap = image,
                    engineLabel = result.engineLabel,
                    summary = result.summary,
                    replyText = result.replyText,
                    steps = result.steps
                )
                _entries.update { listOf(entry) + it }
                _agentPhase.value = AgentPhase.Idle

                if (currentSettings.ttsEnabled && result.replyText.isNotBlank()) {
                    speechBridge.speak(result.replyText, currentSettings.language)
                }
                if (currentSettings.autoExecuteSteps && result.steps.isNotEmpty()) {
                    executePlan(entry.id)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command timed out", e)
                val msg = "Request timed out. Check connection and try again."
                _agentPhase.value = AgentPhase.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI agent command failed", e)
                val msg = e.localizedMessage ?: "Agent execution failed."
                _agentPhase.value = AgentPhase.Error(msg)
                _entries.update {
                    listOf(
                        AgentEntry(
                            prompt = effectivePrompt,
                            mode = mode,
                            attachedBitmap = image,
                            engineLabel = "Error",
                            summary = "Execution interrupted",
                            replyText = msg,
                            isError = true
                        )
                    ) + it
                }
            }
        }
    }

    fun executePlan(entryId: String) {
        val entry = _entries.value.firstOrNull { it.id == entryId } ?: return
        if (entry.steps.isEmpty()) return

        executionJob?.cancel()
        isExecutionPaused = false

        executionJob = viewModelScope.launch {
            val total = entry.steps.size
            for (index in entry.steps.indices) {
                while (isExecutionPaused) {
                    _activeExecution.update { it?.copy(isPaused = true) }
                    delay(180L)
                }
                val step = _entries.value.firstOrNull { it.id == entryId }?.steps?.getOrNull(index) ?: break
                _activeExecution.value = ActiveExecutionState(
                    entryId = entryId,
                    taskTitle = entry.summary,
                    currentStepIndex = index,
                    totalSteps = total,
                    currentStepLabel = step.title,
                    isPaused = false,
                    isCompleted = false
                )
                updateStepStatus(entryId, step.id, StepStatus.RUNNING, "")
                delay(220L)

                while (isExecutionPaused) {
                    updateStepStatus(entryId, step.id, StepStatus.PAUSED, "Paused")
                    _activeExecution.update { it?.copy(isPaused = true) }
                    delay(180L)
                }

                val outcome = runStepWithMirror(step, forceExternal = false)
                val finalStatus = if (outcome.success) StepStatus.DONE else StepStatus.FAILED
                updateStepStatus(entryId, step.id, finalStatus, outcome.logMessage)
                outcome.spokenText?.let { speechBridge.speak(it, settings.value.language) }
                refreshTelemetry()
                delay(300L)
            }

            _phoneMirror.update { it.copy(isTapping = false, statusOverlay = "") }
            _activeExecution.value = ActiveExecutionState(
                entryId = entryId,
                taskTitle = entry.summary,
                currentStepIndex = total,
                totalSteps = total,
                currentStepLabel = "",
                isPaused = false,
                isCompleted = true
            )
            delay(1800L)
            _activeExecution.value = null
        }
    }

    fun executeSingleStep(entryId: String, stepId: String) {
        val entry = _entries.value.firstOrNull { it.id == entryId } ?: return
        val step = entry.steps.firstOrNull { it.id == stepId } ?: return
        viewModelScope.launch {
            updateStepStatus(entryId, stepId, StepStatus.RUNNING, "")
            val outcome = runStepWithMirror(step, forceExternal = true)
            updateStepStatus(
                entryId,
                stepId,
                if (outcome.success) StepStatus.DONE else StepStatus.FAILED,
                outcome.logMessage
            )
            outcome.spokenText?.let { speechBridge.speak(it, settings.value.language) }
            refreshTelemetry()
            delay(250L)
            _phoneMirror.update { it.copy(isTapping = false, statusOverlay = "") }
        }
    }

    private suspend fun runStepWithMirror(
        step: ExecutionStep,
        forceExternal: Boolean
    ): com.example.device.ExecutionOutcome {
        val (targetScreen, cx, cy) = when (step.actionType) {
            ActionType.SEND_SMS, ActionType.SEND_EMAIL -> Triple(PhoneAppScreen.MESSAGES, 0.18f, 0.34f)
            ActionType.NAVIGATE_MAPS -> Triple(PhoneAppScreen.MAPS, 0.39f, 0.34f)
            ActionType.SET_ALARM, ActionType.SET_TIMER -> Triple(PhoneAppScreen.CLOCK, 0.61f, 0.34f)
            ActionType.CREATE_CALENDAR_EVENT -> Triple(PhoneAppScreen.CALENDAR, 0.82f, 0.34f)
            ActionType.WEB_SEARCH, ActionType.OPEN_URL -> Triple(PhoneAppScreen.BROWSER, 0.18f, 0.66f)
            ActionType.CALL_CONTACT -> Triple(PhoneAppScreen.DIALER, 0.39f, 0.66f)
            ActionType.TOGGLE_FLASHLIGHT -> Triple(PhoneAppScreen.TORCH_CONTROLS, 0.61f, 0.66f)
            ActionType.SET_VOLUME, ActionType.OPEN_SETTINGS -> Triple(PhoneAppScreen.SETTINGS, 0.82f, 0.66f)
            ActionType.OPEN_APP -> {
                val lower = step.target.lowercase()
                when {
                    "map" in lower || "خرائط" in lower -> Triple(PhoneAppScreen.MAPS, 0.39f, 0.34f)
                    "whatsapp" in lower || "sms" in lower || "رسائل" in lower || "واتساب" in lower -> Triple(PhoneAppScreen.MESSAGES, 0.18f, 0.34f)
                    "clock" in lower || "ساعة" in lower -> Triple(PhoneAppScreen.CLOCK, 0.61f, 0.34f)
                    "calendar" in lower || "تقويم" in lower -> Triple(PhoneAppScreen.CALENDAR, 0.82f, 0.34f)
                    else -> Triple(PhoneAppScreen.BROWSER, 0.18f, 0.66f)
                }
            }
            else -> Triple(_phoneMirror.value.activeApp, 0.5f, 0.5f)
        }

        // Step 1: Move cursor & animate tap
        _phoneMirror.update {
            it.copy(
                cursorX = cx,
                cursorY = cy,
                isTapping = true,
                statusOverlay = step.title
            )
        }
        delay(320L)

        // Step 2: Transition simulated screen & show live text
        val digits = "${step.target} ${step.payload}".split(":", " ")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val alarmStr = if (step.actionType == ActionType.SET_ALARM) {
            "%02d:%02d".format(digits.getOrNull(0)?.coerceIn(0, 23) ?: 7, digits.getOrNull(1)?.coerceIn(0, 59) ?: 30)
        } else null
        val timerMin = if (step.actionType == ActionType.SET_TIMER) {
            digits.firstOrNull()?.coerceIn(1, 720) ?: 10
        } else null

        _phoneMirror.update {
            it.copy(
                activeApp = targetScreen,
                headerTitle = step.target.ifBlank { targetScreen.name.lowercase().replaceFirstChar(Char::uppercase) },
                targetLabel = step.target,
                typedText = step.payload.ifBlank { step.target },
                isTapping = false,
                alarmTime = alarmStr ?: it.alarmTime,
                timerMinutes = timerMin ?: it.timerMinutes
            )
        }
        delay(220L)

        // Step 3: Execute hardware actions always; external Intents when enabled or forced
        val isHardwareOrInternal = step.actionType in setOf(
            ActionType.TOGGLE_FLASHLIGHT,
            ActionType.SET_VOLUME,
            ActionType.COPY_CLIPBOARD,
            ActionType.SPEAK_RESPONSE,
            ActionType.WAIT_DELAY,
            ActionType.INFO_REPLY
        )

        return if (isHardwareOrInternal || forceExternal || _phoneMirror.value.launchExternalApps) {
            deviceExecutor.executeStep(step)
        } else {
            com.example.device.ExecutionOutcome(
                success = true,
                logMessage = "Simulated in Phone View • ${step.actionType.wireName}"
            )
        }
    }

    fun togglePauseExecution() {
        isExecutionPaused = !isExecutionPaused
        _activeExecution.update { it?.copy(isPaused = isExecutionPaused) }
    }

    fun stopExecution() {
        executionJob?.cancel()
        executionJob = null
        isExecutionPaused = false
        _activeExecution.value = null
    }

    private fun updateStepStatus(entryId: String, stepId: String, status: StepStatus, log: String) {
        _entries.update { list ->
            list.map { entry ->
                if (entry.id != entryId) entry
                else entry.copy(
                    steps = entry.steps.map { step ->
                        if (step.id == stepId) step.copy(status = status, detailLog = log) else step
                    }
                )
            }
        }
    }

    fun runRoutine(routine: AutomationRoutine, onNavigateToDeck: () -> Unit) {
        onNavigateToDeck()
        _selectedMode.value = AgentMode.PLANNING
        submitCommand(routine.prompt)
    }

    fun addCustomRoutine(title: String, desc: String, prompt: String) {
        if (title.isBlank() || prompt.isBlank()) return
        viewModelScope.launch {
            settingsRepo.addCustomRoutine(
                AutomationRoutine(
                    titleAr = title,
                    titleEn = title,
                    descriptionAr = desc.ifBlank { prompt.take(60) },
                    descriptionEn = desc.ifBlank { prompt.take(60) },
                    prompt = prompt,
                    category = "Custom"
                )
            )
        }
    }

    fun generateAndSaveRoutine(idea: String, onComplete: () -> Unit) {
        if (idea.isBlank()) return
        viewModelScope.launch {
            _isGeneratingRoutine.value = true
            try {
                val routine = aiRepo.generateRoutineFromIdea(idea, settings.value)
                settingsRepo.addCustomRoutine(routine)
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate routine", e)
                _toastMessage.value = e.localizedMessage ?: "Failed to generate routine"
            } finally {
                _isGeneratingRoutine.value = false
            }
        }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch {
            settingsRepo.deleteCustomRoutine(id)
        }
    }

    fun toggleFlashlight() {
        val next = !_telemetry.value.flashlightOn
        val ok = deviceExecutor.setFlashlight(next)
        if (!ok) {
            _toastMessage.value = "Camera flash unavailable on this device"
        }
        refreshTelemetry()
    }

    fun setMediaVolume(level: Int) {
        deviceExecutor.setMediaVolume(level)
        refreshTelemetry()
    }

    fun setRingVolume(level: Int) {
        deviceExecutor.setRingVolume(level)
        refreshTelemetry()
    }

    fun openSystemPanel(panel: String) {
        deviceExecutor.openSystemPanel(panel)
    }

    fun openAccessibilitySettings() {
        deviceExecutor.openAccessibilitySettings()
    }

    fun clearSession() {
        stopExecution()
        _entries.value = emptyList()
        _agentPhase.value = AgentPhase.Idle
        _toastMessage.value = if (settings.value.language == AppLanguage.AR) {
            "تم مسح الجلسة بالكامل"
        } else {
            "Session purged immediately"
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            settingsRepo.updateSettings {
                val nextLang = if (it.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                it.copy(language = nextLang)
            }
        }
    }

    fun setAccentTheme(theme: AccentTheme) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(accentTheme = theme) } }
    }

    fun setOrbStyle(style: OrbStyle) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(orbStyle = style) } }
    }

    fun setFontChoice(choice: AppFontChoice) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(fontChoice = choice) } }
    }

    fun setFloatingOrbEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(floatingOrbEnabled = enabled) } }
    }

    fun setOrbGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(orbGlowEnabled = enabled) } }
    }

    fun setEngineMode(mode: AiEngineMode) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(engineMode = mode) } }
    }

    fun updateByokConfig(enabled: Boolean, url: String, key: String, model: String) {
        viewModelScope.launch {
            settingsRepo.updateSettings {
                it.copy(
                    byokEnabled = enabled,
                    byokBaseUrl = url,
                    byokApiKey = key,
                    byokModelName = model
                )
            }
        }
    }

    fun setWakeWordConfig(enabled: Boolean, phrase: String) {
        viewModelScope.launch {
            settingsRepo.updateSettings {
                it.copy(wakeWordEnabled = enabled, wakeWord = phrase)
            }
        }
    }

    fun setTtsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(ttsEnabled = enabled) } }
    }

    fun setEphemeralPrivacy(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(ephemeralPrivacyMode = enabled) } }
    }

    fun setAutoExecuteSteps(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateSettings { it.copy(autoExecuteSteps = enabled) } }
    }

    fun clearErrorState() {
        if (_agentPhase.value is AgentPhase.Error) {
            _agentPhase.value = AgentPhase.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (settings.value.ephemeralPrivacyMode) {
            _entries.value = emptyList()
        }
        speechBridge.release()
    }
}
