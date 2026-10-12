package shuzuko.home.domain.model

data class SmartLight(
    val id: String,
    val name: String,
    val room: String,
    val isOn: Boolean,
    val brightness: Float = 1.0f,
    val supportsBrightness: Boolean = true,
    val colorTemp: Int? = null,
    val rgbColor: List<Int>? = null
)
