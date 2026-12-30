package shuzuko.home.ui.screens.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.InductionCookerData
import shuzuko.home.domain.model.PcData
import shuzuko.home.domain.model.PcPowerAction
import shuzuko.home.domain.model.SmartLight
import shuzuko.home.ui.components.HeaderSyncButton
import shuzuko.home.ui.screens.devices.AirFryerSheet
import shuzuko.home.ui.screens.devices.InductionCookerSheet
import shuzuko.home.ui.screens.devices.LightControlCard
import shuzuko.home.ui.screens.devices.PcSheet
import shuzuko.home.ui.screens.devices.cookerPrimaryText
import shuzuko.home.ui.screens.devices.cookerQuickStats
import shuzuko.home.ui.screens.devices.cookerStatusColor
import shuzuko.home.ui.screens.devices.pcQuickStats
import shuzuko.home.ui.screens.devices.pcStatusColor
import shuzuko.home.ui.screens.devices.fryerProgress
import shuzuko.home.ui.screens.devices.fryerProgressText
import shuzuko.home.ui.screens.devices.fryerStatusColor
import shuzuko.home.ui.screens.home.LightDetailDialog
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen
import java.util.Locale

/**
 * Trang chủ: những gì cần ngay khi mở app.
 *  1. Tóm tắt điện năng + sức khoẻ (chạm để vào tab chi tiết)
 *  2. "Đang hoạt động": nồi chiên đang nấu / tạm dừng / hẹn giờ / vừa xong
 *  3. Đèn: bật/tắt nhanh
 *  4. Máy tính: bật/tắt, thông số (System Bridge + Wake on LAN)
 *  5. Nhà bếp: nồi chiên lúc rảnh
 * Router là hạ tầng → nằm ở Cài đặt → Mạng & kết nối; ở đây chỉ hiện trạng thái mạng trên tiêu đề.
 */
