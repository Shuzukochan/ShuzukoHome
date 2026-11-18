package shuzuko.home.ui.screens.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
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
    val definitionAndMeaning: String,
    val diffFromPrevious: Double? = null,
    val diffText: String? = null
)

private fun computeMetricDiff(
    currentVal: Double,
    prevVal: Double?,
    unit: String = "",
    decimals: Int = 1
): Pair<Double?, String?> {
    if (prevVal == null || prevVal <= 0.0) return Pair(null, null)
    val diff = currentVal - prevVal
    val factor = Math.pow(10.0, decimals.toDouble())
    val roundedDiff = Math.round(diff * factor) / factor
    val absFormatted = String.format(Locale.US, "%.${decimals}f", Math.abs(roundedDiff))
    val unitSuffix = if (unit.isNotBlank()) " $unit" else ""
    val text = when {
        roundedDiff > 0.0001 -> "↑ Tăng $absFormatted$unitSuffix so với lần đo trước"
        roundedDiff < -0.0001 -> "↓ Giảm $absFormatted$unitSuffix so với lần đo trước"
        else -> "Không thay đổi so với lần đo trước"
    }
    return Pair(roundedDiff, text)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScaleScreen(
    onNavigateBack: () -> Unit = {}
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()

    val scaleData by haRepo.scaleDataFlow.collectAsState()
    var isSyncing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (scaleData == null) {
            haRepo.syncAll()
        }
    }

    if (scaleData == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F1117)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFFFF6E00),
                    modifier = Modifier.size(42.dp),
                    strokeWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Đang đồng bộ dữ liệu cân từ Home Assistant...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    val data = scaleData!!
    val scrollState = rememberScrollState()

    // State khi người dùng bấm vào một chỉ số bất kỳ để xem Bottom Sheet chi tiết
    var selectedMetric by remember { mutableStateOf<HealthMetricDetail?>(null) }

    // State khi người dùng bấm chọn một điểm mốc trong lịch sử cân nặng để xem lại dữ liệu cũ
    var selectedRecordIndex by remember { mutableStateOf<Int?>(null) }

    // State hiển thị BottomSheet xem toàn bộ lịch sử cân nặng từ Home Assistant
    var showAllHistorySheet by remember { mutableStateOf(false) }

    // State hiển thị BottomSheet giải thích Thể trạng cơ thể
    var showBodyTypeInfoSheet by remember { mutableStateOf(false) }

    // State hiển thị BottomSheet giải thích Gợi ý kiểm soát cân nặng
    var showWeightSuggestionsInfoSheet by remember { mutableStateOf(false) }

    // Dữ liệu được tính toán hiển thị: Khi chọn 1 điểm lịch sử, toàn bộ màn hình sẽ phản ánh phiên đo đó!
    val displayedData = remember(data, selectedRecordIndex) {
        val selIdx = selectedRecordIndex
        if (selIdx != null && selIdx in data.trendHistory.indices) {
            if (selIdx == data.trendHistory.lastIndex) {
                // Điểm mới nhất luôn phản ánh 100% dữ liệu cảm biến live từ Home Assistant
                data
            } else {
                val rec = data.trendHistory[selIdx]
                val rawBmi = if (rec.bmi > 0.0) rec.bmi else (rec.weightKg / (1.69 * 1.69))
                val calcBmi = Math.round(rawBmi * 10.0) / 10.0
                val stdWeight = if (data.standardWeightKg > 0.0) data.standardWeightKg else 62.3
                val weightDiff = Math.round((stdWeight - rec.weightKg) * 10.0) / 10.0
                val status = if (calcBmi < 18.5) "Thiếu cân" else if (calcBmi < 24.0) "Bình thường" else "Thừa cân"
                val statusEn = if (calcBmi < 18.5) "Under" else if (calcBmi < 24.0) "Standard" else "Overweight"
                val (normType, normTypeVi) = shuzuko.home.domain.model.normalizeBodyType(
                    if (rec.bodyTypeVi.isNotBlank()) rec.bodyTypeVi else data.bodyType,
                    calcBmi,
                    if (rec.bodyFatPercentage > 0.0) rec.bodyFatPercentage else data.bodyFatPercentage
                )

                data.copy(
                    weightKg = Math.round(rec.weightKg * 10.0) / 10.0,
                    lastMeasuredTime = if (rec.fullTime.isNotBlank()) rec.fullTime else "${rec.dateLabel}/2026 08:00",
                    weightStatus = status,
                    weightStatusEn = statusEn,
                    bmi = calcBmi,
                    bodyFatPercentage = Math.round((if (rec.bodyFatPercentage > 0.0) rec.bodyFatPercentage else data.bodyFatPercentage) * 10.0) / 10.0,
                    muscleMassKg = Math.round((if (rec.muscleMassKg > 0.0) rec.muscleMassKg else data.muscleMassKg) * 10.0) / 10.0,
                    bodyScore = if (rec.bodyScore > 0) rec.bodyScore else data.bodyScore,
                    bodyWaterPercentage = Math.round((if (rec.bodyWaterPercentage > 0.0) rec.bodyWaterPercentage else data.bodyWaterPercentage) * 10.0) / 10.0,
                    visceralFatRating = if (rec.visceralFatRating > 0) rec.visceralFatRating else data.visceralFatRating,
                    metabolicAge = if (rec.metabolicAge > 0) rec.metabolicAge else data.metabolicAge,
                    skeletalMuscleMassKg = Math.round((if (rec.skeletalMuscleMassKg > 0.0) rec.skeletalMuscleMassKg else data.skeletalMuscleMassKg) * 10.0) / 10.0,
                    bodyCellMassKg = Math.round((if (rec.bodyCellMassKg > 0.0) rec.bodyCellMassKg else data.bodyCellMassKg) * 100.0) / 100.0,
                    boneMineralMassKg = Math.round((if (rec.boneMineralMassKg > 0.0) rec.boneMineralMassKg else data.boneMineralMassKg) * 10.0) / 10.0,
                    proteinPercentage = Math.round((if (rec.proteinPercentage > 0.0) rec.proteinPercentage else data.proteinPercentage) * 10.0) / 10.0,
                    fatFreeBodyWeightKg = Math.round((if (rec.fatFreeBodyWeightKg > 0.0) rec.fatFreeBodyWeightKg else data.fatFreeBodyWeightKg) * 10.0) / 10.0,
                    heartRateBpm = if (rec.heartRateBpm > 0) rec.heartRateBpm else data.heartRateBpm,
                    ecwTbwRatio = if (rec.ecwTbwRatio > 0.0) rec.ecwTbwRatio else data.ecwTbwRatio,
                    extracellularWaterKg = Math.round((if (rec.extracellularWaterKg > 0.0) rec.extracellularWaterKg else data.extracellularWaterKg) * 100.0) / 100.0,
                    intracellularWaterKg = Math.round((if (rec.intracellularWaterKg > 0.0) rec.intracellularWaterKg else data.intracellularWaterKg) * 100.0) / 100.0,
                    bodyAgeYears = if (rec.metabolicAge > 0) rec.metabolicAge else data.bodyAgeYears,
                    bmrKcal = if (rec.bmrKcal > 0) rec.bmrKcal else data.bmrKcal,
                    bodyType = normType,
                    bodyTypeVi = normTypeVi,
                    weightControlKg = weightDiff
                )
            }
        } else {
            data
        }
    }

    val chartRecords = remember(data.trendHistory) {
        data.trendHistory.takeLast(5)
    }

    val selectedChartIndex = remember(chartRecords, selectedRecordIndex, data.trendHistory) {
        if (selectedRecordIndex == null) null
        else {
            val selRec = data.trendHistory.getOrNull(selectedRecordIndex!!)
            if (selRec != null) {
                chartRecords.indexOfFirst { it.dateLabel == selRec.dateLabel && it.timestamp == selRec.timestamp }.takeIf { it >= 0 }
            } else null
        }
    }

    val currentRecordIndex = remember(data.trendHistory, selectedRecordIndex) {
        selectedRecordIndex ?: data.trendHistory.lastIndex
    }

    val previousRecord = remember(data.trendHistory, currentRecordIndex) {
        if (currentRecordIndex > 0 && currentRecordIndex in data.trendHistory.indices) {
            data.trendHistory.getOrNull(currentRecordIndex - 1)
        } else null
    }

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

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Hero Weight Display (Cân nặng chính - Không hiển thị BMI ở đây vì đã có trong Điểm thể chất)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    val formattedWeight = String.format(Locale.US, "%.1f", displayedData.weightKg)
                    val weightParts = formattedWeight.split(".")
                    val intPart = weightParts.getOrNull(0) ?: "0"
                    val decPart = weightParts.getOrNull(1) ?: "0"

                    Text(
                        text = intPart,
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

                // Thời gian đo của bản ghi đang xem
                Text(
                    text = "Lần đo: ${displayedData.formattedMeasuredTime}",
                    fontSize = 13.sp,
                    color = textSecondary
                )

                if (previousRecord != null && previousRecord.weightKg > 0.0) {
                    val rawDiff = displayedData.weightKg - previousRecord.weightKg
                    val weightDiff = Math.round(rawDiff * 10.0) / 10.0
                    if (Math.abs(weightDiff) >= 0.05) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val isIncrease = weightDiff > 0.0
                        val arrow = if (isIncrease) "↑" else "↓"
                        val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$arrow ${String.format(Locale.US, "%.1f", Math.abs(weightDiff))} kg",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = diffColor
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "so với lần đo trước",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Biểu đồ diễn biến cân nặng gần nhất (Hiển thị 5 lần đo gần nhất, bấm Xem tất cả để chọn lần cũ hơn)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAllHistorySheet = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Lịch sử cân nặng",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showAllHistorySheet = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Xem tất cả",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFF6E00)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFFFF6E00),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (chartRecords.isNotEmpty()) {
                        WeightTrendChart(
                            records = chartRecords,
                            selectedIndex = selectedChartIndex,
                            onSelectRecord = { chartIdx ->
                                val rec = chartRecords.getOrNull(chartIdx)
                                val globalIdx = if (rec != null) data.trendHistory.indexOf(rec) else -1
                                selectedRecordIndex = if (selectedRecordIndex == globalIdx) null else globalIdx.takeIf { it >= 0 }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            chartRecords.forEachIndexed { _, rec ->
                                val globalIdx = data.trendHistory.indexOf(rec)
                                val isSelected = (selectedRecordIndex == null && globalIdx == data.trendHistory.lastIndex) || selectedRecordIndex == globalIdx
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedRecordIndex = if (selectedRecordIndex == globalIdx) null else globalIdx
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = rec.dateLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                                        color = if (isSelected) Color(0xFFFF6E00) else textSecondary
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFF6E00))
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Chưa có dữ liệu lịch sử cân nặng từ Home Assistant",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Thẻ Điểm Thể Chất - Đặt trực tiếp dưới Lịch Sử Cân Nặng (100% Tiếng Việt, tương tác theo phiên đo)
            BodyScoreCard(
                data = displayedData,
                previousRecord = previousRecord,
                onBmiClick = {
                    selectedMetric = buildBmiDetail(displayedData, previousRecord)
                },
                onFatClick = {
                    selectedMetric = buildBodyFatDetail(displayedData, previousRecord)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Ba chỉ số nhanh tổng quan (100% Tiếng Việt, tương tác theo phiên đo)
            BiometricsQuickCards(
                data = displayedData,
                previousRecord = previousRecord,
                onFatFreeClick = { selectedMetric = buildFatFreeDetail(displayedData, previousRecord) },
                onMetabolicAgeClick = { selectedMetric = buildMetabolicAgeDetail(displayedData, previousRecord) },
                onHeartRateClick = { selectedMetric = buildHeartRateDetail(displayedData, previousRecord) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 6. Biểu đồ Thể Trạng Cơ Thể 2D (100% Tiếng Việt)
            BodyTypeMatrixCard(
                currentType = displayedData.bodyType,
                currentTypeVi = displayedData.bodyTypeVi,
                bmi = displayedData.bmi,
                fatPct = displayedData.bodyFatPercentage,
                onInfoClick = { showBodyTypeInfoSheet = true },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Thẻ Gợi Ý Kiểm Soát Cân Nặng (100% Tiếng Việt)
            WeightSuggestionsCard(
                data = displayedData,
                onInfoClick = { showWeightSuggestionsInfoSheet = true },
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
                    val muscleGrading = if (displayedData.muscleMassKg < 44.9) "Thấp" else if (displayedData.muscleMassKg <= 56.7) "Tiêu chuẩn" else "Tốt"
                    val muscleDiff = if (previousRecord != null && previousRecord.muscleMassKg > 0.0) {
                        displayedData.muscleMassKg - previousRecord.muscleMassKg
                    } else null
                    SensorMetricCard(
                        title = "Khối lượng cơ",
                        value = String.format(Locale.US, "%.1f", displayedData.muscleMassKg),
                        unit = "kg",
                        status = muscleGrading,
                        diff = muscleDiff,
                        diffDecimals = 1,
                        icon = Icons.Rounded.FitnessCenter,
                        iconColor = ElectricBlue,
                        onClick = { selectedMetric = buildMuscleDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )

                    val skeletalGrading = if (displayedData.skeletalMuscleMassKg < 24.0) "Thấp" else if (displayedData.skeletalMuscleMassKg <= 32.0) "Tiêu chuẩn" else "Tốt"
                    val skeletalDiff = if (previousRecord != null && previousRecord.skeletalMuscleMassKg > 0.0) {
                        displayedData.skeletalMuscleMassKg - previousRecord.skeletalMuscleMassKg
                    } else null
                    SensorMetricCard(
                        title = "Khối lượng cơ xương",
                        value = String.format(Locale.US, "%.1f", displayedData.skeletalMuscleMassKg),
                        unit = "kg",
                        status = skeletalGrading,
                        diff = skeletalDiff,
                        diffDecimals = 1,
                        icon = Icons.Rounded.Accessibility,
                        iconColor = CyanNeon,
                        onClick = { selectedMetric = buildSkeletalMuscleDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cellGrading = if (displayedData.bodyCellMassKg < 28.0) "Thấp" else if (displayedData.bodyCellMassKg <= 36.0) "Tiêu chuẩn" else "Tốt"
                    val cellDiff = if (previousRecord != null && previousRecord.bodyCellMassKg > 0.0) {
                        displayedData.bodyCellMassKg - previousRecord.bodyCellMassKg
                    } else null
                    SensorMetricCard(
                        title = "Khối lượng tế bào",
                        value = String.format(Locale.US, "%.2f", displayedData.bodyCellMassKg),
                        unit = "kg",
                        status = cellGrading,
                        diff = cellDiff,
                        diffDecimals = 2,
                        icon = Icons.Rounded.Grain,
                        iconColor = Color(0xFF10B981),
                        onClick = { selectedMetric = buildBodyCellDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )

                    val proteinGrading = if (displayedData.proteinPercentage < 16.0) "Thấp" else if (displayedData.proteinPercentage <= 20.0) "Tiêu chuẩn" else "Tốt"
                    val proteinDiff = if (previousRecord != null && previousRecord.proteinPercentage > 0.0) {
                        displayedData.proteinPercentage - previousRecord.proteinPercentage
                    } else null
                    SensorMetricCard(
                        title = "Tỷ lệ đạm (Protein)",
                        value = String.format(Locale.US, "%.1f", displayedData.proteinPercentage),
                        unit = "%",
                        status = proteinGrading,
                        diff = proteinDiff,
                        diffDecimals = 1,
                        diffSuffix = "%",
                        icon = Icons.Rounded.Restaurant,
                        iconColor = Color(0xFF8B5CF6),
                        onClick = { selectedMetric = buildProteinDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 2: LƯỢNG NƯỚC & KHOÁNG CHẤT ---
            // =========================================================================
            Text(
                text = "Lượng nước & Khoáng chất",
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
                    val waterGrading = if (displayedData.bodyWaterPercentage < 55.0) "Thấp" else if (displayedData.bodyWaterPercentage <= 65.0) "Tiêu chuẩn" else "Tốt"
                    val waterDiff = if (previousRecord != null && previousRecord.bodyWaterPercentage > 0.0) {
                        displayedData.bodyWaterPercentage - previousRecord.bodyWaterPercentage
                    } else null
                    SensorMetricCard(
                        title = "Nước toàn cơ thể",
                        value = String.format(Locale.US, "%.1f", displayedData.bodyWaterPercentage),
                        unit = "%",
                        status = waterGrading,
                        diff = waterDiff,
                        diffDecimals = 1,
                        diffSuffix = "%",
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = CyanNeon,
                        onClick = { selectedMetric = buildWaterDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )

                    val boneGrading = if (displayedData.boneMineralMassKg < 2.2) "Thấp" else if (displayedData.boneMineralMassKg <= 3.2) "Tiêu chuẩn" else "Tốt"
                    val boneDiff = if (previousRecord != null && previousRecord.boneMineralMassKg > 0.0) {
                        displayedData.boneMineralMassKg - previousRecord.boneMineralMassKg
                    } else null
                    SensorMetricCard(
                        title = "Khoáng chất xương",
                        value = String.format(Locale.US, "%.1f", displayedData.boneMineralMassKg),
                        unit = "kg",
                        status = boneGrading,
                        diff = boneDiff,
                        diffDecimals = 1,
                        icon = Icons.Rounded.Shield,
                        iconColor = SuccessGreen,
                        onClick = { selectedMetric = buildBoneDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val ecwGrading = if (displayedData.extracellularWaterKg < 12.0) "Thấp" else if (displayedData.extracellularWaterKg <= 16.0) "Tiêu chuẩn" else "Cao"
                    val ecwDiff = if (previousRecord != null && previousRecord.extracellularWaterKg > 0.0) {
                        displayedData.extracellularWaterKg - previousRecord.extracellularWaterKg
                    } else null
                    SensorMetricCard(
                        title = "Nước ngoài tế bào",
                        value = String.format(Locale.US, "%.2f", displayedData.extracellularWaterKg),
                        unit = "L",
                        status = ecwGrading,
                        diff = ecwDiff,
                        diffDecimals = 2,
                        icon = Icons.Rounded.Opacity,
                        iconColor = CyanAccent,
                        onClick = { selectedMetric = buildEcwDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )

                    val icwGrading = if (displayedData.intracellularWaterKg < 18.0) "Thấp" else if (displayedData.intracellularWaterKg <= 25.0) "Tiêu chuẩn" else "Tốt"
                    val icwDiff = if (previousRecord != null && previousRecord.intracellularWaterKg > 0.0) {
                        displayedData.intracellularWaterKg - previousRecord.intracellularWaterKg
                    } else null
                    SensorMetricCard(
                        title = "Nước trong tế bào",
                        value = String.format(Locale.US, "%.2f", displayedData.intracellularWaterKg),
                        unit = "L",
                        status = icwGrading,
                        diff = icwDiff,
                        diffDecimals = 2,
                        icon = Icons.Rounded.WaterDrop,
                        iconColor = ElectricBlue,
                        onClick = { selectedMetric = buildIcwDetail(displayedData, previousRecord) },
                        modifier = Modifier.weight(1f)
                    )
                }

                val ecwTbwVal = if (displayedData.ecwTbwRatio > 1.0) displayedData.ecwTbwRatio else displayedData.ecwTbwRatio * 100.0
                val prevEcwTbw = if (previousRecord != null && previousRecord.ecwTbwRatio > 0.0) {
                    if (previousRecord.ecwTbwRatio > 1.0) previousRecord.ecwTbwRatio else previousRecord.ecwTbwRatio * 100.0
                } else null
                val ecwTbwDiff = if (prevEcwTbw != null) ecwTbwVal - prevEcwTbw else null
                val ecwTbwGrading = if (ecwTbwVal <= 39.0) "Tiêu chuẩn" else "Cần chú ý"
                SensorMetricCard(
                    title = "Tỷ lệ ECW / TBW",
                    value = String.format(Locale.US, "%.1f", ecwTbwVal),
                    unit = "%",
                    status = ecwTbwGrading,
                    diff = ecwTbwDiff,
                    diffDecimals = 1,
                    diffSuffix = "%",
                    icon = Icons.Rounded.Speed,
                    iconColor = if (ecwTbwVal <= 39.0) SuccessGreen else EnergyAmber,
                    onClick = { selectedMetric = buildEcwTbwDetail(displayedData, previousRecord) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // =========================================================================
            // --- NHÓM 3: CHUYỂN HÓA & NỘI TẠNG ---
            // =========================================================================
            Text(
                text = "Chuyển hóa & Nội tạng",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                modifier = Modifier.padding(start = 2.dp, bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val bmrGrading = if (displayedData.bmrKcal < 1200) "Thấp" else if (displayedData.bmrKcal <= 1600) "Tiêu chuẩn" else "Tốt"
                val bmrDiff = if (previousRecord != null && previousRecord.bmrKcal > 0) {
                    (displayedData.bmrKcal - previousRecord.bmrKcal).toDouble()
                } else null
                SensorMetricCard(
                    title = "Trao đổi chất (BMR)",
                    value = "${displayedData.bmrKcal}",
                    unit = "kcal",
                    status = bmrGrading,
                    diff = bmrDiff,
                    diffDecimals = 0,
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconColor = Color(0xFFFF5252),
                    onClick = { selectedMetric = buildBmrDetail(displayedData, previousRecord) },
                    modifier = Modifier.weight(1f)
                )

                val visceralGrading = if (displayedData.visceralFatRating <= 4) "Tốt" else if (displayedData.visceralFatRating <= 9) "Tiêu chuẩn" else "Cảnh báo"
                val visceralDiff = if (previousRecord != null && previousRecord.visceralFatRating > 0) {
                    (displayedData.visceralFatRating - previousRecord.visceralFatRating).toDouble()
                } else null
                SensorMetricCard(
                    title = "Mỡ nội tạng",
                    value = "${displayedData.visceralFatRating}",
                    unit = "cấp",
                    status = visceralGrading,
                    diff = visceralDiff,
                    diffDecimals = 0,
                    icon = Icons.Rounded.Shield,
                    iconColor = if (displayedData.visceralFatRating <= 9) SuccessGreen else EnergyAmber,
                    onClick = { selectedMetric = buildVisceralFatDetail(displayedData, previousRecord) },
                    modifier = Modifier.weight(1f)
                )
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

        if (showAllHistorySheet) {
            WeightHistoryBottomSheet(
                records = data.trendHistory,
                selectedRecordIndex = selectedRecordIndex,
                onSelectRecord = { idx ->
                    selectedRecordIndex = idx
                    showAllHistorySheet = false
                },
                onDismiss = { showAllHistorySheet = false }
            )
        }

        if (showBodyTypeInfoSheet) {
            BodyTypeInfoBottomSheet(
                onDismiss = { showBodyTypeInfoSheet = false }
            )
        }

        if (showWeightSuggestionsInfoSheet) {
            WeightSuggestionsInfoBottomSheet(
                onDismiss = { showWeightSuggestionsInfoSheet = false }
            )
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

        // Dòng so sánh lần đo: Nếu có dữ liệu để so sánh thì hiển thị kèm mũi tên và số liệu, nếu không thì ẩn
        if (!detail.diffText.isNullOrBlank()) {
            val isIncrease = (detail.diffFromPrevious ?: 0.0) > 0.0001
            val isDecrease = (detail.diffFromPrevious ?: 0.0) < -0.0001
            val diffColor = when {
                isIncrease -> Color(0xFFFF6E00)
                isDecrease -> CyanNeon
                else -> textSecondary
            }
            Text(
                text = detail.diffText,
                fontSize = 13.sp,
                fontWeight = if (isIncrease || isDecrease) FontWeight.SemiBold else FontWeight.Normal,
                color = diffColor
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Đường kẻ phân cách mỏng
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dividerColor)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 2. Thước đo phân vùng màu sắc (Range Gauge Bar) với con trỏ tam giác ngược ∇ (Chỉ hiển thị khi có segments)
        if (detail.segments.isNotEmpty()) {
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
        }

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
    previousRecord: ScaleWeightRecord? = null,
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
            Text(
                text = "Điểm thể chất",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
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

                Text(
                    text = data.bodyScoreAdvice,
                    fontSize = 13.sp,
                    color = textPrimary.copy(alpha = 0.9f),
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            )

            Spacer(modifier = Modifier.height(14.dp))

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
                            text = String.format(Locale.US, "%.1f", data.bmi),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        val bmiDiff = if (previousRecord != null && previousRecord.bmi > 0.0) {
                            val rawDiff = data.bmi - previousRecord.bmi
                            Math.round(rawDiff * 10.0) / 10.0
                        } else null

                        if (bmiDiff != null && Math.abs(bmiDiff) >= 0.05) {
                            val isIncrease = bmiDiff > 0.0
                            val arrow = if (isIncrease) "↑" else "↓"
                            val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$arrow${String.format(Locale.US, "%.1f", Math.abs(bmiDiff))}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = diffColor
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
                            text = "${String.format(Locale.US, "%.1f", data.bodyFatPercentage)}%",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        val fatDiff = if (previousRecord != null && previousRecord.bodyFatPercentage > 0.0) {
                            val rawDiff = data.bodyFatPercentage - previousRecord.bodyFatPercentage
                            Math.round(rawDiff * 10.0) / 10.0
                        } else null

                        if (fatDiff != null && Math.abs(fatDiff) >= 0.05) {
                            val isIncrease = fatDiff > 0.0
                            val arrow = if (isIncrease) "↑" else "↓"
                            val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$arrow${String.format(Locale.US, "%.1f", Math.abs(fatDiff))}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = diffColor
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
 * 3 Thẻ chỉ số nhanh: Khối lượng nạc, Tuổi trao đổi chất, Nhịp tim (100% Tiếng Việt)
 */
@Composable
private fun BiometricsQuickCards(
    data: MijiaScaleData,
    previousRecord: ScaleWeightRecord? = null,
    onFatFreeClick: () -> Unit = {},
    onMetabolicAgeClick: () -> Unit = {},
    onHeartRateClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cardBg = MaterialTheme.colorScheme.surfaceVariant
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Thẻ 1: Khối lượng nạc
        val fatFreeDiff = if (previousRecord != null && previousRecord.fatFreeBodyWeightKg > 0.0) {
            val rawDiff = data.fatFreeBodyWeightKg - previousRecord.fatFreeBodyWeightKg
            Math.round(rawDiff * 10.0) / 10.0
        } else null

        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { onFatFreeClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format(Locale.US, "%.1f", data.fatFreeBodyWeightKg),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "kg",
                        fontSize = 11.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    if (fatFreeDiff != null && Math.abs(fatFreeDiff) >= 0.05) {
                        val isIncrease = fatFreeDiff > 0.0
                        val arrow = if (isIncrease) "↑" else "↓"
                        val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "$arrow${String.format(Locale.US, "%.1f", Math.abs(fatFreeDiff))}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = diffColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Khối lượng nạc",
                    fontSize = 11.sp,
                    color = textSecondary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tiêu chuẩn",
                    fontSize = 11.sp,
                    color = ElectricBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Thẻ 2: Tuổi trao đổi chất (Đã bỏ chữ "Sinh trắc", thay bằng đánh giá phù hợp)
        val metabolicAgeDiff = if (previousRecord != null && previousRecord.metabolicAge > 0) {
            data.metabolicAge - previousRecord.metabolicAge
        } else null

        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { onMetabolicAgeClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${data.metabolicAge}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "tuổi",
                        fontSize = 11.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    if (metabolicAgeDiff != null && metabolicAgeDiff != 0) {
                        val isIncrease = metabolicAgeDiff > 0
                        val arrow = if (isIncrease) "↑" else "↓"
                        val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "$arrow${Math.abs(metabolicAgeDiff)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = diffColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tuổi trao đổi chất",
                    fontSize = 11.sp,
                    color = textSecondary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Trẻ trung",
                    fontSize = 11.sp,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Thẻ 3: Nhịp tim tĩnh
        val heartRateDiff = if (previousRecord != null && previousRecord.heartRateBpm > 0) {
            data.heartRateBpm - previousRecord.heartRateBpm
        } else null

        Card(
            modifier = Modifier
                .weight(1f)
                .clickable { onHeartRateClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${data.heartRateBpm}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "bpm",
                        fontSize = 11.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    if (heartRateDiff != null && heartRateDiff != 0) {
                        val isIncrease = heartRateDiff > 0
                        val arrow = if (isIncrease) "↑" else "↓"
                        val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "$arrow${Math.abs(heartRateDiff)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = diffColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Nhịp tim tĩnh",
                    fontSize = 11.sp,
                    color = textSecondary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (data.heartRateBpm in 60..100) "Bình thường" else "Cần chú ý",
                    fontSize = 11.sp,
                    color = if (data.heartRateBpm in 60..100) SuccessGreen else EnergyAmber,
                    fontWeight = FontWeight.SemiBold
                )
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
    onInfoClick: () -> Unit = {},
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
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Giải thích ma trận thể trạng",
                        tint = textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.6f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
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

                        BodyTypeCell(
                            title = "Cân đối",
                            cellId = "Fit",
                            activeType = currentType,
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        )

                        BodyTypeCell(
                            title = "Thừa cân",
                            cellId = "Overweight",
                            activeType = currentType,
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BodyTypeCell(
                            title = "Mảnh mai",
                            cellId = "Lean",
                            activeType = currentType,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1.05f)
                        )
                        BodyTypeCell(
                            title = "Thiếu cân",
                            cellId = "Underweight",
                            activeType = currentType,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(2.15f)
                        )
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

    val activeBg = Color(0xFFFF6E00)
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
    onInfoClick: () -> Unit = {},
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
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Giải thích gợi ý kiểm soát cân nặng",
                        tint = textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val stdFormatted = String.format(Locale.US, "%.1f", data.standardWeightKg)
                WeightSuggestionRow(
                    icon = Icons.Rounded.MonitorWeight,
                    label = "Cân nặng tiêu chuẩn:",
                    value = "$stdFormatted kg"
                )

                val weightDiffSign = if (data.weightControlKg >= 0) "+" else "-"
                val weightDiffVal = String.format(Locale.US, "%.1f", Math.abs(data.weightControlKg))
                WeightSuggestionRow(
                    icon = Icons.Rounded.ArrowUpward,
                    label = "Kiểm soát cân nặng:",
                    value = "$weightDiffSign$weightDiffVal kg"
                )

                WeightSuggestionRow(
                    icon = Icons.Rounded.Grain,
                    label = "Kiểm soát mỡ:",
                    value = data.fatControl
                )

                val muscleDiffSign = if (data.muscleControlKg >= 0) "+" else "-"
                val muscleDiffVal = String.format(Locale.US, "%.1f", Math.abs(data.muscleControlKg))
                WeightSuggestionRow(
                    icon = Icons.Rounded.FitnessCenter,
                    label = "Kiểm soát cơ bắp:",
                    value = "$muscleDiffSign$muscleDiffVal kg"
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
    diff: Double? = null,
    diffDecimals: Int = 1,
    diffSuffix: String = "",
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
                    val unitSpacer = if (unit == "%") 1.dp else 3.dp
                    Spacer(modifier = Modifier.width(unitSpacer))
                    Text(
                        text = unit,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                if (diff != null) {
                    val factor = Math.pow(10.0, diffDecimals.toDouble())
                    val roundedDiff = Math.round(diff * factor) / factor
                    val threshold = 0.5 / factor
                    if (Math.abs(roundedDiff) >= threshold) {
                        val isIncrease = roundedDiff > 0.0
                        val arrow = if (isIncrease) "↑" else "↓"
                        val diffColor = if (isIncrease) Color(0xFFFF6E00) else CyanNeon
                        val formatted = if (diffDecimals == 0) {
                            "${Math.abs(roundedDiff.toInt())}"
                        } else {
                            String.format(Locale.US, "%.${diffDecimals}f", Math.abs(roundedDiff))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$arrow$formatted$diffSuffix",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = diffColor,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Biểu đồ vẽ xu hướng cân nặng - Hỗ trợ chạm để chọn và xem lại bất kỳ lần đo nào
 */
@Composable
private fun WeightTrendChart(
    records: List<ScaleWeightRecord>,
    selectedIndex: Int? = null,
    onSelectRecord: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) return

    val activeIndex = selectedIndex ?: (records.size - 1)

    Canvas(
        modifier = modifier.pointerInput(records) {
            detectTapGestures { tapOffset ->
                if (records.size > 1) {
                    val stepX = size.width / (records.size - 1)
                    val tappedIdx = ((tapOffset.x + stepX / 2f) / stepX).toInt()
                        .coerceIn(0, records.size - 1)
                    onSelectRecord(tappedIdx)
                }
            }
        }
    ) {
        val w = size.width
        val h = size.height

        val minW = (records.minOfOrNull { it.weightKg } ?: 50.0) - 1.0
        val maxW = (records.maxOfOrNull { it.weightKg } ?: 54.0) + 1.0
        val range = if (maxW > minW) maxW - minW else 1.0

        val stepX = if (records.size > 1) w / (records.size - 1) else w / 2f
        val points = records.mapIndexed { index, rec ->
            val x = if (records.size > 1) index * stepX else w / 2f
            val y = (h - ((rec.weightKg - minW) / range * h)).toFloat().coerceIn(16f, h - 16f)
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

        if (points.size > 1) {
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
                    colors = listOf(CyanNeon.copy(alpha = 0.22f), Color.Transparent)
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
        }

        // Vẽ các điểm mốc trên biểu đồ (Điểm đang chọn sẽ nổi bật màu cam Mi Home)
        points.forEachIndexed { i, pt ->
            if (i == activeIndex) {
                // Đường gióng dọc xuống trục
                drawLine(
                    color = Color(0xFFFF6E00).copy(alpha = 0.45f),
                    start = Offset(pt.x, 4f),
                    end = Offset(pt.x, h),
                    strokeWidth = 1.dp.toPx()
                )
                // Vòng phát sáng lớn
                drawCircle(
                    color = Color(0xFFFF6E00).copy(alpha = 0.35f),
                    radius = 12.dp.toPx(),
                    center = pt
                )
                // Vòng màu cam
                drawCircle(
                    color = Color(0xFFFF6E00),
                    radius = 6.5.dp.toPx(),
                    center = pt
                )
                // Chấm trắng ở tâm
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = pt
                )
            } else {
                drawCircle(
                    color = CyanNeon,
                    radius = 4.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = Color.White,
                    radius = 1.8.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

// =========================================================================================
// --- CÁC HÀM XÂY DỰNG CHI TIẾT CHỈ SỐ SỨC KHỎE CHO BOTTOM SHEET ---
// =========================================================================================

private fun buildMuscleDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.muscleMassKg < 44.9) "Thấp" else if (data.muscleMassKg <= 56.7) "Tiêu chuẩn" else "Tốt"
    val gradingColor = if (data.muscleMassKg < 44.9) EnergyAmber else if (data.muscleMassKg <= 56.7) SuccessGreen else Color(0xFF10B981)
    val advice = if (data.muscleMassKg < 44.9) {
        "Khối lượng cơ của bạn hơi thấp. Bạn nên tăng cường các bài tập kháng lực (tập tạ, hít đất, bơi lội) và bổ sung thực phẩm giàu đạm như ức gà, trứng, sữa hạt để kích thích cơ phát triển."
    } else if (data.muscleMassKg <= 56.7) {
        "Khối lượng cơ bắp của bạn nằm trong phạm vi tiêu chuẩn. Hãy tiếp tục duy trì chế độ dinh dưỡng lành mạnh và luyện tập thể thao phù hợp."
    } else {
        "Khối lượng cơ bắp của bạn rất tuyệt vời! Cơ thể săn chắc giúp tăng tốc độ trao đổi chất và duy trì vóc dáng khỏe mạnh."
    }
    val (diffVal, diffStr) = computeMetricDiff(data.muscleMassKg, prev?.muscleMassKg, "kg", 1)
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
        definitionAndMeaning = "Cơ bắp là mô lớn nhất trong cơ thể con người, đóng vai trò rất quan trọng trong việc duy trì nhiệt độ và chuyển động cơ thể, cũng như duy trì nhịp tim và tạo nhiệt lượng. Cơ bắp được chia thành ba loại: cơ xương, cơ trơn và cơ tim, trong đó cơ xương chiếm khoảng 40% trọng lượng cơ thể.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildSkeletalMuscleDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.skeletalMuscleMassKg < 24.0) "Thấp" else if (data.skeletalMuscleMassKg <= 32.0) "Tiêu chuẩn" else "Tốt"
    val gradingColor = if (data.skeletalMuscleMassKg < 24.0) EnergyAmber else SuccessGreen
    val advice = if (data.skeletalMuscleMassKg < 24.0) {
        "Khối lượng cơ xương đang ở mức thấp. Cần bổ sung dinh dưỡng giàu protein và tập luyện thể dục thường xuyên để kích thích phát triển cơ bắp gắn liền với hệ xương."
    } else {
        "Khối lượng cơ xương của bạn đạt chuẩn lý tưởng. Cơ xương khỏe mạnh giúp nâng đỡ khung xương, bảo vệ các khớp và tăng cường khả năng vận động."
    }
    val (diffVal, diffStr) = computeMetricDiff(data.skeletalMuscleMassKg, prev?.skeletalMuscleMassKg, "kg", 1)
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
        definitionAndMeaning = "Cơ xương là loại cơ bám vào xương thông qua gân và chịu sự điều khiển có ý thức của hệ thần kinh, chịu trách nhiệm cho mọi cử động và tư thế của cơ thể.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildBodyCellDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.bodyCellMassKg < 28.0) "Thấp" else if (data.bodyCellMassKg <= 36.0) "Tiêu chuẩn" else "Tốt"
    val (diffVal, diffStr) = computeMetricDiff(data.bodyCellMassKg, prev?.bodyCellMassKg, "kg", 2)
    return HealthMetricDetail(
        title = "Khối lượng tế bào",
        valueFormatted = String.format(Locale.US, "%.2f", data.bodyCellMassKg),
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
        definitionAndMeaning = "Khối lượng tế bào cơ thể (Body Cell Mass - BCM) bao gồm toàn bộ tế bào sống có khả năng chuyển hóa oxy và năng lượng, là chỉ số quan trọng phản ánh tình trạng dinh dưỡng tế bào.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildProteinDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.proteinPercentage < 16.0) "Thấp" else if (data.proteinPercentage <= 20.0) "Tiêu chuẩn" else "Tốt"
    val advice = if (data.proteinPercentage < 16.0) {
        "Tỷ lệ protein trong cơ thể đang thiếu hụt. Hãy bổ sung thêm các loại đậu, ức gà, cá, trứng vào bữa ăn hàng ngày."
    } else {
        "Tỷ lệ đạm trong cơ thể bạn rất tốt, đảm bảo quá trình tái tạo mô và giúp hệ miễn dịch luôn vững vàng."
    }
    val (diffVal, diffStr) = computeMetricDiff(data.proteinPercentage, prev?.proteinPercentage, "%", 1)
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
        definitionAndMeaning = "Protein là thành phần cấu tạo chính của cơ bắp, cơ quan nội tạng, da và enzyme. Cơ thể cần đủ protein để sửa chữa các mô bị tổn thương và duy trì năng lượng sống.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildBodyFatDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.bodyFatPercentage < 11.0) "Thấp" else if (data.bodyFatPercentage <= 21.0) "Tiêu chuẩn" else "Cao"
    val gradingColor = if (data.bodyFatPercentage < 11.0) EnergyAmber else if (data.bodyFatPercentage <= 21.0) SuccessGreen else ErrorRed
    val advice = if (data.bodyFatPercentage < 11.0) {
        "Tỷ lệ mỡ của bạn thấp dưới mức tiêu chuẩn. Cơ thể cần một lượng mỡ thiết yếu để bảo vệ cơ quan nội tạng, giữ nhiệt và hòa tan các vitamin A, D, E, K."
    } else if (data.bodyFatPercentage <= 21.0) {
        "Tỷ lệ mỡ cơ thể đạt chuẩn hoàn hảo. Vóc dáng săn chắc, cân đối và rất khỏe mạnh."
    } else {
        "Tỷ lệ mỡ đang vượt mức khuyến nghị. Nên tăng cường vận động aerobic (chạy bộ, đạp xe) và hạn chế đường, đồ ngọt."
    }
    val (diffVal, diffStr) = computeMetricDiff(data.bodyFatPercentage, prev?.bodyFatPercentage, "%", 1)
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
        definitionAndMeaning = "Tỷ lệ mỡ cơ thể là phần trăm trọng lượng mỡ so với toàn bộ trọng lượng cơ thể. Mỡ vừa có vai trò dự trữ năng lượng và bảo vệ cơ thể, nhưng nếu quá nhiều sẽ gây áp lực cho tim mạch.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildWaterDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.bodyWaterPercentage < 55.0) "Thấp" else if (data.bodyWaterPercentage <= 65.0) "Tiêu chuẩn" else "Tốt"
    val (diffVal, diffStr) = computeMetricDiff(data.bodyWaterPercentage, prev?.bodyWaterPercentage, "%", 1)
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
        definitionAndMeaning = "Nước chiếm phần lớn trọng lượng cơ thể người, tham gia vào mọi phản ứng sinh hóa, vận chuyển chất dinh dưỡng và đào thải cặn bã chuyển hóa.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildEcwDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.extracellularWaterKg < 12.0) "Thấp" else if (data.extracellularWaterKg <= 16.0) "Tiêu chuẩn" else "Cao"
    val (diffVal, diffStr) = computeMetricDiff(data.extracellularWaterKg, prev?.extracellularWaterKg, "L", 2)
    return HealthMetricDetail(
        title = "Nước ngoài tế bào",
        valueFormatted = String.format(Locale.US, "%.2f", data.extracellularWaterKg),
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
        definitionAndMeaning = "Nước ngoài tế bào (ECW) là phần dịch nằm ngoài màng tế bào, chịu trách nhiệm vận chuyển oxy, dưỡng chất và hormone đến từng tế bào.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildIcwDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.intracellularWaterKg < 18.0) "Thấp" else if (data.intracellularWaterKg <= 25.0) "Tiêu chuẩn" else "Tốt"
    val (diffVal, diffStr) = computeMetricDiff(data.intracellularWaterKg, prev?.intracellularWaterKg, "L", 2)
    return HealthMetricDetail(
        title = "Nước trong tế bào",
        valueFormatted = String.format(Locale.US, "%.2f", data.intracellularWaterKg),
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
        definitionAndMeaning = "Nước trong tế bào (ICW) chiếm khoảng 2/3 tổng lượng nước cơ thể, là môi trường hòa tan các enzyme cho mọi hoạt động trao đổi chất.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildEcwTbwDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val ecwTbwVal = if (data.ecwTbwRatio > 1.0) data.ecwTbwRatio else data.ecwTbwRatio * 100.0
    val grading = if (ecwTbwVal <= 39.0) "Tiêu chuẩn" else "Cần chú ý"
    val prevEcwTbw = if (prev != null && prev.ecwTbwRatio > 0.0) {
        if (prev.ecwTbwRatio > 1.0) prev.ecwTbwRatio else prev.ecwTbwRatio * 100.0
    } else null
    val (diffVal, diffStr) = computeMetricDiff(ecwTbwVal, prevEcwTbw, "%", 1)
    return HealthMetricDetail(
        title = "Tỷ lệ ECW / TBW",
        valueFormatted = String.format(Locale.US, "%.1f", ecwTbwVal),
        unit = "%",
        grading = grading,
        gradingColor = if (ecwTbwVal <= 39.0) SuccessGreen else EnergyAmber,
        currentValue = ecwTbwVal,
        minDisplay = 32.0,
        maxDisplay = 44.0,
        thresholdValues = listOf(36.0, 39.0),
        thresholdLabels = listOf("36.0%", "39.0%"),
        segments = listOf(
            MetricRangeSegment("Tốt", Color(0xFF84CC16)),
            MetricRangeSegment("Tiêu chuẩn", Color(0xFF10B981)),
            MetricRangeSegment("Cần chú ý", Color(0xFFF59E0B))
        ),
        analysisAndSuggestions = if (ecwTbwVal <= 39.0) {
            "Tỷ lệ phân bố nước ngoài và trong tế bào ở mức cân bằng sinh học hoàn hảo. Cơ thể bạn lưu thông dịch rất thông suốt."
        } else {
            "Tỷ lệ ECW/TBW hơi cao, có thể là dấu hiệu cơ thể đang giữ nước, ăn nhiều muối hoặc thiếu đạm."
        },
        definitionAndMeaning = "Tỷ lệ ECW/TBW là tỷ lệ vàng trong y học để đánh giá hiện tượng phù nề và cân bằng dịch. Người bình thường khỏe mạnh dao động từ 36.0% đến 39.0%.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildBoneDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.boneMineralMassKg < 2.2) "Thấp" else if (data.boneMineralMassKg <= 3.2) "Tiêu chuẩn" else "Tốt"
    val (diffVal, diffStr) = computeMetricDiff(data.boneMineralMassKg, prev?.boneMineralMassKg, "kg", 1)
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
        definitionAndMeaning = "Khoáng chất xương phản ánh khối lượng canxi, phốt pho và các muối khoáng cấu thành khung xương, đóng vai trò ngăn ngừa loãng xương.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildBmrDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.bmrKcal < 1200) "Thấp" else if (data.bmrKcal <= 1600) "Tiêu chuẩn" else "Tốt"
    val (diffVal, diffStr) = computeMetricDiff(data.bmrKcal.toDouble(), prev?.bmrKcal?.toDouble(), "kcal", 0)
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
        definitionAndMeaning = "Tỷ lệ trao đổi chất cơ bản (Basal Metabolic Rate - BMR) là mức năng lượng tối thiểu cần thiết để duy trì sự sống ở trạng thái nghỉ.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildMetabolicAgeDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val (diffVal, diffStr) = computeMetricDiff(data.metabolicAge.toDouble(), prev?.metabolicAge?.toDouble(), "tuổi", 0)
    return HealthMetricDetail(
        title = "Tuổi trao đổi chất",
        valueFormatted = "${data.metabolicAge}",
        unit = "tuổi",
        grading = "Trẻ trung",
        gradingColor = SuccessGreen,
        currentValue = data.metabolicAge.toDouble(),
        minDisplay = 0.0,
        maxDisplay = 0.0,
        thresholdValues = emptyList(),
        thresholdLabels = emptyList(),
        segments = emptyList(),
        analysisAndSuggestions = "Tuổi chuyển hóa của bạn là ${data.metabolicAge} tuổi. Tốc độ chuyển hóa năng lượng và thể trạng của bạn rất trẻ trung, dồi dào sinh lực.",
        definitionAndMeaning = "Tuổi trao đổi chất (Metabolic Age) được tính toán dựa trên mức năng lượng trao đổi chất cơ bản (BMR) so với mức trung bình của từng nhóm tuổi trong quần thể. Chỉ số này phản ánh độ tươi trẻ thực sự của cơ thể từ góc độ sinh hóa.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildVisceralFatDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.visceralFatRating <= 4) "Tốt" else if (data.visceralFatRating <= 9) "Tiêu chuẩn" else "Cảnh báo"
    val gradingColor = if (data.visceralFatRating <= 9) SuccessGreen else ErrorRed
    val (diffVal, diffStr) = computeMetricDiff(data.visceralFatRating.toDouble(), prev?.visceralFatRating?.toDouble(), "cấp", 0)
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
        definitionAndMeaning = "Mỡ nội tạng là lớp mỡ tích tụ sâu trong khoang bụng bao bọc nội tạng. Mỡ nội tạng dư thừa là thủ phạm gây cao huyết áp và gan nhiễm mỡ.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildBmiDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.bmi < 18.5) "Thiếu cân" else if (data.bmi < 24.0) "Tiêu chuẩn" else "Thừa cân"
    val gradingColor = if (data.bmi < 18.5) EnergyAmber else if (data.bmi < 24.0) SuccessGreen else ErrorRed
    val bmiFormatted = String.format(Locale.US, "%.1f", data.bmi)
    val advice = if (data.bmi < 18.5) {
        "Chỉ số BMI của bạn là $bmiFormatted, xếp vào nhóm thể trạng gầy/thiếu cân. Nên ăn đủ bữa, bổ sung calo và protein để đưa cân nặng về mức an toàn."
    } else if (data.bmi < 24.0) {
        "Chỉ số BMI đạt chuẩn hoàn hảo. Vóc dáng cân đối và thể trạng rất tốt."
    } else {
        "Chỉ số BMI hơi cao, nên kiểm soát lượng calo nạp vào hàng ngày và tăng cường vận động."
    }
    val (diffVal, diffStr) = computeMetricDiff(data.bmi, prev?.bmi, "", 1)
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
        definitionAndMeaning = "Chỉ số BMI (Body Mass Index) là thước đo quốc tế phổ biến để đánh giá mức độ tương quan giữa cân nặng và chiều cao của người trưởng thành.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildFatFreeDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val (diffVal, diffStr) = computeMetricDiff(data.fatFreeBodyWeightKg, prev?.fatFreeBodyWeightKg, "kg", 1)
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
        analysisAndSuggestions = "Trọng lượng không mỡ của bạn đạt ${String.format(Locale.US, "%.1f", data.fatFreeBodyWeightKg)} kg, bao gồm toàn bộ cơ bắp, xương, nước và các cơ quan không chứa mỡ.",
        definitionAndMeaning = "Khối lượng nạc (Fat-Free Body Weight) là trọng lượng toàn bộ cơ thể sau khi đã trừ đi lượng mỡ.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

private fun buildHeartRateDetail(data: MijiaScaleData, prev: ScaleWeightRecord? = null): HealthMetricDetail {
    val grading = if (data.heartRateBpm < 60) "Nhịp chậm" else if (data.heartRateBpm <= 100) "Bình thường" else "Nhịp nhanh"
    val gradingColor = if (data.heartRateBpm in 60..100) SuccessGreen else EnergyAmber
    val (diffVal, diffStr) = computeMetricDiff(data.heartRateBpm.toDouble(), prev?.heartRateBpm?.toDouble(), "bpm", 0)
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
        definitionAndMeaning = "Nhịp tim tĩnh là số lần tim co bóp trong một phút khi cơ thể ở trạng thái nghỉ ngơi hoàn toàn, là thước đo quan trọng cho sức khỏe tim mạch.",
        diffFromPrevious = diffVal,
        diffText = diffStr
    )
}

/**
 * BottomSheet hiển thị danh sách toàn bộ các phiên đo cân nặng được lưu trữ từ Home Assistant
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightHistoryBottomSheet(
    records: List<ScaleWeightRecord>,
    selectedRecordIndex: Int?,
    onSelectRecord: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardBg = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lịch sử cân nặng Home Assistant",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "Lưu trữ ${records.size} lần đo. Chạm để xem lại thông số tương ứng.",
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
                if (selectedRecordIndex != null) {
                    TextButton(onClick = { onSelectRecord(null) }) {
                        Text(
                            text = "Về mới nhất",
                            color = Color(0xFFFF6E00),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Hiển thị danh sách từ mới nhất đến cũ nhất
                records.indices.reversed().forEach { originalIdx ->
                    val rec = records[originalIdx]
                    val isSelected = (selectedRecordIndex == null && originalIdx == records.lastIndex) || selectedRecordIndex == originalIdx
                    val isLatest = originalIdx == records.lastIndex

                    val borderColor = if (isSelected) Color(0xFFFF6E00) else cardBorder
                    val borderAlpha = if (isSelected) 1f else 0.4f

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectRecord(originalIdx) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = androidx.compose.foundation.BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor.copy(alpha = borderAlpha))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (rec.fullTime.isNotBlank()) rec.fullTime else "${rec.dateLabel}/2026",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textSecondary
                                    )
                                    if (isLatest) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFFF6E00).copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Mới nhất",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFF6E00),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFFF6E00)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Đang chọn",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f", rec.weightKg),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = textPrimary
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "kg",
                                        fontSize = 13.sp,
                                        color = textSecondary,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }

                                if (rec.bodyTypeVi.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = rec.bodyTypeVi,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = "BMI", fontSize = 10.sp, color = textSecondary)
                                    Text(text = String.format(Locale.US, "%.1f", rec.bmi), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                }
                                Column {
                                    Text(text = "Mỡ", fontSize = 10.sp, color = textSecondary)
                                    Text(text = "${String.format(Locale.US, "%.1f", rec.bodyFatPercentage)}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                }
                                Column {
                                    Text(text = "Cơ", fontSize = 10.sp, color = textSecondary)
                                    Text(text = "${String.format(Locale.US, "%.1f", rec.muscleMassKg)}kg", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                }
                                Column {
                                    Text(text = "BMR", fontSize = 10.sp, color = textSecondary)
                                    Text(text = "${rec.bmrKcal} kcal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                }
                                Column {
                                    Text(text = "Điểm", fontSize = 10.sp, color = textSecondary)
                                    Text(text = "${rec.bodyScore}đ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF6E00))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clickable { onDismiss() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Đóng",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * BottomSheet giải thích ý nghĩa 9 dạng Thể trạng cơ thể trong Ma trận 2D
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyTypeInfoBottomSheet(
    onDismiss: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Ma Trận Thể Trạng Cơ Thể (Mi Home)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sơ đồ 9 nhóm thể trạng được phân tích dựa trên sự tương quan giữa chỉ số BMI (Trục tung) và tỷ lệ mỡ cơ thể % (Trục hoành):",
                fontSize = 13.sp,
                color = textSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodyTypeExplanationCard(
                    title = "1. Mảnh mai (Lean / Thon gọn)",
                    tagColor = Color(0xFFFF6E00),
                    desc = "BMI thấp (< 18.5) và tỷ lệ mỡ thấp (< 11%). Cơ thể ít mỡ và khối lượng cơ ở mức trung bình. Khuyến nghị bổ sung dinh dưỡng, tăng cường protein và tập kháng lực để tăng cơ bắp khỏe mạnh."
                )
                BodyTypeExplanationCard(
                    title = "2. Thiếu cân (Underweight / Gầy)",
                    tagColor = EnergyAmber,
                    desc = "BMI thấp (< 18.5) kèm tỷ lệ mỡ ở mức tiêu chuẩn. Thể trạng gầy, dễ mệt mỏi và đề kháng kém. Nên ăn đủ bữa, bổ sung calo lành mạnh kết hợp vận động nhẹ."
                )
                BodyTypeExplanationCard(
                    title = "3. Béo tiềm ẩn (Invisibly Obese / Skinny Fat)",
                    tagColor = ErrorRed,
                    desc = "BMI bình thường hoặc thấp nhưng tỷ lệ mỡ lại cao (> 21%). Dáng người trông mảnh khảnh nhưng cơ thể tích nhiều mỡ nội tạng do ít vận động. Cần cắt giảm đường, tinh bột xấu và tập gym/cardio."
                )
                BodyTypeExplanationCard(
                    title = "4. Thon gọn (Slim)",
                    tagColor = CyanNeon,
                    desc = "BMI nằm trong ngưỡng chuẩn (18.5 - 24.0) và tỷ lệ mỡ thấp (11% - 16%). Cơ thể thon gọn, dẻo dai và ít mỡ thừa."
                )
                BodyTypeExplanationCard(
                    title = "5. Cân đối (Fit / Standard)",
                    tagColor = SuccessGreen,
                    desc = "Thể trạng lý tưởng nhất! BMI chuẩn (18.5 - 24.0) và tỷ lệ mỡ chuẩn (16% - 21%). Tỷ lệ cơ và mỡ hài hòa, sức khỏe tổng thể và hệ miễn dịch tối ưu."
                )
                BodyTypeExplanationCard(
                    title = "6. Mảnh mai cơ bắp (Slim & Muscular)",
                    tagColor = ElectricBlue,
                    desc = "BMI cận chuẩn, tỷ lệ mỡ rất thấp (< 10%) và khối lượng cơ bắp phát triển săn chắc. Vóc dáng gọn gàng, cơ bắp lộ rõ."
                )
                BodyTypeExplanationCard(
                    title = "7. Cơ bắp (Muscular)",
                    tagColor = Color(0xFF8B5CF6),
                    desc = "BMI chuẩn kết hợp cơ bắp phát triển tốt và mỡ thấp. Thể lực và sức bền cao, chuyển hóa BMR vượt trội."
                )
                BodyTypeExplanationCard(
                    title = "8. Cơ bắp vận động viên (Athletic)",
                    tagColor = Color(0xFFEC4899),
                    desc = "BMI cao (> 24.0) do cơ bắp cực kỳ phát triển chứ không phải do mỡ. Thường gặp ở vận động viên hoặc người tập thể hình chuyên nghiệp."
                )
                BodyTypeExplanationCard(
                    title = "9. Thừa cân & Béo phì (Overweight / Obese)",
                    tagColor = ErrorRed,
                    desc = "BMI và lượng mỡ đều vượt mức tiêu chuẩn. Cần lập kế hoạch thâm hụt calo dinh dưỡng và tập luyện thường xuyên để bảo vệ tim mạch."
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clickable { onDismiss() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Đã hiểu",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * BottomSheet giải thích ý nghĩa các dòng Gợi ý kiểm soát cân nặng
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightSuggestionsInfoBottomSheet(
    onDismiss: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Gợi Ý Kiểm Soát Cân Nặng Là Gì?",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Các mục tiêu định hướng giúp bạn đạt được vóc dáng lý tưởng và sức khỏe bền vững nhất:",
                fontSize = 13.sp,
                color = textSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BodyTypeExplanationCard(
                    title = "Cân nặng tiêu chuẩn",
                    tagColor = CyanNeon,
                    desc = "Được tính toán dựa trên chiều cao của bạn theo chỉ số BMI lý tưởng (BMI = 22.0 theo chuẩn WHO: Cân nặng = 22.0 × Chiều cao²). Đây là mốc cân nặng tối ưu cho sức khỏe tim mạch và tuổi thọ."
                )
                BodyTypeExplanationCard(
                    title = "Kiểm soát cân nặng",
                    tagColor = Color(0xFFFF6E00),
                    desc = "Khoảng chênh lệch giữa cân nặng hiện tại và cân nặng tiêu chuẩn. Dấu (+) biểu thị bạn đang thiếu cân và cần tăng thêm; dấu (-) biểu thị bạn cần giảm cân để đạt mốc chuẩn."
                )
                BodyTypeExplanationCard(
                    title = "Kiểm soát mỡ",
                    tagColor = EnergyAmber,
                    desc = "Mục tiêu điều chỉnh lượng mỡ trong cơ thể. Khi tỷ lệ mỡ của bạn đã ở mức an toàn (< 10%), hệ thống sẽ đề xuất 'Giữ nguyên cân nặng' để tránh việc sụt giảm mỡ thiết yếu."
                )
                BodyTypeExplanationCard(
                    title = "Kiểm soát cơ bắp",
                    tagColor = SuccessGreen,
                    desc = "Khối lượng cơ bắp khuyến nghị tăng cường. Việc tăng cơ bắp sẽ nâng cao tỷ lệ trao đổi chất cơ bản (BMR), giúp cơ thể đốt mỡ tự nhiên ngay cả khi ngủ và tạo phom dáng săn chắc."
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clickable { onDismiss() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Đã hiểu",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BodyTypeExplanationCard(
    title: String,
    tagColor: Color,
    desc: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tagColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = desc,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }
    }
}
