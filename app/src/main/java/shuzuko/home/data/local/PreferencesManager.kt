package shuzuko.home.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.User
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("shuzuko_home_prefs", Context.MODE_PRIVATE)

    private val _currentUserFlow = MutableStateFlow(loadUser())
    val currentUserFlow: StateFlow<User?> = _currentUserFlow.asStateFlow()

    private val _haConfigFlow = MutableStateFlow(loadHaConfig())
    val haConfigFlow: StateFlow<HomeAssistantConfig?> = _haConfigFlow.asStateFlow()

    private val _themeModeFlow = MutableStateFlow(loadThemeMode())
    val themeModeFlow: StateFlow<AppThemeMode> = _themeModeFlow.asStateFlow()

    private val _dailyEnergyFlow = MutableStateFlow(loadDailySnapshots())
    val dailyEnergyFlow: StateFlow<List<DailyEnergyRecord>> = _dailyEnergyFlow.asStateFlow()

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

    // ----------------------------------------------------
    // Quản lý lưu trữ số điện theo ngày & chu kỳ tháng
    // ----------------------------------------------------

    fun loadDailySnapshots(): List<DailyEnergyRecord> {
        val jsonStr = prefs.getString(KEY_DAILY_ENERGY_SNAPSHOTS, null) ?: return emptyList()
        val result = mutableListOf<DailyEnergyRecord>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val date = obj.optString("date", "")
                if (date.isBlank()) continue
                result.add(
                    DailyEnergyRecord(
                        date = date,
                        dayLabel = obj.optString("dayLabel", date),
                        startKwh = obj.optDouble("startKwh", 0.0),
                        endKwh = obj.optDouble("endKwh", 0.0),
                        kwhUsed = obj.optDouble("kwhUsed", 0.0),
                        costVnd = obj.optLong("costVnd", 0L)
                    )
                )
            }
        } catch (_: Exception) {}
        return formatDayLabels(result.sortedByDescending { it.date })
    }

    fun saveDailySnapshots(records: List<DailyEnergyRecord>) {
        val jsonArray = JSONArray()
        records.take(60).forEach { item ->
            val obj = JSONObject().apply {
                put("date", item.date)
                put("dayLabel", item.dayLabel)
                put("startKwh", item.startKwh)
                put("endKwh", item.endKwh)
                put("kwhUsed", item.kwhUsed)
                put("costVnd", item.costVnd)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_DAILY_ENERGY_SNAPSHOTS, jsonArray.toString()).apply()
        _dailyEnergyFlow.value = records
    }

    /**
     * Ghi nhận và tính toán số điện hôm nay và tháng này dựa trên chỉ số công tơ tổng hiện tại (totalKwh).
     * Trả về Triple(todayKwh, monthKwh, formattedDailyRecords)
     */
    fun recordEnergyReading(totalKwh: Double): Triple<Double, Double, List<DailyEnergyRecord>> {
        if (totalKwh <= 0.0) {
            return Triple(0.0, 0.0, _dailyEnergyFlow.value)
        }

        val todaySdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val monthSdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val now = Date()
        val todayStr = todaySdf.format(now)
        val currentMonthStr = monthSdf.format(now)

        // 1. Quản lý mốc đầu tháng (ngày 1 đầu chu kỳ)
        val savedMonth = prefs.getString(KEY_MONTH_START_DATE, "") ?: ""
        var savedMonthStartKwh = prefs.getFloat(KEY_MONTH_START_KWH, -1f).toDouble()

        if (savedMonth != currentMonthStr || savedMonthStartKwh <= 0.0) {
            // Chu kỳ tháng mới hoặc lần đầu khởi tạo
            savedMonthStartKwh = totalKwh
            prefs.edit().apply {
                putString(KEY_MONTH_START_DATE, currentMonthStr)
                putFloat(KEY_MONTH_START_KWH, totalKwh.toFloat())
                apply()
            }
        }
        val monthKwh = maxOf(0.0, totalKwh - savedMonthStartKwh)

        // 2. Quản lý snapshot các ngày
        val currentList = loadDailySnapshots().toMutableList()
        val todayIndex = currentList.indexOfFirst { it.date == todayStr }
        val lastSavedTotal = prefs.getFloat(KEY_LAST_TOTAL_KWH, -1f).toDouble()

        val todayStartKwh: Double
        val todayRecord: DailyEnergyRecord

        if (todayIndex >= 0) {
            val existing = currentList[todayIndex]
            todayStartKwh = existing.startKwh
            val used = maxOf(0.0, totalKwh - todayStartKwh)
            todayRecord = existing.copy(
                endKwh = totalKwh,
                kwhUsed = used
            )
            currentList[todayIndex] = todayRecord
        } else {
            // Mở app ở một ngày mới:
            // Chỉ số bắt đầu hôm nay là chỉ số kết thúc của ngày hôm trước (hoặc lần chốt gần nhất)
            todayStartKwh = when {
                currentList.isNotEmpty() -> currentList.first().endKwh
                lastSavedTotal > 0.0 -> lastSavedTotal
                else -> totalKwh
            }
            val used = maxOf(0.0, totalKwh - todayStartKwh)
            todayRecord = DailyEnergyRecord(
                date = todayStr,
                dayLabel = "Hôm nay",
                startKwh = todayStartKwh,
                endKwh = totalKwh,
                kwhUsed = used
            )
            currentList.add(0, todayRecord)
        }

        prefs.edit().putFloat(KEY_LAST_TOTAL_KWH, totalKwh.toFloat()).apply()

        val formattedList = formatDayLabels(currentList.sortedByDescending { it.date }.take(60))
        saveDailySnapshots(formattedList)

        return Triple(todayRecord.kwhUsed, monthKwh, formattedList)
    }

    /**
     * Hợp nhất dữ liệu lịch sử từ Home Assistant History API với dữ liệu cục bộ.
     */
    fun mergeHistoricalRecords(haHistoryList: List<DailyEnergyRecord>): List<DailyEnergyRecord> {
        if (haHistoryList.isEmpty()) return _dailyEnergyFlow.value

        val localMap = loadDailySnapshots().associateBy { it.date }.toMutableMap()
        haHistoryList.forEach { haItem ->
            val existing = localMap[haItem.date]
            if (existing == null) {
                localMap[haItem.date] = haItem
            } else {
                // Giữ lại mốc start chính xác nhất từ HA và mốc end mới nhất
                val bestStart = if (haItem.startKwh > 0.0) haItem.startKwh else existing.startKwh
                val bestEnd = maxOf(existing.endKwh, haItem.endKwh)
                val bestUsed = if (haItem.kwhUsed > 0.0 && existing.kwhUsed == 0.0) haItem.kwhUsed else maxOf(0.0, bestEnd - bestStart)
                localMap[haItem.date] = existing.copy(
                    startKwh = bestStart,
                    endKwh = bestEnd,
                    kwhUsed = bestUsed
                )
            }
        }

        val merged = formatDayLabels(localMap.values.sortedByDescending { it.date }.take(60))
        saveDailySnapshots(merged)
        return merged
    }

    private fun formatDayLabels(records: List<DailyEnergyRecord>): List<DailyEnergyRecord> {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        val displaySdf = SimpleDateFormat("dd/MM", Locale.getDefault())
        val parseSdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        return records.map { item ->
            val label = when (item.date) {
                todayStr -> "Hôm nay"
                yesterdayStr -> "Hôm qua"
                else -> {
                    try {
                        val d = parseSdf.parse(item.date)
                        if (d != null) displaySdf.format(d) else item.date
                    } catch (_: Exception) {
                        item.date
                    }
                }
            }
            item.copy(dayLabel = label)
        }
    }

    companion object {
        private const val KEY_UID = "user_uid"
        private const val KEY_PHONE = "user_phone"
        private const val KEY_NAME = "user_name"
        private const val KEY_HA_URL = "ha_server_url"
        private const val KEY_HA_TOKEN = "ha_access_token"
        private const val KEY_HA_VERSION = "ha_server_version"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_DAILY_ENERGY_SNAPSHOTS = "daily_energy_snapshots"
        private const val KEY_MONTH_START_DATE = "month_start_date"
        private const val KEY_MONTH_START_KWH = "month_start_kwh"
        private const val KEY_LAST_TOTAL_KWH = "last_total_kwh"
    }
}