@Composable
fun DashboardScreen(
    onOpenEnergy: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenNetwork: () -> Unit,
    onConnectHa: () -> Unit = {}
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()

    val isDemoMode by haRepo.isDemoModeFlow.collectAsState()
    val power by haRepo.powerMeterDataFlow.collectAsState()
    val scale by haRepo.scaleDataFlow.collectAsState()
    val lights by haRepo.lightsFlow.collectAsState()
    val fryer by haRepo.airFryerDataFlow.collectAsState()
    val cooker by haRepo.inductionCookerDataFlow.collectAsState()
    val router by haRepo.routerDataFlow.collectAsState()
    val pc by haRepo.pcDataFlow.collectAsState()
    val user by ShuzukoApplication.instance.preferencesManager.currentUserFlow.collectAsState()

    var isSyncing by remember { mutableStateOf(false) }
    var selectedLightId by remember { mutableStateOf<String?>(null) }
    var showFryer by remember { mutableStateOf(false) }
    var showCooker by remember { mutableStateOf(false) }
    var showPc by remember { mutableStateOf(false) }

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ---- Tiêu đề + trạng thái mạng ----
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        val name = user?.displayName?.takeIf { it.isNotBlank() }
                        Text(
                            if (name != null) "Xin chào, $name" else "Xin chào",
                            color = textSecondary, fontSize = 14.sp
                        )
                        Text("Nhà của tôi", color = textPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        NetworkStatusLine(router, onOpenNetwork)
                    }
                    HeaderSyncButton(isSyncing = isSyncing, onSync = {
                        scope.launch {
                            isSyncing = true
                            haRepo.syncAll()
                            isSyncing = false
                        }
                    })
                }
            }

            if (isDemoMode) {
                item(span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ElectricBlue.copy(alpha = 0.12f))
                            .border(1.dp, ElectricBlue.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Chế độ dùng thử (Dữ liệu mẫu)", color = ElectricBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Mọi nút bấm đều hoạt động mô phỏng cục bộ", color = textSecondary, fontSize = 11.5.sp)
                        }
                        Text(
                            "Kết nối HA",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ElectricBlue)
                                .clickable(onClick = onConnectHa)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // ---- Tóm tắt ----
            item {
                val p = power
                SummaryCard(
                    icon = Icons.Rounded.Bolt,
                    tint = EnergyAmber,
                    title = "Điện năng",
                    value = p?.let { "${Math.round(it.powerWatts)} W" } ?: "--",
                    subtitle = p?.let {
                        "Hôm nay ${String.format(Locale.US, "%.2f", it.todayKwh)} kWh\n" +
                            String.format(Locale.US, "%,d đ", it.todayCostVnd)
                    } ?: "Chưa có dữ liệu",
                    onClick = onOpenEnergy
                )
            }
            item {
                val s = scale
                SummaryCard(
                    icon = Icons.Rounded.MonitorWeight,
                    tint = SuccessGreen,
                    title = "Sức khỏe",
                    value = s?.let { String.format(Locale.US, "%.1f kg", it.weightKg) } ?: "--",
                    subtitle = s?.let { "Điểm ${it.bodyScore}\n${it.formattedMeasuredTime.substringBefore(" ")}" } ?: "Chưa có dữ liệu",
                    onClick = onOpenHealth
                )
            }

            // ---- Đang hoạt động (nồi chiên / bếp từ đang chạy) ----
            val f = fryer
            val c = cooker
            val fryerActive = f != null && f.isFound && f.isAvailable && f.isActive
            val cookerActive = c != null && c.isFound && c.isAvailable && c.isActive
            if (fryerActive || cookerActive) {
                item(span = { GridItemSpan(2) }) { SectionTitle("Đang hoạt động", textPrimary) }
                if (fryerActive) {
                    item(span = { GridItemSpan(2) }) { ActiveFryerCard(f!!) { showFryer = true } }
                }
                if (cookerActive) {
                    item(span = { GridItemSpan(2) }) { ActiveCookerCard(c!!) { showCooker = true } }
                }
            }

            // ---- Đèn ----
            if (lights.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("Đèn (${lights.count { it.isOn }}/${lights.size} đang bật)", textPrimary, Modifier.weight(1f))
                        if (lights.any { it.isOn && it.isAvailable }) {
                            Text(
                                "Tắt hết", color = ElectricBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElectricBlue.copy(alpha = 0.12f))
                                    .clickable { scope.launch { haRepo.turnAllLights(false) } }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                items(lights, key = { it.id }) { light ->
                    LightControlCard(
                        light = light,
                        onClick = { if (light.isAvailable) selectedLightId = light.id },
                        onToggle = { on -> scope.launch { haRepo.toggleLight(light.id, on) } },
                        onBrightnessChange = { b -> scope.launch { haRepo.setLightBrightness(light.id, b) } }
                    )
                }
            }

            // ---- Máy tính ----
            val computer = pc
            if (computer != null && computer.isFound) {
                item(span = { GridItemSpan(2) }) { SectionTitle("Máy tính", textPrimary) }
                item(span = { GridItemSpan(2) }) {
                    PcCard(
                        pc = computer,
                        onClick = { showPc = true },
                        onPower = {
                            // Máy tắt: bật luôn; máy đang bật: mở bảng để chọn ngủ/tắt/khởi động lại (có xác nhận)
                            if (computer.isOnline) showPc = true else scope.launch { haRepo.pcPower(PcPowerAction.WAKE) }
                        }
                    )
                }
            }

            // ---- Nhà bếp (nồi chiên & bếp từ lúc rảnh) ----
            val fryerIdle = f != null && f.isFound && !fryerActive
            val cookerIdle = c != null && c.isFound && !cookerActive
            if (fryerIdle || cookerIdle) {
                item(span = { GridItemSpan(2) }) { SectionTitle("Nhà bếp", textPrimary) }
                if (fryerIdle) {
                    item(span = { GridItemSpan(2) }) { IdleFryerCard(f!!) { showFryer = true } }
                }
                if (cookerIdle) {
                    item(span = { GridItemSpan(2) }) { IdleCookerCard(c!!) { showCooker = true } }
                }
            }

            // chừa chỗ cho thanh điều hướng nổi
            item(span = { GridItemSpan(2) }) { Spacer(Modifier.height(100.dp)) }
        }
    }

    selectedLightId?.let { id ->
        val light: SmartLight = lights.find { it.id == id } ?: run { selectedLightId = null; return@let }
        LightDetailDialog(
            light = light,
            onDismiss = { selectedLightId = null },
            onToggle = { on -> scope.launch { haRepo.toggleLight(light.id, on) } },
            onBrightnessChange = { b -> scope.launch { haRepo.setLightBrightness(light.id, b) } },
            onColorTempChange = { k -> scope.launch { haRepo.setLightColorTemp(light.id, k) } },
            onRgbColorChange = { r, g, b -> scope.launch { haRepo.setLightRgbColor(light.id, r, g, b) } },
            onRename = { n -> scope.launch { haRepo.renameLight(light.id, n) } }
        )
    }

    val currentPc = pc
    if (showPc && currentPc != null) {
        PcSheet(pc = currentPc, onDismiss = { showPc = false })
    }

    val currentFryer = fryer
    if (showFryer && currentFryer != null) {
        AirFryerSheet(fryer = currentFryer, onDismiss = { showFryer = false })
    }

    val currentCooker = cooker
    if (showCooker && currentCooker != null) {
        InductionCookerSheet(cooker = currentCooker, onDismiss = { showCooker = false })
    }
}

