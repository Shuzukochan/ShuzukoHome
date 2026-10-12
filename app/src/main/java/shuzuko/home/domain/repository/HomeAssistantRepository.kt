package shuzuko.home.domain.repository

import kotlinx.coroutines.flow.StateFlow
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.HaEntity
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.PowerMeterData

interface HomeAssistantRepository {
    val configFlow: StateFlow<HomeAssistantConfig?>
    val powerMeterDataFlow: StateFlow<PowerMeterData?>
    val dailyEnergyHistoryFlow: StateFlow<List<DailyEnergyRecord>>

    suspend fun testConnection(serverUrl: String, accessToken: String): Result<HomeAssistantConfig>
    suspend fun saveConfig(config: HomeAssistantConfig)
    suspend fun disconnect()
    suspend fun fetchPowerMeterData(): Result<PowerMeterData>
    suspend fun fetchDailyEnergyHistory(days: Int = 7): Result<List<DailyEnergyRecord>>
    suspend fun fetchAllEntities(): Result<List<HaEntity>>
    suspend fun toggleSwitch(entityId: String, turnOn: Boolean): Result<Boolean>
    fun startRealtimeStream()
    fun stopRealtimeStream()
}
