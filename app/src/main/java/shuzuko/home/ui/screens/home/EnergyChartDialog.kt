package shuzuko.home.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen
import java.util.Calendar

@Composable
fun EnergyChartDialog(
    powerData: PowerMeterData?,
    dailyHistory: List<DailyEnergyRecord>,
    onDismiss: () -> Unit,
    onSyncHistory: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Theo ngày, 1: Theo tháng
    var isSpinning by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isSpinning) 360f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        finishedListener = { isSpinning = false },
        label = "syncRotation"
    )
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            ElectricBlue.copy(alpha = 0.45f),
                            CyanNeon.copy(alpha = 0.25f),
                            outlineBorder
                        )
                    ),
                    RoundedCornerShape(26.dp)
                ),
            shape = RoundedCornerShape(26.dp),
            color = surfaceColor,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(ElectricBlue.copy(alpha = 0.25f), CyanNeon.copy(alpha = 0.2f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = CyanNeon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Biểu Đồ Tiêu Thụ Điện",
                                color = textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Dữ liệu từ Home Assistant",
                                color = textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Nút đồng bộ lịch sử dạng icon tròn hiện đại
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cardColor.copy(alpha = 0.85f))
                                .border(1.dp, ElectricBlue.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    isSpinning = true
                                    onSyncHistory()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Đồng bộ dữ liệu",
                                tint = CyanNeon,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(rotation)
                            )
                        }

                        // Nút đóng hộp thoại
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cardColor.copy(alpha = 0.85f))
                                .border(1.dp, outlineBorder.copy(alpha = 0.6f), CircleShape)
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Đóng",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tab Switcher (Theo ngày / Theo tháng)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cardColor.copy(alpha = 0.6f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, outlineBorder.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                    ) {
                        // Tab 0: Theo ngày
                        val isDaySelected = selectedTab == 0
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = 0 },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDaySelected) ElectricBlue else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = if (isDaySelected) Color.White else textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Theo ngày",
                                    color = if (isDaySelected) Color.White else textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }

                        // Tab 1: Theo tháng
                        val isMonthSelected = selectedTab == 1
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = 1 },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMonthSelected) ElectricBlue else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = if (isMonthSelected) Color.White else textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Theo tháng",
                                    color = if (isMonthSelected) Color.White else textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isMonthSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tab Content
                if (selectedTab == 0) {
                    DailyChartContent(
                        powerData = powerData,
                        dailyHistory = dailyHistory,
                        onSyncHistory = onSyncHistory
                    )
                } else {
                    MonthlyChartContent(
                        powerData = powerData
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyChartContent(
    powerData: PowerMeterData?,
    dailyHistory: List<DailyEnergyRecord>,
    onSyncHistory: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    if (dailyHistory.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = CyanNeon,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Chưa có lịch sử các ngày",
                color = textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Bấm 'Đồng bộ' để tải dữ liệu lịch sử từ máy chủ Home Assistant về RAM.",
                color = textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElectricBlue,
                modifier = Modifier.clickable { onSyncHistory() }
            ) {
                Text(
                    text = "Đồng bộ ngay",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
        return
    }

    val todayZoneId = remember {
        try {
            java.time.ZoneId.systemDefault()
        } catch (_: Exception) {
            java.time.ZoneId.of("Asia/Ho_Chi_Minh")
        }
    }
    val todayDateStr = remember { java.time.LocalDate.now(todayZoneId).toString() }
    val yesterdayDateStr = remember { java.time.LocalDate.now(todayZoneId).minusDays(1).toString() }

    val liveTodayKwh = powerData?.todayKwh ?: 0.0
    val liveMonthKwh = powerData?.monthKwh ?: 0.0
    val pricingConfig = shuzuko.home.ShuzukoApplication.instance.preferencesManager.electricPricingFlow.collectAsState().value

    // Đồng bộ giá trị Hôm nay giữa lịch sử và cảm biến realtime (tiền điện theo đúng cấu hình giá đã chọn)
    val normalizedHistory = remember(dailyHistory, liveTodayKwh, liveMonthKwh, pricingConfig) {
        dailyHistory.map { rec ->
            val isToday = rec.date == todayDateStr || rec.dayLabel == "Hôm nay"
            if (isToday && liveTodayKwh > 0.0) {
                val effectiveKwh = maxOf(rec.kwhUsed, liveTodayKwh)
                rec.copy(
                    kwhUsed = effectiveKwh,
                    endKwh = effectiveKwh,
                    costVnd = shuzuko.home.domain.model.ElectricityCalculator.costForDay(
                        effectiveKwh, liveMonthKwh - effectiveKwh, pricingConfig
                    )
                )
            } else rec
        }
    }

    // Lấy 7 ngày gần nhất và đảo ngược để biểu đồ chạy từ quá khứ (trái) -> Hôm nay (phải)
    val chartItems = remember(normalizedHistory) {
        normalizedHistory.take(7).reversed()
    }
    var selectedRecord by remember(chartItems) {
        mutableStateOf(chartItems.lastOrNull())
    }

    val maxUsage = remember(chartItems) {
        (chartItems.maxOfOrNull { it.kwhUsed } ?: 1.0).coerceAtLeast(0.5)
    }
    val avgUsage = remember(chartItems) {
        val nonZeroItems = chartItems.filter { it.kwhUsed > 0.01 }
        if (nonZeroItems.isNotEmpty()) nonZeroItems.map { it.kwhUsed }.average() else if (chartItems.isNotEmpty()) chartItems.map { it.kwhUsed }.average() else 0.0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Summary 3 ô
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Hôm nay
                Surface(
                    modifier = Modifier.weight(1f),
                    color = cardColor.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Hôm nay", color = textSecondary, fontSize = 10.sp)
                        val displayTodayKwh = chartItems.lastOrNull()?.kwhUsed ?: liveTodayKwh
                        Text(
                            text = String.format(java.util.Locale.US, "%.2f kWh", displayTodayKwh),
                            color = CyanNeon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Trung bình ngày
                Surface(
                    modifier = Modifier.weight(1f),
                    color = cardColor.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Trung bình", color = textSecondary, fontSize = 10.sp)
                        Text(
                            text = String.format(java.util.Locale.US, "%.2f kWh", avgUsage),
                            color = textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Cao nhất
                Surface(
                    modifier = Modifier.weight(1f),
                    color = cardColor.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Cao nhất", color = textSecondary, fontSize = 10.sp)
                        Text(
                            text = String.format(java.util.Locale.US, "%.2f kWh", maxUsage),
                            color = EnergyAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Biểu đồ Cột Tương Tác (Interactive Bar Chart)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cardColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tiêu thụ 7 ngày gần nhất",
                            color = textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Chạm cột để xem chi tiết",
                            color = textSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Cột Biểu Đồ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        chartItems.forEach { record ->
                            val isSelected = selectedRecord?.date == record.date
                            val isNonZero = record.kwhUsed > 0.01
                            val isToday = record.date == todayDateStr || record.dayLabel == "Hôm nay"
                            val isYesterday = record.date == yesterdayDateStr || record.dayLabel == "Hôm qua"

                            val ratio = if (isNonZero) (record.kwhUsed / maxUsage).toFloat().coerceIn(0.06f, 1.0f) else 0f

                            val labelText = when {
                                isToday -> "H.nay"
                                isYesterday -> "H.qua"
                                else -> {
                                    try {
                                        val parts = record.date.split("-")
                                        if (parts.size == 3) "${parts[2]}/${parts[1]}" else record.dayLabel
                                    } catch (_: Exception) {
                                        record.dayLabel
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedRecord = record }
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                // 1. Số kWh trên đỉnh cột
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f", record.kwhUsed),
                                    color = if (isSelected) EnergyAmber else if (isNonZero) textPrimary else textSecondary.copy(alpha = 0.5f),
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected || isNonZero) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // 2. Khu vực cột Bar
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // Track nền mờ tham chiếu
                                    Box(
                                        modifier = Modifier
                                            .width(16.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                            .background(cardColor.copy(alpha = 0.35f))
                                    )

                                    // Bar chính
                                    Box(
                                        modifier = Modifier
                                            .width(if (isSelected) 18.dp else 16.dp)
                                            .fillMaxHeight(ratio)
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                            .background(
                                                if (isSelected) {
                                                    Brush.verticalGradient(listOf(EnergyAmber, Color(0xFFF97316)))
                                                } else if (isNonZero) {
                                                    Brush.verticalGradient(listOf(CyanNeon, ElectricBlue))
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            cardColor.copy(alpha = 0.9f),
                                                            textSecondary.copy(alpha = 0.25f)
                                                        )
                                                    )
                                                }
                                            )
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                                } else Modifier
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // 3. Nhãn ngày dưới chân cột
                                Text(
                                    text = labelText,
                                    color = if (isSelected) textPrimary else textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Thẻ Chi Tiết Của Ngày Được Chọn
        if (selectedRecord != null) {
            item {
                val current = selectedRecord!!
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricBlue.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = CyanNeon,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val formattedDate = try {
                                    val parts = current.date.split("-")
                                    if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else current.date
                                } catch (_: Exception) {
                                    current.date
                                }
                                Text(
                                    text = "${current.dayLabel} ($formattedDate)",
                                    color = textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = String.format(java.util.Locale.US, "%.2f kWh", current.kwhUsed),
                                color = CyanNeon,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (current.startKwh > 0 && current.endKwh > 0 && current.startKwh != current.endKwh) {
                                    "Chỉ số: ${String.format(java.util.Locale.US, "%.2f", current.startKwh)} → ${String.format(java.util.Locale.US, "%.2f", current.endKwh)} kWh"
                                } else {
                                    "Điện năng tiêu thụ: ${String.format(java.util.Locale.US, "%.2f", current.kwhUsed)} kWh"
                                },
                                color = textSecondary,
                                fontSize = 11.5.sp
                            )
                            if (current.costVnd > 0) {
                                Text(
                                    text = "Tiền điện: ~" + String.format(java.util.Locale.US, "%,d đ", current.costVnd),
                                    color = SuccessGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Danh Sách Chi Tiết Từng Ngày
        item {
            Text(
                text = "Danh sách chi tiết theo ngày",
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
        }

        items(normalizedHistory) { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedRecord = item },
                shape = RoundedCornerShape(12.dp),
                color = cardColor.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(1.dp, subBorder.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = item.dayLabel,
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val formattedItemDate = try {
                            val parts = item.date.split("-")
                            if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else item.date
                        } catch (_: Exception) {
                            item.date
                        }
                        Text(
                            text = formattedItemDate,
                            color = textSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.2f kWh", item.kwhUsed),
                            color = CyanNeon,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (item.costVnd > 0) {
                            Text(
                                text = String.format(java.util.Locale.US, "%,d đ", item.costVnd),
                                color = SuccessGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyChartContent(
    powerData: PowerMeterData?
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    val pricingConfig = shuzuko.home.ShuzukoApplication.instance.preferencesManager.electricPricingFlow.collectAsState().value
    val monthKwh = powerData?.monthKwh ?: 0.0
    val monthCost = powerData?.estimatedCostVnd ?: shuzuko.home.domain.model.ElectricityCalculator.calculateCost(monthKwh, pricingConfig)
    val totalKwh = powerData?.totalEnergyKwh ?: 0.0

    val currentDayOfMonth = remember {
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    }
    val totalDaysInMonth = remember {
        Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    val projectedKwh = if (currentDayOfMonth > 0) (monthKwh / currentDayOfMonth) * totalDaysInMonth else monthKwh
    val projectedCost = shuzuko.home.domain.model.ElectricityCalculator.calculateCost(projectedKwh, pricingConfig)
    val dailyAvgKwh = if (currentDayOfMonth > 0) monthKwh / currentDayOfMonth else monthKwh
    // Chi phí trung bình/ngày = hoá đơn tháng tới nay chia số ngày (không tính lại như thể mỗi ngày đều ở bậc 1)
    val dailyAvgCost = if (currentDayOfMonth > 0) monthCost / currentDayOfMonth else monthCost

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Thống Kê Tháng Này
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cardColor.copy(alpha = 0.6f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(EnergyAmber.copy(alpha = 0.4f), CyanNeon.copy(alpha = 0.3f)))
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Điện tiêu thụ tháng này",
                                color = textSecondary,
                                fontSize = 11.sp
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format("%.1f", monthKwh),
                                    color = textPrimary,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "kWh",
                                    color = CyanNeon,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (pricingConfig.mode == shuzuko.home.domain.model.ElectricityPricingMode.EVN_TIER) "Tiền điện (Bậc thang EVN)" else "Tiền điện (${String.format(java.util.Locale.US, "%,d", pricingConfig.fixedPricePerKwh.toLong())} đ/kWh)",
                                color = textSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = String.format("%,d đ", monthCost),
                                color = SuccessGreen,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Dòng thông số phụ: Dự báo cuối tháng & Chỉ số công tơ
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Dự kiến cả tháng: ~${String.format("%,d đ", projectedCost)} (~${String.format("%.1f", projectedKwh)} kWh)",
                            color = textSecondary,
                            fontSize = 10.5.sp
                        )
                        Text(
                            text = "Chỉ số công tơ: ${String.format("%.2f", totalKwh)} kWh",
                            color = ElectricBlue,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Bảng Kê Chi Tiết Tiền Điện Phòng Trọ
        item {
            Text(
                text = "Bảng kê tiền điện phòng trọ",
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cardColor.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Đơn giá điện
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (pricingConfig.mode == shuzuko.home.domain.model.ElectricityPricingMode.EVN_TIER) "Cách tính giá điện" else "Đơn giá cố định",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (pricingConfig.mode == shuzuko.home.domain.model.ElectricityPricingMode.EVN_TIER) "Bậc thang sinh hoạt EVN" else "${String.format(java.util.Locale.US, "%,d", pricingConfig.fixedPricePerKwh.toLong())} đ / số",
                            color = EnergyAmber,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 2. Số điện tháng này
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Điện năng đã dùng",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = String.format("%.2f kWh", monthKwh),
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 3. Bình quân mỗi ngày
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chi phí bình quân ngày",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "~${String.format("%,d đ", dailyAvgCost)} / ngày (${String.format("%.2f", dailyAvgKwh)} kWh)",
                            color = CyanNeon,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // 4. Tiến độ chu kỳ tháng
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chu kỳ ngày trong tháng",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Ngày $currentDayOfMonth / $totalDaysInMonth",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(subBorder.copy(alpha = 0.5f))
                    )

                    // Tổng tiền điện tháng
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tổng tiền điện tạm tính",
                            color = textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format("%,d đ", monthCost),
                            color = SuccessGreen,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Mức Độ Tiêu Thụ Trong Tháng
        item {
            Text(
                text = "Mức độ chi tiêu điện trong tháng",
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        item {
            val brackets = listOf(
                Pair("Tiết kiệm (< 100 kWh)", 100.0 to SuccessGreen),
                Pair("Trung bình (100 - 200 kWh)", 200.0 to CyanNeon),
                Pair("Cao - Bật máy lạnh (200 - 300 kWh)", 300.0 to EnergyAmber),
                Pair("Rất cao (> 300 kWh)", 400.0 to ErrorRed)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cardColor.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val progressRatio = (monthKwh / 300.0).coerceIn(0.02, 1.0).toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                monthKwh < 100 -> "Mức hiện tại: Tiết kiệm"
                                monthKwh < 200 -> "Mức hiện tại: Trung bình"
                                monthKwh < 300 -> "Mức hiện tại: Tiêu thụ cao (Máy lạnh)"
                                else -> "Mức hiện tại: Rất cao"
                            },
                            color = when {
                                monthKwh < 100 -> SuccessGreen
                                monthKwh < 200 -> CyanNeon
                                monthKwh < 300 -> EnergyAmber
                                else -> ErrorRed
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${String.format("%.1f", monthKwh)} / 300 kWh",
                            color = textSecondary,
                            fontSize = 11.sp
                        )
                    }

                    // Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(subBorder.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressRatio)
                                .height(8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SuccessGreen, CyanNeon, EnergyAmber, ErrorRed)
                                    )
                                )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "0 kWh\n(0 đ)", color = textSecondary, fontSize = 9.sp)
                        Text(text = "100 kWh\n(380k)", color = textSecondary, fontSize = 9.sp, textAlign = TextAlign.Center)
                        Text(text = "200 kWh\n(760k)", color = textSecondary, fontSize = 9.sp, textAlign = TextAlign.Center)
                        Text(text = "300+ kWh\n(1.14tr+)", color = textSecondary, fontSize = 9.sp, textAlign = TextAlign.End)
                    }
                }
            }
        }

        item {
            Text(
                text = "* Tiền điện được tính cố định theo công thức: Số kWh × 3.800 đ. Không áp dụng bậc thang lũy tiến EVN hay phát sinh thuế VAT.",
                color = textSecondary.copy(alpha = 0.7f),
                fontSize = 10.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
        }
    }
}
