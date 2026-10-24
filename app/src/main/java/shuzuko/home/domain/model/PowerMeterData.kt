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
    val frequencyHz: Double? = null,           // Tần số lưới điện (Hz)
    val deviceStatus: String = "An toàn",     // Trạng thái (No Faults / Bình thường)
    val isSwitchOn: Boolean = true,            // Trạng thái cấp điện của aptomat/van điện
    val switchEntityId: String? = null,        // Entity ID điều khiển đóng ngắt nguồn điện
    val energyEntityId: String? = null,        // Entity ID của cảm biến điện năng tổng (để gọi History API)
    val todayEnergyEntityId: String? = null,   // Entity ID của cảm biến điện năng hôm nay (Utility Meter 'dien_hom_nay')
    val todayCostVnd: Long = 0L,               // Tiền điện ước tính hôm nay
    val estimatedCostVnd: Long = 0L,           // Tiền điện ước tính tháng này theo bậc thang EVN
    val powerEntityName: String = "Công tơ điện",
    val lastUpdated: String = "",

    // --- Điều khiển & Chức năng Aptomat thông minh (Sanmei S1 / Xiaomi MIoT) ---
    val selfTestEntityId: String? = null,      // Entity Test CB tự kiểm tra dòng rò (Zijian - 自检: button/switch)
    val isSelfTesting: Boolean = false,
    val lastSelfTestTime: String? = null,

    val childLockEntityId: String? = null,     // Khóa an toàn trẻ em (switch)
    val isChildLockOn: Boolean = false,

    val leakageProtEntityId: String? = null,   // Bảo vệ dòng rò chống giật (switch)
    val isLeakageProtOn: Boolean = true,

    val buzzerEntityId: String? = null,        // Còi cảnh báo sự cố (switch)
    val isBuzzerOn: Boolean = true,

    val displayEntityId: String? = null,       // Màn hình hiển thị LCD trên thân CB (switch)
    val isDisplayOn: Boolean = true,

    val indicatorLedEntityId: String? = null,  // Đèn LED chỉ thị trạng thái (switch/light)
    val isIndicatorLedOn: Boolean = true,

    // --- Ngưỡng bảo vệ an toàn & Cài đặt thiết bị ---
    val leakageLimitMa: Double? = null,        // Ngưỡng dòng rò (mA) - Mặc định 30mA
    val overcurrentLimitA: Double? = null,     // Ngưỡng quá dòng (A) - Mặc định 63A
    val overvoltageLimitV: Double? = null,     // Ngưỡng quá áp (V) - Mặc định 275V
    val undervoltageLimitV: Double? = null,    // Ngưỡng thấp áp (V) - Mặc định 165V
    val tempLimitC: Double? = null,            // Ngưỡng nhiệt độ cảnh báo (°C) - Mặc định 70°C
    val powerLimitW: Double? = null            // Ngưỡng công suất tối đa (W)
)
