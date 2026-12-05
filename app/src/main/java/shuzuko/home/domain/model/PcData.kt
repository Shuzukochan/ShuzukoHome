package shuzuko.home.domain.model

/**
 * Máy tính Windows trong nhà, ghép từ 3 nguồn trên Home Assistant:
 *  - System Bridge (sensor.<p>_load, _memory_used, ...; media_player.<p>_media): thông số + lệnh nguồn
 *  - Wake on LAN (button.<p>_wake_on_lan): bật máy từ xa khi máy đang tắt
 *  - Ping (binary_sensor.<p>_ping): biết máy đang bật hay tắt kể cả khi System Bridge chưa chạy
 * null = HA chưa có dữ liệu (hiển thị "--").
 */
data class PcData(
    val isFound: Boolean = false,
    val name: String = "Máy tính",
    /** Phần tên chung của các entity System Bridge, vd "shuzuko". */
    val prefix: String = "",
    /** Ping trả lời (null nếu không có cảm biến ping). */
    val pingOnline: Boolean? = null,
    /** System Bridge trên máy đang kết nối với HA (cảm biến có giá trị). */
    val bridgeConnected: Boolean = false,
    val cpuLoad: Double? = null,
    val cpuTempC: Double? = null,
    val cpuSpeedGhz: Double? = null,
    val memoryUsedPercent: Double? = null,
    val memoryFreeGb: Double? = null,
    val gpuName: String? = null,
    val gpuUsage: Double? = null,
    val gpuTempC: Double? = null,
    val gpuPowerW: Double? = null,
    val diskCUsedPercent: Double? = null,
    val processes: Int? = null,
    /** Thời điểm khởi động (epoch ms), để hiện "đã bật bao lâu". */
    val bootTimeMs: Long? = null,
    val osName: String? = null,
    val bridgeVersion: String? = null,
    // Media đang phát trên máy
    val mediaEntityId: String? = null,
    val mediaState: String? = null,
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    // Điều khiển
    val wakeButtonId: String? = null,
    /** Lúc vừa gửi lệnh bật/tắt (để hiện "Đang bật…"/"Đang tắt…" tới khi trạng thái đổi). */
    val pendingAction: PcPowerAction? = null,
    val pendingSinceMs: Long? = null
) {
    /** Máy đang bật: ping trả lời, hoặc System Bridge đang gửi số liệu. */
    val isOnline: Boolean get() = pingOnline == true || bridgeConnected

    val isWaking: Boolean get() = pendingAction == PcPowerAction.WAKE && !isOnline
    val isShuttingDown: Boolean
        get() = isOnline && (pendingAction == PcPowerAction.SHUTDOWN || pendingAction == PcPowerAction.SLEEP ||
            pendingAction == PcPowerAction.HIBERNATE)

    val canWake: Boolean get() = wakeButtonId != null
    /** Lệnh nguồn cần System Bridge đang chạy trên máy. */
    val canControl: Boolean get() = bridgeConnected

    val hasMedia: Boolean
        get() = bridgeConnected && mediaEntityId != null && (mediaState == "playing" || mediaState == "paused") &&
            !mediaTitle.isNullOrBlank()

    val statusLabel: String
        get() = when {
            !isFound -> "Chưa tìm thấy"
            isWaking -> "Đang khởi động…"
            pendingAction == PcPowerAction.RESTART && isOnline -> "Đang khởi động lại…"
            isShuttingDown -> when (pendingAction) {
                PcPowerAction.SLEEP -> "Đang chuyển sang ngủ…"
                PcPowerAction.HIBERNATE -> "Đang ngủ đông…"
                else -> "Đang tắt máy…"
            }
            isOnline && !bridgeConnected -> "Đang bật · chưa kết nối System Bridge"
            isOnline -> "Đang bật"
            else -> "Đã tắt"
        }
}

/** Lệnh nguồn cho máy tính (WAKE qua Wake on LAN, còn lại qua system_bridge.power_command). */
enum class PcPowerAction(val command: String?, val label: String) {
    WAKE(null, "Bật máy"),
    SLEEP("sleep", "Ngủ"),
    HIBERNATE("hibernate", "Ngủ đông"),
    RESTART("restart", "Khởi động lại"),
    SHUTDOWN("shutdown", "Tắt máy"),
    LOCK("lock", "Khoá máy"),
    LOGOUT("logout", "Đăng xuất")
}

/** Điều khiển media đang phát trên máy tính. */
enum class PcMediaCommand(val service: String) {
    PLAY_PAUSE("media_play_pause"),
    NEXT("media_next_track"),
    PREVIOUS("media_previous_track")
}
