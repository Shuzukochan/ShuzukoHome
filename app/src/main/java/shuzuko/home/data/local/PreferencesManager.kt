package shuzuko.home.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.ElectricityPricingConfig
import shuzuko.home.domain.model.ElectricityPricingMode
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.domain.model.RouterData
import shuzuko.home.domain.model.ScaleWeightRecord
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

    private val _electricPricingFlow = MutableStateFlow(loadElectricPricingConfig())
    val electricPricingFlow: StateFlow<ElectricityPricingConfig> = _electricPricingFlow.asStateFlow()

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

    private fun loadElectricPricingConfig(): ElectricityPricingConfig {
        val modeStr = prefs.getString(KEY_ELECTRIC_PRICING_MODE, ElectricityPricingMode.EVN_TIER.name)
        val mode = try {
            ElectricityPricingMode.valueOf(modeStr ?: ElectricityPricingMode.EVN_TIER.name)
        } catch (_: Exception) {
            ElectricityPricingMode.EVN_TIER
        }
        val fixedPrice = prefs.getFloat(KEY_ELECTRIC_FIXED_PRICE, 3800f).toDouble()
        return ElectricityPricingConfig(mode = mode, fixedPricePerKwh = fixedPrice)
    }

    fun saveElectricPricingConfig(config: ElectricityPricingConfig) {
        prefs.edit()
            .putString(KEY_ELECTRIC_PRICING_MODE, config.mode.name)
            .putFloat(KEY_ELECTRIC_FIXED_PRICE, config.fixedPricePerKwh.toFloat())
            .apply()
        _electricPricingFlow.value = config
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
                todayEnergyEntityId = json.optString("todayEnergyEntityId").takeIf { it.isNotBlank() },
                todayCostVnd = json.optLong("todayCostVnd", 0L),
                estimatedCostVnd = json.optLong("estimatedCostVnd", 0L),
                powerEntityName = json.optString("powerEntityName", "Công tơ điện"),
                lastUpdated = json.optString("lastUpdated", ""),
                selfTestEntityId = json.optString("selfTestEntityId").takeIf { it.isNotBlank() },
                isSelfTesting = json.optBoolean("isSelfTesting", false),
                lastSelfTestTime = json.optString("lastSelfTestTime").takeIf { it.isNotBlank() },
                childLockEntityId = json.optString("childLockEntityId").takeIf { it.isNotBlank() },
                isChildLockOn = json.optBoolean("isChildLockOn", false),
                leakageProtEntityId = json.optString("leakageProtEntityId").takeIf { it.isNotBlank() },
                isLeakageProtOn = json.optBoolean("isLeakageProtOn", true),
                leakageTripProtEntityId = json.optString("leakageTripProtEntityId").takeIf { it.isNotBlank() },
                isLeakageTripProtOn = json.optBoolean("isLeakageTripProtOn", true),
                buzzerEntityId = json.optString("buzzerEntityId").takeIf { it.isNotBlank() },
                isBuzzerOn = json.optBoolean("isBuzzerOn", true),
                displayEntityId = json.optString("displayEntityId").takeIf { it.isNotBlank() },
                isDisplayOn = json.optBoolean("isDisplayOn", true),
                frequencyHz = if (json.has("frequencyHz")) json.optDouble("frequencyHz") else null,
                leakageLimitMa = if (json.has("leakageLimitMa")) json.optDouble("leakageLimitMa") else null,
                leakageLimitEntityId = json.optString("leakageLimitEntityId").takeIf { it.isNotBlank() },
                overcurrentLimitA = if (json.has("overcurrentLimitA")) json.optDouble("overcurrentLimitA") else null,
                overcurrentLimitEntityId = json.optString("overcurrentLimitEntityId").takeIf { it.isNotBlank() },
                overvoltageLimitV = if (json.has("overvoltageLimitV")) json.optDouble("overvoltageLimitV") else null,
                overvoltageLimitEntityId = json.optString("overvoltageLimitEntityId").takeIf { it.isNotBlank() },
                undervoltageLimitV = if (json.has("undervoltageLimitV")) json.optDouble("undervoltageLimitV") else null,
                undervoltageLimitEntityId = json.optString("undervoltageLimitEntityId").takeIf { it.isNotBlank() },
                tempLimitC = if (json.has("tempLimitC")) json.optDouble("tempLimitC") else null,
                tempLimitEntityId = json.optString("tempLimitEntityId").takeIf { it.isNotBlank() },
                powerLimitW = if (json.has("powerLimitW")) json.optDouble("powerLimitW") else null,
                powerLimitEntityId = json.optString("powerLimitEntityId").takeIf { it.isNotBlank() },
                recloseDelaySeconds = if (json.has("recloseDelaySeconds")) json.optDouble("recloseDelaySeconds") else null,
                recloseDelayEntityId = json.optString("recloseDelayEntityId").takeIf { it.isNotBlank() },
                autoRecloseTimes = if (json.has("autoRecloseTimes")) json.optInt("autoRecloseTimes") else null,
                autoRecloseEntityId = json.optString("autoRecloseEntityId").takeIf { it.isNotBlank() },
                isAutoRecloseOn = if (json.has("isAutoRecloseOn")) json.optBoolean("isAutoRecloseOn") else null,
                autoRecloseSwitchEntityId = json.optString("autoRecloseSwitchEntityId").takeIf { it.isNotBlank() },
                overcurrentProtEntityId = json.optString("overcurrentProtEntityId").takeIf { it.isNotBlank() },
                isOvercurrentProtOn = if (json.has("isOvercurrentProtOn")) json.optBoolean("isOvercurrentProtOn") else true,
                overvoltageProtEntityId = json.optString("overvoltageProtEntityId").takeIf { it.isNotBlank() },
                isOvervoltageProtOn = if (json.has("isOvervoltageProtOn")) json.optBoolean("isOvervoltageProtOn") else true,
                undervoltageProtEntityId = json.optString("undervoltageProtEntityId").takeIf { it.isNotBlank() },
                isUndervoltageProtOn = if (json.has("isUndervoltageProtOn")) json.optBoolean("isUndervoltageProtOn") else true,
                tempProtEntityId = json.optString("tempProtEntityId").takeIf { it.isNotBlank() },
                isTempProtOn = if (json.has("isTempProtOn")) json.optBoolean("isTempProtOn") else true,
                powerProtEntityId = json.optString("powerProtEntityId").takeIf { it.isNotBlank() },
                isPowerProtOn = if (json.has("isPowerProtOn")) json.optBoolean("isPowerProtOn") else true,
                lastFaultReason = json.optString("lastFaultReason").takeIf { it.isNotBlank() },
                lastFaultEntityId = json.optString("lastFaultEntityId").takeIf { it.isNotBlank() }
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
                data.frequencyHz?.let { put("frequencyHz", it) }
                put("deviceStatus", data.deviceStatus)
                put("isSwitchOn", data.isSwitchOn)
                data.switchEntityId?.let { put("switchEntityId", it) }
                data.energyEntityId?.let { put("energyEntityId", it) }
                data.todayEnergyEntityId?.let { put("todayEnergyEntityId", it) }
                put("todayCostVnd", data.todayCostVnd)
                put("estimatedCostVnd", data.estimatedCostVnd)
                put("powerEntityName", data.powerEntityName)
                put("lastUpdated", data.lastUpdated)
                data.selfTestEntityId?.let { put("selfTestEntityId", it) }
                put("isSelfTesting", data.isSelfTesting)
                data.lastSelfTestTime?.let { put("lastSelfTestTime", it) }
                data.childLockEntityId?.let { put("childLockEntityId", it) }
                put("isChildLockOn", data.isChildLockOn)
                data.leakageProtEntityId?.let { put("leakageProtEntityId", it) }
                put("isLeakageProtOn", data.isLeakageProtOn)
                data.leakageTripProtEntityId?.let { put("leakageTripProtEntityId", it) }
                put("isLeakageTripProtOn", data.isLeakageTripProtOn)
                data.buzzerEntityId?.let { put("buzzerEntityId", it) }
                put("isBuzzerOn", data.isBuzzerOn)
                data.displayEntityId?.let { put("displayEntityId", it) }
                put("isDisplayOn", data.isDisplayOn)
                data.leakageLimitMa?.let { put("leakageLimitMa", it) }
                data.leakageLimitEntityId?.let { put("leakageLimitEntityId", it) }
                data.overcurrentLimitA?.let { put("overcurrentLimitA", it) }
                data.overcurrentLimitEntityId?.let { put("overcurrentLimitEntityId", it) }
                data.overvoltageLimitV?.let { put("overvoltageLimitV", it) }
                data.overvoltageLimitEntityId?.let { put("overvoltageLimitEntityId", it) }
                data.undervoltageLimitV?.let { put("undervoltageLimitV", it) }
                data.undervoltageLimitEntityId?.let { put("undervoltageLimitEntityId", it) }
                data.tempLimitC?.let { put("tempLimitC", it) }
                data.tempLimitEntityId?.let { put("tempLimitEntityId", it) }
                data.powerLimitW?.let { put("powerLimitW", it) }
                data.powerLimitEntityId?.let { put("powerLimitEntityId", it) }
                data.recloseDelaySeconds?.let { put("recloseDelaySeconds", it) }
                data.recloseDelayEntityId?.let { put("recloseDelayEntityId", it) }
                data.autoRecloseTimes?.let { put("autoRecloseTimes", it) }
                data.autoRecloseEntityId?.let { put("autoRecloseEntityId", it) }
                data.isAutoRecloseOn?.let { put("isAutoRecloseOn", it) }
                data.autoRecloseSwitchEntityId?.let { put("autoRecloseSwitchEntityId", it) }
                data.overcurrentProtEntityId?.let { put("overcurrentProtEntityId", it) }
                put("isOvercurrentProtOn", data.isOvercurrentProtOn)
                data.overvoltageProtEntityId?.let { put("overvoltageProtEntityId", it) }
                put("isOvervoltageProtOn", data.isOvervoltageProtOn)
                data.undervoltageProtEntityId?.let { put("undervoltageProtEntityId", it) }
                put("isUndervoltageProtOn", data.isUndervoltageProtOn)
                data.tempProtEntityId?.let { put("tempProtEntityId", it) }
                put("isTempProtOn", data.isTempProtOn)
                data.powerProtEntityId?.let { put("powerProtEntityId", it) }
                put("isPowerProtOn", data.isPowerProtOn)
                data.lastFaultReason?.let { put("lastFaultReason", it) }
                data.lastFaultEntityId?.let { put("lastFaultEntityId", it) }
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

    fun loadCachedScaleData(): MijiaScaleData {
        val str = prefs.getString("cached_scale_data", null) ?: return MijiaScaleData()
        return try {
            val json = JSONObject(str)
            val trendArr = json.optJSONArray("trendHistory")
            val records = mutableListOf<ScaleWeightRecord>()
            if (trendArr != null) {
                for (i in 0 until trendArr.length()) {
                    val obj = trendArr.getJSONObject(i)
                    val rawLabel = obj.getString("dateLabel")
                    val normalizedLabel = if (rawLabel.contains("/")) {
                        val parts = rawLabel.split("/")
                        if (parts.size == 2 && (parts[1].toIntOrNull() ?: 0) > 12) {
                            "${parts[1]}/${parts[0]}"
                        } else rawLabel
                    } else rawLabel

                    records.add(
                        ScaleWeightRecord(
                            dateLabel = normalizedLabel,
                            weightKg = obj.optDouble("weightKg", 52.4),
                            timestamp = obj.optLong("timestamp", 0L),
                            fullTime = obj.optString("fullTime", ""),
                            bmi = obj.optDouble("bmi", 18.3),
                            bodyFatPercentage = obj.optDouble("bodyFatPercentage", 7.1),
                            muscleMassKg = obj.optDouble("muscleMassKg", 46.0),
                            bodyScore = obj.optInt("bodyScore", 82),
                            bodyWaterPercentage = obj.optDouble("bodyWaterPercentage", 67.9),
                            visceralFatRating = obj.optInt("visceralFatRating", 1),
                            metabolicAge = obj.optInt("metabolicAge", 19),
                            skeletalMuscleMassKg = obj.optDouble("skeletalMuscleMassKg", 25.8),
                            bodyCellMassKg = obj.optDouble("bodyCellMassKg", 32.8),
                            boneMineralMassKg = obj.optDouble("boneMineralMassKg", 2.6),
                            proteinPercentage = obj.optDouble("proteinPercentage", 19.8),
                            fatFreeBodyWeightKg = obj.optDouble("fatFreeBodyWeightKg", 48.7),
                            heartRateBpm = obj.optInt("heartRateBpm", 78),
                            ecwTbwRatio = obj.optDouble("ecwTbwRatio", 0.39),
                            bmrKcal = obj.optInt("bmrKcal", 1422),
                            bodyTypeVi = obj.optString("bodyTypeVi", "Mảnh mai")
                        )
                    )
                }
            }
            val rawTime = json.optString("lastMeasuredTime", "16/10/2026 00:49")
            val normalizedTime = if (rawTime.contains("/")) {
                val tParts = rawTime.trim().split(" ")
                val dParts = tParts[0].split("/")
                if (dParts.size == 3 && (dParts[1].toIntOrNull() ?: 0) > 12) {
                    val timeSuffix = if (tParts.size > 1) " " + tParts.drop(1).joinToString(" ") else ""
                    "${dParts[1]}/${dParts[0]}/${dParts[2]}$timeSuffix"
                } else rawTime
            } else rawTime

                val rawCachedType = json.optString("bodyType", "Lean")
                val (normalizedBt, normalizedBtVi) = shuzuko.home.domain.model.normalizeBodyType(
                    rawCachedType,
                    json.optDouble("bmi", 18.3),
                    json.optDouble("bodyFatPercentage", 7.1)
                )

                MijiaScaleData(
                    weightKg = json.optDouble("weightKg", 52.4),
                    lastMeasuredTime = normalizedTime,
                    weightStatus = json.optString("weightStatus", "Thiếu cân"),
                    weightStatusEn = json.optString("weightStatusEn", "Under"),
                    weightChangeDiffKg = json.optDouble("weightChangeDiffKg", 0.6),
                    weightChangeDays = json.optInt("weightChangeDays", 4),
                    bmi = json.optDouble("bmi", 18.3),
                    bodyFatPercentage = json.optDouble("bodyFatPercentage", 7.1),
                    muscleMassKg = json.optDouble("muscleMassKg", 46.0),
                    bodyScore = json.optInt("bodyScore", 82),
                    bodyScoreAdvice = json.optString("bodyScoreAdvice", MijiaScaleData().bodyScoreAdvice),
                    bodyWaterMassKg = json.optDouble("bodyWaterMassKg", 35.4),
                    fatMassKg = json.optDouble("fatMassKg", 3.6),
                    boneMineralMassKg = json.optDouble("boneMineralMassKg", 2.6),
                    proteinMassKg = json.optDouble("proteinMassKg", 10.0),
                    musclePercentage = json.optDouble("musclePercentage", 88.1),
                    bodyWaterPercentage = json.optDouble("bodyWaterPercentage", 67.9),
                    extracellularWaterKg = json.optDouble("extracellularWaterKg", 13.8),
                    intracellularWaterKg = json.optDouble("intracellularWaterKg", 21.6),
                    ecwTbwRatio = json.optDouble("ecwTbwRatio", 0.39),
                    proteinPercentage = json.optDouble("proteinPercentage", 19.8),
                    boneMineralPercentage = json.optDouble("boneMineralPercentage", 5.0),
                    skeletalMuscleMassKg = json.optDouble("skeletalMuscleMassKg", 25.6),
                    bodyCellMassKg = json.optDouble("bodyCellMassKg", 32.5),
                    visceralFatRating = json.optInt("visceralFatRating", 1),
                    bmrKcal = json.optInt("bmrKcal", 1418),
                    metabolicAge = json.optInt("metabolicAge", 19),
                    waistToHipRatio = json.optDouble("waistToHipRatio", 1.0),
                    bodyAgeYears = json.optInt("bodyAgeYears", 19),
                    fatFreeBodyWeightKg = json.optDouble("fatFreeBodyWeightKg", 48.5),
                    heartRateBpm = json.optInt("heartRateBpm", 78),
                    impedance = json.optDouble("impedance", 500.0),
                    bodyType = normalizedBt,
                    bodyTypeVi = normalizedBtVi,
                    standardWeightKg = json.optDouble("standardWeightKg", 62.3),
                    weightControlKg = json.optDouble("weightControlKg", 10.2),
                    fatControl = json.optString("fatControl", "Giữ nguyên cân nặng").replace(" (Keep weight)", ""),
                    muscleControlKg = json.optDouble("muscleControlKg", 4.5),
                    isConnected = json.optBoolean("isConnected", true),
                    trendHistory = if (records.isNotEmpty()) records else MijiaScaleData().trendHistory
                )
        } catch (_: Exception) {
            MijiaScaleData()
        }
    }

    fun saveCachedScaleData(data: MijiaScaleData) {
        try {
            val json = JSONObject().apply {
                put("weightKg", data.weightKg)
                put("lastMeasuredTime", data.lastMeasuredTime)
                put("weightStatus", data.weightStatus)
                put("weightStatusEn", data.weightStatusEn)
                put("weightChangeDiffKg", data.weightChangeDiffKg)
                put("weightChangeDays", data.weightChangeDays)
                put("bmi", data.bmi)
                put("bodyFatPercentage", data.bodyFatPercentage)
                put("muscleMassKg", data.muscleMassKg)
                put("bodyScore", data.bodyScore)
                put("bodyScoreAdvice", data.bodyScoreAdvice)
                put("bodyWaterMassKg", data.bodyWaterMassKg)
                put("fatMassKg", data.fatMassKg)
                put("boneMineralMassKg", data.boneMineralMassKg)
                put("proteinMassKg", data.proteinMassKg)
                put("musclePercentage", data.musclePercentage)
                put("bodyWaterPercentage", data.bodyWaterPercentage)
                put("extracellularWaterKg", data.extracellularWaterKg)
                put("intracellularWaterKg", data.intracellularWaterKg)
                put("ecwTbwRatio", data.ecwTbwRatio)
                put("proteinPercentage", data.proteinPercentage)
                put("boneMineralPercentage", data.boneMineralPercentage)
                put("skeletalMuscleMassKg", data.skeletalMuscleMassKg)
                put("bodyCellMassKg", data.bodyCellMassKg)
                put("visceralFatRating", data.visceralFatRating)
                put("bmrKcal", data.bmrKcal)
                put("metabolicAge", data.metabolicAge)
                put("waistToHipRatio", data.waistToHipRatio)
                put("bodyAgeYears", data.bodyAgeYears)
                put("fatFreeBodyWeightKg", data.fatFreeBodyWeightKg)
                put("heartRateBpm", data.heartRateBpm)
                put("impedance", data.impedance)
                put("bodyType", data.bodyType)
                put("bodyTypeVi", data.bodyTypeVi)
                put("standardWeightKg", data.standardWeightKg)
                put("weightControlKg", data.weightControlKg)
                put("fatControl", data.fatControl)
                put("muscleControlKg", data.muscleControlKg)
                put("isConnected", data.isConnected)
                val trendArr = JSONArray()
                for (rec in data.trendHistory) {
                    val rObj = JSONObject().apply {
                        put("dateLabel", rec.dateLabel)
                        put("weightKg", rec.weightKg)
                        put("timestamp", rec.timestamp)
                        put("fullTime", rec.fullTime)
                        put("bmi", rec.bmi)
                        put("bodyFatPercentage", rec.bodyFatPercentage)
                        put("muscleMassKg", rec.muscleMassKg)
                        put("bodyScore", rec.bodyScore)
                        put("bodyWaterPercentage", rec.bodyWaterPercentage)
                        put("visceralFatRating", rec.visceralFatRating)
                        put("metabolicAge", rec.metabolicAge)
                        put("skeletalMuscleMassKg", rec.skeletalMuscleMassKg)
                        put("bodyCellMassKg", rec.bodyCellMassKg)
                        put("boneMineralMassKg", rec.boneMineralMassKg)
                        put("proteinPercentage", rec.proteinPercentage)
                        put("fatFreeBodyWeightKg", rec.fatFreeBodyWeightKg)
                        put("heartRateBpm", rec.heartRateBpm)
                        put("ecwTbwRatio", rec.ecwTbwRatio)
                        put("bmrKcal", rec.bmrKcal)
                        put("bodyTypeVi", rec.bodyTypeVi)
                    }
                    trendArr.put(rObj)
                }
                put("trendHistory", trendArr)
            }
            prefs.edit().putString("cached_scale_data", json.toString()).apply()
        } catch (_: Exception) {}
    }

    fun loadCachedAirFryerData(): AirFryerData {
        val str = prefs.getString("cached_air_fryer_data", null) ?: return AirFryerData()
        return try {
            val json = JSONObject(str)
            AirFryerData(
                entityId = json.optString("entityId", "switch.mi_smart_air_fryer"),
                name = json.optString("name", "Nồi chiên không dầu Mi Smart Air Fryer"),
                isCooking = json.optBoolean("isCooking", false),
                isPaused = json.optBoolean("isPaused", false),
                targetTempC = json.optInt("targetTempC", 180),
                currentTempC = json.optInt("currentTempC", 180),
                remainingMinutes = json.optInt("remainingMinutes", 12),
                recipeName = json.optString("recipeName", "Khoai tây chiên"),
                isOnline = json.optBoolean("isOnline", true)
            )
        } catch (_: Exception) {
            AirFryerData()
        }
    }

    fun saveCachedAirFryerData(data: AirFryerData) {
        try {
            val json = JSONObject().apply {
                put("entityId", data.entityId)
                put("name", data.name)
                put("isCooking", data.isCooking)
                put("isPaused", data.isPaused)
                put("targetTempC", data.targetTempC)
                put("currentTempC", data.currentTempC)
                put("remainingMinutes", data.remainingMinutes)
                put("recipeName", data.recipeName)
                put("isOnline", data.isOnline)
            }
            prefs.edit().putString("cached_air_fryer_data", json.toString()).apply()
        } catch (_: Exception) {}
    }

    fun loadCachedRouterData(): RouterData {
        val str = prefs.getString("cached_router_data", null) ?: return RouterData()
        return try {
            val json = JSONObject(str)
            RouterData(
                entityId = json.optString("entityId", "sensor.xiaomi_router"),
                name = json.optString("name", "Xiaomi Router Wi-Fi 6"),
                isOnline = json.optBoolean("isOnline", true),
                connectedDevicesCount = json.optInt("connectedDevicesCount", 12),
                downloadSpeedMbps = json.optDouble("downloadSpeedMbps", 84.5),
                uploadSpeedMbps = json.optDouble("uploadSpeedMbps", 32.1),
                ipAddress = json.optString("ipAddress", "192.168.31.1"),
                uptimeFormatted = json.optString("uptimeFormatted", "4 ngày 12 giờ")
            )
        } catch (_: Exception) {
            RouterData()
        }
    }

    fun saveCachedRouterData(data: RouterData) {
        try {
            val json = JSONObject().apply {
                put("entityId", data.entityId)
                put("name", data.name)
                put("isOnline", data.isOnline)
                put("connectedDevicesCount", data.connectedDevicesCount)
                put("downloadSpeedMbps", data.downloadSpeedMbps)
                put("uploadSpeedMbps", data.uploadSpeedMbps)
                put("ipAddress", data.ipAddress)
                put("uptimeFormatted", data.uptimeFormatted)
            }
            prefs.edit().putString("cached_router_data", json.toString()).apply()
        } catch (_: Exception) {}
    }

    fun loadCachedDailyEnergyHistory(): List<DailyEnergyRecord> {
        val str = prefs.getString("cached_daily_energy_history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(str)
            val list = mutableListOf<DailyEnergyRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    DailyEnergyRecord(
                        date = obj.getString("date"),
                        dayLabel = obj.optString("dayLabel", ""),
                        startKwh = obj.optDouble("startKwh", 0.0),
                        endKwh = obj.optDouble("endKwh", 0.0),
                        kwhUsed = obj.optDouble("kwhUsed", 0.0),
                        costVnd = obj.optLong("costVnd", 0L)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCachedDailyEnergyHistory(records: List<DailyEnergyRecord>) {
        try {
            val arr = JSONArray()
            for (item in records) {
                val obj = JSONObject().apply {
                    put("date", item.date)
                    put("dayLabel", item.dayLabel)
                    put("startKwh", item.startKwh)
                    put("endKwh", item.endKwh)
                    put("kwhUsed", item.kwhUsed)
                    put("costVnd", item.costVnd)
                }
                arr.put(obj)
            }
            prefs.edit().putString("cached_daily_energy_history", arr.toString()).apply()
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
        private const val KEY_ELECTRIC_PRICING_MODE = "electric_pricing_mode"
        private const val KEY_ELECTRIC_FIXED_PRICE = "electric_fixed_price"
    }
}

