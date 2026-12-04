package shuzuko.home.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shuzuko.home.ShuzukoApplication
import shuzuko.home.domain.model.RouterData
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.ErrorRed
import shuzuko.home.ui.theme.SuccessGreen
import java.util.Locale

/** "30 days, 2:17:59" → "30 ngày 2 giờ" */
fun formatRouterUptime(raw: String?): String {
    if (raw.isNullOrBlank()) return "--"
    val m = Regex("""(?:(\d+) days?, )?(\d+):(\d+):(\d+)""").find(raw) ?: return raw
    val d = m.groupValues[1].toIntOrNull() ?: 0
    val h = m.groupValues[2].toIntOrNull() ?: 0
    val min = m.groupValues[3].toIntOrNull() ?: 0
    return when {
        d > 0 -> "$d ngày $h giờ"
        h > 0 -> "$h giờ $min phút"
        else -> "$min phút"
    }
}

private sealed class PendingAction {
    data class Wifi(val entityId: String, val band: String) : PendingAction()
    data object Reboot : PendingAction()
}

@Composable
fun NetworkScreen(onDismiss: () -> Unit) {
    val haRepo = ShuzukoApplication.instance.homeAssistantRepository
    val router by haRepo.routerDataFlow.collectAsState()
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingAction?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceVariant

    fun refreshLater() {
        scope.launch { delay(2500); haRepo.syncAll() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false)
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại", tint = textPrimary)
                        }
                        Text("Mạng & kết nối", color = textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                val r = router
                if (r == null || !r.isFound) {
                    item {
                        Text(
                            "Không tìm thấy router trên Home Assistant. Ứng dụng hỗ trợ router Xiaomi qua integration MiWiFi.",
                            color = textSecondary, fontSize = 14.sp,
                            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(cardColor).padding(16.dp)
                        )
                    }
                } else {
                    item { RouterHeader(r, textPrimary, textSecondary, cardColor) }
                    item {
                        InfoGrid(
                            listOf(
                                "Tải xuống" to (r.downloadMbps?.let { String.format(Locale.US, "%.2f Mbps", it) } ?: "--"),
                                "Tải lên" to (r.uploadMbps?.let { String.format(Locale.US, "%.2f Mbps", it) } ?: "--"),
                                "Thời gian chạy" to formatRouterUptime(r.uptime),
                                "Bộ nhớ" to (r.memoryUsagePercent?.let { "$it%" } ?: "--"),
                                "IP mạng ngoài" to (r.wanIp ?: "--"),
                                "IP router" to (r.lanIp ?: "--"),
                                "Thiết bị online" to (r.devicesTotal?.toString() ?: "--"),
                                "2.4G / 5G / LAN" to listOf(r.devices24g, r.devices5g, r.devicesLan).joinToString(" / ") { it?.toString() ?: "-" }
                            ),
                            textPrimary, textSecondary, cardColor
                        )
                    }

                    item { Text("Điều khiển", color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                    item {
                        Column(Modifier.clip(RoundedCornerShape(18.dp)).background(cardColor)) {
                            r.wifi24EntityId?.let { id ->
                                ToggleRow("Wi-Fi 2.4 GHz", "Đèn, nồi chiên, aptomat dùng băng tần này", r.wifi24On == true, textPrimary, textSecondary) { on ->
                                    if (on) scope.launch { haRepo.toggleSwitch(id, true); refreshLater() }
                                    else pending = PendingAction.Wifi(id, "2.4 GHz")
                                }
                            }
                            r.wifi5EntityId?.let { id ->
                                ToggleRow("Wi-Fi 5 GHz", null, r.wifi5On == true, textPrimary, textSecondary) { on ->
                                    if (on) scope.launch { haRepo.toggleSwitch(id, true); refreshLater() }
                                    else pending = PendingAction.Wifi(id, "5 GHz")
                                }
                            }
                            r.ledEntityId?.let { id ->
                                ToggleRow("Đèn LED trên router", null, r.ledOn == true, textPrimary, textSecondary) { on ->
                                    scope.launch { haRepo.toggleLight(id, on); refreshLater() }
                                }
                            }
                        }
                    }
                    if (r.rebootButtonId != null) {
                        item {
                            OutlinedButton(
                                onClick = { pending = PendingAction.Reboot },
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Khởi động lại router", color = ErrorRed, fontWeight = FontWeight.Bold) }
                        }
                    }
                    message?.let { msg ->
                        item { Text(msg, color = textSecondary, fontSize = 13.sp) }
                    }

                    item {
                        Text(
                            "Thiết bị đang kết nối (${r.clients.size})",
                            color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    items(r.clients, key = { it.mac.ifBlank { it.name } }) { c ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardColor).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(c.name, color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOf(c.ip, formatRouterUptime(c.onlineFor).takeIf { c.onlineFor.isNotBlank() }?.let { "online $it" })
                                        .filterNotNull().filter { it.isNotBlank() }.joinToString(" · "),
                                    color = textSecondary, fontSize = 12.sp
                                )
                            }
                            if (c.connection.isNotBlank()) {
                                Text(
                                    c.connection, color = ElectricBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(ElectricBlue.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    when (val p = pending) {
        is PendingAction.Wifi -> AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Tắt Wi-Fi ${p.band}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Mọi thiết bị đang dùng Wi-Fi ${p.band} sẽ mất kết nối" +
                        (if (p.band.startsWith("2.4")) ", kể cả đèn, nồi chiên và aptomat thông minh" else "") +
                        ". Nếu điện thoại đang dùng chính Wi-Fi này, ứng dụng có thể mất kết nối tới Home Assistant."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch { haRepo.toggleSwitch(p.entityId, false); refreshLater() }
                }) { Text("Tắt", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Huỷ") } }
        )
        PendingAction.Reboot -> AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Khởi động lại router?", fontWeight = FontWeight.Bold) },
            text = { Text("Mạng trong nhà sẽ gián đoạn khoảng 1–2 phút. Các thiết bị thông minh sẽ tự kết nối lại.") },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    router?.rebootButtonId?.let { id ->
                        scope.launch {
                            val ok = haRepo.pressButton(id).isSuccess
                            message = if (ok) "Đã gửi lệnh khởi động lại router." else "Không gửi được lệnh khởi động lại."
                        }
                    }
                }) { Text("Khởi động lại", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Huỷ") } }
        )
        null -> Unit
    }
}

@Composable
private fun RouterHeader(r: RouterData, textPrimary: Color, textSecondary: Color, cardColor: Color) {
    val online = r.isWanUp != false
    val color = if (online) SuccessGreen else ErrorRed
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cardColor)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Router, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.name, color = textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(r.model?.let { "Xiaomi $it" }, r.firmware?.let { "FW $it" }).joinToString(" · ").ifBlank { "Router Xiaomi" },
                color = textSecondary, fontSize = 12.sp
            )
            Text(if (online) "Internet đang hoạt động" else "Mất kết nối Internet", color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InfoGrid(items: List<Pair<String, String>>, textPrimary: Color, textSecondary: Color, cardColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (label, value) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(cardColor).padding(12.dp)) {
                        Text(label, color = textSecondary, fontSize = 12.sp)
                        Text(value, color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            subtitle?.let { Text(it, color = textSecondary, fontSize = 12.sp) }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue, checkedThumbColor = Color.White)
        )
    }
}
