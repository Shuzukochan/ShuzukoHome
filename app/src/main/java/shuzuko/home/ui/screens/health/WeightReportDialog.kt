package shuzuko.home.ui.screens.health

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import shuzuko.home.domain.model.MijiaScaleData
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.SuccessGreen

@Composable
fun WeightReportDialog(
    scaleData: MijiaScaleData,
    userName: String = "Shuzuko",
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val scrollState = rememberScrollState()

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
                // Top App Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E2433))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = Color.White
                        )
                    }

                    Text(
                        text = "Báo cáo thể chất",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    IconButton(
                        onClick = { /* Share report */ },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E2433))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Chia sẻ",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Profile Chip & Time
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF242C3D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = CyanNeon,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (userName.isNotBlank()) userName else "Shuzuko",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = scaleData.formattedMeasuredTime,
                            fontSize = 12.sp,
                            color = Color(0xFF8F9CAE)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Hero Weight & Status
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val intPart = scaleData.weightKg.toInt()
                        val decPart = ((scaleData.weightKg - intPart) * 10).toInt()
                        Text(
                            text = "$intPart",
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (-1).sp
                        )
                        Text(
                            text = ".$decPart",
                            fontSize = 44.sp,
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
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Text(
                        text = scaleData.weightStatus,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF5AC8FA),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 1. Thẻ Điểm thể chất (Body Score Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Điểm thể chất (Body score)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF8F9CAE)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${scaleData.bodyScore}",
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "điểm",
                                fontSize = 16.sp,
                                color = Color(0xFF8F9CAE),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = scaleData.bodyScoreAdvice,
                            fontSize = 13.sp,
                            color = Color(0xFFB0BDD0),
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // BMI & Fat percentage clickable rows
                        MetricRow(
                            label = "Chỉ số BMI",
                            value = "${scaleData.bmi}",
                            status = "Thiếu cân",
                            statusColor = Color(0xFF5AC8FA)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        MetricRow(
                            label = "Tỷ lệ mỡ cơ thể",
                            value = "${scaleData.bodyFatPercentage}%",
                            status = "Thấp",
                            statusColor = Color(0xFF5AC8FA)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Thẻ Thành phần cơ thể (Body Composition Card with Human Silhouette)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Thành phần cơ thể (Body composition)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF8F9CAE)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Body Silhouette Visualizer
                            BodySilhouetteGraphic(
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(160.dp)
                            )

                            Spacer(modifier = Modifier.width(20.dp))

                            // 4 Key Mass components
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CompositionItem(
                                    label = "Khối lượng nước",
                                    value = "${scaleData.bodyWaterMassKg} kg",
                                    indicatorColor = CyanNeon
                                )
                                CompositionItem(
                                    label = "Khối lượng mỡ",
                                    value = "${scaleData.fatMassKg} kg",
                                    indicatorColor = Color(0xFFFF9500)
                                )
                                CompositionItem(
                                    label = "Khoáng chất xương",
                                    value = "${scaleData.boneMineralMassKg} kg",
                                    indicatorColor = Color(0xFF34C759)
                                )
                                CompositionItem(
                                    label = "Khối lượng đạm",
                                    value = "${scaleData.proteinMassKg} kg",
                                    indicatorColor = Color(0xFF5856D6)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Grid 12 chỉ số chuyên sâu (2 cột thẻ)
                Text(
                    text = "Chỉ số chi tiết cơ thể",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                val details = listOf(
                    Triple("Khối lượng cơ", "${scaleData.muscleMassKg} kg", "Chuẩn"),
                    Triple("Tỷ lệ cơ", "${scaleData.musclePercentage}%", "Chuẩn"),
                    Triple("Nước trong cơ thể", "${scaleData.bodyWaterPercentage}%", "Chuẩn"),
                    Triple("Tỷ lệ đạm", "${scaleData.proteinPercentage}%", "Chuẩn"),
                    Triple("Tỷ lệ khoáng xương", "${scaleData.boneMineralPercentage}%", "Bình thường"),
                    Triple("Cơ xương", "${scaleData.skeletalMuscleMassKg} kg", "Chuẩn"),
                    Triple("Mỡ nội tạng", "${scaleData.visceralFatRating}", "Tốt"),
                    Triple("Trao đổi chất (BMR)", "${scaleData.bmrKcal} kcal", "Bình thường"),
                    Triple("Tỷ lệ eo - hông", "${scaleData.waistToHipRatio}", "Vượt chuẩn"),
                    Triple("Tuổi sinh học", "${scaleData.bodyAgeYears} tuổi", "Bình thường"),
                    Triple("Trọng lượng không mỡ", "${scaleData.fatFreeBodyWeightKg} kg", "Chuẩn"),
                    Triple("Nhịp tim tĩnh", "${scaleData.heartRateBpm} bpm", "Bình thường")
                )

                for (i in details.indices step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DetailMetricCard(
                            title = details[i].first,
                            value = details[i].second,
                            status = details[i].third,
                            modifier = Modifier.weight(1f)
                        )
                        if (i + 1 < details.size) {
                            DetailMetricCard(
                                title = details[i + 1].first,
                                value = details[i + 1].second,
                                status = details[i + 1].third,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Ma trận phân loại thể trạng (Body Type Matrix)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Phân loại thể trạng (Body type)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF8F9CAE)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color(0xFF8F9CAE),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Body Type Matrix Grid
                        BodyTypeMatrix(highlightedType = scaleData.bodyType)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Thẻ Gợi ý kiểm soát cân nặng (Weight suggestions)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Gợi ý kiểm soát cân nặng (Weight suggestions)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF8F9CAE)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color(0xFF8F9CAE),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        SuggestionRow(
                            icon = Icons.Rounded.MonitorWeight,
                            label = "Cân nặng tiêu chuẩn",
                            value = "${scaleData.standardWeightKg} kg"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SuggestionRow(
                            icon = Icons.Rounded.MonitorWeight,
                            label = "Mục tiêu cân nặng",
                            value = "+${scaleData.weightControlKg} kg",
                            highlightColor = EnergyAmber
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SuggestionRow(
                            icon = Icons.Rounded.WaterDrop,
                            label = "Kiểm soát lượng mỡ",
                            value = scaleData.fatControl
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SuggestionRow(
                            icon = Icons.Rounded.FitnessCenter,
                            label = "Tăng cường cơ bắp",
                            value = "+${scaleData.muscleControlKg} kg",
                            highlightColor = CyanNeon
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Disclaimer Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Miễn trừ trách nhiệm: Kết quả phân tích mang tính chất tham khảo dựa trên thuật toán đo trở kháng sinh học BIA, không thay thế cho chẩn đoán y tế.",
                        fontSize = 11.sp,
                        color = Color(0xFF6B788E),
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Nguồn dữ liệu: Mijia Body Composition Scale S400",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF8F9CAE),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
    status: String,
    statusColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = Color(0xFF8F9CAE)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = status,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF6B788E),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CompositionItem(
    label: String,
    value: String,
    indicatorColor: Color
) {
    Column {
        Text(
            text = value,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color(0xFF8F9CAE)
            )
        }
    }
}

@Composable
private fun DetailMetricCard(
    title: String,
    value: String,
    status: String,
    modifier: Modifier = Modifier
) {
    val statusColor = when (status) {
        "Vượt chuẩn" -> Color(0xFFFF9500)
        "Thấp", "Thiếu cân" -> Color(0xFF5AC8FA)
        else -> Color(0xFF34C759)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                color = Color(0xFF8F9CAE)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = statusColor
            )
        }
    }
}

@Composable
private fun SuggestionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    highlightColor: Color = Color.White
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF242C3D)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF8F9CAE),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                fontSize = 14.sp,
                color = Color(0xFFB0BDD0)
            )
        }

        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = highlightColor
        )
    }
}

