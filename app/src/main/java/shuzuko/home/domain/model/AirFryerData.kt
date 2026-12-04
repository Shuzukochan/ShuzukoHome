package shuzuko.home.domain.model

/**
 * Nồi chiên không dầu qua hass-xiaomi-miot (vd Careli MAF02, urn:miot-spec-v2:device:air-fryer).
 * Mọi giá trị lấy trực tiếp từ Home Assistant; null = HA chưa có dữ liệu (hiển thị "--"), không tự bịa.
 *
 * Trạng thái MIoT (air-fryer.status): 0 Tắt, 1 Chờ, 2 Tạm dừng, 3 Hẹn giờ, 4 Đang nấu, 5 Làm nóng,
 * 6 Đã xong, 7 Làm nóng xong, 8 Tạm dừng làm nóng, 9 Tạm dừng.
 */
data class AirFryerData(
    val isFound: Boolean = false,          // HA có thiết bị nồi chiên
    val isAvailable: Boolean = false,      // HA đang kết nối được với nồi chiên
    val name: String = "Nồi chiên không dầu",
    val status: Int? = null,
    val fault: Int = 0,
    val targetTempC: Int? = null,
    val targetMinutes: Int? = null,
    val leftMinutes: Int? = null,
    val appointMinutes: Int? = null,
    val appointLeftMinutes: Int? = null,
    val foodQuantity: String? = null,
    val foodQuantityOptions: List<String> = emptyList(),
    val preheat: String? = null,
    val preheatOptions: List<String> = emptyList(),
    val turnPot: String? = null,
    val turnPotOptions: List<String> = emptyList(),
    val tempMin: Int = 40,
    val tempMax: Int = 200,
    val timeMax: Int = 1440,
    // Entity ID để điều khiển
    val targetTempEntityId: String? = null,
    val targetTimeEntityId: String? = null,
    val appointTimeEntityId: String? = null,
    val foodQuantityEntityId: String? = null,
    val preheatEntityId: String? = null,
    val turnPotEntityId: String? = null,
    val startButtonId: String? = null,
    val pauseButtonId: String? = null,
    val resumeButtonId: String? = null,
    val cancelButtonId: String? = null,
    /** Chương trình hiện tại được bắt đầu bằng "Làm nóng" (để nhắc cho đồ ăn vào khi nồi đã đủ nóng). */
    val startedWithPreheat: Boolean = false
) {
    val isCooking: Boolean get() = status == 4 || status == 5
    val isPaused: Boolean get() = status == 2 || status == 8 || status == 9
    /**
     * Pause2 (mã 9): nồi tự tạm dừng vì rổ đang được rút ra — thường là lúc lật đồ ăn giữa chừng
     * sau khi nồi kêu nhắc. Lắp rổ lại thì nồi tự nấu tiếp (theo FAQ Xiaomi cho nồi 3.5L).
     */
    val isBasketOut: Boolean get() = status == 9
    val isAppointment: Boolean get() = status == 3
    val isDone: Boolean get() = status == 6
    /** Làm nóng xong: nồi đang chờ cho đồ ăn vào rồi nấu tiếp. */
    val isPreheatDone: Boolean get() = status == 7
    /** Đang có chương trình chạy (cần hiện thẻ "Đang hoạt động" trên Trang chủ). */
    /**
     * Vừa làm nóng xong và nồi đã tự chuyển sang nấu (phút đầu tiên): lúc rút rổ cho đồ ăn vào.
     * Nồi này làm nóng xong thì tự nấu tiếp, không đứng chờ.
     */
    val needsFoodAfterPreheat: Boolean
        get() = startedWithPreheat && status == 4 &&
            (leftMinutes == null || targetMinutes == null || leftMinutes >= targetMinutes - 1)
    val isActive: Boolean get() = isCooking || isPaused || isAppointment || isDone || isPreheatDone

    val statusLabel: String
        get() = when {
            !isFound -> "Chưa tìm thấy"
            !isAvailable -> "Mất kết nối"
            fault == 1 -> "Lỗi E1"
            fault == 2 -> "Lỗi E2"
            else -> when (status) {
                0 -> "Đã tắt"
                1 -> "Sẵn sàng"
                2 -> "Tạm dừng"
                9 -> "Đã rút rổ"
                3 -> "Đang hẹn giờ"
                4 -> "Đang nấu"
                5 -> "Đang làm nóng"
                6 -> "Đã nấu xong"
                7 -> "Làm nóng xong"
                8 -> "Tạm dừng làm nóng"
                else -> "Không rõ"
            }
        }

    companion object {
        /** Tên tiếng Việt cho các lựa chọn của nồi chiên (giá trị gửi về HA vẫn là chuỗi gốc). */
        fun optionLabel(option: String): String = when (option) {
            "Null" -> "Mặc định"
            "Single" -> "1 phần"
            "Double" -> "2 phần"
            "Half" -> "Nửa nồi"
            "Full" -> "Đầy nồi"
            "Off" -> "Tắt"
            "On" -> "Bật"
            "Switch Off" -> "Tắt nhắc"
            "Not Turn Pot" -> "Không cần lật"
            "Turn Pot" -> "Nhắc lật đồ ăn"
            else -> option
        }
    }
}

/** Lệnh điều khiển nồi chiên. */
enum class FryerCommand {
    START,     // Nấu ngay (tắt làm nóng trước)
    PREHEAT,   // Làm nóng nồi trước; làm nóng xong nồi chờ, người dùng bấm "Nấu tiếp" (RESUME)
    PAUSE,
    RESUME,
    CANCEL
}
