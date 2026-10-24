package shuzuko.home.domain.model

data class PowerMeterData(
    val powerWatts: Double = 0.0,
    val totalEnergyKwh: Double = 0.0,          // Chỉ số công tơ tổng tích lũy (ví dụ 1010.60 kWh)
    val todayKwh: Double = 0.0,                // Điện năng tiêu thụ hôm nay tính tới thời điểm hiện tại (kWh)
    val monthKwh: Double = 0.0,                // Điện năng tiêu thụ trong tháng này (kWh)
    val dailyKwh: Double = 0.0,                // Tương thích ngược: hiển thị số kWh hôm nay
    val voltage: Double? = null,
    val currentAmps: Double? = null,
    val powerFactor: Double? = null,
    val leakageCurrentMa: Double? = null,     // Dòng rò chống giật (mA) từ Xiaomi MIoT (loudiandianliu)
    val temperatureC: Double? = null,          // Nhiệt độ công tơ / aptomat (°C)
    val deviceStatus: String = "An toàn",     // Trạng thái (No Faults / Bình thường)
    val isSwitchOn: Boolean = true,            // Trạng thái cấp điện của aptomat/van điện
    val switchEntityId: String? = null,        // Entity ID điều khiển đóng ngắt nguồn điện
    val energyEntityId: String? = null,        // Entity ID của cảm biến điện năng tổng (để gọi History API)
    val todayEnergyEntityId: String? = null,   // Entity ID của cảm biến điện năng hôm nay (Utility Meter 'dien_hom_nay')
    val todayCostVnd: Long = 0L,               // Tiền điện ước tính hôm nay
    val estimatedCostVnd: Long = 0L,           // Tiền điện ước tính tháng này theo bậc thang EVN
    val powerEntityName: String = "Công tơ điện",
    val lastUpdated: String = ""
)
