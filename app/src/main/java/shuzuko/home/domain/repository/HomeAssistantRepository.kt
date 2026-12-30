package shuzuko.home.domain.repository

import kotlinx.coroutines.flow.StateFlow
import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.HaEntity
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.InductionCookerData
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.domain.model.PcData
import shuzuko.home.domain.model.PcMediaCommand
import shuzuko.home.domain.model.PcPowerAction
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.domain.model.RouterData
import shuzuko.home.domain.model.SmartLight

interface HomeAssistantRepository {
    val configFlow: StateFlow<HomeAssistantConfig?>
    val isDemoModeFlow: StateFlow<Boolean>
    val powerMeterDataFlow: StateFlow<PowerMeterData?>
    val dailyEnergyHistoryFlow: StateFlow<List<DailyEnergyRecord>>
    val lightsFlow: StateFlow<List<SmartLight>>
    val scaleDataFlow: StateFlow<MijiaScaleData?>
    val airFryerDataFlow: StateFlow<AirFryerData?>
    val inductionCookerDataFlow: StateFlow<InductionCookerData?>
    val routerDataFlow: StateFlow<RouterData?>
    val pcDataFlow: StateFlow<PcData?>

    suspend fun testConnection(serverUrl: String, accessToken: String): Result<HomeAssistantConfig>
    suspend fun saveConfig(config: HomeAssistantConfig)
    suspend fun disconnect()
    fun enableDemoMode()
    fun exitDemoMode()
    suspend fun syncAll(): Result<Boolean>
    suspend fun fetchPowerMeterData(): Result<PowerMeterData>
    suspend fun fetchDailyEnergyHistory(days: Int = 7): Result<List<DailyEnergyRecord>>
    suspend fun fetchAllEntities(): Result<List<HaEntity>>
    suspend fun toggleSwitch(entityId: String, turnOn: Boolean): Result<Boolean>
    suspend fun triggerBreakerSelfTest(entityId: String? = null): Result<Boolean>
    suspend fun pressButton(entityId: String): Result<Boolean>
    suspend fun setNumberValue(entityId: String, value: Double): Result<Boolean>
    suspend fun selectOption(entityId: String, option: String): Result<Boolean>
    suspend fun fetchLights(): Result<List<SmartLight>>
    suspend fun toggleLight(entityId: String, turnOn: Boolean): Result<Boolean>
    suspend fun setLightBrightness(entityId: String, brightness: Float): Result<Boolean>
    suspend fun setLightColorTemp(entityId: String, kelvin: Int): Result<Boolean>
    suspend fun setLightRgbColor(entityId: String, red: Int, green: Int, blue: Int): Result<Boolean>
    suspend fun turnAllLights(turnOn: Boolean): Result<Boolean>
    suspend fun renameLight(entityId: String, newName: String): Result<Boolean>
    suspend fun updateElectricityPricing(config: shuzuko.home.domain.model.ElectricityPricingConfig)
    /** Gửi lệnh nồi chiên; trạng thái hiển thị đổi ngay (lạc quan) và HA được yêu cầu đọc lại nồi để xác nhận nhanh. */
    suspend fun airFryerCommand(
        command: shuzuko.home.domain.model.FryerCommand,
        tempC: Int? = null,
        minutes: Int? = null
    ): Result<Boolean>
    /** Gửi lệnh dừng nấu tới bếp từ (button.*_dung_nau). */
    suspend fun stopInductionCooker(): Result<Boolean>
    /** Bật máy (Wake on LAN) hoặc gửi lệnh nguồn qua System Bridge: ngủ, khởi động lại, tắt máy, khoá... */
    suspend fun pcPower(action: PcPowerAction): Result<Boolean>
    suspend fun pcMedia(command: PcMediaCommand): Result<Boolean>
    fun startRealtimeStream()
    fun stopRealtimeStream()
}
