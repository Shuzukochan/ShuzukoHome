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
    val bodyTypeVi: String = "Mảnh mai (Lean)",
    val standardWeightKg: Double = 62.3,
    val weightControlKg: Double = 10.2,
    val fatControl: String = "Giữ nguyên (Keep weight)",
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

/**
 * Chuẩn hóa các giá trị trả về từ Home Assistant (bodymiscale custom integration)
 * sang các thể trạng tương ứng với biểu đồ 9 ô trong Mi Home.
 */
fun normalizeBodyType(raw: String?, bmi: Double = 0.0, fatPct: Double = 0.0): Pair<String, String> {
    val rawLower = (raw ?: "").lowercase().trim().replace("-", "_")
    return when {
        rawLower.contains("blanced_skinny") || rawLower.contains("balanced_skinny") || rawLower == "lean" ->
            Pair("Lean", "Mảnh mai (Lean)")
        rawLower.contains("skinny_muscular") || rawLower.contains("slim_muscular") ->
            Pair("Slim & muscular", "Mảnh mai & Cơ bắp (Slim & muscular)")
        rawLower == "skinny" ->
            if (fatPct in 0.1..9.9) Pair("Lean", "Mảnh mai (Lean)") else Pair("Underweight", "Thiếu cân (Underweight)")
        rawLower.contains("underweight") ->
            Pair("Underweight", "Thiếu cân (Underweight)")
        rawLower.contains("thick_set") || rawLower.contains("athletic") ->
            Pair("Athletic", "Cơ bắp VĐV (Athletic)")
        rawLower.contains("balanced_muscular") || rawLower.contains("muscular") ->
            Pair("Muscular", "Cơ bắp (Muscular)")
        rawLower.contains("lack_exercise") || rawLower.contains("invisibly") || rawLower.contains("invisible") || rawLower.contains("hidden") ->
            Pair("Invisibly obese", "Béo tiềm ẩn (Invisibly obese)")
        rawLower.contains("obese") || rawLower.contains("obesity") ->
            Pair("Obese", "Béo phì (Obese)")
        rawLower.contains("overweight") ->
            Pair("Overweight", "Thừa cân (Overweight)")
        rawLower.contains("balanced") || rawLower.contains("fit") ->
            Pair("Fit", "Cân đối (Fit)")
        rawLower.contains("slim") ->
            Pair("Slim", "Thon gọn (Slim)")
        else -> {
            when {
                bmi in 1.0..18.49 && fatPct < 10.0 -> Pair("Lean", "Mảnh mai (Lean)")
                bmi in 1.0..18.49 && fatPct <= 20.0 -> Pair("Underweight", "Thiếu cân (Underweight)")
                bmi in 1.0..18.49 && fatPct > 20.0 -> Pair("Invisibly obese", "Béo tiềm ẩn (Invisibly obese)")
                bmi in 18.5..24.0 && fatPct < 10.0 -> Pair("Slim & muscular", "Mảnh mai & Cơ bắp (Slim & muscular)")
                bmi in 18.5..24.0 && fatPct <= 16.0 -> Pair("Muscular", "Cơ bắp (Muscular)")
                bmi in 18.5..24.0 && fatPct <= 21.0 -> Pair("Fit", "Cân đối (Fit)")
                bmi in 18.5..24.0 && fatPct > 21.0 -> Pair("Overweight", "Thừa cân (Overweight)")
                bmi > 24.0 && fatPct < 15.0 -> Pair("Athletic", "Cơ bắp VĐV (Athletic)")
                bmi > 24.0 && fatPct <= 25.0 -> Pair("Overweight", "Thừa cân (Overweight)")
                bmi > 24.0 -> Pair("Obese", "Béo phì (Obese)")
                else -> Pair("Lean", "Mảnh mai (Lean)")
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
