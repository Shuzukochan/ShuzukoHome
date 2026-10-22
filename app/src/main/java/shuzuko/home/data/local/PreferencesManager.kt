package shuzuko.home.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.domain.model.SmartLight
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

    fun getCustomLightName(entityId: String): String? {
        return prefs.getString("custom_light_name_$entityId", null)
    }

    fun saveCustomLightName(entityId: String, name: String) {
        if (name.isBlank()) {
            prefs.edit().remove("custom_light_name_$entityId").apply()
        } else {
            prefs.edit().putString("custom_light_name_$entityId", name.trim()).apply()
        }
    }

    fun loadCachedPowerMeterData(): PowerMeterData? {
        val str = prefs.getString("cached_power_meter_data", null) ?: return null
        return try {
            val json = JSONObject(str)
            PowerMeterData(
                powerWatts = json.optDouble("powerWatts", 0.0),
                totalEnergyKwh = json.optDouble("totalEnergyKwh", 0.0),
                todayKwh = json.optDouble("todayKwh", 0.0),
                monthKwh = json.optDouble("monthKwh", 0.0),
                dailyKwh = json.optDouble("dailyKwh", 0.0),
                voltage = if (json.has("voltage")) json.optDouble("voltage") else null,
                currentAmps = if (json.has("currentAmps")) json.optDouble("currentAmps") else null,
                powerFactor = if (json.has("powerFactor")) json.optDouble("powerFactor") else null,
                leakageCurrentMa = if (json.has("leakageCurrentMa")) json.optDouble("leakageCurrentMa") else null,
                temperatureC = if (json.has("temperatureC")) json.optDouble("temperatureC") else null,
                deviceStatus = json.optString("deviceStatus", "An toàn"),
                isSwitchOn = json.optBoolean("isSwitchOn", true),
                switchEntityId = json.optString("switchEntityId").takeIf { it.isNotBlank() },
                energyEntityId = json.optString("energyEntityId").takeIf { it.isNotBlank() },
                todayCostVnd = json.optLong("todayCostVnd", 0L),
                estimatedCostVnd = json.optLong("estimatedCostVnd", 0L),
                powerEntityName = json.optString("powerEntityName", "Công tơ điện"),
                lastUpdated = json.optString("lastUpdated", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveCachedPowerMeterData(data: PowerMeterData) {
        try {
            val json = JSONObject().apply {
                put("powerWatts", data.powerWatts)
                put("totalEnergyKwh", data.totalEnergyKwh)
                put("todayKwh", data.todayKwh)
                put("monthKwh", data.monthKwh)
                put("dailyKwh", data.dailyKwh)
                data.voltage?.let { put("voltage", it) }
                data.currentAmps?.let { put("currentAmps", it) }
                data.powerFactor?.let { put("powerFactor", it) }
                data.leakageCurrentMa?.let { put("leakageCurrentMa", it) }
                data.temperatureC?.let { put("temperatureC", it) }
                put("deviceStatus", data.deviceStatus)
                put("isSwitchOn", data.isSwitchOn)
                data.switchEntityId?.let { put("switchEntityId", it) }
                data.energyEntityId?.let { put("energyEntityId", it) }
                put("todayCostVnd", data.todayCostVnd)
                put("estimatedCostVnd", data.estimatedCostVnd)
                put("powerEntityName", data.powerEntityName)
                put("lastUpdated", data.lastUpdated)
            }
            prefs.edit().putString("cached_power_meter_data", json.toString()).apply()
        } catch (_: Exception) {}
    }

    fun loadCachedLights(): List<SmartLight> {
        val str = prefs.getString("cached_lights_list", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<SmartLight>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val rgbArr = obj.optJSONArray("rgbColor")
                val rgbList = if (rgbArr != null && rgbArr.length() >= 3) {
                    listOf(rgbArr.getInt(0), rgbArr.getInt(1), rgbArr.getInt(2))
                } else null

                list.add(
                    SmartLight(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        room = obj.optString("room", "Nhà thông minh"),
                        isOn = obj.optBoolean("isOn", false),
                        brightness = obj.optDouble("brightness", 1.0).toFloat(),
                        supportsBrightness = obj.optBoolean("supportsBrightness", true),
                        isMiot = obj.optBoolean("isMiot", false),
                        isLocalLan = obj.optBoolean("isLocalLan", false),
                        miotModel = obj.optString("miotModel").takeIf { it.isNotBlank() },
                        colorTemp = obj.optInt("colorTemp", -1).takeIf { it > 0 },
                        colorTempKelvin = obj.optInt("colorTempKelvin", -1).takeIf { it > 0 },
                        minKelvin = obj.optInt("minKelvin", 1700),
                        maxKelvin = obj.optInt("maxKelvin", 6500),
                        rgbColor = rgbList,
                        supportsColorTemp = obj.optBoolean("supportsColorTemp", false),
                        supportsRgb = obj.optBoolean("supportsRgb", false),
                        colorMode = obj.optString("colorMode").takeIf { it.isNotBlank() }
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCachedLights(lights: List<SmartLight>) {
        try {
            val arr = JSONArray()
            for (light in lights) {
                val obj = JSONObject().apply {
                    put("id", light.id)
                    put("name", light.name)
                    put("room", light.room)
                    put("isOn", light.isOn)
                    put("brightness", light.brightness.toDouble())
                    put("supportsBrightness", light.supportsBrightness)
                    put("isMiot", light.isMiot)
                    put("isLocalLan", light.isLocalLan)
                    light.miotModel?.let { put("miotModel", it) }
                    light.colorTemp?.let { put("colorTemp", it) }
                    light.colorTempKelvin?.let { put("colorTempKelvin", it) }
                    put("minKelvin", light.minKelvin)
                    put("maxKelvin", light.maxKelvin)
                    light.rgbColor?.let { rgb ->
                        put("rgbColor", JSONArray(rgb))
                    }
                    put("supportsColorTemp", light.supportsColorTemp)
                    put("supportsRgb", light.supportsRgb)
                    light.colorMode?.let { put("colorMode", it) }
                }
                arr.put(obj)
            }
            prefs.edit().putString("cached_lights_list", arr.toString()).apply()
        } catch (_: Exception) {}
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

