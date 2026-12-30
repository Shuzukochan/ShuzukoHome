package shuzuko.home.data.repository

import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.ElectricityCalculator
import shuzuko.home.domain.model.ElectricityPricingConfig
import shuzuko.home.domain.model.InductionCookerData
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.domain.model.PcData
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.domain.model.RouterClient
import shuzuko.home.domain.model.RouterData
import shuzuko.home.domain.model.ScaleWeightRecord
import shuzuko.home.domain.model.SmartLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Dữ liệu mẫu nội bộ cho "Chế độ dùng thử (Demo Mode)" — chỉ dùng khi người dùng chủ động bật
 * dùng thử (không có máy chủ Home Assistant). Không bao giờ ghi đè bộ nhớ đệm HA thật hay Firestore.
 */
object DemoDataProvider {

    fun powerMeter(pricing: ElectricityPricingConfig): PowerMeterData {
        val todayKwh = 6.45
        val monthKwh = 148.2
        val monthCost = ElectricityCalculator.calculateCost(monthKwh, pricing)
        val todayCost = ElectricityCalculator.calculateDailyCost(todayKwh, monthKwh, monthCost, pricing)
        val now = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        return PowerMeterData(
            powerWatts = 428.0,
            totalEnergyKwh = 1284.6,
            todayKwh = todayKwh,
            monthKwh = monthKwh,
            dailyKwh = todayKwh,
            voltage = 223.4,
            currentAmps = 2.02,
            powerFactor = 0.95,
            leakageCurrentMa = 0.0,
            temperatureC = 43.0,
            frequencyHz = 50.0,
            deviceStatus = "An toàn",
            isSwitchOn = true,
            switchEntityId = "switch.demo_breaker_valve",
            energyEntityId = "sensor.demo_energy_total",
            todayEnergyEntityId = "sensor.demo_energy_today",
            todayCostVnd = todayCost,
            estimatedCostVnd = monthCost,
            powerEntityName = "Aptomat thông minh (Mẫu)",
            lastUpdated = now,
            selfTestEntityId = "button.demo_breaker_self_test",
            isSelfTesting = false,
            childLockEntityId = "switch.demo_breaker_child_lock",
            isChildLockOn = false,
            leakageProtEntityId = "switch.demo_breaker_leakage_prot",
            isLeakageProtOn = true,
            leakageTripProtEntityId = "switch.demo_breaker_leakage_trip",
            isLeakageTripProtOn = true,
            buzzerEntityId = "switch.demo_breaker_buzzer",
            isBuzzerOn = false,
            displayEntityId = "switch.demo_breaker_display",
            isDisplayOn = true,
            overcurrentProtEntityId = "switch.demo_breaker_overcurrent",
            isOvercurrentProtOn = true,
            overvoltageProtEntityId = "switch.demo_breaker_overvoltage",
            isOvervoltageProtOn = true,
            undervoltageProtEntityId = "switch.demo_breaker_undervoltage",
            isUndervoltageProtOn = true,
            tempProtEntityId = "switch.demo_breaker_temp_prot",
            isTempProtOn = true,
            powerProtEntityId = "switch.demo_breaker_power_prot",
            isPowerProtOn = true,
            leakageLimitMa = 30.0,
            overcurrentLimitA = 63.0,
            overvoltageLimitV = 265.0,
            undervoltageLimitV = 166.0,
            tempLimitC = 70.0
        )
    }

