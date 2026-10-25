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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.DailyEnergyRecord
import shuzuko.home.domain.model.HaFaultSetting
import shuzuko.home.domain.model.PowerMeterData
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

data class FaultSettingEditTarget(
    val title: String,
    val entityId: String?,
    val currentValue: Double,
    val unit: String,
    val min: Double,
    val max: Double,
    val step: Double = 1.0,
    val isSelect: Boolean = false,
    val options: List<String> = emptyList(),
    val currentOption: String = ""
)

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

    var isSyncing by remember { mutableStateOf(false) }
    var syncErrorMessage by remember { mutableStateOf<String?>(null) }
    var isTogglingBreaker by remember { mutableStateOf(false) }
    var showBreakerOffDialog by remember { mutableStateOf(false) }
    var showSelfTestConfirmDialog by remember { mutableStateOf(false) }
    var showEnergyChartDialog by remember { mutableStateOf(false) }
    var isTestingBreaker by remember { mutableStateOf(false) }
    var togglingControlKey by remember { mutableStateOf<String?>(null) }

    // Dialog chỉnh sửa ngưỡng sự cố (Fault Settings)
    var editingFaultSetting by remember { mutableStateOf<FaultSettingEditTarget?>(null) }
    var isSavingFaultSetting by remember { mutableStateOf(false) }

    fun refreshAllData() {
        if (haConfig?.isConnected == true) {
            scope.launch {
                isSyncing = true
                syncErrorMessage = null
                val res = haRepo.syncAll()
                if (res.isFailure) {
                    syncErrorMessage = res.exceptionOrNull()?.message ?: "Lỗi đồng bộ dữ liệu"
                }
                haRepo.fetchDailyEnergyHistory(days = 7)
                isSyncing = false
            }
        }
    }

    LaunchedEffect(haConfig?.isConnected) {
        if (haConfig?.isConnected == true) {
            refreshAllData()
            haRepo.startRealtimeStream()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            haRepo.stopRealtimeStream()
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Tiêu đề màn hình & Trạng thái kết nối
            item(span = { GridItemSpan(2) }) {
                val userName = user?.displayName?.ifBlank { null }
                    ?: user?.phoneNumber?.takeLast(4)?.let { "User $it" }
                    ?: "Bạn"
                HomeHeader(
                    userName = userName,
                    isConnected = haConfig?.isConnected == true,
                    isSyncing = isSyncing,
                    onSync = { refreshAllData() },
                    onNavigateToSettings = onNavigateToSettings
                )
            }

            // Banner lỗi nếu có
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

            // =========================================================================
            // --- 1. THẺ CÔNG SUẤT VÀ APTOMAT CHÍNH (HERO CARD) ---
            // =========================================================================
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

            // =========================================================================
            // --- 2. THÔNG SỐ ĐIỆN LƯỚI & AN TOÀN (ĐƯA NGAY DƯỚI CARD ĐẦU TIÊN) ---
            // =========================================================================
            item(span = { GridItemSpan(2) }) {
                ElectricalParametersCard(
                    powerData = powerData
                )
            }

            // =========================================================================
            // --- 3. BỘ ĐIỀU KHIỂN TÍNH NĂNG APTOMAT & KIỂM TRA NGẮT DÒNG RÒ (RCBO) ---
            // =========================================================================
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

            // =========================================================================
            // --- 4. CÀI ĐẶT NGƯỠNG BẢO VỆ SỰ CỐ (FAULT SETTINGS) ---
            // =========================================================================
            item(span = { GridItemSpan(2) }) {
                FaultSettingsCard(
                    powerData = powerData,
                    onEditSetting = { target ->
                        editingFaultSetting = target
                    }
                )
            }

            // =========================================================================
            // --- 5. THẺ LỊCH SỬ TIÊU THỤ ĐIỆN 7 NGÀY GẦN NHẤT ---
            // =========================================================================
            item(span = { GridItemSpan(2) }) {
                RecentEnergyHistoryCard(
                    dailyHistory = dailyHistory,
                    onOpenChart = { showEnergyChartDialog = true }
                )
            }

            // Khoảng trống dưới cùng tránh bị thanh bottom navigation che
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
                        text = "Xác nhận ngắt Aptomat tổng",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "Bạn có chắc chắn muốn ngắt nguồn điện toàn nhà không? Toàn bộ các thiết bị dùng điện sau Aptomat này sẽ bị ngắt điện ngay lập tức.",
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

        // Hộp thoại xác nhận kiểm tra ngắt dòng rò (RCBO Self-Test)
        if (showSelfTestConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showSelfTestConfirmDialog = false },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.16f)),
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
                        text = "Kiểm Tra Ngắt Dòng Rò (RCBO)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Hệ thống sẽ gửi tín hiệu kích hoạt chu trình tự kiểm tra cơ chế ngắt chống rò (RCBO Self-Test) của Aptomat.",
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

        // Hộp thoại chỉnh sửa ngưỡng an toàn sự cố (Fault Setting Edit Dialog)
        editingFaultSetting?.let { target ->
            FaultSettingEditDialog(
                target = target,
                isSaving = isSavingFaultSetting,
                onDismiss = { editingFaultSetting = null },
                onSaveNumber = { newVal ->
                    scope.launch {
                        isSavingFaultSetting = true
                        if (!target.entityId.isNullOrBlank()) {
                            haRepo.setNumberValue(target.entityId, newVal)
                        }
                        isSavingFaultSetting = false
                        editingFaultSetting = null
                    }
                },
                onSaveOption = { newOpt ->
                    scope.launch {
                        isSavingFaultSetting = true
                        if (!target.entityId.isNullOrBlank()) {
                            haRepo.selectOption(target.entityId, newOpt)
                        }
                        isSavingFaultSetting = false
                        editingFaultSetting = null
                    }
                }
            )
        }

        // Hộp thoại biểu đồ chi tiết sử dụng điện theo ngày và theo tháng
        if (showEnergyChartDialog) {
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
    isConnected: Boolean,
    isSyncing: Boolean,
    onSync: () -> Unit,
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
                text = "Quản Lý Điện Năng",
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
                    text = if (isConnected) "Đã kết nối • Trực tuyến" else "Chưa kết nối Home Assistant",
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

// =============================================================================
// --- CARD 1: CÔNG SUẤT VÀ APTOMAT CHÍNH ---
// =============================================================================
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
            // Header Row: Tiêu đề & Nút biểu đồ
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
                        text = "Công Suất Tiêu Thụ",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Aptomat tổng",
                        color = textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onNavigateToSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kết nối ngay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Hiển thị công suất lớn (Watts) & Công tắc nguồn
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val watts = powerData?.powerWatts ?: 0.0
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (watts >= 1000.0) String.format(java.util.Locale.US, "%.2f", watts / 1000.0)
                                else String.format(java.util.Locale.US, "%.0f", watts),
                                color = textPrimary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (watts >= 1000.0) "kW" else "W",
                                color = CyanNeon,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            text = if (powerData?.isSwitchOn == true) "Đang cấp điện phụ tải" else "Aptomat đang ngắt nguồn",
                            color = if (powerData?.isSwitchOn == true) SuccessGreen else ErrorRed,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Công tắc Aptomat tổng
                    Column(horizontalAlignment = Alignment.End) {
                        if (isTogglingBreaker) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = CyanNeon,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            val isSwitchOn = powerData?.isSwitchOn ?: true
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSwitchOn) SuccessGreen.copy(alpha = 0.15f) else ErrorRed.copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSwitchOn) SuccessGreen.copy(alpha = 0.4f) else ErrorRed.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.clickable { onToggleBreaker(!isSwitchOn) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                        contentDescription = null,
                                        tint = if (isSwitchOn) SuccessGreen else ErrorRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isSwitchOn) "BẬT" else "TẮT",
                                        color = if (isSwitchOn) SuccessGreen else ErrorRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Aptomat chính",
                            fontSize = 10.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Thanh đo phần trăm công suất tải tối đa
                val maxWatts = (powerData?.overcurrentLimitA ?: 63.0) * (powerData?.voltage ?: 220.0)
                val safeMaxWatts = if (maxWatts > 1000.0) maxWatts else 13800.0
                val currentW = powerData?.powerWatts ?: 0.0
                val loadRatio = (currentW / safeMaxWatts).toFloat().coerceIn(0.01f, 1f)
                val animatedLoad by animateFloatAsState(targetValue = loadRatio, label = "load")

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tải phụ tải: ${(loadRatio * 100).toInt()}% định mức",
                            fontSize = 10.5.sp,
                            color = textSecondary
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f kW max", safeMaxWatts / 1000.0),
                            fontSize = 10.5.sp,
                            color = textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(subCardColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedLoad)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CyanNeon, if (loadRatio > 0.8f) ErrorRed else ElectricBlue)
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Hàng 2 thẻ: Hôm nay (kWh) & Tháng này (kWh)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Thẻ điện hôm nay
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenChart() },
                        color = subCardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(CyanNeon.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = CyanNeon,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = "Hôm nay", color = textSecondary, fontSize = 10.sp)
                                val todayKwh = powerData?.todayKwh ?: 0.0
                                Text(
                                    text = String.format(java.util.Locale.US, "%.2f kWh", todayKwh),
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Thẻ điện tháng này
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenChart() },
                        color = subCardColor,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = "Tháng này", color = textSecondary, fontSize = 10.sp)
                                val monthKwh = powerData?.monthKwh ?: 0.0
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f kWh", monthKwh),
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// --- CARD 2: THÔNG SỐ ĐIỆN LƯỚI & AN TOÀN (ĐẶT NGAY DƯỚI CARD CÔNG SUẤT) ---
// =============================================================================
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
                        text = "Thông Số Điện Lưới & Trạng Thái",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Đo lường thời gian thực từ cảm biến điện",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Hàng 1: Dòng điện tải (A) & Điện áp (V)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val curr = powerData?.currentAmps ?: 0.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Dòng điện tải",
                    value = String.format(java.util.Locale.US, "%.2f A", curr),
                    badge = "Đang tải",
                    badgeColor = ElectricBlue
                )

                val volt = powerData?.voltage
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Điện áp",
                    value = if (volt != null && volt > 0) String.format(java.util.Locale.US, "%.1f V", volt) else "-- V",
                    badge = if (volt != null && volt in 198.0..242.0) "Chuẩn 220V" else if (volt != null && volt < 198.0) "Điện yếu" else if (volt != null) "Quá áp" else "Chờ cập nhật",
                    badgeColor = if (volt != null && volt in 198.0..242.0) SuccessGreen else EnergyAmber
                )
            }

            // Hàng 2: Nhiệt độ (°C) & Dòng rò (mA)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val temp = powerData?.temperatureC ?: 0.0
                val isSafeTemp = temp < 55.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Nhiệt độ Aptomat",
                    value = if (temp > 0) String.format(java.util.Locale.US, "%.0f °C", temp) else "-- °C",
                    badge = if (isSafeTemp) "Mát (<55°C)" else if (temp < 65.0) "Ấm" else "Nóng",
                    badgeColor = if (isSafeTemp) SuccessGreen else if (temp < 65.0) EnergyAmber else ErrorRed
                )

                val leakage = powerData?.leakageCurrentMa ?: 0.0
                val isSafeLeakage = leakage <= 15.0
                ParameterItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Dòng rò (RCBO)",
                    value = String.format(java.util.Locale.US, "%.0f mA", leakage),
                    badge = if (isSafeLeakage) "An toàn (<15mA)" else if (leakage <= 30.0) "Cần chú ý" else "Nguy hiểm",
                    badgeColor = if (isSafeLeakage) SuccessGreen else if (leakage <= 30.0) EnergyAmber else ErrorRed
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

