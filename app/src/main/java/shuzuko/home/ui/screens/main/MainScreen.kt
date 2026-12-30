package shuzuko.home.ui.screens.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.ui.components.HaConnectPrompt
import shuzuko.home.ui.screens.dashboard.DashboardScreen
import shuzuko.home.ui.screens.settings.NetworkScreen
import shuzuko.home.ui.screens.health.ScaleScreen
import shuzuko.home.ui.screens.home.HomeScreen
import shuzuko.home.ui.screens.settings.SettingsScreen
import shuzuko.home.ui.theme.ElectricBlue

enum class MainTab(val title: String, val icon: ImageVector) {
    DASHBOARD("Trang chủ", Icons.Rounded.Home),
    ENERGY("Điện năng", Icons.Rounded.Bolt),
    HEALTH("Sức khỏe", Icons.Rounded.MonitorWeight),
    SETTINGS("Cài đặt", Icons.Rounded.Settings)
}

@Composable
fun MainScreen(
    onLogout: () -> Unit
) {
    val authRepo = ShuzukoApplication.instance.authRepository
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val prefs = ShuzukoApplication.instance.preferencesManager
    val scope = rememberCoroutineScope()

    val user by authRepo.getCurrentUser().collectAsState(initial = null)
    // Đọc trực tiếp StateFlow để có giá trị ngay khung hình đầu (tránh nháy màn hình "chưa kết nối")
    val haConfig by prefs.haConfigFlow.collectAsState()
    val isDemoMode by haRepo.isDemoModeFlow.collectAsState()
    val themeMode by prefs.themeModeFlow.collectAsState()
    val isHaConnected = haConfig?.let { it.isConnected && it.serverUrl.isNotBlank() } == true
    val hasActiveDashboard = isHaConnected || isDemoMode

    var selectedTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var openHaConfigOnSettings by remember { mutableStateOf(false) }
    var showNetwork by remember { mutableStateOf(false) }
    val goConnectHa = {
        openHaConfigOnSettings = true
        selectedTab = MainTab.SETTINGS
    }

    // Realtime (WebSocket) chạy khi app đang hiển thị và đã kết nối HA — cho mọi tab,
    // dừng khi app xuống nền để tiết kiệm pin/dữ liệu.
    // Android 13+: xin quyền hiện thông báo (tổng kết điện, aptomat, nồi chiên, sức khỏe) — hỏi một lần
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isHaConnected) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (isHaConnected) haRepo.startRealtimeStream()
                Lifecycle.Event.ON_STOP -> haRepo.stopRealtimeStream()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (isHaConnected && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            haRepo.startRealtimeStream()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            haRepo.stopRealtimeStream()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "tab_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { tab ->
            if (tab != MainTab.SETTINGS && !hasActiveDashboard) {
                HaConnectPrompt(
                    title = when (tab) {
                        MainTab.HEALTH -> "Sức Khỏe"
                        MainTab.ENERGY -> "Quản Lý Điện Năng"
                        else -> "Nhà Của Tôi"
                    },
                    onConnect = goConnectHa,
                    onTryDemo = { haRepo.enableDemoMode() }
                )
            } else when (tab) {
                MainTab.DASHBOARD -> DashboardScreen(
                    onOpenEnergy = { selectedTab = MainTab.ENERGY },
                    onOpenHealth = { selectedTab = MainTab.HEALTH },
                    onOpenNetwork = { showNetwork = true },
                    onConnectHa = goConnectHa
                )
                MainTab.ENERGY -> HomeScreen(
                    onNavigateToSettings = { selectedTab = MainTab.SETTINGS },
                    onNavigateToHealth = { selectedTab = MainTab.HEALTH },
                    onNavigateToDevices = { selectedTab = MainTab.DASHBOARD }
                )
                MainTab.HEALTH -> ScaleScreen(
                    onNavigateBack = { selectedTab = MainTab.DASHBOARD }
                )
                MainTab.SETTINGS -> SettingsScreen(
                    user = user,
                    haConfig = haConfig,
                    openHaConfigOnStart = openHaConfigOnSettings,
                    onHaConfigOpened = { openHaConfigOnSettings = false },
                    onOpenNetwork = { showNetwork = true },
                    currentThemeMode = themeMode,
                    onThemeModeChange = { newMode ->
                        prefs.saveThemeMode(newMode)
                    },
                    onLogout = {
                        onLogout()
                        scope.launch {
                            authRepo.signOut()
                        }
                    }
                )
            }
        }

        // Floating Bottom Navigation Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            FloatingBottomNav(
                currentTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    }

    if (showNetwork) {
        NetworkScreen(onDismiss = { showNetwork = false })
    }
}

@Composable
private fun FloatingBottomNav(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit
) {
    val navBg = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(26.dp),
                spotColor = Color.Black.copy(alpha = 0.25f),
                ambientColor = Color.Black.copy(alpha = 0.15f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(navBg)
            .border(1.dp, borderColor, RoundedCornerShape(26.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.values().forEach { tab ->
                val isSelected = tab == currentTab
                val animatedIconColor by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlue else textMuted,
                    label = "icon_color"
                )
                val animatedBgColor by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlue.copy(alpha = 0.12f) else Color.Transparent,
                    label = "pill_bg"
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(animatedBgColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onTabSelected(tab) }
                        .padding(horizontal = if (isSelected) 14.dp else 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                        tint = animatedIconColor,
                        modifier = Modifier.size(20.dp)
                    )

                    if (isSelected) {
                        Text(
                            text = tab.title,
                            color = ElectricBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
