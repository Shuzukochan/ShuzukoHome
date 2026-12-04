package shuzuko.home.domain.model

data class SmartLight(
    val id: String,
    val name: String,
    val room: String,
    val isOn: Boolean,
    val brightness: Float = 1.0f,
    val supportsBrightness: Boolean = true,
    val isMiot: Boolean = false,
    val isLocalLan: Boolean = false,
    val miotModel: String? = null,
    val colorTemp: Int? = null,
    val colorTempKelvin: Int? = null,
    val minKelvin: Int = 1700,
    val maxKelvin: Int = 6500,
    val rgbColor: List<Int>? = null,
    val supportsColorTemp: Boolean = false,
    val supportsRgb: Boolean = false,
    val colorMode: String? = null,
    val isAvailable: Boolean = true   // false khi Home Assistant báo "unavailable" (mất kết nối với đèn)
)
