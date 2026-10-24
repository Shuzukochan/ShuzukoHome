package shuzuko.home.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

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

    var lastKnownName by remember { mutableStateOf(user?.displayName ?: "") }
    LaunchedEffect(user?.displayName) {
        val name = user?.displayName
        if (!name.isNullOrBlank()) {
            lastKnownName = name
        }
    }

    var showBreakerOffDialog by remember { mutableStateOf(false) }
    var showSelfTestConfirmDialog by remember { mutableStateOf(false) }
    var isTogglingBreaker by remember { mutableStateOf(false) }
    var isTestingBreaker by remember { mutableStateOf(false) }
    var togglingControlKey by remember { mutableStateOf<String?>(null) }
    var showEnergyChartDialog by remember { mutableStateOf(false) }
    var isSyncingAll by remember { mutableStateOf(false) }
    var syncErrorMessage by remember { mutableStateOf<String?>(null) }

    fun refreshAllData() {
        if (haConfig?.isConnected == true) {
            scope.launch {
                isSyncingAll = true
                syncErrorMessage = null
                val res = haRepo.syncAll()
                haRepo.fetchDailyEnergyHistory(days = 14)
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

    // Tự động đồng bộ nguồn điện ngay khi mở màn hình
    LaunchedEffect(haConfig?.isConnected) {
        if (haConfig?.isConnected == true) {
            isSyncingAll = true
            syncErrorMessage = null
            val res = haRepo.syncAll()
            isSyncingAll = false
            if (res.isFailure) {
                syncErrorMessage = res.exceptionOrNull()?.message ?: "Không thể kết nối máy chủ Home Assistant"
            }
            haRepo.fetchDailyEnergyHistory(days = 14)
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
            // Header: Tiêu đề Điện Năng + Nút đồng bộ + Cài đặt
            item(span = { GridItemSpan(2) }) {
                HomeHeader(
                    userName = if (lastKnownName.isNotBlank()) lastKnownName else (user?.displayName ?: ""),
                    isConnected = haConfig?.isConnected == true,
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

            // --- 1. THẺ CÔNG SUẤT VÀ APTOMAT CHÍNH (HERO CARD) ---
            item(span = { GridItemSpan(2) }) {
                EnergyMeterHeroCard(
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

            // --- 2. BỘ ĐIỀU KHIỂN TÍNH NĂNG APTOMAT & TEST CB (ZIJIAN) ---
            item(span = { GridItemSpan(2) }) {
                BreakerControlsCard(
                    powerData = powerData,
                    isConnected = haConfig?.isConnected == true,
                    isTestingBreaker = isTestingBreaker,
                    togglingControlKey = togglingControlKey,
                    onRequestSelfTest = {
                        showSelfTestConfirmDialog = true
                    },
                    onToggleControl = { entityId, newVal, key ->
                        scope.launch {
                            togglingControlKey = key
                            haRepo.toggleSwitch(entityId, newVal)
                            togglingControlKey = null
                        }
                    }
                )
            }

            // --- 3. THÔNG SỐ ĐIỆN LƯỚI & AN TOÀN CHI TIẾT ---
            item(span = { GridItemSpan(2) }) {
                ElectricalParametersCard(
                    powerData = powerData
                )
            }

            // --- 4. CÀI ĐẶT NGƯỠNG BẢO VỆ AN TOÀN ---
            item(span = { GridItemSpan(2) }) {
                ProtectionThresholdsCard(
                    powerData = powerData
                )
            }

            // --- 5. THẺ LỊCH SỬ TIÊU THỤ ĐIỆN 7 NGÀY GẦN NHẤT ---
            item(span = { GridItemSpan(2) }) {
                RecentEnergyHistoryCard(
                    dailyHistory = dailyHistory,
                    onOpenChart = { showEnergyChartDialog = true }
                )
            }

            // Bottom space for floating navigation bar
            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }

        // Hộp thoại xác nhận ngắt nguồn Aptomat chính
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
                        text = "Bạn có chắc chắn muốn ngắt Aptomat thông minh (Xiaomi MIoT Sanmei S1) không? Toàn bộ các thiết bị dùng điện sau công tơ này sẽ bị ngắt điện ngay lập tức.",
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

        // Hộp thoại xác nhận tự kiểm tra Aptomat (Test CB / Zijian)
        if (showSelfTestConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showSelfTestConfirmDialog = false },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = CyanNeon,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                },
                title = {
                    Text(
                        text = "Tự kiểm tra Aptomat (Zijian)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Hệ thống sẽ gửi tín hiệu kích hoạt chu trình tự kiểm tra cơ chế ngắt chống rò (RCBO Self-Test) của Aptomat Sanmei S1.",
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElectricBlue.copy(alpha = 0.08f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "Mục đích: Đảm bảo cảm biến dòng rò và cơ cấu dập hồ quang hoạt động nhạy bén, bảo vệ an toàn 100% trước nguy cơ giật điện.",
                                fontSize = 12.sp,
                                color = CyanNeon,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSelfTestConfirmDialog = false
                            scope.launch {
                                isTestingBreaker = true
                                haRepo.triggerBreakerSelfTest()
                                isTestingBreaker = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text("Bắt đầu kiểm tra", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSelfTestConfirmDialog = false }) {
                        Text("Hủy bỏ")
                    }
                }
            )
        }

        // Hộp thoại biểu đồ chi tiết sử dụng điện theo ngày và theo tháng
        if (showEnergyChartDialog) {
            LaunchedEffect(Unit) {
                haRepo.fetchDailyEnergyHistory(days = 14)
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
    }
}

@Composable
private fun HomeHeader(
    userName: String,
    isConnected: Boolean = false,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Hệ Thống Điện",
                color = textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) SuccessGreen else EnergyAmber)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isConnected) "Sanmei S1 • Trực tuyến" else "Chưa kết nối Home Assistant",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onSync,
                modifier = Modifier
                    .size(42.dp)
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
                    .size(42.dp)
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
private fun EnergyMeterHeroCard(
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
                Brush.horizontalGradient(listOf(CyanNeon.copy(alpha = 0.45f), ElectricBlue.copy(alpha = 0.35f))),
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
            // Header Row: Model & Quick Chart Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = CyanNeon,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aptomat Sanmei S1",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Xiaomi MIoT Smart Breaker",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }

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

            Spacer(modifier = Modifier.height(12.dp))

            if (!isConnected) {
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
                                Text(
                                    text = if (isSwitchOn) "ĐANG CẤP ĐIỆN" else "ĐÃ NGẮT NGUỒN",
                                    color = if (isSwitchOn) SuccessGreen else ErrorRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Switch(
                                    checked = isSwitchOn,
                                    onCheckedChange = { onToggleBreaker(it) },
                                    enabled = !isTogglingBreaker,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = SuccessGreen,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = ErrorRed.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier.size(width = 38.dp, height = 24.dp)
                                )
                            }
                        }
                    }
                }

                // Thước đo tỷ lệ tải công suất
                val maxWatts = powerData?.powerLimitW ?: (220.0 * (powerData?.overcurrentLimitA ?: 63.0))
                val loadRatio = if (maxWatts > 0) (watts / maxWatts).toFloat().coerceIn(0.01f, 1f) else 0.05f
                val loadPct = Math.round(loadRatio * 100)

                Spacer(modifier = Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mức tải: $loadPct% (Định mức 63A ~ 13.8 kW)",
                            color = textSecondary,
                            fontSize = 10.5.sp
                        )
                        Text(
                            text = if (loadPct < 50) "Tải nhẹ • An toàn" else if (loadPct < 85) "Tải trung bình" else "Tải cao",
                            color = if (loadPct < 50) SuccessGreen else if (loadPct < 85) EnergyAmber else ErrorRed,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(subCardColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(loadRatio)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CyanNeon, ElectricBlue)
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3 ô chỉ số: Hôm nay, Tháng này, Chỉ số công tơ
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
                                color = CyanNeon,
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
            }
        }
    }
}

@Composable
private fun BreakerControlsCard(
    powerData: PowerMeterData?,
    isConnected: Boolean,
    isTestingBreaker: Boolean,
    togglingControlKey: String?,
    onRequestSelfTest: () -> Unit,
    onToggleControl: (String, Boolean, String) -> Unit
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
                Brush.horizontalGradient(listOf(ElectricBlue.copy(alpha = 0.35f), CyanNeon.copy(alpha = 0.25f))),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title & Description
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = CyanNeon,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tính Năng & Điều Khiển Aptomat",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tự kiểm tra dòng rò (Zijian) & Tính năng an toàn",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // --- HERO ACTION: NÚT TEST CB TỰ KIỂM TRA (ZIJIAN) ---
            val isTesting = isTestingBreaker || (powerData?.isSelfTesting == true)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = isConnected && !isTesting) { onRequestSelfTest() }
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(CyanNeon.copy(alpha = 0.6f), ElectricBlue.copy(alpha = 0.5f))),
                        RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp),
                color = ElectricBlue.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricBlue, CyanNeon))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Test CB Tự Kiểm Tra (Zijian)",
                                color = textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTesting) "Đang thực hiện chu trình kiểm tra..." else "Kiểm tra cơ chế ngắt chống rò điện (RCBO)",
                                color = if (isTesting) CyanNeon else textSecondary,
                                fontSize = 11.sp
                            )
                            if (!powerData?.lastSelfTestTime.isNullOrBlank()) {
                                Text(
                                    text = "Lần test gần nhất: ${powerData?.lastSelfTestTime}",
                                    color = ElectricBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isTesting) CyanNeon.copy(alpha = 0.2f) else ElectricBlue,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = if (isTesting) "Đang test" else "Kích hoạt",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // --- DANH SÁCH CÁC CÔNG TẮC ĐIỀU KHIỂN TÍNH NĂNG ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Bảo vệ dòng rò (Leakage Protection)
                BreakerSwitchItem(
                    title = "Bảo vệ dòng rò (RCBO)",
                    subtitle = "Tự động ngắt điện tức thì khi rò rỉ",
                    icon = Icons.Rounded.Shield,
                    iconTint = SuccessGreen,
                    isChecked = powerData?.isLeakageProtOn ?: true,
                    isLoading = togglingControlKey == "leakage_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.leakageProtEntityId ?: "switch.leakage_protection"
                        onToggleControl(eid, newVal, "leakage_prot")
                    }
                )

                // 2. Khóa an toàn trẻ em (Child Lock)
                BreakerSwitchItem(
                    title = "Khóa phím trẻ em (Child Lock)",
                    subtitle = "Khóa nút bấm vật lý trên thân Aptomat",
                    icon = Icons.Rounded.Lock,
                    iconTint = EnergyAmber,
                    isChecked = powerData?.isChildLockOn ?: false,
                    isLoading = togglingControlKey == "child_lock",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.childLockEntityId ?: "switch.child_lock"
                        onToggleControl(eid, newVal, "child_lock")
                    }
                )

                // 3. Còi cảnh báo sự cố (Buzzer)
                BreakerSwitchItem(
                    title = "Còi cảnh báo sự cố (Buzzer)",
                    subtitle = "Phát âm thanh bíp khi quá tải / sự cố",
                    icon = Icons.Rounded.VolumeUp,
                    iconTint = CyanNeon,
                    isChecked = powerData?.isBuzzerOn ?: true,
                    isLoading = togglingControlKey == "buzzer",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.buzzerEntityId ?: "switch.buzzer"
                        onToggleControl(eid, newVal, "buzzer")
                    }
                )

                // 4. Màn hình hiển thị LCD trên CB (Display)
                BreakerSwitchItem(
                    title = "Màn hình hiển thị LCD",
                    subtitle = "Bật/Tắt màn hình trên thân Aptomat",
                    icon = Icons.Rounded.Tv,
                    iconTint = ElectricBlue,
                    isChecked = powerData?.isDisplayOn ?: true,
                    isLoading = togglingControlKey == "display",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.displayEntityId ?: "switch.display"
                        onToggleControl(eid, newVal, "display")
                    }
                )

                // 5. Đèn LED chỉ thị (Indicator LED)
                BreakerSwitchItem(
                    title = "Đèn LED chỉ thị",
                    subtitle = "Đèn báo trạng thái hoạt động trên thân CB",
                    icon = Icons.Rounded.LightMode,
                    iconTint = EnergyAmber,
                    isChecked = powerData?.isIndicatorLedOn ?: true,
                    isLoading = togglingControlKey == "indicator_led",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.indicatorLedEntityId ?: "switch.indicator"
                        onToggleControl(eid, newVal, "indicator_led")
                    }
                )
            }
        }
    }
}

