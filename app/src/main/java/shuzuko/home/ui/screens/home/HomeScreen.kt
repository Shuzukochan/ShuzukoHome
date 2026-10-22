package shuzuko.home.ui.screens.home

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.PowerMeterData
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.TextButton
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen
import shuzuko.home.domain.model.SmartLight

@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToHealth: () -> Unit = {},
    onNavigateToDevices: () -> Unit = {}
) {
    val authRepo = ShuzukoApplication.instance.authRepository
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()

    val user by authRepo.getCurrentUser().collectAsState(initial = null)
    val haConfig by haRepo.configFlow.collectAsState()
    val powerData by haRepo.powerMeterDataFlow.collectAsState()
    val dailyHistory by haRepo.dailyEnergyHistoryFlow.collectAsState()
    val scaleData by haRepo.scaleDataFlow.collectAsState()
    val airFryer by haRepo.airFryerDataFlow.collectAsState()
    val router by haRepo.routerDataFlow.collectAsState()

    var lastKnownName by remember { mutableStateOf(user?.displayName ?: "") }
    LaunchedEffect(user?.displayName) {
        val name = user?.displayName
        if (!name.isNullOrBlank()) {
            lastKnownName = name
        }
    }

    var showBreakerOffDialog by remember { mutableStateOf(false) }
    var isTogglingBreaker by remember { mutableStateOf(false) }
    var showEnergyChartDialog by remember { mutableStateOf(false) }
    var selectedLightForDetail by remember { mutableStateOf<SmartLight?>(null) }
    var isSyncingLights by remember { mutableStateOf(false) }
    var isSyncingAll by remember { mutableStateOf(false) }
    var syncErrorMessage by remember { mutableStateOf<String?>(null) }

    fun refreshAllData() {
        if (haConfig?.isConnected == true) {
            scope.launch {
                isSyncingAll = true
                syncErrorMessage = null
                val res = haRepo.syncAll()
                isSyncingAll = false
                if (res.isFailure) {
                    val msg = res.exceptionOrNull()?.message
                    syncErrorMessage = msg ?: "Không thể kết nối máy chủ Home Assistant"
                } else {
                    syncErrorMessage = null
                }
            }
        }
    }

    // Kết nối WebSocket nhận dữ liệu Real-time tức thì (0s delay, không cần polling)
    DisposableEffect(haConfig?.isConnected) {
        if (haConfig?.isConnected == true) {
            haRepo.startRealtimeStream()
        }
        onDispose {
            haRepo.stopRealtimeStream()
        }
    }

    // Danh sách đèn từ Home Assistant Repository (Real-time Flow)
    val lights by haRepo.lightsFlow.collectAsState()

    // Tự động đồng bộ nguồn điện và đèn ngay khi mở màn hình (chỉ 1 lần duy nhất)
    LaunchedEffect(haConfig?.isConnected) {
        if (haConfig?.isConnected == true) {
            refreshAllData()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Xin chào + Nút đồng bộ + Cài đặt
            item(span = { GridItemSpan(2) }) {
                HomeHeader(
                    userName = if (lastKnownName.isNotBlank()) lastKnownName else (user?.displayName ?: ""),
                    isSyncing = isSyncingAll,
                    onSync = { refreshAllData() },
                    onNavigateToSettings = onNavigateToSettings
                )
            }

            // Thông báo lỗi nếu không kết nối được Home Assistant
            if (!syncErrorMessage.isNullOrBlank()) {
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { refreshAllData() },
                        shape = RoundedCornerShape(14.dp),
                        color = ErrorRed.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = syncErrorMessage ?: "",
                                    color = ErrorRed,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Thử lại",
                                color = CyanNeon,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }


            // Energy & Power Meter card: Gọn gàng, đầy đủ dữ liệu từ Xiaomi MIoT
            item(span = { GridItemSpan(2) }) {
                EnergyMeterCard(
                    powerData = powerData,
                    isConnected = haConfig?.isConnected == true,
                    isTogglingBreaker = isTogglingBreaker,
                    onToggleBreaker = { turnOn ->
                        if (turnOn) {
                            scope.launch {
                                isTogglingBreaker = true
                                val entityId = powerData?.switchEntityId
                                if (entityId != null) {
                                    haRepo.toggleSwitch(entityId, true)
                                }
                                isTogglingBreaker = false
                            }
                        } else {
                            showBreakerOffDialog = true
                        }
                    },
                    onOpenChart = { showEnergyChartDialog = true },
                    onNavigateToSettings = onNavigateToSettings
                )
            }

            // Quick Device & Health Glance Cards
            item(span = { GridItemSpan(1) }) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigateToHealth() },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CyanNeon.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonitorWeight,
                                    contentDescription = "Cân Mijia",
                                    tint = CyanNeon,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Cân Mijia S400",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${scaleData?.weightKg ?: 52.1}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = " kg",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = scaleData?.weightStatus ?: "Thiếu cân",
                            fontSize = 11.sp,
                            color = CyanNeon,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            item(span = { GridItemSpan(1) }) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigateToDevices() },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Devices,
                                    contentDescription = "Thiết bị",
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nhà bếp & Wi-Fi",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (airFryer?.isCooking == true) "Đang nấu..." else "Router Online",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${router?.connectedDevicesCount ?: 12} thiết bị kết nối",
                            fontSize = 11.sp,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Section title: Điều khiển đèn với nút bấm cố định không bị nhảy dòng
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đèn Thông Minh (${lights.count { it.isOn }}/${lights.size})",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    isSyncingLights = true
                                    haRepo.fetchLights()
                                    isSyncingLights = false
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Đồng bộ đèn",
                                tint = if (isSyncingLights) CyanNeon else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (lights.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ElectricBlue.copy(alpha = 0.12f),
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        haRepo.turnAllLights(false)
                                    }
                                }
                            ) {
                                Text(
                                    text = "Tắt hết",
                                    color = ElectricBlue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyanAccent.copy(alpha = 0.15f),
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        haRepo.turnAllLights(true)
                                    }
                                }
                            ) {
                                Text(
                                    text = "Bật hết",
                                    color = CyanAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Danh sách đèn (hoặc thẻ thông báo nếu chưa có đèn từ Home Assistant)
            if (lights.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (haConfig?.isConnected == true)
                                    if (isSyncingLights) "Đang quét thiết bị từ Home Assistant..." else "Chưa phát hiện thiết bị đèn nào"
                                else
                                    "Chưa kết nối Home Assistant",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (haConfig?.isConnected == true)
                                    "Nhấn nút bên dưới để lấy danh sách đèn thực tế từ máy chủ"
                                else
                                    "Vào mục Cài đặt để kết nối với máy chủ Home Assistant",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            if (haConfig?.isConnected == true) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSyncingLights = true
                                            haRepo.fetchLights()
                                            isSyncingLights = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isSyncingLights) "Đang quét..." else "Quét lại đèn ngay",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(lights, key = { it.id }) { light ->
                    LightControlCard(
                        light = light,
                        onClick = {
                            selectedLightForDetail = light
                        },
                        onToggle = { turnOn ->
                            scope.launch {
                                haRepo.toggleLight(light.id, turnOn)
                            }
                        },
                        onBrightnessChange = { newBrightness ->
                            scope.launch {
                                haRepo.setLightBrightness(light.id, newBrightness)
                            }
                        }
                    )
                }
            }

            // Bottom space for floating navigation bar
            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }

        // Hộp thoại cảnh báo xác nhận ngắt nguồn Aptomat thông minh
        if (showBreakerOffDialog) {
            AlertDialog(
                onDismissRequest = { showBreakerOffDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = {
                    Text(
                        text = "Xác nhận ngắt Aptomat",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "Bạn có chắc chắn muốn ngắt Aptomat thông minh (Xiaomi MIoT) không? Toàn bộ các thiết bị dùng điện sau công tơ này sẽ bị ngắt điện ngay lập tức.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showBreakerOffDialog = false
                            scope.launch {
                                isTogglingBreaker = true
                                val entityId = powerData?.switchEntityId
                                if (entityId != null) {
                                    haRepo.toggleSwitch(entityId, false)
                                }
                                isTogglingBreaker = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                    ) {
                        Text("Ngắt nguồn ngay", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBreakerOffDialog = false }) {
                        Text("Hủy bỏ")
                    }
                }
            )
        }

        // Hộp thoại biểu đồ chi tiết sử dụng điện theo ngày và theo tháng
        if (showEnergyChartDialog) {
            LaunchedEffect(Unit) {
                if (dailyHistory.isEmpty()) {
                    haRepo.fetchDailyEnergyHistory(days = 7)
                }
            }
            EnergyChartDialog(
                powerData = powerData,
                dailyHistory = dailyHistory,
                onDismiss = { showEnergyChartDialog = false },
                onSyncHistory = {
                    scope.launch {
                        haRepo.fetchDailyEnergyHistory(days = 14)
                    }
                }
            )
        }

        // Hộp thoại điều khiển đèn nâng cao & chi tiết
        selectedLightForDetail?.let { selLight ->
            val currentSelected = lights.find { it.id == selLight.id } ?: selLight
            LightDetailDialog(
                light = currentSelected,
                onDismiss = { selectedLightForDetail = null },
                onToggle = { turnOn ->
                    scope.launch {
                        haRepo.toggleLight(currentSelected.id, turnOn)
                    }
                },
                onBrightnessChange = { newBrightness ->
                    scope.launch {
                        haRepo.setLightBrightness(currentSelected.id, newBrightness)
                    }
                },
                onColorTempChange = { kelvin ->
                    scope.launch {
                        haRepo.setLightColorTemp(currentSelected.id, kelvin)
                    }
                },
                onRgbColorChange = { r, g, b ->
                    scope.launch {
                        haRepo.setLightRgbColor(currentSelected.id, r, g, b)
                    }
                },
                onRename = { newName ->
                    scope.launch {
                        haRepo.renameLight(currentSelected.id, newName)
                    }
                }
            )
        }
    }
}

