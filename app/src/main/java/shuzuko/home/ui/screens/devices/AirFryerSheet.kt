package shuzuko.home.ui.screens.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.FryerCommand
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

/** Công thức mẫu: chỉ điền sẵn nhiệt độ + thời gian, người dùng vẫn phải bấm "Bắt đầu nấu". */
private data class FryerPreset(val name: String, val tempC: Int, val minutes: Int)

private val FRYER_PRESETS = listOf(
    FryerPreset("Khoai tây chiên", 180, 15),
    FryerPreset("Cánh gà", 190, 18),
    FryerPreset("Gà rán", 200, 20),
    FryerPreset("Cá", 180, 12),
    FryerPreset("Rau củ", 170, 10),
    FryerPreset("Hâm nóng", 160, 5)
)

/** Màu nhấn theo trạng thái nồi chiên. */
fun fryerStatusColor(fryer: AirFryerData): Color = when {
    !fryer.isAvailable || fryer.fault != 0 -> ErrorRed
    fryer.isCooking || fryer.isPreheating -> EnergyAmber
    fryer.isPaused || fryer.isAppointment -> CyanNeon
    fryer.isDone || fryer.isPreheatDone || fryer.awaitingFoodAfterPreheat -> SuccessGreen
    fryer.preheatTimedOut -> EnergyAmber
    else -> SuccessGreen
}

