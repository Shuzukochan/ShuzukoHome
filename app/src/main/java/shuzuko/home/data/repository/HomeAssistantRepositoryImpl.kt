package shuzuko.home.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import shuzuko.home.data.local.PreferencesManager
import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.HaEntity
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.domain.model.RouterData
import shuzuko.home.domain.model.SmartLight
import shuzuko.home.domain.repository.HomeAssistantRepository
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class HomeAssistantRepositoryImpl(
    private val preferencesManager: PreferencesManager,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
) : HomeAssistantRepository {

    private val repoScope = CoroutineScope(Dispatchers.IO + Job())
    private var webSocket: WebSocket? = null
    private var isRealtimeActive = false
    private var reconnectJob: Job? = null
    private val syncMutex = Mutex()
    private var lastSyncTimestamp = 0L

    private val _configFlow = MutableStateFlow<HomeAssistantConfig?>(null)
    override val configFlow: StateFlow<HomeAssistantConfig?> = _configFlow.asStateFlow()

    // Khởi tạo ngay từ bộ nhớ đệm (Cache-first) để hiển thị tức thì (0ms latency) khi vừa mở app
    private val _powerMeterDataFlow = MutableStateFlow<PowerMeterData?>(preferencesManager.loadCachedPowerMeterData())
    override val powerMeterDataFlow: StateFlow<PowerMeterData?> = _powerMeterDataFlow.asStateFlow()

    // Bộ nhớ RAM tạm thời trong phiên làm việc hiện tại của App (HOÀN TOÀN KHÔNG LƯU BỘ NHỚ MÁY, mất khi thoát app)
    private val _dailyEnergyHistoryFlow = MutableStateFlow<List<DailyEnergyRecord>>(preferencesManager.loadCachedDailyEnergyHistory())
    override val dailyEnergyHistoryFlow: StateFlow<List<DailyEnergyRecord>> = _dailyEnergyHistoryFlow.asStateFlow()

    // Danh sách thiết bị chiếu sáng 100% từ Home Assistant (khởi tạo từ cache để hiển thị tức thì 0ms)
    private val _lightsFlow = MutableStateFlow<List<SmartLight>>(preferencesManager.loadCachedLights())
    override val lightsFlow: StateFlow<List<SmartLight>> = _lightsFlow.asStateFlow()

    // Cân thông minh Mijia Body Composition Scale S400 (Dữ liệu từ Home Assistant và Cloud Database, không lưu local máy)
    private val _scaleDataFlow = MutableStateFlow<MijiaScaleData?>(null)
    override val scaleDataFlow: StateFlow<MijiaScaleData?> = _scaleDataFlow.asStateFlow()
    private var lastDetectedScaleWeightEntityId: String? = null

    // Nồi chiên không dầu Mi Smart Air Fryer
    private val _airFryerDataFlow = MutableStateFlow<AirFryerData?>(preferencesManager.loadCachedAirFryerData())
    override val airFryerDataFlow: StateFlow<AirFryerData?> = _airFryerDataFlow.asStateFlow()

    // Router Wi-Fi
    private val _routerDataFlow = MutableStateFlow<RouterData?>(preferencesManager.loadCachedRouterData())
    override val routerDataFlow: StateFlow<RouterData?> = _routerDataFlow.asStateFlow()

    private var lastDetectedEnergyEntityId: String? = null
    private var lastDetectedTodayEntityId: String? = null
    private var hasTodayUtilityHelper: Boolean = false
    private var hasMonthUtilityHelper: Boolean = false
    private var ramTodayStartKwh: Double? = null
    private var ramTodayDate: String = ""
    private var ramMonthStartKwh: Double? = null
    private var ramMonthDate: String = ""

    init {
        _configFlow.value = preferencesManager.haConfigFlow.value
        repoScope.launch {
            preferencesManager.haConfigFlow.collectLatest { cfg ->
                _configFlow.value = cfg
                if (cfg?.isConnected == true) {
                    try {
                        syncAll()
                    } catch (_: Exception) {}
                }
            }
        }
        // Tải trước lịch sử tiêu thụ điện 7 ngày ở chế độ trễ ngầm (sau 4s khi màn hình đã hiển thị xong)
        repoScope.launch {
            delay(4000L)
            if (_dailyEnergyHistoryFlow.value.isEmpty()) {
                try {
                    fetchDailyEnergyHistory(days = 7)
                } catch (_: Exception) {}
            }
        }
    }

    private fun cleanLightName(rawName: String): String {
        var name = rawName.trim()
        val suffixes = listOf(" light", " Light", " LIGHT", " lamp", " Lamp", " LAMP")
        for (s in suffixes) {
            if (name.endsWith(s, ignoreCase = true) && name.length > s.length + 2) {
                name = name.substring(0, name.length - s.length).trim()
                break
            }
        }
        return if (name.isNotBlank()) name else rawName
    }


    private fun normalizeUrl(rawUrl: String): String {
        var clean = rawUrl.trim().trimEnd('/')
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            clean = "https://$clean"
        }
        return clean
    }

    override suspend fun testConnection(serverUrl: String, accessToken: String): Result<HomeAssistantConfig> =
        withContext(Dispatchers.IO) {
            try {
                val cleanUrl = normalizeUrl(serverUrl)
                val cleanToken = accessToken.trim()

                if (cleanToken.length < 10) {
                    return@withContext Result.failure(IllegalArgumentException("Token quá ngắn hoặc không hợp lệ"))
                }

                val request = Request.Builder()
                    .url("$cleanUrl/api/config")
                    .header("Authorization", "Bearer $cleanToken")
                    .header("Content-Type", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        200 -> {
                            val body = response.body?.string().orEmpty()
                            val json = JSONObject(body)
                            val version = json.optString("version", "2026.x")
                            val locationName = json.optString("location_name", "Nhà thông minh")

                            val config = HomeAssistantConfig(
                                serverUrl = cleanUrl,
                                accessToken = cleanToken,
                                isConnected = true,
                                serverVersion = "Core $version ($locationName)"
                            )
                            Result.success(config)
                        }
                        401 -> Result.failure(IllegalStateException("Token không chính xác hoặc đã hết hạn trên Home Assistant (Mã 401)"))
                        403 -> Result.failure(IllegalStateException("Quyền truy cập bị từ chối trên Home Assistant (Mã 403)"))
                        404 -> Result.failure(IllegalStateException("Không tìm thấy REST API tại địa chỉ này (Mã 404). Hãy kiểm tra lại URL tunnel."))
                        502, 503, 504 -> Result.failure(IllegalStateException("Máy chủ tunnel Raspberry Pi phản hồi mã ${response.code}. Tunnel có thể chưa được kích hoạt hoặc Raspberry Pi đang offline."))
                        else -> Result.failure(IllegalStateException("Máy chủ phản hồi mã lỗi: ${response.code}"))
                    }
                }
            } catch (e: Exception) {
                val message = when {
                    e.message?.contains("Unable to resolve host", ignoreCase = true) == true ->
                        "Không tìm thấy tên miền Tunnel. Vui lòng kiểm tra lại URL của bạn."
                    e.message?.contains("Failed to connect", ignoreCase = true) == true ->
                        "Không thể kết nối đến Raspberry Pi. Hãy đảm bảo tunnel đang chạy và máy tính có kết nối mạng."
                    e.message?.contains("timeout", ignoreCase = true) == true ->
                        "Hết thời gian chờ phản hồi từ Raspberry Pi (Timeout)."
                    else -> e.localizedMessage ?: "Lỗi kết nối Home Assistant"
                }
                Result.failure(Exception(message, e))
            }
        }

    override suspend fun saveConfig(config: HomeAssistantConfig) {
        preferencesManager.saveHaConfig(config)
        _configFlow.value = config
        if (config.isConnected && isRealtimeActive) {
            connectWebSocket()
        }
    }

    override suspend fun disconnect() {
        stopRealtimeStream()
        preferencesManager.clearHaConfig()
        _configFlow.value = null
        _powerMeterDataFlow.value = null
    }

    override suspend fun syncAll(): Result<Boolean> = syncAll(force = false)

    suspend fun syncAll(force: Boolean = false): Result<Boolean> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected || config.serverUrl.isBlank() || config.accessToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Chưa cấu hình kết nối Home Assistant"))
        }

        val now = System.currentTimeMillis()
        if (!force && (now - lastSyncTimestamp < 2000L) && _powerMeterDataFlow.value != null && _lightsFlow.value.isNotEmpty()) {
            return@withContext Result.success(true)
        }

        syncMutex.withLock {
            val nowLocked = System.currentTimeMillis()
            if (!force && (nowLocked - lastSyncTimestamp < 2000L) && _powerMeterDataFlow.value != null && _lightsFlow.value.isNotEmpty()) {
                return@withLock Result.success(true)
            }

            try {
                val cleanUrl = normalizeUrl(config.serverUrl)
                val cleanToken = config.accessToken.trim()
                val request = Request.Builder()
                    .url("$cleanUrl/api/states")
                    .header("Authorization", "Bearer $cleanToken")
                    .header("Content-Type", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withLock Result.failure(IllegalStateException("Lỗi tải states từ Home Assistant: ${response.code}"))
                    }

                    val body = response.body?.string().orEmpty()
                    val jsonArray = JSONArray(body)

                    // 1. Phân tích thông số công tơ điện
                    val powerData = parsePowerMeterFromJson(jsonArray)
                    _powerMeterDataFlow.value = powerData
                    preferencesManager.saveCachedPowerMeterData(powerData)

                    // 2. Phân tích danh sách đèn chiếu sáng
                    val lights = parseLightsFromJson(jsonArray)
                    _lightsFlow.value = lights
                    preferencesManager.saveCachedLights(lights)

                    // 3. Phân tích Cân thông minh Mijia S400 (Trực tiếp từ Home Assistant và Database Cloud)
                    val rawScaleData = parseScaleFromJson(jsonArray)
                    val weightEid = lastDetectedScaleWeightEntityId
                    val historyRecords = if (!weightEid.isNullOrBlank()) {
                        val haHistory = fetchScaleHistoryFromHa(cleanUrl, cleanToken, weightEid)
                        if (haHistory.isNotEmpty()) {
                            haHistory
                        } else {
                            fetchScaleHistoryFromCloud()
                        }
                    } else {
                        fetchScaleHistoryFromCloud()
                    }

                    val finalScaleData = if (historyRecords.isNotEmpty()) {
                        rawScaleData.copy(trendHistory = historyRecords)
                    } else {
                        rawScaleData
                    }
                    _scaleDataFlow.value = finalScaleData
                    syncScaleRecordToCloud(finalScaleData)

                    // 4. Phân tích Nồi chiên không dầu Mi Smart Air Fryer
                    val fryerData = parseAirFryerFromJson(jsonArray)
                    _airFryerDataFlow.value = fryerData
                    preferencesManager.saveCachedAirFryerData(fryerData)

                    // 5. Phân tích Router Wi-Fi
                    val routerData = parseRouterFromJson(jsonArray)
                    _routerDataFlow.value = routerData
                    preferencesManager.saveCachedRouterData(routerData)

                    lastSyncTimestamp = System.currentTimeMillis()
                    Result.success(true)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun fetchPowerMeterData(): Result<PowerMeterData> = withContext(Dispatchers.IO) {
        val res = syncAll()
        val current = _powerMeterDataFlow.value
        if (current != null) {
            Result.success(current)
        } else {
            Result.failure(res.exceptionOrNull() ?: IllegalStateException("Chưa cấu hình kết nối hoặc không có dữ liệu"))
        }
    }

    private fun parsePowerMeterFromJson(jsonArray: JSONArray): PowerMeterData {
        var detectedPowerWatts: Double? = null
        var detectedEnergyKwh: Double? = null
        var detectedTodayKwh: Double? = null
        var detectedMonthKwh: Double? = null
        var detectedEnergyEntityId: String? = null
        var detectedTodayEntityId: String? = null
        var hasExactTodaySensor: Boolean = false
        var detectedVoltage: Double? = null
        var detectedCurrent: Double? = null
        var detectedPowerFactor: Double? = null
        var detectedLeakageCurrentMa: Double? = null
        var detectedTemperatureC: Double? = null
        var detectedFrequencyHz: Double? = null
        var detectedDeviceStatus: String = "An toàn"
        var detectedSwitchEntityId: String? = null
        var detectedIsSwitchOn: Boolean = true
        var sensorFriendlyName: String = "Công tơ điện Xiaomi MIoT"

        var detectedSelfTestEntityId: String? = null
        var detectedChildLockEntityId: String? = null
        var detectedIsChildLockOn: Boolean = false
        var detectedLeakageProtEntityId: String? = null
        var detectedIsLeakageProtOn: Boolean = true
        var detectedLeakageTripProtEntityId: String? = null
        var detectedIsLeakageTripProtOn: Boolean = true
        var detectedBuzzerEntityId: String? = null
        var detectedIsBuzzerOn: Boolean = true
        var detectedDisplayEntityId: String? = null
        var detectedIsDisplayOn: Boolean = true

        var detectedLeakageLimitMa: Double? = null
        var detectedLeakageLimitEntityId: String? = null
        var detectedOvercurrentLimitA: Double? = null
        var detectedOvercurrentLimitEntityId: String? = null
        var detectedOvervoltageLimitV: Double? = null
        var detectedOvervoltageLimitEntityId: String? = null
        var detectedUndervoltageLimitV: Double? = null
        var detectedUndervoltageLimitEntityId: String? = null
        var detectedTempLimitC: Double? = null
        var detectedTempLimitEntityId: String? = null
        var detectedPowerLimitW: Double? = null
        var detectedPowerLimitEntityId: String? = null
        var detectedRecloseDelaySeconds: Double? = null
        var detectedRecloseDelayEntityId: String? = null
        var detectedAutoRecloseTimes: Int? = null
        var detectedAutoRecloseEntityId: String? = null
        var detectedIsAutoRecloseOn: Boolean? = null
        var detectedAutoRecloseSwitchEntityId: String? = null
        var detectedOvercurrentProtEntityId: String? = null
        var detectedIsOvercurrentProtOn: Boolean = true
        var detectedOvervoltageProtEntityId: String? = null
        var detectedIsOvervoltageProtOn: Boolean = true
        var detectedUndervoltageProtEntityId: String? = null
        var detectedIsUndervoltageProtOn: Boolean = true
        var detectedTempProtEntityId: String? = null
        var detectedIsTempProtOn: Boolean = true
        var detectedPowerProtEntityId: String? = null
        var detectedIsPowerProtOn: Boolean = true
        var detectedLastFaultReason: String? = null
        var detectedLastFaultEntityId: String? = null
        val detectedCustomFaultSettings = mutableListOf<shuzuko.home.domain.model.HaFaultSetting>()

        for (i in 0 until jsonArray.length()) {
            val entity = jsonArray.optJSONObject(i) ?: continue
            val entityId = entity.optString("entity_id", "").lowercase()
            val stateStr = entity.optString("state", "")
            val stateNum = stateStr.toDoubleOrNull()
            val attrs = entity.optJSONObject("attributes") ?: JSONObject()
            val unit = attrs.optString("unit_of_measurement", "").trim()
            val deviceClass = attrs.optString("device_class", "").lowercase()
            val friendlyName = attrs.optString("friendly_name", "")
            val fnLower = friendlyName.lowercase()

            // 0. Quét nhận diện các tính năng Aptomat Sanmei / Xiaomi MIoT
            val isSelfTest = entityId.contains("self_test") || entityId.contains("zijian") || entityId.contains("zi_jian") ||
                    entityId.contains("leakage_test") || entityId.contains("test_cb") ||
                    fnLower.contains("self-test") || fnLower.contains("tự kiểm") || fnLower.contains("test cb") || fnLower.contains("zijian")
            if (isSelfTest && (entityId.startsWith("button.") || entityId.startsWith("switch."))) {
                detectedSelfTestEntityId = entity.optString("entity_id", "")
            }

            val isChildLock = entityId.contains("child") || entityId.contains("tongsuo") ||
                    fnLower.contains("child lock") || fnLower.contains("khóa trẻ em") || fnLower.contains("khóa phím")
            if (isChildLock && entityId.startsWith("switch.")) {
                detectedChildLockEntityId = entity.optString("entity_id", "")
                detectedIsChildLockOn = stateStr.equals("on", true)
            }

            val isCustomLeakageProt = (entityId.contains("leakage_protection") || entityId.contains("custom_leakage") ||
                    entityId.contains("loudianbaohu") || fnLower.contains("leakage protection") ||
                    fnLower == "custom leakage_protection" || fnLower.contains("chống dòng rò")) &&
                    !entityId.contains("electric_leakage_set") && !entityId.contains("fault_setting") &&
                    entityId.startsWith("switch.")
            if (isCustomLeakageProt) {
                detectedLeakageProtEntityId = entity.optString("entity_id", "")
                detectedIsLeakageProtOn = stateStr.equals("on", true)
            }

            val isLeakageTripProt = (entityId.contains("electric_leakage_set") || entityId.contains("leakage_set") ||
                    (entityId.contains("fault_setting") && (entityId.contains("leakage") || entityId.contains("eakage")))) &&
                    entityId.startsWith("switch.")
            if (isLeakageTripProt) {
                detectedLeakageTripProtEntityId = entity.optString("entity_id", "")
                detectedIsLeakageTripProtOn = stateStr.equals("on", true)
            }

            val isOvercurrentProt = (entityId.contains("overcurrent_set") || (entityId.contains("overcurrent") && entityId.contains("set"))) &&
                    entityId.startsWith("switch.")
            if (isOvercurrentProt) {
                detectedOvercurrentProtEntityId = entity.optString("entity_id", "")
                detectedIsOvercurrentProtOn = stateStr.equals("on", true)
            }

            val isOvervoltageProt = (entityId.contains("overvoltage_set") || (entityId.contains("overvoltage") && entityId.contains("set"))) &&
                    entityId.startsWith("switch.")
            if (isOvervoltageProt) {
                detectedOvervoltageProtEntityId = entity.optString("entity_id", "")
                detectedIsOvervoltageProtOn = stateStr.equals("on", true)
            }

            val isUndervoltageProt = (entityId.contains("undervoltage_set") || (entityId.contains("undervoltage") && entityId.contains("set"))) &&
                    entityId.startsWith("switch.")
            if (isUndervoltageProt) {
                detectedUndervoltageProtEntityId = entity.optString("entity_id", "")
                detectedIsUndervoltageProtOn = stateStr.equals("on", true)
            }

            val isTempProt = (entityId.contains("temperature_alarm") || (entityId.contains("temp") && entityId.contains("set"))) &&
                    entityId.startsWith("switch.")
            if (isTempProt) {
                detectedTempProtEntityId = entity.optString("entity_id", "")
                detectedIsTempProtOn = stateStr.equals("on", true)
            }

            val isPowerProt = (entityId.contains("electric_alarm_set") || (entityId.contains("power") && entityId.contains("set"))) &&
                    entityId.startsWith("switch.")
            if (isPowerProt) {
                detectedPowerProtEntityId = entity.optString("entity_id", "")
                detectedIsPowerProtOn = stateStr.equals("on", true)
            }

            val isBuzzer = (entityId.contains("buzzer") || entityId.contains("beep") || entityId.contains("fengmingqi") ||
                    fnLower.contains("buzzer") || fnLower.contains("còi") || fnLower.contains("tiếng bíp") || fnLower.contains("beep")) &&
                    entityId.startsWith("switch.")
            if (isBuzzer) {
                detectedBuzzerEntityId = entity.optString("entity_id", "")
                detectedIsBuzzerOn = stateStr.equals("on", true)
            }

            val isDisplay = entityId.contains("display") || entityId.contains("xianshi") || entityId.contains("backlight") ||
                    fnLower.contains("display") || fnLower.contains("màn hình") || fnLower.contains("đèn nền")
            if (isDisplay && entityId.startsWith("switch.")) {
                detectedDisplayEntityId = entity.optString("entity_id", "")
                detectedIsDisplayOn = stateStr.equals("on", true)
            }



            // Quét các thực thể cài đặt lỗi và ngưỡng bảo vệ (Fault Settings: number / select / switch / sensor)
            val isFaultSettingEntity = (entityId.contains("fault") || fnLower.contains("fault") ||
                    entityId.contains("setting") || fnLower.contains("setting") ||
                    entityId.contains("threshold") || fnLower.contains("threshold") ||
                    entityId.contains("limit") || fnLower.contains("limit") ||
                    entityId.contains("ngưỡng") || fnLower.contains("ngưỡng") ||
                    entityId.contains("protect") || fnLower.contains("bảo vệ") ||
                    entityId.contains("trip") || fnLower.contains("trip") ||
                    entityId.contains("alarm") || fnLower.contains("alarm") ||
                    entityId.contains("reclose") || fnLower.contains("đóng lại") ||
                    entityId.contains("eakage") || fnLower.contains("eakage") ||
                    entityId.contains("loudian") || entityId.contains("baohu")) &&
                    !isChildLock && !isBuzzer && !isDisplay && !isSelfTest

            if (isFaultSettingEntity) {
                val fullEid = entity.optString("entity_id", "")
                val domain = fullEid.substringBefore(".")

                if (domain == "number" || domain == "select" || domain == "switch" || domain == "sensor") {
                    val opts = mutableListOf<String>()
                    val optArr = attrs.optJSONArray("options")
                    if (optArr != null) {
                        for (o in 0 until optArr.length()) {
                            opts.add(optArr.optString(o))
                        }
                    }
                    if (detectedCustomFaultSettings.none { it.entityId == fullEid }) {
                        detectedCustomFaultSettings.add(
                            shuzuko.home.domain.model.HaFaultSetting(
                                entityId = fullEid,
                                name = if (friendlyName.isNotBlank()) friendlyName else fullEid,
                                domain = domain,
                                state = stateStr,
                                numValue = stateNum,
                                unit = unit,
                                min = attrs.optDouble("min", 0.0),
                                max = attrs.optDouble("max", 100.0),
                                step = attrs.optDouble("step", 1.0),
                                options = opts
                            )
                        )
                    }
                }

                // Dòng rò ngắt (Khớp chính xác cả 'eakage-alarm' và 'leakage')
                val isLeakageLimitEntity = (entityId.contains("eakage") || entityId.contains("leakage") || entityId.contains("loudian") ||
                        fnLower.contains("eakage") || fnLower.contains("leakage") || fnLower.contains("dòng rò")) &&
                        (domain == "number" || domain == "select" ||
                         entityId.contains("limit") || entityId.contains("threshold") || entityId.contains("trip") ||
                         entityId.contains("protect") || entityId.contains("baohu") || entityId.contains("alarm") ||
                         entityId.contains("set") || fnLower.contains("ngưỡng") || fnLower.contains("bảo vệ") || fnLower.contains("cảnh báo")) &&
                        !entityId.endsWith("_leakage_current") && !entityId.endsWith("_loudiandianliu") &&
                        !entityId.endsWith(".loudian") && !entityId.endsWith(".leakage")
                val parsedLeakageNum = stateNum ?: stateStr.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                if (isLeakageLimitEntity && parsedLeakageNum != null && parsedLeakageNum in 10.0..100.0) {
                    detectedLeakageLimitMa = parsedLeakageNum
                    detectedLeakageLimitEntityId = fullEid
                }

                if (stateNum != null) {
                    if ((entityId.contains("overcurrent") || (entityId.contains("current") && (entityId.contains("limit") || entityId.contains("threshold") || entityId.contains("trip") || entityId.contains("rated") || entityId.contains("alarm")))) && !entityId.contains("_set") && stateNum in 1.0..100.0) {
                        detectedOvercurrentLimitA = stateNum
                        detectedOvercurrentLimitEntityId = fullEid
                    }
                    if ((entityId.contains("overvoltage") || (entityId.contains("voltage") && (entityId.contains("high") || entityId.contains("upper") || entityId.contains("over")))) && !entityId.contains("_set") && stateNum in 200.0..320.0) {
                        detectedOvervoltageLimitV = stateNum
                        detectedOvervoltageLimitEntityId = fullEid
                    }
                    if ((entityId.contains("undervoltage") || (entityId.contains("voltage") && (entityId.contains("low") || entityId.contains("lower") || entityId.contains("under")))) && !entityId.contains("_set") && stateNum in 60.0..240.0) {
                        detectedUndervoltageLimitV = stateNum
                        detectedUndervoltageLimitEntityId = fullEid
                    }
                    if ((entityId.contains("temperature") || entityId.contains("temp") || fnLower.contains("nhiệt độ")) && (entityId.contains("limit") || entityId.contains("threshold") || entityId.contains("trip") || entityId.contains("alarm") || entityId.contains("high")) && !entityId.contains("_set") && stateNum in 30.0..160.0) {
                        detectedTempLimitC = stateNum
                        detectedTempLimitEntityId = fullEid
                    }
                    if ((entityId.contains("electric_alarm") || entityId.contains("power") || fnLower.contains("công suất")) && (entityId.contains("limit") || entityId.contains("threshold") || entityId.contains("trip") || entityId.contains("alarm")) && !entityId.contains("_set") && stateNum in 0.0..50000.0) {
                        detectedPowerLimitW = stateNum
                        detectedPowerLimitEntityId = fullEid
                    }
                    if (entityId.contains("reclose") && (entityId.contains("delay") || entityId.contains("time") || entityId.contains("second"))) {
                        detectedRecloseDelaySeconds = stateNum
                        detectedRecloseDelayEntityId = fullEid
                    }
                    if (entityId.contains("reclose") && (entityId.contains("count") || entityId.contains("times") || entityId.contains("number"))) {
                        detectedAutoRecloseTimes = stateNum.toInt()
                        detectedAutoRecloseEntityId = fullEid
                    }
                }

                if (entityId.contains("reclose") && domain == "switch") {
                    detectedIsAutoRecloseOn = stateStr.equals("on", true)
                    detectedAutoRecloseSwitchEntityId = fullEid
                }
                if (entityId.contains("fault_record") || entityId.contains("fault_reason") || entityId.contains("last_fault") || entityId.contains("trip_reason")) {
                    detectedLastFaultReason = stateStr
                    detectedLastFaultEntityId = fullEid
                }
            }

            // Tần số lưới điện (Frequency: Hz)
            val isFrequency = deviceClass == "frequency" || entityId.contains("frequency") || fnLower.contains("frequency") ||
                    fnLower.contains("tần số") || unit.equals("hz", true)
            if (isFrequency && stateNum != null && stateNum in 40.0..70.0) {
                detectedFrequencyHz = stateNum
            }

            // Kiểm tra công tắc chính đóng ngắt nguồn điện (Main Breaker Switch)
            if (entityId.startsWith("switch.") || entityId.startsWith("valve.")) {
                val isAuxBreakerSwitch = isChildLock || isBuzzer || isDisplay || isCustomLeakageProt || isLeakageTripProt || isSelfTest ||
                        entityId.contains("alarm") || fnLower.contains("alarm") ||
                        entityId.contains("setting") || fnLower.contains("setting")

                if (!isAuxBreakerSwitch) {
                    if (entityId.contains("valve_switch") || fnLower.contains("valve switch")) {
                        detectedSwitchEntityId = entity.optString("entity_id", "")
                        detectedIsSwitchOn = stateStr.equals("on", ignoreCase = true) || stateStr.equals("open", ignoreCase = true)
                    } else if (entityId.contains("switch_state") || fnLower.contains("switch state")) {
                        if (detectedSwitchEntityId == null) {
                            detectedSwitchEntityId = entity.optString("entity_id", "")
                            detectedIsSwitchOn = stateStr.equals("on", ignoreCase = true) || stateStr.equals("open", ignoreCase = true)
                        }
                    } else if (detectedSwitchEntityId == null && (entityId.contains("valve") || entityId.contains("switch"))) {
                        detectedSwitchEntityId = entity.optString("entity_id", "")
                        detectedIsSwitchOn = stateStr.equals("on", ignoreCase = true) || stateStr.equals("open", ignoreCase = true)
                    }

                    // Quét thêm thuộc tính nếu Xiaomi MIoT gộp thông số vào attribute của công tắc chính
                    val attrPower = attrs.optDouble("power", Double.NaN).takeIf { !it.isNaN() }
                        ?: attrs.optDouble("electrical_power", Double.NaN).takeIf { !it.isNaN() }
                    if (attrPower != null && detectedPowerWatts == null) {
                        detectedPowerWatts = attrPower
                    }

                    val attrVoltage = attrs.optDouble("voltage", Double.NaN).takeIf { !it.isNaN() }
                        ?: attrs.optDouble("electric_voltage", Double.NaN).takeIf { !it.isNaN() }
                    if (attrVoltage != null && detectedVoltage == null) {
                        detectedVoltage = attrVoltage
                    }

                    val attrCurrent = attrs.optDouble("current", Double.NaN).takeIf { !it.isNaN() }
                        ?: attrs.optDouble("electrical_current", Double.NaN).takeIf { !it.isNaN() }
                    if (attrCurrent != null && detectedCurrent == null) {
                        detectedCurrent = attrCurrent
                    }

                    val attrLeakage = attrs.optDouble("leakage_current", Double.NaN).takeIf { !it.isNaN() }
                        ?: attrs.optDouble("loudiandianliu", Double.NaN).takeIf { !it.isNaN() }
                    if (attrLeakage != null && detectedLeakageCurrentMa == null) {
                        detectedLeakageCurrentMa = attrLeakage
                    }

                    val attrTemp = attrs.optDouble("temperature", Double.NaN).takeIf { !it.isNaN() }
                    if (attrTemp != null && detectedTemperatureC == null && attrTemp in -20.0..100.0) {
                        detectedTemperatureC = attrTemp
                    }

                    val attrEnergy = attrs.optDouble("energy", Double.NaN).takeIf { !it.isNaN() }
                        ?: attrs.optDouble("power_consumption", Double.NaN).takeIf { !it.isNaN() }
                    if (attrEnergy != null && detectedEnergyKwh == null) {
                        detectedEnergyKwh = attrEnergy
                    }
                }
            }

            // Kiểm tra trạng thái thiết bị (No Faults)
            val isFaultEntity = (entityId.contains("fault") || fnLower.contains("fault") ||
                    entityId.contains("device_fault") || entityId.contains("valve_fault")) &&
                    !entityId.contains("alarm") && !fnLower.contains("alarm") &&
                    !entityId.contains("setting") && !fnLower.contains("setting") &&
                    !entityId.contains("threshold") && !entityId.contains("limit") &&
                    !entityId.contains("temp") && !fnLower.contains("nhiệt độ")
            if (isFaultEntity) {
                detectedDeviceStatus = when {
                    stateStr.contains("no fault", ignoreCase = true) || stateStr == "0" -> "An toàn"
                    stateStr.equals("normal", ignoreCase = true) || stateStr.equals("ok", ignoreCase = true) -> "An toàn"
                    stateStr.toDoubleOrNull() != null -> "An toàn"
                    stateStr.isNotBlank() && stateStr != "unavailable" && stateStr != "unknown" -> stateStr
                    else -> "An toàn"
                }
            }

            // Chỉ xử lý các entity thuộc domain 'sensor.' cho các phép đo thông số
            if (!entityId.startsWith("sensor.")) continue
            if (stateNum == null) continue

            // Bỏ qua các cảnh báo ngưỡng
            val isSettingOrAlarm = entityId.contains("alarm") || fnLower.contains("alarm") ||
                    entityId.contains("setting") || fnLower.contains("setting") ||
                    entityId.contains("threshold") || fnLower.contains("threshold") ||
                    entityId.contains("_set") || fnLower.contains("_set") ||
                    entityId.contains("limit") || fnLower.contains("limit")
            if (isSettingOrAlarm) continue

            // 1. Nhận diện công suất tức thời (Power: W hoặc kW)
            val isPowerUnit = unit.equals("W", ignoreCase = true) || unit.equals("kW", ignoreCase = true)
            val isPowerClass = deviceClass == "power"
            val isPowerName = (entityId.contains("electrical_power") || fnLower.contains("electrical power") ||
                    entityId.contains("cong_suat") || fnLower.contains("công suất") || entityId.contains("active_power"))
            val isExcludedFromPower = unit.equals("kWh", ignoreCase = true) || unit.equals("Wh", ignoreCase = true) ||
                    unit.equals("V", ignoreCase = true) || unit.equals("A", ignoreCase = true) ||
                    unit.equals("mA", ignoreCase = true) || unit.equals("°c", ignoreCase = true) || unit.equals("c", ignoreCase = true)

            if (!isExcludedFromPower && detectedPowerWatts == null) {
                if (isPowerUnit || isPowerClass || isPowerName) {
                    val watts = if (unit.equals("kW", ignoreCase = true)) stateNum * 1000.0 else stateNum
                    if (watts >= 0) {
                        detectedPowerWatts = watts
                        if (friendlyName.isNotBlank()) {
                            sensorFriendlyName = friendlyName
                        }
                    }
                }
            }

            // 2. Nhận diện tổng điện năng tiêu thụ (Energy: kWh hoặc Wh)
            val isEnergyUnit = unit.equals("kWh", ignoreCase = true) || unit.equals("Wh", ignoreCase = true)
            val isEnergyClass = deviceClass == "energy"
            val isEnergyName = (entityId.contains("power_consumption_power_consumption") || fnLower.contains("power consumption power consumption") ||
                    entityId.contains("total_energy") || entityId.contains("dien_nang"))
            val isExcludedFromEnergy = unit.equals("W", ignoreCase = true) || unit.equals("kW", ignoreCase = true) ||
                    unit.equals("V", ignoreCase = true) || unit.equals("A", ignoreCase = true) ||
                    unit.equals("mA", ignoreCase = true) || unit.equals("°c", ignoreCase = true) || unit.equals("c", ignoreCase = true)

            val isExactDienHomNay = entityId == "sensor.dien_hom_nay" ||
                    entityId.contains("dien_hom_nay") ||
                    fnLower == "dien hom nay" ||
                    fnLower == "điện hôm nay" ||
                    fnLower.contains("dien hom nay") ||
                    fnLower.contains("điện hôm nay")

            val isGeneralTodayHelper = (isEnergyUnit || isEnergyClass) && (
                entityId.contains("hom_nay") || entityId.contains("daily") || entityId.contains("today") ||
                fnLower.contains("hôm nay") || fnLower.contains("hom nay") || (fnLower.contains("ngày") && !fnLower.contains("nhiệt độ"))
            )

            if (!isExcludedFromEnergy || isExactDienHomNay) {
                // Utility Meter ngày
                if (isExactDienHomNay || (!hasExactTodaySensor && isGeneralTodayHelper)) {
                    val dailyNum = if (unit.equals("Wh", ignoreCase = true)) stateNum / 1000.0 else stateNum
                    if (dailyNum >= 0) {
                        detectedTodayKwh = dailyNum
                        hasTodayUtilityHelper = true
                        val fullEntityId = entity.optString("entity_id", "")
                        detectedTodayEntityId = fullEntityId
                        lastDetectedTodayEntityId = fullEntityId
                        if (isExactDienHomNay) {
                            hasExactTodaySensor = true
                        }
                        val src = attrs.optString("source", "")
                        if (src.isNotBlank() && lastDetectedEnergyEntityId.isNullOrBlank()) {
                            lastDetectedEnergyEntityId = src
                        }
                    }
                    continue
                }

                // Utility Meter tháng
                val isMonthHelper = (isEnergyUnit || isEnergyClass) && (
                    entityId.contains("dien_thang_nay") || entityId.contains("thang_nay") || entityId.contains("monthly") || entityId.contains("month") ||
                    fnLower.contains("tháng này") || fnLower.contains("thang nay") || fnLower.contains("tháng") || fnLower.contains("thang")
                )
                if (isMonthHelper) {
                    val monthNum = if (unit.equals("Wh", ignoreCase = true)) stateNum / 1000.0 else stateNum
                    if (monthNum >= 0) {
                        detectedMonthKwh = monthNum
                        hasMonthUtilityHelper = true
                        val src = attrs.optString("source", "")
                        if (src.isNotBlank() && lastDetectedEnergyEntityId.isNullOrBlank()) {
                            lastDetectedEnergyEntityId = src
                        }
                    }
                    continue
                }

                // Công tơ tổng tích luỹ (Total Cumulative Energy Meter)
                if (detectedEnergyKwh == null && (isEnergyUnit || isEnergyClass || isEnergyName || (entityId.contains("power_consumption") && !entityId.contains("power_consumption_electrical_power")))) {
                    val kwh = if (unit.equals("Wh", ignoreCase = true)) stateNum / 1000.0 else stateNum
                    if (kwh >= 0) {
                        detectedEnergyKwh = kwh
                        val fullEntityId = entity.optString("entity_id", "")
                        detectedEnergyEntityId = fullEntityId
                        lastDetectedEnergyEntityId = fullEntityId
                    }
                }
            }

            // 3. Nhận diện điện áp (Voltage: V)
            val isVoltageUnit = unit.equals("V", ignoreCase = true)
            val isVoltageClass = deviceClass == "voltage"
            val isVoltageName = (entityId.contains("voltage") || fnLower.contains("voltage") || entityId.contains("dien_ap"))
            val isExcludedFromVoltage = unit.equals("W", ignoreCase = true) || unit.equals("A", ignoreCase = true) ||
                    unit.equals("mA", ignoreCase = true) || unit.equals("kWh", ignoreCase = true)

            if (!isExcludedFromVoltage && detectedVoltage == null) {
                if (isVoltageUnit || isVoltageClass || isVoltageName) {
                    detectedVoltage = stateNum
                }
            }

            // 4. Nhận diện dòng điện tải (Current: A)
            val isCurrentUnit = unit.equals("A", ignoreCase = true)
            val isCurrentClass = deviceClass == "current"
            val isCurrentName = (entityId.contains("electrical_current") || fnLower.contains("electrical current") ||
                    entityId.contains("current") || fnLower.contains("current") || entityId.contains("dong_dien"))
            val isExcludedFromCurrent = unit.equals("mA", ignoreCase = true) || unit.equals("W", ignoreCase = true) ||
                    unit.equals("V", ignoreCase = true) || unit.equals("kWh", ignoreCase = true) ||
                    entityId.contains("loudian") || fnLower.contains("loudian") ||
                    entityId.contains("leakage") || fnLower.contains("leakage")

            if (!isExcludedFromCurrent && detectedCurrent == null) {
                if (isCurrentUnit || isCurrentClass || isCurrentName) {
                    detectedCurrent = stateNum
                }
            }

            // 5. Nhận diện dòng rò (Leakage Current: mA)
            val isLeakageUnit = unit.equals("mA", ignoreCase = true)
            val isLeakageName = entityId.contains("loudian") || fnLower.contains("loudian") ||
                    entityId.contains("leakage") || fnLower.contains("leakage")

            if (detectedLeakageCurrentMa == null) {
                if (isLeakageUnit || isLeakageName) {
                    detectedLeakageCurrentMa = stateNum
                }
            }

            // 6. Nhận diện nhiệt độ công tơ/aptomat
            val isSpecificBreakerTemp = entityId.contains("user_defined_temperature") || fnLower.contains("user-defined temperature") ||
                    (entityId.contains("sanmei") && (entityId.contains("temperature") || fnLower.contains("temperature")))
            val isTempUnit = unit.equals("°c", ignoreCase = true) || unit.equals("c", ignoreCase = true)
            val isTempClass = deviceClass == "temperature"
            val isTempName = entityId.contains("temperature") || fnLower.contains("temperature") || entityId.contains("nhiet_do")

            if (isSpecificBreakerTemp) {
                detectedTemperatureC = stateNum
            } else if (detectedTemperatureC == null && (isTempUnit || isTempClass || isTempName)) {
                if (stateNum in -20.0..100.0) {
                    detectedTemperatureC = stateNum
                }
            }

            // 7. Hệ số công suất (Power factor)
            if ((deviceClass == "power_factor" || entityId.contains("power_factor") || entityId.contains("he_so")) && detectedPowerFactor == null) {
                detectedPowerFactor = stateNum
            }
        }

        val finalPowerWatts = detectedPowerWatts ?: 0.0
        val finalEnergyKwh = detectedEnergyKwh ?: 0.0

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentMonthStr = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

        val finalTodayKwh = if (detectedTodayKwh != null) {
            detectedTodayKwh
        } else if (ramTodayStartKwh != null && ramTodayDate == todayStr) {
            maxOf(0.0, finalEnergyKwh - ramTodayStartKwh!!)
        } else {
            ramTodayStartKwh = finalEnergyKwh
            ramTodayDate = todayStr
            0.0
        }

        val finalMonthKwh = if (detectedMonthKwh != null) {
            detectedMonthKwh
        } else if (ramMonthStartKwh != null && ramMonthDate == currentMonthStr) {
            maxOf(0.0, finalEnergyKwh - ramMonthStartKwh!!)
        } else {
            ramMonthStartKwh = finalEnergyKwh
            ramMonthDate = currentMonthStr
            0.0
        }

        val monthCost = calculateEstimatedElectricCost(finalMonthKwh)
        val todayCost = calculateDailyCost(finalTodayKwh, finalMonthKwh, monthCost)

        val normalizedVoltage = when {
            detectedVoltage == null -> null
            detectedVoltage > 1000.0 -> detectedVoltage / 10.0
            else -> detectedVoltage
        }

        val normalizedCurrent = when {
            detectedCurrent == null -> null
            finalPowerWatts > 0 && normalizedVoltage != null && (detectedCurrent * normalizedVoltage > finalPowerWatts * 5) -> {
                val ratio = (detectedCurrent * normalizedVoltage) / finalPowerWatts
                when {
                    ratio in 70.0..130.0 -> detectedCurrent / 100.0
                    ratio in 700.0..1300.0 -> detectedCurrent / 1000.0
                    ratio in 7.0..13.0 -> detectedCurrent / 10.0
                    else -> detectedCurrent
                }
            }
            detectedCurrent > 100.0 -> detectedCurrent / 1000.0
            else -> detectedCurrent
        }

        val sdf = SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault())
        val updatedTime = sdf.format(Date())

        return PowerMeterData(
            powerWatts = finalPowerWatts,
            totalEnergyKwh = finalEnergyKwh,
            todayKwh = finalTodayKwh,
            monthKwh = finalMonthKwh,
            dailyKwh = finalTodayKwh,
            voltage = normalizedVoltage,
            currentAmps = normalizedCurrent,
            powerFactor = detectedPowerFactor,
            leakageCurrentMa = detectedLeakageCurrentMa,
            temperatureC = detectedTemperatureC,
            frequencyHz = detectedFrequencyHz,
            deviceStatus = detectedDeviceStatus,
            isSwitchOn = detectedIsSwitchOn,
            switchEntityId = detectedSwitchEntityId,
            energyEntityId = detectedEnergyEntityId,
            todayEnergyEntityId = detectedTodayEntityId,
            todayCostVnd = todayCost,
            estimatedCostVnd = monthCost,
            powerEntityName = sensorFriendlyName,
            lastUpdated = updatedTime,
            selfTestEntityId = detectedSelfTestEntityId,
            childLockEntityId = detectedChildLockEntityId,
            isChildLockOn = detectedIsChildLockOn,
            leakageProtEntityId = detectedLeakageProtEntityId,
            isLeakageProtOn = detectedIsLeakageProtOn,
            leakageTripProtEntityId = detectedLeakageTripProtEntityId,
            isLeakageTripProtOn = detectedIsLeakageTripProtOn,
            buzzerEntityId = detectedBuzzerEntityId,
            isBuzzerOn = detectedIsBuzzerOn,
            displayEntityId = detectedDisplayEntityId,
            isDisplayOn = detectedIsDisplayOn,
            indicatorLedEntityId = null,
            isIndicatorLedOn = false,
            leakageLimitMa = detectedLeakageLimitMa,
            leakageLimitEntityId = detectedLeakageLimitEntityId,
            overcurrentLimitA = detectedOvercurrentLimitA,
            overcurrentLimitEntityId = detectedOvercurrentLimitEntityId,
            overvoltageLimitV = detectedOvervoltageLimitV,
            overvoltageLimitEntityId = detectedOvervoltageLimitEntityId,
            undervoltageLimitV = detectedUndervoltageLimitV,
            undervoltageLimitEntityId = detectedUndervoltageLimitEntityId,
            tempLimitC = detectedTempLimitC,
            tempLimitEntityId = detectedTempLimitEntityId,
            powerLimitW = detectedPowerLimitW,
            powerLimitEntityId = detectedPowerLimitEntityId,
            recloseDelaySeconds = detectedRecloseDelaySeconds,
            recloseDelayEntityId = detectedRecloseDelayEntityId,
            autoRecloseTimes = detectedAutoRecloseTimes,
            autoRecloseEntityId = detectedAutoRecloseEntityId,
            isAutoRecloseOn = detectedIsAutoRecloseOn,
            autoRecloseSwitchEntityId = detectedAutoRecloseSwitchEntityId,
            overcurrentProtEntityId = detectedOvercurrentProtEntityId,
            isOvercurrentProtOn = detectedIsOvercurrentProtOn,
            overvoltageProtEntityId = detectedOvervoltageProtEntityId,
            isOvervoltageProtOn = detectedIsOvervoltageProtOn,
            undervoltageProtEntityId = detectedUndervoltageProtEntityId,
            isUndervoltageProtOn = detectedIsUndervoltageProtOn,
            tempProtEntityId = detectedTempProtEntityId,
            isTempProtOn = detectedIsTempProtOn,
            powerProtEntityId = detectedPowerProtEntityId,
            isPowerProtOn = detectedIsPowerProtOn,
            lastFaultReason = detectedLastFaultReason,
            lastFaultEntityId = detectedLastFaultEntityId,
            customFaultSettings = detectedCustomFaultSettings
        )
    }

    override suspend fun toggleSwitch(entityId: String, turnOn: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.failure(IllegalStateException("Chưa kết nối Home Assistant"))
        }

        // Cập nhật optimistic phản hồi ngay lập tức trên UI
        val currentP = _powerMeterDataFlow.value
        if (currentP != null) {
            val updated = when (entityId) {
                currentP.switchEntityId -> currentP.copy(isSwitchOn = turnOn)
                currentP.childLockEntityId -> currentP.copy(isChildLockOn = turnOn)
                currentP.leakageProtEntityId -> currentP.copy(isLeakageProtOn = turnOn)
                currentP.leakageTripProtEntityId -> currentP.copy(isLeakageTripProtOn = turnOn)
                currentP.buzzerEntityId -> currentP.copy(isBuzzerOn = turnOn)
                currentP.displayEntityId -> currentP.copy(isDisplayOn = turnOn)
                currentP.autoRecloseSwitchEntityId -> currentP.copy(isAutoRecloseOn = turnOn)
                currentP.autoRecloseEntityId -> currentP.copy(isAutoRecloseOn = turnOn)
                currentP.overcurrentProtEntityId -> currentP.copy(isOvercurrentProtOn = turnOn)
                currentP.overvoltageProtEntityId -> currentP.copy(isOvervoltageProtOn = turnOn)
                currentP.undervoltageProtEntityId -> currentP.copy(isUndervoltageProtOn = turnOn)
                currentP.tempProtEntityId -> currentP.copy(isTempProtOn = turnOn)
                currentP.powerProtEntityId -> currentP.copy(isPowerProtOn = turnOn)
                else -> currentP
            }
            _powerMeterDataFlow.value = updated
            preferencesManager.saveCachedPowerMeterData(updated)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val domain = when {
                entityId.startsWith("valve.") -> "valve"
                entityId.startsWith("light.") -> "light"
                else -> "switch"
            }
            val service = if (turnOn) {
                if (domain == "valve") "open_valve" else "turn_on"
            } else {
                if (domain == "valve") "close_valve" else "turn_off"
            }

            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("$cleanUrl/api/services/$domain/$service")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    syncAll(force = true)
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi điều khiển: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun triggerBreakerSelfTest(entityId: String?): Result<Boolean> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.failure(IllegalStateException("Chưa kết nối Home Assistant"))
        }

        val targetEid = entityId?.takeIf { it.isNotBlank() } ?: _powerMeterDataFlow.value?.selfTestEntityId
        val sdf = SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault())
        val nowStr = sdf.format(Date())

        val currentP = _powerMeterDataFlow.value
        if (currentP != null) {
            val updated = currentP.copy(
                isSelfTesting = true,
                lastSelfTestTime = nowStr
            )
            _powerMeterDataFlow.value = updated
            preferencesManager.saveCachedPowerMeterData(updated)
        }

        try {
            var ok = false
            if (!targetEid.isNullOrBlank()) {
                ok = if (targetEid.startsWith("button.")) {
                    pressButton(targetEid).getOrDefault(false)
                } else {
                    toggleSwitch(targetEid, true).getOrDefault(false)
                }
            } else {
                val candidates = listOf(
                    "button.sanmei_self_test",
                    "button.sanmei_s1_self_test",
                    "button.breaker_self_test",
                    "button.aptomat_self_test",
                    "button.loudian_self_test",
                    "switch.sanmei_self_test",
                    "switch.sanmei_s1_self_test",
                    "switch.breaker_self_test"
                )
                for (cand in candidates) {
                    val res = if (cand.startsWith("button.")) pressButton(cand) else toggleSwitch(cand, true)
                    if (res.isSuccess && res.getOrDefault(false)) {
                        ok = true
                        break
                    }
                }
            }

            repoScope.launch {
                kotlinx.coroutines.delay(2800)
                val curr = _powerMeterDataFlow.value
                if (curr != null) {
                    val finished = curr.copy(isSelfTesting = false)
                    _powerMeterDataFlow.value = finished
                    preferencesManager.saveCachedPowerMeterData(finished)
                }
            }

            Result.success(ok)
        } catch (e: Exception) {
            val curr = _powerMeterDataFlow.value
            if (curr != null) {
                _powerMeterDataFlow.value = curr.copy(isSelfTesting = false)
            }
            Result.failure(e)
        }
    }

    override suspend fun pressButton(entityId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.failure(IllegalStateException("Chưa kết nối Home Assistant"))
        }
        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$cleanUrl/api/services/button/press")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi nhấn nút: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setNumberValue(entityId: String, value: Double): Result<Boolean> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.failure(IllegalStateException("Chưa kết nối Home Assistant"))
        }

        // Optimistic update
        val curr = _powerMeterDataFlow.value
        if (curr != null) {
            val updated = when (entityId) {
                curr.leakageLimitEntityId -> curr.copy(leakageLimitMa = value)
                curr.overcurrentLimitEntityId -> curr.copy(overcurrentLimitA = value)
                curr.overvoltageLimitEntityId -> curr.copy(overvoltageLimitV = value)
                curr.undervoltageLimitEntityId -> curr.copy(undervoltageLimitV = value)
                curr.tempLimitEntityId -> curr.copy(tempLimitC = value)
                curr.powerLimitEntityId -> curr.copy(powerLimitW = value)
                curr.recloseDelayEntityId -> curr.copy(recloseDelaySeconds = value)
                curr.autoRecloseEntityId -> curr.copy(autoRecloseTimes = value.toInt())
                else -> {
                    val updatedList = curr.customFaultSettings.map {
                        if (it.entityId == entityId) it.copy(numValue = value, state = String.format(Locale.US, "%.1f", value)) else it
                    }
                    curr.copy(customFaultSettings = updatedList)
                }
            }
            _powerMeterDataFlow.value = updated
            preferencesManager.saveCachedPowerMeterData(updated)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val domain = if (entityId.startsWith("input_number.")) "input_number" else "number"
            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
                put("value", value)
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$cleanUrl/api/services/$domain/set_value")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi đặt thông số: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun selectOption(entityId: String, option: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.failure(IllegalStateException("Chưa kết nối Home Assistant"))
        }

        // Optimistic update
        val curr = _powerMeterDataFlow.value
        if (curr != null) {
            val updatedList = curr.customFaultSettings.map {
                if (it.entityId == entityId) it.copy(state = option) else it
            }
            val updated = curr.copy(customFaultSettings = updatedList)
            _powerMeterDataFlow.value = updated
            preferencesManager.saveCachedPowerMeterData(updated)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val domain = if (entityId.startsWith("input_select.")) "input_select" else "select"
            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
                put("option", option)
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$cleanUrl/api/services/$domain/select_option")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi chọn chế độ: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchAllEntities(): Result<List<HaEntity>> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.failure(IllegalStateException("Chưa kết nối Home Assistant"))
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val request = Request.Builder()
                .url("$cleanUrl/api/states")
                .header("Authorization", "Bearer $cleanToken")
                .header("Content-Type", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Lỗi API states: ${response.code}"))
                }
                val body = response.body?.string().orEmpty()
                val jsonArray = JSONArray(body)
                val list = ArrayList<HaEntity>()

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i) ?: continue
                    val entityId = obj.optString("entity_id", "")
                    val state = obj.optString("state", "")
                    val attrs = obj.optJSONObject("attributes") ?: JSONObject()
                    val friendlyName = attrs.optString("friendly_name", entityId)
                    val unit = attrs.optString("unit_of_measurement").takeIf { it.isNotBlank() }
                    val devClass = attrs.optString("device_class").takeIf { it.isNotBlank() }

                    list.add(
                        HaEntity(
                            entityId = entityId,
                            state = state,
                            friendlyName = friendlyName,
                            unitOfMeasurement = unit,
                            deviceClass = devClass
                        )
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchLights(): Result<List<SmartLight>> = withContext(Dispatchers.IO) {
        val res = syncAll()
        val current = _lightsFlow.value
        if (current.isNotEmpty() || res.isSuccess) {
            Result.success(current)
        } else {
            Result.failure(res.exceptionOrNull() ?: IllegalStateException("Chưa cấu hình kết nối hoặc không tìm thấy đèn"))
        }
    }

    private fun parseLightsFromJson(jsonArray: JSONArray): List<SmartLight> {
        val detectedLights = mutableListOf<SmartLight>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: continue
            val entityId = obj.optString("entity_id", "")
            val entityIdLower = entityId.lowercase()
            val attrs = obj.optJSONObject("attributes") ?: JSONObject()
            val friendlyName = attrs.optString("friendly_name", entityId)
            val fnLower = friendlyName.lowercase()
            val platform = attrs.optString("platform", "").lowercase()
            val integration = attrs.optString("integration", "").lowercase()
            val model = attrs.optString("model", "").lowercase()
            val miotType = attrs.optString("miot_type", "")
            val stateUpdater = attrs.optString("state_updater", "").lowercase()
            val lanIp = attrs.optString("lan_ip", "")

            // 1. Kiểm tra xem có phải là đèn hoặc công tắc đèn không
            val isLightDomain = entityIdLower.startsWith("light.")
            val isLightSwitch = entityIdLower.startsWith("switch.") && (
                fnLower.contains("đèn") || fnLower.contains("den") || fnLower.contains("light") ||
                entityIdLower.contains("den") || entityIdLower.contains("light") ||
                model.contains("light") || model.contains("lamp") || model.contains("mono") ||
                attrs.optString("device_class").equals("light", true)
            )

            if (!isLightDomain && !isLightSwitch) {
                continue
            }

            // 2. LOẠI BỎ TRIỆT ĐỂ ĐÈN BÁO / ĐÈN LED CHỈ THỊ (Indicator LED / Status light / Breaker LED)
            // Đây là lý do xuất hiện cái "LED" lạc loài từ Aptomat / Công tắc / Gateway
            val isIndicatorOrBreakerLed =
                entityIdLower.contains("indicator") || fnLower.contains("indicator") ||
                entityIdLower.contains("sanmei") || // Aptomat Sanmei S1
                entityIdLower.contains("breaker") ||
                entityIdLower.contains("loudian") ||
                entityIdLower.contains("valve") ||
                fnLower.contains("đèn báo") || fnLower.contains("den bao") ||
                fnLower.contains("chỉ thị") || fnLower.contains("chi thi") ||
                fnLower.contains("đèn trạng thái") || fnLower.contains("đèn nền") ||
                fnLower.contains("backlight") ||
                fnLower == "led" || entityIdLower.endsWith(".led") ||
                (entityIdLower.contains("led") && (
                    entityIdLower.contains("status") || entityIdLower.contains("switch") ||
                    entityIdLower.contains("btn") || entityIdLower.contains("button")
                ))

            if (isIndicatorOrBreakerLed) {
                continue
            }

            // 3. Nhận diện các thuộc tính đặc trưng của Xiaomi MIoT (hass-xiaomi-miot / Local LAN)
            val isXiaomiMiot = miotType.isNotBlank() ||
                    attrs.has("miot_type") ||
                    stateUpdater.isNotBlank() ||
                    lanIp.isNotBlank() ||
                    attrs.has("miot_local") ||
                    attrs.has("miot_action") ||
                    attrs.has("miot_schema") ||
                    attrs.has("miot_token") ||
                    entityIdLower.contains("miot") ||
                    entityIdLower.contains("xiaomi_miot") ||
                    platform.contains("miot") ||
                    integration.contains("miot") ||
                    model.startsWith("yeelink.") ||
                    model.startsWith("cuco.") ||
                    model.startsWith("philips.") ||
                    model.startsWith("opple.") ||
                    model.startsWith("leshi.") ||
                    model.startsWith("linp.") ||
                    model.startsWith("ptx.") ||
                    model.startsWith("lumi.") ||
                    model.startsWith("xiaomi.") ||
                    model.startsWith("zimi.") ||
                    model.startsWith("chuangmi.")

            val isExplicitCloud = stateUpdater == "cloud" || attrs.optBoolean("miot_cloud", false)
            val isLocalLan = isXiaomiMiot && !isExplicitCloud

            val stateStr = obj.optString("state", "").lowercase()
            val isOn = stateStr == "on"
            val brightnessRaw = attrs.optInt("brightness", -1)
            val supportsBrightness = isLightDomain && (
                brightnessRaw >= 0 || (attrs.optJSONArray("supported_color_modes")?.length() ?: 0) > 1
            )
            val brightness = if (brightnessRaw > 0) (brightnessRaw / 255.0f).coerceIn(0.01f, 1.0f) else (if (isOn) 1.0f else 0.0f)
            val room = detectRoom(friendlyName, entityId)

            // Phân tích chế độ màu RGB và nhiệt độ màu (CCT)
            val supportedColorModes = attrs.optJSONArray("supported_color_modes")
            val supportedFeatures = attrs.optInt("supported_features", 0)

            val hasColorTempMode = if (supportedColorModes != null) {
                (0 until supportedColorModes.length()).any { supportedColorModes.optString(it) == "color_temp" }
            } else {
                (supportedFeatures and 2) != 0 || attrs.has("color_temp") || attrs.has("color_temp_kelvin")
            }

            val hasRgbMode = if (supportedColorModes != null) {
                (0 until supportedColorModes.length()).any {
                    val m = supportedColorModes.optString(it).lowercase()
                    m == "rgb" || m == "rgbw" || m == "rgbww" || m == "hs" || m == "xy"
                }
            } else {
                (supportedFeatures and 16) != 0 || attrs.has("rgb_color") || attrs.has("hs_color")
            }

            val isKnownColorBulb = model.contains("color") || model.contains("bulb") || model.contains("yeelink") ||
                    fnLower.contains("bulb") || fnLower.contains("color") || fnLower.contains("gác") || entityIdLower.contains("gac")

            val supportsColorTemp = isLightDomain && (hasColorTempMode || isKnownColorBulb || attrs.has("color_temp") || attrs.has("color_temp_kelvin"))
            val supportsRgb = isLightDomain && (hasRgbMode || isKnownColorBulb)

            val colorTempKelvin = attrs.optInt("color_temp_kelvin", -1).takeIf { it > 0 }
                ?: (attrs.optInt("color_temp", -1).takeIf { it > 0 }?.let { 1_000_000 / it })
                ?: 4000

            val minK = attrs.optInt("min_color_temp_kelvin", -1).takeIf { it > 0 }
                ?: (attrs.optInt("max_mireds", -1).takeIf { it > 0 }?.let { 1_000_000 / it })
                ?: 1700

            val maxK = attrs.optInt("max_color_temp_kelvin", -1).takeIf { it > 0 }
                ?: (attrs.optInt("min_mireds", -1).takeIf { it > 0 }?.let { 1_000_000 / it })
                ?: 6500

            val rgbArr = attrs.optJSONArray("rgb_color")
            val currentRgb = if (rgbArr != null && rgbArr.length() >= 3) {
                listOf(rgbArr.optInt(0, 255), rgbArr.optInt(1, 255), rgbArr.optInt(2, 255))
            } else null

            val colorMode = attrs.optString("color_mode", if (supportsRgb) "rgb" else "color_temp")

            // Xử lý tên đèn: Ưu tiên tên tùy chỉnh người dùng đổi trong App nếu có;
            // Tiếp theo là tên friendly_name từ Home Assistant sau khi loại bỏ hậu tố thừa (" Light", " light")
            val customName = preferencesManager.getCustomLightName(entityId)
            val cleanedName = cleanLightName(friendlyName)
            val finalDisplayName = when {
                !customName.isNullOrBlank() -> customName
                cleanedName.isNotBlank() -> cleanedName
                else -> entityId
            }

            val lightItem = SmartLight(
                id = entityId,
                name = finalDisplayName,
                room = room,
                isOn = isOn,
                brightness = brightness,
                supportsBrightness = supportsBrightness,
                isMiot = isXiaomiMiot,
                isLocalLan = isLocalLan,
                miotModel = if (model.isNotBlank()) model else null,
                colorTemp = attrs.optInt("color_temp", -1).takeIf { it > 0 },
                colorTempKelvin = colorTempKelvin,
                minKelvin = minK,
                maxKelvin = maxK,
                rgbColor = currentRgb,
                supportsColorTemp = supportsColorTemp,
                supportsRgb = supportsRgb,
                colorMode = colorMode
            )

            detectedLights.add(lightItem)
        }

        return detectedLights.distinctBy { it.id }
    }

    private fun parseScaleFromJson(jsonArray: JSONArray): MijiaScaleData {
        val current = _scaleDataFlow.value ?: MijiaScaleData()
        var primaryWeight: Double? = null
        var fallbackWeight: Double? = null
        var idealWeightFromHa: Double? = null
        var impedance: Double? = null
        var bodyFat: Double? = null
        var bmiFromHa: Double? = null
        var muscle: Double? = null
        var skeletalMuscle: Double? = null
        var bodyCellMass: Double? = null
        var water: Double? = null
        var extracellularWater: Double? = null
        var intracellularWater: Double? = null
        var ecwTbwRatio: Double? = null
        var protein: Double? = null
        var bone: Double? = null
        var visceral: Int? = null
        var heartRate: Int? = null
        var bmrFromHa: Int? = null
        var metabolicAge: Int? = null
        var bodyScore: Int? = null
        var bodyType: String? = null
        var fatFreeFromHa: Double? = null
        var timestampStr: String? = null

        for (i in 0 until jsonArray.length()) {
            val entity = jsonArray.optJSONObject(i) ?: continue
            val entityId = entity.optString("entity_id", "").lowercase()
            val stateStr = entity.optString("state", "")
            val stateNum = stateStr.toDoubleOrNull()
            val attrs = entity.optJSONObject("attributes") ?: JSONObject()
            val friendlyName = attrs.optString("friendly_name", "").lowercase()
            val unit = attrs.optString("unit_of_measurement", "").trim().lowercase()

            val isScaleRelated = entityId.contains("scale") || entityId.contains("s400") || entityId.contains("mijia") ||
                    entityId.contains("body_composition") || friendlyName.contains("cân") || friendlyName.contains("scale") ||
                    entityId.contains("bodymiscale")

            if (isScaleRelated) {
                // Đọc từ attributes nếu entity gộp dữ liệu
                if (attrs.has("weight") && attrs.optDouble("weight") > 10.0) primaryWeight = attrs.optDouble("weight")
                if (attrs.has("ideal_weight") && attrs.optDouble("ideal_weight") > 10.0) idealWeightFromHa = attrs.optDouble("ideal_weight")
                if (attrs.has("impedance")) impedance = attrs.optDouble("impedance")
                if (attrs.has("body_fat")) bodyFat = attrs.optDouble("body_fat")
                if (attrs.has("bmi")) bmiFromHa = attrs.optDouble("bmi")
                if (attrs.has("muscle_mass")) muscle = attrs.optDouble("muscle_mass")
                if (attrs.has("skeletal_muscle_mass")) skeletalMuscle = attrs.optDouble("skeletal_muscle_mass")
                if (attrs.has("body_cell_mass")) bodyCellMass = attrs.optDouble("body_cell_mass")
                if (attrs.has("water") || attrs.has("tbw")) water = attrs.optDouble("water", attrs.optDouble("tbw"))
                if (attrs.has("extracellular_water") || attrs.has("ecw")) extracellularWater = attrs.optDouble("extracellular_water", attrs.optDouble("ecw"))
                if (attrs.has("intracellular_water") || attrs.has("icw")) intracellularWater = attrs.optDouble("intracellular_water", attrs.optDouble("icw"))
                if (attrs.has("ecw_tbw_ratio") || attrs.has("ecw_to_tbw_ratio")) ecwTbwRatio = attrs.optDouble("ecw_tbw_ratio", attrs.optDouble("ecw_to_tbw_ratio"))
                if (attrs.has("protein")) protein = attrs.optDouble("protein")
                if (attrs.has("bone_mass")) bone = attrs.optDouble("bone_mass")
                if (attrs.has("visceral_fat")) visceral = attrs.optInt("visceral_fat")
                if (attrs.has("heart_rate")) heartRate = attrs.optInt("heart_rate")
                if (attrs.has("bmr")) bmrFromHa = attrs.optInt("bmr")
                if (attrs.has("metabolic_age")) metabolicAge = attrs.optInt("metabolic_age")
                if (attrs.has("body_score")) bodyScore = attrs.optInt("body_score")
                if (attrs.has("body_type")) bodyType = attrs.optString("body_type")
                if (attrs.has("lean_mass")) fatFreeFromHa = attrs.optDouble("lean_mass")

                // Cân nặng lý tưởng / tiêu chuẩn (bodymiscale)
                if (stateNum != null && stateNum > 10.0 && (entityId.contains("ideal_weight") || entityId.contains("standard_weight") || friendlyName.contains("lý tưởng"))) {
                    idealWeightFromHa = stateNum
                }

                // Cân nặng thực tế: loại trừ tuyệt đối ideal, standard, target, goal, diff, control, muscle, bone, fat, cell, lean
                val isWeightEntity = entityId.contains("weight") || friendlyName.contains("cân nặng") || (unit == "kg" && (entityId.contains("scale") || entityId.contains("cân")))
                val isExcludedFromActualWeight = entityId.contains("ideal") || entityId.contains("standard") || entityId.contains("target") ||
                        entityId.contains("control") || entityId.contains("diff") || entityId.contains("goal") ||
                        entityId.contains("muscle") || entityId.contains("bone") || entityId.contains("fat") ||
                        entityId.contains("cell") || entityId.contains("lean") ||
                        friendlyName.contains("lý tưởng") || friendlyName.contains("tiêu chuẩn") || friendlyName.contains("mục tiêu") ||
                        friendlyName.contains("cơ") || friendlyName.contains("xương") || friendlyName.contains("mỡ") ||
                        friendlyName.contains("nạc") || friendlyName.contains("tế bào")

                if (stateNum != null && stateNum > 10.0 && stateNum < 250.0 && isWeightEntity && !isExcludedFromActualWeight) {
                    val isExplicitWeightSensor = entityId.endsWith("_weight") || entityId.endsWith(".weight") ||
                            (entityId.contains("bodymiscale") && entityId.endsWith("weight")) ||
                            friendlyName == "cân nặng" || friendlyName == "weight"

                    if (isExplicitWeightSensor) {
                        primaryWeight = stateNum
                        lastDetectedScaleWeightEntityId = entity.optString("entity_id", "")
                        val lastChanged = entity.optString("last_changed", "")
                        if (lastChanged.isNotBlank()) {
                            try {
                                val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone("UTC")
                                }
                                val date = isoParser.parse(if (lastChanged.length >= 19) lastChanged.substring(0, 19) else lastChanged)
                                if (date != null) {
                                    timestampStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(date)
                                }
                            } catch (_: Exception) {}
                        }
                    } else if (primaryWeight == null) {
                        fallbackWeight = stateNum
                        if (lastDetectedScaleWeightEntityId == null) {
                            lastDetectedScaleWeightEntityId = entity.optString("entity_id", "")
                        }
                    }
                }

                if (stateNum != null && (entityId.contains("impedance") || friendlyName.contains("trở kháng") || unit == "ohm" || unit == "ω")) {
                    impedance = stateNum
                }
                if (stateNum != null && (entityId.contains("body_fat") || friendlyName.contains("mỡ") || friendlyName.contains("fat")) && !entityId.contains("visceral") && !friendlyName.contains("nội tạng")) {
                    bodyFat = stateNum
                }
                if (stateNum != null && (entityId.contains("bmi") || friendlyName.contains("bmi"))) {
                    bmiFromHa = stateNum
                }
                // Cơ xương
                if (stateNum != null && (entityId.contains("skeletal_muscle") || friendlyName.contains("cơ xương") || friendlyName.contains("skeletal"))) {
                    skeletalMuscle = stateNum
                }
                // Khối lượng cơ
                else if (stateNum != null && (entityId.contains("muscle_mass") || entityId.contains("muscle") || friendlyName.contains("khối lượng cơ") || friendlyName.contains("cơ"))) {
                    muscle = stateNum
                }

                // Khối lượng tế bào cơ thể (Body Cell Mass)
                if (stateNum != null && (entityId.contains("body_cell_mass") || entityId.contains("cell_mass") || friendlyName.contains("tế bào"))) {
                    bodyCellMass = stateNum
                }

                // Extracellular Water (ECW)
                if (stateNum != null && (entityId.contains("extracellular_water") || entityId.contains("extracellular") || (entityId.contains("ecw") && !entityId.contains("ratio") && !entityId.contains("tbw")) || friendlyName.contains("ngoài tế bào"))) {
                    extracellularWater = stateNum
                }

                // Intracellular Water (ICW)
                if (stateNum != null && (entityId.contains("intracellular_water") || entityId.contains("intracellular") || entityId.contains("icw") || friendlyName.contains("trong tế bào"))) {
                    intracellularWater = stateNum
                }

                // ECW/TBW Ratio
                if (stateNum != null && (entityId.contains("ecw_tbw") || entityId.contains("ecw_to_tbw") || (entityId.contains("ratio") && entityId.contains("ecw")) || friendlyName.contains("ecw/tbw") || (friendlyName.contains("ecw") && friendlyName.contains("tbw")))) {
                    ecwTbwRatio = stateNum
                }

                // Tổng lượng nước (%)
                if (stateNum != null && (entityId.contains("water") || entityId.contains("tbw") || friendlyName.contains("nước")) &&
                    !entityId.contains("extra") && !entityId.contains("intra") && !entityId.contains("ratio") && !friendlyName.contains("ngoài") && !friendlyName.contains("trong")) {
                    water = stateNum
                }

                // Protein (%)
                if (stateNum != null && (entityId.contains("protein") || friendlyName.contains("đạm") || friendlyName.contains("protein"))) {
                    protein = stateNum
                }

                // Bone mass
                if (stateNum != null && (entityId.contains("bone") || friendlyName.contains("xương"))) {
                    bone = stateNum
                }

                // Visceral fat
                if (stateNum != null && (entityId.contains("visceral") || friendlyName.contains("nội tạng"))) {
                    visceral = stateNum.toInt()
                }

                // Heart rate
                if (stateNum != null && (entityId.contains("heart_rate") || friendlyName.contains("nhịp tim") || unit == "bpm")) {
                    heartRate = stateNum.toInt()
                }

                // BMR
                if (stateNum != null && (entityId.contains("bmr") || friendlyName.contains("chuyển hóa") || friendlyName.contains("trao đổi chất") || unit == "kcal")) {
                    bmrFromHa = stateNum.toInt()
                }

                // Metabolic Age
                if (stateNum != null && (entityId.contains("metabolic_age") || (entityId.contains("age") && entityId.contains("metabolic")) || friendlyName.contains("metabolic age") || friendlyName.contains("tuổi trao đổi") || friendlyName.contains("tuổi sinh học"))) {
                    metabolicAge = stateNum.toInt()
                }

                // Body Score
                if (stateNum != null && (entityId.contains("body_score") || entityId.contains("score") || friendlyName.contains("body score") || friendlyName.contains("điểm thể chất"))) {
                    bodyScore = stateNum.toInt()
                }

                // Body Type
                if (entityId.contains("body_type") || friendlyName.contains("body type") || friendlyName.contains("thể trạng")) {
                    if (stateStr.isNotBlank() && stateStr != "unavailable" && stateStr != "unknown") {
                        bodyType = stateStr
                    }
                }

                // Lean mass
                if (stateNum != null && (entityId.contains("lean_mass") || entityId.contains("fat_free") || friendlyName.contains("không mỡ"))) {
                    fatFreeFromHa = stateNum
                }
            }
        }

        val finalWeight = primaryWeight ?: fallbackWeight ?: current.weightKg
        val finalTime = timestampStr ?: current.lastMeasuredTime

        val heightM = 1.69
        val calcBmi = bmiFromHa ?: (Math.round((finalWeight / (heightM * heightM)) * 10.0) / 10.0)
        val finalFatPct = bodyFat ?: current.bodyFatPercentage
        val finalMuscleKg = muscle ?: current.muscleMassKg
        val finalSkeletalMuscleKg = skeletalMuscle ?: current.skeletalMuscleMassKg
        val finalBodyCellMassKg = bodyCellMass ?: current.bodyCellMassKg
        val finalWaterPct = water ?: current.bodyWaterPercentage
        val finalExtracellularWaterKg = extracellularWater ?: current.extracellularWaterKg
        val finalIntracellularWaterKg = intracellularWater ?: current.intracellularWaterKg
        val finalEcwTbwRatio = ecwTbwRatio ?: current.ecwTbwRatio
        val finalProteinPct = protein ?: current.proteinPercentage
        val finalBoneKg = bone ?: current.boneMineralMassKg
        val finalVisceral = visceral ?: current.visceralFatRating
        val finalHeartRate = heartRate ?: current.heartRateBpm
        val finalImpedance = impedance ?: current.impedance
        val finalBmr = bmrFromHa ?: current.bmrKcal
        val finalMetabolicAge = metabolicAge ?: current.metabolicAge
        val finalBodyScore = bodyScore ?: current.bodyScore
        val (normalizedType, localizedType) = shuzuko.home.domain.model.normalizeBodyType(
            bodyType ?: current.bodyType,
            calcBmi,
            finalFatPct
        )

        val userHeightM = if (calcBmi > 10.0) Math.sqrt(finalWeight / calcBmi) else 1.69
        val stdWeight = idealWeightFromHa ?: (Math.round(22.0 * userHeightM * userHeightM * 10.0) / 10.0)
        val weightDiff = Math.round((stdWeight - finalWeight) * 10.0) / 10.0
        val muscleDiff = Math.round(((stdWeight * 0.45) - finalMuscleKg).coerceAtLeast(0.0) * 10.0) / 10.0
        val fatCtrl = if (finalFatPct < 10.0) "Giữ nguyên cân nặng" else if (finalFatPct > 20.0) "Cần giảm mỡ" else "Duy trì ổn định"

        val adviceText = if (calcBmi < 18.5) {
            "Bạn đang có thể trạng gầy, dễ dẫn đến thiếu hụt dinh dưỡng và rối loạn chuyển hóa. Nên ăn đủ 3 bữa đúng giờ và bổ sung nhiều thực phẩm giàu đạm để tăng cường dưỡng chất cần thiết."
        } else if (calcBmi in 18.5..24.0) {
            "Thể trạng của bạn đang ở mức rất cân đối và khỏe mạnh. Hãy duy trì chế độ dinh dưỡng lành mạnh kết hợp tập luyện thể dục đều đặn."
        } else {
            "Chỉ số cơ thể cho thấy bạn đang thừa cân. Khuyến nghị tăng cường hoạt động thể chất và điều chỉnh chế độ ăn giảm bớt đường, tinh bột và dầu mỡ."
        }

        val finalFatFreeKg = fatFreeFromHa ?: (Math.round((finalWeight * (1.0 - (finalFatPct / 100.0))) * 10.0) / 10.0)

        val status = if (calcBmi < 18.5) "Thiếu cân" else if (calcBmi < 24.0) "Bình thường" else "Thừa cân"
        val statusEn = if (calcBmi < 18.5) "Under" else if (calcBmi < 24.0) "Standard" else "Overweight"

        // Cập nhật hoặc lưu snapshot đầy đủ vào trendHistory
        val updatedHistory = current.trendHistory.toMutableList()
        val todayLabel = try {
            val dPart = finalTime.split(" ")[0].split("/")
            if (dPart.size >= 2) "${dPart[0]}/${dPart[1]}" else "16/10"
        } catch (_: Exception) { "16/10" }

        val newRecord = shuzuko.home.domain.model.ScaleWeightRecord(
            dateLabel = todayLabel,
            weightKg = Math.round(finalWeight * 10.0) / 10.0,
            fullTime = finalTime,
            bmi = calcBmi,
            bodyFatPercentage = finalFatPct,
            muscleMassKg = Math.round(finalMuscleKg * 10.0) / 10.0,
            bodyScore = finalBodyScore,
            bodyWaterPercentage = finalWaterPct,
            visceralFatRating = finalVisceral,
            metabolicAge = finalMetabolicAge,
            skeletalMuscleMassKg = Math.round(finalSkeletalMuscleKg * 10.0) / 10.0,
            bodyCellMassKg = Math.round(finalBodyCellMassKg * 10.0) / 10.0,
            boneMineralMassKg = finalBoneKg,
            proteinPercentage = finalProteinPct,
            fatFreeBodyWeightKg = finalFatFreeKg,
            heartRateBpm = finalHeartRate,
            ecwTbwRatio = finalEcwTbwRatio,
            bmrKcal = finalBmr,
            bodyTypeVi = localizedType
        )

        if (updatedHistory.isNotEmpty()) {
            val last = updatedHistory.last()
            if (last.dateLabel == todayLabel || last.dateLabel == "16/10") {
                updatedHistory[updatedHistory.size - 1] = newRecord
            } else {
                updatedHistory.add(newRecord)
                if (updatedHistory.size > 20) updatedHistory.removeAt(0)
            }
        } else {
            updatedHistory.add(newRecord)
        }

        return current.copy(
            weightKg = Math.round(finalWeight * 10.0) / 10.0,
            lastMeasuredTime = finalTime,
            weightStatus = status,
            weightStatusEn = statusEn,
            bmi = calcBmi,
            bodyFatPercentage = finalFatPct,
            muscleMassKg = Math.round(finalMuscleKg * 10.0) / 10.0,
            skeletalMuscleMassKg = Math.round(finalSkeletalMuscleKg * 10.0) / 10.0,
            bodyCellMassKg = Math.round(finalBodyCellMassKg * 10.0) / 10.0,
            bodyWaterPercentage = finalWaterPct,
            bodyWaterMassKg = Math.round(finalWeight * (finalWaterPct / 100.0) * 10.0) / 10.0,
            extracellularWaterKg = Math.round(finalExtracellularWaterKg * 10.0) / 10.0,
            intracellularWaterKg = Math.round(finalIntracellularWaterKg * 10.0) / 10.0,
            ecwTbwRatio = Math.round(finalEcwTbwRatio * 100.0) / 100.0,
            proteinPercentage = finalProteinPct,
            proteinMassKg = Math.round(finalWeight * (finalProteinPct / 100.0) * 10.0) / 10.0,
            boneMineralMassKg = finalBoneKg,
            visceralFatRating = finalVisceral,
            heartRateBpm = finalHeartRate,
            impedance = finalImpedance,
            bmrKcal = finalBmr,
            metabolicAge = finalMetabolicAge,
            bodyScore = finalBodyScore,
            bodyScoreAdvice = adviceText,
            bodyType = normalizedType,
            bodyTypeVi = localizedType,
            standardWeightKg = stdWeight,
            weightControlKg = weightDiff,
            fatControl = fatCtrl,
            muscleControlKg = muscleDiff,
            fatFreeBodyWeightKg = finalFatFreeKg,
            trendHistory = updatedHistory,
            isConnected = true
        )
    }

    private fun parseAirFryerFromJson(jsonArray: JSONArray): AirFryerData {
        val current = _airFryerDataFlow.value ?: preferencesManager.loadCachedAirFryerData()
        var entityFound: String? = null
        var isCooking = false
        var targetTemp = current.targetTempC
        var remainingMins = current.remainingMinutes
        var name = current.name

        for (i in 0 until jsonArray.length()) {
            val entity = jsonArray.optJSONObject(i) ?: continue
            val entityId = entity.optString("entity_id", "").lowercase()
            val stateStr = entity.optString("state", "")
            val attrs = entity.optJSONObject("attributes") ?: JSONObject()
            val friendlyName = attrs.optString("friendly_name", "")

            if (entityId.contains("fryer") || entityId.contains("air_fryer") || entityId.contains("noi_chien") ||
                friendlyName.lowercase().contains("nồi chiên") || friendlyName.lowercase().contains("air fryer")) {
                entityFound = entity.optString("entity_id", "")
                if (friendlyName.isNotBlank()) name = friendlyName
                isCooking = stateStr.equals("on", true) || stateStr.equals("cooking", true) || stateStr.equals("running", true)
                val temp = attrs.optInt("target_temperature", -1).takeIf { it > 0 }
                    ?: attrs.optInt("temperature", -1).takeIf { it > 0 }
                if (temp != null) targetTemp = temp
                val time = attrs.optInt("remaining_time", -1).takeIf { it > 0 }
                    ?: attrs.optInt("time", -1).takeIf { it > 0 }
                if (time != null) remainingMins = time
                break
            }
        }

        return current.copy(
            entityId = entityFound ?: current.entityId,
            name = name,
            isCooking = isCooking,
            targetTempC = targetTemp,
            remainingMinutes = remainingMins,
            isOnline = true
        )
    }

    private fun parseRouterFromJson(jsonArray: JSONArray): RouterData {
        val current = _routerDataFlow.value ?: preferencesManager.loadCachedRouterData()
        var entityFound: String? = null
        var name = current.name
        var devicesCount = current.connectedDevicesCount
        var dlSpeed = current.downloadSpeedMbps
        var ulSpeed = current.uploadSpeedMbps
        var ip = current.ipAddress

        for (i in 0 until jsonArray.length()) {
            val entity = jsonArray.optJSONObject(i) ?: continue
            val entityId = entity.optString("entity_id", "").lowercase()
            val stateStr = entity.optString("state", "")
            val stateNum = stateStr.toDoubleOrNull()
            val attrs = entity.optJSONObject("attributes") ?: JSONObject()
            val friendlyName = attrs.optString("friendly_name", "")

            if (entityId.contains("router") || entityId.contains("openwrt") || entityId.contains("asus") ||
                friendlyName.lowercase().contains("router")) {
                entityFound = entity.optString("entity_id", "")
                if (friendlyName.isNotBlank() && !friendlyName.lowercase().contains("speed")) name = friendlyName
                if (attrs.has("devices") || attrs.has("connected_clients")) {
                    devicesCount = attrs.optInt("devices", devicesCount)
                }
                if (attrs.has("wan_ip")) {
                    ip = attrs.optString("wan_ip", ip)
                }
                if (stateNum != null) {
                    if (entityId.contains("download") || entityId.contains("kbs_get") || entityId.contains("rx")) {
                        dlSpeed = stateNum
                    } else if (entityId.contains("upload") || entityId.contains("kbs_post") || entityId.contains("tx")) {
                        ulSpeed = stateNum
                    } else if (stateNum in 1.0..100.0 && (entityId.contains("device") || entityId.contains("client") || entityId.contains("host"))) {
                        devicesCount = stateNum.toInt()
                    }
                }
            }
        }

        return current.copy(
            entityId = entityFound ?: current.entityId,
            name = name,
            connectedDevicesCount = devicesCount,
            downloadSpeedMbps = dlSpeed,
            uploadSpeedMbps = ulSpeed,
            ipAddress = ip,
            isOnline = true
        )
    }

    override suspend fun toggleLight(entityId: String, turnOn: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        // Cập nhật phản hồi ngay lập tức trên UI (Optimistic update 0ms delay)
        val currentList = _lightsFlow.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == entityId }
        if (idx >= 0) {
            val prev = currentList[idx]
            val newBrightness = if (turnOn) (if (prev.brightness > 0.05f) prev.brightness else 0.8f) else 0.0f
            currentList[idx] = currentList[idx].copy(isOn = turnOn, brightness = newBrightness)
            _lightsFlow.value = currentList
        }

        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.success(true)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val domain = if (entityId.startsWith("light.")) "light" else "switch"
            val service = if (turnOn) "turn_on" else "turn_off"

            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("$cleanUrl/api/services/$domain/$service")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi điều khiển đèn: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setLightBrightness(entityId: String, brightness: Float): Result<Boolean> = withContext(Dispatchers.IO) {
        val clamped = brightness.coerceIn(0.0f, 1.0f)
        val shouldBeOn = clamped > 0.01f

        val currentList = _lightsFlow.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == entityId }
        if (idx >= 0) {
            currentList[idx] = currentList[idx].copy(
                brightness = if (shouldBeOn) clamped else 0.0f,
                isOn = shouldBeOn
            )
            _lightsFlow.value = currentList
        }

        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.success(true)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val domain = if (entityId.startsWith("light.")) "light" else "switch"
            val service = if (shouldBeOn) "turn_on" else "turn_off"

            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
                if (domain == "light" && shouldBeOn) {
                    put("brightness_pct", (clamped * 100).toInt().coerceIn(1, 100))
                }
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("$cleanUrl/api/services/$domain/$service")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi chỉnh độ sáng: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setLightColorTemp(entityId: String, kelvin: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        val clampedKelvin = kelvin.coerceIn(1700, 6500)

        // Optimistic UI update tức thì (0ms latency)
        val currentList = _lightsFlow.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == entityId }
        if (idx >= 0) {
            currentList[idx] = currentList[idx].copy(
                colorTempKelvin = clampedKelvin,
                colorMode = "color_temp",
                isOn = true
            )
            _lightsFlow.value = currentList
        }

        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.success(true)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
                put("color_temp_kelvin", clampedKelvin)
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("$cleanUrl/api/services/light/turn_on")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi đổi nhiệt độ màu: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setLightRgbColor(entityId: String, red: Int, green: Int, blue: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        val r = red.coerceIn(0, 255)
        val g = green.coerceIn(0, 255)
        val b = blue.coerceIn(0, 255)

        // Optimistic UI update tức thì (0ms latency)
        val currentList = _lightsFlow.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == entityId }
        if (idx >= 0) {
            currentList[idx] = currentList[idx].copy(
                rgbColor = listOf(r, g, b),
                colorMode = "rgb",
                isOn = true
            )
            _lightsFlow.value = currentList
        }

        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.success(true)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val jsonBody = JSONObject().apply {
                put("entity_id", entityId)
                put("rgb_color", org.json.JSONArray().apply {
                    put(r)
                    put(g)
                    put(b)
                })
            }
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("$cleanUrl/api/services/light/turn_on")
                .header("Authorization", "Bearer $cleanToken")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(IllegalStateException("Lỗi đổi màu RGB: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun turnAllLights(turnOn: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        val currentList = _lightsFlow.value.map { it.copy(isOn = turnOn) }
        _lightsFlow.value = currentList

        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.success(true)
        }

        try {
            val cleanUrl = normalizeUrl(config.serverUrl)
            val cleanToken = config.accessToken.trim()
            val lightIds = currentList.filter { it.id.startsWith("light.") }.map { it.id }
            val switchIds = currentList.filter { it.id.startsWith("switch.") }.map { it.id }
            val service = if (turnOn) "turn_on" else "turn_off"

            if (lightIds.isNotEmpty()) {
                val jsonBody = JSONObject().apply {
                    put("entity_id", JSONArray(lightIds))
                }
                val request = Request.Builder()
                    .url("$cleanUrl/api/services/light/$service")
                    .header("Authorization", "Bearer $cleanToken")
                    .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().close()
            }

            if (switchIds.isNotEmpty()) {
                val jsonBody = JSONObject().apply {
                    put("entity_id", JSONArray(switchIds))
                }
                val request = Request.Builder()
                    .url("$cleanUrl/api/services/switch/$service")
                    .header("Authorization", "Bearer $cleanToken")
                    .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().close()
            }

            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun renameLight(entityId: String, newName: String): Result<Boolean> = withContext(Dispatchers.IO) {
        preferencesManager.saveCustomLightName(entityId, newName)
        val currentList = _lightsFlow.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == entityId }
        if (idx >= 0) {
            val item = currentList[idx]
            val cleanedDefault = cleanLightName(item.name)
            val finalName = if (newName.isNotBlank()) newName.trim() else cleanedDefault
            currentList[idx] = item.copy(name = finalName)
            _lightsFlow.value = currentList
            preferencesManager.saveCachedLights(currentList)
        }
        Result.success(true)
    }

    private fun detectRoom(friendlyName: String, entityId: String): String {
        val lower = (friendlyName + " " + entityId).lowercase()
        return when {
            lower.contains("khách") || lower.contains("living") -> "Phòng Khách"
            lower.contains("bếp") || lower.contains("kitchen") -> "Nhà Bếp"
            lower.contains("ngủ") || lower.contains("bedroom") -> "Phòng Ngủ"
            lower.contains("ban công") || lower.contains("balcony") -> "Ban Công"
            lower.contains("tắm") || lower.contains("vệ sinh") || lower.contains("toilet") || lower.contains("wc") || lower.contains("bath") -> "Phòng Tắm"
            lower.contains("làm việc") || lower.contains("bàn") || lower.contains("desk") || lower.contains("office") -> "Bàn Làm Việc"
            lower.contains("hành lang") || lower.contains("sảnh") || lower.contains("corridor") || lower.contains("hall") -> "Hành Lang"
            lower.contains("sân") || lower.contains("garden") || lower.contains("yard") -> "Sân Vườn"
            else -> "Nhà thông minh"
        }
    }

    private fun calculateEstimatedElectricCost(kwh: Double): Long {
        val config = preferencesManager.electricPricingFlow.value
        return shuzuko.home.domain.model.ElectricityCalculator.calculateCost(kwh, config)
    }

    private fun calculateDailyCost(todayKwh: Double, monthKwh: Double, monthCost: Long): Long {
        val config = preferencesManager.electricPricingFlow.value
        return shuzuko.home.domain.model.ElectricityCalculator.calculateDailyCost(todayKwh, monthKwh, monthCost, config)
    }

    override suspend fun updateElectricityPricing(config: shuzuko.home.domain.model.ElectricityPricingConfig) = withContext(Dispatchers.IO) {
        preferencesManager.saveElectricPricingConfig(config)

        // 1. Cập nhật lại chi phí trên dữ liệu công tơ điện hiện tại
        val currentP = _powerMeterDataFlow.value
        if (currentP != null) {
            val updatedMonthCost = calculateEstimatedElectricCost(currentP.monthKwh)
            val updatedTodayCost = calculateDailyCost(currentP.todayKwh, currentP.monthKwh, updatedMonthCost)
            val updatedData = currentP.copy(
                estimatedCostVnd = updatedMonthCost,
                todayCostVnd = updatedTodayCost
            )
            _powerMeterDataFlow.value = updatedData
            preferencesManager.saveCachedPowerMeterData(updatedData)
        }

        // 2. Cập nhật lại chi phí trên lịch sử ngày
        val currentHistory = _dailyEnergyHistoryFlow.value
        if (currentHistory.isNotEmpty()) {
            val updatedHistory = currentHistory.map { record ->
                record.copy(costVnd = calculateEstimatedElectricCost(record.kwhUsed))
            }
            _dailyEnergyHistoryFlow.value = updatedHistory
            preferencesManager.saveCachedDailyEnergyHistory(updatedHistory)
        }
    }

    override suspend fun fetchDailyEnergyHistory(days: Int): Result<List<DailyEnergyRecord>> = withContext(Dispatchers.IO) {
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value
        if (config == null || !config.isConnected) {
            return@withContext Result.success(_dailyEnergyHistoryFlow.value)
        }

        val cleanUrl = normalizeUrl(config.serverUrl)
        val cleanToken = config.accessToken.trim()

        var targetEntityId: String? = null
        var isDailyUtilitySensor = false
        var liveTodaySensorVal: Double? = null

        // Tự động quét trực tiếp /api/states với cơ chế chấm điểm ưu tiên cao nhất cho "Dien Hom Nay"
        try {
            val statesReq = Request.Builder()
                .url("$cleanUrl/api/states")
                .header("Authorization", "Bearer $cleanToken")
                .get()
                .build()
            client.newCall(statesReq).execute().use { stResp ->
                if (stResp.isSuccessful) {
                    val stBody = stResp.body?.string().orEmpty()
                    val allStates = JSONArray(stBody)
                    var bestScore = -1
                    var bestEid: String? = null
                    var bestIsUtility = false
                    var bestVal: Double? = null

                    for (i in 0 until allStates.length()) {
                        val obj = allStates.optJSONObject(i) ?: continue
                        val eid = obj.optString("entity_id", "")
                        val eidLower = eid.lowercase()
                        if (!eidLower.startsWith("sensor.")) continue

                        val stateStr = obj.optString("state", "")
                        val stateVal = stateStr.toDoubleOrNull()
                        val attrs = obj.optJSONObject("attributes") ?: JSONObject()
                        val fnLower = attrs.optString("friendly_name", "").lowercase()

                        var score = 0
                        var isUtility = false

                        if (eidLower == "sensor.dien_hom_nay" || fnLower == "dien hom nay" || fnLower == "điện hôm nay") {
                            score = 100
                            isUtility = true
                        } else if (eidLower.contains("dien_hom_nay") || fnLower.contains("dien hom nay") || fnLower.contains("điện hôm nay")) {
                            score = 90
                            isUtility = true
                        } else if ((fnLower.contains("điện") || fnLower.contains("dien") || fnLower.contains("energy")) &&
                            (fnLower.contains("hôm nay") || fnLower.contains("hom nay") || fnLower.contains("today") || fnLower.contains("daily")) &&
                            !fnLower.contains("tháng") && !fnLower.contains("thang") && !fnLower.contains("month")) {
                            score = 80
                            isUtility = true
                        } else if ((eidLower.contains("hom_nay") || fnLower.contains("hôm nay") || fnLower.contains("hom nay")) &&
                            !eidLower.contains("thang") && !fnLower.contains("tháng")) {
                            score = 75
                            isUtility = true
                        } else if ((eidLower.contains("daily_energy") || eidLower.contains("today_energy")) &&
                            !eidLower.contains("month") && !fnLower.contains("month")) {
                            score = 70
                            isUtility = true
                        } else if (eidLower.contains("power_consumption_power_consumption") || eidLower.contains("total_energy") || (eidLower.contains("power_consumption") && !eidLower.contains("electrical_power"))) {
                            score = 40
                            isUtility = false
                        }

                        if (score > bestScore) {
                            bestScore = score
                            bestEid = eid
                            bestIsUtility = isUtility
                            bestVal = if (stateVal != null && stateVal >= 0) stateVal else null
                        }
                    }

                    if (bestEid != null) {
                        targetEntityId = bestEid
                        isDailyUtilitySensor = bestIsUtility
                        liveTodaySensorVal = bestVal
                        if (isDailyUtilitySensor) {
                            lastDetectedTodayEntityId = bestEid
                        } else {
                            lastDetectedEnergyEntityId = bestEid
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        if (targetEntityId.isNullOrBlank()) {
            targetEntityId = _powerMeterDataFlow.value?.todayEnergyEntityId ?: lastDetectedTodayEntityId
            isDailyUtilitySensor = !targetEntityId.isNullOrBlank()
        }
        if (targetEntityId.isNullOrBlank()) {
            targetEntityId = _powerMeterDataFlow.value?.energyEntityId ?: lastDetectedEnergyEntityId
            isDailyUtilitySensor = false
        }
        if (targetEntityId.isNullOrBlank()) {
            return@withContext Result.success(_dailyEnergyHistoryFlow.value)
        }

        try {
            val queryDays = maxOf(14, days)
            val calStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                add(Calendar.DAY_OF_YEAR, -queryDays)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val calEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
            }

            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val isoStart = isoFormatter.format(calStart.time)
            val isoEnd = isoFormatter.format(calEnd.time)
            val encodedEnd = URLEncoder.encode(isoEnd, "UTF-8")

            val historyUrl = "$cleanUrl/api/history/period/$isoStart?filter_entity_id=$targetEntityId&end_time=$encodedEnd&no_attributes=true"
            val request = Request.Builder()
                .url(historyUrl)
                .header("Authorization", "Bearer $cleanToken")
                .header("Content-Type", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val fallback = if (_dailyEnergyHistoryFlow.value.isEmpty()) generateFallbackDailyRecords(queryDays) else _dailyEnergyHistoryFlow.value
                    _dailyEnergyHistoryFlow.value = fallback
                    return@withContext Result.success(fallback)
                }
                val body = response.body?.string().orEmpty()
                val outerArray = JSONArray(body)
                val zoneId = try {
                    java.time.ZoneId.systemDefault()
                } catch (_: Exception) {
                    java.time.ZoneId.of("Asia/Ho_Chi_Minh")
                }

                val entries = mutableListOf<Pair<java.time.LocalDate, Double>>()

                for (a in 0 until outerArray.length()) {
                    val arr = outerArray.optJSONArray(a) ?: continue
                    for (i in 0 until arr.length()) {
                        val stateObj = arr.optJSONObject(i) ?: continue
                        val stateStr = stateObj.optString("state").takeIf { it.isNotBlank() }
                            ?: stateObj.optString("s")
                        val stateNum = stateStr.toDoubleOrNull() ?: continue
                        if (stateNum < 0.0) continue

                        val rawDateStr = stateObj.optString("last_changed").takeIf { it.isNotBlank() }
                            ?: stateObj.optString("last_updated").takeIf { it.isNotBlank() }
                            ?: stateObj.optString("lu").takeIf { it.isNotBlank() }
                            ?: stateObj.optString("lc").takeIf { it.isNotBlank() }
                            ?: continue

                        val localDate = parseHaDateToLocalDate(rawDateStr, zoneId)
                        if (localDate != null) {
                            entries.add(localDate to stateNum)
                        }
                    }
                }

                // Nếu truy vấn có end_time encoded chưa ra bản ghi, thử query với end_time dạng raw hoặc query phụ
                if (entries.isEmpty()) {
                    try {
                        val rawEndReq = Request.Builder()
                            .url("$cleanUrl/api/history/period/$isoStart?filter_entity_id=$targetEntityId&end_time=$isoEnd&no_attributes=true")
                            .header("Authorization", "Bearer $cleanToken")
                            .get()
                            .build()
                        client.newCall(rawEndReq).execute().use { fbResp ->
                            if (fbResp.isSuccessful) {
                                val fbBody = fbResp.body?.string().orEmpty()
                                val fbArr = JSONArray(fbBody)
                                for (a in 0 until fbArr.length()) {
                                    val arr = fbArr.optJSONArray(a) ?: continue
                                    for (i in 0 until arr.length()) {
                                        val stateObj = arr.optJSONObject(i) ?: continue
                                        val stateStr = stateObj.optString("state").takeIf { it.isNotBlank() } ?: stateObj.optString("s")
                                        val stateNum = stateStr.toDoubleOrNull() ?: continue
                                        if (stateNum < 0.0) continue
                                        val rawDateStr = stateObj.optString("last_changed").takeIf { it.isNotBlank() }
                                            ?: stateObj.optString("last_updated").takeIf { it.isNotBlank() }
                                            ?: stateObj.optString("lu").takeIf { it.isNotBlank() }
                                            ?: stateObj.optString("lc").takeIf { it.isNotBlank() }
                                            ?: continue
                                        val localDate = parseHaDateToLocalDate(rawDateStr, zoneId)
                                        if (localDate != null) {
                                            entries.add(localDate to stateNum)
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }

                if (entries.isEmpty()) {
                    try {
                        val fallbackReq = Request.Builder()
                            .url("$cleanUrl/api/history/period/$isoStart?filter_entity_id=$targetEntityId&no_attributes=true")
                            .header("Authorization", "Bearer $cleanToken")
                            .get()
                            .build()
                        client.newCall(fallbackReq).execute().use { fbResp ->
                            if (fbResp.isSuccessful) {
                                val fbBody = fbResp.body?.string().orEmpty()
                                val fbArr = JSONArray(fbBody)
                                for (a in 0 until fbArr.length()) {
                                    val arr = fbArr.optJSONArray(a) ?: continue
                                    for (i in 0 until arr.length()) {
                                        val stateObj = arr.optJSONObject(i) ?: continue
                                        val stateStr = stateObj.optString("state").takeIf { it.isNotBlank() } ?: stateObj.optString("s")
                                        val stateNum = stateStr.toDoubleOrNull() ?: continue
                                        if (stateNum < 0.0) continue
                                        val rawDateStr = stateObj.optString("last_changed").takeIf { it.isNotBlank() }
                                            ?: stateObj.optString("last_updated").takeIf { it.isNotBlank() }
                                            ?: stateObj.optString("lu").takeIf { it.isNotBlank() }
                                            ?: stateObj.optString("lc").takeIf { it.isNotBlank() }
                                            ?: continue
                                        val localDate = parseHaDateToLocalDate(rawDateStr, zoneId)
                                        if (localDate != null) {
                                            entries.add(localDate to stateNum)
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }

                val todayLocalDate = java.time.LocalDate.now(zoneId)
                val todayStr = todayLocalDate.toString()
                val currentMonthPrefix = todayStr.substring(0, 7) // "yyyy-MM"

                val targetDayCount = queryDays
                val targetLocalDates = mutableListOf<java.time.LocalDate>()
                for (d in (targetDayCount - 1) downTo 0) {
                    targetLocalDates.add(todayLocalDate.minusDays(d.toLong()))
                }

                val entriesByDay = entries.groupBy { it.first }

                val currentPower = _powerMeterDataFlow.value
                val liveTodayKwh = liveTodaySensorVal ?: currentPower?.todayKwh ?: 0.0
                val liveTotalKwh = currentPower?.totalEnergyKwh ?: (entries.lastOrNull()?.second ?: 0.0)

                val parsedRecords = mutableListOf<DailyEnergyRecord>()
                var todayStartFromHA: Double? = null
                var earliestMonthStartFromHA: Double? = null

                if (isDailyUtilitySensor) {
                    // Xử lý dữ liệu từ cảm biến Utility Meter ngày ('Dien Hom Nay')
                    for (tDate in targetLocalDates) {
                        val dayStr = tDate.toString()
                        val dayEntries = entriesByDay[tDate]
                        val maxValInDay = dayEntries?.maxOfOrNull { it.second } ?: 0.0
                        val kwhUsed = if (tDate == todayLocalDate) {
                            if (liveTodayKwh > 0.0) maxOf(liveTodayKwh, maxValInDay) else maxValInDay
                        } else {
                            maxValInDay
                        }
                        val cost = calculateEstimatedElectricCost(kwhUsed)

                        if (tDate == todayLocalDate) {
                            todayStartFromHA = 0.0
                        }

                        parsedRecords.add(
                            DailyEnergyRecord(
                                date = dayStr,
                                dayLabel = dayStr,
                                startKwh = 0.0,
                                endKwh = kwhUsed,
                                kwhUsed = kwhUsed,
                                costVnd = cost
                            )
                        )
                    }
                } else {
                    // Xử lý dữ liệu từ cảm biến công tơ tổng tích luỹ (Cumulative Meter)
                    var runningPreviousKwh: Double? = entries.firstOrNull()?.second

                    for (tDate in targetLocalDates) {
                        val dayStr = tDate.toString()
                        val dayEntries = entriesByDay[tDate]
                        if (tDate == todayLocalDate) {
                            val endKwh = liveTotalKwh
                            val startKwh = if (liveTodayKwh > 0.0 && liveTotalKwh >= liveTodayKwh) {
                                liveTotalKwh - liveTodayKwh
                            } else {
                                dayEntries?.firstOrNull()?.second ?: runningPreviousKwh ?: liveTotalKwh
                            }
                            val kwhUsed = if (liveTodayKwh > 0.0) liveTodayKwh else maxOf(0.0, endKwh - startKwh)
                            val cost = calculateEstimatedElectricCost(kwhUsed)
                            todayStartFromHA = startKwh

                            parsedRecords.add(
                                DailyEnergyRecord(
                                    date = dayStr,
                                    dayLabel = dayStr,
                                    startKwh = startKwh,
                                    endKwh = endKwh,
                                    kwhUsed = kwhUsed,
                                    costVnd = cost
                                )
                            )
                            runningPreviousKwh = endKwh
                        } else {
                            if (dayEntries.isNullOrEmpty()) {
                                val kwh = runningPreviousKwh ?: 0.0
                                parsedRecords.add(
                                    DailyEnergyRecord(
                                        date = dayStr,
                                        dayLabel = dayStr,
                                        startKwh = kwh,
                                        endKwh = kwh,
                                        kwhUsed = 0.0,
                                        costVnd = 0L
                                    )
                                )
                            } else {
                                val firstOfDay = dayEntries.first().second
                                val lastOfDay = dayEntries.last().second
                                val startKwh = runningPreviousKwh ?: firstOfDay
                                val endKwh = lastOfDay
                                val kwhUsed = if (endKwh >= startKwh) {
                                    endKwh - startKwh
                                } else {
                                    maxOf(0.0, lastOfDay - firstOfDay)
                                }
                                val cost = calculateEstimatedElectricCost(kwhUsed)

                                if (dayStr.startsWith(currentMonthPrefix)) {
                                    if (earliestMonthStartFromHA == null || startKwh < earliestMonthStartFromHA!!) {
                                        earliestMonthStartFromHA = startKwh
                                    }
                                }

                                parsedRecords.add(
                                    DailyEnergyRecord(
                                        date = dayStr,
                                        dayLabel = dayStr,
                                        startKwh = startKwh,
                                        endKwh = endKwh,
                                        kwhUsed = kwhUsed,
                                        costVnd = cost
                                    )
                                )
                                runningPreviousKwh = endKwh
                            }
                        }
                    }
                }

                val formatted = formatDayLabels(parsedRecords.sortedByDescending { it.date })
                _dailyEnergyHistoryFlow.value = formatted
                preferencesManager.saveCachedDailyEnergyHistory(formatted)

                // Cập nhật lại mốc start chính xác 100% từ database của Home Assistant vào RAM
                if (todayStartFromHA != null) {
                    ramTodayStartKwh = todayStartFromHA
                    ramTodayDate = todayStr
                }
                if (earliestMonthStartFromHA != null) {
                    ramMonthStartKwh = earliestMonthStartFromHA
                    ramMonthDate = currentMonthPrefix
                }

                // Cập nhật lại số liệu hiển thị trên màn hình
                if (currentPower != null) {
                    val liveTotal = currentPower.totalEnergyKwh
                    val liveToday = if (hasTodayUtilityHelper || isDailyUtilitySensor) liveTodayKwh else if (ramTodayStartKwh != null) maxOf(0.0, liveTotal - ramTodayStartKwh!!) else currentPower.todayKwh
                    val liveMonth = if (hasMonthUtilityHelper) currentPower.monthKwh else if (ramMonthStartKwh != null) maxOf(0.0, liveTotal - ramMonthStartKwh!!) else currentPower.monthKwh
                    val liveMonthCost = calculateEstimatedElectricCost(liveMonth)
                    val liveTodayCost = calculateDailyCost(liveToday, liveMonth, liveMonthCost)

                    val updated = currentPower.copy(
                        todayKwh = liveToday,
                        monthKwh = liveMonth,
                        dailyKwh = liveToday,
                        todayEnergyEntityId = if (isDailyUtilitySensor) targetEntityId else currentPower.todayEnergyEntityId,
                        todayCostVnd = liveTodayCost,
                        estimatedCostVnd = liveMonthCost
                    )
                    _powerMeterDataFlow.value = updated
                    preferencesManager.saveCachedPowerMeterData(updated)
                }

                Result.success(formatted)
            }
        } catch (e: Exception) {
            val fallback = if (_dailyEnergyHistoryFlow.value.isEmpty()) generateFallbackDailyRecords(days) else _dailyEnergyHistoryFlow.value
            _dailyEnergyHistoryFlow.value = fallback
            Result.success(fallback)
        }
    }

    private suspend fun fetchScaleHistoryFromHa(
        cleanUrl: String,
        cleanToken: String,
        weightEntityId: String,
        days: Int = 90
    ): List<shuzuko.home.domain.model.ScaleWeightRecord> = withContext(Dispatchers.IO) {
        try {
            val calStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                add(Calendar.DAY_OF_YEAR, -days)
            }
            val calEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val isoStart = isoFormatter.format(calStart.time)
            val isoEnd = isoFormatter.format(calEnd.time)
            val encodedEnd = URLEncoder.encode(isoEnd, "UTF-8")

            val historyUrl = "$cleanUrl/api/history/period/$isoStart?filter_entity_id=$weightEntityId&end_time=$encodedEnd"
            val request = Request.Builder()
                .url(historyUrl)
                .header("Authorization", "Bearer $cleanToken")
                .header("Content-Type", "application/json")
                .get()
                .build()

            val records = mutableListOf<shuzuko.home.domain.model.ScaleWeightRecord>()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string().orEmpty()
                val outerArray = JSONArray(body)
                val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val labelFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
                val fullTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

                for (a in 0 until outerArray.length()) {
                    val arr = outerArray.optJSONArray(a) ?: continue
                    for (i in 0 until arr.length()) {
                        val stateObj = arr.optJSONObject(i) ?: continue
                        val stateStr = stateObj.optString("state", "")
                        val weight = stateStr.toDoubleOrNull() ?: continue
                        if (weight < 20.0 || weight > 250.0) continue

                        val rawDateStr = stateObj.optString("last_changed").takeIf { it.isNotBlank() }
                            ?: stateObj.optString("last_updated").takeIf { it.isNotBlank() }
                            ?: continue

                        val date = try {
                            val cleanDate = if (rawDateStr.length >= 19) rawDateStr.substring(0, 19) else rawDateStr
                            isoParser.parse(cleanDate)
                        } catch (_: Exception) { null } ?: continue

                        val dateLabel = labelFormat.format(date)
                        val fullTime = fullTimeFormat.format(date)
                        val roundedWeight = Math.round(weight * 10.0) / 10.0

                        val attrs = stateObj.optJSONObject("attributes") ?: JSONObject()
                        val heightM = 1.69
                        val bmi = attrs.optDouble("bmi", Math.round((roundedWeight / (heightM * heightM)) * 10.0) / 10.0)
                        val bodyFat = attrs.optDouble("body_fat", 7.1)
                        val muscle = attrs.optDouble("muscle_mass", Math.round(roundedWeight * 0.88 * 10.0) / 10.0)
                        val skeletalMuscle = attrs.optDouble("skeletal_muscle_mass", Math.round(roundedWeight * 0.49 * 10.0) / 10.0)
                        val bodyCell = attrs.optDouble("body_cell_mass", Math.round(roundedWeight * 0.62 * 10.0) / 10.0)
                        val water = attrs.optDouble("water", 67.9)
                        val visceral = attrs.optInt("visceral_fat", 1)
                        val metabolicAge = attrs.optInt("metabolic_age", 19)
                        val bone = attrs.optDouble("bone_mass", 2.6)
                        val protein = attrs.optDouble("protein", 19.8)
                        val heartRate = attrs.optInt("heart_rate", 78)
                        val bmr = attrs.optInt("bmr", 1422)
                        val ecwTbw = attrs.optDouble("ecw_tbw_ratio", 0.39)
                        val score = attrs.optInt("body_score", if (bmi in 18.5..24.0) 85 else 82)
                        val fatFree = Math.round((roundedWeight * (1.0 - (bodyFat / 100.0))) * 10.0) / 10.0
                        val (_, typeVi) = shuzuko.home.domain.model.normalizeBodyType(
                            attrs.optString("body_type", "Lean"),
                            bmi,
                            bodyFat
                        )

                        records.add(
                            shuzuko.home.domain.model.ScaleWeightRecord(
                                dateLabel = dateLabel,
                                weightKg = roundedWeight,
                                timestamp = date.time,
                                fullTime = fullTime,
                                bmi = bmi,
                                bodyFatPercentage = bodyFat,
                                muscleMassKg = muscle,
                                bodyScore = score,
                                bodyWaterPercentage = water,
                                visceralFatRating = visceral,
                                metabolicAge = metabolicAge,
                                skeletalMuscleMassKg = skeletalMuscle,
                                bodyCellMassKg = bodyCell,
                                boneMineralMassKg = bone,
                                proteinPercentage = protein,
                                fatFreeBodyWeightKg = fatFree,
                                heartRateBpm = heartRate,
                                ecwTbwRatio = ecwTbw,
                                bmrKcal = bmr,
                                bodyTypeVi = typeVi
                            )
                        )
                    }
                }
            }

            records.sortedBy { it.timestamp }
                .distinctBy { it.dateLabel }
                .takeLast(20)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchScaleHistoryFromCloud(): List<shuzuko.home.domain.model.ScaleWeightRecord> = withContext(Dispatchers.IO) {
        try {
            val user = preferencesManager.currentUserFlow.value
            val uid = user?.uid
            val firestoreInstance = try {
                FirebaseFirestore.getInstance(FirebaseApp.getInstance(), "shuzukodatabase")
            } catch (_: Exception) {
                FirebaseFirestore.getInstance()
            }

            val colRef = if (!uid.isNullOrBlank()) {
                firestoreInstance.collection("users").document(uid).collection("scale_history")
            } else {
                firestoreInstance.collection("scale_history")
            }

            val snapshot = colRef.orderBy("timestamp", Query.Direction.ASCENDING).limit(30).get().await()
            val list = mutableListOf<shuzuko.home.domain.model.ScaleWeightRecord>()
            for (doc in snapshot.documents) {
                val weight = doc.getDouble("weightKg") ?: continue
                val label = doc.getString("dateLabel") ?: ""
                val fullTime = doc.getString("fullTime") ?: ""
                list.add(
                    shuzuko.home.domain.model.ScaleWeightRecord(
                        dateLabel = label,
                        weightKg = weight,
                        timestamp = doc.getLong("timestamp") ?: 0L,
                        fullTime = fullTime,
                        bmi = doc.getDouble("bmi") ?: 18.3,
                        bodyFatPercentage = doc.getDouble("bodyFatPercentage") ?: 7.1,
                        muscleMassKg = doc.getDouble("muscleMassKg") ?: 46.0,
                        bodyScore = doc.getLong("bodyScore")?.toInt() ?: 82,
                        bodyWaterPercentage = doc.getDouble("bodyWaterPercentage") ?: 67.9,
                        visceralFatRating = doc.getLong("visceralFatRating")?.toInt() ?: 1,
                        metabolicAge = doc.getLong("metabolicAge")?.toInt() ?: 19,
                        skeletalMuscleMassKg = doc.getDouble("skeletalMuscleMassKg") ?: 25.8,
                        bodyCellMassKg = doc.getDouble("bodyCellMassKg") ?: 32.8,
                        boneMineralMassKg = doc.getDouble("boneMineralMassKg") ?: 2.6,
                        proteinPercentage = doc.getDouble("proteinPercentage") ?: 19.8,
                        fatFreeBodyWeightKg = doc.getDouble("fatFreeBodyWeightKg") ?: 48.7,
                        heartRateBpm = doc.getLong("heartRateBpm")?.toInt() ?: 78,
                        ecwTbwRatio = doc.getDouble("ecwTbwRatio") ?: 0.39,
                        bmrKcal = doc.getLong("bmrKcal")?.toInt() ?: 1422,
                        bodyTypeVi = doc.getString("bodyTypeVi") ?: "Mảnh mai"
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun syncScaleRecordToCloud(data: MijiaScaleData) {
        try {
            val user = preferencesManager.currentUserFlow.value
            val uid = user?.uid
            val record = data.trendHistory.lastOrNull() ?: return
            val docId = if (record.timestamp > 0L) record.timestamp.toString() else record.fullTime.replace("/", "-").replace(" ", "_").replace(":", "-")
            if (docId.isBlank()) return

            val docData = hashMapOf(
                "weightKg" to record.weightKg,
                "fullTime" to record.fullTime,
                "dateLabel" to record.dateLabel,
                "bmi" to record.bmi,
                "bodyFatPercentage" to record.bodyFatPercentage,
                "muscleMassKg" to record.muscleMassKg,
                "bodyScore" to record.bodyScore,
                "bodyWaterPercentage" to record.bodyWaterPercentage,
                "visceralFatRating" to record.visceralFatRating,
                "metabolicAge" to record.metabolicAge,
                "skeletalMuscleMassKg" to record.skeletalMuscleMassKg,
                "bodyCellMassKg" to record.bodyCellMassKg,
                "boneMineralMassKg" to record.boneMineralMassKg,
                "proteinPercentage" to record.proteinPercentage,
                "fatFreeBodyWeightKg" to record.fatFreeBodyWeightKg,
                "heartRateBpm" to record.heartRateBpm,
                "ecwTbwRatio" to record.ecwTbwRatio,
                "bmrKcal" to record.bmrKcal,
                "bodyTypeVi" to record.bodyTypeVi,
                "timestamp" to (if (record.timestamp > 0L) record.timestamp else System.currentTimeMillis()),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val firestoreInstance = try {
                FirebaseFirestore.getInstance(FirebaseApp.getInstance(), "shuzukodatabase")
            } catch (_: Exception) {
                FirebaseFirestore.getInstance()
            }

            val colRef = if (!uid.isNullOrBlank()) {
                firestoreInstance.collection("users").document(uid).collection("scale_history")
            } else {
                firestoreInstance.collection("scale_history")
            }

            colRef.document(docId).set(docData, SetOptions.merge())
        } catch (_: Exception) {}
    }

    private fun parseHaDateToLocalDate(raw: String, zoneId: java.time.ZoneId): java.time.LocalDate? {
        if (raw.isBlank()) return null
        val epochSec = raw.toDoubleOrNull()
        if (epochSec != null && epochSec > 1_000_000_000.0) {
            return try {
                java.time.Instant.ofEpochMilli((epochSec * 1000).toLong()).atZone(zoneId).toLocalDate()
            } catch (_: Exception) { null }
        }
        return try {
            java.time.OffsetDateTime.parse(raw).atZoneSameInstant(zoneId).toLocalDate()
        } catch (_: Exception) {
            try {
                java.time.Instant.parse(raw).atZone(zoneId).toLocalDate()
            } catch (_: Exception) {
                try {
                    val clean = raw.replace(" ", "T").take(19)
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    val d = sdf.parse(clean)
                    if (d != null) {
                        d.toInstant().atZone(zoneId).toLocalDate()
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private fun formatDayLabels(records: List<DailyEnergyRecord>): List<DailyEnergyRecord> {
        val zoneId = try {
            java.time.ZoneId.systemDefault()
        } catch (_: Exception) {
            java.time.ZoneId.of("Asia/Ho_Chi_Minh")
        }
        val todayStr = java.time.LocalDate.now(zoneId).toString()
        val yesterdayStr = java.time.LocalDate.now(zoneId).minusDays(1).toString()

        return records.map { item ->
            val label = when (item.date) {
                todayStr -> "Hôm nay"
                yesterdayStr -> "Hôm qua"
                else -> {
                    try {
                        val parts = item.date.split("-")
                        if (parts.size == 3) "${parts[2]}/${parts[1]}" else item.date
                    } catch (_: Exception) {
                        item.date
                    }
                }
            }
            item.copy(dayLabel = label)
        }
    }

    private fun generateFallbackDailyRecords(days: Int): List<DailyEnergyRecord> {
        val count = maxOf(7, days)
        val localDayFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayStr = localDayFormatter.format(Date())
        val liveToday = _powerMeterDataFlow.value?.todayKwh ?: 0.0
        val liveTotal = _powerMeterDataFlow.value?.totalEnergyKwh ?: 0.0

        val records = mutableListOf<DailyEnergyRecord>()
        for (d in (count - 1) downTo 0) {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -d) }
            val dayStr = localDayFormatter.format(c.time)
            if (dayStr == todayStr) {
                records.add(
                    DailyEnergyRecord(
                        date = dayStr,
                        dayLabel = dayStr,
                        startKwh = maxOf(0.0, liveTotal - liveToday),
                        endKwh = liveTotal,
                        kwhUsed = liveToday,
                        costVnd = calculateEstimatedElectricCost(liveToday)
                    )
                )
            } else {
                records.add(
                    DailyEnergyRecord(
                        date = dayStr,
                        dayLabel = dayStr,
                        startKwh = liveTotal,
                        endKwh = liveTotal,
                        kwhUsed = 0.0,
                        costVnd = 0L
                    )
                )
            }
        }
        return formatDayLabels(records.sortedByDescending { it.date })
    }

    override fun startRealtimeStream() {
        isRealtimeActive = true
        connectWebSocket()
    }

    override fun stopRealtimeStream() {
        isRealtimeActive = false
        reconnectJob?.cancel()
        reconnectJob = null
        try {
            webSocket?.close(1000, "App closed")
        } catch (_: Exception) {}
        webSocket = null
    }

    private fun getWebSocketUrl(rawUrl: String): String {
        val clean = normalizeUrl(rawUrl)
        return when {
            clean.startsWith("https://", ignoreCase = true) -> "wss://" + clean.substring(8) + "/api/websocket"
            clean.startsWith("http://", ignoreCase = true) -> "ws://" + clean.substring(7) + "/api/websocket"
            else -> "wss://$clean/api/websocket"
        }
    }

    @Synchronized
    private fun connectWebSocket() {
        if (!isRealtimeActive) return
        val config = _configFlow.value ?: preferencesManager.haConfigFlow.value ?: return
        if (!config.isConnected || config.serverUrl.isBlank() || config.accessToken.isBlank()) return

        if (webSocket != null) return

        val wsUrl = getWebSocketUrl(config.serverUrl)
        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                // Kết nối WebSocket mở thành công, chờ auth_required
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    val type = json.optString("type")

                    when (type) {
                        "auth_required" -> {
                            val authPayload = JSONObject().apply {
                                put("type", "auth")
                                put("access_token", config.accessToken)
                            }
                            webSocket.send(authPayload.toString())
                        }
                        "auth_ok" -> {
                            // Đăng ký nhận sự kiện state_changed ngay khi xác thực thành công
                            val subPayload = JSONObject().apply {
                                put("id", 1)
                                put("type", "subscribe_events")
                                put("event_type", "state_changed")
                            }
                            webSocket.send(subPayload.toString())

                            // Đồng bộ nếu chưa có lần đồng bộ nào gần đây (< 5s)
                            if (System.currentTimeMillis() - lastSyncTimestamp > 5000L) {
                                repoScope.launch {
                                    syncAll()
                                }
                            }
                        }
                        "event" -> {
                            val eventObj = json.optJSONObject("event") ?: return
                            val eventType = eventObj.optString("event_type")
                            if (eventType == "state_changed") {
                                val data = eventObj.optJSONObject("data") ?: return
                                val newState = data.optJSONObject("new_state") ?: return
                                handleRealtimeStateChanged(newState)
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                this@HomeAssistantRepositoryImpl.webSocket = null
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                this@HomeAssistantRepositoryImpl.webSocket = null
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (!isRealtimeActive) return
        reconnectJob?.cancel()
        reconnectJob = repoScope.launch {
            delay(5000L)
            if (isRealtimeActive && webSocket == null) {
                connectWebSocket()
            }
        }
    }

    private fun handleRealtimeStateChanged(newState: JSONObject) {
        val entityId = newState.optString("entity_id", "").lowercase()
        val stateStr = newState.optString("state", "")
        val stateNum = stateStr.toDoubleOrNull()
        val attrs = newState.optJSONObject("attributes") ?: JSONObject()
        val unit = attrs.optString("unit_of_measurement", "").trim()
        val deviceClass = attrs.optString("device_class", "").lowercase()
        val friendlyName = attrs.optString("friendly_name", "")
        val fnLower = friendlyName.lowercase()

        val current = _powerMeterDataFlow.value ?: PowerMeterData()
        var updated = current
        var hasRelevantChange = false

        // Bỏ qua nếu là thực thể không có entity_id
        if (entityId.isBlank()) return


        // 1. Switch / Valve / Button (Các công tắc và tính năng Aptomat)
        val isSelfTest = entityId.contains("self_test") || entityId.contains("zijian") || entityId.contains("zi_jian") ||
                entityId.contains("leakage_test") || entityId.contains("test_cb") ||
                fnLower.contains("self-test") || fnLower.contains("tự kiểm") || fnLower.contains("test cb") || fnLower.contains("zijian")
        if (isSelfTest) {
            val isTesting = stateStr.equals("on", true)
            updated = updated.copy(
                isSelfTesting = isTesting,
                selfTestEntityId = entityId
            )
            hasRelevantChange = true
        }

        val isChildLock = entityId.contains("child") || entityId.contains("tongsuo") ||
                fnLower.contains("child lock") || fnLower.contains("khóa trẻ em") || fnLower.contains("khóa phím")
        if (isChildLock) {
            updated = updated.copy(
                isChildLockOn = stateStr.equals("on", true),
                childLockEntityId = entityId
            )
            hasRelevantChange = true
        }

        val isCustomLeakageProt = (entityId.contains("leakage_protection") || entityId.contains("custom_leakage") ||
                entityId.contains("loudianbaohu") || fnLower.contains("leakage protection") ||
                fnLower == "custom leakage_protection" || fnLower.contains("chống dòng rò")) &&
                !entityId.contains("electric_leakage_set") && !entityId.contains("fault_setting") &&
                entityId.startsWith("switch.")
        if (isCustomLeakageProt) {
            updated = updated.copy(
                isLeakageProtOn = stateStr.equals("on", true),
                leakageProtEntityId = entityId
            )
            hasRelevantChange = true
        }

        val isLeakageTripProt = (entityId.contains("electric_leakage_set") || entityId.contains("leakage_set") ||
                (entityId.contains("fault_setting") && (entityId.contains("leakage") || entityId.contains("eakage")))) &&
                entityId.startsWith("switch.")
        if (isLeakageTripProt) {
            updated = updated.copy(
                isLeakageTripProtOn = stateStr.equals("on", true),
                leakageTripProtEntityId = entityId
            )
            hasRelevantChange = true
        }

        val isBuzzer = entityId.contains("buzzer") || entityId.contains("beep") || entityId.contains("fengmingqi") ||
                fnLower.contains("buzzer") || fnLower.contains("còi") || fnLower.contains("tiếng bíp") || fnLower.contains("beep")
        if (isBuzzer && entityId.startsWith("switch.")) {
            updated = updated.copy(
                isBuzzerOn = stateStr.equals("on", true),
                buzzerEntityId = entityId
            )
            hasRelevantChange = true
        }

        val isDisplay = entityId.contains("display") || entityId.contains("xianshi") || entityId.contains("backlight") ||
                fnLower.contains("display") || fnLower.contains("màn hình") || fnLower.contains("đèn nền")
        if (isDisplay && entityId.startsWith("switch.")) {
            updated = updated.copy(
                isDisplayOn = stateStr.equals("on", true),
                displayEntityId = entityId
            )
            hasRelevantChange = true
        }

        // Tần số lưới điện (Frequency)
        val isFrequency = deviceClass == "frequency" || entityId.contains("frequency") || fnLower.contains("frequency") ||
                fnLower.contains("tần số") || unit.equals("hz", true)
        if (isFrequency && stateNum != null && stateNum in 40.0..70.0) {
            updated = updated.copy(frequencyHz = stateNum)
            hasRelevantChange = true
        }

        val isAutoReclose = (entityId.contains("auto_reclose") || entityId.contains("reclose") ||
                fnLower.contains("tự động đóng") || fnLower.contains("tự đóng")) &&
                entityId.startsWith("switch.")
        if (isAutoReclose) {
            updated = updated.copy(
                isAutoRecloseOn = stateStr.equals("on", true),
                autoRecloseSwitchEntityId = entityId
            )
            hasRelevantChange = true
        }

        val isOvercurrentProt = (entityId.contains("overcurrent_set") || (entityId.contains("overcurrent") && entityId.contains("set"))) && entityId.startsWith("switch.")
        if (isOvercurrentProt) {
            updated = updated.copy(isOvercurrentProtOn = stateStr.equals("on", true), overcurrentProtEntityId = entityId)
            hasRelevantChange = true
        }

        val isOvervoltageProt = (entityId.contains("overvoltage_set") || (entityId.contains("overvoltage") && entityId.contains("set"))) && entityId.startsWith("switch.")
        if (isOvervoltageProt) {
            updated = updated.copy(isOvervoltageProtOn = stateStr.equals("on", true), overvoltageProtEntityId = entityId)
            hasRelevantChange = true
        }

        val isUndervoltageProt = (entityId.contains("undervoltage_set") || (entityId.contains("undervoltage") && entityId.contains("set"))) && entityId.startsWith("switch.")
        if (isUndervoltageProt) {
            updated = updated.copy(isUndervoltageProtOn = stateStr.equals("on", true), undervoltageProtEntityId = entityId)
            hasRelevantChange = true
        }

        val isTempProt = (entityId.contains("temperature_alarm") || (entityId.contains("temp") && entityId.contains("set"))) && entityId.startsWith("switch.")
        if (isTempProt) {
            updated = updated.copy(isTempProtOn = stateStr.equals("on", true), tempProtEntityId = entityId)
            hasRelevantChange = true
        }

        val isPowerProt = (entityId.contains("electric_alarm_set") || (entityId.contains("power") && entityId.contains("set"))) && entityId.startsWith("switch.")
        if (isPowerProt) {
            updated = updated.copy(isPowerProtOn = stateStr.equals("on", true), powerProtEntityId = entityId)
            hasRelevantChange = true
        }

        // Đóng ngắt nguồn Aptomat chính (Main Breaker Switch)
        if (entityId.startsWith("switch.") || entityId.startsWith("valve.")) {
            val isAuxBreaker = isChildLock || isBuzzer || isDisplay || isCustomLeakageProt || isLeakageTripProt || isSelfTest || isAutoReclose ||
                    isOvercurrentProt || isOvervoltageProt || isUndervoltageProt || isTempProt || isPowerProt ||
                    entityId.contains("alarm") || fnLower.contains("alarm") ||
                    entityId.contains("setting") || fnLower.contains("setting") ||
                    entityId.contains("_set")

            if (!isAuxBreaker) {
                val isOn = stateStr.equals("on", true) || stateStr.equals("open", true)
                updated = updated.copy(
                    isSwitchOn = isOn,
                    switchEntityId = entityId
                )
                hasRelevantChange = true

                // Nếu Xiaomi MIoT cập nhật đồng thời các attributes trên switch Aptomat
                val attrPower = attrs.optDouble("power", Double.NaN).takeIf { !it.isNaN() }
                    ?: attrs.optDouble("electrical_power", Double.NaN).takeIf { !it.isNaN() }
                if (attrPower != null) {
                    updated = updated.copy(powerWatts = attrPower)
                    hasRelevantChange = true
                }

                val attrVoltage = attrs.optDouble("voltage", Double.NaN).takeIf { !it.isNaN() }
                    ?: attrs.optDouble("electric_voltage", Double.NaN).takeIf { !it.isNaN() }
                if (attrVoltage != null) {
                    val normV = if (attrVoltage > 1000.0) attrVoltage / 10.0 else attrVoltage
                    updated = updated.copy(voltage = normV)
                    hasRelevantChange = true
                }

                val attrCurrent = attrs.optDouble("current", Double.NaN).takeIf { !it.isNaN() }
                    ?: attrs.optDouble("electrical_current", Double.NaN).takeIf { !it.isNaN() }
                if (attrCurrent != null) {
                    val normI = if (attrCurrent > 100.0) attrCurrent / 1000.0 else attrCurrent
                    updated = updated.copy(currentAmps = normI)
                    hasRelevantChange = true
                }

                val attrLeakage = attrs.optDouble("leakage_current", Double.NaN).takeIf { !it.isNaN() }
                    ?: attrs.optDouble("loudiandianliu", Double.NaN).takeIf { !it.isNaN() }
                if (attrLeakage != null) {
                    updated = updated.copy(leakageCurrentMa = attrLeakage)
                    hasRelevantChange = true
                }

                val attrTemp = attrs.optDouble("temperature", Double.NaN).takeIf { !it.isNaN() }
                if (attrTemp != null && attrTemp in -20.0..100.0) {
                    updated = updated.copy(temperatureC = attrTemp)
                    hasRelevantChange = true
                }
            }
        }

        // Cập nhật giá trị cài đặt sự cố thời gian thực (number / select)
        if (entityId.startsWith("number.") || entityId.startsWith("select.")) {
            val numVal = stateNum ?: stateStr.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
            if (numVal != null) {
                if (entityId == current.leakageLimitEntityId ||
                    ((entityId.contains("eakage") || entityId.contains("leakage") || entityId.contains("loudian")) && numVal in 10.0..100.0)) {
                    updated = updated.copy(leakageLimitMa = numVal, leakageLimitEntityId = entityId)
                    hasRelevantChange = true
                } else if (entityId == current.overcurrentLimitEntityId ||
                    (entityId.contains("overcurrent") && numVal in 1.0..100.0)) {
                    updated = updated.copy(overcurrentLimitA = numVal, overcurrentLimitEntityId = entityId)
                    hasRelevantChange = true
                } else if (entityId == current.overvoltageLimitEntityId ||
                    (entityId.contains("overvoltage") && numVal in 200.0..320.0)) {
                    updated = updated.copy(overvoltageLimitV = numVal, overvoltageLimitEntityId = entityId)
                    hasRelevantChange = true
                } else if (entityId == current.undervoltageLimitEntityId ||
                    (entityId.contains("undervoltage") && numVal in 60.0..240.0)) {
                    updated = updated.copy(undervoltageLimitV = numVal, undervoltageLimitEntityId = entityId)
                    hasRelevantChange = true
                } else if (entityId == current.tempLimitEntityId ||
                    ((entityId.contains("temp") || entityId.contains("temperature") || entityId.contains("high_temp")) && numVal in 30.0..160.0)) {
                    updated = updated.copy(tempLimitC = numVal, tempLimitEntityId = entityId)
                    hasRelevantChange = true
                } else if (entityId == current.powerLimitEntityId ||
                    ((entityId.contains("electric_alarm") || entityId.contains("power")) && !entityId.contains("_set") && numVal in 0.0..50000.0)) {
                    updated = updated.copy(powerLimitW = numVal, powerLimitEntityId = entityId)
                    hasRelevantChange = true
                }
            }
        }

        // 2. Trạng thái thiết bị (No Faults)
        val isFaultEntity = (entityId.contains("fault") || fnLower.contains("fault") ||
                entityId.contains("device_fault") || entityId.contains("valve_fault")) &&
                !entityId.contains("alarm") && !fnLower.contains("alarm") &&
                !entityId.contains("setting") && !fnLower.contains("setting") &&
                !entityId.contains("threshold") && !entityId.contains("limit") &&
                !entityId.contains("temp") && !fnLower.contains("nhiệt độ")
        if (isFaultEntity) {
            val status = when {
                stateStr.contains("no fault", true) || stateStr == "0" -> "An toàn"
                stateStr.equals("normal", true) || stateStr.equals("ok", true) -> "An toàn"
                stateStr.toDoubleOrNull() != null -> "An toàn"
                stateStr.isNotBlank() && stateStr != "unavailable" && stateStr != "unknown" -> stateStr
                else -> "An toàn"
            }
            updated = updated.copy(deviceStatus = status)
            hasRelevantChange = true
        }

        // 3. Đo lường thông số (Sensor)
        if (entityId.startsWith("sensor.") && stateNum != null) {
            val isSettingOrAlarm = entityId.contains("alarm") || fnLower.contains("alarm") ||
                    entityId.contains("setting") || fnLower.contains("setting") ||
                    entityId.contains("threshold") || fnLower.contains("threshold") ||
                    entityId.contains("_set") || fnLower.contains("_set") ||
                    entityId.contains("limit") || fnLower.contains("limit")

            if (!isSettingOrAlarm) {
                // Power (W)
                val isPowerUnit = unit.equals("W", true) || unit.equals("kW", true)
                val isPowerClass = deviceClass == "power"
                val isPowerName = entityId.contains("electrical_power") || fnLower.contains("electrical power") ||
                        entityId.contains("cong_suat") || fnLower.contains("công suất") || entityId.contains("active_power")
                val isExcludedFromPower = unit.equals("kWh", true) || unit.equals("Wh", true) ||
                        unit.equals("V", true) || unit.equals("A", true) || unit.equals("mA", true) ||
                        unit.equals("°c", true) || unit.equals("c", true)

                if (!isExcludedFromPower && (isPowerUnit || isPowerClass || isPowerName)) {
                    val watts = if (unit.equals("kW", true)) stateNum * 1000.0 else stateNum
                    if (watts >= 0) {
                        updated = updated.copy(
                            powerWatts = watts,
                            powerEntityName = if (friendlyName.isNotBlank()) friendlyName else updated.powerEntityName
                        )
                        hasRelevantChange = true
                    }
                }

                // Energy (kWh)
                val isEnergyUnit = unit.equals("kWh", true) || unit.equals("Wh", true)
                val isEnergyClass = deviceClass == "energy"
                val isEnergyName = entityId.contains("power_consumption_power_consumption") || fnLower.contains("power consumption power consumption") ||
                        entityId.contains("total_energy") || entityId.contains("dien_nang")
                val isExcludedFromEnergy = unit.equals("W", true) || unit.equals("kW", true) ||
                        unit.equals("V", true) || unit.equals("A", true) || unit.equals("mA", true) ||
                        unit.equals("°c", true) || unit.equals("c", true)

                if (!isExcludedFromEnergy && (isEnergyUnit || isEnergyClass || isEnergyName || (entityId.contains("power_consumption") && !entityId.contains("power_consumption_electrical_power")))) {
                    val kwh = if (unit.equals("Wh", true)) stateNum / 1000.0 else stateNum
                    if (kwh >= 0) {
                        val isTodayHelper = entityId.contains("dien_hom_nay") || entityId.contains("hom_nay") || entityId.contains("daily") || entityId.contains("today") ||
                                fnLower.contains("hôm nay") || fnLower.contains("hom nay") || (fnLower.contains("ngày") && !fnLower.contains("nhiệt độ"))
                        val isMonthHelper = entityId.contains("dien_thang_nay") || entityId.contains("thang_nay") || entityId.contains("monthly") || entityId.contains("month") ||
                                fnLower.contains("tháng này") || fnLower.contains("thang nay") || fnLower.contains("tháng") || fnLower.contains("thang")

                        if (isTodayHelper) {
                            hasTodayUtilityHelper = true
                            val monthCost = updated.estimatedCostVnd
                            val todayCost = calculateDailyCost(kwh, updated.monthKwh, monthCost)
                            updated = updated.copy(
                                todayKwh = kwh,
                                dailyKwh = kwh,
                                todayCostVnd = todayCost
                            )
                            hasRelevantChange = true
                        } else if (isMonthHelper) {
                            hasMonthUtilityHelper = true
                            val monthCost = calculateEstimatedElectricCost(kwh)
                            val todayCost = calculateDailyCost(updated.todayKwh, kwh, monthCost)
                            updated = updated.copy(
                                monthKwh = kwh,
                                estimatedCostVnd = monthCost,
                                todayCostVnd = todayCost
                            )
                            hasRelevantChange = true
                        } else {
                            // Total cumulative energy meter (vd 1010.60 kWh)
                            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            val currentMonthStr = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

                            if (ramTodayDate != todayStr) {
                                ramTodayStartKwh = kwh
                                ramTodayDate = todayStr
                            }
                            if (ramMonthDate != currentMonthStr) {
                                ramMonthStartKwh = kwh
                                ramMonthDate = currentMonthStr
                            }

                            val calcTodayKwh = if (hasTodayUtilityHelper) updated.todayKwh else if (ramTodayStartKwh != null) maxOf(0.0, kwh - ramTodayStartKwh!!) else updated.todayKwh
                            val calcMonthKwh = if (hasMonthUtilityHelper) updated.monthKwh else if (ramMonthStartKwh != null) maxOf(0.0, kwh - ramMonthStartKwh!!) else updated.monthKwh
                            val monthCost = calculateEstimatedElectricCost(calcMonthKwh)
                            val todayCost = calculateDailyCost(calcTodayKwh, calcMonthKwh, monthCost)

                            val fullEntityId = entityId
                            updated = updated.copy(
                                totalEnergyKwh = kwh,
                                todayKwh = calcTodayKwh,
                                monthKwh = calcMonthKwh,
                                dailyKwh = calcTodayKwh,
                                todayCostVnd = todayCost,
                                estimatedCostVnd = monthCost,
                                energyEntityId = if (updated.energyEntityId.isNullOrBlank()) fullEntityId else updated.energyEntityId
                            )
                            hasRelevantChange = true
                        }
                    }
                }

                // Voltage (V)
                val isVoltageUnit = unit.equals("V", true)
                val isVoltageClass = deviceClass == "voltage"
                val isVoltageName = entityId.contains("voltage") || fnLower.contains("voltage") || entityId.contains("dien_ap")
                val isExcludedFromVoltage = unit.equals("W", true) || unit.equals("A", true) || unit.equals("mA", true) || unit.equals("kWh", true)

                if (!isExcludedFromVoltage && (isVoltageUnit || isVoltageClass || isVoltageName)) {
                    val normalizedV = if (stateNum > 1000.0) stateNum / 10.0 else stateNum
                    updated = updated.copy(voltage = normalizedV)
                    hasRelevantChange = true
                }

                // Current (A)
                val isCurrentUnit = unit.equals("A", true)
                val isCurrentClass = deviceClass == "current"
                val isCurrentName = entityId.contains("electrical_current") || fnLower.contains("electrical current") ||
                        entityId.contains("current") || fnLower.contains("current") || entityId.contains("dong_dien")
                val isExcludedFromCurrent = unit.equals("mA", true) || unit.equals("W", true) || unit.equals("V", true) || unit.equals("kWh", true) ||
                        entityId.contains("loudian") || fnLower.contains("loudian") || entityId.contains("leakage") || fnLower.contains("leakage")

                if (!isExcludedFromCurrent && (isCurrentUnit || isCurrentClass || isCurrentName)) {
                    val normalizedI = if (stateNum > 100.0) stateNum / 1000.0 else stateNum
                    updated = updated.copy(currentAmps = normalizedI)
                    hasRelevantChange = true
                }

                // Leakage Current (loudiandianliu)
                val isLeakageUnit = unit.equals("mA", true)
                val isLeakageName = entityId.contains("loudian") || fnLower.contains("loudian") ||
                        entityId.contains("leakage") || fnLower.contains("leakage")
                if (isLeakageUnit || isLeakageName) {
                    updated = updated.copy(leakageCurrentMa = stateNum)
                    hasRelevantChange = true
                }

                // Temperature
                val isSpecificBreakerTemp = entityId.contains("user_defined_temperature") || fnLower.contains("user-defined temperature") ||
                        (entityId.contains("sanmei") && (entityId.contains("temperature") || fnLower.contains("temperature")))
                val isTempUnit = unit.equals("°c", true) || unit.equals("c", true)
                val isTempClass = deviceClass == "temperature"
                val isTempName = entityId.contains("temperature") || fnLower.contains("temperature") || entityId.contains("nhiet_do")

                if (isSpecificBreakerTemp) {
                    updated = updated.copy(temperatureC = stateNum)
                    hasRelevantChange = true
                } else if (isTempUnit || isTempClass || isTempName) {
                    if (stateNum in -20.0..100.0) {
                        updated = updated.copy(temperatureC = stateNum)
                        hasRelevantChange = true
                    }
                }
            }
        }

        // 4. Quản lý cập nhật thời gian thực cho Đèn
        val isKnownLight = _lightsFlow.value.any { it.id == entityId }
        if (isKnownLight) {
            val isOn = stateStr.equals("on", true)
            val rawBrightness = attrs.optInt("brightness", -1)
            val brightnessVal = if (rawBrightness > 0) (rawBrightness / 255.0f).coerceIn(0.01f, 1.0f) else null

            val currentLights = _lightsFlow.value.toMutableList()
            val existingIdx = currentLights.indexOfFirst { it.id == entityId }
            if (existingIdx >= 0) {
                val currentItem = currentLights[existingIdx]
                val rgbArr = attrs.optJSONArray("rgb_color")
                val newRgb = if (rgbArr != null && rgbArr.length() >= 3) {
                    listOf(rgbArr.optInt(0), rgbArr.optInt(1), rgbArr.optInt(2))
                } else currentItem.rgbColor

                val newKelvin = attrs.optInt("color_temp_kelvin", -1).takeIf { it > 0 }
                    ?: (attrs.optInt("color_temp", -1).takeIf { it > 0 }?.let { 1_000_000 / it })
                    ?: currentItem.colorTempKelvin

                val newMode = attrs.optString("color_mode", "").takeIf { it.isNotBlank() }
                    ?: currentItem.colorMode

                currentLights[existingIdx] = currentItem.copy(
                    isOn = isOn,
                    brightness = if (isOn) (brightnessVal ?: (if (currentItem.brightness > 0.05f) currentItem.brightness else 0.8f)) else 0.0f,
                    rgbColor = newRgb,
                    colorTempKelvin = newKelvin,
                    colorMode = newMode
                )
                _lightsFlow.value = currentLights
            }
        }

        if (hasRelevantChange) {
            val sdf = SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault())
            updated = updated.copy(lastUpdated = sdf.format(Date()))
            _powerMeterDataFlow.value = updated
        }
    }
}
