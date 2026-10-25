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

    val leakageProtEntityId: String? = null,       // Chống dòng rò phần cứng RCBO (switch.custom_leakage_protection)
    val isLeakageProtOn: Boolean = true,

    val leakageTripProtEntityId: String? = null,   // Tự ngắt sự cố dòng rò (switch.fault_setting_electric_leakage_set)
    val isLeakageTripProtOn: Boolean = true,

    val buzzerEntityId: String? = null,            // Còi cảnh báo sự cố (switch)
    val isBuzzerOn: Boolean = true,

    val displayEntityId: String? = null,           // Màn hình hiển thị LCD trên thân CB (switch)
    val isDisplayOn: Boolean = true,

    val indicatorLedEntityId: String? = null,      // Đèn LED chỉ thị (không khả dụng trên thiết bị)
    val isIndicatorLedOn: Boolean = false,

    // Các công tắc bật/tắt từng chế độ bảo vệ sự cố (fault-setting *_set)
    val overcurrentProtEntityId: String? = null,
    val isOvercurrentProtOn: Boolean = true,
    val overvoltageProtEntityId: String? = null,
    val isOvervoltageProtOn: Boolean = true,
    val undervoltageProtEntityId: String? = null,
    val isUndervoltageProtOn: Boolean = true,
    val tempProtEntityId: String? = null,
    val isTempProtOn: Boolean = true,
    val powerProtEntityId: String? = null,
    val isPowerProtOn: Boolean = true,

    // --- Ngưỡng bảo vệ an toàn & Cài đặt sự cố (Fault Settings) ---
    val leakageLimitMa: Double? = null,        // Ngưỡng dòng rò (mA) - Mặc định 30mA
    val leakageLimitEntityId: String? = null,
    val overcurrentLimitA: Double? = null,     // Ngưỡng quá dòng (A) - Mặc định 63A
    val overcurrentLimitEntityId: String? = null,
    val overvoltageLimitV: Double? = null,     // Ngưỡng quá áp (V) - Mặc định 275V
    val overvoltageLimitEntityId: String? = null,
    val undervoltageLimitV: Double? = null,    // Ngưỡng thấp áp (V) - Mặc định 165V
    val undervoltageLimitEntityId: String? = null,
    val tempLimitC: Double? = null,            // Ngưỡng nhiệt độ cảnh báo (°C) - Mặc định 70°C
    val tempLimitEntityId: String? = null,
    val powerLimitW: Double? = null,           // Ngưỡng công suất tối đa (W)
    val powerLimitEntityId: String? = null,
    val recloseDelaySeconds: Double? = null,   // Thời gian trễ tự đóng lại (giây)
    val recloseDelayEntityId: String? = null,
    val autoRecloseTimes: Int? = null,         // Số lần tự đóng lại sau sự cố
    val autoRecloseEntityId: String? = null,
    val isAutoRecloseOn: Boolean? = null,      // Bật/tắt tự động đóng lại
    val autoRecloseSwitchEntityId: String? = null,
    val lastFaultReason: String? = null,       // Nguyên nhân ngắt sự cố gần nhất
    val lastFaultEntityId: String? = null,

    // Danh sách các thực thể cài đặt lỗi (Fault Settings) tìm thấy trên Home Assistant
    val customFaultSettings: List<HaFaultSetting> = emptyList()
)

data class HaFaultSetting(
    val entityId: String,
    val name: String,
    val domain: String,                       // "number", "select", "switch", "sensor"
    val state: String,
    val numValue: Double? = null,
    val unit: String = "",
    val min: Double = 0.0,
    val max: Double = 100.0,
    val step: Double = 1.0,
    val options: List<String> = emptyList()
)
