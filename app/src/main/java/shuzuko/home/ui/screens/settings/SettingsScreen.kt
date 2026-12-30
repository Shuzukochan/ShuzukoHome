package shuzuko.home.ui.screens.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.domain.model.ElectricityPricingConfig
import shuzuko.home.domain.model.ElectricityPricingMode
import shuzuko.home.domain.model.HomeAssistantConfig
import shuzuko.home.domain.model.User
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

@Composable
fun SettingsScreen(
    user: User?,
    haConfig: HomeAssistantConfig?,
    openHaConfigOnStart: Boolean = false,
    onHaConfigOpened: () -> Unit = {},
    onOpenNetwork: () -> Unit = {},
    currentThemeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onLogout: () -> Unit
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val appVersionName = remember(context) {
        try {
            val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showHaConfigDialog by remember { mutableStateOf(false) }
    var showDisconnectHaDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showElectricityPriceDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    // Mở thẳng hộp thoại kết nối khi được chuyển tới từ màn hình "Kết nối Home Assistant"
    androidx.compose.runtime.LaunchedEffect(openHaConfigOnStart) {
        if (openHaConfigOnStart) {
            showHaConfigDialog = true
            onHaConfigOpened()
        }
    }

    val electricPricingConfig by ShuzukoApplication.instance.preferencesManager.electricPricingFlow.collectAsState()
    val isDemoMode by haRepo.isDemoModeFlow.collectAsState()

    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header Title
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Cài Đặt",
                    color = textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Tài khoản cá nhân & Tùy chọn hệ thống",
                    color = textSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // 1. Profile Card
            item {
                UserProfileCard(
                    user = user,
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onEditName = { showRenameDialog = true }
                )
            }

            // 2. Home Assistant Server Card (Tunnel & Token setup)
            item {
                SectionHeader(
                    icon = Icons.Rounded.Router,
                    title = "Máy Chủ Home Assistant",
                    textPrimary = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                HomeAssistantInfoCard(
                    haConfig = haConfig,
                    isDemoMode = isDemoMode,
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onConfigureClick = { showHaConfigDialog = true },
                    onDisconnectClick = {
                        if (isDemoMode && haConfig?.isConnected != true) {
                            haRepo.exitDemoMode()
                        } else {
                            showDisconnectHaDialog = true
                        }
                    }
                )
            }

            // 2b. Mạng & kết nối (router)
            item {
                SectionHeader(
                    icon = Icons.Rounded.Wifi,
                    title = "Mạng & Kết Nối",
                    textPrimary = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                NetworkSettingCard(
                    onClick = onOpenNetwork,
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            // 2c. Thông báo đẩy (FCM) theo từng thiết bị
            item {
                SectionHeader(
                    icon = Icons.Rounded.Notifications,
                    title = "Thông Báo",
                    textPrimary = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                NotificationSettingsCard(
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            // 3. Theme Mode Section (Gọn gàng: Bấm vào mở hộp thoại chọn 3 chế độ)
            item {
                SectionHeader(
                    icon = Icons.Rounded.Palette,
                    title = "Giao Diện Ứng Dụng",
                    textPrimary = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                ThemeSettingCard(
                    currentMode = currentThemeMode,
                    onClick = { showThemeDialog = true },
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            // 4. Cài Đặt Giá Tiền Điện
            item {
                SectionHeader(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Biểu Phí & Giá Điện",
                    textPrimary = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                ElectricityPriceSettingCard(
                    currentConfig = electricPricingConfig,
                    onClick = { showElectricityPriceDialog = true },
                    surfaceColor = surfaceColor,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            // 5. Account Actions / Logout
            item {
                SectionHeader(
                    icon = Icons.Rounded.Shield,
                    title = "Tài Khoản & Bảo Mật",
                    textPrimary = textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showLogoutDialog = true }
                        .border(1.dp, ErrorRed.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(ErrorRed.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Đăng xuất",
                                    tint = ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Đăng xuất tài khoản",
                                    color = ErrorRed,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Xóa phiên đăng nhập trên thiết bị này",
                                    color = textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showDeleteAccountDialog = true }
                        .border(1.dp, ErrorRed.copy(alpha = 0.25f), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(ErrorRed.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = "Xóa tài khoản vĩnh viễn",
                                    tint = ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Xóa tài khoản vĩnh viễn",
                                    color = ErrorRed,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Xóa tài khoản và toàn bộ dữ liệu đồng bộ trên cloud",
                                    color = textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // Footer app info
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Shuzuko Home • Phiên bản $appVersionName",
                        color = textSecondary.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Nhà thông minh • Tunnel Home Assistant Core",
                        color = textSecondary.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(96.dp))
            }
        }
    }

    // Modal Chọn Chế Độ Giao Diện (Hệ thống, Sáng, Tối)
    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = currentThemeMode,
            onModeSelected = { selected ->
                onThemeModeChange(selected)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
            surfaceColor = surfaceColor,
            borderColor = borderColor,
            textPrimary = textPrimary,
            textSecondary = textSecondary
        )
    }

    // Modal Cấu hình Home Assistant
    if (showHaConfigDialog) {
        HaConfigDialog(
            currentConfig = haConfig,
            surfaceColor = surfaceColor,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            onDismiss = { showHaConfigDialog = false },
            onSave = { newConfig ->
                scope.launch {
                    haRepo.saveConfig(newConfig)
                    haRepo.fetchPowerMeterData()
                    showHaConfigDialog = false
                }
            }
        )
    }

    // Dialog xác nhận Ngắt kết nối Home Assistant
    if (showDisconnectHaDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectHaDialog = false },
            title = {
                Text(
                    text = "Ngắt kết nối Home Assistant",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                Text(
                    text = "Bạn có chắc chắn muốn ngắt kết nối với máy chủ Home Assistant? Các dữ liệu công tơ điện và thiết bị sẽ tạm ngừng đồng bộ.",
                    color = textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectHaDialog = false
                        scope.launch {
                            haRepo.disconnect()
                        }
                    }
                ) {
                    Text("Ngắt kết nối", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectHaDialog = false }) {
                    Text("Hủy", color = textPrimary)
                }
            },
            containerColor = surfaceColor,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog xác nhận Đăng xuất
    if (showRenameDialog) {
        RenameUserDialog(
            currentName = user?.displayName.orEmpty(),
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            surfaceColor = surfaceColor,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            onDismiss = { showDeleteAccountDialog = false },
            onDeleted = {
                showDeleteAccountDialog = false
                haRepo.stopRealtimeStream()
                onLogout()
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Đăng xuất",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                Text(
                    text = "Bạn có chắc chắn muốn đăng xuất tài khoản khỏi Shuzuko Home không?",
                    color = textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Đăng xuất", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Hủy", color = textPrimary)
                }
            },
            containerColor = surfaceColor,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Dialog cài đặt Cách tính tiền điện
    if (showElectricityPriceDialog) {
        ElectricityPriceDialog(
            currentConfig = electricPricingConfig,
            onSave = { newConfig ->
                scope.launch {
                    haRepo.updateElectricityPricing(newConfig)
                }
                showElectricityPriceDialog = false
            },
            onDismiss = { showElectricityPriceDialog = false },
            surfaceColor = surfaceColor,
            borderColor = borderColor,
            textPrimary = textPrimary,
            textSecondary = textSecondary
        )
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    textPrimary: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 2.dp, top = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ElectricBlue,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun UserProfileCard(
    user: User?,
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onEditName: () -> Unit
) {
    val displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Người dùng"
    val phone = user?.phoneNumber?.takeIf { it.isNotBlank() } ?: "Chưa có số"
    val initialLetter = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(ElectricBlue, CyanNeon)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialLetter,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onEditName)
                ) {
                    Text(
                        text = displayName,
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Đổi tên",
                        tint = textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = phone,
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SuccessGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(SuccessGreen, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Đã đồng bộ Cloud",
                        color = SuccessGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeAssistantInfoCard(
    haConfig: HomeAssistantConfig?,
    isDemoMode: Boolean = false,
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onConfigureClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    val isConnected = haConfig != null && haConfig.isConnected && haConfig.serverUrl.isNotBlank()
    val serverUrl = when {
        isConnected -> haConfig?.serverUrl ?: ""
        isDemoMode -> "Đang dùng dữ liệu mẫu cục bộ"
        else -> "Chưa thiết lập URL"
    }
    val serverVersion = haConfig?.serverVersion?.ifBlank { "Home Assistant Core" } ?: "Chưa có thông tin"
    val statusColor = when {
        isConnected -> SuccessGreen
        isDemoMode -> ElectricBlue
        else -> EnergyAmber
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                statusColor.copy(alpha = 0.4f),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isConnected || isDemoMode) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Trạng Thái Kết Nối",
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = when {
                                isConnected -> "Đang hoạt động"
                                isDemoMode -> "Chế độ dùng thử (Demo)"
                                else -> "Chưa kết nối"
                            },
                            color = statusColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isConnected -> "Online"
                            isDemoMode -> "Demo"
                            else -> "Offline"
                        },
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Địa chỉ Tunnel",
                color = textSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = serverUrl,
                color = textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (isConnected) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Phiên bản: $serverVersion",
                    color = textSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onConfigureClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue
                    )
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Rounded.Edit else Icons.Rounded.Link,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isConnected) "Chỉnh sửa Tunnel" else "Cài đặt kết nối",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isConnected || isDemoMode) {
                    OutlinedButton(
                        onClick = onDisconnectClick,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = if (isDemoMode && !isConnected) "Thoát Demo" else "Ngắt",
                            tint = ErrorRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isDemoMode && !isConnected) "Thoát" else "Ngắt",
                            color = ErrorRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Thẻ hiển thị chế độ giao diện hiện tại trong Cài đặt (chỉ 1 dòng gọn gàng, bấm vào mới ra hộp thoại chọn)
 */
@Composable
private fun ThemeSettingCard(
    currentMode: AppThemeMode,
    onClick: () -> Unit,
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    val modeIcon = when (currentMode) {
        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
        AppThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = "Chế độ giao diện",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentMode.title,
                        color = ElectricBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Chọn",
                tint = textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Hộp thoại cho phép người dùng chọn 1 trong 3 chế độ (Theo hệ thống, Sáng, Tối)
 */
@Composable
private fun ThemeSelectionDialog(
    currentMode: AppThemeMode,
    onModeSelected: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit,
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Chọn Giao Diện",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppThemeMode.values().forEach { mode ->
                    val isSelected = mode == currentMode
                    val modeIcon = when (mode) {
                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onModeSelected(mode) }
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ElectricBlue else borderColor,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) ElectricBlue.copy(alpha = 0.1f) else surfaceColor
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        .background(
                                            if (isSelected) ElectricBlue.copy(alpha = 0.2f)
                                            else textSecondary.copy(alpha = 0.12f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) ElectricBlue else textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = mode.title,
                                        color = if (isSelected) ElectricBlue else textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    Text(
                                        text = mode.description,
                                        color = textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(ElectricBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Đã chọn",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {},
        containerColor = surfaceColor,
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
private fun HaConfigDialog(
    currentConfig: HomeAssistantConfig?,
    surfaceColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onDismiss: () -> Unit,
    onSave: (HomeAssistantConfig) -> Unit
) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(currentConfig?.serverUrl ?: "") }
    var token by remember { mutableStateOf(currentConfig?.accessToken ?: "") }
    var isTokenVisible by remember { mutableStateOf(false) }

    var isTesting by remember { mutableStateOf(false) }
    var testResultSuccess by remember { mutableStateOf<String?>(null) }
    var testResultError by remember { mutableStateOf<String?>(null) }
    var testedConfig by remember { mutableStateOf<HomeAssistantConfig?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Kết Nối Home Assistant",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Nhập URL Tunnel (Cloudflare Tunnel, DuckDNS, Nabu Casa...) để truy cập Raspberry Pi từ bên ngoài và mã Token Home Assistant của bạn.",
                    color = textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Input 1: Server URL
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = {
                        serverUrl = it
                        testResultSuccess = null
                        testResultError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Địa chỉ Tunnel / URL") },
                    placeholder = { Text("https://my-ha.tunnel.domain.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = ElectricBlue
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Input 2: Access Token
                OutlinedTextField(
                    value = token,
                    onValueChange = {
                        token = it
                        testResultSuccess = null
                        testResultError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Long-Lived Access Token") },
                    placeholder = { Text("eyJhbGciOiJIUzI1NiIsInR5...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = CyanNeon
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { isTokenVisible = !isTokenVisible }) {
                            Icon(
                                imageVector = if (isTokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (isTokenVisible) "Ẩn token" else "Hiện token",
                                tint = textSecondary
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = if (isTokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Kết quả kiểm tra Test Connection
                if (isTesting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricBlue.copy(alpha = 0.1f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = ElectricBlue,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Đang ping kiểm tra máy chủ...",
                            color = ElectricBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (testResultSuccess != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SuccessGreen.copy(alpha = 0.12f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = testResultSuccess.orEmpty(),
                            color = SuccessGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (testResultError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ErrorRed.copy(alpha = 0.12f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = testResultError.orEmpty(),
                            color = ErrorRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        isTesting = true
                        testResultSuccess = null
                        testResultError = null
                        scope.launch {
                            val result = haRepo.testConnection(serverUrl, token)
                            isTesting = false
                            result.onSuccess { cfg ->
                                testedConfig = cfg
                                testResultSuccess = "Thành công: ${cfg.serverVersion}"
                            }.onFailure { err ->
                                testResultError = err.message ?: "Kết nối thất bại"
                            }
                        }
                    },
                    enabled = !isTesting && serverUrl.isNotBlank() && token.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Kiểm tra", fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        val finalConfig = testedConfig ?: HomeAssistantConfig(
                            serverUrl = serverUrl.trim().trimEnd('/'),
                            accessToken = token.trim(),
                            isConnected = true,
                            serverVersion = "Home Assistant Core"
                        )
                        onSave(finalConfig)
                    },
                    enabled = !isTesting && serverUrl.isNotBlank() && token.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text("Lưu & Kết nối", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {},
        containerColor = surfaceColor,
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * Thẻ hiển thị cài đặt giá tiền điện hiện tại
 */
@Composable
private fun ElectricityPriceSettingCard(
    currentConfig: ElectricityPricingConfig,
    onClick: () -> Unit,
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(EnergyAmber.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = EnergyAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Đơn giá tiền điện",
                            color = textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (currentConfig.mode == ElectricityPricingMode.EVN_TIER) SuccessGreen.copy(alpha = 0.15f) else CyanNeon.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (currentConfig.mode == ElectricityPricingMode.EVN_TIER) "Bậc thang EVN" else "Giá cố định",
                                color = if (currentConfig.mode == ElectricityPricingMode.EVN_TIER) SuccessGreen else CyanNeon,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = currentConfig.displaySubtitle,
                        color = textSecondary,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Cài đặt",
                tint = textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Hộp thoại chọn cách tính giá điện: Bậc thang EVN hoặc Giá cố định tùy chỉnh
 */
@Composable
private fun ElectricityPriceDialog(
    currentConfig: ElectricityPricingConfig,
    onSave: (ElectricityPricingConfig) -> Unit,
    onDismiss: () -> Unit,
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    var selectedMode by remember { mutableStateOf(currentConfig.mode) }
    var priceInput by remember { mutableStateOf(currentConfig.fixedPricePerKwh.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EnergyAmber.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = EnergyAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Cách Tính Tiền Điện",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LỰA CHỌN 1: BẬC THANG SINH HOẠT EVN
                val isEvn = selectedMode == ElectricityPricingMode.EVN_TIER
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedMode = ElectricityPricingMode.EVN_TIER }
                        .border(
                            width = if (isEvn) 2.dp else 1.dp,
                            color = if (isEvn) ElectricBlue else borderColor,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isEvn) ElectricBlue.copy(alpha = 0.08f) else surfaceColor
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Giá EVN bậc thang",
                                    color = if (isEvn) ElectricBlue else textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = SuccessGreen.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "Chuẩn EVN",
                                        color = SuccessGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Lũy tiến 6 bậc từ 1.893đ đến 3.302đ/kWh (+8% VAT). Phù hợp cho hộ gia đình dùng điện lưới sinh hoạt.",
                                color = textSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }

                        if (isEvn) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }

                // LỰA CHỌN 2: GIÁ CỐ ĐỊNH (PHÒNG TRỌ / KINH DOANH)
                val isFixed = selectedMode == ElectricityPricingMode.FIXED
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedMode = ElectricityPricingMode.FIXED }
                        .border(
                            width = if (isFixed) 2.dp else 1.dp,
                            color = if (isFixed) EnergyAmber else borderColor,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFixed) EnergyAmber.copy(alpha = 0.08f) else surfaceColor
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Giá cố định theo số điện",
                                    color = if (isFixed) EnergyAmber else textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Đồng giá cho mỗi kWh. Phù hợp cho phòng trọ, mặt bằng thuê, kinh doanh.",
                                    color = textSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }

                            if (isFixed) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EnergyAmber,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(20.dp)
                                )
                            }
                        }

                        // Ô NHẬP ĐƠN GIÁ CỐ ĐỊNH (khi chọn Giá cố định)
                        if (isFixed) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = priceInput,
                                onValueChange = { input ->
                                    val filtered = input.filter { it.isDigit() }.take(6)
                                    priceInput = filtered
                                },
                                label = { Text("Đơn giá cho 1 số điện (kWh)") },
                                placeholder = { Text("3800") },
                                trailingIcon = {
                                    Text(
                                        text = "đ / số",
                                        color = EnergyAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EnergyAmber,
                                    focusedLabelColor = EnergyAmber,
                                    cursorColor = EnergyAmber
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Helper text giải thích
                            val parsedVal = priceInput.toLongOrNull() ?: 0L
                            Text(
                                text = if (parsedVal > 0) "Sẽ tính: ${String.format(java.util.Locale.US, "%,d", parsedVal)} đồng cho mỗi số điện." else "Vui lòng nhập đơn giá (Ví dụ: 3800 tức 3.800 đ/số).",
                                color = if (parsedVal > 0) CyanNeon else ErrorRed,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                            )

                            // Phím tắt chọn nhanh các mức giá phổ biến
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(3000, 3500, 3800, 4000).forEach { preset ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (priceInput == preset.toString()) EnergyAmber.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (priceInput == preset.toString()) EnergyAmber else borderColor.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { priceInput = preset.toString() }
                                    ) {
                                        Text(
                                            text = "${preset / 1000}k",
                                            color = if (priceInput == preset.toString()) EnergyAmber else textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = priceInput.toDoubleOrNull() ?: 3800.0
                    val validPrice = if (parsedPrice > 0.0) parsedPrice else 3800.0
                    onSave(
                        ElectricityPricingConfig(
                            mode = selectedMode,
                            fixedPricePerKwh = validPrice
                        )
                    )
                },
                enabled = selectedMode == ElectricityPricingMode.EVN_TIER || (priceInput.toDoubleOrNull() ?: 0.0) > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Lưu Thay Đổi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = textSecondary)
            }
        },
        containerColor = surfaceColor,
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
private fun NetworkSettingCard(
    onClick: () -> Unit,
    surfaceColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    textPrimary: androidx.compose.ui.graphics.Color,
    textSecondary: androidx.compose.ui.graphics.Color
) {
    val router by ShuzukoApplication.instance.homeAssistantRepository.routerDataFlow.collectAsState()
    val r = router
    val subtitle = when {
        r == null || !r.isFound -> "Chưa tìm thấy router trên Home Assistant"
        r.isWanUp == false -> "Mất kết nối Internet"
        else -> "Internet ổn định" + (r.devicesTotal?.let { " · $it thiết bị online" } ?: "")
    }
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surfaceColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = r?.takeIf { it.isFound }?.name ?: "Router", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = textSecondary, fontSize = 13.sp)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = textSecondary
        )
    }
}

/** Đổi tên hiển thị: cập nhật cả hồ sơ Firebase Auth, tài liệu users/{uid} trên Firestore và bộ nhớ trên máy. */
@Composable
private fun RenameUserDialog(currentName: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(currentName) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val clean = name.trim()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Đổi tên", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    label = { Text("Tên hiển thị") },
                    singleLine = true,
                    enabled = !saving,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && clean.isNotEmpty() && clean != currentName.trim(),
                onClick = {
                    scope.launch {
                        saving = true
                        val result = ShuzukoApplication.instance.authRepository.updateUserName(clean)
                        saving = false
                        if (result.isSuccess) onDismiss() else error = result.exceptionOrNull()?.message ?: "Không lưu được tên"
                    }
                }
            ) { Text(if (saving) "Đang lưu…" else "Lưu", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Huỷ") } }
    )
}

/** Xoá vĩnh viễn tài khoản Firebase Auth, tài liệu users/{uid} trên Firestore và dữ liệu cục bộ trên máy. */
@Composable
private fun DeleteAccountDialog(
    surfaceColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onDismiss: () -> Unit,
    onDeleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!deleting) onDismiss() },
        title = {
            Text(
                text = "Xóa tài khoản vĩnh viễn?",
                fontWeight = FontWeight.Bold,
                color = ErrorRed
            )
        },
        text = {
            Column {
                Text(
                    text = "Hành động này không thể hoàn tác. Tài khoản đăng nhập, cấu hình Home Assistant đồng bộ trên cloud, cài đặt giá điện, thông báo và dữ liệu trên thiết bị này sẽ bị xóa vĩnh viễn.",
                    color = textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
                error?.let {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = it,
                        color = ErrorRed,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !deleting,
                onClick = {
                    scope.launch {
                        deleting = true
                        error = null
                        val result = ShuzukoApplication.instance.authRepository.deleteAccount()
                        deleting = false
                        if (result.isSuccess) {
                            onDeleted()
                        } else {
                            error = result.exceptionOrNull()?.message ?: "Không thể xóa tài khoản. Vui lòng thử lại."
                        }
                    }
                }
            ) {
                if (deleting) {
                    CircularProgressIndicator(
                        color = ErrorRed,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text("Xóa vĩnh viễn", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !deleting, onClick = onDismiss) {
                Text("Hủy", color = textPrimary)
            }
        },
        containerColor = surfaceColor,
        shape = RoundedCornerShape(20.dp)
    )
}
