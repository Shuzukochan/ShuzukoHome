package shuzuko.home.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
    var isTogglingBreaker by remember { mutableStateOf(false) }
    var showEnergyChartDialog by remember { mutableStateOf(false) }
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

    // Tự động đồng bộ nguồn điện ngay khi mở màn hình
    LaunchedEffect(haConfig?.isConnected) {
        if (haConfig?.isConnected == true) {
            refreshAllData()
            haRepo.fetchDailyEnergyHistory(days = 7)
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

            // --- 1. THẺ CÔNG TƠ ĐIỆN CHÍNH (APTOMAT SANMEI S1) ---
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

            // --- 2. THẺ LỊCH SỬ TIÊU THỤ ĐIỆN 7 NGÀY GẦN NHẤT ---
            item(span = { GridItemSpan(2) }) {
                RecentEnergyHistoryCard(
                    dailyHistory = dailyHistory,
                    onOpenChart = { showEnergyChartDialog = true }
                )
            }

            // --- 3. THẺ THÔNG SỐ BẢO VỆ & AN TOÀN ĐIỆN LƯỚI ---
            item(span = { GridItemSpan(2) }) {
                ElectricalSafetyCard(powerData = powerData)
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (userName.isNotBlank()) "Xin chào, $userName" else "Xin chào bạn",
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
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(EnergyAmber)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Giám sát công tơ điện thông minh",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Công tơ điện Sanmei S1",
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

            Spacer(modifier = Modifier.height(10.dp))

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
                            text = "Chạm để xem biểu đồ chi tiết",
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
                val maxKwh = (dailyHistory.maxOfOrNull { it.kwhUsed } ?: 1.0).coerceAtLeast(1.0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    dailyHistory.takeLast(7).forEach { record ->
                        val ratio = (record.kwhUsed / maxKwh).toFloat().coerceIn(0.12f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", record.kwhUsed),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height((50 * ratio).dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(CyanNeon, ElectricBlue)
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = record.dayLabel.ifBlank { record.date.takeLast(5) },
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

@Composable
private fun ElectricalSafetyCard(powerData: PowerMeterData?) {
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(SuccessGreen.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Tiêu chuẩn an toàn & Chất lượng điện",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "Tự động ngắt khi phát hiện sự cố",
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Tần số định mức", fontSize = 11.sp, color = textSecondary)
                    Text(
                        text = "50.0 Hz",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }

                Column {
                    Text(text = "Hệ số công suất", fontSize = 11.sp, color = textSecondary)
                    Text(
                        text = if (powerData?.powerFactor != null) "PF ${powerData.powerFactor}" else "PF 0.98",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }

                Column {
                    Text(text = "Giới hạn quá tải", fontSize = 11.sp, color = textSecondary)
                    Text(
                        text = "63 A",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }

                Column {
                    Text(text = "Chống giật rò", fontSize = 11.sp, color = textSecondary)
                    Text(
                        text = "≤ 30 mA",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                }
            }
        }
    }
}
