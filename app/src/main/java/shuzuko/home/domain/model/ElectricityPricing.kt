package shuzuko.home.domain.model

enum class ElectricityPricingMode {
    EVN_TIER,  // Biểu giá sinh hoạt EVN 6 bậc lũy tiến + 8% VAT
    FIXED      // Giá điện cố định (ví dụ 3.800 đ/số điện)
}

data class ElectricityPricingConfig(
    val mode: ElectricityPricingMode = ElectricityPricingMode.EVN_TIER,
    val fixedPricePerKwh: Double = 3800.0
) {
    val displayTitle: String
        get() = when (mode) {
            ElectricityPricingMode.EVN_TIER -> "Giá EVN bậc thang"
            ElectricityPricingMode.FIXED -> "${fixedPricePerKwh.toInt()} đ/kWh"
        }

    val displaySubtitle: String
        get() = when (mode) {
            ElectricityPricingMode.EVN_TIER -> "Biểu giá sinh hoạt 6 bậc (+8% VAT)"
            ElectricityPricingMode.FIXED -> "Giá cố định: ${String.format(java.util.Locale.US, "%,d", fixedPricePerKwh.toLong())} đ / số"
        }
}

object ElectricityCalculator {
    /**
     * Tính tiền điện cho một lượng điện năng tiêu thụ (kWh) theo cấu hình giá đã chọn.
     */
    fun calculateCost(kwh: Double, config: ElectricityPricingConfig): Long {
        if (kwh <= 0.0) return 0L
        return when (config.mode) {
            ElectricityPricingMode.FIXED -> {
                Math.round(kwh * config.fixedPricePerKwh)
            }
            ElectricityPricingMode.EVN_TIER -> {
                calculateEvnTierCost(kwh)
            }
        }
    }

    /**
     * Tính tiền điện ngày: nếu là EVN bậc thang, tính theo đơn giá bình quân thực tế của tháng đó.
     */
    fun calculateDailyCost(todayKwh: Double, monthKwh: Double, monthCost: Long, config: ElectricityPricingConfig): Long {
        if (todayKwh <= 0.0) return 0L
        return when (config.mode) {
            ElectricityPricingMode.FIXED -> {
                Math.round(todayKwh * config.fixedPricePerKwh)
            }
            ElectricityPricingMode.EVN_TIER -> {
                if (monthKwh > 0.0 && monthCost > 0L) {
                    val avgRate = monthCost.toDouble() / monthKwh
                    Math.round(todayKwh * avgRate)
                } else {
                    calculateEvnTierCost(todayKwh)
                }
            }
        }
    }

    /**
     * Biểu giá bán lẻ điện sinh hoạt EVN (Quyết định 2699/QĐ-BCT áp dụng từ 11/10/2024):
     * Bậc 1: Cho kWh từ 0 - 50: 1.893 đ/kWh
     * Bậc 2: Cho kWh từ 51 - 100: 1.956 đ/kWh
     * Bậc 3: Cho kWh từ 101 - 200: 2.271 đ/kWh
     * Bậc 4: Cho kWh từ 201 - 300: 2.860 đ/kWh
     * Bậc 5: Cho kWh từ 301 - 400: 3.197 đ/kWh
     * Bậc 6: Cho kWh từ 401 trở lên: 3.302 đ/kWh
     * Thuế GTGT (VAT): 8%
     */
    fun calculateEvnTierCost(kwh: Double): Long {
        if (kwh <= 0.0) return 0L
        var remaining = kwh
        var total = 0.0

        // Bậc 1: 0 - 50 kWh
        val b1 = minOf(remaining, 50.0)
        total += b1 * 1893.0
        remaining -= b1

        // Bậc 2: 51 - 100 kWh
        if (remaining > 0.0) {
            val b2 = minOf(remaining, 50.0)
            total += b2 * 1956.0
            remaining -= b2
        }

        // Bậc 3: 101 - 200 kWh
        if (remaining > 0.0) {
            val b3 = minOf(remaining, 100.0)
            total += b3 * 2271.0
            remaining -= b3
        }

        // Bậc 4: 201 - 300 kWh
        if (remaining > 0.0) {
            val b4 = minOf(remaining, 100.0)
            total += b4 * 2860.0
            remaining -= b4
        }

        // Bậc 5: 301 - 400 kWh
        if (remaining > 0.0) {
            val b5 = minOf(remaining, 100.0)
            total += b5 * 3197.0
            remaining -= b5
        }

        // Bậc 6: 401 kWh trở lên
        if (remaining > 0.0) {
            total += remaining * 3302.0
        }

        // Thuế VAT 8%
        val withVat = total * 1.08
        return Math.round(withVat)
    }
}