@Composable
private fun NetworkStatusLine(router: shuzuko.home.domain.model.RouterData?, onClick: () -> Unit) {
    val (color, text) = when {
        router == null || !router.isFound -> MaterialTheme.colorScheme.onSurfaceVariant to "Đã kết nối Home Assistant"
        router.isWanUp == false -> ErrorRed to "Mất Internet"
        else -> SuccessGreen to "Mạng ổn định" + (router.devicesTotal?.let { " · $it thiết bị online" } ?: "")
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 2.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun SectionTitle(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = modifier.padding(top = 6.dp))
}

@Composable
private fun SummaryCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(8.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(value, color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ActiveFryerCard(fryer: AirFryerData, onClick: () -> Unit) {
    val accent = fryerStatusColor(fryer)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Kitchen, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(fryer.name, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(fryer.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = accent)
        }
        Spacer(Modifier.height(12.dp))
        Text(fryerProgressText(fryer), color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        fryerProgress(fryer)?.let { p ->
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { p },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun IdleFryerCard(fryer: AirFryerData, onClick: () -> Unit) {
    val accent = fryerStatusColor(fryer)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .clickable(enabled = fryer.isAvailable, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(EnergyAmber.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Kitchen, contentDescription = null, tint = EnergyAmber, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(fryer.name, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(fryer.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        if (fryer.isAvailable) {
            Text(
                "Nấu", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(EnergyAmber).padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ActiveCookerCard(cooker: InductionCookerData, onClick: () -> Unit) {
    val accent = cookerStatusColor(cooker)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(cooker.name, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(cooker.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = accent)
        }
        Spacer(Modifier.height(12.dp))
        Text(cookerPrimaryText(cooker), color = MaterialTheme.colorScheme.onBackground, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text(cookerQuickStats(cooker), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        if (!cooker.isTempMode && cooker.isCooking) {
            val level = (cooker.actualPowerLevel ?: cooker.targetPowerLevel ?: 0).coerceIn(0, 99)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (level / 99f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun IdleCookerCard(cooker: InductionCookerData, onClick: () -> Unit) {
    val accent = cookerStatusColor(cooker)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(cooker.name, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(cooker.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(cookerQuickStats(cooker), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PcCard(pc: PcData, onClick: () -> Unit, onPower: () -> Unit) {
    val accent = pcStatusColor(pc)
    val busy = pc.isWaking || pc.isShuttingDown || pc.pendingAction == PcPowerAction.RESTART
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Computer, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(pc.name, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pc.statusLabel, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            pcQuickStats(pc)?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
            }
        }
        if (pc.isOnline || pc.canWake) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (pc.isOnline) SuccessGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    .clickable(enabled = !busy, onClick = onPower),
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        Icons.Rounded.PowerSettingsNew, contentDescription = if (pc.isOnline) "Tuỳ chọn nguồn" else "Bật máy",
                        tint = if (pc.isOnline) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
