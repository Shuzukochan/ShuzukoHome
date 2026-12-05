package shuzuko.home.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import shuzuko.home.domain.model.SmartLight
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber
import kotlin.math.roundToInt

@Composable
fun LightDetailDialog(
    light: SmartLight,
    onDismiss: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onColorTempChange: (Int) -> Unit = {},
    onRgbColorChange: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onRename: (String) -> Unit = {}
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(light.id, light.name) { mutableStateOf(light.name) }

    // Tab đang chọn: 0 = Nhiệt độ màu (Color temp), 1 = Màu sắc (RGB)
    var selectedColorTab by remember(light.id) {
        mutableIntStateOf(if (light.colorMode == "rgb" && light.supportsRgb) 1 else 0)
    }

    var localIsOn by remember(light.id) { mutableStateOf(light.isOn) }

    var lastNonZeroBrightness by remember(light.id) {
        mutableFloatStateOf(if (light.brightness > 0.05f) light.brightness else 0.8f)
    }

    var localBrightness by remember(light.id) {
        mutableFloatStateOf(if (light.isOn) (if (light.brightness > 0.05f) light.brightness else 0.8f) else 0f)
    }

    var isDraggingBrightness by remember { mutableStateOf(false) }

    LaunchedEffect(light.isOn, light.brightness) {
        if (!isDraggingBrightness) {
            localIsOn = light.isOn
            if (light.isOn) {
                val b = if (light.brightness > 0.05f) light.brightness else 0.8f
                localBrightness = b
                lastNonZeroBrightness = b
            } else {
                localBrightness = 0f
            }
        }
    }

    var localKelvin by remember(light.id) {
        mutableFloatStateOf((light.colorTempKelvin ?: 4000).toFloat())
    }

    val initialRgb = light.rgbColor ?: listOf(255, 255, 255)
    var localHue by remember(light.id) {
        mutableFloatStateOf(rgbToHue(initialRgb.getOrElse(0) { 255 }, initialRgb.getOrElse(1) { 255 }, initialRgb.getOrElse(2) { 255 }))
    }

    // Màu hiển thị của bóng đèn hiện tại (phản ánh màu thực tế tức thì 0ms)
    val activeBulbColor = remember(localIsOn, selectedColorTab, localKelvin, localHue) {
        if (!localIsOn) {
            Color(0xFF757575)
        } else if (selectedColorTab == 1 && light.supportsRgb) {
            val (r, g, b) = hsvToRgb(localHue, 1.0f, 1.0f)
            Color(r, g, b)
        } else {
            kelvinToColor(localKelvin.roundToInt())
        }
    }

    val glowAlpha by animateFloatAsState(
        targetValue = if (localIsOn) localBrightness.coerceIn(0.35f, 1.0f) else 0.1f,
        label = "glow_alpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            if (light.isOn) activeBulbColor.copy(alpha = 0.6f) else outlineBorder,
                            ElectricBlue.copy(alpha = 0.2f),
                            outlineBorder
                        )
                    ),
                    RoundedCornerShape(26.dp)
                ),
            shape = RoundedCornerShape(26.dp),
            color = surfaceColor,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header (Room label, MIoT Badge, Close button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cardColor.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = light.room,
                                color = textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        if (light.isMiot) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (light.isLocalLan) CyanAccent.copy(alpha = 0.15f) else EnergyAmber.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (light.isLocalLan) "⚡ MIoT LAN (Tức thì)" else "☁️ MIoT (Cloud)",
                                    color = if (light.isLocalLan) CyanNeon else EnergyAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Box thay cho IconButton: IconButton tự nới vùng chạm lên 48dp nên nền tròn bị vẽ to
                    // hơn khung và bị vùng cuộn của hộp thoại cắt mất phần trên.
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(cardColor.copy(alpha = 0.6f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng",
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Big Glowing Lightbulb Icon with active color
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            if (light.isOn) {
                                Brush.radialGradient(
                                    listOf(
                                        activeBulbColor.copy(alpha = glowAlpha * 0.55f),
                                        activeBulbColor.copy(alpha = glowAlpha * 0.20f),
                                        Color.Transparent
                                    )
                                )
                            } else {
                                Brush.radialGradient(
                                    listOf(
                                        textSecondary.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(
                                if (light.isOn) activeBulbColor.copy(alpha = 0.25f)
                                else cardColor
                            )
                            .border(
                                1.5.dp,
                                if (light.isOn) activeBulbColor.copy(alpha = 0.8f) else outlineBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = if (light.isOn) activeBulbColor else textSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tên đèn (chạm vào hoặc bấm bút để đổi tên hiển thị theo ý muốn)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            renameText = light.name
                            showRenameDialog = true
                        }
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = light.name,
                        color = textPrimary,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Đổi tên hiển thị",
                        tint = CyanNeon.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                }


                Text(
                    text = if (localIsOn && localBrightness > 0f) "Đang bật (${(localBrightness * 100).toInt()}%)" else "Đang tắt",
                    color = if (localIsOn && localBrightness > 0f) CyanNeon else textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Thẻ Bật / Tắt nguồn đèn (Power Card)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cardColor.copy(alpha = 0.5f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, outlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = if (localIsOn) CyanNeon else textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (localIsOn) "Nguồn đèn (Đang bật)" else "Nguồn đèn (Đang tắt)",
                                color = textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Switch(
                            checked = localIsOn,
                            onCheckedChange = { turnOn ->
                                localIsOn = turnOn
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
                }

                // 2. Thẻ Chỉnh độ sáng (Brightness Card - Siêu mượt 120 FPS)
                if (light.supportsBrightness) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, outlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Độ sáng (Brightness)",
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${(localBrightness * 100).toInt()}%",
                                    color = if (localIsOn && localBrightness > 0f) CyanNeon else textSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LightMode,
                                    contentDescription = null,
                                    tint = textSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )

                                Slider(
                                    value = localBrightness,
                                    onValueChange = { newB ->
                                        isDraggingBrightness = true
                                        localBrightness = newB
                                        if (newB > 0.01f) {
                                            lastNonZeroBrightness = newB
                                            localIsOn = true
                                        } else {
                                            localIsOn = false
                                        }
                                    },
                                    onValueChangeFinished = {
                                        isDraggingBrightness = false
                                        if (localBrightness <= 0.01f) {
                                            localBrightness = 0f
                                            localIsOn = false
                                            onToggle(false)
                                        } else {
                                            localIsOn = true
                                            onBrightnessChange(localBrightness)
                                        }
                                    },
                                    enabled = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                    colors = SliderDefaults.colors(
                                        thumbColor = if (localIsOn && localBrightness > 0f) CyanNeon else textSecondary,
                                        activeTrackColor = CyanAccent,
                                        inactiveTrackColor = textSecondary.copy(alpha = 0.25f)
                                    )
                                )

                                Icon(
                                    imageVector = Icons.Rounded.LightMode,
                                    contentDescription = null,
                                    tint = if (localIsOn && localBrightness > 0f) CyanNeon else textSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Thẻ Chỉnh Màu sắc RGB & Nhiệt độ màu
                if (light.supportsColorTemp || light.supportsRgb || light.id.startsWith("light.")) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, outlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Tiêu đề & Preview màu
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedColorTab == 0 || !light.supportsRgb) "Nhiệt độ màu | ${localKelvin.roundToInt()} K" else "Màu sắc (RGB Color)",
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                // Hộp màu xem trước (Color Preview Box)
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(activeBulbColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                )
                            }

                            // Segmented Tab Button: [Nhiệt độ màu] vs [Màu sắc] (Chỉ hiển thị khi đèn hỗ trợ cả 2 chế độ, như đèn gác)
                            if (light.supportsColorTemp && light.supportsRgb) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = surfaceColor.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(3.dp)
                                    ) {
                                        // Tab 0: Nhiệt độ màu
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    if (selectedColorTab == 0) cardColor else Color.Transparent
                                                )
                                                .clickable { selectedColorTab = 0 }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Nhiệt độ màu",
                                                color = if (selectedColorTab == 0) textPrimary else textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (selectedColorTab == 0) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }

                                        // Tab 1: Màu sắc RGB
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    if (selectedColorTab == 1) cardColor else Color.Transparent
                                                )
                                                .clickable { selectedColorTab = 1 }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Màu sắc (RGB)",
                                                color = if (selectedColorTab == 1) textPrimary else textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (selectedColorTab == 1) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Chế độ 1: Dải trượt Nhiệt độ màu (1700K - 6500K - Siêu mượt 120 FPS)
                            if (selectedColorTab == 0 || !light.supportsRgb) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color(0xFFFF8A00), // 1700K Vàng ấm hổ phách
                                                    Color(0xFFFFB74D), // 2700K Vàng cam
                                                    Color(0xFFFFF176), // 4000K Trắng ấm
                                                    Color(0xFFFFFFFF), // 5000K Trắng tinh
                                                    Color(0xFFB3E5FC)  // 6500K Trắng lạnh
                                                )
                                            )
                                        )
                                )

                                Slider(
                                    value = localKelvin,
                                    onValueChange = { newVal ->
                                        localKelvin = newVal
                                        if (!localIsOn) {
                                            localIsOn = true
                                            onToggle(true)
                                        }
                                    },
                                    onValueChangeFinished = {
                                        onColorTempChange(localKelvin.roundToInt())
                                    },
                                    valueRange = light.minKelvin.toFloat()..light.maxKelvin.toFloat(),
                                    enabled = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${light.minKelvin}K (Vàng ấm)",
                                        color = textSecondary,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "${light.maxKelvin}K (Trắng lạnh)",
                                        color = textSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            // Chế độ 2: Dải quang phổ Màu RGB (0 - 360° - Siêu mượt 120 FPS)
                            if (selectedColorTab == 1 && light.supportsRgb) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Red,
                                                    Color.Yellow,
                                                    Color.Green,
                                                    Color.Cyan,
                                                    Color.Blue,
                                                    Color.Magenta,
                                                    Color.Red
                                                )
                                            )
                                        )
                                )

                                Slider(
                                    value = localHue,
                                    onValueChange = { newHue ->
                                        localHue = newHue
                                        if (!localIsOn) {
                                            localIsOn = true
                                            onToggle(true)
                                        }
                                    },
                                    onValueChangeFinished = {
                                        val (r, g, b) = hsvToRgb(localHue, 1.0f, 1.0f)
                                        onRgbColorChange(r, g, b)
                                    },
                                    valueRange = 0f..360f,
                                    enabled = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Đỏ", color = textSecondary, fontSize = 10.sp)
                                    Text(text = "Vàng", color = textSecondary, fontSize = 10.sp)
                                    Text(text = "Lục", color = textSecondary, fontSize = 10.sp)
                                    Text(text = "Lam", color = textSecondary, fontSize = 10.sp)
                                    Text(text = "Tím", color = textSecondary, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    // 4. Chế độ màu cài sẵn (My modes / Presets) giống Xiaomi Home
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Màu cài sẵn (My modes)",
                        color = textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 1. Vàng ấm nến (Candle - 2200K)
                        ColorBubblePreset(
                            color = Color(0xFFFFA000),
                            label = "Nến",
                            isSelected = (selectedColorTab == 0 || !light.supportsRgb) && localKelvin <= 2400f,
                            enabled = true,
                            onClick = {
                                selectedColorTab = 0
                                localKelvin = 2200f
                                if (!localIsOn) localIsOn = true
                                onColorTempChange(2200)
                            }
                        )

                        // 2. Hoàng hôn (Sunset - 3000K)
                        ColorBubblePreset(
                            color = Color(0xFFFFB74D),
                            label = "Hoàng hôn",
                            isSelected = (selectedColorTab == 0 || !light.supportsRgb) && localKelvin in 2800f..3200f,
                            enabled = true,
                            onClick = {
                                selectedColorTab = 0
                                localKelvin = 3000f
                                if (!localIsOn) localIsOn = true
                                onColorTempChange(3000)
                            }
                        )

                        // 3. Đọc sách (Reading - 4000K)
                        ColorBubblePreset(
                            color = Color(0xFFFFF9C4),
                            label = "Đọc sách",
                            isSelected = (selectedColorTab == 0 || !light.supportsRgb) && localKelvin in 3800f..4200f,
                            enabled = true,
                            onClick = {
                                selectedColorTab = 0
                                localKelvin = 4000f
                                if (!localIsOn) localIsOn = true
                                onColorTempChange(4000)
                            }
                        )

                        // 4. Trắng lạnh (Daylight - 6500K)
                        ColorBubblePreset(
                            color = Color(0xFFE1F5FE),
                            label = "Trắng lạnh",
                            isSelected = (selectedColorTab == 0 || !light.supportsRgb) && localKelvin >= 6000f,
                            enabled = true,
                            onClick = {
                                selectedColorTab = 0
                                localKelvin = 6500f
                                if (!localIsOn) localIsOn = true
                                onColorTempChange(6500)
                            }
                        )

                        if (light.supportsRgb) {
                            // 5. Xanh Neon (Cyan)
                            ColorBubblePreset(
                                color = Color(0xFF00E5FF),
                                label = "Xanh biển",
                                isSelected = selectedColorTab == 1 && localHue in 170f..200f,
                                enabled = true,
                                onClick = {
                                    selectedColorTab = 1
                                    localHue = 185f
                                    if (!localIsOn) localIsOn = true
                                    val (r, g, b) = hsvToRgb(185f, 1f, 1f)
                                    onRgbColorChange(r, g, b)
                                }
                            )

                            // 6. Tím lãng mạn (Purple)
                            ColorBubblePreset(
                                color = Color(0xFFD500F9),
                                label = "Tím Neon",
                                isSelected = selectedColorTab == 1 && localHue in 280f..310f,
                                enabled = true,
                                onClick = {
                                    selectedColorTab = 1
                                    localHue = 290f
                                    if (!localIsOn) localIsOn = true
                                    val (r, g, b) = hsvToRgb(290f, 1f, 1f)
                                    onRgbColorChange(r, g, b)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = {
                Text(
                    text = "Đổi tên hiển thị cho đèn",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.5.sp,
                    color = textPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "Nhập tên mới theo ý bạn (ví dụ: Đèn bàn học, Đèn ngủ). Để trống để quay lại tên gốc từ Home Assistant.",
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        placeholder = { Text("Ví dụ: Đèn bàn học") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRename(renameText)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Lưu", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Hủy", color = textSecondary)
                }
            },
            containerColor = surfaceColor,
            shape = RoundedCornerShape(22.dp)
        )
    }
}


@Composable
private fun ColorBubblePreset(
    color: Color,
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(enabled = enabled) { onClick() }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) CyanNeon else Color.White.copy(alpha = 0.35f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            color = if (isSelected) CyanNeon else textSecondary,
            fontSize = 9.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// Chuyển đổi nhiệt độ màu Kelvin (1700K - 6500K) sang mã màu Compose Color
fun kelvinToColor(kelvin: Int): Color {
    val temp = kelvin / 100.0
    val red = when {
        temp <= 66 -> 255
        else -> (329.698727446 * Math.pow(temp - 60.0, -0.1332047592)).toInt().coerceIn(0, 255)
    }
    val green = when {
        temp <= 66 -> (99.4708025861 * Math.log(temp) - 161.1195681661).toInt().coerceIn(0, 255)
        else -> (288.1221695283 * Math.pow(temp - 60.0, -0.0755148492)).toInt().coerceIn(0, 255)
    }
    val blue = when {
        temp >= 66 -> 255
        temp <= 19 -> 0
        else -> (138.5177312231 * Math.log(temp - 10.0) - 305.0447927307).toInt().coerceIn(0, 255)
    }
    return Color(red, green, blue)
}

// Chuyển đổi HSV sang RGB (0..255)
private fun hsvToRgb(hue: Float, saturation: Float = 1.0f, value: Float = 1.0f): Triple<Int, Int, Int> {
    val h = (hue % 360f + 360f) % 360f
    val c = value * saturation
    val x = c * (1 - Math.abs((h / 60f) % 2 - 1))
    val m = value - c
    val (rPrime, gPrime, bPrime) = when {
        h < 60 -> Triple(c, x, 0f)
        h < 120 -> Triple(x, c, 0f)
        h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c)
        h < 300 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val r = ((rPrime + m) * 255).toInt().coerceIn(0, 255)
    val g = ((gPrime + m) * 255).toInt().coerceIn(0, 255)
    val b = ((bPrime + m) * 255).toInt().coerceIn(0, 255)
    return Triple(r, g, b)
}

// Chuyển đổi RGB sang góc Hue (0..360°)
private fun rgbToHue(r: Int, g: Int, b: Int): Float {
    val rf = r / 255f
    val gf = g / 255f
    val bf = b / 255f
    val max = maxOf(rf, gf, bf)
    val min = minOf(rf, gf, bf)
    val delta = max - min
    if (delta == 0f) return 0f
    val hue = when (max) {
        rf -> ((gf - bf) / delta) % 6f
        gf -> ((bf - rf) / delta) + 2f
        else -> ((rf - gf) / delta) + 4f
    } * 60f
    return (hue + 360f) % 360f
}
