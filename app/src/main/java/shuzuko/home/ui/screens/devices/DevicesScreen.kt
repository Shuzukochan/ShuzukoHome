package shuzuko.home.ui.screens.devices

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.AirFryerData
import shuzuko.home.domain.model.RouterData
import shuzuko.home.domain.model.SmartLight
import shuzuko.home.ui.components.HeaderSyncButton
import shuzuko.home.ui.screens.home.LightDetailDialog
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen

enum class DeviceCategory(val title: String) {
    ALL("Tất cả"),
    LIGHTS("Chiếu sáng"),
    KITCHEN("Nhà bếp"),
    NETWORK("Mạng & Wi-Fi")
}

@Composable
fun DevicesScreen() {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val scope = rememberCoroutineScope()

    val lights by haRepo.lightsFlow.collectAsState()
    val airFryer by haRepo.airFryerDataFlow.collectAsState()
    val router by haRepo.routerDataFlow.collectAsState()

    var selectedCategory by remember { mutableStateOf(DeviceCategory.ALL) }
    var selectedLightForDetail by remember { mutableStateOf<SmartLight?>(null) }
    var isSyncing by remember { mutableStateOf(false) }

    val fryer = airFryer ?: AirFryerData()
    val rtr = router ?: RouterData()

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
            // Header
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Thiết bị thông minh",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = "${lights.size + 2} thiết bị đang quản lý",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    HeaderSyncButton(
                        isSyncing = isSyncing,
                        onSync = {
                            scope.launch {
                                isSyncing = true
                                haRepo.syncAll()
                                isSyncing = false
                            }
                        }
                    )
                }
            }

            // Category Filter Pills
            item(span = { GridItemSpan(2) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    items(DeviceCategory.values().toList()) { cat ->
                        val isSelected = cat == selectedCategory
                        val bg = if (isSelected) ElectricBlue else Color(0xFF181E2A)
                        val textColor = if (isSelected) Color.White else Color(0xFF8F9CAE)
                        val border = if (isSelected) ElectricBlue else Color(0xFF263042)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(bg)
                                .border(1.dp, border, RoundedCornerShape(20.dp))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.title,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                }
            }

            // --- 1. KITCHEN / AIR FRYER CARD ---
            if (selectedCategory == DeviceCategory.ALL || selectedCategory == DeviceCategory.KITCHEN) {
                item(span = { GridItemSpan(2) }) {
                    AirFryerCard(
                        fryer = fryer,
                        onToggleCooking = {
                            // Toggle cooking state
                        }
                    )
                }
            }

            // --- 2. NETWORK / ROUTER CARD ---
            if (selectedCategory == DeviceCategory.ALL || selectedCategory == DeviceCategory.NETWORK) {
                item(span = { GridItemSpan(2) }) {
                    RouterCard(router = rtr)
                }
            }

            // --- 3. LIGHTS SECTION (HỆ THỐNG CHIẾU SÁNG) ---
            if (selectedCategory == DeviceCategory.ALL || selectedCategory == DeviceCategory.LIGHTS) {
                item(span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hệ thống chiếu sáng (${lights.count { it.isOn }}/${lights.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        isSyncing = true
                                        haRepo.fetchLights()
                                        isSyncing = false
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Đồng bộ đèn",
                                    tint = if (isSyncing) CyanNeon else Color(0xFF8F9CAE),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (lights.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElectricBlue.copy(alpha = 0.15f),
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
                                    color = CyanAccent.copy(alpha = 0.18f),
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

                if (lights.isEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp)),
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF181E2A),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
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
                                    tint = Color(0xFF8F9CAE).copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isSyncing) "Đang quét thiết bị từ Home Assistant..." else "Chưa phát hiện thiết bị đèn nào",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSyncing = true
                                            haRepo.fetchLights()
                                            isSyncing = false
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
                                        text = if (isSyncing) "Đang quét..." else "Quét lại đèn ngay",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    gridItems(lights, key = { it.id }) { light ->
                        LightControlCard(
                            light = light,
                            onClick = { selectedLightForDetail = light },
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
            }

            // Bottom space for floating bar
            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }

        // Light Detail Dialog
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
private fun AirFryerCard(
    fryer: AirFryerData,
    onToggleCooking: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(EnergyAmber.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Kitchen,
                            contentDescription = null,
                            tint = EnergyAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = fryer.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (fryer.isCooking) "Đang nướng (${fryer.recipeName})" else "Sẵn sàng",
                            fontSize = 12.sp,
                            color = if (fryer.isCooking) EnergyAmber else SuccessGreen
                        )
                    }
                }

                IconButton(
                    onClick = onToggleCooking,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (fryer.isCooking) EnergyAmber else Color(0xFF242C3D))
                ) {
                    Icon(
                        imageVector = if (fryer.isCooking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (fryer.isCooking) Color.Black else Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${fryer.targetTempC}°C",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Nhiệt độ",
                        fontSize = 11.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${fryer.remainingMinutes} phút",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Thời gian",
                        fontSize = 11.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = fryer.recipeName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Chế độ",
                        fontSize = 11.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }
            }
        }
    }
}

@Composable
private fun RouterCard(router: RouterData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181E2A)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF263042))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CyanNeon.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = CyanNeon,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = router.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (router.isOnline) "Internet Trực tuyến (${router.ipAddress})" else "Ngoại tuyến",
                            fontSize = 12.sp,
                            color = if (router.isOnline) SuccessGreen else ErrorRed
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF242C3D))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${router.connectedDevicesCount} thiết bị",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanNeon
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${router.downloadSpeedMbps} Mbps",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Tốc độ tải xuống",
                        fontSize = 11.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${router.uploadSpeedMbps} Mbps",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Tốc độ tải lên",
                        fontSize = 11.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = router.uptimeFormatted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Thời gian chạy",
                        fontSize = 11.sp,
                        color = Color(0xFF8F9CAE)
                    )
                }
            }
        }
    }
}

