package shuzuko.home.domain.model

data class PowerMeterData(
    val powerWatts: Double = 0.0,
    val dailyKwh: Double = 0.0,
    val voltage: Double? = null,
    val currentAmps: Double? = null,
    val powerFactor: Double? = null,
    val leakageCurrentMa: Double? = null,     // Dòng rò chống giật (mA) từ Xiaomi Home (loudiandianliu)
    val temperatureC: Double? = null,          // Nhiệt độ công tơ / aptomat (°C)
    val deviceStatus: String = "An toàn",     // Trạng thái (No Faults / Bình thường)
    val isSwitchOn: Boolean = true,            // Trạng thái cấp điện của aptomat/van điện
    val switchEntityId: String? = null,        // Entity ID điều khiển đóng ngắt nguồn điện
    val estimatedCostVnd: Long = 0L,
    val powerEntityName: String = "Công tơ điện",
    val lastUpdated: String = ""
)