// =============================================================================
// --- CARD 3: ĐIỀU KHIỂN CHỨC NĂNG & KIỂM TRA NGẮT DÒNG RÒ (RCBO) ---
// =============================================================================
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(ElectricBlue.copy(alpha = 0.4f), CyanNeon.copy(alpha = 0.4f))),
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
                        text = "Kiểm tra dòng rò RCBO & Tính năng an toàn",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // --- HERO ACTION: NÚT KIỂM TRA NGẮT DÒNG RÒ (RCBO) ---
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
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricBlue, CyanNeon))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Test dòng rò (RCBO)",
                                color = textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isTesting) "Đang chạy chu trình kiểm tra..." else "Thử cơ chế ngắt chống giật",
                                color = if (isTesting) CyanNeon else textSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!powerData?.lastSelfTestTime.isNullOrBlank()) {
                                Text(
                                    text = "Gần nhất: ${powerData?.lastSelfTestTime}",
                                    color = ElectricBlue,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                            text = if (isTesting) "Đang test" else "Kiểm tra",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // --- DANH SÁCH CÁC CÔNG TẮC ĐIỀU KHIỂN TÍNH NĂNG TỪ HOME ASSISTANT ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Tự ngắt khi phát hiện dòng rò (fault-setting electric_leakage_set)
                BreakerSwitchItem(
                    title = "Tự ngắt khi phát hiện dòng rò",
                    subtitle = "Tự nhảy CB khi dòng rò vượt ngưỡng mA",
                    icon = Icons.Rounded.Shield,
                    iconTint = SuccessGreen,
                    isChecked = powerData?.isLeakageTripProtOn ?: true,
                    isLoading = togglingControlKey == "leakage_trip_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.leakageTripProtEntityId ?: "switch.fault_setting_electric_leakage_set"
                        onToggleControl(eid, newVal, "leakage_trip_prot")
                    }
                )

                // 2. Bảo vệ quá dòng tải
                BreakerSwitchItem(
                    title = "Bảo vệ quá dòng tải",
                    subtitle = "Tự ngắt khi quá ampe định mức",
                    icon = Icons.Rounded.Speed,
                    iconTint = ElectricBlue,
                    isChecked = powerData?.isOvercurrentProtOn ?: true,
                    isLoading = togglingControlKey == "overcurrent_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.overcurrentProtEntityId ?: "switch.fault_setting_overcurrent_set"
                        onToggleControl(eid, newVal, "overcurrent_prot")
                    }
                )

                // 3. Bảo vệ quá áp lưới điện
                BreakerSwitchItem(
                    title = "Bảo vệ quá áp lưới điện",
                    subtitle = "Bảo vệ khi điện lưới dâng cao",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    iconTint = CyanNeon,
                    isChecked = powerData?.isOvervoltageProtOn ?: true,
                    isLoading = togglingControlKey == "overvoltage_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.overvoltageProtEntityId ?: "switch.fault_setting_overvoltage_set"
                        onToggleControl(eid, newVal, "overvoltage_prot")
                    }
                )

                // 4. Bảo vệ thấp áp (Sụt nguồn)
                BreakerSwitchItem(
                    title = "Bảo vệ thấp áp (Sụt nguồn)",
                    subtitle = "Ngắt nguồn tránh hư thiết bị khi sụt áp",
                    icon = Icons.AutoMirrored.Rounded.TrendingDown,
                    iconTint = CyanAccent,
                    isChecked = powerData?.isUndervoltageProtOn ?: true,
                    isLoading = togglingControlKey == "undervoltage_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.undervoltageProtEntityId ?: "switch.fault_setting_undervoltage_set"
                        onToggleControl(eid, newVal, "undervoltage_prot")
                    }
                )

                // 5. Bảo vệ quá nhiệt Aptomat
                BreakerSwitchItem(
                    title = "Bảo vệ quá nhiệt Aptomat",
                    subtitle = "Chống cháy nổ nhiệt thân vỏ CB",
                    icon = Icons.Rounded.Thermostat,
                    iconTint = EnergyAmber,
                    isChecked = powerData?.isTempProtOn ?: true,
                    isLoading = togglingControlKey == "temp_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.tempProtEntityId ?: "switch.fault_setting_temperature_alarm"
                        onToggleControl(eid, newVal, "temp_prot")
                    }
                )

                // 6. Bảo vệ công suất tải
                BreakerSwitchItem(
                    title = "Bảo vệ công suất tải",
                    subtitle = "Cảnh báo khi tải vượt ngưỡng kW",
                    icon = Icons.Rounded.FlashOn,
                    iconTint = EnergyAmber,
                    isChecked = powerData?.isPowerProtOn ?: true,
                    isLoading = togglingControlKey == "power_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.powerProtEntityId ?: "switch.fault_setting_electric_alarm_set"
                        onToggleControl(eid, newVal, "power_prot")
                    }
                )

                // 7. Chống dòng rò phần cứng RCBO (custom leakage_protection)
                BreakerSwitchItem(
                    title = "Chống dòng rò phần cứng (RCBO)",
                    subtitle = "Mô-đun cảm biến bảo vệ chống giật",
                    icon = Icons.Rounded.Security,
                    iconTint = CyanNeon,
                    isChecked = powerData?.isLeakageProtOn ?: true,
                    isLoading = togglingControlKey == "leakage_prot",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.leakageProtEntityId ?: "switch.custom_leakage_protection"
                        onToggleControl(eid, newVal, "leakage_prot")
                    }
                )

                // 8. Khóa an toàn trẻ em (Child Lock)
                BreakerSwitchItem(
                    title = "Khóa phím trẻ em (Child Lock)",
                    subtitle = "Khóa nút bấm vật lý trên thân Aptomat",
                    icon = Icons.Rounded.Lock,
                    iconTint = EnergyAmber,
                    isChecked = powerData?.isChildLockOn ?: false,
                    isLoading = togglingControlKey == "child_lock",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.childLockEntityId ?: "switch.custom_child_lock"
                        onToggleControl(eid, newVal, "child_lock")
                    }
                )

                // 9. Còi cảnh báo sự cố (Buzzer)
                BreakerSwitchItem(
                    title = "Còi cảnh báo sự cố (Buzzer)",
                    subtitle = "Phát âm thanh bíp khi quá tải / sự cố",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    iconTint = CyanNeon,
                    isChecked = powerData?.isBuzzerOn ?: true,
                    isLoading = togglingControlKey == "buzzer",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.buzzerEntityId ?: "switch.custom_beep_switch"
                        onToggleControl(eid, newVal, "buzzer")
                    }
                )

                // 10. Màn hình hiển thị LCD trên CB (Display)
                BreakerSwitchItem(
                    title = "Màn hình hiển thị LCD",
                    subtitle = "Bật/Tắt màn hình trên thân Aptomat",
                    icon = Icons.Rounded.Tv,
                    iconTint = ElectricBlue,
                    isChecked = powerData?.isDisplayOn ?: true,
                    isLoading = togglingControlKey == "display",
                    onCheckedChange = { newVal ->
                        val eid = powerData?.displayEntityId ?: "switch.custom_display_switch"
                        onToggleControl(eid, newVal, "display")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = textSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

// =============================================================================
// --- CARD 4: CÀI ĐẶT NGƯỠNG BẢO VỆ SỰ CỐ (FAULT SETTINGS) ---
// =============================================================================
@Composable
private fun FaultSettingsCard(
    powerData: PowerMeterData?,
    onEditSetting: (FaultSettingEditTarget) -> Unit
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
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = EnergyAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cài Đặt Ngưỡng Bảo Vệ (Fault Settings)",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Chạm để tùy chỉnh ngưỡng ngắt sự cố trên Home Assistant",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // 3 Hàng cài đặt ngưỡng bảo vệ (6 ngưỡng thực tế từ Home Assistant)
            // Hàng 1: Dòng rò ngắt (mA) & Quá dòng tải (A)
            val leakageLimit = (powerData?.leakageLimitMa?.takeIf { it > 0 }) ?: 33.0
            val overcurrent = powerData?.overcurrentLimitA ?: 63.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FaultSettingItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Dòng rò ngắt (RCBO)",
                    value = "${leakageLimit.toInt()} mA",
                    valueColor = SuccessGreen,
                    subtext = "Bảo vệ chống giật",
                    onClick = {
                        onEditSetting(
                            FaultSettingEditTarget(
                                title = "Ngưỡng dòng rò ngắt (RCBO)",
                                entityId = powerData?.leakageLimitEntityId ?: "number.fault_setting_eakage_alarm",
                                currentValue = leakageLimit,
                                unit = "mA",
                                min = 10.0,
                                max = 100.0,
                                step = 1.0
                            )
                        )
                    }
                )

                FaultSettingItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Quá dòng tải",
                    value = "${overcurrent.toInt()} A",
                    valueColor = ElectricBlue,
                    subtext = "Tự ngắt khi quá tải",
                    onClick = {
                        onEditSetting(
                            FaultSettingEditTarget(
                                title = "Ngưỡng quá dòng bảo vệ",
                                entityId = powerData?.overcurrentLimitEntityId ?: "number.fault_setting_overcurrent_alarm",
                                currentValue = overcurrent,
                                unit = "A",
                                min = 1.0,
                                max = 63.0,
                                step = 1.0
                            )
                        )
                    }
                )
            }

            // Hàng 2: Quá áp ngắt (V) & Thấp áp ngắt (V)
            val overvoltage = powerData?.overvoltageLimitV ?: 265.0
            val undervoltage = powerData?.undervoltageLimitV ?: 165.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FaultSettingItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Quá áp ngắt",
                    value = "${overvoltage.toInt()} V",
                    valueColor = CyanNeon,
                    subtext = "Bảo vệ điện áp cao",
                    onClick = {
                        onEditSetting(
                            FaultSettingEditTarget(
                                title = "Ngưỡng bảo vệ quá áp",
                                entityId = powerData?.overvoltageLimitEntityId ?: "number.fault_setting_overvoltage_alarm",
                                currentValue = overvoltage,
                                unit = "V",
                                min = 220.0,
                                max = 300.0,
                                step = 1.0
                            )
                        )
                    }
                )

                FaultSettingItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Thấp áp ngắt",
                    value = "${undervoltage.toInt()} V",
                    valueColor = CyanAccent,
                    subtext = "Chống sụt nguồn",
                    onClick = {
                        onEditSetting(
                            FaultSettingEditTarget(
                                title = "Ngưỡng bảo vệ thấp áp",
                                entityId = powerData?.undervoltageLimitEntityId ?: "number.fault_setting_undervoltage_alarm",
                                currentValue = undervoltage,
                                unit = "V",
                                min = 70.0,
                                max = 220.0,
                                step = 1.0
                            )
                        )
                    }
                )
            }

            // Hàng 3: Nhiệt độ ngắt (°C) & Công suất cảnh báo (W)
            val tempLimit = powerData?.tempLimitC ?: 80.0
            val powerLimit = powerData?.powerLimitW ?: 20.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FaultSettingItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Nhiệt độ ngắt",
                    value = "${tempLimit.toInt()} °C",
                    valueColor = EnergyAmber,
                    subtext = "Chống cháy nổ CB",
                    onClick = {
                        onEditSetting(
                            FaultSettingEditTarget(
                                title = "Ngưỡng ngắt nhiệt độ",
                                entityId = powerData?.tempLimitEntityId ?: "number.fault_setting_high_temperature_alarm",
                                currentValue = tempLimit,
                                unit = "°C",
                                min = 40.0,
                                max = 150.0,
                                step = 1.0
                            )
                        )
                    }
                )

                FaultSettingItemBox(
                    modifier = Modifier.weight(1f),
                    title = "Công suất cảnh báo",
                    value = if (powerLimit % 1.0 == 0.0) "${powerLimit.toInt()} kW" else String.format(java.util.Locale.US, "%.1f kW", powerLimit),
                    valueColor = EnergyAmber,
                    subtext = "Bảo vệ công suất tải",
                    onClick = {
                        onEditSetting(
                            FaultSettingEditTarget(
                                title = "Ngưỡng công suất cảnh báo",
                                entityId = powerData?.powerLimitEntityId ?: "number.fault_setting_electric_alarm",
                                currentValue = powerLimit,
                                unit = "kW",
                                min = 0.0,
                                max = 26.0,
                                step = 1.0
                            )
                        )
                    }
                )
            }

            // Ghi chú sự cố gần nhất
            if (!powerData?.lastFaultReason.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Nhật ký sự cố gần nhất: ${powerData?.lastFaultReason}",
                            color = ErrorRed,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FaultSettingItemBox(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    valueColor: Color,
    subtext: String,
    onClick: () -> Unit
) {
    val subCardColor = MaterialTheme.colorScheme.surface
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        color = subCardColor,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(
                text = title,
                color = textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = valueColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtext,
                    color = textSecondary,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

// =============================================================================
// --- DIALOG CHỈNH SỬA THÔNG SỐ CÀI ĐẶT LỖI (FAULT SETTING EDIT DIALOG) ---
// =============================================================================
@Composable
private fun FaultSettingEditDialog(
    target: FaultSettingEditTarget,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveNumber: (Double) -> Unit,
    onSaveOption: (String) -> Unit
) {
    var numValue by remember(target) { mutableDoubleStateOf(target.currentValue.coerceIn(target.min, target.max)) }
    var selectedOption by remember(target) { mutableStateOf(target.currentOption) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(EnergyAmber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = EnergyAmber,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = target.title,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (target.isSelect) {
                    // Lựa chọn theo danh sách Options (Select domain)
                    Text(
                        text = "Chọn chế độ hoạt động:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        target.options.forEach { opt ->
                            val isSelected = opt == selectedOption
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedOption = opt },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) CyanNeon.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) CyanNeon else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = opt,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) CyanNeon else MaterialTheme.colorScheme.onBackground
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = CyanNeon,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Chỉnh sửa số (Number domain)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (numValue % 1.0 == 0.0) "${numValue.toInt()}" else String.format(java.util.Locale.US, "%.1f", numValue),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CyanNeon
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = target.unit,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // Slider chỉnh số
                    val range = (target.max - target.min).coerceAtLeast(1.0)
                    Slider(
                        value = numValue.toFloat().coerceIn(target.min.toFloat(), target.max.toFloat()),
                        onValueChange = { newVal ->
                            val step = target.step.coerceAtLeast(0.1)
                            val rounded = (Math.round(newVal / step) * step)
                            numValue = rounded.coerceIn(target.min, target.max)
                        },
                        valueRange = target.min.toFloat()..target.max.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = CyanNeon,
                            activeTrackColor = CyanNeon,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tối thiểu: ${target.min.toInt()} ${target.unit}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Tối đa: ${target.max.toInt()} ${target.unit}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Các nút điều chỉnh bước nhảy nhanh
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.clickable {
                                numValue = (numValue - target.step).coerceAtLeast(target.min)
                            }
                        ) {
                            Text(
                                text = "- ${target.step.toInt()}",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.clickable {
                                numValue = (numValue + target.step).coerceAtMost(target.max)
                            }
                        ) {
                            Text(
                                text = "+ ${target.step.toInt()}",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (target.isSelect) {
                        onSaveOption(selectedOption)
                    } else {
                        onSaveNumber(numValue)
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Lưu cài đặt", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Hủy")
            }
        }
    )
}

// =============================================================================
// --- CARD 5: THẺ LỊCH SỬ TIÊU THỤ 7 NGÀY GẦN NHẤT ---
// =============================================================================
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
