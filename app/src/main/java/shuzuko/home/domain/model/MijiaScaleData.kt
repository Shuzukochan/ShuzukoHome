package shuzuko.home.domain.model

data class ScaleWeightRecord(
    val dateLabel: String,
    val weightKg: Double,
    val timestamp: Long = 0L
)

data class MijiaScaleData(
    val weightKg: Double = 52.1,
    val lastMeasuredTime: String = "10/16/2026 00:49",
    val weightStatus: String = "Thiếu cân",
    val weightStatusEn: String = "Under",
    val weightChangeDiffKg: Double = 0.6,
    val weightChangeDays: Int = 4,
    val bmi: Double = 18.2,
    val bodyFatPercentage: Double = 6.9,
    val muscleMassKg: Double = 45.9,
    val bodyScore: Int = 81,
    val bodyScoreAdvice: String = "Bạn đang có thể trạng gầy, dễ dẫn đến thiếu hụt dinh dưỡng và rối loạn chuyển hóa. Nên ăn đủ 3 bữa đúng giờ và bổ sung nhiều thực phẩm giàu đạm để tăng cường dưỡng chất cần thiết.",
    val bodyWaterMassKg: Double = 35.4,
    val fatMassKg: Double = 3.6,
    val boneMineralMassKg: Double = 2.6,
    val proteinMassKg: Double = 10.0,
    val musclePercentage: Double = 88.1,
    val bodyWaterPercentage: Double = 67.9,
    val proteinPercentage: Double = 19.2,
    val boneMineralPercentage: Double = 5.0,
    val skeletalMuscleMassKg: Double = 25.6,
    val visceralFatRating: Int = 1,
    val bmrKcal: Int = 1418,
    val waistToHipRatio: Double = 1.0,
    val bodyAgeYears: Int = 19,
    val fatFreeBodyWeightKg: Double = 48.5,
    val heartRateBpm: Int = 78,
    val bodyType: String = "Lean",
    val bodyTypeVi: String = "Mảnh mai",
    val standardWeightKg: Double = 62.3,
    val weightControlKg: Double = 10.2,
    val fatControl: String = "Giữ nguyên",
    val muscleControlKg: Double = 4.5,
    val isConnected: Boolean = true,
    val trendHistory: List<ScaleWeightRecord> = listOf(
        ScaleWeightRecord("08/17", 52.8),
        ScaleWeightRecord("09/21", 50.8),
        ScaleWeightRecord("09/22", 51.2),
        ScaleWeightRecord("09/23", 52.6),
        ScaleWeightRecord("09/28", 51.8),
        ScaleWeightRecord("10/12", 51.5),
        ScaleWeightRecord("10/16", 52.1)
    )
)
