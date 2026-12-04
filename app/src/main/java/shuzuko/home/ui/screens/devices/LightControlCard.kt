package shuzuko.home.ui.screens.devices

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shuzuko.home.domain.model.SmartLight
import shuzuko.home.ui.screens.home.kelvinToColor
import shuzuko.home.ui.theme.CyanAccent
import shuzuko.home.ui.theme.CyanNeon
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber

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
                    enabled = light.isAvailable,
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
                    text = if (light.isAvailable) light.room else "Mất kết nối",
                    color = if (light.isAvailable) textSecondary else EnergyAmber,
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

            // Brightness Slider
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
                        enabled = light.isAvailable,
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
                        text = when {
                            !light.isAvailable -> "--"
                            light.isOn -> "BẬT"
                            else -> "TẮT"
                        },
                        color = if (!light.isAvailable) EnergyAmber else if (light.isOn) ElectricBlue else textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
