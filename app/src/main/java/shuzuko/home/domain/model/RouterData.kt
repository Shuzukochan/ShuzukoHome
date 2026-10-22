package shuzuko.home.domain.model

data class RouterData(
    val entityId: String = "sensor.xiaomi_router",
    val name: String = "Xiaomi Router Wi-Fi 6",
    val isOnline: Boolean = true,
    val connectedDevicesCount: Int = 12,
    val downloadSpeedMbps: Double = 84.5,
    val uploadSpeedMbps: Double = 32.1,
    val ipAddress: String = "192.168.31.1",
    val uptimeFormatted: String = "4 ngày 12 giờ"
)
