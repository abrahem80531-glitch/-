package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AccentTheme
import com.example.domain.AiEngineMode
import com.example.domain.AppFontChoice
import com.example.domain.AppLanguage
import com.example.domain.AutomationRoutine
import com.example.domain.OrbStyle
import com.example.domain.PulseSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.pulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsetap_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ACCENT = stringPreferencesKey("accent_theme")
        val ORB_STYLE = stringPreferencesKey("orb_style")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FLOATING_ORB = booleanPreferencesKey("floating_orb_enabled")
        val ORB_GLOW = booleanPreferencesKey("orb_glow_enabled")
        val ENGINE_MODE = stringPreferencesKey("engine_mode")
        val BYOK_ENABLED = booleanPreferencesKey("byok_enabled")
        val BYOK_PROVIDER = stringPreferencesKey("byok_provider")
        val BYOK_URL = stringPreferencesKey("byok_url")
        val BYOK_KEY = stringPreferencesKey("byok_key")
        val BYOK_MODEL = stringPreferencesKey("byok_model")
        val WAKE_WORD = stringPreferencesKey("wake_word")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val EPHEMERAL_PRIVACY = booleanPreferencesKey("ephemeral_privacy")
        val AUTO_EXECUTE = booleanPreferencesKey("auto_execute_steps")
        val CUSTOM_ROUTINES = stringPreferencesKey("custom_routines_json")
    }

    val settingsFlow: Flow<PulseSettings> = context.pulseDataStore.data.map { prefs ->
        PulseSettings(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.AR,
            accentTheme = prefs[Keys.ACCENT]?.let { id -> AccentTheme.entries.firstOrNull { it.id == id } } ?: AccentTheme.EMERALD_PULSE,
            orbStyle = prefs[Keys.ORB_STYLE]?.let { id -> OrbStyle.entries.firstOrNull { it.id == id } } ?: OrbStyle.PULSE_RING,
            fontChoice = prefs[Keys.FONT_CHOICE]?.let { id -> AppFontChoice.entries.firstOrNull { it.id == id } } ?: AppFontChoice.CAIRO,
            floatingOrbEnabled = prefs[Keys.FLOATING_ORB] ?: true,
            orbGlowEnabled = prefs[Keys.ORB_GLOW] ?: true,
            engineMode = prefs[Keys.ENGINE_MODE]?.let { id -> AiEngineMode.entries.firstOrNull { it.id == id } } ?: AiEngineMode.GEMINI_HYDROGEN,
            byokEnabled = prefs[Keys.BYOK_ENABLED] ?: false,
            byokProviderName = prefs[Keys.BYOK_PROVIDER] ?: "OpenAI / OpenRouter",
            byokBaseUrl = prefs[Keys.BYOK_URL] ?: "https://api.openai.com/v1/chat/completions",
            byokApiKey = prefs[Keys.BYOK_KEY] ?: "",
            byokModelName = prefs[Keys.BYOK_MODEL] ?: "gpt-4o-mini",
            wakeWord = prefs[Keys.WAKE_WORD] ?: "يا بلس",
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: false,
            ephemeralPrivacyMode = prefs[Keys.EPHEMERAL_PRIVACY] ?: true,
            autoExecuteSteps = prefs[Keys.AUTO_EXECUTE] ?: true
        )
    }

    val routinesFlow: Flow<List<AutomationRoutine>> = context.pulseDataStore.data.map { prefs ->
        val customJson = prefs[Keys.CUSTOM_ROUTINES].orEmpty()
        val customList = parseRoutines(customJson)
        builtInRoutines() + customList
    }

    suspend fun updateSettings(transform: (PulseSettings) -> PulseSettings) {
        context.pulseDataStore.edit { prefs ->
            val current = PulseSettings(
                language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.AR,
                accentTheme = prefs[Keys.ACCENT]?.let { id -> AccentTheme.entries.firstOrNull { it.id == id } } ?: AccentTheme.EMERALD_PULSE,
                orbStyle = prefs[Keys.ORB_STYLE]?.let { id -> OrbStyle.entries.firstOrNull { it.id == id } } ?: OrbStyle.PULSE_RING,
                fontChoice = prefs[Keys.FONT_CHOICE]?.let { id -> AppFontChoice.entries.firstOrNull { it.id == id } } ?: AppFontChoice.CAIRO,
                floatingOrbEnabled = prefs[Keys.FLOATING_ORB] ?: true,
                orbGlowEnabled = prefs[Keys.ORB_GLOW] ?: true,
                engineMode = prefs[Keys.ENGINE_MODE]?.let { id -> AiEngineMode.entries.firstOrNull { it.id == id } } ?: AiEngineMode.GEMINI_HYDROGEN,
                byokEnabled = prefs[Keys.BYOK_ENABLED] ?: false,
                byokProviderName = prefs[Keys.BYOK_PROVIDER] ?: "OpenAI / OpenRouter",
                byokBaseUrl = prefs[Keys.BYOK_URL] ?: "https://api.openai.com/v1/chat/completions",
                byokApiKey = prefs[Keys.BYOK_KEY] ?: "",
                byokModelName = prefs[Keys.BYOK_MODEL] ?: "gpt-4o-mini",
                wakeWord = prefs[Keys.WAKE_WORD] ?: "يا بلس",
                wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
                ttsEnabled = prefs[Keys.TTS_ENABLED] ?: false,
                ephemeralPrivacyMode = prefs[Keys.EPHEMERAL_PRIVACY] ?: true,
                autoExecuteSteps = prefs[Keys.AUTO_EXECUTE] ?: true
            )
            val next = transform(current)
            prefs[Keys.LANGUAGE] = next.language.name
            prefs[Keys.ACCENT] = next.accentTheme.id
            prefs[Keys.ORB_STYLE] = next.orbStyle.id
            prefs[Keys.FONT_CHOICE] = next.fontChoice.id
            prefs[Keys.FLOATING_ORB] = next.floatingOrbEnabled
            prefs[Keys.ORB_GLOW] = next.orbGlowEnabled
            prefs[Keys.ENGINE_MODE] = next.engineMode.id
            prefs[Keys.BYOK_ENABLED] = next.byokEnabled
            prefs[Keys.BYOK_PROVIDER] = next.byokProviderName
            prefs[Keys.BYOK_URL] = next.byokBaseUrl
            prefs[Keys.BYOK_KEY] = next.byokApiKey
            prefs[Keys.BYOK_MODEL] = next.byokModelName
            prefs[Keys.WAKE_WORD] = next.wakeWord
            prefs[Keys.WAKE_WORD_ENABLED] = next.wakeWordEnabled
            prefs[Keys.TTS_ENABLED] = next.ttsEnabled
            prefs[Keys.EPHEMERAL_PRIVACY] = next.ephemeralPrivacyMode
            prefs[Keys.AUTO_EXECUTE] = next.autoExecuteSteps
        }
    }

    suspend fun addCustomRoutine(routine: AutomationRoutine) {
        context.pulseDataStore.edit { prefs ->
            val current = parseRoutines(prefs[Keys.CUSTOM_ROUTINES].orEmpty()).toMutableList()
            current.add(0, routine.copy(isBuiltIn = false))
            prefs[Keys.CUSTOM_ROUTINES] = serializeRoutines(current)
        }
    }

    suspend fun deleteCustomRoutine(routineId: String) {
        context.pulseDataStore.edit { prefs ->
            val current = parseRoutines(prefs[Keys.CUSTOM_ROUTINES].orEmpty())
                .filterNot { it.id == routineId }
            prefs[Keys.CUSTOM_ROUTINES] = serializeRoutines(current)
        }
    }

    private fun parseRoutines(raw: String): List<AutomationRoutine> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                AutomationRoutine(
                    id = obj.getString("id"),
                    titleAr = obj.optString("titleAr", obj.optString("titleEn")),
                    titleEn = obj.optString("titleEn", obj.optString("titleAr")),
                    descriptionAr = obj.optString("descriptionAr"),
                    descriptionEn = obj.optString("descriptionEn"),
                    prompt = obj.getString("prompt"),
                    category = obj.optString("category", "Custom"),
                    isBuiltIn = false
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeRoutines(list: List<AutomationRoutine>): String {
        val array = JSONArray()
        list.forEach { routine ->
            array.put(
                JSONObject().apply {
                    put("id", routine.id)
                    put("titleAr", routine.titleAr)
                    put("titleEn", routine.titleEn)
                    put("descriptionAr", routine.descriptionAr)
                    put("descriptionEn", routine.descriptionEn)
                    put("prompt", routine.prompt)
                    put("category", routine.category)
                }
            )
        }
        return array.toString()
    }

    private fun builtInRoutines(): List<AutomationRoutine> = listOf(
        AutomationRoutine(
            id = "builtin_focus_shield",
            titleAr = "درع التركيز العميق",
            titleEn = "Deep Focus Shield",
            descriptionAr = "خفض صوت الوسائط، تفعيل عدم الإزعاج، وضبط مؤقت 25 دقيقة",
            descriptionEn = "Mute media volume, open DND controls, and set a 25m focus timer",
            prompt = "Mute media volume to 0, open Do Not Disturb settings, and start a 25-minute focus timer.",
            category = "Focus",
            isBuiltIn = true
        ),
        AutomationRoutine(
            id = "builtin_late_sms",
            titleAr = "رسالة تأخير + خرائط",
            titleEn = "Running Late + Maps",
            descriptionAr = "تجهيز رسالة SMS بالوصول خلال 10 دقائق وفتح الملاحة",
            descriptionEn = "Draft an SMS saying I'll be 10 mins late and open Maps navigation",
            prompt = "Draft an SMS message saying I am on my way and will arrive in 10 minutes, then open Google Maps.",
            category = "Comms",
            isBuiltIn = true
        ),
        AutomationRoutine(
            id = "builtin_night_torch",
            titleAr = "مهمة الطوارئ الليلية",
            titleEn = "Night Safety Torch",
            descriptionAr = "تشغيل الكشاف فوراً، رفع الصوت، وفتح شاشة الاتصال",
            descriptionEn = "Turn on flashlight immediately, raise ring volume, and open dialer",
            prompt = "Turn on the flashlight, set ring volume to max, and prepare the phone dialer.",
            category = "Hardware",
            isBuiltIn = true
        ),
        AutomationRoutine(
            id = "builtin_calendar_sync",
            titleAr = "جدولة اجتماع الغد",
            titleEn = "Schedule Meeting Sync",
            descriptionAr = "إنشاء حدث في التقويم وتلخيص خطة التحضير عبر البحث",
            descriptionEn = "Create a calendar meeting event and search best meeting agenda tips",
            prompt = "Create a calendar event titled Team Sync for tomorrow morning and search the web for concise meeting agenda templates.",
            category = "Productivity",
            isBuiltIn = true
        ),
        AutomationRoutine(
            id = "builtin_morning_pulse",
            titleAr = "إحاطة الصباح الذكية",
            titleEn = "Morning Briefing Pulse",
            descriptionAr = "ضبط منبه 7:30 صباحاً، البحث عن حالة الطقس، وفتح الأخبار",
            descriptionEn = "Set a 7:30 AM alarm, search local weather forecast, and summarize top priorities",
            prompt = "Set an alarm for 7:30 AM and search the web for today's weather forecast.",
            category = "Daily",
            isBuiltIn = true
        )
    )
}
