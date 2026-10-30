package shuzuko.home.ui.screens.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.domain.model.ScaleWeightRecord
import shuzuko.home.ui.components.HeaderSyncButton
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

@Composable
fun ScaleScreen(
    onNavigateBack: () -> Unit = {}
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()

    val scaleData by haRepo.scaleDataFlow.collectAsState()
    var isSyncing by remember { mutableStateOf(false) }

    val data = scaleData ?: MijiaScaleData()
    val scrollState = rememberScrollState()

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
        ) {
            // 1. Header Top Bar (Đồng bộ kiểu dáng và vị trí với Điện Năng & Thiết Bị)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cân Mijia S400",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SuccessGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Đã đồng bộ từ Home Assistant",
                            fontSize = 12.sp,
                            color = textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                HeaderSyncButton(
                    isSyncing = isSyncing,
                    onSync = {
                        scope.launch {
                            isSyncing = true
                            haRepo.syncAll()
                            isSyncing = false
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Hero Weight Display (Cân nặng chính)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    val intPart = data.weightKg.toInt()
                    val decPart = ((data.weightKg - intPart) * 10).toInt()

                    Text(
                        text = "$intPart",
                        fontSize = 68.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        letterSpacing = (-2).sp
                    )
                    Text(
                        text = ".$decPart",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "kg",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Thời gian đo gần nhất
                Text(
                    text = "Lần đo gần nhất: ${data.formattedMeasuredTime}",
                    fontSize = 13.sp,
                    color = textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Badge phân loại BMI chuẩn y tế
                val (bmiStatusText, bmiBadgeColor) = when {
                    data.bmi < 18.5 -> Pair("Thiếu cân", EnergyAmber)
                    data.bmi < 24.0 -> Pair("Thể trạng chuẩn", SuccessGreen)
                    else -> Pair("Thừa cân", ErrorRed)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bmiBadgeColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, bmiBadgeColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "$bmiStatusText • BMI ${data.bmi}",
                        color = bmiBadgeColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. Biểu đồ diễn biến cân nặng gần nhất
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lịch sử cân nặng",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = "7 lần đo gần nhất",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    WeightTrendChart(
                        records = data.trendHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        data.trendHistory.forEach { rec ->
                            Text(
                                text = rec.dateLabel,
                                fontSize = 11.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 4. Mục: Thành phần cơ thể (Body Composition Sensors từ Home Assistant)
            Text(
                text = "Thành phần cơ thể",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                modifier = Modifier.padding(start = 2.dp, bottom = 12.dp)
            )

            // Lưới 2 cột cho các chỉ số thành phần cơ thể
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Chỉ số BMI",
                        value = "${data.bmi}",
                        unit = "",
                        status = if (data.bmi < 18.5) "Thấp" else if (data.bmi < 24.0) "Chuẩn" else "Cao",
                        icon = Icons.Rounded.MonitorWeight,
                        iconColor = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Tỷ lệ mỡ",
                        value = "${data.bodyFatPercentage}",
                        unit = "%",
                        status = if (data.bodyFatPercentage < 10.0) "Thấp" else if (data.bodyFatPercentage < 22.0) "Chuẩn" else "Cao",
                        icon = Icons.Rounded.PieChart,
                        iconColor = EnergyAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Khối lượng cơ",
                        value = "${data.muscleMassKg}",
                        unit = "kg",
                        status = "Chuẩn",
                        icon = Icons.Rounded.FitnessCenter,
                        iconColor = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Khối lượng mỡ",
                        value = "${data.fatMassKg}",
                        unit = "kg",
                        status = "Chuẩn",
                        icon = Icons.Rounded.MonitorWeight,
                        iconColor = EnergyAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Nước trong cơ thể",
                        value = "${data.bodyWaterPercentage}",
                        unit = "%",
                        subtitle = "${data.bodyWaterMassKg} kg",
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = CyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Khối lượng đạm",
                        value = "${data.proteinMassKg}",
                        unit = "kg",
                        subtitle = "${data.proteinPercentage}%",
                        icon = Icons.Rounded.Restaurant,
                        iconColor = Color(0xFF8B5CF6),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Khoáng chất xương",
                        value = "${data.boneMineralMassKg}",
                        unit = "kg",
                        status = "Bình thường",
                        icon = Icons.Rounded.Shield,
                        iconColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Trọng lượng không mỡ",
                        value = "${data.fatFreeBodyWeightKg}",
                        unit = "kg",
                        status = "Chuẩn",
                        icon = Icons.Rounded.Accessibility,
                        iconColor = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Mục: Chỉ số sinh trắc & Vận hành (Biometrics & Diagnostics Sensors từ Home Assistant)
            Text(
                text = "Chỉ số sinh trắc & Vận hành",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                modifier = Modifier.padding(start = 2.dp, bottom = 12.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Mỡ nội tạng",
                        value = "${data.visceralFatRating}",
                        unit = "cấp",
                        status = if (data.visceralFatRating <= 9) "Tốt" else "Cảnh báo",
                        icon = Icons.Rounded.Shield,
                        iconColor = if (data.visceralFatRating <= 9) SuccessGreen else EnergyAmber,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Trao đổi chất (BMR)",
                        value = "${data.bmrKcal}",
                        unit = "kcal",
                        status = "Bình thường",
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconColor = Color(0xFFFF5252),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Nhịp tim tĩnh",
                        value = "${data.heartRateBpm}",
                        unit = "bpm",
                        status = "Bình thường",
                        icon = Icons.Rounded.Favorite,
                        iconColor = Color(0xFFFF2D55),
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Trở kháng cơ thể",
                        value = String.format(java.util.Locale.US, "%.0f", data.impedance),
                        unit = "Ω",
                        status = "Bình thường",
                        icon = Icons.Rounded.Bolt,
                        iconColor = CyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Nguồn dữ liệu ghi chú
            Text(
                text = "Dữ liệu được cập nhật từ cảm biến Home Assistant • Cân Mijia S400",
                fontSize = 11.5.sp,
                color = textSecondary.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Khoảng trống dưới cùng tránh bị che bởi Floating Navigation Dock
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

/**
 * Thẻ hiển thị một chỉ số cảm biến từ Home Assistant
 */
@Composable
private fun SensorMetricCard(
    title: String,
    value: String,
    unit: String,
    status: String? = null,
    subtitle: String? = null,
    icon: ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (!status.isNullOrBlank()) {
                    val statusColor = when (status) {
                        "Tốt", "Chuẩn", "Bình thường" -> SuccessGreen
                        "Thấp", "Cảnh báo" -> EnergyAmber
                        "Cao" -> ErrorRed
                        else -> CyanAccent
                    }
                    Text(
                        text = status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                } else if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                fontSize = 12.sp,
                color = textSecondary,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = value,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                if (unit.isNotBlank()) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = unit,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Biểu đồ vẽ xu hướng cân nặng
 */
@Composable
private fun WeightTrendChart(
    records: List<ScaleWeightRecord>,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val minW = (records.minOfOrNull { it.weightKg } ?: 50.0) - 1.0
        val maxW = (records.maxOfOrNull { it.weightKg } ?: 54.0) + 1.0
        val range = if (maxW > minW) maxW - minW else 1.0

        val stepX = w / (records.size - 1)
        val points = records.mapIndexed { index, rec ->
            val x = index * stepX
            val y = (h - ((rec.weightKg - minW) / range * h)).toFloat().coerceIn(10f, h - 10f)
            Offset(x, y)
        }

        // Đường kẻ ngang mờ
        for (i in 0..3) {
            val y = h * (i / 3f)
            drawLine(
                color = Color(0xFF1E2838),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Vùng đổ bóng gradient dưới đường cong
        val fillPath = Path().apply {
            moveTo(points.first().x, h)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(CyanNeon.copy(alpha = 0.25f), Color.Transparent)
            )
        )

        // Đường cong mượt mà
        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val controlX = (p0.x + p1.x) / 2f
                cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
            }
        }
        drawPath(
            path = strokePath,
            color = CyanNeon,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Điểm sáng nổi bật ở lần đo cuối cùng
        val lastPoint = points.last()
        drawCircle(
            color = CyanNeon.copy(alpha = 0.35f),
            radius = 11.dp.toPx(),
            center = lastPoint
        )
        drawCircle(
            color = Color.White,
            radius = 4.5f.dp.toPx(),
            center = lastPoint
        )
    }
}
