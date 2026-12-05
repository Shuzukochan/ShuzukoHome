package shuzuko.home.data.repository

import org.json.JSONObject
import shuzuko.home.domain.model.PcData
import shuzuko.home.domain.model.PcPowerAction

/**
 * Đọc máy tính Windows từ trạng thái HA (System Bridge + Wake on LAN + Ping).
 * Tách riêng khỏi HomeAssistantRepositoryImpl để phần phân tích dễ đọc; repository chỉ giữ trạng thái và gửi lệnh.
 */
internal object PcSupport {
    private val PC_DOMAINS = listOf("sensor.", "binary_sensor.", "button.", "media_player.")

    /**
     * Tiền tố System Bridge: entity `sensor.<p>_operating_system` đi kèm `sensor.<p>_load`.
     * (Không dựa vào tên máy cụ thể, để đổi máy hay đổi tên máy vẫn nhận ra.)
     */
    fun findPrefix(ids: Collection<String>): String? {
        val set = ids.toHashSet()
        return ids.asSequence()
            .filter { it.startsWith("sensor.") && it.endsWith("_operating_system") }
            .map { it.removePrefix("sensor.").removeSuffix("_operating_system") }
            .firstOrNull { "sensor.${it}_load" in set }
    }

    /** Entity thuộc máy tính có tiền tố [p] (cả nút Wake on LAN và cảm biến ping đã đặt tên theo tiền tố). */
    fun belongsTo(p: String, entityId: String): Boolean =
        PC_DOMAINS.any { d -> entityId.startsWith(d) && entityId.removePrefix(d).startsWith(p + "_") }

    /** Nút Wake on LAN: ưu tiên `button.<p>_wake_on_lan`; nếu chưa đổi tên thì nhận nút duy nhất `button.wake_on_lan_*`. */
    fun findWakeButton(p: String, ids: Collection<String>): String? {
        val own = "button.${p}_wake_on_lan"
        if (own in ids) return own
        return ids.filter { it.startsWith("button.wake_on_lan_") }.singleOrNull()
    }

    fun build(
        p: String,
        states: Map<String, JSONObject>,
        wakeButtonId: String?,
        pending: PcPowerAction?,
        pendingSinceMs: Long?
    ): PcData {
        fun st(eid: String): JSONObject? = states[eid]
        fun state(eid: String): String? =
            st(eid)?.optString("state")?.takeIf { it.isNotBlank() && it != "unavailable" && it != "unknown" }
        fun dbl(eid: String): Double? = state(eid)?.toDoubleOrNull()

        // GPU: System Bridge đặt tên theo card, vd sensor.<p>_nvidia_geforce_rtx_5060_ti_usage
        val gpuSlug = states.keys.asSequence()
            .filter { it.startsWith("sensor.${p}_") && it.endsWith("_memory_used") }
            .map { it.removePrefix("sensor.${p}_").removeSuffix("_memory_used") }
            .firstOrNull { it.isNotBlank() }
        val gpuName = gpuSlug?.let { g ->
            st("sensor.${p}_${g}_usage")?.optJSONObject("attributes")?.optString("friendly_name")
                ?.substringAfter(' ', "")?.removeSuffix(" usage %")?.removeSuffix(" usage")?.trim()?.takeIf { it.isNotBlank() }
                ?: g.replace('_', ' ').uppercase()
        }

        val bootMs = state("sensor.${p}_boot_time")?.let {
            runCatching { java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull()
        }
        val media = "media_player.${p}_media".takeIf { states.containsKey(it) }
        val mediaAttrs = media?.let { st(it)?.optJSONObject("attributes") }
        val hostName = st("sensor.${p}_load")?.optJSONObject("attributes")?.optString("friendly_name")
            ?.removeSuffix(" Load")?.trim()?.takeIf { it.isNotBlank() }

        return PcData(
            isFound = true,
            name = hostName?.let { "Máy tính $it" } ?: "Máy tính",
            prefix = p,
            pingOnline = state("binary_sensor.${p}_ping")?.equals("on", ignoreCase = true),
            bridgeConnected = state("sensor.${p}_load") != null,
            cpuLoad = dbl("sensor.${p}_load"),
            cpuTempC = dbl("sensor.${p}_cpu_temperature"),
            cpuSpeedGhz = dbl("sensor.${p}_cpu_speed"),
            memoryUsedPercent = dbl("sensor.${p}_memory_used"),
            memoryFreeGb = dbl("sensor.${p}_memory_free"),
            gpuName = gpuName,
            gpuUsage = gpuSlug?.let { dbl("sensor.${p}_${it}_usage") },
            gpuTempC = gpuSlug?.let { dbl("sensor.${p}_${it}_temperature") },
            gpuPowerW = gpuSlug?.let { dbl("sensor.${p}_${it}_power_usage") },
            diskCUsedPercent = dbl("sensor.${p}_c_space_used"),
            processes = dbl("sensor.${p}_processes")?.toInt(),
            bootTimeMs = bootMs,
            osName = state("sensor.${p}_operating_system"),
            bridgeVersion = state("sensor.${p}_version"),
            mediaEntityId = media,
            mediaState = media?.let { state(it) },
            mediaTitle = mediaAttrs?.optString("media_title")?.takeIf { it.isNotBlank() },
            mediaArtist = mediaAttrs?.optString("media_artist")?.takeIf { it.isNotBlank() },
            wakeButtonId = wakeButtonId,
            pendingAction = pending,
            pendingSinceMs = pendingSinceMs
        )
    }

    /** Bao lâu thì thôi chờ một lệnh nguồn (máy không phản hồi) và quay về trạng thái thật. */
    fun pendingTimeoutMs(action: PcPowerAction): Long = when (action) {
        PcPowerAction.WAKE, PcPowerAction.RESTART -> 180_000L
        PcPowerAction.SHUTDOWN, PcPowerAction.SLEEP, PcPowerAction.HIBERNATE -> 120_000L
        else -> 0L
    }
}
