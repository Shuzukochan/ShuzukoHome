package shuzuko.home.ui.screens.home

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Spa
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun LightDetailDialog(
    light: SmartLight,
    onDismiss: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    val glowAlpha by animateFloatAsState(
        targetValue = if (light.isOn) light.brightness.coerceIn(0.3f, 1.0f) else 0.1f,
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
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(26.dp))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            if (light.isOn) ElectricBlue.copy(alpha = 0.5f) else outlineBorder,
                            CyanNeon.copy(alpha = 0.2f),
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
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header (Close button & Room label)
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

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(cardColor.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng",
                            tint = textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Big Glowing Lightbulb Icon
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(
                            if (light.isOn) {
                                Brush.radialGradient(
                                    listOf(
                                        EnergyAmber.copy(alpha = glowAlpha * 0.45f),
                                        ElectricBlue.copy(alpha = glowAlpha * 0.25f),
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
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                if (light.isOn) ElectricBlue.copy(alpha = 0.25f)
                                else cardColor
                            )
                            .border(
                                1.5.dp,
                                if (light.isOn) CyanNeon.copy(alpha = 0.6f) else outlineBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = if (light.isOn) CyanNeon else textSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Name of the light
                Text(
                    text = light.name,
                    color = textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (light.isOn) "Đang bật (${(light.brightness * 100).toInt()}%)" else "Đang tắt",
                    color = if (light.isOn) CyanNeon else textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Big Toggle Switch Card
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
                        Text(
                            text = "Trạng thái công tắc",
                            color = textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Switch(
                            checked = light.isOn,
                            onCheckedChange = { onToggle(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricBlue,
                                uncheckedThumbColor = textSecondary,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }

                // Brightness Slider (nếu đèn hỗ trợ chỉnh độ sáng)
                if (light.supportsBrightness) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, outlineBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Độ sáng đèn",
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${if (light.isOn) (light.brightness * 100).toInt() else 0}%",
                                    color = CyanNeon,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Slider(
                                value = if (light.isOn) light.brightness else 0f,
                                onValueChange = onBrightnessChange,
                                enabled = light.isOn,
                                modifier = Modifier.fillMaxWidth(),
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanNeon,
                                    activeTrackColor = CyanAccent,
                                    inactiveTrackColor = textSecondary.copy(alpha = 0.25f)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4 Chế độ chiếu sáng nhanh (Presets)
                    Text(
                        text = "Chế độ chiếu sáng nhanh",
                        color = textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetPill(
                            icon = Icons.Rounded.LightMode,
                            label = "100%",
                            subLabel = "Rực rỡ",
                            isSelected = light.isOn && light.brightness >= 0.95f,
                            enabled = light.isOn,
                            modifier = Modifier.weight(1f),
                            onClick = { onBrightnessChange(1.0f) }
                        )

                        PresetPill(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            label = "80%",
                            subLabel = "Đọc sách",
                            isSelected = light.isOn && light.brightness in 0.75f..0.85f,
                            enabled = light.isOn,
                            modifier = Modifier.weight(1f),
                            onClick = { onBrightnessChange(0.80f) }
                        )

                        PresetPill(
                            icon = Icons.Rounded.Spa,
                            label = "50%",
                            subLabel = "Thư giãn",
                            isSelected = light.isOn && light.brightness in 0.45f..0.55f,
                            enabled = light.isOn,
                            modifier = Modifier.weight(1f),
                            onClick = { onBrightnessChange(0.50f) }
                        )

                        PresetPill(
                            icon = Icons.Rounded.Nightlight,
                            label = "15%",
                            subLabel = "Đèn ngủ",
                            isSelected = light.isOn && light.brightness in 0.10f..0.20f,
                            enabled = light.isOn,
                            modifier = Modifier.weight(1f),
                            onClick = { onBrightnessChange(0.15f) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPill(
    icon: ImageVector,
    label: String,
    subLabel: String,
    isSelected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) ElectricBlue.copy(alpha = 0.2f) else cardColor.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) ElectricBlue else outlineBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) CyanNeon else (if (enabled) textPrimary else textSecondary),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = if (isSelected) CyanNeon else (if (enabled) textPrimary else textSecondary),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subLabel,
                color = textSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