@Composable
private fun BreakerSwitchItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    isChecked: Boolean,
    isLoading: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val subCardColor = MaterialTheme.colorScheme.surface
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = subCardColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        color = textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        color = textSecondary,
                        fontSize = 10.5.sp
                    )
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = CyanNeon,
                    strokeWidth = 2.dp
                )
            } else {
                Switch(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CyanNeon,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.size(width = 36.dp, height = 22.dp)
                )
            }
        }
    }
}

@Composable
private fun ElectricalParametersCard(
    powerData: PowerMeterData?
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
                Brush.horizontalGradient(listOf(ElectricBlue.copy(alpha = 0.3f), EnergyAmber.copy(alpha = 0.3f))),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Thông Số Điện Lưới & An Toàn",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Đo lường thời gian thực từ cảm biến Sanmei S1",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Hàng 1: Điện áp (V) & Dòng điện tải (A)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val volt = powerData?.voltage ?: 220.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Điện áp",
                    value = String.format(java.util.Locale.US, "%.1f V", volt),
                    badge = if (volt in 198.0..242.0) "Chuẩn 220V" else if (volt < 198.0) "Điện yếu" else "Quá áp",
                    badgeColor = if (volt in 198.0..242.0) SuccessGreen else EnergyAmber
                )

                val curr = powerData?.currentAmps ?: 0.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Dòng điện tải",
                    value = String.format(java.util.Locale.US, "%.2f A", curr),
                    badge = "Đang tải",
                    badgeColor = ElectricBlue
                )
            }

            // Hàng 2: Dòng rò (mA) & Nhiệt độ (°C)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val leakage = powerData?.leakageCurrentMa ?: 0.0
                val isSafeLeakage = leakage <= 15.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Dòng rò (RCBO)",
                    value = String.format(java.util.Locale.US, "%.0f mA", leakage),
                    badge = if (isSafeLeakage) "An toàn (<15mA)" else if (leakage <= 30.0) "Cần chú ý" else "Nguy hiểm",
                    badgeColor = if (isSafeLeakage) SuccessGreen else if (leakage <= 30.0) EnergyAmber else ErrorRed
                )

                val temp = powerData?.temperatureC ?: 0.0
                val isSafeTemp = temp < 55.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Nhiệt độ Aptomat",
                    value = if (temp > 0) String.format(java.util.Locale.US, "%.0f °C", temp) else "-- °C",
                    badge = if (isSafeTemp) "Mát (<55°C)" else if (temp < 65.0) "Ấm" else "Nóng",
                    badgeColor = if (isSafeTemp) SuccessGreen else if (temp < 65.0) EnergyAmber else ErrorRed
                )
            }

            // Hàng 3: Hệ số công suất cosφ & Tần số Hz
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pf = powerData?.powerFactor ?: 0.98
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Hệ số công suất",
                    value = String.format(java.util.Locale.US, "%.2f", pf),
                    badge = if (pf >= 0.90) "Tối ưu cosφ" else "Bình thường",
                    badgeColor = CyanNeon
                )

                val freq = powerData?.frequencyHz ?: 50.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Tần số lưới",
                    value = String.format(java.util.Locale.US, "%.1f Hz", freq),
                    badge = "Chuẩn 50Hz",
                    badgeColor = textSecondary
                )
            }

            // Footer: Trạng thái an toàn thiết bị & Thời gian cập nhật
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = subCardColor,
                border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val rawStatus = powerData?.deviceStatus?.trim().orEmpty()
                        val statusText = when {
                            rawStatus.isBlank() || rawStatus.toDoubleOrNull() != null || rawStatus == "0" -> "Hệ thống an toàn • Không có lỗi"
                            rawStatus.contains("no fault", ignoreCase = true) -> "Hệ thống an toàn • Không có lỗi"
                            rawStatus.equals("normal", ignoreCase = true) || rawStatus.equals("ok", ignoreCase = true) -> "Hệ thống an toàn • Không có lỗi"
                            else -> rawStatus
                        }
                        Text(
                            text = statusText,
                            color = SuccessGreen,
                            fontSize = 11.5.sp,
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
private fun ParameterItemBox(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    badge: String,
    badgeColor: Color
) {
    val subCardColor = MaterialTheme.colorScheme.surface
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        color = subCardColor,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(text = title, color = textSecondary, fontSize = 10.5.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = badge,
                color = badgeColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ProtectionThresholdsCard(
    powerData: PowerMeterData?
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
                Brush.horizontalGradient(listOf(EnergyAmber.copy(alpha = 0.35f), CyanNeon.copy(alpha = 0.25f))),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = EnergyAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ngưỡng Cài Đặt An Toàn Aptomat",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tiêu chuẩn tự động bảo vệ của Sanmei S1 RCBO",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Ngưỡng dòng rò
                Surface(
                    modifier = Modifier.weight(1f),
                    color = subCardColor,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Dòng rò ngắt", color = textSecondary, fontSize = 10.sp)
                        Text(
                            text = "${(powerData?.leakageLimitMa ?: 30.0).toInt()} mA",
                            color = SuccessGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Chống giật IEC", color = textSecondary, fontSize = 9.sp)
                    }
                }

                // Quá dòng
                Surface(
                    modifier = Modifier.weight(1f),
                    color = subCardColor,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Quá dòng tải", color = textSecondary, fontSize = 10.sp)
                        Text(
                            text = "${(powerData?.overcurrentLimitA ?: 63.0).toInt()} A",
                            color = ElectricBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Tối đa ~13.8 kW", color = textSecondary, fontSize = 9.sp)
                    }
                }

                // Điện áp an toàn
                Surface(
                    modifier = Modifier.weight(1f),
                    color = subCardColor,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Dải điện áp", color = textSecondary, fontSize = 10.sp)
                        Text(
                            text = "165V-275V",
                            color = CyanNeon,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Chống sụt/quá áp", color = textSecondary, fontSize = 9.sp)
                    }
                }

                // Nhiệt độ
                Surface(
                    modifier = Modifier.weight(1f),
                    color = subCardColor,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(text = "Nhiệt độ CB", color = textSecondary, fontSize = 10.sp)
                        Text(
                            text = "${(powerData?.tempLimitC ?: 70.0).toInt()} °C",
                            color = EnergyAmber,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Chống cháy nổ", color = textSecondary, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentEnergyHistoryCard(
    dailyHistory: List<DailyEnergyRecord>,
    onOpenChart: () -> Unit
) {
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onOpenChart() }
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timeline,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Lịch sử tiêu thụ 7 ngày gần nhất",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = "Chạm để xem biểu đồ chi tiết & tính tiền điện EVN",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (dailyHistory.isEmpty()) {
                Text(
                    text = "Đang tải dữ liệu lịch sử từ máy chủ...",
                    fontSize = 12.sp,
                    color = textSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                val recent7 = dailyHistory.take(7).reversed()
                val maxKwh = (recent7.maxOfOrNull { it.kwhUsed } ?: 1.0).coerceAtLeast(0.5)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    recent7.forEach { record ->
                        val isNonZero = record.kwhUsed > 0.01
                        val ratio = if (isNonZero) (record.kwhUsed / maxKwh).toFloat().coerceIn(0.14f, 1f) else 0f
                        val barHeight = if (isNonZero) (46 * ratio).dp + 6.dp else 5.dp

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", record.kwhUsed),
                                fontSize = 10.sp,
                                fontWeight = if (isNonZero) FontWeight.Bold else FontWeight.Normal,
                                color = if (isNonZero) textPrimary else textSecondary.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isNonZero) {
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
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (record.dayLabel) {
                                    "Hôm nay" -> "H.nay"
                                    "Hôm qua" -> "H.qua"
                                    else -> record.dayLabel.ifBlank { record.date.takeLast(5) }
                                },
                                fontSize = 9.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
