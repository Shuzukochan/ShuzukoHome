package shuzuko.home.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shuzuko.home.ShuzukoApplication
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.SuccessGreen

data class SmartLight(
    val id: String,
    val name: String,
    val room: String,
    val isOn: Boolean,
    val brightness: Float // 0.0f to 1.0f
)

@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {}
) {
    val authRepo = ShuzukoApplication.instance.authRepository
    val user by authRepo.getCurrentUser().collectAsState(initial = null)
    val haConfig by authRepo.getSavedHaConfig().collectAsState(initial = null)

    var lastKnownName by remember { mutableStateOf(user?.displayName ?: "") }
    LaunchedEffect(user?.displayName) {
        val name = user?.displayName
        if (!name.isNullOrBlank()) {
            lastKnownName = name
        }
    }

    // Sample Smart Lights state for controlling
    val lights = remember {
        mutableStateListOf(
            SmartLight("light.living_room", "Đèn Trần Chính", "Phòng Khách", true, 0.85f),
            SmartLight("light.kitchen", "Đèn Đảo Bếp", "Nhà Bếp", true, 0.60f),
            SmartLight("light.bedroom", "Đèn Ngủ Ambient", "Phòng Ngủ", false, 0.40f),
            SmartLight("light.balcony", "Đèn Trang Trí", "Ban Công", false, 0.20f)
        )
    }

    // Energy simulation
    val totalWatts = lights.filter { it.isOn }.sumOf { (it.brightness * 60).toInt() } + 850

    val infinitePulse = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infinitePulse.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header span 2 columns
            item(span = { GridItemSpan(2) }) {
                HomeHeader(
                    userName = if (lastKnownName.isNotBlank()) lastKnownName else (user?.displayName ?: ""),
                    serverUrl = haConfig?.serverUrl ?: "http://homeassistant.local:8123",
                    isConnected = haConfig?.isConnected == true,
                    onNavigateToSettings = onNavigateToSettings
                )
            }

            // Energy & Power Meter card span 2 columns
            item(span = { GridItemSpan(2) }) {
                EnergyMeterCard(
                    currentWatts = totalWatts,
                    dailyKwh = 9.42f,
                    estimatedCost = 398000,
                    pulseAlpha = pulseAlpha
                )
            }

            // Section title: Quick control
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Điều Khiển Đèn (${lights.count { it.isOn }}/${lights.size} đang bật)",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row {
                        Text(
                            text = "Tắt hết",
                            color = ElectricBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    for (i in lights.indices) {
                                        lights[i] = lights[i].copy(isOn = false)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Bật hết",
                            color = CyanAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    for (i in lights.indices) {
                                        lights[i] = lights[i].copy(isOn = true)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 4 Light cards
            items(lights) { light ->
                LightControlCard(
                    light = light,
                    onToggle = {
                        val index = lights.indexOfFirst { it.id == light.id }
                        if (index != -1) {
                            lights[index] = lights[index].copy(isOn = !light.isOn)
                        }
                    },
                    onBrightnessChange = { newBrightness ->
                        val index = lights.indexOfFirst { it.id == light.id }
                        if (index != -1) {
                            lights[index] = lights[index].copy(
                                brightness = newBrightness,
                                isOn = if (newBrightness > 0f) true else light.isOn
                            )
                        }
                    }
                )
            }

            // Bottom space for floating navigation bar
            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }
    }
}

@Composable
private fun HomeHeader(
    userName: String,
    serverUrl: String,
    isConnected: Boolean,
    onNavigateToSettings: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = if (userName.isNotBlank()) "Xin chào, $userName 👋" else "Xin chào 👋",
                color = textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (isConnected) SuccessGreen else EnergyAmber, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isConnected) "Home Assistant • Trực tuyến" else "Home Assistant • Chờ kết nối",
                    color = textSecondary,
                    fontSize = 12.sp
                )
            }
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
                tint = textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EnergyMeterCard(
    currentWatts: Int,
    dailyKwh: Float,
    estimatedCost: Int,
    pulseAlpha: Float
) {
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val subCardColor = MaterialTheme.colorScheme.surface
    val subBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(EnergyAmber.copy(alpha = 0.5f), CyanNeon.copy(alpha = 0.4f))),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EnergyAmber.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = EnergyAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Công Suất Tiêu Thụ",
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(EnergyAmber.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(EnergyAmber.copy(alpha = pulseAlpha), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Realtime",
                        color = EnergyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Watts Number
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = String.format("%,d", currentWatts),
                    color = textPrimary,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 44.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "W",
                    color = CyanNeon,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stats Sub-row: kWh today & estimated bill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = subCardColor,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "Hôm nay", color = textSecondary, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$dailyKwh kWh",
                            color = textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = subCardColor,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, subBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "Ước tính tháng", color = textSecondary, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format("%,d đ", estimatedCost),
                            color = SuccessGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LightControlCard(
    light: SmartLight,
    onToggle: () -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val defaultBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val cardBackground by animateColorAsState(
        targetValue = if (light.isOn) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        label = "light_bg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (light.isOn) CyanNeon.copy(alpha = 0.5f) else defaultBorder,
                RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Icon & Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (light.isOn) CyanNeon.copy(alpha = 0.22f) else defaultBorder.copy(alpha = 0.25f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = if (light.isOn) CyanNeon else textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Switch(
                    checked = light.isOn,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CyanNeon,
                        uncheckedThumbColor = textSecondary,
                        uncheckedTrackColor = defaultBorder
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = light.name,
                color = textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Text(
                text = light.room,
                color = textSecondary,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Brightness info & slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Độ sáng",
                    color = textSecondary,
                    fontSize = 10.sp
                )
                Text(
                    text = if (light.isOn) "${(light.brightness * 100).toInt()}%" else "Tắt",
                    color = if (light.isOn) CyanAccent else textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Slider(
                value = light.brightness,
                onValueChange = onBrightnessChange,
                enabled = light.isOn,
                colors = SliderDefaults.colors(
                    thumbColor = CyanNeon,
                    activeTrackColor = CyanNeon,
                    inactiveTrackColor = defaultBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
