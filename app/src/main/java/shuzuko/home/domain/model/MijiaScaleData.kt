package shuzuko.home.domain.model

data class ScaleWeightRecord(
    val dateLabel: String,
    val weightKg: Double,
    val timestamp: Long = 0L,
    val fullTime: String = "",
    val bmi: Double = 0.0,
    val bodyFatPercentage: Double = 0.0,
    val muscleMassKg: Double = 0.0,
    val bodyScore: Int = 0,
    val bodyWaterPercentage: Double = 0.0,
    val visceralFatRating: Int = 0,
    val metabolicAge: Int = 0,
    val skeletalMuscleMassKg: Double = 0.0,
    val bodyCellMassKg: Double = 0.0,
    val boneMineralMassKg: Double = 0.0,
    val proteinPercentage: Double = 0.0,
    val fatFreeBodyWeightKg: Double = 0.0,
    val heartRateBpm: Int = 0,
    val ecwTbwRatio: Double = 0.0,
    val extracellularWaterKg: Double = 0.0,
    val intracellularWaterKg: Double = 0.0,
    val bmrKcal: Int = 0,
    val bodyTypeVi: String = "",
    val advice: String = ""
)

data class MijiaScaleData(
    val weightKg: Double = 52.4,
    val lastMeasuredTime: String = "16/10/2026 00:49",
    val weightStatus: String = "Thiếu cân",
    val weightStatusEn: String = "Under",
    val weightChangeDiffKg: Double = 0.6,
    val weightChangeDays: Int = 4,
    val bmi: Double = 18.3,
    val bodyFatPercentage: Double = 7.1,
    val muscleMassKg: Double = 46.0,
    val bodyScore: Int = 82,
    val bodyScoreAdvice: String = "Bạn đang có thể trạng gầy, dễ dẫn đến thiếu hụt dinh dưỡng và rối loạn chuyển hóa. Nên ăn đủ 3 bữa đúng giờ và bổ sung nhiều thực phẩm giàu đạm để tăng cường dưỡng chất cần thiết.",
    val bodyWaterMassKg: Double = 35.6,
    val fatMassKg: Double = 3.7,
    val boneMineralMassKg: Double = 2.6,
    val proteinMassKg: Double = 10.3,
    val musclePercentage: Double = 87.8,
    val bodyWaterPercentage: Double = 67.9,
    val extracellularWaterKg: Double = 13.95,
    val intracellularWaterKg: Double = 21.65,
    val ecwTbwRatio: Double = 39.3,
    val proteinPercentage: Double = 19.8,
    val boneMineralPercentage: Double = 5.0,
    val skeletalMuscleMassKg: Double = 25.8,
    val bodyCellMassKg: Double = 29.54,
    val visceralFatRating: Int = 1,
    val bmrKcal: Int = 1422,
    val metabolicAge: Int = 19,
    val waistToHipRatio: Double = 1.0,
    val bodyAgeYears: Int = 19,
    val fatFreeBodyWeightKg: Double = 48.7,
    val heartRateBpm: Int = 78,
    val impedance: Double = 500.0,
    val bodyType: String = "Lean",
    val bodyTypeVi: String = "Mảnh mai",
    val standardWeightKg: Double = 62.3,
    val weightControlKg: Double = 9.9,
    val fatControl: String = "Giữ nguyên cân nặng",
    val muscleControlKg: Double = 4.4,
    val isConnected: Boolean = true,
    val trendHistory: List<ScaleWeightRecord> = listOf(
        ScaleWeightRecord(
            dateLabel = "17/08",
            weightKg = 52.8,
            fullTime = "17/08/2026 07:15",
            bmi = 18.5,
            bodyFatPercentage = 7.4,
            muscleMassKg = 46.2,
            bodyScore = 83,
            bodyWaterPercentage = 68.2,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.9,
            bodyCellMassKg = 33.0,
            boneMineralMassKg = 2.6,
            proteinPercentage = 19.9,
            fatFreeBodyWeightKg = 48.9,
            heartRateBpm = 76,
            ecwTbwRatio = 0.38,
            bmrKcal = 1428,
            bodyTypeVi = "Cân đối"
        ),
        ScaleWeightRecord(
            dateLabel = "21/09",
            weightKg = 50.8,
            fullTime = "21/09/2026 08:30",
            bmi = 17.8,
            bodyFatPercentage = 6.5,
            muscleMassKg = 44.8,
            bodyScore = 79,
            bodyWaterPercentage = 67.2,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.0,
            bodyCellMassKg = 31.8,
            boneMineralMassKg = 2.5,
            proteinPercentage = 19.5,
            fatFreeBodyWeightKg = 47.5,
            heartRateBpm = 82,
            ecwTbwRatio = 0.39,
            bmrKcal = 1395,
            bodyTypeVi = "Thiếu cân"
        ),
        ScaleWeightRecord(
            dateLabel = "22/09",
            weightKg = 51.2,
            fullTime = "22/09/2026 07:45",
            bmi = 17.9,
            bodyFatPercentage = 6.6,
            muscleMassKg = 45.1,
            bodyScore = 80,
            bodyWaterPercentage = 67.5,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.2,
            bodyCellMassKg = 32.0,
            boneMineralMassKg = 2.5,
            proteinPercentage = 19.6,
            fatFreeBodyWeightKg = 47.8,
            heartRateBpm = 80,
            ecwTbwRatio = 0.39,
            bmrKcal = 1402,
            bodyTypeVi = "Mảnh mai"
        ),
        ScaleWeightRecord(
            dateLabel = "23/09",
            weightKg = 52.6,
            fullTime = "23/09/2026 08:10",
            bmi = 18.4,
            bodyFatPercentage = 7.2,
            muscleMassKg = 46.1,
            bodyScore = 82,
            bodyWaterPercentage = 68.0,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.8,
            bodyCellMassKg = 32.9,
            boneMineralMassKg = 2.6,
            proteinPercentage = 19.8,
            fatFreeBodyWeightKg = 48.8,
            heartRateBpm = 75,
            ecwTbwRatio = 0.38,
            bmrKcal = 1425,
            bodyTypeVi = "Cân đối"
        ),
        ScaleWeightRecord(
            dateLabel = "28/09",
            weightKg = 51.8,
            fullTime = "28/09/2026 07:20",
            bmi = 18.1,
            bodyFatPercentage = 6.8,
            muscleMassKg = 45.6,
            bodyScore = 81,
            bodyWaterPercentage = 67.8,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.5,
            bodyCellMassKg = 32.4,
            boneMineralMassKg = 2.6,
            proteinPercentage = 19.7,
            fatFreeBodyWeightKg = 48.3,
            heartRateBpm = 77,
            ecwTbwRatio = 0.39,
            bmrKcal = 1412,
            bodyTypeVi = "Mảnh mai"
        ),
        ScaleWeightRecord(
            dateLabel = "12/10",
            weightKg = 51.5,
            fullTime = "12/10/2026 06:50",
            bmi = 18.0,
            bodyFatPercentage = 6.7,
            muscleMassKg = 45.4,
            bodyScore = 80,
            bodyWaterPercentage = 67.6,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.3,
            bodyCellMassKg = 32.2,
            boneMineralMassKg = 2.5,
            proteinPercentage = 19.6,
            fatFreeBodyWeightKg = 48.0,
            heartRateBpm = 79,
            ecwTbwRatio = 0.39,
            bmrKcal = 1408,
            bodyTypeVi = "Mảnh mai"
        ),
        ScaleWeightRecord(
            dateLabel = "16/10",
            weightKg = 52.4,
            fullTime = "16/10/2026 00:49",
            bmi = 18.3,
            bodyFatPercentage = 7.1,
            muscleMassKg = 46.0,
            bodyScore = 82,
            bodyWaterPercentage = 67.9,
            visceralFatRating = 1,
            metabolicAge = 19,
            skeletalMuscleMassKg = 25.8,
            bodyCellMassKg = 29.54,
            boneMineralMassKg = 2.6,
            proteinPercentage = 19.8,
            fatFreeBodyWeightKg = 48.7,
            heartRateBpm = 78,
            ecwTbwRatio = 39.3,
            extracellularWaterKg = 13.95,
            intracellularWaterKg = 21.65,
            bmrKcal = 1422,
            bodyTypeVi = "Mảnh mai"
        )
    )
) {
    val formattedMeasuredTime: String
        get() = formatScaleDateDdMmYyyy(lastMeasuredTime)
}

