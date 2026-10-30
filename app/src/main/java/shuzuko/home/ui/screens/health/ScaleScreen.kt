package shuzuko.home.ui.screens.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timelapse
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
import androidx.compose.ui.unit.TextUnit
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

                // Nhãn trạng thái cân nặng & BMI
                val (bmiStatusText, bmiBadgeColor) = when {
                    data.bmi < 18.5 -> Pair("Thiếu cân (Under)", EnergyAmber)
                    data.bmi < 24.0 -> Pair("Chuẩn (Normal)", SuccessGreen)
                    else -> Pair("Thừa cân (Over)", ErrorRed)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bmiBadgeColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, bmiBadgeColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "BMI ${data.bmi} • $bmiStatusText",
                        color = bmiBadgeColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Thẻ Điểm Thể Chất (Body score card) - Đặt trực tiếp dưới Lịch Sử Cân Nặng (Theo thiết kế Mi Home)
            BodyScoreCard(
                data = data,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Bốn chỉ số nhanh tổng quan (Estimated waist-to-hip, Body age, Fat-free mass, Heart rate)
            BiometricsQuickCards(
                data = data,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 6. Biểu đồ Thể Trạng Cơ Thể (Body Type Matrix 2D Grid) - Mi Home Style
            BodyTypeMatrixCard(
                currentType = data.bodyType,
                currentTypeVi = data.bodyTypeVi,
                bmi = data.bmi,
                fatPct = data.bodyFatPercentage,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Thẻ Gợi Ý Cân Nặng (Weight Suggestions Card) - Mi Home Style
            WeightSuggestionsCard(
                data = data,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 1: CƠ & KHỐI LƯỢNG TẾ BÀO (MUSCLES & CELLULAR MASS) ---
            // =========================================================================
            Text(
                text = "Cơ bắp & Khối lượng tế bào",
                fontSize = 16.sp,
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
                        title = "Khối lượng cơ",
                        value = "${data.muscleMassKg}",
                        unit = "kg",
                        status = "Muscle Mass",
                        icon = Icons.Rounded.FitnessCenter,
                        iconColor = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Khối lượng cơ xương",
                        value = "${data.skeletalMuscleMassKg}",
                        unit = "kg",
                        status = "Skeletal Muscle",
                        icon = Icons.Rounded.Accessibility,
                        iconColor = CyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Khối lượng tế bào",
                        value = "${data.bodyCellMassKg}",
                        unit = "kg",
                        status = "Body Cell Mass",
                        icon = Icons.Rounded.Grain,
                        iconColor = Color(0xFF10B981),
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Tỷ lệ đạm (Protein)",
                        value = "${data.proteinPercentage}",
                        unit = "%",
                        status = "Protein",
                        icon = Icons.Rounded.Restaurant,
                        iconColor = Color(0xFF8B5CF6),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 2: LƯỢNG NƯỚC & MỠ CƠ THỂ (HYDRATION & BODY FAT) ---
            // =========================================================================
            Text(
                text = "Lượng nước & Mỡ cơ thể",
                fontSize = 16.sp,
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
                        title = "Tỷ lệ mỡ cơ thể",
                        value = "${data.bodyFatPercentage}",
                        unit = "%",
                        status = "Body Fat",
                        icon = Icons.Rounded.PieChart,
                        iconColor = EnergyAmber,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Nước toàn cơ thể",
                        value = "${data.bodyWaterPercentage}",
                        unit = "%",
                        status = "TBW",
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = CyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Nước ngoài tế bào",
                        value = "${data.extracellularWaterKg}",
                        unit = "L",
                        status = "ECW",
                        icon = Icons.Rounded.Opacity,
                        iconColor = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Nước trong tế bào",
                        value = "${data.intracellularWaterKg}",
                        unit = "L",
                        status = "ICW",
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorMetricCard(
                        title = "Tỷ lệ ECW / TBW",
                        value = "${data.ecwTbwRatio}",
                        unit = "",
                        status = if (data.ecwTbwRatio in 0.36..0.40) "Chuẩn" else "Cần theo dõi",
                        icon = Icons.Rounded.Speed,
                        iconColor = if (data.ecwTbwRatio in 0.36..0.40) SuccessGreen else EnergyAmber,
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Khoáng chất xương",
                        value = "${data.boneMineralMassKg}",
                        unit = "kg",
                        status = "Bone Mass",
                        icon = Icons.Rounded.Shield,
                        iconColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 3: SINH TRẮC & CHỈ SỐ CHUYỂN HÓA (BIOMETRICS & METABOLISM) ---
            // =========================================================================
            Text(
                text = "Sinh trắc & Chỉ số chuyển hóa",
                fontSize = 16.sp,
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
                        title = "Trao đổi chất (BMR)",
                        value = "${data.bmrKcal}",
                        unit = "kcal",
                        status = "BMR",
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconColor = Color(0xFFFF5252),
                        modifier = Modifier.weight(1f)
                    )
                    SensorMetricCard(
                        title = "Tuổi trao đổi chất",
                        value = "${data.metabolicAge}",
                        unit = "tuổi",
                        status = "Metabolic Age",
                        icon = Icons.Rounded.Timelapse,
                        iconColor = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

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
                        title = "Trở kháng cơ thể",
                        value = String.format(java.util.Locale.US, "%.0f", data.impedance),
                        unit = "Ω",
                        status = "Impedance",
                        icon = Icons.Rounded.Bolt,
                        iconColor = CyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Nguồn dữ liệu ghi chú
            Text(
                text = "Dữ liệu được cập nhật trực tiếp từ cảm biến Home Assistant • Cân Mijia S400",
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
 * Thẻ hiển thị Điểm Thể Chất (Body score card) theo thiết kế Mi Home (Screenshot 2)
 */
@Composable
private fun BodyScoreCard(
    data: MijiaScaleData,
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header tiêu đề nhỏ
            Text(
                text = "Body score",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Phần trên: Điểm số & Lời khuyên dinh dưỡng
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Điểm số bên trái
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(end = 14.dp)
                ) {
                    Text(
                        text = "${data.bodyScore}",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        letterSpacing = (-1).sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "points",
                        fontSize = 13.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Đoạn text khuyên nhủ bên phải
                Text(
                    text = data.bodyScoreAdvice,
                    fontSize = 13.sp,
                    color = textPrimary.copy(alpha = 0.9f),
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Đường kẻ ngang mỏng
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Phần dưới: 2 cột (BMI & Tỷ lệ mỡ)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cột trái: BMI
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${data.bmi}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        if (data.weightChangeDiffKg != 0.0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "↓${String.format(java.util.Locale.US, "%.1f", data.weightChangeDiffKg)}",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "BMI ",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                        val (bmiText, bmiColor) = when {
                            data.bmi < 18.5 -> Pair("Under", EnergyAmber)
                            data.bmi < 24.0 -> Pair("Normal", SuccessGreen)
                            else -> Pair("Over", ErrorRed)
                        }
                        Text(
                            text = bmiText,
                            fontSize = 12.sp,
                            color = bmiColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Đường ngăn cách dọc giữa 2 cột
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(1.dp)
                        .height(36.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                )

                // Cột phải: Body fat percentage
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${data.bodyFatPercentage}%",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Body fat percentage ",
                            fontSize = 12.sp,
                            color = textSecondary,
                            maxLines = 1
                        )
                        val (fatText, fatColor) = when {
                            data.bodyFatPercentage < 10.0 -> Pair("Under", EnergyAmber)
                            data.bodyFatPercentage <= 20.0 -> Pair("Normal", SuccessGreen)
                            else -> Pair("Over", ErrorRed)
                        }
                        Text(
                            text = fatText,
                            fontSize = 12.sp,
                            color = fatColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * 4 Thẻ chỉ số nhanh: Tỷ lệ eo-hông, Tuổi cơ thể, Khối lượng không mỡ, Nhịp tim (Screenshot 1 top)
 */
@Composable
private fun BiometricsQuickCards(
    data: MijiaScaleData,
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Estimated waist-to-hip ratio
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (data.waistToHipRatio % 1.0 == 0.0) "${data.waistToHipRatio.toInt()}" else "${data.waistToHipRatio}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Estimated waist-to-hip ratio",
                        fontSize = 11.5.sp,
                        color = textSecondary,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val isOver = data.waistToHipRatio >= 0.9
                    Text(
                        text = if (isOver) "Over" else "Normal",
                        fontSize = 11.5.sp,
                        color = if (isOver) EnergyAmber else SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Card 2: Body age
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${data.bodyAgeYears}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "years old",
                            fontSize = 12.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Body age",
                        fontSize = 11.5.sp,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sinh trắc",
                        fontSize = 11.5.sp,
                        color = CyanAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 3: Fat-free body weight
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${data.fatFreeBodyWeightKg}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "kg",
                            fontSize = 12.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Fat-free body weight",
                        fontSize = 11.5.sp,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Trọng lượng nạc",
                        fontSize = 11.5.sp,
                        color = ElectricBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Card 4: Heart rate
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${data.heartRateBpm}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "bpm",
                            fontSize = 12.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Heart rate",
                        fontSize = 11.5.sp,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Normal",
                        fontSize = 11.5.sp,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Biểu đồ 2D Thể trạng cơ thể (Body type matrix) - Thiết kế chính xác theo Xiaomi Mi Home (Screenshot 1)
 */
@Composable
private fun BodyTypeMatrixCard(
    currentType: String,
    currentTypeVi: String,
    bmi: Double,
    fatPct: Double,
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header tiêu đề & icon Info (i)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Body type",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFF6E00).copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF6E00).copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = currentTypeVi,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF6E00),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Toàn bộ vùng lưới 2D với trục tọa độ
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                // Trục tung Y (BMI Ticks)
                Column(
                    modifier = Modifier
                        .width(36.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "▲",
                        fontSize = 8.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(30.dp))
                    Text(
                        text = "24.0",
                        fontSize = 10.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(56.dp))
                    Text(
                        text = "18.5",
                        fontSize = 10.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "BMI",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary,
                        modifier = Modifier.padding(end = 4.dp, bottom = 2.dp)
                    )
                }

                // Đường phân cách trục Y
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(axisColor)
                )

                // Khung chứa các ô thể trạng 3 hàng x các cột
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Hàng trên (BMI >= 24.0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.0f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BodyTypeCell(
                            title = "Athletic",
                            cellId = "Athletic",
                            activeType = currentType,
                            modifier = Modifier.weight(2.0f)
                        )
                        BodyTypeCell(
                            title = "Overweight",
                            cellId = "Overweight_High",
                            activeType = currentType,
                            modifier = Modifier.weight(1.2f)
                        )
                        BodyTypeCell(
                            title = "Obese",
                            cellId = "Obese",
                            activeType = currentType,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    // Hàng giữa (BMI 18.5 .. 24.0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.6f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Cột trái hàng giữa: Muscular ở trên, dưới là Slim & muscular + Slim
                        Column(
                            modifier = Modifier
                                .weight(2.0f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            BodyTypeCell(
                                title = "Muscular",
                                cellId = "Muscular",
                                activeType = currentType,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                BodyTypeCell(
                                    title = "Slim &\nmuscular",
                                    cellId = "Slim & muscular",
                                    activeType = currentType,
                                    fontSize = 9.sp,
                                    modifier = Modifier.weight(1.1f)
                                )
                                BodyTypeCell(
                                    title = "Slim",
                                    cellId = "Slim",
                                    activeType = currentType,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }

                        // Cột giữa hàng giữa: Fit (Cao trải dọc hàng giữa)
                        BodyTypeCell(
                            title = "Fit",
                            cellId = "Fit",
                            activeType = currentType,
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        )

                        // Cột phải hàng giữa: Overweight
                        BodyTypeCell(
                            title = "Overweight",
                            cellId = "Overweight",
                            activeType = currentType,
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        )
                    }

                    // Hàng dưới (BMI < 18.5)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Ô "Lean" ở góc dưới bên trái (Khớp với vị trí cam nổi bật của user trong screenshot 1!)
                        BodyTypeCell(
                            title = "Lean",
                            cellId = "Lean",
                            activeType = currentType,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1.05f)
                        )
                        // Ô "Underweight" ở giữa hàng dưới
                        BodyTypeCell(
                            title = "Underweight",
                            cellId = "Underweight",
                            activeType = currentType,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(2.15f)
                        )
                        // Ô "Invisibly obese" ở góc dưới bên phải
                        BodyTypeCell(
                            title = "Invisibly\nobese",
                            cellId = "Invisibly obese",
                            activeType = currentType,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }

            // Trục hoành X (Body fat percentage Ticks)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(axisColor)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Body fat\npercentage",
                    fontSize = 9.sp,
                    color = textSecondary,
                    lineHeight = 11.sp,
                    modifier = Modifier.width(64.dp)
                )
                Spacer(modifier = Modifier.weight(0.45f))
                Text(
                    text = "10%",
                    fontSize = 10.sp,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "20%",
                    fontSize = 10.sp,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.weight(0.4f))
            }
        }
    }
}

/**
 * Một ô trong ma trận Thể trạng cơ thể
 */
@Composable
private fun BodyTypeCell(
    title: String,
    cellId: String,
    activeType: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 11.sp
) {
    val isNormalizedLean = (activeType.equals("Lean", ignoreCase = true) || activeType.contains("skinny", ignoreCase = true)) && cellId == "Lean"
    val isDirectMatch = activeType.equals(cellId, ignoreCase = true)
    val isActive = isNormalizedLean || isDirectMatch

    val activeBg = Color(0xFFFF6E00) // Màu cam Xiaomi Mi Home chính xác
    val inactiveBg = Color(0xFF262933)
    val inactiveBorder = Color(0xFF1C1E26)
    val textPrimary = MaterialTheme.colorScheme.onBackground

    val bg = if (isActive) activeBg else inactiveBg
    val textColor = if (isActive) Color.White else textPrimary.copy(alpha = 0.55f)
    val fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium
    val borderColor = if (isActive) Color(0xFFFF8A22) else inactiveBorder

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(0.8.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = textColor,
            textAlign = TextAlign.Center,
            lineHeight = (fontSize.value + 3).sp,
            maxLines = 2
        )
    }
}

/**
 * Thẻ gợi ý kiểm soát cân nặng (Weight suggestions) - Theo thiết kế Xiaomi Mi Home (Screenshot 1)
 */
@Composable
private fun WeightSuggestionsCard(
    data: MijiaScaleData,
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header tiêu đề & icon Info (i)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weight suggestions",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4 dòng gợi ý kiểm soát
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // 1. Standard weight
                WeightSuggestionRow(
                    icon = Icons.Rounded.MonitorWeight,
                    label = "Standard weight:",
                    value = "${data.standardWeightKg} kg"
                )

                // 2. Weight control
                val weightDiffSign = if (data.weightControlKg >= 0) "+" else ""
                WeightSuggestionRow(
                    icon = Icons.Rounded.ArrowUpward,
                    label = "Weight control:",
                    value = "$weightDiffSign${data.weightControlKg} kg"
                )

                // 3. Fat control
                WeightSuggestionRow(
                    icon = Icons.Rounded.Grain,
                    label = "Fat control:",
                    value = data.fatControl
                )

                // 4. Muscle control
                val muscleDiffSign = if (data.muscleControlKg >= 0) "+" else ""
                WeightSuggestionRow(
                    icon = Icons.Rounded.FitnessCenter,
                    label = "Muscle control:",
                    value = "$muscleDiffSign${data.muscleControlKg} kg"
                )
            }
        }
    }
}

/**
 * Một dòng chỉ mục trong Thẻ Gợi Ý Cân Nặng
 */
@Composable
private fun WeightSuggestionRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val iconBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = label,
            fontSize = 14.sp,
            color = textSecondary,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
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
                        "Thấp", "Cảnh báo", "Cần theo dõi" -> EnergyAmber
                        "Cao" -> ErrorRed
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Text(
                        text = status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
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
                    fontSize = 19.sp,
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