@Composable
private fun BodyTypeMatrix(highlightedType: String = "Lean") {
    val isLean = highlightedType.equals("Lean", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF121620))
            .padding(12.dp)
    ) {
        // Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MatrixCell(text = "Cơ bắp VĐV\n(Athletic)", modifier = Modifier.weight(1.2f))
            MatrixCell(text = "Thừa cân\n(Overweight)", modifier = Modifier.weight(1f))
            MatrixCell(text = "Béo phì\n(Obese)", modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))

        // Row 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MatrixCell(text = "Cơ bắp\n(Muscular)", modifier = Modifier.weight(1.2f))
            MatrixCell(text = "Cân đối\n(Fit)", modifier = Modifier.weight(1f))
            MatrixCell(text = "Thừa cân\n(Overweight)", modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))

        // Row 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MatrixCell(text = "Mảnh & Cơ\n(Slim & muscular)", modifier = Modifier.weight(1.2f))
            MatrixCell(text = "Mảnh mai\n(Slim)", modifier = Modifier.weight(1f))
            MatrixCell(text = "Béo phì ẩn\n(Invisibly obese)", modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))

        // Row 4 (Lean is highlighted!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MatrixCell(
                text = "Gầy mảnh khảnh\n(Lean)",
                isHighlighted = isLean,
                modifier = Modifier.weight(1.2f)
            )
            MatrixCell(
                text = "Thiếu cân\n(Underweight)",
                isHighlighted = !isLean && highlightedType.contains("Under", ignoreCase = true),
                modifier = Modifier.weight(2f)
            )
        }
    }
}

@Composable
private fun MatrixCell(
    text: String,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isHighlighted) Color(0xFFFF6E00) else Color(0xFF1E2433)
    val textColor = if (isHighlighted) Color.White else Color(0xFF8F9CAE)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp
        )
    }
}

@Composable
private fun BodySilhouetteGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Head
        drawCircle(
            color = Color(0xFF1E2F4A),
            radius = w * 0.16f,
            center = Offset(w * 0.5f, h * 0.12f)
        )

        // Neck
        drawRect(
            color = Color(0xFF1E2F4A),
            topLeft = Offset(w * 0.44f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.05f)
        )

        // Torso / Upper Body (Water level gradient)
        val bodyPath = Path().apply {
            moveTo(w * 0.22f, h * 0.27f)
            lineTo(w * 0.78f, h * 0.27f)
            lineTo(w * 0.72f, h * 0.60f)
            lineTo(w * 0.28f, h * 0.60f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1B3B6F), Color(0xFF007AFF))
            )
        )

        // Arms
        drawRoundRect(
            color = Color(0xFF1E2F4A),
            topLeft = Offset(w * 0.12f, h * 0.28f),
            size = Size(w * 0.10f, h * 0.38f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF1E2F4A),
            topLeft = Offset(w * 0.78f, h * 0.28f),
            size = Size(w * 0.10f, h * 0.38f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        // Legs
        drawRoundRect(
            color = Color(0xFF005BB5),
            topLeft = Offset(w * 0.28f, h * 0.60f),
            size = Size(w * 0.18f, h * 0.38f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF005BB5),
            topLeft = Offset(w * 0.54f, h * 0.60f),
            size = Size(w * 0.18f, h * 0.38f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        // Water level line inside body
        drawLine(
            color = CyanNeon,
            start = Offset(w * 0.26f, h * 0.44f),
            end = Offset(w * 0.74f, h * 0.44f),
            strokeWidth = 2.dp.toPx()
        )
    }
}
