package shuzuko.home.ui.screens.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.PcData
import shuzuko.home.domain.model.PcMediaCommand
import shuzuko.home.domain.model.PcPowerAction
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen
import java.util.Locale

/** Màu nhấn theo trạng thái máy tính. */
fun pcStatusColor(pc: PcData): Color = when {
    pc.isWaking || pc.isShuttingDown || pc.pendingAction == PcPowerAction.RESTART -> EnergyAmber
    pc.isOnline -> SuccessGreen
    else -> Color(0xFF94A3B8)
}

/** "CPU 27% · RAM 57% · GPU 3%" khi máy đang bật và có số liệu. */
fun pcQuickStats(pc: PcData): String? {
    if (!pc.bridgeConnected) return null
    val parts = listOfNotNull(
        pc.cpuLoad?.let { "CPU ${it.roundToIntStr()}%" },
        pc.memoryUsedPercent?.let { "RAM ${it.roundToIntStr()}%" },
        pc.gpuUsage?.let { "GPU ${it.roundToIntStr()}%" }
    )
    return parts.joinToString(" · ").takeIf { it.isNotBlank() }
}

private fun Double.roundToIntStr(): String = Math.round(this).toString()

/** "3 ngày 4 giờ", "5 giờ 12 phút", "8 phút". */
private fun uptimeText(bootMs: Long?): String? {
    val boot = bootMs ?: return null
    val min = ((System.currentTimeMillis() - boot) / 60_000).coerceAtLeast(0)
    val d = min / 1440
    val h = (min % 1440) / 60
    val m = min % 60
    return when {
        d > 0 -> "$d ngày $h giờ"
        h > 0 -> "$h giờ $m phút"
        else -> "$m phút"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PcSheet(pc: PcData, onDismiss: () -> Unit) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val accent = pcStatusColor(pc)

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<PcPowerAction?>(null) }

    fun run(action: suspend () -> Result<Boolean>) {
        scope.launch {
            busy = true
            error = null
            val r = action()
            if (r.isFailure) error = r.exceptionOrNull()?.message ?: "Không gửi được lệnh tới máy tính"
            busy = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            // ---- Tiêu đề ----
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Computer, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(pc.name, color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(pc.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                if (busy || pc.isWaking || pc.isShuttingDown) {
                    CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(18.dp))

            when {
                // ---- Máy đang tắt ----
                !pc.isOnline -> {
                    if (pc.canWake) {
                        Button(
                            onClick = { run { haRepo.pcPower(PcPowerAction.WAKE) } },
                            enabled = !busy && !pc.isWaking,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (pc.isWaking) "Đang bật máy…" else "Bật máy tính", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (pc.isWaking) "Đã gửi lệnh bật. Máy thường cần 20–60 giây để khởi động xong."
                            else "Máy sẽ được đánh thức qua mạng LAN (Wake on LAN).",
                            color = textSecondary, fontSize = 13.sp
                        )
                    } else {
                        PcInfoBox("Chưa cài Wake on LAN cho máy này trên Home Assistant nên chưa bật từ xa được.", EnergyAmber)
                    }
                }

                else -> {
                    if (!pc.bridgeConnected) {
                        PcInfoBox(
                            "Máy đang bật nhưng System Bridge chưa chạy nên chưa xem thông số hay điều khiển được. " +
                                "Mở System Bridge trên máy tính.",
                            EnergyAmber
                        )
                        Spacer(Modifier.height(14.dp))
                    }

                    // ---- Thông số ----
                    if (pc.bridgeConnected) {
                        val tiles = listOfNotNull(
                            StatTile("CPU", pc.cpuLoad?.let { "${it.roundToIntStr()}%" },
                                listOfNotNull(pc.cpuTempC?.let { "${it.roundToIntStr()}°C" },
                                    pc.cpuSpeedGhz?.let { String.format(Locale.US, "%.1f GHz", it) }).joinToString(" · "), ElectricBlue),
                            StatTile("RAM", pc.memoryUsedPercent?.let { "${it.roundToIntStr()}%" },
                                pc.memoryFreeGb?.let { String.format(Locale.US, "Còn trống %.1f GB", it) } ?: "", CyanNeon),
                            pc.gpuName?.let {
                                StatTile("GPU", pc.gpuUsage?.let { u -> "${u.roundToIntStr()}%" },
                                    listOfNotNull(pc.gpuTempC?.let { t -> "${t.roundToIntStr()}°C" },
                                        pc.gpuPowerW?.let { w -> "${w.roundToIntStr()} W" }).joinToString(" · ").ifBlank { it }, SuccessGreen)
                            },
                            StatTile("Ổ C", pc.diskCUsedPercent?.let { "${it.roundToIntStr()}%" }, "đã dùng", EnergyAmber),
                            StatTile("Đã bật", uptimeText(pc.bootTimeMs), pc.processes?.let { "$it tiến trình" } ?: "", textSecondary)
                        )
                        tiles.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { StatCard(it, cardColor, textPrimary, textSecondary, Modifier.weight(1f)) }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    // ---- Media đang phát ----
                    if (pc.hasMedia) {
                        Spacer(Modifier.height(4.dp))
                        MediaCard(pc, cardColor, textPrimary, textSecondary) { cmd -> run { haRepo.pcMedia(cmd) } }
                        Spacer(Modifier.height(14.dp))
                    }

                    // ---- Nguồn ----
                    if (pc.canControl) {
                        Text("Điều khiển", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        val actions = listOf(
                            PcPowerAction.SLEEP to Icons.Rounded.Bedtime,
                            PcPowerAction.LOCK to Icons.Rounded.Lock,
                            PcPowerAction.RESTART to Icons.Rounded.RestartAlt,
                            PcPowerAction.SHUTDOWN to Icons.Rounded.PowerSettingsNew,
                            PcPowerAction.HIBERNATE to Icons.Rounded.AcUnit,
                            PcPowerAction.LOGOUT to Icons.AutoMirrored.Rounded.Logout
                        )
                        actions.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { (action, icon) ->
                                    val color = if (action == PcPowerAction.SHUTDOWN) ErrorRed else ElectricBlue
                                    PowerTile(action.label, icon, color, cardColor, enabled = !busy, modifier = Modifier.weight(1f)) {
                                        if (action == PcPowerAction.LOCK) run { haRepo.pcPower(action) } else confirm = action
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            error?.let {
                Spacer(Modifier.height(6.dp))
                PcInfoBox(it, ErrorRed)
            }
        }
    }

    confirm?.let { action ->
        val text = when (action) {
            PcPowerAction.SHUTDOWN -> "Máy tính sẽ tắt hẳn. Những gì chưa lưu có thể bị mất."
            PcPowerAction.RESTART -> "Máy tính sẽ khởi động lại. Những gì chưa lưu có thể bị mất."
            PcPowerAction.LOGOUT -> "Tài khoản Windows sẽ đăng xuất và đóng mọi ứng dụng đang mở."
            PcPowerAction.SLEEP -> "Máy sẽ chuyển sang chế độ ngủ. Có thể bật lại bằng nút Bật máy."
            PcPowerAction.HIBERNATE -> "Máy sẽ lưu phiên làm việc rồi tắt (ngủ đông). Có thể bật lại bằng nút Bật máy."
            else -> ""
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("${action.label}?", fontWeight = FontWeight.Bold) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    run { haRepo.pcPower(action) }
                }) {
                    Text(action.label, color = if (action == PcPowerAction.SHUTDOWN) ErrorRed else ElectricBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Huỷ") } }
        )
    }
}

private data class StatTile(val label: String, val value: String?, val detail: String, val color: Color)

@Composable
private fun StatCard(tile: StatTile, cardColor: Color, textPrimary: Color, textSecondary: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(tile.color))
            Spacer(Modifier.width(6.dp))
            Text(tile.label, color = textSecondary, fontSize = 13.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(tile.value ?: "--", color = textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        if (tile.detail.isNotBlank()) {
            Text(tile.detail, color = textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MediaCard(
    pc: PcData,
    cardColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onCommand: (PcMediaCommand) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(pc.mediaTitle ?: "", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pc.mediaArtist ?: if (pc.mediaState == "playing") "Đang phát" else "Tạm dừng",
                color = textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MediaButton(Icons.Rounded.SkipPrevious) { onCommand(PcMediaCommand.PREVIOUS) }
        MediaButton(if (pc.mediaState == "playing") Icons.Rounded.Pause else Icons.Rounded.PlayArrow) { onCommand(PcMediaCommand.PLAY_PAUSE) }
        MediaButton(Icons.Rounded.SkipNext) { onCommand(PcMediaCommand.NEXT) }
    }
}

@Composable
private fun MediaButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun PowerTile(
    label: String,
    icon: ImageVector,
    color: Color,
    cardColor: Color,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cardColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = MaterialTheme.colorScheme.onBackground, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PcInfoBox(text: String, color: Color) {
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
