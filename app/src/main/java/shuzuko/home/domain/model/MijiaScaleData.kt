package shuzuko.home.domain.model

data class ScaleWeightRecord(
    val dateLabel: String,
    val weightKg: Double,
    val timestamp: Long = 0L
)

data class MijiaScaleData(
    val weightKg: Double = 52.1,
    val lastMeasuredTime: String = "16/10/2026 00:49",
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
    val extracellularWaterKg: Double = 13.8,
    val intracellularWaterKg: Double = 21.6,
    val ecwTbwRatio: Double = 0.39,
    val proteinPercentage: Double = 19.8,
    val boneMineralPercentage: Double = 5.0,
    val skeletalMuscleMassKg: Double = 25.6,
    val bodyCellMassKg: Double = 32.5,
    val visceralFatRating: Int = 1,
    val bmrKcal: Int = 1418,
    val metabolicAge: Int = 19,
    val waistToHipRatio: Double = 1.0,
    val bodyAgeYears: Int = 19,
    val fatFreeBodyWeightKg: Double = 48.5,
    val heartRateBpm: Int = 78,
    val impedance: Double = 500.0,
    val bodyType: String = "Lean",
    val bodyTypeVi: String = "Mảnh mai",
    val standardWeightKg: Double = 62.3,
    val weightControlKg: Double = 10.2,
    val fatControl: String = "Giữ nguyên",
    val muscleControlKg: Double = 4.5,
    val isConnected: Boolean = true,
    val trendHistory: List<ScaleWeightRecord> = listOf(
        ScaleWeightRecord("17/08", 52.8),
        ScaleWeightRecord("21/09", 50.8),
        ScaleWeightRecord("22/09", 51.2),
        ScaleWeightRecord("23/09", 52.6),
        ScaleWeightRecord("28/09", 51.8),
        ScaleWeightRecord("12/10", 51.5),
        ScaleWeightRecord("16/10", 52.1)
    )
) {
    val formattedMeasuredTime: String
        get() = formatScaleDateDdMmYyyy(lastMeasuredTime)
}

fun formatScaleDateDdMmYyyy(raw: String): String {
    if (raw.isBlank()) return raw
    val parts = raw.trim().split(" ")
    val datePart = parts[0]
    val timePart = if (parts.size > 1) " " + parts.drop(1).joinToString(" ") else ""
    val slashParts = datePart.split("/")
    if (slashParts.size == 3) {
        val p1 = slashParts[0].toIntOrNull()
        val p2 = slashParts[1].toIntOrNull()
        val p3 = slashParts[2].toIntOrNull()
        if (p1 != null && p2 != null && p3 != null) {
            if (p2 > 12) {
                // p1 is month, p2 is day (e.g. 10/16/2026) -> convert to 16/10/2026
                return "${p2.toString().padStart(2, '0')}/${p1.toString().padStart(2, '0')}/$p3$timePart"
            }
        }
    }
    return raw
}
