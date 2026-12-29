package shuzuko.home.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import shuzuko.home.MainActivity
import shuzuko.home.R

/**
 * Các loại thông báo — mỗi loại một kênh Android riêng để người dùng bật/tắt từng thiết bị,
 * không bị dồn chung. [id] trùng với trường "category" mà notifier trên Pi gửi kèm.
 * [prefKey] là khoá trong Firestore users/{uid}.notifications để notifier biết loại nào đang bật.
 */
enum class NotificationCategory(
    val id: String,
    val prefKey: String,
    val title: String,
    val description: String,
    val importance: Int
) {
    ENERGY_DAILY(
        "energy_daily", "energyDaily", "Tổng kết điện hằng ngày",
        "Số điện và tiền điện đã dùng trong ngày, gửi lúc 23:59", NotificationManager.IMPORTANCE_DEFAULT
    ),
    BREAKER(
        "breaker_alert", "breaker", "Aptomat & an toàn điện",
        "Aptomat ngắt/có điện lại, dòng rò, nhiệt độ, điện áp bất thường, lỗi thiết bị", NotificationManager.IMPORTANCE_HIGH
    ),
    FRYER(
        "fryer", "fryer", "Nồi chiên",
        "Đã đủ nóng, nấu xong, nồi tự huỷ làm nóng", NotificationManager.IMPORTANCE_HIGH
    ),
    COOKER(
        "cooker", "cooker", "Bếp từ",
        "Nấu xong, không thấy nồi, báo lỗi hoặc quá nhiệt", NotificationManager.IMPORTANCE_HIGH
    ),
    HEALTH(
        "health", "health", "Sức khỏe",
        "Kết quả sau mỗi lần cân", NotificationManager.IMPORTANCE_DEFAULT
    );

    companion object {
        fun fromId(id: String?): NotificationCategory? = entries.firstOrNull { it.id == id }
    }
}

object AppNotifications {

    /** Tạo các kênh thông báo (gọi một lần khi app khởi động; gọi lại không sao). */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        NotificationCategory.entries.forEach { c ->
            manager.createNotificationChannel(
                NotificationChannel(c.id, c.title, c.importance).apply { description = c.description }
            )
        }
    }

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Hiện một thông báo. [tag] cùng giá trị thì thông báo mới thay thế cái cũ
     * (vd trạng thái nồi chiên chỉ giữ thông báo mới nhất).
     */
    fun show(context: Context, category: NotificationCategory, title: String, body: String, tag: String?) {
        if (!canPost(context)) return
        val open = PendingIntent.getActivity(
            context, category.ordinal,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, category.id)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (category.importance >= NotificationManager.IMPORTANCE_HIGH) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setCategory(if (category == NotificationCategory.BREAKER) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        val id = (category.id + ":" + (tag ?: System.currentTimeMillis().toString())).hashCode()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Người dùng thu hồi quyền thông báo giữa chừng
        }
    }
}
