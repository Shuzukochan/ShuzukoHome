package shuzuko.home.domain.model

data class HaEntity(
    val entityId: String,
    val state: String,
    val friendlyName: String,
    val unitOfMeasurement: String? = null,
    val deviceClass: String? = null
)
