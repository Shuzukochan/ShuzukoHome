package shuzuko.home.domain.model

data class AirFryerData(
    val entityId: String = "switch.mi_smart_air_fryer",
    val name: String = "Nồi chiên không dầu Mi Smart Air Fryer",
    val isCooking: Boolean = false,
    val isPaused: Boolean = false,
    val targetTempC: Int = 180,
    val currentTempC: Int = 180,
    val remainingMinutes: Int = 12,
    val recipeName: String = "Khoai tây chiên",
    val isOnline: Boolean = true
)
