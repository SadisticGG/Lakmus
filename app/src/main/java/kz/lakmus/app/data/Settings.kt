package kz.lakmus.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kz.lakmus.app.BuildConfig

enum class ThemeMode(val title: String) { SYSTEM("Как в системе"), LIGHT("Светлая"), DARK("Тёмная") }

data class AppSettings(
    val useAi: Boolean = true,
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val notifications: Boolean = true,
    val onboarded: Boolean = false,
) {
    /** Ключ из настроек, а если пусто — из local.properties. */
    val effectiveKey get() = apiKey.ifBlank { BuildConfig.GEMINI_API_KEY }
    val aiAvailable get() = useAi && effectiveKey.isNotBlank()

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash"
    }
}

/** Настройки на SharedPreferences с реактивным StateFlow. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()
    val current get() = _state.value

    private fun read() = AppSettings(
        useAi = prefs.getBoolean("useAi", true),
        apiKey = prefs.getString("apiKey", "") ?: "",
        model = prefs.getString("model", AppSettings.DEFAULT_MODEL) ?: AppSettings.DEFAULT_MODEL,
        theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM),
        notifications = prefs.getBoolean("notifications", true),
        onboarded = prefs.getBoolean("onboarded", false),
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_state.value)
        prefs.edit()
            .putBoolean("useAi", s.useAi)
            .putString("apiKey", s.apiKey.trim())
            .putString("model", s.model.trim().ifBlank { AppSettings.DEFAULT_MODEL })
            .putString("theme", s.theme.name)
            .putBoolean("notifications", s.notifications)
            .putBoolean("onboarded", s.onboarded)
            .apply()
        _state.value = s
    }
}
