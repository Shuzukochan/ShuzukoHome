package shuzuko.home.domain.model

/**
 * Bếp từ thông minh qua MQTT (vd Xiaomi Mijia ZCL01M: sensor.bep_tu_zcl01m_*).
 * Mọi giá trị lấy trực tiếp từ Home Assistant; null = HA chưa có dữ liệu (hiển thị "--"), không tự bịa.
 *
 * Trạng thái thực tế (sensor.*_trang_thai):
 * SLEEP, IDLE, READY, STARTING, COOKING, PAUSED, NO_PAN, STOPPING, COMPLETE, FAULT.
 */
data class InductionCookerData(
    val isFound: Boolean = false,
    val isAvailable: Boolean = false,
    val name: String = "Bếp từ",
    val state: String? = null,
    val isHeating: Boolean = false,
    val hasPan: Boolean? = null,
    val mode: String? = null,               // POWER hoặc TEMPERATURE
    val targetPowerLevel: Int? = null,      // Mức lửa đặt (0..99)
    val actualPowerLevel: Int? = null,      // Mức lửa thực (0..99)
    val targetTempC: Int? = null,           // Nhiệt độ đặt (°C)
    val panTempC: Int? = null,              // Nhiệt độ đáy nồi (°C)
    val igbtTempC: Int? = null,             // Nhiệt độ IGBT (°C)
    val voltageV: Int? = null,              // Điện áp (V)
    val timerLeftSeconds: Int? = null,      // Hẹn giờ còn lại (giây)
    val fault: String? = null,              // NONE hoặc mã lỗi (vd E09 I2C LOST)
    val loadFeedback: Int? = null,          // Phản hồi tải R21
    val stopButtonId: String? = null        // button.*_dung_nau
) {
    private val upperState: String get() = state?.uppercase().orEmpty()

    val hasFault: Boolean
        get() = (!fault.isNullOrBlank() && !fault.equals("NONE", ignoreCase = true)) || upperState == "FAULT"

    val isCooking: Boolean
        get() = isHeating || upperState == "COOKING" || upperState == "STARTING"

    val isNoPan: Boolean
        get() = upperState == "NO_PAN"

    val isPaused: Boolean
        get() = upperState == "PAUSED"

    val isComplete: Boolean
        get() = upperState == "COMPLETE"

    val isStopping: Boolean
        get() = upperState == "STOPPING"

    val isTempMode: Boolean
        get() = mode.equals("TEMPERATURE", ignoreCase = true)

    /** Đang hoạt động / cần chú ý → đưa lên mục "Đang hoạt động" trên Trang chủ. */
    val isActive: Boolean
        get() = isCooking || isNoPan || isPaused || isComplete || isStopping || hasFault

    /** Chỉ cho phép bấm Dừng nấu khi bếp đang online và đang bật/nấu/tạm dừng/sẵn sàng. */
    val canStop: Boolean
        get() = stopButtonId != null && isAvailable && (
            isCooking || isNoPan || isPaused || upperState == "READY"
        )

    val modeLabel: String
        get() = when (mode?.uppercase()) {
            "POWER" -> "Chế độ mức lửa"
            "TEMPERATURE" -> "Chế độ nhiệt độ"
            else -> mode ?: "--"
        }

    val statusLabel: String
        get() = when {
            !isFound -> "Chưa tìm thấy"
            !isAvailable -> "Mất kết nối"
            hasFault -> if (!fault.isNullOrBlank() && !fault.equals("NONE", ignoreCase = true)) "Lỗi: $fault" else "Đang báo lỗi"
            else -> when (upperState) {
                "COOKING" -> "Đang nấu"
                "STARTING" -> "Đang khởi động"
                "NO_PAN" -> "Không thấy nồi"
                "PAUSED" -> "Tạm dừng"
                "STOPPING" -> "Đang dừng"
                "COMPLETE" -> "Đã nấu xong"
                "READY" -> "Sẵn sàng"
                "IDLE" -> "Đang chờ"
                "SLEEP" -> "Đang ngủ"
                else -> if (isHeating) "Đang nấu" else "Đang chờ"
            }
        }

    /** Định dạng hẹn giờ còn lại (giây → mm:ss hoặc h:mm:ss); null nếu không đặt hẹn giờ (≤ 0). */
    val formattedTimerLeft: String?
        get() {
            val s = timerLeftSeconds ?: return null
            if (s <= 0) return null
            val hours = s / 3600
            val mins = (s % 3600) / 60
            val secs = s % 60
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, mins, secs)
            } else {
                "%02d:%02d".format(mins, secs)
            }
        }
}
