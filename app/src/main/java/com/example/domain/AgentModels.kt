package com.example.domain

import android.graphics.Bitmap
import java.util.UUID

enum class AppLanguage {
    AR, EN
}

enum class AgentMode {
    INSTANT,
    PLANNING,
    VISION
}

enum class AccentTheme(val id: String, val labelAr: String, val labelEn: String) {
    EMERALD_PULSE("emerald", "نبض الزمرد", "Emerald Pulse"),
    SOLAR_AMBER("amber", "كهرمان شمسي", "Solar Amber"),
    PLASMA_CYAN("cyan", "سماوي بلازما", "Plasma Cyan"),
    CRIMSON_CORE("crimson", "نواة قرمزية", "Crimson Core")
}

enum class OrbStyle(val id: String, val labelAr: String, val labelEn: String) {
    PULSE_RING("ring", "حلقة نبض", "Pulse Ring"),
    HEX_CORE("hex", "نواة سداسية", "Hex Core"),
    MINIMAL_DOT("dot", "نقطة مركزة", "Minimal Dot")
}

enum class AppFontChoice(val id: String, val labelAr: String, val labelEn: String) {
    CAIRO("cairo", "خط القاهرة", "Cairo Geometric"),
    SPACE_GROTESK("space", "سبيس غروتيسك", "Space Grotesk"),
    JETBRAINS_MONO("mono", "أحادي المسافة", "JetBrains Mono")
}

enum class AiEngineMode(val id: String, val labelAr: String, val labelEn: String, val modelId: String) {
    GEMINI_HYDROGEN("hydrogen", "Gemini 4 Hydrogen (الافتراضي)", "Gemini 4 Hydrogen (Default)", "gemini-4-hydrogen"),
    GEMINI_FLASH_LITE("flash_lite", "Gemini 3.5 Flash-Lite (فائق السرعة)", "Gemini 3.5 Flash-Lite (Ultra Fast)", "gemini-3.5-flash-lite")
}

enum class ActionType(val wireName: String) {
    OPEN_APP("OPEN_APP"),
    WEB_SEARCH("WEB_SEARCH"),
    OPEN_URL("OPEN_URL"),
    CALL_CONTACT("CALL_CONTACT"),
    SEND_SMS("SEND_SMS"),
    SEND_EMAIL("SEND_EMAIL"),
    CREATE_CALENDAR_EVENT("CREATE_CALENDAR_EVENT"),
    SET_ALARM("SET_ALARM"),
    SET_TIMER("SET_TIMER"),
    NAVIGATE_MAPS("NAVIGATE_MAPS"),
    TOGGLE_FLASHLIGHT("TOGGLE_FLASHLIGHT"),
    SET_VOLUME("SET_VOLUME"),
    OPEN_SETTINGS("OPEN_SETTINGS"),
    COPY_CLIPBOARD("COPY_CLIPBOARD"),
    SPEAK_RESPONSE("SPEAK_RESPONSE"),
    WAIT_DELAY("WAIT_DELAY"),
    INFO_REPLY("INFO_REPLY");

    companion object {
        fun fromWire(value: String?): ActionType {
            val normalized = value?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.wireName == normalized } ?: INFO_REPLY
        }
    }
}

enum class StepStatus {
    PENDING,
    RUNNING,
    PAUSED,
    DONE,
    FAILED
}

data class ExecutionStep(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val actionType: ActionType,
    val target: String = "",
    val payload: String = "",
    val status: StepStatus = StepStatus.PENDING,
    val detailLog: String = ""
)

data class AgentEntry(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val mode: AgentMode,
    val attachedBitmap: Bitmap? = null,
    val engineLabel: String,
    val summary: String,
    val replyText: String,
    val steps: List<ExecutionStep> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

data class ActiveExecutionState(
    val entryId: String,
    val taskTitle: String,
    val currentStepIndex: Int,
    val totalSteps: Int,
    val currentStepLabel: String,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false
)

data class AutomationRoutine(
    val id: String = UUID.randomUUID().toString(),
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val prompt: String,
    val category: String,
    val isBuiltIn: Boolean = false
)

data class PulseSettings(
    val language: AppLanguage = AppLanguage.AR,
    val accentTheme: AccentTheme = AccentTheme.EMERALD_PULSE,
    val orbStyle: OrbStyle = OrbStyle.PULSE_RING,
    val fontChoice: AppFontChoice = AppFontChoice.CAIRO,
    val floatingOrbEnabled: Boolean = true,
    val orbGlowEnabled: Boolean = true,
    val engineMode: AiEngineMode = AiEngineMode.GEMINI_HYDROGEN,
    val byokEnabled: Boolean = false,
    val byokProviderName: String = "OpenAI / OpenRouter",
    val byokBaseUrl: String = "https://api.openai.com/v1/chat/completions",
    val byokApiKey: String = "",
    val byokModelName: String = "gpt-4o-mini",
    val wakeWord: String = "يا بلس",
    val wakeWordEnabled: Boolean = false,
    val ttsEnabled: Boolean = false,
    val ephemeralPrivacyMode: Boolean = true,
    val autoExecuteSteps: Boolean = true
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val isNetworkOnline: Boolean = true,
    val flashlightOn: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val mediaVolume: Int = 5,
    val maxMediaVolume: Int = 15,
    val ringVolume: Int = 5,
    val maxRingVolume: Int = 7,
    val accessibilityBridgeActive: Boolean = false,
    val installedAppCount: Int = 0
)

sealed interface AgentPhase {
    data object Idle : AgentPhase
    data object Thinking : AgentPhase
    data class Streaming(val text: String) : AgentPhase
    data class Error(val message: String) : AgentPhase
}

enum class PhoneAppScreen {
    HOME,
    MESSAGES,
    MAPS,
    CLOCK,
    CALENDAR,
    BROWSER,
    DIALER,
    SETTINGS,
    TORCH_CONTROLS
}

data class PhoneMirrorState(
    val isVisible: Boolean = true,
    val launchExternalApps: Boolean = false,
    val activeApp: PhoneAppScreen = PhoneAppScreen.HOME,
    val headerTitle: String = "PulseOS",
    val targetLabel: String = "",
    val typedText: String = "",
    val cursorX: Float = 0.5f,
    val cursorY: Float = 0.5f,
    val isTapping: Boolean = false,
    val statusOverlay: String = "",
    val alarmTime: String? = null,
    val timerMinutes: Int? = null
)