    fun dailyEnergyHistory(pricing: ElectricityPricingConfig, days: Int = 7): List<DailyEnergyRecord> {
        val sampleKwh = listOf(6.45, 7.82, 5.90, 8.15, 6.30, 7.10, 6.85, 5.40, 6.95, 7.40)
        val cal = Calendar.getInstance()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("dd/MM", Locale.US)
        val raw = mutableListOf<DailyEnergyRecord>()
        var running = 1284.6
        val count = days.coerceIn(1, 30)
        for (i in 0 until count) {
            val d = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }.time
            val kwh = sampleKwh[i % sampleKwh.size]
            val start = (running - kwh).coerceAtLeast(0.0)
            val dayLabel = when (i) {
                0 -> "Hôm nay"
                1 -> "Hôm qua"
                else -> labelFmt.format(d)
            }
            raw.add(
                DailyEnergyRecord(
                    date = dateFmt.format(d),
                    dayLabel = dayLabel,
                    startKwh = start,
                    endKwh = running,
                    kwhUsed = kwh,
                    costVnd = 0L
                )
            )
            running = start
        }
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        return ElectricityCalculator.withMonthlyCosts(
            records = raw,
            config = pricing,
            currentMonth = currentMonth,
            currentMonthKwh = 148.2
        )
    }

    fun lights(): List<SmartLight> = listOf(
        SmartLight(
            id = "light.demo_living_room",
            name = "Đèn phòng khách",
            room = "Phòng Khách",
            isOn = true,
            brightness = 0.85f,
            supportsBrightness = true,
            isMiot = true,
            colorTempKelvin = 4200,
            minKelvin = 2700,
            maxKelvin = 6500,
            rgbColor = listOf(255, 224, 178),
            supportsColorTemp = true,
            supportsRgb = true,
            colorMode = "color_temp",
            isAvailable = true
        ),
        SmartLight(
            id = "light.demo_desk_lamp",
            name = "Đèn bàn làm việc",
            room = "Bàn Làm Việc",
            isOn = true,
            brightness = 0.65f,
            supportsBrightness = true,
            isMiot = true,
            colorTempKelvin = 5000,
            minKelvin = 2700,
            maxKelvin = 6500,
            supportsColorTemp = true,
            supportsRgb = false,
            colorMode = "color_temp",
            isAvailable = true
        ),
        SmartLight(
            id = "light.demo_bedroom",
            name = "Đèn phòng ngủ",
            room = "Phòng Ngủ",
            isOn = false,
            brightness = 0.0f,
            supportsBrightness = true,
            isMiot = true,
            colorTempKelvin = 3000,
            minKelvin = 1700,
            maxKelvin = 6500,
            rgbColor = listOf(120, 180, 255),
            supportsColorTemp = true,
            supportsRgb = true,
            colorMode = "rgb",
            isAvailable = true
        )
    )

    fun scaleData(): MijiaScaleData {
        val cal = Calendar.getInstance()
        val fullFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        val shortFmt = SimpleDateFormat("dd/MM", Locale.US)
        val weights = listOf(62.4, 62.1, 61.9, 61.8, 61.6)
        val scores = listOf(84, 85, 86, 87, 88)
        val fats = listOf(17.1, 16.9, 16.7, 16.6, 16.4)
        val history = weights.indices.map { idx ->
            val daysAgo = (weights.size - 1 - idx) * 2
            val d = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }.time
            val w = weights[idx]
            ScaleWeightRecord(
                dateLabel = shortFmt.format(d),
                weightKg = w,
                timestamp = d.time,
                fullTime = fullFmt.format(d),
                bmi = Math.round((w / (1.70 * 1.70)) * 10.0) / 10.0,
                bodyFatPercentage = fats[idx],
                muscleMassKg = 48.8,
                bodyScore = scores[idx],
                bodyWaterPercentage = 58.6,
                visceralFatRating = 5,
                metabolicAge = 23,
                skeletalMuscleMassKg = 28.4,
                bodyCellMassKg = 33.1,
                boneMineralMassKg = 2.9,
                proteinPercentage = 18.7,
                fatFreeBodyWeightKg = 51.5,
                heartRateBpm = 72,
                ecwTbwRatio = 38.4,
                extracellularWaterKg = 13.8,
                intracellularWaterKg = 22.3,
                bmrKcal = 1540,
                bodyTypeVi = "Cân đối",
                advice = "Thể trạng cân đối, duy trì thói quen vận động và dinh dưỡng đều đặn."
            )
        }
        val latest = history.last()
        return MijiaScaleData(
            weightKg = latest.weightKg,
            lastMeasuredTime = latest.fullTime,
            weightStatus = "Tiêu chuẩn",
            weightStatusEn = "Standard",
            weightChangeDiffKg = -0.2,
            weightChangeDays = 2,
            bmi = latest.bmi,
            bodyFatPercentage = latest.bodyFatPercentage,
            muscleMassKg = latest.muscleMassKg,
            bodyScore = latest.bodyScore,
            bodyScoreAdvice = latest.advice,
            bodyWaterMassKg = 36.1,
            fatMassKg = 10.1,
            boneMineralMassKg = 2.9,
            proteinMassKg = 11.5,
            musclePercentage = 79.2,
            bodyWaterPercentage = latest.bodyWaterPercentage,
            extracellularWaterKg = latest.extracellularWaterKg,
            intracellularWaterKg = latest.intracellularWaterKg,
            ecwTbwRatio = latest.ecwTbwRatio,
            proteinPercentage = latest.proteinPercentage,
            boneMineralPercentage = 4.7,
            skeletalMuscleMassKg = latest.skeletalMuscleMassKg,
            bodyCellMassKg = latest.bodyCellMassKg,
            visceralFatRating = latest.visceralFatRating,
            bmrKcal = latest.bmrKcal,
            metabolicAge = latest.metabolicAge,
            bodyAgeYears = latest.metabolicAge,
            fatFreeBodyWeightKg = latest.fatFreeBodyWeightKg,
            heartRateBpm = latest.heartRateBpm,
            bodyType = "Fit",
            bodyTypeVi = "Cân đối",
            standardWeightKg = 62.0,
            weightControlKg = 0.0,
            fatControl = "Giữ nguyên",
            muscleControlKg = 0.0,
            isConnected = true,
            trendHistory = history
        )
    }

    fun airFryer(): AirFryerData = AirFryerData(
        isFound = true,
        isAvailable = true,
        name = "Nồi chiên không dầu",
        status = 1,
        fault = 0,
        targetTempC = 180,
        targetMinutes = 15,
        leftMinutes = 15,
        preheat = "Off",
        preheatOptions = listOf("Off", "On"),
        tempMin = 40,
        tempMax = 200,
        timeMax = 1440,
        targetTempEntityId = "number.demo_fryer_temp",
        targetTimeEntityId = "number.demo_fryer_time",
        preheatEntityId = "select.demo_fryer_preheat",
        startButtonId = "button.demo_fryer_start",
        pauseButtonId = "button.demo_fryer_pause",
        resumeButtonId = "button.demo_fryer_resume",
        cancelButtonId = "button.demo_fryer_cancel"
    )

    fun inductionCooker(): InductionCookerData = InductionCookerData(
        isFound = true,
        isAvailable = true,
        name = "Bếp từ ZCL01M",
        state = "COOKING",
        isHeating = true,
        hasPan = true,
        mode = "POWER",
        targetPowerLevel = 60,
        actualPowerLevel = 55,
        targetTempC = 100,
        panTempC = 84,
        igbtTempC = 46,
        voltageV = 223,
        timerLeftSeconds = 510,
        fault = null,
        loadFeedback = 62,
        stopButtonId = "button.demo_cooker_stop"
    )

    fun pcData(): PcData = PcData(
        isFound = true,
        name = "PC Làm Việc",
        prefix = "demo_pc",
        pingOnline = true,
        bridgeConnected = true,
        cpuLoad = 24.5,
        cpuTempC = 52.0,
        cpuSpeedGhz = 4.2,
        memoryUsedPercent = 48.0,
        memoryFreeGb = 16.4,
        gpuName = "NVIDIA GeForce RTX 4060",
        gpuUsage = 18.0,
        gpuTempC = 41.0,
        gpuPowerW = 28.5,
        diskCUsedPercent = 54.0,
        processes = 196,
        bootTimeMs = System.currentTimeMillis() - 3L * 3600L * 1000L,
        osName = "Windows 11 Pro",
        bridgeVersion = "5.34.1",
        mediaEntityId = "media_player.demo_pc_media",
        mediaState = "playing",
        mediaTitle = "Lo-fi Coding Beats",
        mediaArtist = "Shuzuko Playlist",
        wakeButtonId = "button.demo_pc_wake"
    )

    fun routerData(): RouterData = RouterData(
        isFound = true,
        name = "Xiaomi Router CR8816",
        model = "CR8816",
        isOnline = true,
        isWanUp = true,
        devicesTotal = 8,
        devices24g = 5,
        devices5g = 2,
        devicesLan = 1,
        downloadMbps = 14.6,
        uploadMbps = 3.2,
        uptime = "4 ngày 12 giờ",
        wanIp = "192.168.1.2",
        lanIp = "192.168.31.1",
        firmware = "1.0.88",
        memoryUsagePercent = 41,
        wifi24On = true,
        wifi5On = true,
        ledOn = true,
        wifi24EntityId = "switch.demo_router_wifi24",
        wifi5EntityId = "switch.demo_router_wifi5",
        ledEntityId = "light.demo_router_led",
        rebootButtonId = "button.demo_router_reboot",
        clients = listOf(
            RouterClient("Shuzuko Phone", "192.168.31.101", "AA:BB:CC:11:22:01", "5G", "3:15:20"),
            RouterClient("PC Làm Việc", "192.168.31.110", "AA:BB:CC:11:22:02", "LAN", "3:02:11"),
            RouterClient("Bếp từ ZCL01M", "192.168.31.236", "02:4D:43:4C:02:4D", "2.4G", "18:40:05"),
            RouterClient("Nồi chiên MAF02", "192.168.31.152", "B4:60:ED:29:A8:82", "2.4G", "24:12:00"),
            RouterClient("Aptomat Sanmei S1", "192.168.31.148", "CC:4D:75:F9:93:69", "2.4G", "72:05:33")
        )
    )
}
