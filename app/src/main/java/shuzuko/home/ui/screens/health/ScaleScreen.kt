package shuzuko.home.ui.screens.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import java.util.Locale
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

/**
 * Cấu trúc thông tin chi tiết một chỉ số khi bấm vào xem (chuẩn giao diện Mi Home)
 */
data class MetricRangeSegment(
    val label: String,
    val color: Color
)

data class HealthMetricDetail(
    val title: String,
    val valueFormatted: String,
    val unit: String,
    val grading: String,
    val gradingColor: Color,
    val currentValue: Double,
    val minDisplay: Double,
    val maxDisplay: Double,
    val thresholdValues: List<Double>,
    val thresholdLabels: List<String>,
    val segments: List<MetricRangeSegment>,
    val analysisAndSuggestions: String,
    val definitionAndMeaning: String
)

@OptIn(ExperimentalMaterial3Api::class)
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

    // State khi người dùng bấm vào một chỉ số bất kỳ để xem chi tiết
    var selectedMetric by remember { mutableStateOf<HealthMetricDetail?>(null) }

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
            // 1. Header Top Bar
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

            // 2. Hero Weight Display (Cân nặng chính - Không hiển thị BMI ở đây vì đã có trong Điểm thể chất)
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

            // 4. Thẻ Điểm Thể Chất - Đặt trực tiếp dưới Lịch Sử Cân Nặng (100% Tiếng Việt)
            BodyScoreCard(
                data = data,
                onBmiClick = {
                    selectedMetric = buildBmiDetail(data)
                },
                onFatClick = {
                    selectedMetric = buildBodyFatDetail(data)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Bốn chỉ số nhanh tổng quan (100% Tiếng Việt)
            BiometricsQuickCards(
                data = data,
                onWaistHipClick = { selectedMetric = buildWaistHipDetail(data) },
                onBodyAgeClick = { selectedMetric = buildBodyAgeDetail(data) },
                onFatFreeClick = { selectedMetric = buildFatFreeDetail(data) },
                onHeartRateClick = { selectedMetric = buildHeartRateDetail(data) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 6. Biểu đồ Thể Trạng Cơ Thể 2D (100% Tiếng Việt)
            BodyTypeMatrixCard(
                currentType = data.bodyType,
                currentTypeVi = data.bodyTypeVi,
                bmi = data.bmi,
                fatPct = data.bodyFatPercentage,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Thẻ Gợi Ý Kiểm Soát Cân Nặng (100% Tiếng Việt)
            WeightSuggestionsCard(
                data = data,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 1: CƠ & KHỐI LƯỢNG TẾ BÀO ---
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
                    val muscleGrading = if (data.muscleMassKg < 44.9) "Thấp" else if (data.muscleMassKg <= 56.7) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Khối lượng cơ",
                        value = "${data.muscleMassKg}",
                        unit = "kg",
                        status = muscleGrading,
                        icon = Icons.Rounded.FitnessCenter,
                        iconColor = ElectricBlue,
                        onClick = { selectedMetric = buildMuscleDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    val skeletalGrading = if (data.skeletalMuscleMassKg < 24.0) "Thấp" else if (data.skeletalMuscleMassKg <= 32.0) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Khối lượng cơ xương",
                        value = "${data.skeletalMuscleMassKg}",
                        unit = "kg",
                        status = skeletalGrading,
                        icon = Icons.Rounded.Accessibility,
                        iconColor = CyanNeon,
                        onClick = { selectedMetric = buildSkeletalMuscleDetail(data) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cellGrading = if (data.bodyCellMassKg < 28.0) "Thấp" else if (data.bodyCellMassKg <= 36.0) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Khối lượng tế bào",
                        value = "${data.bodyCellMassKg}",
                        unit = "kg",
                        status = cellGrading,
                        icon = Icons.Rounded.Grain,
                        iconColor = Color(0xFF10B981),
                        onClick = { selectedMetric = buildBodyCellDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    val proteinGrading = if (data.proteinPercentage < 16.0) "Thấp" else if (data.proteinPercentage <= 20.0) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Tỷ lệ đạm (Protein)",
                        value = "${data.proteinPercentage}",
                        unit = "%",
                        status = proteinGrading,
                        icon = Icons.Rounded.Restaurant,
                        iconColor = Color(0xFF8B5CF6),
                        onClick = { selectedMetric = buildProteinDetail(data) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 2: LƯỢNG NƯỚC & MỠ CƠ THỂ ---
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
                    val fatGrading = if (data.bodyFatPercentage < 11.0) "Thấp" else if (data.bodyFatPercentage <= 21.0) "Tiêu chuẩn" else "Cao"
                    SensorMetricCard(
                        title = "Tỷ lệ mỡ cơ thể",
                        value = "${data.bodyFatPercentage}",
                        unit = "%",
                        status = fatGrading,
                        icon = Icons.Rounded.PieChart,
                        iconColor = EnergyAmber,
                        onClick = { selectedMetric = buildBodyFatDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    val waterGrading = if (data.bodyWaterPercentage < 55.0) "Thấp" else if (data.bodyWaterPercentage <= 65.0) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Nước toàn cơ thể",
                        value = "${data.bodyWaterPercentage}",
                        unit = "%",
                        status = waterGrading,
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = CyanNeon,
                        onClick = { selectedMetric = buildWaterDetail(data) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val ecwGrading = if (data.extracellularWaterKg < 12.0) "Thấp" else if (data.extracellularWaterKg <= 16.0) "Tiêu chuẩn" else "Cao"
                    SensorMetricCard(
                        title = "Nước ngoài tế bào",
                        value = "${data.extracellularWaterKg}",
                        unit = "L",
                        status = ecwGrading,
                        icon = Icons.Rounded.Opacity,
                        iconColor = CyanAccent,
                        onClick = { selectedMetric = buildEcwDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    val icwGrading = if (data.intracellularWaterKg < 18.0) "Thấp" else if (data.intracellularWaterKg <= 25.0) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Nước trong tế bào",
                        value = "${data.intracellularWaterKg}",
                        unit = "L",
                        status = icwGrading,
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = ElectricBlue,
                        onClick = { selectedMetric = buildIcwDetail(data) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val ecwTbwGrading = if (data.ecwTbwRatio <= 0.39) "Tiêu chuẩn" else "Cần chú ý"
                    SensorMetricCard(
                        title = "Tỷ lệ ECW / TBW",
                        value = "${data.ecwTbwRatio}",
                        unit = "",
                        status = ecwTbwGrading,
                        icon = Icons.Rounded.Speed,
                        iconColor = if (data.ecwTbwRatio <= 0.39) SuccessGreen else EnergyAmber,
                        onClick = { selectedMetric = buildEcwTbwDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    val boneGrading = if (data.boneMineralMassKg < 2.2) "Thấp" else if (data.boneMineralMassKg <= 3.2) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Khoáng chất xương",
                        value = "${data.boneMineralMassKg}",
                        unit = "kg",
                        status = boneGrading,
                        icon = Icons.Rounded.Shield,
                        iconColor = SuccessGreen,
                        onClick = { selectedMetric = buildBoneDetail(data) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 3: SINH TRẮC & CHỈ SỐ CHUYỂN HÓA ---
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
                    val bmrGrading = if (data.bmrKcal < 1200) "Thấp" else if (data.bmrKcal <= 1600) "Tiêu chuẩn" else "Tốt"
                    SensorMetricCard(
                        title = "Trao đổi chất (BMR)",
                        value = "${data.bmrKcal}",
                        unit = "kcal",
                        status = bmrGrading,
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconColor = Color(0xFFFF5252),
                        onClick = { selectedMetric = buildBmrDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    SensorMetricCard(
                        title = "Tuổi trao đổi chất",
                        value = "${data.metabolicAge}",
                        unit = "tuổi",
                        status = "Tốt",
                        icon = Icons.Rounded.Timelapse,
                        iconColor = CyanAccent,
                        onClick = { selectedMetric = buildMetabolicAgeDetail(data) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val visceralGrading = if (data.visceralFatRating <= 4) "Tốt" else if (data.visceralFatRating <= 9) "Tiêu chuẩn" else "Cảnh báo"
                    SensorMetricCard(
                        title = "Mỡ nội tạng",
                        value = "${data.visceralFatRating}",
                        unit = "cấp",
                        status = visceralGrading,
                        icon = Icons.Rounded.Shield,
                        iconColor = if (data.visceralFatRating <= 9) SuccessGreen else EnergyAmber,
                        onClick = { selectedMetric = buildVisceralFatDetail(data) },
                        modifier = Modifier.weight(1f)
                    )

                    SensorMetricCard(
                        title = "Trở kháng cơ thể",
                        value = String.format(Locale.US, "%.0f", data.impedance),
                        unit = "Ω",
                        status = "Ổn định",
                        icon = Icons.Rounded.Bolt,
                        iconColor = CyanNeon,
                        onClick = { selectedMetric = buildImpedanceDetail(data) },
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

        // =========================================================================
        // --- BOTTOM SHEET HIỂN THỊ CHI TIẾT CHỈ SỐ KHI NHẤP VÀO CARD (MI HOME) ---
        // =========================================================================
        if (selectedMetric != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedMetric = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                dragHandle = {
                    BottomSheetDefaults.DragHandle(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                }
            ) {
                MetricDetailContent(
                    detail = selectedMetric!!,
                    onClose = { selectedMetric = null }
                )
            }
        }
    }
}

/**
 * Nội dung hiển thị bên trong BottomSheet chi tiết chỉ số (Khớp 100% hình ảnh Mi Home)
 */
@Composable
private fun MetricDetailContent(
    detail: HealthMetricDetail,
    onClose: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .navigationBarsPadding()
    ) {
        // 1. Header: Giá trị lớn bên trái | Đánh giá bên phải
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = detail.valueFormatted,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        letterSpacing = (-1).sp
                    )
                    if (detail.unit.isNotBlank()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = detail.unit,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detail.title,
                    fontSize = 14.sp,
                    color = textSecondary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = detail.grading,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = detail.gradingColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Đánh giá",
                    fontSize = 14.sp,
                    color = textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dòng so sánh lần đo
        Text(
            text = "Không thay đổi so với lần đo trước",
            fontSize = 13.sp,
            color = textSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Đường kẻ phân cách mỏng
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dividerColor)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 2. Thước đo phân vùng màu sắc (Range Gauge Bar) với con trỏ tam giác ngược ∇
        MetricRangeGauge(
            currentValue = detail.currentValue,
            minDisplay = detail.minDisplay,
            maxDisplay = detail.maxDisplay,
            thresholdValues = detail.thresholdValues,
            thresholdLabels = detail.thresholdLabels,
            segments = detail.segments
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Đường kẻ phân cách
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dividerColor)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Mục Phân tích & Lời khuyên
        Text(
            text = "Phân tích & Lời khuyên",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = detail.analysisAndSuggestions,
            fontSize = 13.5.sp,
            color = textPrimary.copy(alpha = 0.85f),
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 4. Mục Định nghĩa & Ý nghĩa chỉ số
        Text(
            text = "${detail.title} là gì?",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = detail.definitionAndMeaning,
            fontSize = 13.5.sp,
            color = textSecondary,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        // 5. Nút Thu Gọn (Show less)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable { onClose() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Thu gọn",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Thước đo dải màu với con trỏ tam giác ∇ định vị chính xác giá trị đo (Screenshot Mi Home)
 */
@Composable
private fun MetricRangeGauge(
    currentValue: Double,
    minDisplay: Double,
    maxDisplay: Double,
    thresholdValues: List<Double>,
    thresholdLabels: List<String>,
    segments: List<MetricRangeSegment>
) {
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val span = if (maxDisplay > minDisplay) maxDisplay - minDisplay else 1.0
    val pointerFraction = ((currentValue - minDisplay) / span).toFloat().coerceIn(0.04f, 0.96f)

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val totalWidth = maxWidth

            Column(modifier = Modifier.fillMaxWidth()) {
                // Con trỏ tam giác ngược ▼ chỉ xuống vị trí giá trị hiện tại
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    val pointerOffset = totalWidth * pointerFraction - 6.dp
                    Text(
                        text = "▼",
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier.offset(x = pointerOffset.coerceAtLeast(0.dp))
                    )
                }

                // Dải thanh màu chia theo các phân khúc
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    segments.forEach { seg ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(seg.color)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Các mốc số ranh giới dưới thanh thước đo
                if (thresholdLabels.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        thresholdLabels.forEach { label ->
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                color = textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chú thích các vùng màu (Legend)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            segments.forEach { seg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(seg.color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = seg.label,
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
            }
        }
    }
}

/**
 * Thẻ hiển thị Điểm Thể Chất (100% Tiếng Việt)
 */
@Composable
private fun BodyScoreCard(
    data: MijiaScaleData,
    onBmiClick: () -> Unit = {},
    onFatClick: () -> Unit = {},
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
            // Header tiêu đề thuần tiếng Việt
            Text(
                text = "Điểm thể chất",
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
                        text = "điểm",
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

            // Phần dưới: 2 cột (BMI & Tỷ lệ mỡ - Có thể nhấp để xem phân tích chi tiết)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cột trái: BMI
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBmiClick() }
                        .padding(vertical = 2.dp)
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
                                text = "↓${String.format(Locale.US, "%.1f", data.weightChangeDiffKg)}",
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
                            data.bmi < 18.5 -> Pair("Thiếu cân", EnergyAmber)
                            data.bmi < 24.0 -> Pair("Tiêu chuẩn", SuccessGreen)
                            else -> Pair("Thừa cân", ErrorRed)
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

                // Cột phải: Tỷ lệ mỡ cơ thể
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onFatClick() }
                        .padding(vertical = 2.dp)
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
                            text = "Tỷ lệ mỡ ",
                            fontSize = 12.sp,
                            color = textSecondary,
                            maxLines = 1
                        )
                        val (fatText, fatColor) = when {
                            data.bodyFatPercentage < 11.0 -> Pair("Thấp", EnergyAmber)
                            data.bodyFatPercentage <= 21.0 -> Pair("Tiêu chuẩn", SuccessGreen)
                            else -> Pair("Cao", ErrorRed)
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
 * 4 Thẻ chỉ số nhanh: Tỷ lệ eo-hông, Tuổi cơ thể, Khối lượng không mỡ, Nhịp tim (100% Tiếng Việt)
 */
@Composable
private fun BiometricsQuickCards(
    data: MijiaScaleData,
    onWaistHipClick: () -> Unit = {},
    onBodyAgeClick: () -> Unit = {},
    onFatFreeClick: () -> Unit = {},
    onHeartRateClick: () -> Unit = {},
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
            // Card 1: Tỷ lệ eo - hông
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onWaistHipClick() },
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
                        text = "Tỷ lệ eo - hông",
                        fontSize = 11.5.sp,
                        color = textSecondary,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val isOver = data.waistToHipRatio >= 0.9
                    Text(
                        text = if (isOver) "Cao" else "Tiêu chuẩn",
                        fontSize = 11.5.sp,
                        color = if (isOver) EnergyAmber else SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Card 2: Tuổi cơ thể
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onBodyAgeClick() },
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
                            text = "tuổi",
                            fontSize = 12.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tuổi cơ thể",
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
            // Card 3: Khối lượng không mỡ
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onFatFreeClick() },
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
                        text = "Khối lượng nạc",
                        fontSize = 11.5.sp,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tiêu chuẩn",
                        fontSize = 11.5.sp,
                        color = ElectricBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Card 4: Nhịp tim
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onHeartRateClick() },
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
                        text = "Nhịp tim tĩnh",
                        fontSize = 11.5.sp,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Bình thường",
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
 * Biểu đồ 2D Thể trạng cơ thể (100% Tiếng Việt)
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
            // Header tiêu đề & Huy hiệu thể trạng
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Thể trạng cơ thể",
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
                // Trục tung Y (BMI)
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

                // Khung chứa các ô thể trạng 3 hàng x các cột (Thuần Tiếng Việt)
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
                            title = "Cơ bắp VĐV",
                            cellId = "Athletic",
                            activeType = currentType,
                            modifier = Modifier.weight(2.0f)
                        )
                        BodyTypeCell(
                            title = "Thừa cân",
                            cellId = "Overweight_High",
                            activeType = currentType,
                            modifier = Modifier.weight(1.2f)
                        )
                        BodyTypeCell(
                            title = "Béo phì",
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
                        // Cột trái: Cơ bắp ở trên, dưới là Mảnh mai cơ bắp + Thon gọn
                        Column(
                            modifier = Modifier
                                .weight(2.0f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            BodyTypeCell(
                                title = "Cơ bắp",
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
                                    title = "Mảnh mai\ncơ bắp",
                                    cellId = "Slim & muscular",
                                    activeType = currentType,
                                    fontSize = 9.sp,
                                    modifier = Modifier.weight(1.1f)
                                )
                                BodyTypeCell(
                                    title = "Thon gọn",
                                    cellId = "Slim",
                                    activeType = currentType,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }

                        // Cột giữa: Cân đối
                        BodyTypeCell(
                            title = "Cân đối",
                            cellId = "Fit",
                            activeType = currentType,
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        )

                        // Cột phải: Thừa cân
                        BodyTypeCell(
                            title = "Thừa cân",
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
                        // Ô "Mảnh mai" ở góc dưới bên trái (Cam nổi bật)
                        BodyTypeCell(
                            title = "Mảnh mai",
                            cellId = "Lean",
                            activeType = currentType,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1.05f)
                        )
                        // Ô "Thiếu cân" ở giữa
                        BodyTypeCell(
                            title = "Thiếu cân",
                            cellId = "Underweight",
                            activeType = currentType,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(2.15f)
                        )
                        // Ô "Béo tiềm ẩn" ở góc dưới bên phải
                        BodyTypeCell(
                            title = "Béo\ntiềm ẩn",
                            cellId = "Invisibly obese",
                            activeType = currentType,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }

            // Trục hoành X (Tỷ lệ mỡ cơ thể)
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
                    text = "Tỷ lệ mỡ\ncơ thể",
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
 * Thẻ gợi ý kiểm soát cân nặng (100% Tiếng Việt)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gợi ý kiểm soát cân nặng",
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

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                WeightSuggestionRow(
                    icon = Icons.Rounded.MonitorWeight,
                    label = "Cân nặng tiêu chuẩn:",
                    value = "${data.standardWeightKg} kg"
                )

                val weightDiffSign = if (data.weightControlKg >= 0) "+" else ""
                WeightSuggestionRow(
                    icon = Icons.Rounded.ArrowUpward,
                    label = "Kiểm soát cân nặng:",
                    value = "$weightDiffSign${data.weightControlKg} kg"
                )

                WeightSuggestionRow(
                    icon = Icons.Rounded.Grain,
                    label = "Kiểm soát mỡ:",
                    value = data.fatControl
                )

                val muscleDiffSign = if (data.muscleControlKg >= 0) "+" else ""
                WeightSuggestionRow(
                    icon = Icons.Rounded.FitnessCenter,
                    label = "Kiểm soát cơ bắp:",
                    value = "$muscleDiffSign${data.muscleControlKg} kg"
                )
            }
        }
    }
}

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
 * Thẻ hiển thị một chỉ số cảm biến từ Home Assistant - Góc phải hiển thị ĐÁNH GIÁ (Tiêu chuẩn, Thấp, Tốt...)
 */
@Composable
private fun SensorMetricCard(
    title: String,
    value: String,
    unit: String,
    status: String? = null,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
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

                // Góc phải trên: Hiển thị đánh giá thể trạng (Tiêu chuẩn, Thấp, Tốt, Cao...)
                if (!status.isNullOrBlank()) {
                    val statusColor = when (status) {
                        "Tiêu chuẩn", "Đạt chuẩn", "Bình thường" -> SuccessGreen
                        "Tốt" -> Color(0xFF10B981)
                        "Thấp" -> EnergyAmber
                        "Cao", "Cảnh báo", "Cần chú ý" -> ErrorRed
                        "Ổn định" -> CyanNeon
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Text(
                        text = status,
                        fontSize = 11.5.sp,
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

// =========================================================================================
// --- CÁC HÀM XÂY DỰNG CHI TIẾT CHỈ SỐ SỨC KHỎE CHO BOTTOM SHEET ---
// =========================================================================================

private fun buildMuscleDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.muscleMassKg < 44.9) "Thấp" else if (data.muscleMassKg <= 56.7) "Tiêu chuẩn" else "Tốt"
    val gradingColor = if (data.muscleMassKg < 44.9) EnergyAmber else if (data.muscleMassKg <= 56.7) SuccessGreen else Color(0xFF10B981)
    val advice = if (data.muscleMassKg < 44.9) {
        "Khối lượng cơ của bạn hơi thấp. Bạn nên tăng cường các bài tập kháng lực (tập tạ, hít đất, bơi lội) và bổ sung thực phẩm giàu đạm như ức gà, trứng, sữa hạt để kích thích cơ phát triển."
    } else if (data.muscleMassKg <= 56.7) {
        "Khối lượng cơ bắp của bạn nằm trong phạm vi tiêu chuẩn. Hãy tiếp tục duy trì chế độ dinh dưỡng lành mạnh và luyện tập thể thao phù hợp."
    } else {
        "Khối lượng cơ bắp của bạn rất tuyệt vời! Cơ thể săn chắc giúp tăng tốc độ trao đổi chất và duy trì vóc dáng khỏe mạnh."
    }
    return HealthMetricDetail(
        title = "Khối lượng cơ",
        valueFormatted = String.format(Locale.US, "%.1f", data.muscleMassKg),
        unit = "kg",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.muscleMassKg,
        minDisplay = 35.0,
        maxDisplay = 65.0,
        thresholdValues = listOf(44.9, 56.7),
        thresholdLabels = listOf("44.9kg", "56.7kg"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = advice,
        definitionAndMeaning = "Cơ bắp là mô lớn nhất trong cơ thể con người, đóng vai trò rất quan trọng trong việc duy trì nhiệt độ và chuyển động cơ thể, cũng như duy trì nhịp tim và tạo nhiệt lượng. Cơ bắp được chia thành ba loại: cơ xương, cơ trơn và cơ tim, trong đó cơ xương chiếm khoảng 40% trọng lượng cơ thể."
    )
}

private fun buildSkeletalMuscleDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.skeletalMuscleMassKg < 24.0) "Thấp" else if (data.skeletalMuscleMassKg <= 32.0) "Tiêu chuẩn" else "Tốt"
    val gradingColor = if (data.skeletalMuscleMassKg < 24.0) EnergyAmber else SuccessGreen
    val advice = if (data.skeletalMuscleMassKg < 24.0) {
        "Khối lượng cơ xương đang ở mức thấp. Cần bổ sung dinh dưỡng giàu protein và tập luyện thể dục thường xuyên để kích thích phát triển cơ bắp gắn liền với hệ xương."
    } else {
        "Khối lượng cơ xương của bạn đạt chuẩn lý tưởng. Cơ xương khỏe mạnh giúp nâng đỡ khung xương, bảo vệ các khớp và tăng cường khả năng vận động."
    }
    return HealthMetricDetail(
        title = "Khối lượng cơ xương",
        valueFormatted = String.format(Locale.US, "%.1f", data.skeletalMuscleMassKg),
        unit = "kg",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.skeletalMuscleMassKg,
        minDisplay = 18.0,
        maxDisplay = 40.0,
        thresholdValues = listOf(24.0, 32.0),
        thresholdLabels = listOf("24.0kg", "32.0kg"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = advice,
        definitionAndMeaning = "Cơ xương là loại cơ bám vào xương thông qua gân và chịu sự điều khiển có ý thức của hệ thần kinh, chịu trách nhiệm cho mọi cử động và tư thế của cơ thể."
    )
}

private fun buildBodyCellDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.bodyCellMassKg < 28.0) "Thấp" else if (data.bodyCellMassKg <= 36.0) "Tiêu chuẩn" else "Tốt"
    return HealthMetricDetail(
        title = "Khối lượng tế bào",
        valueFormatted = String.format(Locale.US, "%.1f", data.bodyCellMassKg),
        unit = "kg",
        grading = grading,
        gradingColor = if (grading == "Thấp") EnergyAmber else SuccessGreen,
        currentValue = data.bodyCellMassKg,
        minDisplay = 20.0,
        maxDisplay = 45.0,
        thresholdValues = listOf(28.0, 36.0),
        thresholdLabels = listOf("28.0kg", "36.0kg"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Khối lượng tế bào phản ánh các mô hoạt động chuyển hóa chính (cơ, nội tạng, tế bào thần kinh). Chỉ số này đạt chuẩn chứng tỏ các cơ quan đang hoạt động rất tốt.",
        definitionAndMeaning = "Khối lượng tế bào cơ thể (Body Cell Mass - BCM) bao gồm toàn bộ tế bào sống có khả năng chuyển hóa oxy và năng lượng, là chỉ số quan trọng phản ánh tình trạng dinh dưỡng tế bào."
    )
}

private fun buildProteinDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.proteinPercentage < 16.0) "Thấp" else if (data.proteinPercentage <= 20.0) "Tiêu chuẩn" else "Tốt"
    val advice = if (data.proteinPercentage < 16.0) {
        "Tỷ lệ protein trong cơ thể đang thiếu hụt. Hãy bổ sung thêm các loại đậu, ức gà, cá, trứng vào bữa ăn hàng ngày."
    } else {
        "Tỷ lệ đạm trong cơ thể bạn rất tốt, đảm bảo quá trình tái tạo mô và giúp hệ miễn dịch luôn vững vàng."
    }
    return HealthMetricDetail(
        title = "Tỷ lệ đạm (Protein)",
        valueFormatted = String.format(Locale.US, "%.1f", data.proteinPercentage),
        unit = "%",
        grading = grading,
        gradingColor = if (grading == "Thấp") EnergyAmber else SuccessGreen,
        currentValue = data.proteinPercentage,
        minDisplay = 10.0,
        maxDisplay = 25.0,
        thresholdValues = listOf(16.0, 20.0),
        thresholdLabels = listOf("16.0%", "20.0%"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = advice,
        definitionAndMeaning = "Protein là thành phần cấu tạo chính của cơ bắp, cơ quan nội tạng, da và enzyme. Cơ thể cần đủ protein để sửa chữa các mô bị tổn thương và duy trì năng lượng sống."
    )
}

private fun buildBodyFatDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.bodyFatPercentage < 11.0) "Thấp" else if (data.bodyFatPercentage <= 21.0) "Tiêu chuẩn" else "Cao"
    val gradingColor = if (data.bodyFatPercentage < 11.0) EnergyAmber else if (data.bodyFatPercentage <= 21.0) SuccessGreen else ErrorRed
    val advice = if (data.bodyFatPercentage < 11.0) {
        "Tỷ lệ mỡ của bạn thấp dưới mức tiêu chuẩn. Cơ thể cần một lượng mỡ thiết yếu để bảo vệ cơ quan nội tạng, giữ nhiệt và hòa tan các vitamin A, D, E, K."
    } else if (data.bodyFatPercentage <= 21.0) {
        "Tỷ lệ mỡ cơ thể đạt chuẩn hoàn hảo. Vóc dáng săn chắc, cân đối và rất khỏe mạnh."
    } else {
        "Tỷ lệ mỡ đang vượt mức khuyến nghị. Nên tăng cường vận động aerobic (chạy bộ, đạp xe) và hạn chế đường, đồ ngọt."
    }
    return HealthMetricDetail(
        title = "Tỷ lệ mỡ cơ thể",
        valueFormatted = String.format(Locale.US, "%.1f", data.bodyFatPercentage),
        unit = "%",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.bodyFatPercentage,
        minDisplay = 5.0,
        maxDisplay = 30.0,
        thresholdValues = listOf(11.0, 21.0),
        thresholdLabels = listOf("11.0%", "21.0%"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cao", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = advice,
        definitionAndMeaning = "Tỷ lệ mỡ cơ thể là phần trăm trọng lượng mỡ so với toàn bộ trọng lượng cơ thể. Mỡ vừa có vai trò dự trữ năng lượng và bảo vệ cơ thể, nhưng nếu quá nhiều sẽ gây áp lực cho tim mạch."
    )
}

private fun buildWaterDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.bodyWaterPercentage < 55.0) "Thấp" else if (data.bodyWaterPercentage <= 65.0) "Tiêu chuẩn" else "Tốt"
    return HealthMetricDetail(
        title = "Nước toàn cơ thể",
        valueFormatted = String.format(Locale.US, "%.1f", data.bodyWaterPercentage),
        unit = "%",
        grading = grading,
        gradingColor = if (grading == "Thấp") EnergyAmber else SuccessGreen,
        currentValue = data.bodyWaterPercentage,
        minDisplay = 45.0,
        maxDisplay = 75.0,
        thresholdValues = listOf(55.0, 65.0),
        thresholdLabels = listOf("55.0%", "65.0%"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Lượng nước cơ thể đang ở mức rất dồi dào và tối ưu. Uống đủ nước giúp thanh lọc độc tố, cải thiện tuần hoàn máu và giúp làn da căng khỏe.",
        definitionAndMeaning = "Nước chiếm phần lớn trọng lượng cơ thể người, tham gia vào mọi phản ứng sinh hóa, vận chuyển chất dinh dưỡng và đào thải cặn bã chuyển hóa."
    )
}

private fun buildEcwDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.extracellularWaterKg < 12.0) "Thấp" else if (data.extracellularWaterKg <= 16.0) "Tiêu chuẩn" else "Cao"
    return HealthMetricDetail(
        title = "Nước ngoài tế bào",
        valueFormatted = String.format(Locale.US, "%.1f", data.extracellularWaterKg),
        unit = "L",
        grading = grading,
        gradingColor = if (grading == "Tiêu chuẩn") SuccessGreen else EnergyAmber,
        currentValue = data.extracellularWaterKg,
        minDisplay = 8.0,
        maxDisplay = 22.0,
        thresholdValues = listOf(12.0, 16.0),
        thresholdLabels = listOf("12.0L", "16.0L"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cao", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = "Nước ngoài tế bào bao gồm huyết tương máu và dịch kẽ giữa các tế bào. Chỉ số ở mức tiêu chuẩn chứng tỏ bạn không bị tích nước hay phù nề.",
        definitionAndMeaning = "Nước ngoài tế bào (ECW) là phần dịch nằm ngoài màng tế bào, chịu trách nhiệm vận chuyển oxy, dưỡng chất và hormone đến từng tế bào."
    )
}

private fun buildIcwDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.intracellularWaterKg < 18.0) "Thấp" else if (data.intracellularWaterKg <= 25.0) "Tiêu chuẩn" else "Tốt"
    return HealthMetricDetail(
        title = "Nước trong tế bào",
        valueFormatted = String.format(Locale.US, "%.1f", data.intracellularWaterKg),
        unit = "L",
        grading = grading,
        gradingColor = SuccessGreen,
        currentValue = data.intracellularWaterKg,
        minDisplay = 14.0,
        maxDisplay = 30.0,
        thresholdValues = listOf(18.0, 25.0),
        thresholdLabels = listOf("18.0L", "25.0L"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Lượng nước trong tế bào đạt chuẩn cho thấy các tế bào cơ bắp và mô sống đang ngậm đủ nước và tràn đầy sức sống.",
        definitionAndMeaning = "Nước trong tế bào (ICW) chiếm khoảng 2/3 tổng lượng nước cơ thể, là môi trường hòa tan các enzyme cho mọi hoạt động trao đổi chất."
    )
}

private fun buildEcwTbwDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.ecwTbwRatio <= 0.39) "Tiêu chuẩn" else "Cần chú ý"
    return HealthMetricDetail(
        title = "Tỷ lệ ECW / TBW",
        valueFormatted = String.format(Locale.US, "%.2f", data.ecwTbwRatio),
        unit = "",
        grading = grading,
        gradingColor = if (data.ecwTbwRatio <= 0.39) SuccessGreen else EnergyAmber,
        currentValue = data.ecwTbwRatio,
        minDisplay = 0.32,
        maxDisplay = 0.44,
        thresholdValues = listOf(0.36, 0.39),
        thresholdLabels = listOf("0.36", "0.39"),
        segments = listOf(
            MetricRangeSegment("Tốt", Color(0xFF84CC16)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cần chú ý", Color(0xFFF59E0B))
        ),
        analysisAndSuggestions = if (data.ecwTbwRatio <= 0.39) {
            "Tỷ lệ phân bố nước ngoài và trong tế bào ở mức cân bằng sinh học hoàn hảo. Cơ thể bạn lưu thông dịch rất thông suốt."
        } else {
            "Tỷ lệ ECW/TBW hơi cao, có thể là dấu hiệu cơ thể đang giữ nước, ăn nhiều muối hoặc thiếu đạm."
        },
        definitionAndMeaning = "Tỷ lệ ECW/TBW là tỷ lệ vàng trong y học để đánh giá hiện tượng phù nề và cân bằng dịch. Người bình thường khỏe mạnh dao động từ 0.36 đến 0.39."
    )
}

private fun buildBoneDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.boneMineralMassKg < 2.2) "Thấp" else if (data.boneMineralMassKg <= 3.2) "Tiêu chuẩn" else "Tốt"
    return HealthMetricDetail(
        title = "Khoáng chất xương",
        valueFormatted = String.format(Locale.US, "%.1f", data.boneMineralMassKg),
        unit = "kg",
        grading = grading,
        gradingColor = SuccessGreen,
        currentValue = data.boneMineralMassKg,
        minDisplay = 1.5,
        maxDisplay = 4.0,
        thresholdValues = listOf(2.2, 3.2),
        thresholdLabels = listOf("2.2kg", "3.2kg"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Khối lượng khoáng chất xương của bạn đạt chuẩn vững chắc. Hãy tiếp tục duy trì phơi nắng sớm và bổ sung canxi tự nhiên.",
        definitionAndMeaning = "Khoáng chất xương phản ánh khối lượng canxi, phốt pho và các muối khoáng cấu thành khung xương, đóng vai trò ngăn ngừa loãng xương."
    )
}

private fun buildBmrDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.bmrKcal < 1200) "Thấp" else if (data.bmrKcal <= 1600) "Tiêu chuẩn" else "Tốt"
    return HealthMetricDetail(
        title = "Trao đổi chất (BMR)",
        valueFormatted = "${data.bmrKcal}",
        unit = "kcal",
        grading = grading,
        gradingColor = SuccessGreen,
        currentValue = data.bmrKcal.toDouble(),
        minDisplay = 1000.0,
        maxDisplay = 2000.0,
        thresholdValues = listOf(1200.0, 1600.0),
        thresholdLabels = listOf("1200", "1600"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Mức trao đổi chất cơ bản ${data.bmrKcal} kcal/ngày là lượng năng lượng tối thiểu cơ thể đốt cháy khi nghỉ ngơi hoàn toàn chỉ để duy trì nhịp tim, hô hấp và não bộ.",
        definitionAndMeaning = "Tỷ lệ trao đổi chất cơ bản (Basal Metabolic Rate - BMR) là mức năng lượng tối thiểu cần thiết để duy trì sự sống ở trạng thái nghỉ."
    )
}

private fun buildMetabolicAgeDetail(data: MijiaScaleData): HealthMetricDetail {
    return HealthMetricDetail(
        title = "Tuổi trao đổi chất",
        valueFormatted = "${data.metabolicAge}",
        unit = "tuổi",
        grading = "Tốt",
        gradingColor = Color(0xFF10B981),
        currentValue = data.metabolicAge.toDouble(),
        minDisplay = 15.0,
        maxDisplay = 45.0,
        thresholdValues = listOf(20.0, 30.0),
        thresholdLabels = listOf("20 tuổi", "30 tuổi"),
        segments = listOf(
            MetricRangeSegment("Trẻ", Color(0xFF84CC16)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cao", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = "Tuổi chuyển hóa ${data.metabolicAge} tuổi cho thấy tốc độ chuyển hóa năng lượng của bạn rất trẻ trung và sung sức.",
        definitionAndMeaning = "Tuổi trao đổi chất được tính bằng cách so sánh tốc độ BMR của bạn với chỉ số trung bình của các nhóm tuổi trong quần thể."
    )
}

private fun buildVisceralFatDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.visceralFatRating <= 4) "Tốt" else if (data.visceralFatRating <= 9) "Tiêu chuẩn" else "Cảnh báo"
    val gradingColor = if (data.visceralFatRating <= 9) SuccessGreen else ErrorRed
    return HealthMetricDetail(
        title = "Mỡ nội tạng",
        valueFormatted = "${data.visceralFatRating}",
        unit = "cấp",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.visceralFatRating.toDouble(),
        minDisplay = 1.0,
        maxDisplay = 15.0,
        thresholdValues = listOf(4.0, 9.0),
        thresholdLabels = listOf("Cấp 4", "Cấp 9"),
        segments = listOf(
            MetricRangeSegment("Tốt", Color(0xFF84CC16)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cảnh báo", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = "Mỡ nội tạng cấp ${data.visceralFatRating} là mức an toàn tuyệt đối! Các cơ quan tim, gan, thận hoàn toàn không bị lớp mỡ xấu bao bọc chèn ép.",
        definitionAndMeaning = "Mỡ nội tạng là lớp mỡ tích tụ sâu trong khoang bụng bao bọc nội tạng. Mỡ nội tạng dư thừa là thủ phạm gây cao huyết áp và gan nhiễm mỡ."
    )
}

private fun buildImpedanceDetail(data: MijiaScaleData): HealthMetricDetail {
    return HealthMetricDetail(
        title = "Trở kháng cơ thể",
        valueFormatted = String.format(Locale.US, "%.0f", data.impedance),
        unit = "Ω",
        grading = "Ổn định",
        gradingColor = CyanNeon,
        currentValue = data.impedance,
        minDisplay = 300.0,
        maxDisplay = 800.0,
        thresholdValues = listOf(450.0, 650.0),
        thresholdLabels = listOf("450Ω", "650Ω"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Ổn định", Color(0xFF10B981)),
            MetricRangeSegment("Cao", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Trở kháng điện sinh học đo được đạt mức ổn định, các điện cực trên cân thu nhận tín hiệu tiếp xúc hai bàn chân rất chuẩn xác.",
        definitionAndMeaning = "Phương pháp phân tích trở kháng điện sinh học (BIA) sử dụng dòng điện an toàn đi qua cơ thể để phân tích khối lượng nước, cơ và mỡ."
    )
}

private fun buildBmiDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.bmi < 18.5) "Thiếu cân" else if (data.bmi < 24.0) "Tiêu chuẩn" else "Thừa cân"
    val gradingColor = if (data.bmi < 18.5) EnergyAmber else if (data.bmi < 24.0) SuccessGreen else ErrorRed
    val advice = if (data.bmi < 18.5) {
        "Chỉ số BMI của bạn là ${data.bmi}, xếp vào nhóm thể trạng gầy/thiếu cân. Nên ăn đủ bữa, bổ sung calo và protein để đưa cân nặng về mức an toàn."
    } else if (data.bmi < 24.0) {
        "Chỉ số BMI đạt chuẩn hoàn hảo. Vóc dáng cân đối và thể trạng rất tốt."
    } else {
        "Chỉ số BMI hơi cao, nên kiểm soát lượng calo nạp vào hàng ngày và tăng cường vận động."
    }
    return HealthMetricDetail(
        title = "Chỉ số khối cơ thể (BMI)",
        valueFormatted = String.format(Locale.US, "%.1f", data.bmi),
        unit = "",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.bmi,
        minDisplay = 14.0,
        maxDisplay = 32.0,
        thresholdValues = listOf(18.5, 24.0),
        thresholdLabels = listOf("18.5", "24.0"),
        segments = listOf(
            MetricRangeSegment("Thiếu cân", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Thừa cân", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = advice,
        definitionAndMeaning = "Chỉ số BMI (Body Mass Index) là thước đo quốc tế phổ biến để đánh giá mức độ tương quan giữa cân nặng và chiều cao của người trưởng thành."
    )
}

private fun buildWaistHipDetail(data: MijiaScaleData): HealthMetricDetail {
    val isOver = data.waistToHipRatio >= 0.9
    val grading = if (isOver) "Cao" else "Tiêu chuẩn"
    val gradingColor = if (isOver) EnergyAmber else SuccessGreen
    return HealthMetricDetail(
        title = "Tỷ lệ eo - hông",
        valueFormatted = if (data.waistToHipRatio % 1.0 == 0.0) "${data.waistToHipRatio.toInt()}" else "${data.waistToHipRatio}",
        unit = "",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.waistToHipRatio,
        minDisplay = 0.7,
        maxDisplay = 1.2,
        thresholdValues = listOf(0.85, 0.90),
        thresholdLabels = listOf("0.85", "0.90"),
        segments = listOf(
            MetricRangeSegment("Tốt", Color(0xFF84CC16)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cao", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = if (isOver) {
            "Tỷ lệ eo - hông hơi cao (cấp 1.0), cho thấy có xu hướng tích mỡ tập trung tại vùng bụng. Bạn nên kết hợp các bài tập cơ bụng và plank."
        } else {
            "Tỷ lệ phân bố mỡ giữa vùng eo và hông rất lý tưởng và cân đối."
        },
        definitionAndMeaning = "Tỷ lệ eo-hông (Waist-to-Hip Ratio - WHR) là chỉ số quan trọng đo lường mức độ tích tụ mỡ bụng, một yếu tố cảnh báo nguy cơ tim mạch."
    )
}

private fun buildBodyAgeDetail(data: MijiaScaleData): HealthMetricDetail {
    return HealthMetricDetail(
        title = "Tuổi cơ thể",
        valueFormatted = "${data.bodyAgeYears}",
        unit = "tuổi",
        grading = "Trẻ trung",
        gradingColor = SuccessGreen,
        currentValue = data.bodyAgeYears.toDouble(),
        minDisplay = 15.0,
        maxDisplay = 45.0,
        thresholdValues = listOf(20.0, 30.0),
        thresholdLabels = listOf("20 tuổi", "30 tuổi"),
        segments = listOf(
            MetricRangeSegment("Trẻ", Color(0xFF84CC16)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cao", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = "Tuổi sinh học của bạn là ${data.bodyAgeYears} tuổi. Hệ thống cơ bắp và trao đổi chất của bạn đang hoạt động tương đương người trẻ tràn đầy sinh lực.",
        definitionAndMeaning = "Tuổi cơ thể là chỉ số tổng hợp dựa trên BMR, tỷ lệ mỡ và khối lượng cơ để ước tính độ tuổi sinh học thực tế của các cơ quan."
    )
}

private fun buildFatFreeDetail(data: MijiaScaleData): HealthMetricDetail {
    return HealthMetricDetail(
        title = "Khối lượng nạc",
        valueFormatted = String.format(Locale.US, "%.1f", data.fatFreeBodyWeightKg),
        unit = "kg",
        grading = "Tiêu chuẩn",
        gradingColor = SuccessGreen,
        currentValue = data.fatFreeBodyWeightKg,
        minDisplay = 35.0,
        maxDisplay = 65.0,
        thresholdValues = listOf(45.0, 55.0),
        thresholdLabels = listOf("45.0kg", "55.0kg"),
        segments = listOf(
            MetricRangeSegment("Thấp", Color(0xFF0091FF)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Tốt", Color(0xFF84CC16))
        ),
        analysisAndSuggestions = "Trọng lượng không mỡ của bạn đạt ${data.fatFreeBodyWeightKg} kg, bao gồm toàn bộ cơ bắp, xương, nước và các cơ quan không chứa mỡ.",
        definitionAndMeaning = "Khối lượng nạc (Fat-Free Body Weight) là trọng lượng toàn bộ cơ thể sau khi đã trừ đi lượng mỡ."
    )
}

private fun buildHeartRateDetail(data: MijiaScaleData): HealthMetricDetail {
    val grading = if (data.heartRateBpm < 60) "Nhịp chậm" else if (data.heartRateBpm <= 100) "Bình thường" else "Nhịp nhanh"
    val gradingColor = if (data.heartRateBpm in 60..100) SuccessGreen else EnergyAmber
    return HealthMetricDetail(
        title = "Nhịp tim tĩnh",
        valueFormatted = "${data.heartRateBpm}",
        unit = "bpm",
        grading = grading,
        gradingColor = gradingColor,
        currentValue = data.heartRateBpm.toDouble(),
        minDisplay = 40.0,
        maxDisplay = 130.0,
        thresholdValues = listOf(60.0, 100.0),
        thresholdLabels = listOf("60 bpm", "100 bpm"),
        segments = listOf(
            MetricRangeSegment("Nhịp chậm", Color(0xFF0091FF)),
            MetricRangeSegment("Bình thường", Color(0xFF10B981)),
            MetricRangeSegment("Nhịp nhanh", Color(0xFFEF4444))
        ),
        analysisAndSuggestions = "Nhịp tim lúc nghỉ ngơi ${data.heartRateBpm} bpm nằm trong dải bình thường của người trưởng thành khỏe mạnh.",
        definitionAndMeaning = "Nhịp tim tĩnh là số lần tim co bóp trong một phút khi cơ thể ở trạng thái nghỉ ngơi hoàn toàn, là thước đo quan trọng cho sức khỏe tim mạch."
    )
}