@Composable
private fun HomeHeader(
    userName: String,
    isSyncing: Boolean = false,
    onSync: () -> Unit = {},
    onNavigateToSettings: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (userName.isNotBlank()) "Xin chào, $userName" else "Xin chào bạn",
            color = textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onSync,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(surfaceColor)
                    .border(1.dp, borderColor, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = "Làm mới dữ liệu",
                    tint = if (isSyncing) CyanNeon else textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onNavigateToSettings,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(surfaceColor)
                    .border(1.dp, borderColor, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Cài đặt",
                    tint = textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}


@Composable
private fun EnergyMeterCard(
    powerData: PowerMeterData?,
    isConnected: Boolean,
    isTogglingBreaker: Boolean,
    onToggleBreaker: (Boolean) -> Unit,
    onOpenChart: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val subCardColor = MaterialTheme.colorScheme.surface
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(EnergyAmber.copy(alpha = 0.45f), CyanNeon.copy(alpha = 0.35f))),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Title & Device Model
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(EnergyAmber.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = EnergyAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Công tơ điện",
                    color = textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                if (isConnected) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricBlue.copy(alpha = 0.12f),
                        modifier = Modifier.clickable { onOpenChart() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Biểu đồ",
                                color = ElectricBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!isConnected) {
                // Khi chưa kết nối
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EnergyAmber.copy(alpha = 0.08f))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Chưa kết nối máy chủ Home Assistant",
                        color = textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vào Cài đặt để nhập URL Tunnel và Token để lấy dữ liệu công tơ điện.",
                        color = textSecondary,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onNavigateToSettings,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cấu hình ngay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Đã kết nối: Hiển thị số đo
                val watts = powerData?.powerWatts ?: 0.0
                val totalKwh = powerData?.totalEnergyKwh ?: (powerData?.dailyKwh ?: 0.0)
                val todayKwh = powerData?.todayKwh ?: 0.0
                val monthKwh = powerData?.monthKwh ?: 0.0
                val todayCost = powerData?.todayCostVnd ?: 0L
                val monthCost = powerData?.estimatedCostVnd ?: 0L
                val isSwitchOn = powerData?.isSwitchOn ?: true
                val hasSwitch = powerData?.switchEntityId != null

                // Hero Row: Công suất tức thời + Trạng thái/Điều khiển Aptomat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (watts >= 1000.0) String.format("%.2f", watts / 1000.0) else String.format("%.1f", watts),
                            color = textPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 38.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (watts >= 1000.0) "kW" else "W",
                            color = CyanNeon,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }

                    // Aptomat Switch / Badge
                    if (hasSwitch) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSwitchOn) SuccessGreen.copy(alpha = 0.12f) else ErrorRed.copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSwitchOn) SuccessGreen.copy(alpha = 0.35f) else ErrorRed.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = if (isSwitchOn) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isSwitchOn) "Aptomat Bật" else "Aptomat Ngắt",
                                    color = if (isSwitchOn) SuccessGreen else ErrorRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Switch(
                                    checked = isSwitchOn,
                                    onCheckedChange = { onToggleBreaker(it) },
                                    enabled = !isTogglingBreaker,
                                    modifier = Modifier.height(24.dp),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = SuccessGreen,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = ErrorRed.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SuccessGreen.copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(SuccessGreen, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Đang cấp điện",
                                    color = SuccessGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3 Stats Boxes: Hôm nay, Tháng này, Chỉ số công tơ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Ô 1: Hôm nay
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenChart() },
                        color = subCardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = CyanNeon,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Hôm nay",
                                    color = textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format("%.2f", todayKwh),
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "kWh",
                                color = CyanNeon,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (todayCost > 0) "~" + String.format("%,d đ", todayCost) else "-- đ",
                                color = ElectricBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Ô 2: Tháng này
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenChart() },
                        color = subCardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = EnergyAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Tháng này",
                                    color = textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format("%.1f", monthKwh),
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "kWh",
                                color = EnergyAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (monthCost > 0) "~" + String.format("%,d đ", monthCost) else "-- đ",
                                color = SuccessGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Ô 3: Chỉ số công tơ
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenChart() },
                        color = subCardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Công tơ",
                                    color = textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (totalKwh >= 1000.0) String.format("%.1f", totalKwh) else String.format("%.2f", totalKwh),
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "kWh",
                                color = ElectricBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tổng tích lũy",
                                color = textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Detailed Sensor Row (Điện áp, Dòng tải, Dòng rò chống giật, Nhiệt độ Aptomat)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Điện áp
                    val volt = powerData?.voltage
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "Điện áp", color = textSecondary, fontSize = 10.sp)
                            Text(
                                text = if (volt != null) String.format("%.1f V", volt) else "-- V",
                                color = textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Dòng điện tải
                    val curr = powerData?.currentAmps
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "Dòng tải", color = textSecondary, fontSize = 10.sp)
                            Text(
                                text = if (curr != null) String.format("%.2f A", curr) else "-- A",
                                color = textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Dòng rò (Chống giật - loudiandianliu)
                    val leakage = powerData?.leakageCurrentMa
                    val isSafeLeakage = (leakage ?: 0.0) <= 15.0
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "Dòng rò", color = textSecondary, fontSize = 10.sp)
                            Text(
                                text = if (leakage != null) String.format("%.0f mA", leakage) else "0 mA",
                                color = if (isSafeLeakage) SuccessGreen else ErrorRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Nhiệt độ
                    val temp = powerData?.temperatureC
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = subCardColor,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "Nhiệt độ", color = textSecondary, fontSize = 10.sp)
                            Text(
                                text = if (temp != null) String.format("%.0f °C", temp) else "-- °C",
                                color = if ((temp ?: 0.0) < 65.0) textPrimary else EnergyAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Footer: Device Status & Last Updated
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val rawStatus = powerData?.deviceStatus?.trim().orEmpty()
                        val statusText = when {
                            rawStatus.isBlank() || rawStatus.toDoubleOrNull() != null || rawStatus == "0" -> "An toàn"
                            rawStatus.contains("no fault", ignoreCase = true) -> "An toàn"
                            rawStatus.equals("normal", ignoreCase = true) || rawStatus.equals("ok", ignoreCase = true) -> "An toàn"
                            else -> rawStatus
                        }
                        Text(
                            text = statusText,
                            color = SuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!powerData?.lastUpdated.isNullOrBlank()) {
                        Text(
                            text = powerData?.lastUpdated ?: "",
                            color = textSecondary.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LightControlCard(
    light: SmartLight,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val animatedBorder by animateColorAsState(
        targetValue = if (light.isOn) ElectricBlue.copy(alpha = 0.6f) else borderColor,
        label = "light_border"
    )

    val bulbActiveColor = remember(light.isOn, light.rgbColor, light.colorTempKelvin, light.colorMode) {
        if (!light.isOn) textSecondary
        else if (light.colorMode == "rgb" && light.rgbColor != null && light.rgbColor.size >= 3) {
            Color(light.rgbColor[0], light.rgbColor[1], light.rgbColor[2])
        } else if (light.colorTempKelvin != null) {
            kelvinToColor(light.colorTempKelvin)
        } else {
            CyanNeon
        }
    }

    var lastNonZeroBrightness by remember(light.id) {
        mutableFloatStateOf(if (light.brightness > 0.05f) light.brightness else 0.8f)
    }

    var localBrightness by remember(light.id) {
        mutableFloatStateOf(if (light.isOn) (if (light.brightness > 0.05f) light.brightness else 0.8f) else 0f)
    }

    var isDraggingBrightness by remember { mutableStateOf(false) }

    LaunchedEffect(light.isOn, light.brightness) {
        if (!isDraggingBrightness) {
            if (light.isOn) {
                val b = if (light.brightness > 0.05f) light.brightness else 0.8f
                localBrightness = b
                lastNonZeroBrightness = b
            } else {
                localBrightness = 0f
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .border(1.dp, animatedBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (light.isOn) bulbActiveColor.copy(alpha = 0.08f) else cardColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Icon + Toggle Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (light.isOn) bulbActiveColor.copy(alpha = 0.22f)
                            else textSecondary.copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = bulbActiveColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Switch(
                    checked = light.isOn,
                    onCheckedChange = { turnOn ->
                        if (turnOn) {
                            val b = if (localBrightness > 0.05f) localBrightness else lastNonZeroBrightness
                            localBrightness = b
                            onToggle(true)
                            onBrightnessChange(b)
                        } else {
                            if (localBrightness > 0.05f) {
                                lastNonZeroBrightness = localBrightness
                            }
                            localBrightness = 0f
                            onToggle(false)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ElectricBlue,
                        uncheckedThumbColor = textSecondary,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Light Name & Room
            Text(
                text = light.name,
                color = textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = light.room,
                    color = textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (light.isMiot) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (light.isLocalLan) CyanAccent.copy(alpha = 0.14f) else EnergyAmber.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (light.isLocalLan) "⚡ MIoT LAN" else "☁️ MIoT",
                            color = if (light.isLocalLan) CyanNeon else EnergyAmber,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Brightness Slider (hoặc trạng thái công tắc nếu không hỗ trợ chỉnh độ sáng)
            if (light.supportsBrightness) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Slider(
                        value = localBrightness,
                        onValueChange = { newB ->
                            isDraggingBrightness = true
                            localBrightness = newB
                            if (newB > 0.01f) {
                                lastNonZeroBrightness = newB
                            }
                        },
                        onValueChangeFinished = {
                            isDraggingBrightness = false
                            if (localBrightness <= 0.01f) {
                                localBrightness = 0f
                                onToggle(false)
                            } else {
                                if (!light.isOn) {
                                    onToggle(true)
                                }
                                onBrightnessChange(localBrightness)
                            }
                        },
                        enabled = true,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = if (light.isOn || localBrightness > 0f) CyanNeon else textSecondary,
                            activeTrackColor = CyanAccent,
                            inactiveTrackColor = textSecondary.copy(alpha = 0.25f)
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${(localBrightness * 100).toInt()}%",
                        color = if (light.isOn || localBrightness > 0f) textSecondary else textSecondary.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(cardColor.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Công tắc",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (light.isOn) "BẬT" else "TẮT",
                        color = if (light.isOn) ElectricBlue else textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