/**
 * Chuẩn hóa các giá trị trả về từ Home Assistant (bodymiscale custom integration)
 * sang các thể trạng thuần Tiếng Việt tương ứng với biểu đồ 9 ô trong Mi Home.
 */
fun normalizeBodyType(raw: String?, bmi: Double = 0.0, fatPct: Double = 0.0): Pair<String, String> {
    val rawLower = (raw ?: "").lowercase().trim().replace("-", "_")
    return when {
        rawLower.contains("blanced_skinny") || rawLower.contains("balanced_skinny") || rawLower == "lean" ->
            Pair("Lean", "Mảnh mai")
        rawLower.contains("skinny_muscular") || rawLower.contains("slim_muscular") ->
            Pair("Slim & muscular", "Mảnh mai cơ bắp")
        rawLower == "skinny" ->
            if (fatPct in 0.1..9.9) Pair("Lean", "Mảnh mai") else Pair("Underweight", "Thiếu cân")
        rawLower.contains("underweight") ->
            Pair("Underweight", "Thiếu cân")
        rawLower.contains("thick_set") || rawLower.contains("athletic") ->
            Pair("Athletic", "Cơ bắp VĐV")
        rawLower.contains("balanced_muscular") || rawLower.contains("muscular") ->
            Pair("Muscular", "Cơ bắp")
        rawLower.contains("lack_exercise") || rawLower.contains("invisibly") || rawLower.contains("invisible") || rawLower.contains("hidden") ->
            Pair("Invisibly obese", "Béo tiềm ẩn")
        rawLower.contains("obese") || rawLower.contains("obesity") ->
            Pair("Obese", "Béo phì")
        rawLower.contains("overweight") ->
            Pair("Overweight", "Thừa cân")
        rawLower.contains("balanced") || rawLower.contains("fit") ->
            Pair("Fit", "Cân đối")
        rawLower.contains("slim") ->
            Pair("Slim", "Thon gọn")
        else -> {
            when {
                bmi in 1.0..18.49 && fatPct < 10.0 -> Pair("Lean", "Mảnh mai")
                bmi in 1.0..18.49 && fatPct <= 20.0 -> Pair("Underweight", "Thiếu cân")
                bmi in 1.0..18.49 && fatPct > 20.0 -> Pair("Invisibly obese", "Béo tiềm ẩn")
                bmi in 18.5..24.0 && fatPct < 10.0 -> Pair("Slim & muscular", "Mảnh mai cơ bắp")
                bmi in 18.5..24.0 && fatPct <= 16.0 -> Pair("Muscular", "Cơ bắp")
                bmi in 18.5..24.0 && fatPct <= 21.0 -> Pair("Fit", "Cân đối")
                bmi in 18.5..24.0 && fatPct > 21.0 -> Pair("Overweight", "Thừa cân")
                bmi > 24.0 && fatPct < 15.0 -> Pair("Athletic", "Cơ bắp VĐV")
                bmi > 24.0 && fatPct <= 25.0 -> Pair("Overweight", "Thừa cân")
                bmi > 24.0 -> Pair("Obese", "Béo phì")
                else -> Pair("Lean", "Mảnh mai")
            }
        }
    }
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