/** "m:ss" đã làm nóng (null nếu chưa biết lúc bắt đầu). */
fun preheatElapsedText(startedAtMs: Long?, nowMs: Long): String? {
    val start = startedAtMs ?: return null
    val s = ((nowMs - start) / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/** Dòng mô tả tiến trình: "Còn 12 phút", "Bắt đầu sau 30 phút"... */
fun fryerProgressText(fryer: AirFryerData): String = when {
    fryer.isAppointment -> "Bắt đầu sau ${fryer.appointLeftMinutes ?: "--"} phút"
    fryer.isBasketOut -> "Lắp rổ lại để nấu tiếp"
    fryer.awaitingFoodAfterPreheat -> "Lắp rổ lại để nấu"
    fryer.isPreheating -> "Đang làm nóng tới ${fryer.targetTempC ?: "--"}°C"
    fryer.isPreheatDone -> "Đã đủ nóng"
    fryer.isCooking || fryer.isPaused -> "Còn ${fryer.leftMinutes ?: "--"} phút"
    fryer.isDone -> "Món ăn đã sẵn sàng"
    else -> "${fryer.targetTempC ?: "--"}°C · ${fryer.targetMinutes ?: "--"} phút"
}

/** Tỉ lệ hoàn thành (0..1) khi đang nấu; null nếu không tính được. */
fun fryerProgress(fryer: AirFryerData): Float? {
    val total = fryer.targetMinutes ?: return null
    val left = fryer.leftMinutes ?: return null
    if (total <= 0 || !(fryer.isCooking || fryer.isPaused)) return null
    return (1f - left.toFloat() / total).coerceIn(0f, 1f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirFryerSheet(
    fryer: AirFryerData,
    onDismiss: () -> Unit
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val accent = fryerStatusColor(fryer)

    // Giá trị đang chỉnh (chỉ gửi lên nồi khi bấm "Bắt đầu nấu")
    var tempC by remember { mutableIntStateOf((fryer.targetTempC ?: 180).coerceIn(fryer.tempMin, fryer.tempMax)) }
    var minutes by remember { mutableIntStateOf((fryer.targetMinutes ?: 15).coerceIn(1, fryer.timeMax)) }
    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Lệnh đang chờ xác nhận: START (nấu ngay) hoặc PREHEAT (làm nóng trước)
    var confirmStart by remember { mutableStateOf<FryerCommand?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }

    // Đồng hồ chạy mỗi giây: thời gian đã làm nóng, và đếm ngược trước khi nồi tự huỷ nếu không rút rổ
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val ticking = fryer.isPreheating || fryer.isPreheatDone
    LaunchedEffect(ticking) {
        while (ticking) { nowMs = System.currentTimeMillis(); delay(1000L) }
    }

    fun run(action: suspend () -> Result<Boolean>) {
        scope.launch {
            busy = true
            error = null
            val r = action()
            if (r.isFailure) error = r.exceptionOrNull()?.message ?: "Không gửi được lệnh tới nồi chiên"
            busy = false
        }
    }

    fun command(cmd: FryerCommand) = run { haRepo.airFryerCommand(cmd) }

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
                    Icon(Icons.Rounded.Kitchen, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(fryer.name, color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(fryer.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(18.dp))

            if (!fryer.isAvailable) {
                InfoBox(
                    "Home Assistant đang không kết nối được với nồi chiên. Kiểm tra nồi đã cắm điện và có Wi-Fi.",
                    ErrorRed
                )
            } else if (fryer.isActive) {
                // ---- Đang chạy chương trình ----
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent.copy(alpha = 0.10f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(fryerProgressText(fryer), color = textPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(4.dp))
                    val preheatPhase = fryer.isPreheating || fryer.isPreheatDone || fryer.awaitingFoodAfterPreheat
                    Text(
                        when {
                            fryer.isPreheating -> listOfNotNull(
                                preheatElapsedText(fryer.preheatStartedAtMs, nowMs)?.let { "Đã làm nóng $it" },
                                "sau đó nấu ${fryer.targetMinutes ?: "--"} phút"
                            ).joinToString(" · ")
                            preheatPhase -> "${fryer.targetTempC ?: "--"}°C · sẽ nấu ${fryer.targetMinutes ?: "--"} phút"
                            else -> "${fryer.targetTempC ?: "--"}°C · tổng ${fryer.targetMinutes ?: "--"} phút"
                        },
                        color = textSecondary, fontSize = 13.sp
                    )
                    fryerProgress(fryer)?.let { p ->
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { p },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = accent.copy(alpha = 0.18f)
                        )
                    }
                }
                if (fryer.isPreheating) {
                    Spacer(Modifier.height(12.dp))
                    InfoBox(
                        "Nồi đang làm nóng tới ${fryer.targetTempC ?: "--"}°C với rổ trống (180°C mất khoảng 2 phút, " +
                            "nhiệt độ thấp hơn thì nhanh hơn). Đủ nóng nồi kêu báo — rút rổ ra, cho đồ ăn vào rồi lắp lại " +
                            "là nồi tự nấu ${fryer.targetMinutes ?: "--"} phút ở ${fryer.targetTempC ?: "--"}°C.",
                        EnergyAmber
                    )
                }
                if (fryer.isBasketOut) {
                    Spacer(Modifier.height(12.dp))
                    InfoBox(
                        "Rổ đang được rút ra nên nồi tạm dừng (còn ${fryer.leftMinutes ?: "--"} phút). " +
                            "Lật hoặc lắc đồ ăn xong, lắp rổ lại là nồi tự nấu tiếp.",
                        CyanNeon
                    )
                }
                if (fryer.isPreheatDone) {
                    Spacer(Modifier.height(12.dp))
                    // Nồi tự huỷ khoảng 60s sau khi làm nóng xong nếu không rút rổ (log HA 05/12)
                    val secondsLeft = fryer.preheatDoneAtMs?.let { ((60_000L - (nowMs - it)) / 1000).coerceAtLeast(0) }
                    InfoBox(
                        "Nồi đã đủ nóng. Rút rổ ra, cho đồ ăn vào rồi lắp lại — nồi sẽ tự nấu " +
                            "${fryer.targetMinutes ?: "--"} phút. Nếu đồ ăn đã ở sẵn trong rổ, bấm \"Nấu\".\n\n" +
                            (secondsLeft?.let { "Còn khoảng $it giây để rút rổ, quá thời gian nồi sẽ tự huỷ." }
                                ?: "Rút rổ trong khoảng 1 phút, quá thời gian nồi sẽ tự huỷ."),
                        SuccessGreen
                    )
                }
                if (fryer.awaitingFoodAfterPreheat) {
                    Spacer(Modifier.height(12.dp))
                    InfoBox(
                        "Rổ đang được rút ra. Cho đồ ăn vào rồi lắp rổ lại, nồi sẽ tự nấu " +
                            "${fryer.targetMinutes ?: "--"} phút ở ${fryer.targetTempC ?: "--"}°C.",
                        SuccessGreen
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        fryer.isCooking && fryer.pauseButtonId != null -> ActionButton(
                            "Tạm dừng", Icons.Rounded.Pause, CyanNeon, Modifier.weight(1f), enabled = !busy
                        ) { command(FryerCommand.PAUSE) }
                        // Làm nóng xong → bấm bắt đầu nấu (đã kiểm chứng: nồi nấu đúng thời gian đã đặt)
                        fryer.isPreheatDone && fryer.startButtonId != null -> ActionButton(
                            "Nấu", Icons.Rounded.PlayArrow, SuccessGreen, Modifier.weight(1f), enabled = !busy
                        ) { command(FryerCommand.START) }
                        fryer.isPaused && !fryer.isBasketOut && fryer.resumeButtonId != null -> ActionButton(
                            "Tiếp tục", Icons.Rounded.PlayArrow, SuccessGreen, Modifier.weight(1f), enabled = !busy
                        ) { command(FryerCommand.RESUME) }
                    }
                    if (fryer.cancelButtonId != null) {
                        val quickCancel = fryer.isDone || fryer.isPreheating || fryer.isPreheatDone || fryer.awaitingFoodAfterPreheat
                        ActionButton(
                            when {
                                fryer.isDone -> "Kết thúc"
                                fryer.isPreheating || fryer.isPreheatDone || fryer.awaitingFoodAfterPreheat -> "Huỷ"
                                else -> "Dừng nấu"
                            },
                            Icons.Rounded.Stop, ErrorRed, Modifier.weight(1f), enabled = !busy
                        ) { if (quickCancel) command(FryerCommand.CANCEL) else confirmCancel = true }
                    }
                }
            } else {
                // ---- Sẵn sàng: chọn món / chỉnh thông số ----
                if (fryer.preheatTimedOut) {
                    InfoBox(
                        "Làm nóng xong nhưng rổ không được rút ra trong khoảng 1 phút nên nồi đã tự huỷ. " +
                            "Bấm \"Làm nóng\" để làm nóng lại.",
                        EnergyAmber
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Text("Công thức mẫu", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FRYER_PRESETS) { preset ->
                        val selected = selectedPreset == preset.name
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) EnergyAmber.copy(alpha = 0.18f) else cardColor)
                                .border(1.dp, if (selected) EnergyAmber else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedPreset = preset.name
                                    tempC = preset.tempC.coerceIn(fryer.tempMin, fryer.tempMax)
                                    minutes = preset.minutes.coerceIn(1, fryer.timeMax)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(preset.name, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${preset.tempC}°C · ${preset.minutes}p", color = textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Stepper(
                    label = "Nhiệt độ", value = "$tempC°C",
                    onMinus = { tempC = (tempC - 5).coerceAtLeast(fryer.tempMin); selectedPreset = null },
                    onPlus = { tempC = (tempC + 5).coerceAtMost(fryer.tempMax); selectedPreset = null },
                    textPrimary = textPrimary, textSecondary = textSecondary, cardColor = cardColor
                )
                Spacer(Modifier.height(10.dp))
                Stepper(
                    label = "Thời gian", value = "$minutes phút",
                    onMinus = { minutes = (minutes - 1).coerceAtLeast(1); selectedPreset = null },
                    onPlus = { minutes = (minutes + 1).coerceAtMost(fryer.timeMax); selectedPreset = null },
                    textPrimary = textPrimary, textSecondary = textSecondary, cardColor = cardColor
                )

                // Hai cách bắt đầu: nấu ngay, hoặc làm nóng nồi trước (chế độ ẩn của nồi, Mi Home không hiển thị —
                // đã kiểm chứng nồi chạy "Đang làm nóng" → "Làm nóng xong" rồi chờ). Lượng nguyên liệu / nhắc lật
                // không đưa vào: không thấy tác dụng khi nấu thủ công, và nồi vẫn tự kêu nhắc lật giữa chừng.
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (fryer.preheatEntityId != null) {
                        OutlinedButton(
                            onClick = { confirmStart = FryerCommand.PREHEAT },
                            enabled = !busy && fryer.startButtonId != null,
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EnergyAmber),
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) {
                            Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = EnergyAmber)
                            Spacer(Modifier.width(6.dp))
                            Text("Làm nóng", color = EnergyAmber, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = { confirmStart = FryerCommand.START },
                        enabled = !busy && fryer.startButtonId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = EnergyAmber, contentColor = Color.Black),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (busy) "Đang gửi..." else "Nấu ngay", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            error?.let {
                Spacer(Modifier.height(12.dp))
                InfoBox(it, ErrorRed)
            }
        }
    }

    confirmStart?.let { cmd ->
        val preheat = cmd == FryerCommand.PREHEAT
        AlertDialog(
            onDismissRequest = { confirmStart = null },
            title = { Text(if (preheat) "Làm nóng nồi trước?" else "Bắt đầu nấu?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (preheat) {
                        "Nồi sẽ làm nóng tới $tempC°C với rổ để trống (180°C mất khoảng 2 phút, nhiệt độ thấp hơn " +
                            "thì nhanh hơn). Đủ nóng nồi kêu báo: rút rổ ra, cho đồ ăn vào rồi lắp lại là nồi tự nấu " +
                            "$minutes phút ở $tempC°C.\n\n" +
                            "Hãy chắc chắn rổ đã lắp đúng và không có vật dễ cháy quanh nồi."
                    } else {
                        "Nồi sẽ nấu ở $tempC°C trong $minutes phút.\n\n" +
                            "Hãy chắc chắn đã có thực phẩm trong rổ, rổ đã lắp đúng và không có vật dễ cháy quanh nồi."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmStart = null
                    run { haRepo.airFryerCommand(cmd, tempC = tempC, minutes = minutes) }
                }) { Text(if (preheat) "Làm nóng" else "Bắt đầu", color = EnergyAmber, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmStart = null }) { Text("Huỷ") } }
        )
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("Dừng nấu?", fontWeight = FontWeight.Bold) },
            text = { Text("Chương trình đang chạy sẽ bị huỷ.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    command(FryerCommand.CANCEL)
                }) { Text("Dừng nấu", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Tiếp tục nấu") } }
        )
    }
}

@Composable
private fun InfoBox(text: String, color: Color) {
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

@Composable
private fun ActionButton(
    text: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        modifier = modifier.height(50.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(6.dp))
        Text(text, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    textPrimary: Color,
    textSecondary: Color,
    cardColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = textSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        StepButton(Icons.Rounded.Remove, onMinus)
        Text(
            value, color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        StepButton(Icons.Rounded.Add, onPlus)
    }
}

@Composable
private fun StepButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(ElectricBlue.copy(alpha = 0.15f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
    }
}
