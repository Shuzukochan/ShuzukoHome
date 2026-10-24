package shuzuko.home.ui.screens.health

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.domain.model.ScaleWeightRecord
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.SuccessGreen

@Composable
fun ScaleScreen(
    onNavigateBack: () -> Unit = {}
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val authRepo = ShuzukoApplication.instance.authRepository
    val scope = rememberCoroutineScope()

    val scaleData by haRepo.scaleDataFlow.collectAsState()
    val user by authRepo.getCurrentUser().collectAsState(initial = null)

    var showWeightReport by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }

    val data = scaleData ?: MijiaScaleData()
    val scrollState = rememberScrollState()

    // Smooth continuous spin when syncing
    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C1017))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cân Mijia S400",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 3.dp)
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
                            color = Color(0xFF8F9CAE)
                        )
                    }
                }

                // Sync button to immediately refresh Home Assistant data
                IconButton(
                    onClick = {
                        if (!isSyncing) {
                            scope.launch {
                                isSyncing = true
                                haRepo.syncAll()
                                isSyncing = false
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF181E2A))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Làm mới dữ liệu từ Home Assistant",
                        tint = if (isSyncing) CyanNeon else Color.White,
                        modifier = Modifier
                            .size(20.dp)
                            .then(if (isSyncing) Modifier.rotate(spinAngle) else Modifier)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // User Switcher Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF181E2A))
                    .border(1.dp, Color(0xFF263042), RoundedCornerShape(20.dp))
                    .clickable { /* Switch user */ }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF242C3D)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = CyanNeon,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = user?.displayName?.ifBlank { "Shuzuko" } ?: "Shuzuko",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Chạm để chuyển người dùng",
                        fontSize = 10.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = CyanNeon,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Giant Hero Weight Display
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
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = (-2).sp
                    )
                    Text(
                        text = ".$decPart",
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "kg",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF8F9CAE),
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }

                // Date in dd/MM/yyyy HH:mm format
                Text(
                    text = data.formattedMeasuredTime,
                    fontSize = 13.sp,
                    color = Color(0xFF8F9CAE)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${data.weightStatus} | Tăng ${data.weightChangeDiffKg}kg so với ${data.weightChangeDays} ngày trước",
                    fontSize = 13.sp,
                    color = Color(0xFFB0BDD0)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Weight Trend Chart
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141924)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF222B3D))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    WeightTrendChart(
                        records = data.trendHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Dates row in dd/MM format
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        data.trendHistory.forEach { rec ->
                            Text(
                                text = rec.dateLabel,
                                fontSize = 11.sp,
                                color = Color(0xFF6B788E)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Home Assistant Live Sync Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SuccessGreen.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Dữ liệu Home Assistant",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "Lần cân gần nhất: ${data.formattedMeasuredTime}",
                                fontSize = 11.sp,
                                color = Color(0xFF8F9CAE)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSyncing) ElectricBlue.copy(alpha = 0.2f) else Color(0xFF242C3D),
                        modifier = Modifier.clickable(enabled = !isSyncing) {
                            scope.launch {
                                isSyncing = true
                                haRepo.syncAll()
                                isSyncing = false
                            }
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Đồng bộ",
                                tint = if (isSyncing) CyanNeon else Color.White,
                                modifier = Modifier
                                    .size(15.dp)
                                    .then(if (isSyncing) Modifier.rotate(spinAngle) else Modifier)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isSyncing) "Đang tải..." else "Làm mới",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Core Summary Metrics Card (BMI, Body fat %, Muscle mass)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "${data.bmi}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "BMI",
                                fontSize = 12.sp,
                                color = Color(0xFF8F9CAE)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${data.bodyFatPercentage}%",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Tỷ lệ mỡ",
                                fontSize = 12.sp,
                                color = Color(0xFF8F9CAE)
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${data.muscleMassKg} kg",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Khối lượng cơ",
                                fontSize = 12.sp,
                                color = Color(0xFF8F9CAE)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // View Report Button
                    Button(
                        onClick = { showWeightReport = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF242C3D)
                        )
                    ) {
                        Text(
                            text = "Xem báo cáo chi tiết",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // History & Detailed Analysis Navigation Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showWeightReport = true },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ElectricBlue.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                contentDescription = null,
                                tint = CyanNeon,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Lịch sử đo & Báo cáo thể chất",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Chi tiết 12 chỉ số, ma trận thể hình & lời khuyên",
                                fontSize = 12.sp,
                                color = Color(0xFF8F9CAE)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xFF8F9CAE),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom padding for floating navigation bar
            Spacer(modifier = Modifier.height(96.dp))
        }

        // Detailed Weight Report Dialog/Screen
        if (showWeightReport) {
            WeightReportDialog(
                scaleData = data,
                userName = user?.displayName ?: "Shuzuko",
                onDismiss = { showWeightReport = false }
            )
        }
    }
}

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

        // Draw horizontal grid lines
        for (i in 0..3) {
            val y = h * (i / 3f)
            drawLine(
                color = Color(0xFF1E2838),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Draw gradient fill under curve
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

        // Draw smooth line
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

        // Draw glowing point at the last reading (current weight)
        val lastPoint = points.last()
        drawCircle(
            color = CyanNeon.copy(alpha = 0.3f),
            radius = 12.dp.toPx(),
            center = lastPoint
        )
        drawCircle(
            color = Color.White,
            radius = 5.dp.toPx(),
            center = lastPoint
        )
    }
}
