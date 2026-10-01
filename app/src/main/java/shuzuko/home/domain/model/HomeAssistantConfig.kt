package shuzuko.home.domain.model

data class HomeAssistantConfig(
    val serverUrl: String,
    val accessToken: String,
    val isConnected: Boolean = false,
    val serverVersion: String = ""
)
