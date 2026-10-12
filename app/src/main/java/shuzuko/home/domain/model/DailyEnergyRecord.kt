package shuzuko.home.domain.model

data class DailyEnergyRecord(
    val date: String,             // Định dạng "yyyy-MM-dd", ví dụ "2026-10-12"
    val dayLabel: String,         // Nhãn thân thiện: "Hôm nay", "Hôm qua", "10/10", v.v.
    val startKwh: Double,         // Chỉ số công tơ lúc bắt đầu ngày (00:00 hoặc lần đọc đầu)
    val endKwh: Double,           // Chỉ số công tơ hiện tại / kết thúc ngày
    val kwhUsed: Double,          // Điện năng tiêu thụ trong ngày = maxOf(0.0, endKwh - startKwh)
    val costVnd: Long = 0L        // Tiền điện ước tính trong ngày (VNĐ)
)
