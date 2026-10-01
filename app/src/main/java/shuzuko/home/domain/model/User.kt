package shuzuko.home.domain.model

data class User(
    val uid: String,
    val phoneNumber: String,
    val displayName: String = "",
    val isHomeAssistantConnected: Boolean = false,
    val haBaseUrl: String = ""
)
