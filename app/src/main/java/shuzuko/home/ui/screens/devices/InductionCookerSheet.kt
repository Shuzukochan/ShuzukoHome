package shuzuko.home.ui.screens.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.InductionCookerData
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

/** Màu nhấn theo trạng thái bếp từ. */
fun cookerStatusColor(cooker: InductionCookerData): Color = when {
    !cooker.isAvailable || cooker.hasFault -> ErrorRed
    cooker.isNoPan -> EnergyAmber
    cooker.isCooking -> EnergyAmber
    cooker.isPaused || cooker.isStopping -> CyanNeon
    cooker.isComplete -> SuccessGreen
    else -> SuccessGreen
}

/** Dòng chính nổi bật trên thẻ đang hoạt động. */
fun cookerPrimaryText(cooker: InductionCookerData): String = when {
    cooker.hasFault -> cooker.fault?.takeIf { !it.equals("NONE", true) } ?: "Bếp đang báo lỗi"
    cooker.isNoPan -> "Không phát hiện nồi"
    cooker.isComplete -> "Đã nấu xong"
    cooker.isTempMode -> "Nhiệt đặt ${cooker.targetTempC ?: "--"}°C"
    else -> {
        val actual = cooker.actualPowerLevel
        val target = cooker.targetPowerLevel
        when {
            actual != null && target != null && actual != target -> "Mức lửa $actual / $target"
            target != null -> "Mức lửa $target"
            actual != null -> "Mức lửa $actual"
            else -> cooker.statusLabel
        }
    }
}

/** Dòng phụ tóm tắt nhanh: nhiệt đáy nồi, hẹn giờ, IGBT... */
fun cookerQuickStats(cooker: InductionCookerData): String {
    val parts = mutableListOf<String>()
    cooker.panTempC?.let { parts.add("Đáy nồi $it°C") }
    cooker.formattedTimerLeft?.let { parts.add("Còn $it") }
    if (parts.size < 2) cooker.igbtTempC?.let { parts.add("IGBT $it°C") }
    if (parts.size < 2) cooker.voltageV?.let { parts.add("$it V") }
    return parts.joinToString(" · ").ifBlank { cooker.modeLabel }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InductionCookerSheet(
    cooker: InductionCookerData,
    onDismiss: () -> Unit
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val accent = cookerStatusColor(cooker)

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmStop by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            // Tiêu đề
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(cooker.name, color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(cooker.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                cooker.hasPan?.let { hasPan ->
                    val panColor = if (hasPan) SuccessGreen else EnergyAmber
                    Text(
                        text = if (hasPan) "Có nồi" else "Không nồi",
                        color = panColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(panColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            if (!cooker.isAvailable) {
                CookerInfoBox(
                    "Home Assistant đang không kết nối được với bếp từ. Kiểm tra bếp đã cắm điện và kết nối Wi-Fi/MQTT.",
                    ErrorRed
                )
            } else {
                // Thẻ trạng thái chính
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent.copy(alpha = 0.10f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(cooker.modeLabel, color = textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (cooker.isActive) cookerPrimaryText(cooker) else cooker.statusLabel,
                        color = textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    val timer = cooker.formattedTimerLeft
                    if (timer != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Hẹn giờ còn lại: $timer",
                                color = textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (!cooker.isTempMode) {
                        val level = (cooker.actualPowerLevel ?: cooker.targetPowerLevel ?: 0).coerceIn(0, 99)
                        if (cooker.isCooking || level > 0) {
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { (level / 99f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = accent,
                                trackColor = accent.copy(alpha = 0.18f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Mức lửa thực: ${cooker.actualPowerLevel ?: "--"} / 99 · Đặt: ${cooker.targetPowerLevel ?: "--"}",
                                color = textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Nhiệt độ đặt: ${cooker.targetTempC ?: "--"}°C · Mức lửa thực: ${cooker.actualPowerLevel ?: "--"}",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (cooker.hasFault) {
                    Spacer(Modifier.height(12.dp))
                    CookerInfoBox(
                        "Bếp đang báo lỗi: ${cooker.fault ?: "FAULT"}. Kiểm tra bếp và nguồn điện ngay.",
                        ErrorRed
                    )
                } else if (cooker.isNoPan) {
                    Spacer(Modifier.height(12.dp))
                    CookerInfoBox(
                        "Bếp không phát hiện nồi (hoặc nồi không tương thích từ). Đặt nồi lên mặt bếp hoặc bấm Dừng nấu.",
                        EnergyAmber
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text("Thông số cảm biến", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))

                // Lưới cảm biến 2x2
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        icon = Icons.Rounded.Thermostat,
                        tint = EnergyAmber,
                        label = "Đáy nồi",
                        value = cooker.panTempC?.let { "$it°C" } ?: "--",
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        icon = Icons.Rounded.Memory,
                        tint = if ((cooker.igbtTempC ?: 0) >= 80) ErrorRed else CyanNeon,
                        label = "Nhiệt IGBT",
                        value = cooker.igbtTempC?.let { "$it°C" } ?: "--",
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        icon = Icons.Rounded.Bolt,
                        tint = ElectricBlue,
                        label = "Điện áp",
                        value = cooker.voltageV?.let { "$it V" } ?: "--",
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        icon = Icons.Rounded.Speed,
                        tint = SuccessGreen,
                        label = "Phản hồi tải R21",
                        value = cooker.loadFeedback?.toString() ?: "--",
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (cooker.stopButtonId != null) {
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { confirmStop = true },
                        enabled = !busy && cooker.canStop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorRed,
                            contentColor = Color.White,
                            disabledContainerColor = ErrorRed.copy(alpha = 0.2f),
                            disabledContentColor = textSecondary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                busy -> "Đang gửi lệnh dừng..."
                                cooker.canStop -> "Dừng nấu ngay"
                                else -> "Bếp đang không nấu"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            error?.let {
                Spacer(Modifier.height(12.dp))
                CookerInfoBox(it, ErrorRed)
            }
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("Dừng bếp từ?", fontWeight = FontWeight.Bold) },
            text = { Text("Gửi lệnh dừng nấu ngay tới ${cooker.name}.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    scope.launch {
                        busy = true
                        error = null
                        val r = haRepo.stopInductionCooker()
                        if (r.isFailure) error = r.exceptionOrNull()?.message ?: "Không gửi được lệnh dừng bếp"
                        busy = false
                    }
                }) { Text("Dừng nấu", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text("Huỷ") } }
        )
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    cardColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = textSecondary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, color = textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun CookerInfoBox(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(12.dp)
    )
}
