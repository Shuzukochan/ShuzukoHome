package shuzuko.home.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.User

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("shuzuko_home_prefs", Context.MODE_PRIVATE)

    private val _currentUserFlow = MutableStateFlow(loadUser())
    val currentUserFlow: StateFlow<User?> = _currentUserFlow.asStateFlow()

    private val _haConfigFlow = MutableStateFlow(loadHaConfig())
    val haConfigFlow: StateFlow<HomeAssistantConfig?> = _haConfigFlow.asStateFlow()

    private val _themeModeFlow = MutableStateFlow(loadThemeMode())
    val themeModeFlow: StateFlow<AppThemeMode> = _themeModeFlow.asStateFlow()

    init {
        // Dọn dẹp sạch sẽ các key lưu tạm số điện trước đây (đảm bảo không còn dữ liệu local nào)
        prefs.edit().apply {
            remove("daily_energy_snapshots")
            remove("month_start_date")
            remove("month_start_kwh")
            remove("last_total_kwh")
            apply()
        }
    }

    private fun loadThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        return try {
            AppThemeMode.valueOf(saved)
        } catch (_: Exception) {
            AppThemeMode.SYSTEM
        }
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeModeFlow.value = mode
    }

    private fun loadUser(): User? {
        val uid = prefs.getString(KEY_UID, null)
        if (uid != null) {
            if (uid.startsWith("demo_") || uid.startsWith("usr_")) {
                clearUser()
                return null
            }
            val phone = prefs.getString(KEY_PHONE, "") ?: ""
            val name = prefs.getString(KEY_NAME, "") ?: ""
            val haUrl = prefs.getString(KEY_HA_URL, "") ?: ""
            return User(
                uid = uid,
                phoneNumber = phone,
                displayName = name,
                isHomeAssistantConnected = haUrl.isNotBlank(),
                haBaseUrl = haUrl
            )
        }

        try {
            val fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            if (fbUser != null && !fbUser.displayName.isNullOrBlank()) {
                val restored = User(
                    uid = fbUser.uid,
                    phoneNumber = fbUser.phoneNumber ?: "",
                    displayName = fbUser.displayName ?: "",
                    isHomeAssistantConnected = false,
                    haBaseUrl = ""
                )
                saveUser(restored)
                return restored
            }
        } catch (_: Exception) {}

        return null
    }

    private fun loadHaConfig(): HomeAssistantConfig? {
        val url = prefs.getString(KEY_HA_URL, null) ?: return null
        val token = prefs.getString(KEY_HA_TOKEN, "") ?: ""
        return HomeAssistantConfig(
            serverUrl = url,
            accessToken = token,
            isConnected = url.isNotBlank() && token.isNotBlank(),
            serverVersion = prefs.getString(KEY_HA_VERSION, "2026.3.0") ?: ""
        )
    }

    fun saveUser(user: User) {
        prefs.edit().apply {
            putString(KEY_UID, user.uid)
            putString(KEY_PHONE, user.phoneNumber)
            putString(KEY_NAME, user.displayName)
            putString(KEY_HA_URL, user.haBaseUrl)
            apply()
        }
        _currentUserFlow.value = user
    }

    fun clearUser() {
        prefs.edit().apply {
            remove(KEY_UID)
            remove(KEY_PHONE)
            remove(KEY_NAME)
            apply()
        }
        _currentUserFlow.value = null
    }

    fun saveHaConfig(config: HomeAssistantConfig) {
        prefs.edit().apply {
            putString(KEY_HA_URL, config.serverUrl)
            putString(KEY_HA_TOKEN, config.accessToken)
            putString(KEY_HA_VERSION, config.serverVersion)
            apply()
        }
        _haConfigFlow.value = config
    }

    fun clearHaConfig() {
        prefs.edit().apply {
            remove(KEY_HA_URL)
            remove(KEY_HA_TOKEN)
            remove(KEY_HA_VERSION)
            apply()
        }
        _haConfigFlow.value = null
    }

    companion object {
        private const val KEY_UID = "user_uid"
        private const val KEY_PHONE = "user_phone"
        private const val KEY_NAME = "user_name"
        private const val KEY_HA_URL = "ha_server_url"
        private const val KEY_HA_TOKEN = "ha_access_token"
        private const val KEY_HA_VERSION = "ha_server_version"
        private const val KEY_THEME_MODE = "app_theme_mode"
    }
}
