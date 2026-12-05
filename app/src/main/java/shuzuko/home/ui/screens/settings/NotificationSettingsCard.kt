package shuzuko.home.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shuzuko.home.ShuzukoApplication
import shuzuko.home.data.remote.UserCloudStore
import shuzuko.home.notifications.AppNotifications
import shuzuko.home.notifications.NotificationCategory
import shuzuko.home.ui.theme.ElectricBlue
import shuzuko.home.ui.theme.EnergyAmber

/**
 * Bật/tắt từng loại thông báo. Lưu ở Firestore users/{uid}.notifications để notifier trên Pi
 * chỉ gửi loại đang bật (tắt ở đây thì Pi không gửi, khác với tắt kênh trong cài đặt hệ thống).
 */
@Composable
fun NotificationSettingsCard(
    surfaceColor: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    val context = LocalContext.current
    val store = ShuzukoApplication.instance.cloudStore
    var prefs by remember { mutableStateOf<UserCloudStore.NotificationPrefs?>(null) }
    var permissionOk by remember { mutableStateOf(AppNotifications.canPost(context)) }

    LaunchedEffect(Unit) {
        prefs = store.loadNotificationPrefs() ?: UserCloudStore.NotificationPrefs()
        permissionOk = AppNotifications.canPost(context)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surfaceColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(vertical = 6.dp)
    ) {
        if (!permissionOk) {
            Text(
                "Ứng dụng chưa được phép hiện thông báo. Chạm để mở cài đặt.",
                color = EnergyAmber,
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openSystemSettings(context) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
            HorizontalDivider(color = borderColor)
        }
        NotificationCategory.entries.forEachIndexed { index, category ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(category.title, color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(category.description, color = textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
                val current = prefs
                Switch(
                    checked = current?.isOn(category.prefKey) ?: true,
                    enabled = current != null,
                    onCheckedChange = { on ->
                        val next = (current ?: UserCloudStore.NotificationPrefs()).with(category.prefKey, on)
                        prefs = next
                        store.saveNotificationPrefs(next)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue, checkedThumbColor = Color.White)
                )
            }
            if (index < NotificationCategory.entries.size - 1) HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Âm thanh, rung từng loại: cài đặt thông báo của hệ thống",
            color = ElectricBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { openSystemSettings(context) }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

private fun openSystemSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
