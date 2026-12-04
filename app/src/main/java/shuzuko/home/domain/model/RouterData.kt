package shuzuko.home.domain.model

/**
 * Router Xiaomi qua integration MiWiFi trên Home Assistant (thực thể *.miwifi_<mac>_*).
 * null = HA không có dữ liệu → hiển thị "--".
 */
data class RouterData(
    val isFound: Boolean = false,
    val name: String = "Router",
    val model: String? = null,
    val isOnline: Boolean? = null,
    val isWanUp: Boolean? = null,
    val devicesTotal: Int? = null,
    val devices24g: Int? = null,
    val devices5g: Int? = null,
    val devicesLan: Int? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val uptime: String? = null,
    val wanIp: String? = null,
    val lanIp: String? = null,
    val firmware: String? = null,
    val memoryUsagePercent: Int? = null,
    val wifi24On: Boolean? = null,
    val wifi5On: Boolean? = null,
    val ledOn: Boolean? = null,
    val wifi24EntityId: String? = null,
    val wifi5EntityId: String? = null,
    val ledEntityId: String? = null,
    val rebootButtonId: String? = null,
    val clients: List<RouterClient> = emptyList()
)

/** Một thiết bị đang kết nối router (device_tracker của MiWiFi). */
data class RouterClient(
    val name: String,
    val ip: String,
    val mac: String,
    val connection: String,      // "2.4G", "5G", "Lan"...
    val onlineFor: String        // thời gian đã kết nối, vd "2:34:28"
)
